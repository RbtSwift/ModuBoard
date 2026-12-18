// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import java.util.Locale

/** Um item da Busca Global: categorias, ajustes (essenciais ou avançados), módulos e ações rápidas. */
data class ModuSearchItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val breadcrumb: String,
    val target: ModuSearchTarget,
    val isAdvanced: Boolean = false,
    val keywords: List<String> = emptyList(),
    val category: ModuCategory? = null,
) {
    /** Ícone mostrado no resultado: módulo, categoria ou glifo de ação. */
    val glyph: ModuGlyph
        get() = when (val t = target) {
            is ModuSearchTarget.Module -> moduModule(t.module).glyph
            is ModuSearchTarget.Category -> t.category.glyph
            else -> category?.glyph ?: ModuGlyph.SEARCH
        }
}

sealed interface ModuSearchTarget {
    data class Category(val category: ModuCategory) : ModuSearchTarget
    data class Module(val module: ModuModuleKey, val advanced: Boolean = false) : ModuSearchTarget
    data class Legacy(val destination: String) : ModuSearchTarget
    data object KeyboardTest : ModuSearchTarget
    data object ThemeStudio : ModuSearchTarget
    data object Onboarding : ModuSearchTarget
}

private fun advanced(
    id: String,
    title: String,
    subtitle: String,
    category: ModuCategory,
    keywords: List<String>,
) = ModuSearchItem(
    "adv_$id",
    title,
    subtitle,
    "Início › ${category.title} › Ajustes avançados",
    ModuSearchTarget.Category(category),
    isAdvanced = true,
    keywords = keywords + categoryKeywords(category).take(3),
    category = category,
)

private fun essential(
    id: String,
    title: String,
    subtitle: String,
    category: ModuCategory,
    keywords: List<String>,
) = ModuSearchItem(
    "set_$id",
    title,
    subtitle,
    "Início › ${category.title}",
    ModuSearchTarget.Category(category),
    keywords = keywords + categoryKeywords(category).take(3),
    category = category,
)

private val emojiEssentials = listOf(
    essential(
        "emojis_key", "Tecla dedicada de emoji", "Mostra a tecla de emoji na fileira inferior",
        ModuCategory.EMOJIS, listOf("tecla", "emoji", "fileira", "barra inferior", "smile", "huh"),
    ),
    essential(
        "emojis_search", "Busca integrada de emojis", "Busque emojis digitando o nome em português",
        ModuCategory.EMOJIS, listOf("busca", "pesquisar", "procurar", "nome", "dicionario", "portugues", "gif"),
    ),
    essential(
        "emojis_suggestions", "Sugestões de emojis na barra", "Sugestões de emojis enquanto digita",
        ModuCategory.EMOJIS, listOf("sugestao", "sugestoes", "barra", "inline", "prever", "digitando"),
    ),
    essential(
        "emojis_skin_tone", "Tom de pele padrão", "Tom aplicado aos emojis de mão",
        ModuCategory.EMOJIS, listOf("tom", "pele", "cor", "mao", "hand", "skin", "negro", "claro"),
    ),
    essential(
        "emojis_font_scale", "Escala da fonte de emojis", "Tamanho dos emojis nas teclas",
        ModuCategory.EMOJIS, listOf("escala", "tamanho", "fonte", "zoom", "aumentar", "diminuir"),
    ),
)

private val emojiAdvanced = listOf(
    advanced(
        "emojis_versions", "Versões máximas do emoji", "Emojis que o teclado pode exibir",
        ModuCategory.EMOJIS, listOf("versoes", "versao", "maxima", "unicode", "android", "suporte", "emoji_max_sdk"),
    ),
    advanced(
        "emojis_ttf", "Fonte personalizada de emojis (.ttf)", "Escolher fonte .ttf ou .otf de emojis",
        ModuCategory.EMOJIS, listOf("fonte", "ttf", "otf", "fonte de emojis", "arquivo", "custom font", "emoji font"),
    ),
    advanced(
        "emojis_fit", "Ajustar emoji à tecla", "Redimensiona o emoji para caber na tecla",
        ModuCategory.EMOJIS, listOf("ajustar", "caber", "autosize", "fit", "tamanho da tecla", "autoscale"),
    ),
    advanced(
        "emojis_descriptions", "Descrições de emojis", "Descrição usada por leitor de tela e busca",
        ModuCategory.EMOJIS, listOf("descricao", "descricoes", "acessibilidade", "leitor de tela", "nomes"),
    ),
    advanced(
        "emojis_abc_after", "Voltar ao alfabético após emoji", "Ao escolher um emoji, volta para as letras",
        ModuCategory.EMOJIS, listOf("alfabetico", "voltar", "letras", "abc", "depois", "emoji"),
    ),
    advanced(
        "emojis_bottom_layout", "Layout da linha inferior de emojis", "Desenho das categorias e ações do painel",
        ModuCategory.EMOJIS, listOf("layout", "linha inferior", "bottom row", "categorias", "painel", "emoji bottom"),
    ),
)

private val toolbarEssentials = listOf(
    essential(
        "toolbar_mode", "Modo da barra superior", "Teclas + sugestões, apenas teclas, apenas sugestões ou oculta",
        ModuCategory.TOP_BAR, listOf("modo", "barra", "toolbar", "sugestoes", "teclas", "oculta", "expandable", "hidden"),
    ),
    essential(
        "toolbar_keys", "Escolher e ordenar teclas da barra", "Ative, desative e reordene as teclas com ícone e nome",
        ModuCategory.TOP_BAR, listOf("teclas", "ordenar", "reordenar", "ativar", "desativar", "toolbar keys", "subir", "descer"),
    ),
    essential(
        "pinned_toolbar_keys", "Teclas fixadas", "Teclas sempre visíveis junto das sugestões",
        ModuCategory.TOP_BAR, listOf("fixadas", "fixar", "pinned", "fixas", "sugestoes", "pin"),
    ),
    essential(
        "toolbar_hiding_global", "Ocultar barra globalmente", "Barra escondida em todos os apps",
        ModuCategory.TOP_BAR, listOf("ocultar", "esconder", "global", "todos os apps", "hiding", "hidden"),
    ),
)

