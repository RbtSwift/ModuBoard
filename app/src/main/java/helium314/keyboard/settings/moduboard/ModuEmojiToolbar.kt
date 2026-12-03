// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.KeyboardTypeface
import helium314.keyboard.latin.common.Constants
import helium314.keyboard.latin.common.FileUtils
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.DeviceProtectedUtils
import helium314.keyboard.latin.utils.LayoutType
import helium314.keyboard.latin.utils.prefs
import java.io.File

// ---------------------------------------------------------------------------------------------
// Emojis — mapeamento das chaves reais do HeliBoard
// ---------------------------------------------------------------------------------------------

object ModuEmoji {
    data class SkinTone(val value: String, val emoji: String, val label: String)

    /** Valores reais de [Settings.PREF_EMOJI_SKIN_TONE]: modificador Unicode ou vazio (neutro). */
    val skinTones = listOf(
        SkinTone("", "\uD83D\uDC4B", "Neutro"),
        SkinTone("\uD83C\uDFFB", "\uD83D\uDC4B\uD83C\uDFFB", "Claro"),
        SkinTone("\uD83C\uDFFC", "\uD83D\uDC4B\uD83C\uDFFC", "Médio-claro"),
        SkinTone("\uD83C\uDFFD", "\uD83D\uDC4B\uD83C\uDFFD", "Médio"),
        SkinTone("\uD83C\uDFFE", "\uD83D\uDC4B\uD83C\uDFFE", "Médio-escuro"),
        SkinTone("\uD83C\uDFFF", "\uD83D\uDC4B\uD83C\uDFFF", "Escuro"),
    )

    fun skinToneLabel(value: String): String =
        skinTones.firstOrNull { it.value == value }?.label?.lowercase() ?: "neutro"

    fun skinToneShortLabel(value: String): String = skinTones.firstOrNull { it.value == value }?.label ?: "Neutro"

    /** Rótulo compacto do chip, para caber em ~393dp sem quebrar palavras. */
    fun skinToneChipLabel(tone: SkinTone): String = when (tone.label) {
        "Médio-claro" -> "M. claro"
        "Médio-escuro" -> "M. escuro"
        else -> tone.label
    }

    data class EmojiVersion(val sdk: Int, val label: String)

    /** Versões realmente suportadas pelo motor (mesmo intervalo usado em AdvancedScreen). */
    val versions: List<EmojiVersion> = (21..36).map { EmojiVersion(it, "Android ${androidVersionName(it)}") }

    fun androidVersionName(sdk: Int): String = when (sdk) {
        21 -> "5.0"
        22 -> "5.1"
        23 -> "6"
        24 -> "7.0"
        25 -> "7.1"
        26 -> "8.0"
        27 -> "8.1"
        28 -> "9"
        29 -> "10"
        30 -> "11"
        31 -> "12"
        32 -> "12L"
        33 -> "13"
        34 -> "14"
        35 -> "15"
        else -> "16"
    }

    /** Rótulo do subtítulo do card "Emojis" na Home. */
    fun homeSubtitle(showEmojiKey: Boolean, inlineSearch: Boolean): String = when {
        !showEmojiKey -> "Painel nativo"
        inlineSearch -> "Tecla ativa · Busca integrada"
        else -> "Tecla ativa · Busca desligada"
    }

    const val SYSTEM_DEFAULT_VERSION = "system"
}

fun moduEmojiBottomLayoutDefault(prefs: android.content.SharedPreferences): String =
    Settings.readDefaultLayoutName(LayoutType.EMOJI_BOTTOM, prefs)

fun moduEmojiBottomLayouts(context: android.content.Context): List<String> =
    moduLayoutsForType(context, LayoutType.EMOJI_BOTTOM)

// ---------------------------------------------------------------------------------------------
// Barra Superior — catálogo em português das teclas reais (ToolbarKey)
// ---------------------------------------------------------------------------------------------

data class ModuToolbarKeyInfo(
    val name: String,
    val label: String,
    val description: String,
    val glyph: ModuGlyph,
)

