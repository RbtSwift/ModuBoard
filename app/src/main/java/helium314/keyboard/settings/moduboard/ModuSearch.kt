// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import java.util.Locale

/** Um item da Busca Global: categorias, itens de ajustes avançados, módulos e ações rápidas. */
data class ModuSearchItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val breadcrumb: String,
    val target: ModuSearchTarget,
    val isAdvanced: Boolean = false,
    val keywords: List<String> = emptyList(),
)

sealed interface ModuSearchTarget {
    data class Category(val category: ModuCategory) : ModuSearchTarget
    data class Module(val module: ModuModuleKey) : ModuSearchTarget
    data class Legacy(val destination: String) : ModuSearchTarget
    data object KeyboardTest : ModuSearchTarget
    data object ThemeStudio : ModuSearchTarget
    data object Onboarding : ModuSearchTarget
}

fun moduSearchIndex(): List<ModuSearchItem> = buildList {
    add(
        ModuSearchItem(
            "act_test_keyboard",
            "Testar Teclado",
            "Campo de texto isolado com o teclado e o Slot Superior de IA",
            "Ação rápida",
            ModuSearchTarget.KeyboardTest,
            keywords = listOf("testar", "teclado", "ime", "previa", "digitar", "slot", "ia"),
        )
    )
    add(
        ModuSearchItem(
            "act_theme_studio",
            "Estúdio de Temas",
            "Editor de cores, exportar e importar .modutheme",
            "Aparência & Temas",
            ModuSearchTarget.ThemeStudio,
            keywords = listOf("tema", "modutheme", "cores", "estudio", "personalizar", "accent", "trilha"),
        )
    )
    add(
        ModuSearchItem(
            "act_onboarding",
            "Reabrir assistente de configuração",
            "Boas-vindas e ativação em 3 passos",
            "Sistema & Sobre",
            ModuSearchTarget.Onboarding,
            keywords = listOf("assistente", "onboarding", "boas-vindas", "ativacao", "configuracao inicial"),
        )
    )

    ModuCategory.entries.forEach { category ->
        add(
            ModuSearchItem(
                "cat_${category.id}",
                category.title,
                category.subtitle,
                "Início › ${category.title}",
                ModuSearchTarget.Category(category),
                keywords = categoryKeywords(category),
            )
        )
        advancedItems(category).forEach { add(it) }
    }

    ModuModules.forEach { module ->
        add(
            ModuSearchItem(
                "mod_${module.key.id}",
                module.title,
                module.description,
                "Módulos › ${module.badge}",
                ModuSearchTarget.Module(module.key),
                keywords = moduleKeywords(module.key),
            )
        )
    }
}

private fun categoryKeywords(category: ModuCategory): List<String> = when (category) {
    ModuCategory.LANGUAGES -> listOf(
        "idioma", "portugues", "ingles", "espanhol", "frances", "qwerty", "azerty", "qwertz",
        "colemak", "dvorak", "layout", "subtype", "multilingue",
    )
    ModuCategory.KEYBOARD_LAYOUT -> listOf(
        "altura", "linha numerica", "popup", "vibrar", "vibracao", "som", "volume", "pressao",
        "espacamento", "teclas", "layout personalizado", "simbolos",
    )
    ModuCategory.TYPING_CORRECTION -> listOf(
        "correcao", "autocorrecao", "sugestoes", "backspace", "ofensivas", "ponto final",
        "espaco", "ortografico", "url", "pontuacao",
    )
    ModuCategory.APPEARANCE_THEMES -> listOf(
        "aparencia", "claro", "escuro", "sistema", "amoled", "material", "bordas", "icones",
        "estilo", "tema", "fundo", "fonte", "cores",
    )
    ModuCategory.EMOJIS -> listOf(
        "emoji", "tom de pele", "busca", "sugestoes", "escala", "tecla dedicada", "unicode", "ttf",
    )
    ModuCategory.TOP_BAR -> listOf(
        "barra superior", "toolbar", "teclas fixadas", "ordenar", "ocultar", "sugestoes", "codigos",
    )
    ModuCategory.DICTIONARIES_BACKUP -> listOf(
        "backup", "restaurar", "modubackup", "dicionario", "pessoal", "palavra", "dict", "peso",
        "heliboard", "compatibilidade",
    )
    ModuCategory.SYSTEM_ABOUT -> listOf(
        "sobre", "versao", "licenca", "gplv3", "heliboard", "github", "log", "depuracao", "debug",
        "multitoque", "assistente",
    )
}