private val toolbarAdvanced = listOf(
    advanced(
        "toolbar_quick_pin", "Fixar rapidamente", "Pressão longa na tecla fixa ou desafixa",
        ModuCategory.TOP_BAR, listOf("fixar", "rapidamente", "quick pin", "pressao longa", "long press"),
    ),
    advanced(
        "toolbar_auto_show", "Mostrar a barra automaticamente", "Mostra a barra ao digitar",
        ModuCategory.TOP_BAR, listOf("mostrar", "auto show", "automaticamente", "aparecer"),
    ),
    advanced(
        "toolbar_auto_hide", "Ocultar a barra automaticamente", "Esconde a barra sem uso",
        ModuCategory.TOP_BAR, listOf("ocultar", "auto hide", "automaticamente", "esconder"),
    ),
    advanced(
        "toolbar_direction", "Direção variável da barra", "Ajusta o sentido da barra ao idioma",
        ModuCategory.TOP_BAR, listOf("direcao", "sentido", "variável", "variable", "rtl", "arabe"),
    ),
    advanced(
        "toolbar_hw_keyboard", "Barra apenas com teclado físico", "Exibe a barra somente com teclado Bluetooth ou USB",
        ModuCategory.TOP_BAR, listOf("teclado fisico", "hardware", "bluetooth", "usb", "apenas"),
    ),
    advanced(
        "toolbar_custom_codes", "Personalizar códigos das teclas", "Código do Android enviado por cada tecla da barra",
        ModuCategory.TOP_BAR, listOf("codigos", "codigo", "keycode", "custom key codes", "atalho", "android code"),
    ),
)

private val appearanceEssentials = listOf(
    essential(
        "appearance_mode", "Aparência do aplicativo", "Sistema, claro ou escuro",
        ModuCategory.APPEARANCE_THEMES, listOf("claro", "escuro", "sistema", "modo", "tema", "diurno", "noturno", "light", "dark"),
    ),
    essential(
        "appearance_my_themes", "Meus temas", "Temas salvos com prévia, editar e excluir",
        ModuCategory.APPEARANCE_THEMES, listOf("meus temas", "tema salvo", "meu tema", "galeria", "aplicar", "excluir"),
    ),
    essential(
        "appearance_presets", "Temas prontos", "Padrão, AMOLED, Material Dinâmico e mais",
        ModuCategory.APPEARANCE_THEMES, listOf("preset", "pronto", "amoled", "preto", "preto puro", "material", "adwaita", "rosa", "oceano"),
    ),
    essential(
        "appearance_studio", "Estúdio de Temas", "Criar, editar e exportar .modutheme",
        ModuCategory.APPEARANCE_THEMES, listOf("estudio", "criar tema", "editor", "modutheme", "exportar", "importar", "cores"),
    ),
)

private val appearanceAdvanced = listOf(
    advanced(
        "appearance_borders", "Bordas das teclas", "Delimita as teclas no teclado real",
        ModuCategory.APPEARANCE_THEMES, listOf("bordas", "borda", "delimitar", "contorno", "key borders", "teclas"),
    ),
    advanced(
        "appearance_bg_image", "Imagem de fundo (foto)", "Foto de fundo do teclado, retrato e paisagem",
        ModuCategory.APPEARANCE_THEMES, listOf("imagem", "foto", "fundo", "background", "paisagem", "retrato", "wallpaper", "galeria"),
    ),
    advanced(
        "appearance_bg_dim", "Escurecer fundo e opacidade das teclas", "Escurecimento da foto e transparência das teclas",
        ModuCategory.APPEARANCE_THEMES, listOf("escurecer", "dim", "opacidade", "transparencia", "alpha", "fundo"),
    ),
    advanced(
        "appearance_night_colors", "Cores claro e noturno separadas", "Paleta noturna quando o sistema escurece",
        ModuCategory.APPEARANCE_THEMES, listOf("cores", "noturno", "dia", "noite", "separadas", "paleta"),
    ),
    advanced(
        "appearance_navbar", "Cor da barra de navegação", "Acompanha a cor do tema no teclado",
        ModuCategory.APPEARANCE_THEMES, listOf("barra de navegacao", "navbar", "cor", "navegacao"),
    ),
    advanced(
        "appearance_custom_font", "Fonte personalizada do teclado", "Escolher arquivo .ttf ou .otf",
        ModuCategory.APPEARANCE_THEMES, listOf("fonte", "ttf", "otf", "fonte personalizada", "custom font"),
    ),
    advanced(
        "appearance_font_scale", "Escalas de fonte do teclado e das dicas", "Tamanho do texto nas teclas e nas dicas",
        ModuCategory.APPEARANCE_THEMES, listOf("escala", "fonte", "tamanho", "dicas", "hints", "aumentar"),
    ),
    advanced(
        "appearance_shift_icon", "Ícone de shift deslocado", "Posição alternativa do ícone de shift",
        ModuCategory.APPEARANCE_THEMES, listOf("shift", "icone", "deslocado", "posicao"),
    ),
    advanced(
        "appearance_custom_icons", "Personalizar ícones", "Escolher o desenho de cada tecla",
        ModuCategory.APPEARANCE_THEMES, listOf("icones", "icone", "desenho", "tecla", "custom icons"),
    ),
    advanced(
        "appearance_space_text", "Texto da barra de espaço", "Rótulo exibido na tecla de espaço",
        ModuCategory.APPEARANCE_THEMES, listOf("texto", "barra de espaco", "espaco", "rotulo", "space"),
    ),
)

