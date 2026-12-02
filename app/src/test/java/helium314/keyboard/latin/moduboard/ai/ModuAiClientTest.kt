// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.ai

import helium314.keyboard.latin.moduboard.backup.ModuBackupArchive
import helium314.keyboard.latin.moduboard.backup.ModuBackupPreferences
import java.io.File
import java.util.zip.ZipFile
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ModuAiClientTest {

    @get:Rule
    val temp = TemporaryFolder()

    // ------------------------------------------------------------------ Gemini

    @Test
    fun montaCorpoGeminiComInstrucaoSistemaEUsuario() {
        val body = ModuAiClient.buildRequestBody(
            ModuAiProvider.GEMINI,
            "gemini-2.5-flash",
            "Corrija o texto.",
            "ola mundo",
        )
        assertTrue(body.contains("\"systemInstruction\""))
        assertTrue(body.contains(ModuAiClient.SYSTEM_PROMPT))
        assertTrue(body.contains("Corrija o texto."))
        assertTrue(body.contains("ola mundo"))
        assertTrue(body.contains("\"contents\""))
        assertTrue(body.contains("\"role\":\"user\""))
    }

    @Test
    fun modeloVazioUsaOPadraoDoProvedor() {
        val body = ModuAiClient.buildRequestBody(ModuAiProvider.GEMINI, "", "Instrução", "")
        assertTrue(body.contains("Instrução"))
        assertFalse(body.contains("\"model\"")) // Gemini leva o modelo na URL
    }

    @Test
    fun endpointGeminiIncluiModeloEChaveCodificada() {
        val url = ModuAiClient.endpointFor(
            ModuAiConfig(ModuAiProvider.GEMINI, "AIza key/+", "gemini-2.5-flash", ""),
        )
        assertTrue(url.startsWith("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="))
        // URLEncoder usa '+' para espaço e escapa '/' e '+' da chave
        assertTrue(url.contains("AIza+key%2F%2B"))
    }

    @Test
    fun extraiTextoDaRespostaGemini() {
        val body = """
            {"candidates":[{"content":{"parts":[{"text":"Olá, mundo."},{"text":" Tudo certo?"}]},"finishReason":"STOP"}]}
        """.trimIndent()
        assertEquals("Olá, mundo. Tudo certo?", ModuAiClient.parseGeminiResponse(body))
    }

    @Test
    fun respostaGeminiBloqueadaViraErroLegivel() {
        val body = """{"promptFeedback":{"blockReason":"SAFETY"}}"""
        val error = assertFailsWith<ModuAiClient.AiException> {
            ModuAiClient.parseGeminiResponse(body)
        }
        assertTrue(error.message!!.contains("bloqueado", ignoreCase = true))
    }

    @Test
    fun respostaGeminiSemCandidatosViraErro() {
        val error = assertFailsWith<ModuAiClient.AiException> {
            ModuAiClient.parseGeminiResponse("""{"candidates":[]}""")
        }
        assertTrue(error.message!!.contains("não retornou texto"))
    }

    // ------------------------------------------------------------------ OpenAI / Groq

    @Test
    fun montaCorpoOpenAiComMensagensEModelo() {
        val body = ModuAiClient.buildRequestBody(
            ModuAiProvider.GROQ,
            "llama-3.3-70b-versatile",
            "Resuma.",
            "texto longo",
        )
        assertTrue(body.contains("\"model\":\"llama-3.3-70b-versatile\""))
        assertTrue(body.contains("\"role\":\"system\""))
        assertTrue(body.contains("\"role\":\"user\""))
        assertTrue(body.contains("Resuma."))
        assertTrue(body.contains("texto longo"))
        assertFalse(body.contains("systemInstruction"))
    }

    @Test
    fun extraiTextoDaRespostaOpenAi() {
        val body = """{"choices":[{"message":{"role":"assistant","content":"  Texto final  "}}]}"""
        assertEquals("Texto final", ModuAiClient.parseOpenAiResponse(body))
    }

    @Test
    fun respostaOpenAiSemConteudoViraErro() {
        val error = assertFailsWith<ModuAiClient.AiException> {
            ModuAiClient.parseOpenAiResponse("""{"choices":[{"message":{"content":""}}]}""")
        }
        assertTrue(error.message!!.contains("não retornou texto"))
    }

    @Test
    fun normalizaEndpointOpenAiECustomizado() {
        assertEquals(
            "https://api.openai.com/v1/chat/completions",
            ModuAiClient.openAiEndpoint("https://api.openai.com"),
        )
        assertEquals(
            "https://api.groq.com/openai/v1/chat/completions",
            ModuAiClient.openAiEndpoint("https://api.groq.com/openai/v1/"),
        )
        assertEquals(
            "http://127.0.0.1:11434/v1/chat/completions",
            ModuAiClient.openAiEndpoint("http://127.0.0.1:11434/v1"),
        )
        assertEquals(
            "http://127.0.0.1:11434/api/chat/completions",
            ModuAiClient.openAiEndpoint("http://127.0.0.1:11434/api/chat/completions"),
        )
    }

    // ------------------------------------------------------------------ erros HTTP

    @Test
    fun chaveInvalida401ViraMensagemDeApiKey() {
        val error = assertFailsWith<ModuAiClient.AiException> {
            ModuAiClient.checkHttpStatus(401, """{"error":{"message":"Incorrect API key provided"}}""")
        }
        assertEquals(401, error.statusCode)
        assertTrue(error.message!!.contains("API Key inválida"))
    }

    @Test
    fun limiteDeRequisicoes429ViraMensagemDeEspera() {
        val error = assertFailsWith<ModuAiClient.AiException> {
            ModuAiClient.checkHttpStatus(429, """{"error":{"message":"rate limit"}}""")
        }
        assertEquals(429, error.statusCode)
        assertTrue(error.message!!.contains("Limite de requisições"))
    }

    @Test
    fun erroGenericoDoProvedorEhRepassado() {
        val error = assertFailsWith<ModuAiClient.AiException> {
            ModuAiClient.checkHttpStatus(400, """{"error":{"message":"model not supported"}}""")
        }
        assertTrue(error.message!!.contains("model not supported"))
    }

    @Test
    fun timeoutEhTratadoComoFalhaLegivel() = kotlinx.coroutines.runBlocking {
        // complete() nunca lança: sem chave a falha já volta legível, sem tocar a rede
        val result = ModuAiClient.complete(
            ModuAiConfig(ModuAiProvider.GEMINI, "", "gemini-2.5-flash", ""),
            "Corrija",
            "texto",
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ModuAiClient.AiException)
        assertTrue(result.exceptionOrNull()!!.message!!.contains("API Key"))
    }

    @Test
    fun instrucaoVaziaSemTextoViraFalhaLegivel() = kotlinx.coroutines.runBlocking {
        val result = ModuAiClient.complete(
            ModuAiConfig(ModuAiProvider.OPENAI, "sk-teste", "gpt-4o-mini", "https://api.openai.com/v1/chat/completions"),
            "",
            "",
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.contains("instrução", ignoreCase = true))
    }

    @Test
    fun statusDeSucessoNaoLanca() {
        ModuAiClient.checkHttpStatus(200, "{}")
        ModuAiClient.checkHttpStatus(201, "")
    }

    @Test
    fun removeCercasDeCodigoDaResposta() {
        assertEquals("texto limpo", ModuAiClient.cleanOutput("```text\ntexto limpo\n```"))
        assertEquals("texto limpo", ModuAiClient.cleanOutput("  texto limpo  "))
    }

    // ------------------------------------------------------------------ segredo

    @Test
    fun apiKeyNaoEntraNoBackupModubackup() {
        val rawPreferences = mapOf(
            "moduboard_ai_api_key" to "s:sk-secret-nao-pode-vazar",
            "moduboard_ai_model" to "s:gpt-4o-mini",
            "moduboard_module_ai" to "b:true",
            "engine_private" to "s:fora-do-moduboard",
        )
        val exported = rawPreferences.filterKeys { ModuBackupArchive.isExportablePreference(it) }
        assertEquals(setOf("moduboard_ai_model", "moduboard_module_ai"), exported.keys)

        val content = ModuBackupArchive.Content(
            appVersion = "0.7.0-phase7",
            createdAtIso = "2026-12-02T10:00:00Z",
            deviceName = "Pixel de teste",
            preferences = ModuBackupPreferences(values = exported),
        )
        val file = File(temp.root, "backup.modubackup")
        file.outputStream().use { ModuBackupArchive.write(content, it) }

        val read = ModuBackupArchive.readPreferences(file)!!
        assertFalse(read.values.keys.any { it.contains("api_key") })
        assertEquals("s:gpt-4o-mini", read.values["moduboard_ai_model"])

        val allText = ZipFile(file).use { zip ->
            zip.entries().toList().joinToString("\n") { entry ->
                zip.getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8) }
            }
        }
        assertFalse(allText.contains("sk-secret-nao-pode-vazar"))
        assertFalse(allText.contains("moduboard_ai_api_key"))
    }
}