object ModuToolbarCatalog {
    val keys: List<ModuToolbarKeyInfo> = listOf(
        ModuToolbarKeyInfo("AI", "Assistente de IA", "Abre o Slot Superior de IA", ModuGlyph.SPARKLES),
        ModuToolbarKeyInfo("VOICE", "Voz", "Ditado por voz do sistema", ModuGlyph.MIC),
        ModuToolbarKeyInfo("CLIPBOARD", "Área de Transferência", "Histórico de copiados e fixados", ModuGlyph.CLIPBOARD),
        ModuToolbarKeyInfo("EMOJI", "Emojis", "Abre o painel de emojis", ModuGlyph.SMILE),
        ModuToolbarKeyInfo("SETTINGS", "Configurações", "Abre os ajustes do teclado", ModuGlyph.GEAR),
        ModuToolbarKeyInfo("UNDO", "Desfazer", "Desfaz a última alteração", ModuGlyph.UNDO),
        ModuToolbarKeyInfo("REDO", "Refazer", "Refaz a alteração desfeita", ModuGlyph.REDO),
        ModuToolbarKeyInfo("SELECT_ALL", "Selecionar tudo", "Seleciona todo o texto do campo", ModuGlyph.CHECK),
        ModuToolbarKeyInfo("SELECT_WORD", "Selecionar palavra", "Seleciona a palavra sob o cursor", ModuGlyph.TYPE),
        ModuToolbarKeyInfo("COPY", "Copiar", "Copia o texto selecionado", ModuGlyph.COPY),
        ModuToolbarKeyInfo("CUT", "Recortar", "Recorta o texto selecionado", ModuGlyph.SCISSORS),
        ModuToolbarKeyInfo("PASTE", "Colar", "Cola o último item copiado", ModuGlyph.CLIPBOARD),
        ModuToolbarKeyInfo("ONE_HANDED", "Modo uma mão", "Desloca o teclado para um lado", ModuGlyph.KEYBOARD),
        ModuToolbarKeyInfo("SPLIT", "Dividir teclado", "Separa o teclado ao meio", ModuGlyph.COLUMNS),
        ModuToolbarKeyInfo("FLOATING", "Janela flutuante", "Teclado solto na tela", ModuGlyph.COLUMNS),
        ModuToolbarKeyInfo("INCOGNITO", "Incógnito", "Pausa aprendizado e histórico", ModuGlyph.EYE_OFF),
        ModuToolbarKeyInfo("AUTOCORRECT", "Autocorreção", "Liga/desliga a autocorreção", ModuGlyph.SPELLCHECK),
        ModuToolbarKeyInfo("CLEAR_CLIPBOARD", "Limpar histórico", "Apaga os itens da área de transferência", ModuGlyph.TRASH),
        ModuToolbarKeyInfo("NUMPAD", "Teclado numérico", "Abre o teclado de números", ModuGlyph.KEYBOARD),
        ModuToolbarKeyInfo("DPAD", "Setas (D-pad)", "Bloco de setas para mover o cursor", ModuGlyph.MOVE),
        ModuToolbarKeyInfo("LEFT", "Seta esquerda", "Move o cursor um caractere", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("RIGHT", "Seta direita", "Move o cursor um caractere", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("UP", "Seta acima", "Move o cursor uma linha acima", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("DOWN", "Seta abaixo", "Move o cursor uma linha abaixo", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("WORD_LEFT", "Palavra à esquerda", "Move o cursor uma palavra", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("WORD_RIGHT", "Palavra à direita", "Move o cursor uma palavra", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("PAGE_UP", "Página acima", "Rola o texto uma página acima", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("PAGE_DOWN", "Página abaixo", "Rola o texto uma página abaixo", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("FULL_LEFT", "Início da linha", "Vai para o começo da linha", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("FULL_RIGHT", "Fim da linha", "Vai para o fim da linha", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("PAGE_START", "Início da página", "Vai para o começo do texto", ModuGlyph.ARROWS),
        ModuToolbarKeyInfo("PAGE_END", "Fim da página", "Vai para o fim do texto", ModuGlyph.ARROWS),
    )

    /** Teclas que só fazem sentido no contexto de coleta/gestos ficam fora do editor. */
    private val hidden = setOf("CLOSE_HISTORY", "BACKGROUND_GATHERING")

    fun info(name: String): ModuToolbarKeyInfo? = keys.firstOrNull { it.name == name }

    fun visibleKeys(aiEnabled: Boolean): List<ModuToolbarKeyInfo> =
        keys.filter { it.name !in hidden && (aiEnabled || it.name != "AI") }

    val names: List<String> = keys.map { it.name }

    fun modeLabel(mode: String): String = when (mode) {
        "TOOLBAR_KEYS" -> "Apenas teclas"
        "SUGGESTION_STRIP" -> "Apenas sugestões"
        "HIDDEN" -> "Oculta"
        else -> "Teclas + sugestões"
    }

    fun modeDescription(mode: String): String = when (mode) {
        "TOOLBAR_KEYS" -> "Somente as teclas escolhidas, sem sugestões"
        "SUGGESTION_STRIP" -> "Somente sugestões de palavras, sem teclas"
        "HIDDEN" -> "Barra escondida em todos os apps"
        else -> "Teclas à esquerda e sugestões à direita"
    }

    fun homeSubtitle(mode: String, pinnedCount: Int): String = when (mode) {
        "HIDDEN" -> "Oculta"
        "TOOLBAR_KEYS" -> "Apenas teclas"
        "SUGGESTION_STRIP" -> "Apenas sugestões"
        else -> "Teclas + sugestões · $pinnedCount fixada" + if (pinnedCount == 1) "" else "s"
    }
}

data class ModuToolbarKeyState(val name: String, val enabled: Boolean)

/** Lê o formato real do motor: `KEY:true|KEY:false|...`. */
fun parseToolbarKeys(raw: String?): List<ModuToolbarKeyState> {
    if (raw.isNullOrBlank()) return emptyList()
    val entry = Constants.Separators.ENTRY
    val kv = Constants.Separators.KV
    return raw.split(entry).mapNotNull { part ->
        if (part.isBlank()) return@mapNotNull null
        val name = part.substringBefore(kv)
        if (name.isBlank()) return@mapNotNull null
        ModuToolbarKeyState(name, part.substringAfter(kv, "false") == "true")
    }.distinctBy { it.name }
}

fun serializeToolbarKeys(states: List<ModuToolbarKeyState>): String =
    states.joinToString(Constants.Separators.ENTRY) { it.name + Constants.Separators.KV + it.enabled }

/** Garante que todas as teclas conhecidas existam, preservando as desconhecidas ao final. */
fun mergeToolbarKeys(states: List<ModuToolbarKeyState>, known: List<String>): List<ModuToolbarKeyState> {
    val existing = states.map { it.name }.toSet()
    val missing = known.filter { it !in existing }.map { ModuToolbarKeyState(it, false) }
    return states + missing
}

fun moveToolbarKey(states: List<ModuToolbarKeyState>, index: Int, delta: Int): List<ModuToolbarKeyState> {
    val target = index + delta
    if (index !in states.indices || target !in states.indices) return states
    val mutable = states.toMutableList()
    val item = mutable.removeAt(index)
    mutable.add(target, item)
    return mutable
}

fun enabledToolbarCount(states: List<ModuToolbarKeyState>): Int = states.count { it.enabled }

// ---------------------------------------------------------------------------------------------
// Códigos personalizados (PREF_TOOLBAR_CUSTOM_KEY_CODES)
// ---------------------------------------------------------------------------------------------

data class ModuToolbarCode(val key: String, val code: Int?, val longPress: Int?)

/** Formato real: `KEY,code,longcode;KEY2,code,;` */
fun parseToolbarCodes(raw: String?): List<ModuToolbarCode> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(';').mapNotNull { entry ->
        if (entry.isBlank()) return@mapNotNull null
        val parts = entry.split(',')
        if (parts.size < 3) return@mapNotNull null
        ModuToolbarCode(parts[0], parts[1].toIntOrNull(), parts[2].toIntOrNull())
    }
}

fun serializeToolbarCodes(codes: List<ModuToolbarCode>): String =
    codes.mapNotNull { entry ->
        if (entry.code == null && entry.longPress == null) null
        else "${entry.key},${entry.code ?: ""},${entry.longPress ?: ""}"
    }.joinToString(";")

fun toolbarCodeText(value: Int?): String = value?.toString() ?: ""

/** Devolve null para texto vazio (código padrão) e lança nada: inválido vira null também. */
fun parseToolbarCodeInput(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it >= 0 }

// ---------------------------------------------------------------------------------------------
// UI — tom de pele visual
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuSkinTonePicker(value: String, enabled: Boolean = true, onPick: (String) -> Unit) {
    val p = moduPalette()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Tom de pele padrão", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (enabled) p.text else p.textSecondary)
        Text(
            "Aplicado aos emojis de mão quando você escolhe um tom",
            fontSize = 12.sp,
            color = p.textSecondary,
            lineHeight = 16.sp,
        )
        Spacer(Modifier.size(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ModuEmoji.skinTones.forEach { tone ->
                val active = tone.value == value
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = enabled) { onPick(tone.value) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (active) p.accentSoft else p.surfaceAlt)
                            .border(if (active) 2.dp else 1.dp, if (active) p.accent else p.border, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tone.emoji, fontSize = 19.sp)
                    }
                    Text(
                        ModuEmoji.skinToneChipLabel(tone),
                        fontSize = 10.sp,
                        maxLines = 1,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) p.accentText else p.textSecondary,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// UI — fonte personalizada de emojis (cópia real para files/custom_emoji_font)
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuEmojiFontRow(onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val p = moduPalette()
    val fontFile = remember { Settings.getCustomEmojiFontFile(context) }
    var hasFont by remember { mutableStateOf(fontFile.exists()) }
    var error by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val temp = File(DeviceProtectedUtils.getFilesDir(context), "temp_emoji_font")
        runCatching {
            FileUtils.copyContentUriToNewFile(uri, context, temp)
            Typeface.createFromFile(temp)
            fontFile.delete()
            temp.renameTo(fontFile)
            KeyboardTypeface.clearCache()
            KeyboardSwitcher.getInstance().setThemeNeedsReload()
        }.onSuccess {
            hasFont = fontFile.exists()
            error = null
            onNotify("Fonte de emojis aplicada")
        }.onFailure {
            temp.delete()
            error = "Não foi possível ler essa fonte .ttf"
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { launcher.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*")) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text("Fonte personalizada de emojis", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = p.text)
                Text(
                    if (hasFont) "Fonte .ttf aplicada · toque para trocar" else "Escolha um arquivo .ttf ou .otf",
                    fontSize = 12.sp,
                    color = p.textSecondary,
                    lineHeight = 16.sp,
                )
            }
            if (hasFont) {
                Text(
                    "Remover",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.danger,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(p.danger.copy(alpha = 0.12f))
                        .clickable {
                            fontFile.delete()
                            hasFont = false
                            KeyboardTypeface.clearCache()
                            KeyboardSwitcher.getInstance().setThemeNeedsReload()
                            onNotify("Fonte de emojis removida")
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        if (error != null) {
            Text(
                error!!,
                fontSize = 11.5.sp,
                color = p.danger,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        ModuDivider()
    }
}

// ---------------------------------------------------------------------------------------------
// UI — seletor visual do modo da barra superior
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuToolbarModeSelector(mode: String, onPick: (String) -> Unit) {
    val p = moduPalette()
    Column(Modifier.fillMaxWidth()) {
        ModuToolbarModeValues.forEach { value ->
            val active = value == mode
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onPick(value) }
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (active) p.accent else androidx.compose.ui.graphics.Color.Transparent)
                        .border(1.5.dp, if (active) p.accent else p.border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (active) ModuIcon(ModuGlyph.CHECK, size = 12.dp, color = p.textOnAccent, strokeWidth = 2.4.dp)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        ModuToolbarCatalog.modeLabel(value),
                        fontSize = 14.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = p.text,
                    )
                    Text(
                        ModuToolbarCatalog.modeDescription(value),
                        fontSize = 12.sp,
                        color = p.textSecondary,
                        lineHeight = 16.sp,
                    )
                }
                if (value == "EXPANDABLE") {
                    Text(
                        "padrão",
                        fontSize = 10.5.sp,
                        color = p.textSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(p.surfaceAlt)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            if (value != ModuToolbarModeValues.last()) ModuDivider()
        }
    }
}

val ModuToolbarModeValues = listOf("EXPANDABLE", "TOOLBAR_KEYS", "SUGGESTION_STRIP", "HIDDEN")

// ---------------------------------------------------------------------------------------------
// UI — editor visual de teclas (barra e fixadas)
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuToolbarKeysDialog(
    title: String,
    subtitle: String,
    prefKey: String,
    defaultValue: String,
    aiEnabled: Boolean,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    var items by remember {
        mutableStateOf(mergeToolbarKeys(parseToolbarKeys(prefs.getString(prefKey, defaultValue)), ModuToolbarCatalog.names))
    }
    val visible = ModuToolbarCatalog.visibleKeys(aiEnabled)
    val visibleNames = visible.map { it.name }.toSet()
    // A lista gravada contém teclas ocultas (ex.: IA com o módulo desligado). Reordenar pelo
    // índice bruto fazia o ↑/↓ trocar com itens invisíveis e parecer que nada acontecia.
    val visibleItems = items.filter { it.name in visibleNames }

    fun persist(next: List<ModuToolbarKeyState>) {
        items = next
        prefs.edit { putString(prefKey, serializeToolbarKeys(next)) }
        applyPrefChange(context, prefKey)
    }

    fun moveVisible(visibleIndex: Int, delta: Int) {
        val target = visibleIndex + delta
        if (visibleIndex !in visibleItems.indices || target !in visibleItems.indices) return
        val from = items.indexOfFirst { it.name == visibleItems[visibleIndex].name }
        val to = items.indexOfFirst { it.name == visibleItems[target].name }
        if (from < 0 || to < 0) return
        persist(items.toMutableList().also { list -> list[from] = items[to]; list[to] = items[from] })
    }

    ModuDialog(title, subtitle, onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${enabledToolbarCount(items.filter { it.name in visibleNames })} ativas de ${visible.size}",
                fontSize = 12.sp,
                color = p.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Restaurar padrão",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.accentText,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(p.accentSoft)
                    .clickable {
                        persist(mergeToolbarKeys(parseToolbarKeys(defaultValue), ModuToolbarCatalog.names))
                        onNotify("$title restaurada")
                    }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 430.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            visibleItems.forEachIndexed { position, state ->
                val info = ModuToolbarCatalog.info(state.name) ?: return@forEachIndexed
                val index = items.indexOfFirst { it.name == state.name }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(p.surfaceAlt),
                        contentAlignment = Alignment.Center,
                    ) { ModuIcon(info.glyph, size = 17.dp, color = if (state.enabled) p.accentText else p.textSecondary) }
                    Column(Modifier.weight(1f)) {
                        Text(
                            info.label,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (state.enabled) p.text else p.textSecondary,
                            lineHeight = 17.sp,
                        )
                        Text(info.description, fontSize = 11.sp, color = p.textSecondary, lineHeight = 14.sp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        ReorderButton("↑", enabled = position > 0) {
                            moveVisible(position, -1)
                        }
                        ReorderButton("↓", enabled = position < visibleItems.lastIndex) {
                            moveVisible(position, 1)
                        }
                    }
                    ModuSwitch(state.enabled) {
                        if (index >= 0) {
                            persist(items.toMutableList().also { it[index] = state.copy(enabled = !state.enabled) })
                        }
                    }
                }
                if (position != visibleItems.lastIndex) ModuDivider()
            }
        }
        ModuDialogActions("Fechar", null, onDismiss, dismissLabel = "Fechar")
    }
}

@Composable
private fun ReorderButton(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    val p = moduPalette()
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(p.surfaceAlt)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) p.text else p.textSecondary.copy(alpha = 0.4f),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// UI — códigos personalizados das teclas
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuToolbarCodesDialog(
    aiEnabled: Boolean,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = context.prefs()
    val p = moduPalette()
    val raw = prefs.getString(Settings.PREF_TOOLBAR_CUSTOM_KEY_CODES, Defaults.PREF_TOOLBAR_CUSTOM_KEY_CODES) ?: ""
    var entries by remember {
        mutableStateOf(
            mergeToolbarKeys(
                parseToolbarKeys(prefs.getString(Settings.PREF_TOOLBAR_KEYS, Defaults.PREF_TOOLBAR_KEYS)),
                ModuToolbarCatalog.names,
            ).filter { it.enabled }.map { it.name }
        )
    }
    val codes = remember {
        val map = parseToolbarCodes(raw).associateBy { it.key }.toMutableMap()
        entries.associateWith { map[it] }.toMutableMap()
    }
    var codeTexts by remember {
        mutableStateOf(
            entries.associateWith { key ->
                toolbarCodeText(codes[key]?.code) to toolbarCodeText(codes[key]?.longPress)
            }
        )
    }
    val visible = ModuToolbarCatalog.visibleKeys(aiEnabled).filter { it.name in entries }

    fun save() {
        val list = codeTexts.map { (key, pair) ->
            ModuToolbarCode(key, parseToolbarCodeInput(pair.first), parseToolbarCodeInput(pair.second))
        }
        prefs.edit { putString(Settings.PREF_TOOLBAR_CUSTOM_KEY_CODES, serializeToolbarCodes(list)) }
        applyPrefChange(context, Settings.PREF_TOOLBAR_CUSTOM_KEY_CODES)
        onNotify("Códigos das teclas atualizados")
        onDismiss()
    }

    ModuDialog(
        "Códigos das teclas",
        "Códigos numéricos do Android enviados por cada tecla da barra. Deixe vazio para usar o padrão.",
        onDismiss,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            visible.forEach { info ->
                val pair = codeTexts[info.name] ?: ("" to "")
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(p.surfaceAlt),
                        contentAlignment = Alignment.Center,
                    ) { ModuIcon(info.glyph, size = 15.dp, color = p.accentText) }
                    Text(info.label, fontSize = 12.5.sp, color = p.text, modifier = Modifier.weight(1f), lineHeight = 15.sp)
                    CodeField("toque", pair.first) { codeTexts = codeTexts + (info.name to (it to pair.second)) }
                    CodeField("longo", pair.second) { codeTexts = codeTexts + (info.name to (pair.first to it)) }
                }
                ModuDivider()
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModuPillButton(
                "Limpar tudo",
                {
                    codeTexts = codeTexts.mapValues { "" to "" }
                    prefs.edit { putString(Settings.PREF_TOOLBAR_CUSTOM_KEY_CODES, "") }
                    applyPrefChange(context, Settings.PREF_TOOLBAR_CUSTOM_KEY_CODES)
                    onNotify("Códigos personalizados removidos")
                },
                variant = "secondary",
                icon = ModuGlyph.RESET,
            )
        }
        ModuDialogActions("Salvar", ::save, onDismiss)
    }
}

@Composable
private fun CodeField(label: String, value: String, onChange: (String) -> Unit) {
    val p = moduPalette()
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            Modifier
                .width(52.dp)
                .heightIn(min = 30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(p.surfaceAlt)
                .border(1.dp, p.border, RoundedCornerShape(8.dp))
                .padding(horizontal = 4.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = { text -> onChange(text.filter { it.isDigit() }.take(6)) },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.5.sp, color = p.text),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(p.accent),
            )
        }
        Text(label, fontSize = 8.5.sp, color = p.textSecondary)
    }
}