private val languageEssentials = listOf(
    essential("lang_active", "Idiomas ativos", "Trocar layout principal e desativar idiomas", ModuCategory.LANGUAGES, listOf("idiomas ativos", "ativo", "trocar idioma", "layout", "subtype")),
    essential("lang_add", "Adicionar idioma", "Ativar um novo idioma no teclado", ModuCategory.LANGUAGES, listOf("adicionar idioma", "novo idioma", "ativar", "baixar")),
)

private val keyboardEssentials = listOf(
    essential("kbd_height", "Altura do teclado", "Ajuste o tamanho vertical das teclas", ModuCategory.KEYBOARD_LAYOUT, listOf("altura", "height", "tamanho", "escala", "teclado", "maior", "menor")),
    essential("kbd_number_row", "Linha numérica", "Números sempre visíveis acima das letras", ModuCategory.KEYBOARD_LAYOUT, listOf("linha numerica", "numeros", "number row", "numerica")),
    essential("kbd_popup", "Pop-up ao pressionar tecla", "Caracteres alternativos ao segurar uma tecla", ModuCategory.KEYBOARD_LAYOUT, listOf("popup", "pop-up", "dicas", "segurar", "pressao")),
    essential("kbd_vibrate", "Vibrar ao pressionar tecla", "Retorno tátil em cada toque", ModuCategory.KEYBOARD_LAYOUT, listOf("vibrar", "vibracao", "haptic", "toque", "feedback")),
    essential("kbd_sound", "Som ao pressionar tecla", "Clique sonoro em cada toque", ModuCategory.KEYBOARD_LAYOUT, listOf("som", "clique", "volume", "sound", "audio")),
)

private val typingEssentials = listOf(
    essential("typing_autocorrect", "Autocorreção", "Corrige palavras enquanto você digita", ModuCategory.TYPING_CORRECTION, listOf("autocorrecao", "corrigir", "correcao", "autocorrect")),
    essential("typing_confidence", "Confiança da autocorreção", "Modesta, agressiva ou muito agressiva", ModuCategory.TYPING_CORRECTION, listOf("confianca", "agressiva", "modesta", "sensibilidade")),
    essential("typing_backspace", "Backspace desfaz autocorreção", "Reverte a correção antes de apagar", ModuCategory.TYPING_CORRECTION, listOf("backspace", "apagar", "desfazer", "reverter")),
    essential("typing_double_space", "Espaço duplo vira ponto", "Dois espaços viram ponto e espaço", ModuCategory.TYPING_CORRECTION, listOf("espaco duplo", "ponto final", "periodo")),
    essential("typing_suggestions", "Sugestões de palavras", "Barra de sugestões enquanto digita", ModuCategory.TYPING_CORRECTION, listOf("sugestoes", "barra", "palavras", "previsao", "suggestion")),
    essential("typing_spellcheck", "Corretor ortográfico", "Sublinha e sugere correções", ModuCategory.TYPING_CORRECTION, listOf("corretor", "ortografico", "spellcheck", "sublinhado")),
)

private val dictionaryEssentials = listOf(
    essential("dict_backup", "Backup .modubackup", "Exportar e restaurar todas as preferências", ModuCategory.DICTIONARIES_BACKUP, listOf("backup", "modubackup", "exportar", "restaurar", "restore")),
    essential("dict_personal", "Dicionário pessoal", "Listar, adicionar e excluir palavras por idioma", ModuCategory.DICTIONARIES_BACKUP, listOf("dicionario pessoal", "palavras", "personal dictionary")),
    essential("dict_manager", "Gerenciador de dicionários .dict", "Disponíveis, principal e adicionais", ModuCategory.DICTIONARIES_BACKUP, listOf("dicionarios", "dict", "baixar", "principal", "gerenciador")),
)

private val systemEssentials = listOf(
    essential("system_version", "Versão do ModuBoard", "Número da versão e código de build", ModuCategory.SYSTEM_ABOUT, listOf("versao", "version", "build", "atualizacao")),
    essential("system_license", "Licença", "GPLv3, Apache 2.0 e CC-BY-SA 4.0", ModuCategory.SYSTEM_ABOUT, listOf("licenca", "gpl", "apache", "creditos")),
    essential("system_log", "Salvar log", "Exportar o log do teclado para um arquivo", ModuCategory.SYSTEM_ABOUT, listOf("log", "salvar log", "depuracao", "debug", "arquivo")),
)

private fun categoryEssentials(category: ModuCategory): List<ModuSearchItem> = when (category) {
    ModuCategory.EMOJIS -> emojiEssentials
    ModuCategory.TOP_BAR -> toolbarEssentials
    ModuCategory.APPEARANCE_THEMES -> appearanceEssentials
    ModuCategory.LANGUAGES -> languageEssentials
    ModuCategory.KEYBOARD_LAYOUT -> keyboardEssentials
    ModuCategory.TYPING_CORRECTION -> typingEssentials
    ModuCategory.DICTIONARIES_BACKUP -> dictionaryEssentials
    ModuCategory.SYSTEM_ABOUT -> systemEssentials
}