private fun advancedItems(category: ModuCategory): List<ModuSearchItem> = when (category) {
    ModuCategory.LANGUAGES -> listOf(
        advanced("lang_numrow", "Linha numérica localizada por idioma", category, listOf("numerica", "localizada", "idioma"))
    )
    ModuCategory.KEYBOARD_LAYOUT -> listOf(
        advanced("layout_spacing", "Altura da linha inferior e espaçamentos", category, listOf("espacamento", "linha inferior", "lateral", "padding")),
        advanced("layout_secondary", "Layouts secundários e personalizados", category, listOf("simbolos", "d-pad", "telefone", "criar layout", "carregar", "excluir", "numerico")),
        advanced("layout_return", "Voltar ao alfabético após símbolos e números", category, listOf("alfabetico", "simbolo", "numerico", "voltar")),
    )
    ModuCategory.TYPING_CORRECTION -> listOf(
        advanced("typing_advanced", "Mais autocorreção, capitalizadas e sugestão central", category, listOf("mais correcao", "capitalizadas", "shift", "central", "sempre")),
        advanced("typing_url", "Detecção de URLs e sugestões de pontuação", category, listOf("url", "web", "pontuacao")),
    )
    ModuCategory.APPEARANCE_THEMES -> listOf(
        advanced("appearance_bg", "Imagem de fundo, fonte personalizada e escalas", category, listOf("imagem de fundo", "retrato", "paisagem", "fonte", "escala", "barra de navegacao", "shift")),
        advanced("appearance_colors", "Cores claro e noturno separadas", category, listOf("cores", "noturno", "dia", "noite", "separadas")),
    )
    ModuCategory.EMOJIS -> listOf(
        advanced("emojis_ttf", "Fonte personalizada de emojis e versões", category, listOf("ttf", "versoes", "unicode", "descricoes", "alfabetico", "linha inferior")),
    )
    ModuCategory.TOP_BAR -> listOf(
        advanced("top_bar_codes", "Fixar rapidamente, auto-ocultar e códigos das teclas", category, listOf("codigos", "direcao", "automaticamente", "fixar", "auto ocultar")),
    )
    ModuCategory.DICTIONARIES_BACKUP -> listOf(
        advanced("dict_advanced", "Peso da palavra, dicionário interno e backup HeliBoard", category, listOf("peso", "interno", "heliboard", "compatibilidade")),
    )
    ModuCategory.SYSTEM_ABOUT -> listOf(
        advanced("system_debug", "Depuração e assistente de configuração", category, listOf("depuracao", "debug", "multitoque", "deslize", "dinamicos", "assistente")),
    )
}

private fun advanced(id: String, title: String, category: ModuCategory, keywords: List<String>) = ModuSearchItem(
    "adv_$id",
    title,
    "${category.title} › ajuste fino",
    "Início › ${category.title} › Ajustes avançados",
    ModuSearchTarget.Category(category),
    isAdvanced = true,
    keywords = keywords,
)

private fun moduleKeywords(key: ModuModuleKey): List<String> = when (key) {
    ModuModuleKey.AI_ASSISTANT -> listOf(
        "gemini", "openai", "groq", "openrouter", "api", "prompt", "corrigir", "formalizar",
        "resumir", "traduzir", "slot superior", "modelo", "chave",
    )
    ModuModuleKey.CLIPBOARD -> listOf("copiar", "colar", "historico", "fixados", "retencao", "imagens", "arquivos")
    ModuModuleKey.CURSOR_TOUCHPAD -> listOf("cursor", "touchpad", "barra de espaco", "d-pad", "apagar", "deslize")
    ModuModuleKey.TEXT_EXPANDER -> listOf("atalho", "timestamp", "@@", "end", "frase", "expansor")
    ModuModuleKey.MULTILINGUAL -> listOf("idiomas", "simultaneos", "aplicativo", "troca", "multilingue")
    ModuModuleKey.KEY_POPUPS -> listOf("pop-ups", "popups", "tld", ".com", ".br", "moedas", "pontuacao", "dicas")
    ModuModuleKey.GLIDE_TYPING -> listOf("glide", "gestos", "trilha", "deslize", "frases", "biblioteca")
    ModuModuleKey.SPLIT_KEYBOARD -> listOf("split", "dividido", "dobrado", "paisagem", "retrato", "divisor")
    ModuModuleKey.PRIVACY_INCOGNITO -> listOf("anonimo", "privacidade", "contatos", "aprendizado", "sugestoes")
    ModuModuleKey.PHYSICAL_KEYBOARD -> listOf("fisico", "bluetooth", "usb", "alt", "hardware")
}

/** Busca com ranking: prefixo do título, título contido, palavra-chave exata, palavra-chave com prefixo. */
fun searchModuItems(items: List<ModuSearchItem>, query: String): List<ModuSearchItem> {
    val terms = normalizeSearch(query).split(' ').filter { it.isNotBlank() }
    if (terms.isEmpty()) return emptyList()
    return items.mapNotNull { item ->
        val title = normalizeSearch(item.title)
        val subtitle = normalizeSearch(item.subtitle)
        val crumbs = normalizeSearch(item.breadcrumb)
        val keywords = item.keywords.map { normalizeSearch(it) }
        var score = Int.MAX_VALUE
        var matchedAll = true
        terms.forEach { term ->
            val termScore = when {
                title.startsWith(term) -> 0
                title.split(' ').any { it.startsWith(term) } -> 1
                title.contains(term) -> 2
                keywords.any { it == term } -> 2
                keywords.any { it.startsWith(term) } -> 3
                keywords.any { it.contains(term) } -> 4
                subtitle.contains(term) -> 5
                crumbs.contains(term) -> 6
                else -> {
                    matchedAll = false
                    Int.MAX_VALUE
                }
            }
            if (termScore < score) score = termScore
        }
        if (!matchedAll) null else score to item
    }.sortedWith(compareBy({ it.first }, { it.second.title.length }))
        .map { it.second }
}

fun normalizeSearch(text: String): String =
    java.text.Normalizer.normalize(text.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^a-z0-9@_.\\- ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
