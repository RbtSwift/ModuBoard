// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import java.text.Normalizer
import java.util.Locale

/**
 * Um item pesquisável das configurações unificadas do ModuBoard.
 *
 * `route` é a tela nativa que contém o ajuste; a busca nunca abre telas legadas.
 */
data class ModuSearchEntry(
    val route: String,
    val screen: String,
    val title: String,
    val keywords: List<String> = emptyList(),
) {
    val haystack: String by lazy {
        normalizeSearch("$title $screen ${keywords.joinToString(" ")}")
    }
}

fun normalizeSearch(text: String): String {
    val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    val out = StringBuilder(decomposed.length)
    for (c in decomposed) {
        if (Character.getType(c) == Character.NON_SPACING_MARK.toInt()) continue
        out.append(c)
    }
    return out.toString().trim()
}

/**
 * Índice de todas as telas nativas do ModuBoard: Home (10 categorias), os 10 módulos
 * (com seus ajustes internos) e todos os itens de Extras.
 */
object ModuSearchIndex {
    private const val IDIOMAS = "Idiomas"
    private const val TYPING = "Digitação e Tamanho"
    private const val CORRECTION = "Correção e Sugestões"
    private const val APPEARANCE = "Aparência e Temas"
    private const val EMOJIS = "Emojis"
    private const val TOOLBAR = "Barra Superior"
    private const val MODULES = "Módulos"
    private const val MEMORY = "Dicionários e Memória"
    private const val EXTRAS = "Extras"
    private const val ABOUT = "Sobre"

    private fun entry(screen: String, title: String, vararg keywords: String): ModuSearchEntry {
        val route = ModuCategory.entries.first { it.title == screen }.route
        return ModuSearchEntry(route = route, screen = screen, title = title, keywords = keywords.toList())
    }

    private val homes = ModuCategory.entries.map {
        ModuSearchEntry(route = it.route, screen = it.group, title = it.title, keywords = it.keywords)
    }