private fun categoryAdvancedItems(category: ModuCategory): List<ModuSearchItem> = when (category) {
    ModuCategory.EMOJIS -> emojiAdvanced
    ModuCategory.TOP_BAR -> toolbarAdvanced
    ModuCategory.APPEARANCE_THEMES -> appearanceAdvanced
    ModuCategory.LANGUAGES -> listOf(
        advanced("lang_numrow", "Linha numérica localizada por idioma", "Usar os numerais do idioma ativo no alfabeto", category, listOf("numerica", "localizada", "idioma", "numerais")),
        advanced("lang_layout", "Layout principal por idioma", "QWERTY, AZERTY, QWERTZ, Dvorak, Colemak ou personalizado", category, listOf("layout", "teclado", "qwerty", "azerty", "qwertz", "dvorak", "colemak", "trocar layout")),
    )
    ModuCategory.KEYBOARD_LAYOUT -> listOf(
        advanced("layout_spacing", "Altura da linha inferior e espaçamentos", "Espaçamento lateral, inferior e entre teclas", category, listOf("espacamento", "linha inferior", "lateral", "padding", "gap")),
        advanced("layout_secondary", "Layouts secundários e personalizados", "Símbolos, d-pad, telefone, numérico e criar layout", category, listOf("simbolos", "d-pad", "telefone", "criar layout", "carregar", "excluir", "numerico", "custom layout")),
        advanced("layout_return", "Voltar ao alfabético após símbolos e números", "Retorna às letras ao dar espaço", category, listOf("alfabetico", "simbolo", "numerico", "voltar")),
        advanced("layout_longpress", "Tempo de pressão longa", "Duração para abrir dicas e pop-ups", category, listOf("pressao longa", "long press", "timeout", "duracao")),
    )
    ModuCategory.TYPING_CORRECTION -> listOf(
        advanced("typing_advanced", "Mais autocorreção, capitalizadas e sugestão central", "Ajuste fino do comportamento das sugestões", category, listOf("mais correcao", "capitalizadas", "shift", "central", "sempre", "sugestao")),
        advanced("typing_url", "Detecção de URLs e sugestões de pontuação", "Reconhece links e sugere pontuação", category, listOf("url", "urls", "link", "web", "pontuacao", "ponto final")),
        advanced("typing_double_space", "Ponto final com espaço duplo", "Dois espaços viram ponto e espaço", category, listOf("espaco duplo", "ponto final", "periodo", "double space")),
    )
    ModuCategory.DICTIONARIES_BACKUP -> listOf(
        advanced("dict_personalized", "Usar dicionários personalizados", "Aprender palavras do seu uso", category, listOf("dicionario personalizado", "aprender", "palavras")),
        advanced("dict_auto_add", "Adicionar palavras automaticamente", "Salva palavras novas no dicionário pessoal", category, listOf("adicionar", "automatico", "palavra", "aprender")),
        advanced("dict_weight", "Peso das palavras pessoais", "Ajuste fino no dicionário pessoal do idioma", category, listOf("peso", "prioridade", "weight", "dicionario")),
        advanced("dict_clear", "Limpar palavras aprendidas", "Remove as palavras do dicionário pessoal", category, listOf("limpar", "palavras", "aprendidas", "remover", "dicionario")),
        advanced("dict_zip", "Backup .zip do HeliBoard", "Compatibilidade: preferências, dicionários, layouts e fontes", category, listOf("heliboard", "compatibilidade", "zip", "dict", "dicionarios", "importar", "exportar")),
    )
    ModuCategory.SYSTEM_ABOUT -> listOf(
        advanced("system_debug", "Modo depuração", "Mostra detalhes internos do teclado", category, listOf("depuracao", "debug", "log", "detalhes")),
        advanced("system_multitouch", "Multitoque não distinto", "Força multitoque em aparelhos antigos", category, listOf("multitoque", "multitouch", "toque", "forcar")),
        advanced("system_sliding_preview", "Prévia de deslize", "Mostra a prévia da trilha ao deslizar", category, listOf("deslize", "previa", "sliding", "trilha")),
        advanced("system_suggestions_info", "Informações das sugestões", "Mostra detalhes internos das sugestões", category, listOf("sugestoes", "informacoes", "debug", "detalhes")),
        advanced("system_onboarding", "Abrir Onboarding novamente", "Reabrir boas-vindas e ativação em 3 passos", category, listOf("assistente", "onboarding", "boas-vindas", "ativacao", "configuracao inicial")),
        advanced("system_dynamic_dicts", "Exportar dicionários dinâmicos", "Depuração avançada de dicionários", category, listOf("dicionarios dinamicos", "exportar", "depuracao")),
    )
}

fun moduSearchIndex(): List<ModuSearchItem> = buildList {
    add(
        ModuSearchItem(
            "act_test_keyboard",
            "Testar Teclado",
            "Campo de texto isolado com o teclado e o Slot Superior de IA",
            "Ação rápida",
            ModuSearchTarget.KeyboardTest,
            keywords = listOf("testar", "teclado", "ime", "previa", "digitar", "slot", "ia", "experimentar"),
        )
    )
    add(
        ModuSearchItem(
            "act_theme_studio",
            "Estúdio de Temas",
            "Editor de cores, foto, opacidade e .modutheme",
            "Aparência & Temas",
            ModuSearchTarget.ThemeStudio,
            keywords = listOf(
                "tema", "modutheme", "cores", "estudio", "personalizar", "accent", "trilha",
                "foto", "imagem", "background", "criar tema",
            ),
            category = ModuCategory.APPEARANCE_THEMES,
        )
    )
    add(
        ModuSearchItem(
            "act_onboarding",
            "Reabrir assistente de configuração",
            "Boas-vindas e ativação em 3 passos",
            "Sistema & Sobre",
            ModuSearchTarget.Onboarding,
            keywords = listOf("assistente", "onboarding", "boas-vindas", "ativacao", "configuracao inicial", "wizard"),
            category = ModuCategory.SYSTEM_ABOUT,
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
                category = category,
            )
        )
        categoryEssentials(category).forEach { add(it) }
        categoryAdvancedItems(category).forEach { add(it) }
    }

    ModuModules.forEach { module ->
        add(
            ModuSearchItem(
                "mod_${module.key.id}",
                module.title,
                module.description,
                "Módulos › ${module.title}",
                ModuSearchTarget.Module(module.key),
                keywords = moduleKeywords(module.key),
            )
        )
    }
    moduModuleSearchItems().forEach { add(it) }
}

/**
 * Itens essenciais e avançados dos 4 módulos de produtividade (Fase 6).
 * Itens avançados abrem o módulo já com a sanfona "Ajustes avançados" expandida.
 */
