// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.ai

import android.content.Context
import androidx.core.content.edit
import helium314.keyboard.latin.utils.prefs
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Provedores suportados pelo Assistente de IA.
 *
 * Todos falam REST por HTTPS direto do aparelho: Gemini usa `generateContent` e os
 * demais falam o protocolo OpenAI (`chat/completions`). Nada de SDK: o APK continua
 * leve e sem dependências legadas.
 */
enum class ModuAiProvider(
    val id: String,
    val title: String,
    val defaultModel: String,
    val defaultEndpoint: String,
    val keyHint: String,
) {
    GEMINI(
        id = "gemini",
        title = "Google Gemini",
        defaultModel = "gemini-2.5-flash",
        defaultEndpoint = "",
        keyHint = "AIza…",
    ),
    OPENAI(
        id = "openai",
        title = "OpenAI",
        defaultModel = "gpt-4o-mini",
        defaultEndpoint = "https://api.openai.com/v1/chat/completions",
        keyHint = "sk-…",
    ),
    GROQ(
        id = "groq",
        title = "Groq",
        defaultModel = "llama-3.3-70b-versatile",
        defaultEndpoint = "https://api.groq.com/openai/v1/chat/completions",
        keyHint = "gsk_…",
    ),
    CUSTOM(
        id = "custom",
        title = "Customizado",
        defaultModel = "llama3.1",
        defaultEndpoint = "http://127.0.0.1:11434/v1/chat/completions",
        keyHint = "opcional (Ollama local)",
    );

    /** Gemini tem corpo próprio; os outros três usam o protocolo OpenAI. */
    val usesOpenAiProtocol: Boolean get() = this != GEMINI

    companion object {
        fun fromId(id: String?): ModuAiProvider =
            entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

/** Configuração ativa do assistente, lida das preferências privadas do app. */
data class ModuAiConfig(
    val provider: ModuAiProvider = ModuAiProvider.GEMINI,
    val apiKey: String = "",
    val model: String = "",
    val endpoint: String = "",
)

/** Atalho personalizado do usuário: aparece como chip no painel do teclado. */
@Serializable
data class ModuAiPrompt(
    val id: String = "",
    val label: String = "",
    val instruction: String = "",
)

/**
 * Preferências do módulo. A API Key fica só neste SharedPreferences privado e é
 * excluída da exportação `.modubackup` (ver `ModuBackupArchive.isExportablePreference`).
 */
object ModuAi {
    const val PREF_PROVIDER = "moduboard_ai_provider"
    const val PREF_API_KEY = "moduboard_ai_api_key"
    const val PREF_MODEL = "moduboard_ai_model"
    const val PREF_ENDPOINT = "moduboard_ai_endpoint"
    const val PREF_PROMPTS = "moduboard_ai_prompts"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Sugestões rápidas de modelo por provedor (chips no campo Modelo). */
    fun modelSuggestions(provider: ModuAiProvider): List<String> = when (provider) {
        ModuAiProvider.GEMINI -> listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash")
        ModuAiProvider.OPENAI -> listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini")
        ModuAiProvider.GROQ -> listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "gemma2-9b-it")
        ModuAiProvider.CUSTOM -> listOf("llama3.1", "qwen2.5", "mistral")
    }

    fun provider(context: Context): ModuAiProvider =
        ModuAiProvider.fromId(context.prefs().getString(PREF_PROVIDER, null))

    fun apiKey(context: Context): String =
        context.prefs().getString(PREF_API_KEY, "").orEmpty()

    fun model(context: Context): String {
        val stored = context.prefs().getString(PREF_MODEL, "").orEmpty()
        return stored.ifBlank { provider(context).defaultModel }
    }

    fun endpoint(context: Context): String {
        val provider = provider(context)
        val stored = context.prefs().getString(PREF_ENDPOINT, "").orEmpty()
        return stored.ifBlank { provider.defaultEndpoint }
    }

    fun config(context: Context): ModuAiConfig = ModuAiConfig(
        provider = provider(context),
        apiKey = apiKey(context),
        model = model(context),
        endpoint = endpoint(context),
    )

    /** Gemini exige chave; Customizado (Ollama) pode rodar sem autenticação. */
    fun hasCredentials(context: Context): Boolean {
        val provider = provider(context)
        return apiKey(context).isNotBlank() || provider == ModuAiProvider.CUSTOM
    }

    fun saveProvider(context: Context, provider: ModuAiProvider) {
        context.prefs().edit { putString(PREF_PROVIDER, provider.id) }
    }

    fun saveApiKey(context: Context, key: String) {
        context.prefs().edit { putString(PREF_API_KEY, key.trim()) }
    }

    fun saveModel(context: Context, model: String) {
        context.prefs().edit { putString(PREF_MODEL, model.trim()) }
    }

    fun saveEndpoint(context: Context, endpoint: String) {
        context.prefs().edit { putString(PREF_ENDPOINT, endpoint.trim()) }
    }

    // ------------------------------------------------------------------ prompts

    private val defaultPrompts = listOf(
        ModuAiPrompt(
            id = "commit",
            label = "Transformar em commit Git",
            instruction = "Reescreva o texto como uma mensagem de commit no padrão Conventional Commits, " +
                "com um título curto em inglês e, se fizer sentido, um corpo curto.",
        ),
        ModuAiPrompt(
            id = "polite",
            label = "Responder educadamente",
            instruction = "Reescreva o texto como uma resposta educada, cordial e clara, mantendo o conteúdo e o idioma.",
        ),
    )

    /**
     * Lê os prompts do usuário. Sem preferência gravada ainda, devolve os exemplos
     * iniciais; depois de qualquer gravação (inclusive lista vazia) vale o arquivo.
     */
    fun loadPrompts(context: Context): List<ModuAiPrompt> {
        val raw = context.prefs().getString(PREF_PROMPTS, null) ?: return defaultPrompts
        return runCatching { json.decodeFromString<List<ModuAiPrompt>>(raw) }
            .getOrDefault(emptyList())
    }

    fun savePrompts(context: Context, prompts: List<ModuAiPrompt>) {
        context.prefs().edit { putString(PREF_PROMPTS, json.encodeToString(prompts)) }
    }

    fun addPrompt(context: Context, label: String, instruction: String): List<ModuAiPrompt> {
        val cleanLabel = label.trim()
        val cleanInstruction = instruction.trim()
        if (cleanLabel.isEmpty() || cleanInstruction.isEmpty()) return loadPrompts(context)
        val prompts = loadPrompts(context) + ModuAiPrompt(
            id = UUID.randomUUID().toString(),
            label = cleanLabel,
            instruction = cleanInstruction,
        )
        savePrompts(context, prompts)
        return prompts
    }

    fun deletePrompt(context: Context, id: String): List<ModuAiPrompt> {
        val prompts = loadPrompts(context).filterNot { it.id == id }
        savePrompts(context, prompts)
        return prompts
    }
}

/** Ações rápidas de um toque no painel do teclado. */
enum class ModuAiAction(val label: String, val instruction: String) {
    GRAMMAR(
        label = "Corrigir Gramática",
        instruction = "Corrija a ortografia, a acentuação e a pontuação do texto, preservando o sentido " +
            "e o idioma original. Responda apenas com o texto corrigido.",
    ),
    PROFESSIONAL(
        label = "Tom Profissional",
        instruction = "Reescreva o texto de forma formal, clara e profissional, mantendo o idioma e o conteúdo.",
    ),
    CASUAL(
        label = "Tom Casual",
        instruction = "Reescreva o texto de forma natural, amigável e descontraída, mantendo o idioma e o conteúdo.",
    ),
    SUMMARY(
        label = "Resumir / Direto",
        instruction = "Resuma o texto na forma mais concisa possível, mantendo a informação essencial e o idioma.",
    ),
    TRANSLATE(
        label = "Traduzir (PT ↔ EN)",
        instruction = "Detecte o idioma do texto: se estiver em português, traduza para inglês; caso contrário, " +
            "traduza para português do Brasil. Responda apenas com a tradução.",
    ),
}