    val all: List<ModuSearchEntry> = homes + listOf(
        /* ---------------------------------- Idiomas ---------------------------------- */
        entry(IDIOMAS, "Idiomas ativos", "ativar idioma", "desativar idioma", "subtipos"),
        entry(IDIOMAS, "Layout principal", "qwerty", "colemak", "dvorak", "layout do idioma"),
        entry(IDIOMAS, "Idioma secundário", "multilíngue", "segundo idioma"),
        entry(IDIOMAS, "Salvar idioma por aplicativo", "save subtype per app", "por app"),
        entry(IDIOMAS, "Tecla de troca de idioma", "globo", "language switch key"),
        entry(IDIOMAS, "Comportamento da tecla de troca", "trocar idioma", "outros métodos de entrada", "ambos"),
        entry(IDIOMAS, "Adicionar idioma", "novo idioma", "português", "inglês", "espanhol"),
        entry(IDIOMAS, "Gerenciar idiomas e layouts", "completo", "subtipos", "adicionar layout"),

        /* ------------------------------ Digitação e Tamanho ------------------------- */
        entry(TYPING, "Altura do teclado", "tamanho", "height scale"),
        entry(TYPING, "Altura da linha inferior", "bottom row"),
        entry(TYPING, "Espaçamento inferior", "padding"),
        entry(TYPING, "Espaçamento lateral", "padding lateral"),
        entry(TYPING, "Espaçamento entre teclas", "key gap", "bordas"),
        entry(TYPING, "Escala da fonte das teclas", "font scale", "tamanho do texto"),
        entry(TYPING, "Escala da fonte das dicas", "hint font", "dicas"),
        entry(TYPING, "Linha numérica", "números", "number row"),
        entry(TYPING, "Linha numérica localizada", "números locais", "localized number row"),
        entry(TYPING, "Dicas na linha numérica", "number row hints"),
        entry(TYPING, "Números nos símbolos", "number row in symbols"),
        entry(TYPING, "Som ao pressionar", "som", "sound", "clique"),
        entry(TYPING, "Volume do som das teclas", "volume"),
        entry(TYPING, "Vibração ao pressionar", "vibrar", "háptico"),
        entry(TYPING, "Duração da vibração", "ms", "vibration duration"),
        entry(TYPING, "Vibrar no Não Perturbe", "dnd", "não perturbe"),
        entry(TYPING, "Pop-up ao pressionar tecla", "preview", "popup"),
        entry(TYPING, "Tempo de pressão prolongada", "long press", "atraso"),

        /* ----------------------------- Correção e Sugestões ------------------------- */
        entry(CORRECTION, "Autocorreção", "corrigir", "autocorrect"),
        entry(CORRECTION, "Mais autocorreção", "agressiva"),
        entry(CORRECTION, "Nível de confiança da autocorreção", "threshold"),
        entry(CORRECTION, "Corrigir atalhos", "shortcuts"),
        entry(CORRECTION, "Corrigir palavras capitalizadas", "maiúsculas"),
        entry(CORRECTION, "Backspace desfaz a correção", "desfazer"),
        entry(CORRECTION, "Bloquear palavras ofensivas", "ofensivas", "palavrões"),
        entry(CORRECTION, "Ponto com dois espaços", "espaço duplo", "double space period"),
        entry(CORRECTION, "Espaço automático após pontuação", "autospace"),
        entry(CORRECTION, "Espaço automático após sugestão", "autospace"),
        entry(CORRECTION, "Espaço automático antes de gestos", "gesto", "deslize"),
        entry(CORRECTION, "Espaço automático após gestos", "gesto", "deslize"),
        entry(CORRECTION, "Shift remove o espaço automático", "maiúscula", "autospace"),
        entry(CORRECTION, "Mostrar sugestões", "barra de sugestões"),
        entry(CORRECTION, "Sempre mostrar sugestões", "always show"),
        entry(CORRECTION, "Não sempre em campos web", "web text"),
        entry(CORRECTION, "Usar sugestão central para Enter", "center suggestion"),
        entry(CORRECTION, "Dicionários personalizados", "personalized dicts", "aprendizado"),
        entry(CORRECTION, "Próxima palavra (bigramas)", "bigram", "previsão"),
        entry(CORRECTION, "Sugestões de pontuação", "pontuação"),
        entry(CORRECTION, "Personalizar pontuação", "vírgula", "ponto e vírgula"),
        entry(CORRECTION, "Sugerir conteúdo da área de transferência", "clipboard"),
        entry(CORRECTION, "Corretor ortográfico", "spell checker", "corretor"),
        entry(CORRECTION, "Adicionar à dicionário pessoal automaticamente", "add to dictionary"),

        /* ------------------------------ Aparência e Temas --------------------------- */
        entry(APPEARANCE, "Tema do aplicativo", "claro", "escuro", "sistema"),
        entry(APPEARANCE, "Galeria de temas", "básico", "modutheme", "meus temas"),
        entry(APPEARANCE, "Estúdio de temas .modutheme", "criar tema", "editar tema", "importar"),
        entry(APPEARANCE, "Imagem de fundo (retrato)", "background image", "papel de parede"),
        entry(APPEARANCE, "Imagem de fundo (paisagem)", "background image landscape"),
        entry(APPEARANCE, "Cor da barra de navegação", "navbar", "barra do sistema"),
        entry(APPEARANCE, "Fonte personalizada", "custom font", "ttf", "otf"),
        entry(APPEARANCE, "Texto da barra de espaço", "space bar text"),
        entry(APPEARANCE, "Bordas das teclas", "key borders", "contorno"),
        entry(APPEARANCE, "Estilo dos ícones", "icon style", "ícones"),
        entry(APPEARANCE, "Ícone de Shift deslocado", "accent shifted icon"),
        entry(APPEARANCE, "Estilo do tema", "theme style", "material", "holo"),
        entry(APPEARANCE, "Cores do tema", "theme colors", "amoled", "preto puro", "dinâmico"),
        entry(APPEARANCE, "Cores do tema (escuro)", "theme colors night"),
        entry(APPEARANCE, "Personalizar ícones das teclas", "customize icons"),

        /* ----------------------------------- Emojis --------------------------------- */
        entry(EMOJIS, "Tecla dedicada de emoji", "show emoji key", "tecla de emoji"),
        entry(EMOJIS, "Tom de pele padrão", "skin tone", "pele"),
        entry(EMOJIS, "Escala da fonte de emojis", "emoji font scale"),
        entry(EMOJIS, "Ajustar emoji à tecla", "emoji key fit"),
        entry(EMOJIS, "Fonte personalizada de emojis", "custom emoji font"),
        entry(EMOJIS, "Descrições de emojis", "emoji descriptions"),
        entry(EMOJIS, "Sugestões de emojis na barra", "suggest emojis"),
        entry(EMOJIS, "Busca inline de emojis", "inline emoji search", "dois pontos"),
        entry(EMOJIS, "Limpar recentes", "recentes", "histórico de emojis"),
        entry(EMOJIS, "Versão máxima do emoji", "emoji max sdk", "compatibilidade"),

        /* -------------------------------- Barra Superior ---------------------------- */
        entry(TOOLBAR, "Modo da barra", "teclas e sugestões", "apenas teclas", "apenas sugestões", "oculta"),
        entry(TOOLBAR, "Ocultar globalmente", "toolbar hiding global"),
        entry(TOOLBAR, "Ocultar teclado por deslize", "swipe down"),
        entry(TOOLBAR, "Teclas da barra", "escolher teclas", "ordenar teclas"),
        entry(TOOLBAR, "Teclas fixadas", "pinned toolbar keys"),
        entry(TOOLBAR, "Fixar rapidamente", "quick pin"),
        entry(TOOLBAR, "Mostrar a barra automaticamente", "auto show"),
        entry(TOOLBAR, "Ocultar a barra automaticamente", "auto hide"),
        entry(TOOLBAR, "Direção variável da barra", "variable direction"),
        entry(TOOLBAR, "Mostrar apenas com teclado físico", "hardware keyboard"),
        entry(TOOLBAR, "Teclas da barra de clipboard", "clipboard toolbar keys"),

        /* ---------------------------------- Módulos --------------------------------- */
        entry(MODULES, "Calculadora e Conversor", "contas", "conversão", "calc"),
        entry(MODULES, "Modo Dev e Terminal", "esc", "tab", "ctrl", "setas"),
        entry(MODULES, "Modo Uma Mão", "teclas gigantes", "one handed"),
        entry(MODULES, "Gestos Diagonais", "cantos", "sensibilidade", "dicas nos cantos"),
        entry(MODULES, "Voz Offline (Whisper)", "ditado", "microfone", "modelo"),
        entry(MODULES, "Assistente de IA", "provedor", "api key", "modelo", "prompts"),
        entry(MODULES, "Área de Transferência (Clipboard)", "histórico", "copiar", "colar"),
        entry(MODULES, "Ativar histórico da área de transferência", "clipboard history"),
        entry(MODULES, "Tempo de retenção do clipboard", "retenção", "minutos"),
        entry(MODULES, "Fixados no topo do clipboard", "pinned first"),
        entry(MODULES, "Adicionar imagens e arquivos ao clipboard", "clipboard files"),
        entry(MODULES, "Limite de tamanho de arquivo", "mb", "tamanho"),
        entry(MODULES, "Sugerir conteúdo da área de transferência", "suggest clipboard"),
        entry(MODULES, "Cursor e Touchpad", "deslize na barra de espaço", "cursor"),
        entry(MODULES, "Deslize horizontal na barra de espaço", "mover cursor", "trocar idioma", "numpad", "d-pad"),
        entry(MODULES, "Deslize vertical na barra de espaço", "ocultar teclado", "touchpad"),
        entry(MODULES, "Distância de troca por deslize", "language swipe distance"),
        entry(MODULES, "Sensibilidade do touchpad", "touchpad sensitivity"),
        entry(MODULES, "Rolagem nas bordas do touchpad", "edge scroll"),
        entry(MODULES, "Deslize na tecla Apagar", "delete swipe"),
        entry(MODULES, "Pressão prolongada na barra de espaço", "trocar idioma"),
        entry(MODULES, "Teclado Dividido (Split)", "split keyboard", "dobrado"),
        entry(MODULES, "Split em retrato", "split portrait"),
        entry(MODULES, "Split em paisagem", "split landscape"),
        entry(MODULES, "Split no modo dobrado", "folded"),
        entry(MODULES, "Espaçamento do divisor do split", "split spacer"),
        entry(MODULES, "Digitação por Deslize (Glide)", "glide typing", "swipe typing"),
        entry(MODULES, "Ativar gestos de digitação", "gesture input"),
        entry(MODULES, "Mostrar trilha do deslize", "gesture trail"),
        entry(MODULES, "Duração da trilha", "trail fadeout"),
        entry(MODULES, "Prévia flutuante", "floating preview"),
        entry(MODULES, "Prévia dinâmica flutuante", "dynamic preview"),
        entry(MODULES, "Gestos com frases", "space aware"),
        entry(MODULES, "Intervalo de digitação rápida", "fast typing cooldown"),

        /* ---------------------------- Dicionários e Memória ------------------------- */
        entry(MEMORY, "Backup da memória de escrita (.modubackup)", "exportar", "restaurar"),
        entry(MEMORY, "Exportar .modubackup", "backup"),
        entry(MEMORY, "Importar .modubackup", "restaurar"),
        entry(MEMORY, "Dicionário Pessoal", "palavras", "atalhos", "peso"),
        entry(MEMORY, "Adicionar palavras automaticamente", "aprendizado"),
        entry(MEMORY, "Gerenciar dicionários .dict", "baixar dicionário", "interno", "principal", "adicionais"),
        entry(MEMORY, "Modo Anônimo", "incógnito", "privacidade"),
        entry(MEMORY, "Backup completo (zip)", "exportar configurações", "importar configurações"),

        /* ----------------------------------- Extras --------------------------------- */
        entry(EXTRAS, "Layouts secundários", "símbolos", "numpad", "d-pad", "telefone", "emoji", "clipboard"),
        entry(EXTRAS, "Layout personalizado", "criar layout", "carregar layout", "excluir layout"),
        entry(EXTRAS, "Layout de símbolos", "symbols"),
        entry(EXTRAS, "Layout de mais símbolos", "symbols shifted"),
        entry(EXTRAS, "Layout de teclas funcionais", "functional"),
        entry(EXTRAS, "Layout de números", "numbers"),
        entry(EXTRAS, "Layout da linha numérica", "number row layout"),
        entry(EXTRAS, "Layout do teclado numérico", "numpad"),
        entry(EXTRAS, "Layout numérico em paisagem", "numpad landscape"),
        entry(EXTRAS, "Layout do D-pad", "dpad"),
        entry(EXTRAS, "Layout de telefone", "phone"),
        entry(EXTRAS, "Layout de símbolos do telefone", "phone symbols"),
        entry(EXTRAS, "Linha inferior de emojis", "emoji bottom row"),
        entry(EXTRAS, "Linha inferior da área de transferência", "clipboard bottom row"),
        entry(EXTRAS, "Mostrar dicas nas teclas", "hints"),
        entry(EXTRAS, "Fonte das dicas", "hint font"),
        entry(EXTRAS, "Ordem das teclas pop-up", "popup order"),
        entry(EXTRAS, "Fonte das teclas pop-up", "popup keys hint order"),
        entry(EXTRAS, "Mais teclas pop-up", "normal", "principal", "mais", "todas"),
        entry(EXTRAS, "Remover pop-ups redundantes", "remove redundant"),
        entry(EXTRAS, "Mostrar dicas nos pop-ups", "popup hints"),
        entry(EXTRAS, "Mostrar teclas TLD", "tld", ".com", ".br"),
        entry(EXTRAS, "Tecla D-pad", "dpad key"),
        entry(EXTRAS, "Personalizar moedas", "currency", "usd", "eur", "brl"),
        entry(EXTRAS, "Formato da tecla de timestamp", "hora", "data"),
        entry(EXTRAS, "Voltar ao alfabético após símbolo + espaço", "abc after symbol"),
        entry(EXTRAS, "Voltar ao alfabético após numérico + espaço", "abc after numpad"),
        entry(EXTRAS, "Voltar ao alfabético após emoji", "abc after emoji"),
        entry(EXTRAS, "Voltar ao alfabético após clipboard", "abc after clip"),
        entry(EXTRAS, "Pressão longa em símbolos abre o numérico", "long press symbols"),
        entry(EXTRAS, "Alt + tecla física abre emojis", "emoji alt physical key"),
        entry(EXTRAS, "Ativar teclado físico", "hardware keyboard"),
        entry(EXTRAS, "Detecção de URLs", "url detection"),
        entry(EXTRAS, "Personalizar códigos das teclas da barra", "toolbar key codes"),
        entry(EXTRAS, "Procurar nomes de contatos nas sugestões", "contacts"),
        entry(EXTRAS, "Procurar nomes de apps nas sugestões", "apps"),
        entry(EXTRAS, "Carregar biblioteca externa de gestos", "gesture library"),
        entry(EXTRAS, "Modo de depuração", "debug mode"),
        entry(EXTRAS, "Mostrar informações de sugestões", "suggestion infos"),
        entry(EXTRAS, "Forçar multitoque não distinto", "multitouch"),
        entry(EXTRAS, "Prévia de deslize", "sliding key input preview"),
        entry(EXTRAS, "Exportar dicionários dinâmicos", "dump dictionary"),
        entry(EXTRAS, "Mostrar opções de depuração", "show debug settings"),

        /* ----------------------------------- Sobre ---------------------------------- */
        entry(ABOUT, "Versão do ModuBoard", "version", "versão"),
        entry(ABOUT, "Licença open-source", "gpl", "licença"),
        entry(ABOUT, "Créditos ao HeliBoard", "heliboard", "créditos"),
        entry(ABOUT, "GitHub do ModuBoard", "github", "repositório"),
        entry(ABOUT, "Salvar log", "logcat", "diagnóstico"),
    )

    /** Busca por palavras (sem acento, qualquer ordem). */
    fun search(query: String, limit: Int = 40): List<ModuSearchEntry> {
        val tokens = normalizeSearch(query).split(' ').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val seen = HashSet<String>()
        return all.asSequence()
            .filter { entry -> tokens.all { entry.haystack.contains(it) } }
            .filter { entry -> seen.add("${entry.route}|${entry.title}") }
            .take(limit)
            .toList()
    }
}