fun moduModuleSearchItems(): List<ModuSearchItem> {
    fun categoryOf(module: ModuModuleKey): ModuCategory = when (module) {
        ModuModuleKey.CLIPBOARD -> ModuCategory.DICTIONARIES_BACKUP
        ModuModuleKey.CURSOR_TOUCHPAD -> ModuCategory.KEYBOARD_LAYOUT
        ModuModuleKey.TEXT_EXPANDER -> ModuCategory.TYPING_CORRECTION
        ModuModuleKey.MULTILINGUAL -> ModuCategory.LANGUAGES
        else -> ModuCategory.SYSTEM_ABOUT
    }

    fun item(
        id: String,
        title: String,
        subtitle: String,
        module: ModuModuleKey,
        advanced: Boolean,
        keywords: List<String>,
    ) = ModuSearchItem(
        id,
        title,
        subtitle,
        "Módulos › ${moduModule(module).title}" + if (advanced) " › Ajustes avançados" else "",
        ModuSearchTarget.Module(module, advanced),
        isAdvanced = advanced,
        keywords = keywords + listOf(moduModule(module).title.lowercase(), "modulo", "modulos"),
        category = categoryOf(module),
    )

    return listOf(
        // Área de transferência
        item("mod_clipboard_retention", "Tempo de retenção do histórico", "5 min, 30 min, 2 horas ou sem limite", ModuModuleKey.CLIPBOARD, false,
            listOf("area de transferencia", "area de transferência", "clipboard", "retencao", "retenção", "historico", "minutos", "horas", "sem limite", "colar", "copiado")),
        item("mod_clipboard_pinned", "Manter itens fixados", "Fixados aparecem no topo do histórico", ModuModuleKey.CLIPBOARD, false,
            listOf("area de transferencia", "clipboard", "fixados", "fixar", "pinned", "manter", "topo")),
        item("mod_clipboard_files", "Imagens e arquivos no histórico", "Guardar imagens e arquivos copiados", ModuModuleKey.CLIPBOARD, false,
            listOf("imagens", "arquivos", "clipboard", "area de transferencia", "tamanho", "mb")),
        item("mod_clipboard_suggest", "Sugerir conteúdo copiado", "Mostrar o copiado na barra de sugestões", ModuModuleKey.CLIPBOARD, false,
            listOf("sugerir", "sugestao", "clipboard", "copiado", "barra de sugestoes")),
        item("mod_clipboard_abc", "Voltar ao alfabético após colar", "Fecha o painel de clipboard depois de colar", ModuModuleKey.CLIPBOARD, false,
            listOf("alfabetico", "colar", "abc", "clipboard", "depois")),
        item("mod_clipboard_keys", "Teclas da barra de área de transferência", "Ativar, reordenar e restaurar as teclas do clipboard", ModuModuleKey.CLIPBOARD, true,
            listOf("barra de clipboard", "teclas", "ordenar", "reordenar", "clipboard toolbar", "barra de area de transferencia", "restaurar padrao")),
        item("mod_clipboard_bottom", "Layout da linha inferior do clipboard", "Padrão ou com tecla de ação", ModuModuleKey.CLIPBOARD, true,
            listOf("layout", "linha inferior", "clipboard", "bottom row", "clip bottom", "barra de clipboard")),

        // Cursor & touchpad
        item("mod_cursor_horizontal", "Deslize horizontal na barra de espaço", "Mover cursor, trocar idioma, numérico ou D-pad", ModuModuleKey.CURSOR_TOUCHPAD, false,
            listOf("cursor", "touchpad", "deslize na barra", "barra de espaco", "horizontal", "mover cursor", "swipe")),
        item("mod_cursor_vertical", "Deslize vertical na barra de espaço", "Modo touchpad, ocultar teclado e mais", ModuModuleKey.CURSOR_TOUCHPAD, false,
            listOf("cursor", "touchpad", "deslize na barra", "vertical", "ocultar teclado", "swipe")),
        item("mod_cursor_delete", "Deslizar na tecla apagar", "Apagar palavras inteiras ou letra por letra", ModuModuleKey.CURSOR_TOUCHPAD, false,
            listOf("apagar", "delete", "backspace", "palavras", "cursor", "deslizar")),
        item("mod_cursor_dpad", "Tecla D-pad", "Mostrar a tecla de setas na fileira inferior", ModuModuleKey.CURSOR_TOUCHPAD, false,
            listOf("dpad", "d-pad", "setas", "cursor", "tecla")),
        item("mod_cursor_hide", "Ocultar teclado ao deslizar para baixo", "Deslize para baixo na barra fecha o teclado", ModuModuleKey.CURSOR_TOUCHPAD, false,
            listOf("ocultar teclado", "deslizar", "barra", "hide keyboard", "cursor")),
        item("mod_cursor_distance", "Distância do deslize de idioma", "Sensibilidade do deslize na barra de espaço", ModuModuleKey.CURSOR_TOUCHPAD, true,
            listOf("sensibilidade", "distancia", "deslize", "idioma", "cursor", "swipe distance")),
        item("mod_cursor_sensitivity", "Sensibilidade do touchpad", "Velocidade do cursor no modo touchpad", ModuModuleKey.CURSOR_TOUCHPAD, true,
            listOf("sensibilidade", "touchpad", "cursor", "velocidade", "modo touchpad")),
        item("mod_cursor_edge", "Rolagem nas bordas do touchpad", "Rolar o texto deslizando na borda", ModuModuleKey.CURSOR_TOUCHPAD, true,
            listOf("rolagem", "bordas", "touchpad", "scroll", "edge", "cursor")),

        // Expansor de texto
        item("mod_expander_shortcuts", "Atalhos (Atalho → Frase)", "Criar, editar e excluir atalhos de expansão", ModuModuleKey.TEXT_EXPANDER, false,
            listOf("expansor", "atalho", "atalhos", "shortcut", "frase", "expansao", "text expander")),
        item("mod_expander_automatic", "Expansão automática de atalhos", "Digite o atalho e ele vira a frase completa", ModuModuleKey.TEXT_EXPANDER, false,
            listOf("expansor", "automatico", "atalho", "expansao", "frase")),
        item("mod_expander_timestamp", "Formato de data e hora (timestamp)", "Prévia ao vivo e chips de formatos prontos", ModuModuleKey.TEXT_EXPANDER, false,
            listOf("timestamp", "data e hora", "data", "hora", "formato", "expansor", "dd/mm/yyyy")),
        item("mod_expander_timestamp_reset", "Restaurar formato padrão de data/hora", "Volta para o formato de fábrica do motor", ModuModuleKey.TEXT_EXPANDER, true,
            listOf("timestamp", "data e hora", "restaurar", "padrao", "formato", "expansor")),

        // Modo multilíngue
        item("mod_multilingual_secondary", "Idiomas secundários simultâneos", "Digitar em vários idiomas ao mesmo tempo", ModuModuleKey.MULTILINGUAL, false,
            listOf("multilingue", "idiomas secundarios", "simultaneos", "secundario", "idioma extra", "multilingual")),
        item("mod_multilingual_switch_key", "Tecla de troca de idioma", "Mostrar a tecla de idioma na fileira inferior", ModuModuleKey.MULTILINGUAL, false,
            listOf("multilingue", "trocar idioma", "language switch", "tecla", "idioma")),
        item("mod_multilingual_behavior", "Comportamento da tecla de idioma", "Trocar idioma, outros teclados ou ambos", ModuModuleKey.MULTILINGUAL, false,
            listOf("multilingue", "trocar idioma", "comportamento", "input method", "ambos")),
        item("mod_multilingual_space", "Pressão longa na barra de espaço", "Segurar o espaço troca o idioma", ModuModuleKey.MULTILINGUAL, false,
            listOf("multilingue", "trocar idioma", "barra de espaco", "pressao longa", "idioma")),
        item("mod_multilingual_per_app", "Salvar idioma por aplicativo", "Cada app lembra o idioma usado", ModuModuleKey.MULTILINGUAL, false,
            listOf("multilingue", "idioma por app", "por aplicativo", "salvar idioma", "subtype")),
        item("mod_multilingual_clear", "Limpar idiomas secundários", "Voltar a digitar apenas no idioma principal", ModuModuleKey.MULTILINGUAL, true,
            listOf("multilingue", "limpar", "idiomas secundarios", "principal", "remover idioma")),

        // Digitação por deslize (Fase 7)
        item("mod_glide_library", "Biblioteca de deslize (.so)", "Status, carregar e remover a biblioteca nativa de gestos", ModuModuleKey.GLIDE_TYPING, false,
            listOf("deslize", "glide", "swipe", "trilha", "biblioteca .so", "biblioteca", ".so", "gesto", "gesture", "carregar biblioteca", "remover biblioteca")),
        item("mod_glide_trail", "Trilha do deslize", "Desenha o caminho do dedo sobre as teclas", ModuModuleKey.GLIDE_TYPING, false,
            listOf("deslize", "glide", "swipe", "trilha", "rastro", "caminho", "gesture trail")),
        item("mod_glide_preview", "Prévia flutuante da palavra", "Mostra a palavra reconhecida acima do dedo", ModuModuleKey.GLIDE_TYPING, false,
            listOf("deslize", "glide", "previa", "flutuante", "palavra", "preview", "gesture")),
        item("mod_glide_dynamic", "Prévia dinâmica do deslize", "Segue a preferência de animações do sistema", ModuModuleKey.GLIDE_TYPING, false,
            listOf("deslize", "previa", "dinamica", "animacao", "dynamic preview", "gesture")),
        item("mod_glide_space", "Espaço automático no deslize", "Adiciona espaço antes e depois da palavra deslizada", ModuModuleKey.GLIDE_TYPING, false,
            listOf("deslize", "espaco", "automatico", "autospace", "swipe", "gesture")),
        item("mod_glide_space_aware", "Respeitar espaços entre palavras", "Não adiciona espaço onde já existe um", ModuModuleKey.GLIDE_TYPING, false,
            listOf("deslize", "espaco", "respeitar", "space aware", "gesture")),
        item("mod_glide_fadeout", "Duração da trilha do deslize", "Tempo até a trilha desaparecer", ModuModuleKey.GLIDE_TYPING, true,
            listOf("deslize", "trilha", "duracao", "fade", "tempo", "fadeout", "gesture")),
        item("mod_glide_cooldown", "Intervalo de digitação rápida", "Pausa mínima antes de aceitar um deslize", ModuModuleKey.GLIDE_TYPING, true,
            listOf("deslize", "intervalo", "cooldown", "digitacao rapida", "pausa", "gesture")),

        // Teclas pop-up & símbolos (Fase 7)
        item("mod_popup_more", "Mais teclas pop-up", "Apenas do layout, variantes comuns ou todas", ModuModuleKey.KEY_POPUPS, false,
            listOf("pop-up", "popup", "popups", "mais teclas", "simbolos", "variantes", "acentos", "diacriticos")),
        item("mod_popup_hints_popup", "Dicas nas teclas de pop-up", "Rótulos menores dentro dos pop-ups", ModuModuleKey.KEY_POPUPS, false,
            listOf("pop-up", "popup", "dicas", "rotulos", "simbolos", "hints")),
        item("mod_popup_order", "Ordem das teclas pop-up", "Reordenar e ligar as fontes de símbolos", ModuModuleKey.KEY_POPUPS, false,
            listOf("pop-up", "popup", "ordem", "ordenar", "subir", "descer", "simbolos", "acentos", "numeros", "layout", "popup order")),
        item("mod_popup_hint_order", "Ordem das dicas nas teclas", "Escolher qual fonte aparece como dica", ModuModuleKey.KEY_POPUPS, false,
            listOf("pop-up", "popup", "dicas", "ordem", "hint source", "simbolos", "acentos", "rotulos")),
        item("mod_popup_redundant", "Remover pop-ups redundantes", "Evita repetir a própria letra no pop-up", ModuModuleKey.KEY_POPUPS, false,
            listOf("pop-up", "popup", "redundante", "remover", "repetir", "letra")),
        item("mod_popup_tld", "Domínios .com e .br na tecla de ponto", "Sugere sufixos de site ao digitar endereços", ModuModuleKey.KEY_POPUPS, false,
            listOf("pop-up", "popup", "dominio", "tld", ".com", ".br", "url", "site", "ponto")),
        item("mod_popup_on", "Pop-up ao segurar a tecla", "Abre as variantes com pressão longa", ModuModuleKey.KEY_POPUPS, true,
            listOf("pop-up", "popup", "segurar", "pressao longa", "long press", "variantes")),
        item("mod_popup_hint_scale", "Tamanho das dicas nas teclas", "Escala das letras secundárias", ModuModuleKey.KEY_POPUPS, true,
            listOf("pop-up", "popup", "dicas", "tamanho", "escala", "fonte", "hints", "simbolos")),

        // Teclado dividido & uma mão (Fase 7)
        item("mod_split_one_hand", "Modo uma mão", "Encosta o teclado na lateral escolhida", ModuModuleKey.SPLIT_KEYBOARD, false,
            listOf("uma mao", "uma mão", "one hand", "one handed", "ergonomico", "dividido", "lateral")),
        item("mod_split_side", "Lado do modo uma mão", "Esquerda ou direita", ModuModuleKey.SPLIT_KEYBOARD, false,
            listOf("uma mao", "lado", "esquerda", "direita", "gravity", "one handed")),
        item("mod_split_one_hand_scale", "Largura do modo uma mão", "Tamanho do teclado compacto", ModuModuleKey.SPLIT_KEYBOARD, false,
            listOf("uma mao", "largura", "escala", "tamanho", "compacto", "one handed")),
        item("mod_split_portrait", "Teclado dividido em retrato", "Duas metades com espaço no centro", ModuModuleKey.SPLIT_KEYBOARD, false,
            listOf("dividido", "split", "retrato", "duas metades", "dividir teclado", "ergonomico")),
        item("mod_split_spacer", "Espaçador central do dividido (retrato)", "Largura da área vazia entre as metades", ModuModuleKey.SPLIT_KEYBOARD, false,
            listOf("dividido", "split", "espacador", "espaco central", "divisor", "retrato", "largura")),
        item("mod_split_landscape", "Teclado dividido em paisagem", "Útil em telas largas e tablets", ModuModuleKey.SPLIT_KEYBOARD, false,
            listOf("dividido", "split", "paisagem", "landscape", "tablet", "tela larga")),
        item("mod_split_spacer_landscape", "Espaçador central do dividido (paisagem)", "Largura da área vazia entre as metades", ModuModuleKey.SPLIT_KEYBOARD, false,
            listOf("dividido", "split", "espacador", "espaco central", "paisagem", "landscape", "largura")),
        item("mod_split_folded", "Dividir em aparelhos dobráveis", "Metade em cada tela", ModuModuleKey.SPLIT_KEYBOARD, true,
            listOf("dividido", "split", "dobravel", "folded", "fold", "dobrado")),

        // Privacidade & incógnito (Fase 7)
        item("mod_privacy_mode", "Modo incógnito", "Não aprende nem salva o que você digita", ModuModuleKey.PRIVACY_INCOGNITO, false,
            listOf("privacidade", "incognito", "anonimo", "anonima", "privacy", "sem rastro", "nao aprender")),
        item("mod_privacy_learning", "Aprender palavras digitadas", "Usa um histórico personalizado nas sugestões", ModuModuleKey.PRIVACY_INCOGNITO, false,
            listOf("privacidade", "aprender palavras", "aprendizado", "historico", "sugestoes", "personalizado", "personalized dicts")),
        item("mod_privacy_autoadd", "Adicionar palavras automaticamente", "Salva palavras novas no dicionário pessoal", ModuModuleKey.PRIVACY_INCOGNITO, false,
            listOf("privacidade", "adicionar", "automatico", "dicionario pessoal", "aprender")),
        item("mod_privacy_contacts", "Usar dicionário de contatos", "Sugere nomes da sua agenda", ModuModuleKey.PRIVACY_INCOGNITO, false,
            listOf("privacidade", "contatos", "agenda", "nomes", "contacts", "permissao")),
        item("mod_privacy_apps", "Sugerir nomes de aplicativos", "Usa os apps instalados como dicionário", ModuModuleKey.PRIVACY_INCOGNITO, false,
            listOf("privacidade", "aplicativos", "apps", "nomes", "dicionario")),
        item("mod_privacy_clear_words", "Limpar palavras aprendidas", "Remove as palavras do dicionário pessoal", ModuModuleKey.PRIVACY_INCOGNITO, false,
            listOf("privacidade", "limpar", "palavras", "aprendidas", "dicionario", "historico", "remover")),
        item("mod_privacy_clear_clip", "Limpar histórico da área de transferência", "Mantém os itens fixados", ModuModuleKey.PRIVACY_INCOGNITO, false,
            listOf("privacidade", "limpar", "clipboard", "area de transferencia", "historico", "copiado")),
        item("mod_privacy_offensive", "Bloquear palavras ofensivas", "Evita sugestões ofensivas", ModuModuleKey.PRIVACY_INCOGNITO, true,
            listOf("privacidade", "ofensivas", "bloquear", "palavroes", "sugestoes")),
        item("mod_privacy_bigram", "Prever a próxima palavra", "Usa pares de palavras aprendidos no aparelho", ModuModuleKey.PRIVACY_INCOGNITO, true,
            listOf("privacidade", "prever", "proxima palavra", "bigram", "aprendizado", "sugestoes")),

        // Teclado físico (Fase 7)
        item("mod_physical_support", "Suporte a teclado físico", "Bluetooth ou USB conectado", ModuModuleKey.PHYSICAL_KEYBOARD, false,
            listOf("teclado fisico", "hardware", "bluetooth", "usb", "teclado externo", "physical keyboard")),
        item("mod_physical_toolbar", "Só a barra superior com teclado físico", "Esconde as teclas na tela e mantém sugestões", ModuModuleKey.PHYSICAL_KEYBOARD, false,
            listOf("teclado fisico", "barra superior", "toolbar", "hardware", "esconder teclas", "sugestoes")),
        item("mod_physical_emoji", "Alt + tecla abre emojis", "Atalho de emoji no teclado externo", ModuModuleKey.PHYSICAL_KEYBOARD, false,
            listOf("teclado fisico", "alt", "emoji", "atalho", "hardware")),
        item("mod_physical_android", "Configurações de teclado físico do Android", "Layout, idioma e atalhos definidos pelo sistema", ModuModuleKey.PHYSICAL_KEYBOARD, true,
            listOf("teclado fisico", "android", "layout", "idioma", "atalhos", "configuracoes do sistema")),
        item("mod_physical_suggestions", "Sugestões com teclado físico", "Mostra a barra de sugestões ao digitar no hardware", ModuModuleKey.PHYSICAL_KEYBOARD, true,
            listOf("teclado fisico", "sugestoes", "barra", "hardware", "previsao")),
    )
}

