// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.moduboard

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.net.HttpURLConnection
import java.net.URL

enum class AiProvider(val label: String, val defaultModel: String, val description: String) {
    GEMINI("Gemini", "gemini-2.5-flash", "Google · endpoint compatível com OpenAI"),
    OPENAI("OpenAI", "gpt-4o-mini", "Plataforma oficial da OpenAI"),
    GROQ("Groq", "llama-3.3-70b-versatile", "Inferência de baixa latência"),
    OPENROUTER("OpenRouter", "google/gemini-2.5-flash", "Um endpoint, vários modelos"),
    CUSTOM("Customizado OpenAI-compatible", "", "Informe a URL base do seu servidor"),
}

data class AiResult(val success: Boolean, val content: String, val latencyMs: Long, val error: String? = null)

data class AiRequest(
    val provider: AiProvider,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val systemPrompt: String,
    val userPrompt: String,
    val maxTokens: Int = 700,
)

/** Cliente HTTP unificado para provedores no formato OpenAI-compatible. */
object ModuAiClient {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun endpoint(provider: AiProvider, customBaseUrl: String): String {
        val custom = customBaseUrl.trim().trimEnd('/')
        return when (provider) {
            AiProvider.GEMINI -> "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
            AiProvider.OPENAI -> "https://api.openai.com/v1/chat/completions"
            AiProvider.GROQ -> "https://api.groq.com/openai/v1/chat/completions"
            AiProvider.OPENROUTER -> "https://openrouter.ai/api/v1/chat/completions"
            AiProvider.CUSTOM -> when {
                custom.isEmpty() -> ""
                custom.endsWith("/chat/completions") -> custom
                else -> "$custom/chat/completions"
            }
        }
    }

    fun validate(request: AiRequest): String? {
        if (endpoint(request.provider, request.baseUrl).isEmpty())
            return "Informe a URL base do provedor customizado"
        if (!endpoint(request.provider, request.baseUrl).startsWith("https://"))
            return "A URL deve começar com https://"
        if (request.apiKey.isBlank()) return "Informe a chave de API"
        if (request.model.isBlank()) return "Informe o modelo"
        return null
    }

    fun complete(request: AiRequest): AiResult {
        validate(request)?.let { return AiResult(false, "", 0, it) }
        val url = endpoint(request.provider, request.baseUrl)
        val payload = buildJsonObject {
            put("model", request.model)
            put("temperature", 0.3)
            put("max_tokens", request.maxTokens)
            putJsonArray("messages") {
                if (request.systemPrompt.isNotBlank()) addJsonObject {
                    put("role", "system")
                    put("content", request.systemPrompt)
                }
                addJsonObject {
                    put("role", "user")
                    put("content", request.userPrompt)
                }
            }
        }
        val body = payload.toString()
        val started = System.currentTimeMillis()
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer ${request.apiKey}")
            }
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            val latency = System.currentTimeMillis() - started
            if (code !in 200..299) {
                AiResult(false, "", latency, "HTTP $code: " + extractError(text))
            } else {
                val content = extractContent(text)
                if (content.isNullOrBlank()) AiResult(false, "", latency, "Resposta vazia do provedor")
                else AiResult(true, content.trim(), latency)
            }
        } catch (e: Exception) {
            AiResult(false, "", System.currentTimeMillis() - started, e.message ?: e.javaClass.simpleName)
        } finally {
            connection?.disconnect()
        }
    }

    fun extractContent(body: String): String? = runCatching {
        val root = json.parseToJsonElement(body).jsonObject
        root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
    }.getOrNull()

    fun extractError(body: String): String = runCatching {
        val root = json.parseToJsonElement(body).jsonObject
        root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
            ?: body.take(300)
    }.getOrDefault(body.take(300))
}
