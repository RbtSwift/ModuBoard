// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.ai

import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Cliente REST dos provedores de IA, sem SDK.
 *
 * Gemini e OpenAI/Groq/Custom falam JSON diferente; toda a montagem do corpo e o
 * parsing da resposta ficam aqui, em funções puras, para teste em JVM. Só
 * [complete] toca a rede (em `Dispatchers.IO`).
 */
object ModuAiClient {
    const val SYSTEM_PROMPT =
        "Você é um assistente de escrita integrado a um teclado. Responda somente com o texto final, " +
            "sem comentários, sem explicações e sem markdown. Preserve o idioma pedido."

    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 60_000

    /** Erro já traduzido para o usuário (rede, chave, limite ou resposta inválida). */
    class AiException(message: String, val statusCode: Int = 0) : Exception(message)

    private val json = Json { ignoreUnknownKeys = true }

    // ------------------------------------------------------------------ endpoints

    private fun geminiEndpoint(model: String, apiKey: String): String {
        val cleanModel = model.trim().removePrefix("models/").ifBlank { ModuAiProvider.GEMINI.defaultModel }
        val key = URLEncoder.encode(apiKey.trim(), "UTF-8")
        return "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$key"
    }

    /** Normaliza o endpoint do protocolo OpenAI (aceita base, `/v1` ou a URL completa). */
    fun openAiEndpoint(endpoint: String): String {
        val trimmed = endpoint.trim().trimEnd('/')
        if (trimmed.isEmpty()) throw AiException("Informe o endpoint do provedor")
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return "https://$trimmed" + when {
                trimmed.endsWith("/chat/completions") -> ""
                trimmed.endsWith("/v1") -> "/chat/completions"
                else -> "/v1/chat/completions"
            }
        }
        return when {
            trimmed.endsWith("/chat/completions") -> trimmed
            trimmed.endsWith("/v1") -> "$trimmed/chat/completions"
            else -> {
                val path = trimmed.substringAfter("://").substringAfter('/', "")
                if (path.isEmpty()) "$trimmed/v1/chat/completions" else "$trimmed/chat/completions"
            }
        }
    }

    fun endpointFor(config: ModuAiConfig): String = if (config.provider.usesOpenAiProtocol) {
        openAiEndpoint(config.endpoint.ifBlank { config.provider.defaultEndpoint })
    } else {
        geminiEndpoint(config.model, config.apiKey)
    }

    // ------------------------------------------------------------------ request body

    private fun userContent(instruction: String, source: String): String =
        if (source.isBlank()) instruction.trim()
        else "Instrução: ${instruction.trim()}\n\nTexto:\n$source"

    /** Corpo JSON conforme o protocolo do provedor (visível para os testes). */
    fun buildRequestBody(
        provider: ModuAiProvider,
        model: String,
        instruction: String,
        source: String,
    ): String {
        val user = userContent(instruction, source)
        val cleanModel = model.trim().ifBlank { provider.defaultModel }
        return if (provider.usesOpenAiProtocol) {
            buildJsonObject {
                put("model", cleanModel)
                put("temperature", 0.6)
                putJsonArray("messages") {
                    add(buildJsonObject {
                        put("role", "system")
                        put("content", SYSTEM_PROMPT)
                    })
                    add(buildJsonObject {
                        put("role", "user")
                        put("content", user)
                    })
                }
            }.toString()
        } else {
            buildJsonObject {
                putJsonObject("systemInstruction") {
                    putJsonArray("parts") {
                        add(buildJsonObject { put("text", SYSTEM_PROMPT) })
                    }
                }
                putJsonArray("contents") {
                    add(buildJsonObject {
                        put("role", "user")
                        putJsonArray("parts") {
                            add(buildJsonObject { put("text", user) })
                        }
                    })
                }
                putJsonObject("generationConfig") {
                    put("temperature", 0.6)
                }
            }.toString()
        }
    }

    // ------------------------------------------------------------------ parsing

    private fun kotlinx.serialization.json.JsonElement?.obj(): JsonObject? = this as? JsonObject
    private fun kotlinx.serialization.json.JsonElement?.arr(): JsonArray? = this as? JsonArray
    private fun kotlinx.serialization.json.JsonElement?.str(): String? =
        (this as? JsonPrimitive)?.contentOrNull

    fun parseGeminiResponse(body: String): String {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: throw AiException("Resposta ilegível do Gemini")
        val blocked = root["promptFeedback"].obj()?.get("blockReason").str()
        if (!blocked.isNullOrBlank()) {
            throw AiException("Conteúdo bloqueado pelo provedor Gemini ($blocked). Tente outro texto.")
        }
        val candidate = root["candidates"].arr()?.firstOrNull().obj()
        val finish = candidate?.get("finishReason").str()
        val parts = candidate?.get("content").obj()?.get("parts").arr()
        val text = parts
            ?.mapNotNull { it.obj()?.get("text").str() }
            ?.joinToString("")
            ?.trim()
            .orEmpty()
        if (text.isBlank()) {
            throw AiException(
                if (finish != null && finish != "STOP") "O Gemini interrompeu a resposta ($finish)."
                else "O Gemini não retornou texto"
            )
        }
        return cleanOutput(text)
    }

    fun parseOpenAiResponse(body: String): String {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: throw AiException("Resposta ilegível do provedor")
        val choice = root["choices"].arr()?.firstOrNull().obj()
        val content = choice?.get("message").obj()?.get("content").str()
            ?: choice?.get("text").str()
        val text = content?.trim().orEmpty()
        if (text.isBlank()) throw AiException("O provedor não retornou texto")
        return cleanOutput(text)
    }

    fun parseResponse(provider: ModuAiProvider, body: String): String =
        if (provider.usesOpenAiProtocol) parseOpenAiResponse(body) else parseGeminiResponse(body)

    /** Remove cercas de código e espaços que os modelos às vezes adicionam. */
    fun cleanOutput(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```") && text.endsWith("```") && text.length > 6) {
            text = text.removePrefix("```").removeSuffix("```").trim()
            val first = text.lineSequence().firstOrNull().orEmpty()
            if (first.isNotBlank() && first.length <= 20 && !first.contains(' ')) {
                text = text.lineSequence().drop(1).joinToString("\n").trim()
            }
        }
        return text.trim()
    }

    private fun serverMessage(body: String): String? = runCatching {
        json.parseToJsonElement(body).jsonObject["error"].obj()?.get("message").str()
    }.getOrNull()?.takeIf { it.isNotBlank() }

    /** Traduz o status HTTP em mensagem de UI; lança [AiException] em erro. */
    fun checkHttpStatus(statusCode: Int, body: String) {
        if (statusCode in 200..299) return
        val server = serverMessage(body)
        val message = when (statusCode) {
            401, 403 -> "API Key inválida ou sem permissão (HTTP $statusCode). Confira a chave em Módulos → Assistente de IA."
            404 -> "Modelo ou endpoint não encontrado (HTTP 404). Verifique o nome do modelo."
            429 -> "Limite de requisições atingido (HTTP 429). Aguarde um instante e tente novamente."
            in 500..599 -> "Provedor indisponível (HTTP $statusCode). Tente novamente mais tarde."
            else -> "Falha do provedor (HTTP $statusCode)." + (server?.let { " $it" } ?: "")
        }
        throw AiException(message, statusCode)
    }

    // ------------------------------------------------------------------ rede

    /** Executa uma geração. Nunca lança: erros viram [Result.failure] legível. */
    suspend fun complete(config: ModuAiConfig, instruction: String, source: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(request(config, instruction, source))
            } catch (e: AiException) {
                Result.failure(e)
            } catch (e: SocketTimeoutException) {
                Result.failure(AiException("Tempo esgotado ao falar com o provedor. Verifique a rede e tente de novo."))
            } catch (e: UnknownHostException) {
                Result.failure(AiException("Sem conexão com o provedor. Verifique a internet ou o endpoint."))
            } catch (e: IOException) {
                Result.failure(AiException("Falha de rede: ${e.message ?: "conexão interrompida"}"))
            } catch (e: Exception) {
                Result.failure(AiException(e.message ?: "Erro inesperado ao gerar o texto"))
            }
        }

    private fun request(config: ModuAiConfig, instruction: String, source: String): String {
        if (config.provider != ModuAiProvider.CUSTOM && config.apiKey.isBlank()) {
            throw AiException("Configure a API Key em Módulos → Assistente de IA")
        }
        if (instruction.isBlank() && source.isBlank()) {
            throw AiException("Escreva uma instrução ou selecione um texto")
        }
        val body = buildRequestBody(config.provider, config.model, instruction, source)
        val url = URL(endpointFor(config))
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            if (config.provider.usesOpenAiProtocol && config.apiKey.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
            }
        }
        return try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            checkHttpStatus(status, text)
            parseResponse(config.provider, text)
        } finally {
            connection.disconnect()
        }
    }
}