fun categoryKeywords(category: ModuCategory): List<String> = when (category) {
    ModuCategory.LANGUAGES -> listOf(
        "idioma", "idiomas", "portugues", "ingles", "espanhol", "frances", "qwerty", "azerty", "qwertz",
        "colemak", "dvorak", "layout", "subtype", "multilingue", "teclado", "language",
    )
    ModuCategory.KEYBOARD_LAYOUT -> listOf(
        "altura", "height", "linha numerica", "numero", "numero row", "popup", "vibrar", "vibracao", "som", "volume",
        "pressao", "espacamento", "teclas", "layout personalizado", "simbolos", "teclado", "layout",
    )
    ModuCategory.TYPING_CORRECTION -> listOf(
        "correcao", "autocorrecao", "sugestoes", "backspace", "ofensivas", "ponto final", "espaco",
        "ortografico", "url", "pontuacao", "escrever", "typing", "digitacao",
    )
    ModuCategory.APPEARANCE_THEMES -> listOf(
        "aparencia", "claro", "escuro", "sistema", "amoled", "preto", "material", "bordas", "icones",
        "estilo", "tema", "temas", "fundo", "foto", "imagem", "fonte", "cores", "modutheme",
        "wallpaper", "background", "theme",
    )
    ModuCategory.EMOJIS -> listOf(
        "emoji", "emojis", "tom de pele", "busca", "sugestoes", "escala", "tecla dedicada", "unicode", "ttf",
        "versoes", "carinha", "smile", "emoticons", "skin tone",
    )
    ModuCategory.TOP_BAR -> listOf(
        "barra superior", "toolbar", "teclas", "fixadas", "pinned", "ordenar", "ocultar", "sugestoes",
        "modo", "top bar", "bar",
    )
    ModuCategory.DICTIONARIES_BACKUP -> listOf(
        "backup", "restaurar", "modubackup", "dicionario", "dicionarios", "pessoal", "palavra", "dict", "peso",
        "heliboard", "compatibilidade", "restore", "exportar",
    )
    ModuCategory.SYSTEM_ABOUT -> listOf(
        "sobre", "versao", "licenca", "gplv3", "heliboard", "github", "log", "depuracao", "debug",
        "multitoque", "assistente", "configuracao", "about", "version",
    )
}

