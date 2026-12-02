// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.moduboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModuAiClientTest {
    private val request = AiRequest(
        provider = AiProvider.GROQ,
        baseUrl = "",
        apiKey = "sk-teste",
        model = "llama-3.3-70b-versatile",
        systemPrompt = "seja breve",
        userPrompt = "oi",
    )

    @Test
    fun routesEveryProviderEndpoint() {
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
            ModuAiClient.endpoint(AiProvider.GEMINI, ""),
        )
        assertEquals("https://api.openai.com/v1/chat/completions", ModuAiClient.endpoint(AiProvider.OPENAI, ""))
        assertEquals("https://api.groq.com/openai/v1/chat/completions", ModuAiClient.endpoint(AiProvider.GROQ, ""))
        assertEquals("https://openrouter.ai/api/v1/chat/completions", ModuAiClient.endpoint(AiProvider.OPENROUTER, ""))
        assertEquals("https://meu.host/v1/chat/completions", ModuAiClient.endpoint(AiProvider.CUSTOM, " https://meu.host/v1/ "))
        assertEquals(
            "https://meu.host/v1/chat/completions",
            ModuAiClient.endpoint(AiProvider.CUSTOM, "https://meu.host/v1/chat/completions"),
        )
        assertEquals("", ModuAiClient.endpoint(AiProvider.CUSTOM, "   "))
    }

    @Test
    fun validatesCredentialsUrlAndModel() {
        assertNull(ModuAiClient.validate(request))
        assertEquals("Informe a chave de API", ModuAiClient.validate(request.copy(apiKey = " ")))
        assertEquals("Informe o modelo", ModuAiClient.validate(request.copy(model = "")))
        assertEquals(
            "Informe a URL base do provedor customizado",
            ModuAiClient.validate(request.copy(provider = AiProvider.CUSTOM, baseUrl = "")),
        )
        assertEquals(
            "A URL deve começar com https://",
            ModuAiClient.validate(request.copy(provider = AiProvider.CUSTOM, baseUrl = "http://inseguro")),
        )
    }

    @Test
    fun parsesOpenAiCompatibleResponses() {
        val body = """{"choices":[{"message":{"role":"assistant","content":"  Texto corrigido.  "}}]}"""
        assertEquals("  Texto corrigido.  ", ModuAiClient.extractContent(body))
        assertNull(ModuAiClient.extractContent("""{"choices":[]}"""))
        assertNull(ModuAiClient.extractContent("nao e json"))
        assertEquals(
            "chave inválida",
            ModuAiClient.extractError("""{"error":{"message":"chave inválida","type":"auth"}}"""),
        )
        assertEquals("sem json", ModuAiClient.extractError("sem json"))
    }
}