private fun moduleKeywords(key: ModuModuleKey): List<String> = when (key) {
    ModuModuleKey.AI_ASSISTANT -> listOf(
        "gemini", "openai", "groq", "openrouter", "api", "prompt", "corrigir", "formalizar",
        "resumir", "traduzir", "slot superior", "modelo", "chave", "ia", "inteligencia artificial",
        "assistente", "ai", "chatgpt", "llm",
    )
    ModuModuleKey.CLIPBOARD -> listOf(
        "clipboard", "copiar", "colar", "historico", "fixados", "retencao", "imagens", "arquivos",
        "area de transferencia", "transferencia", "paste", "copy",
    )
    ModuModuleKey.CURSOR_TOUCHPAD -> listOf(
        "cursor", "touchpad", "barra de espaco", "d-pad", "apagar", "arrastar", "mover", "setas", "trackpad",
    )
    ModuModuleKey.TEXT_EXPANDER -> listOf(
        "atalho", "timestamp", "@@", "end", "frase", "expansor", "expandir", "data", "hora", "snippet", "text expander",
    )
    ModuModuleKey.MULTILINGUAL -> listOf(
        "idiomas", "simultaneos", "aplicativo", "troca", "multilingue", "multi-language", "bilingue",
    )
    ModuModuleKey.KEY_POPUPS -> listOf(
        "pop-ups", "popups", "tld", ".com", ".br", "moedas", "pontuacao", "dicas", "atalhos", "teclas",
    )
    ModuModuleKey.GLIDE_TYPING -> listOf(
        "glide", "gestos", "gesto", "trilha", "deslize", "deslizar", "swipe", "frases", "biblioteca",
        "deslizar para digitar", "gesture typing",
    )
    ModuModuleKey.SPLIT_KEYBOARD -> listOf(
        "split", "dividido", "dividir", "dobrado", "paisagem", "retrato", "divisor", "teclado dividido",
    )
    ModuModuleKey.PRIVACY_INCOGNITO -> listOf(
        "anonimo", "anonima", "incognito", "privacidade", "privacy", "contatos", "aprendizado", "sugestoes",
        "sem rastro",
    )
    ModuModuleKey.PHYSICAL_KEYBOARD -> listOf(
        "fisico", "bluetooth", "usb", "alt", "hardware", "teclado externo", "physical keyboard",
    )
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
                keywords.any { it == term } -> 1
                title.contains(term) -> 2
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

/** Sugestões rápidas dos chips da busca vazia. */
val moduSearchChips = listOf(
    "amoled", "foto", "versões máximas", "teclas fixadas", "códigos", "gemini", "deslize", "transferência", "backup",
)
