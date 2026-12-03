// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.moduboard.AiProvider
import kotlin.math.roundToInt

// A paleta, a aparência reativa e o ModuTheme vivem em ModuDesign.kt.

// ---------------------------------------------------------------------------------------------
// Preferências: chaves do ModuBoard
// ---------------------------------------------------------------------------------------------

object ModuPrefs {
    const val APPEARANCE = "modu_appearance" // system | light | dark
    const val ONBOARDING_DONE = "modu_onboarding_done"
    const val THEME_NAME = "modu_theme_name"

    const val MODULE_PREFIX = "modu_module_"

    // Assistente de IA
    const val AI_PROVIDER = "modu_ai_provider"
    const val AI_BASE_URL = "modu_ai_base_url"
    const val AI_KEY = "modu_ai_key"
    const val AI_MODEL = "modu_ai_model"
    const val AI_ACTIONS = "modu_ai_actions"
    const val AI_SLOT_TIP_DISMISSED = "modu_ai_slot_tip"

    // Módulo de backup
    const val LAST_BACKUP = "modu_last_backup"
    const val PERSONAL_DICT_WEIGHT = "modu_personal_dict_weight"

    fun appearance(prefs: SharedPreferences): String = prefs.getString(APPEARANCE, "system") ?: "system"

    fun isDark(prefs: SharedPreferences, systemDark: Boolean): Boolean = when (appearance(prefs)) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }

    fun module(prefs: SharedPreferences, key: ModuModuleKey): Boolean =
        prefs.getBoolean(MODULE_PREFIX + key.id, false)

    fun setModule(prefs: SharedPreferences, key: ModuModuleKey, enabled: Boolean) {
        prefs.edit { putBoolean(MODULE_PREFIX + key.id, enabled) }
    }

    fun aiProvider(prefs: SharedPreferences): AiProvider =
        AiProvider.entries.firstOrNull { it.label == prefs.getString(AI_PROVIDER, AiProvider.GEMINI.label) } ?: AiProvider.GEMINI

    fun aiModel(prefs: SharedPreferences): String =
        prefs.getString(AI_MODEL, aiProvider(prefs).defaultModel) ?: aiProvider(prefs).defaultModel

    fun aiBaseUrl(prefs: SharedPreferences): String = prefs.getString(AI_BASE_URL, "") ?: ""

    fun aiKey(prefs: SharedPreferences): String = prefs.getString(AI_KEY, "") ?: ""

    fun aiEndpoint(provider: AiProvider, customBase: String): String = when (provider) {
        AiProvider.GEMINI -> "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
        AiProvider.OPENAI -> "https://api.openai.com/v1/chat/completions"
        AiProvider.GROQ -> "https://api.groq.com/openai/v1/chat/completions"
        AiProvider.OPENROUTER -> "https://openrouter.ai/api/v1/chat/completions"
        AiProvider.CUSTOM -> {
            val base = customBase.trim().trimEnd('/')
            when {
                base.isEmpty() -> ""
                base.endsWith("/chat/completions") -> base
                else -> "$base/chat/completions"
            }
        }
    }
}

data class AiAction(val label: String, val prompt: String)

val DefaultAiActions = listOf(
    AiAction("Corrigir", "Corrija ortografia, acentuação e concordância mantendo o tom natural."),
    AiAction("Formalizar", "Reescreva de forma educada, clara e profissional para e-mail ou trabalho."),
    AiAction("Resumir", "Resuma o texto em uma frase direta preservando os pontos principais."),
    AiAction("Traduzir", "Traduza o texto com naturalidade para o inglês mantendo a intenção original."),
)

fun readAiActions(prefs: SharedPreferences): List<AiAction> {
    val raw = prefs.getString(ModuPrefs.AI_ACTIONS, "") ?: ""
    if (raw.isBlank()) return DefaultAiActions
    return raw.split('\u001F').mapNotNull { entry ->
        val parts = entry.split('\u001E')
        if (parts.size < 2) null else AiAction(parts[0], parts[1])
    }.ifEmpty { DefaultAiActions }
}

fun writeAiActions(prefs: SharedPreferences, actions: List<AiAction>) {
    prefs.edit {
        putString(ModuPrefs.AI_ACTIONS, actions.joinToString("\u001F") { it.label + "\u001E" + it.prompt })
    }
}

// ---------------------------------------------------------------------------------------------
// Catálogo: 8 categorias e 10 módulos
// ---------------------------------------------------------------------------------------------

enum class ModuCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val textLight: Color,
    val textDark: Color,
    val glyph: ModuGlyph,
) {
    LANGUAGES("languages", "Idiomas", "Idiomas ativos e layout principal", Color(0xFFFF6EA0), Color(0xFFB82358), Color(0xFFFFA3C2), ModuGlyph.GLOBE),
    KEYBOARD_LAYOUT("keyboard_layout", "Teclado & Layout", "Altura, linha numérica, toque e som", Color(0xFF6366F1), Color(0xFF4338CA), Color(0xFFB8BDF9), ModuGlyph.KEYBOARD),
    TYPING_CORRECTION("typing_correction", "Escrita & Correção", "Autocorreção e sugestões", Color(0xFF26A269), Color(0xFF1D7A4F), Color(0xFF8FF0A4), ModuGlyph.SPELLCHECK),
    APPEARANCE_THEMES("appearance_themes", "Aparência & Temas", "Temas, cores e estilos", Color(0xFF813D9C), Color(0xFF6A3084), Color(0xFFDC8ADD), ModuGlyph.PALETTE),
    EMOJIS("emojis", "Emojis", "Tecla de emoji, busca e tons", Color(0xFFE66100), Color(0xFFB54B00), Color(0xFFFFBE6F), ModuGlyph.SMILE),
    TOP_BAR("top_bar", "Barra Superior", "Modo da barra e teclas fixadas", Color(0xFF0891B2), Color(0xFF0E6F78), Color(0xFF67E8F9), ModuGlyph.TOP_BAR),
    DICTIONARIES_BACKUP("dictionaries_backup", "Dicionários & Backup", "Palavras, dicionários e backup", Color(0xFF2E6B9E), Color(0xFF22517A), Color(0xFF93C5FD), ModuGlyph.BOOK),
    SYSTEM_ABOUT("system_about", "Sistema & Sobre", "Versão, licenças e depuração", Color(0xFF3584E4), Color(0xFF1A5FB4), Color(0xFF99C1F1), ModuGlyph.INFO);

    fun textColor(dark: Boolean): Color = if (dark) textDark else textLight

    companion object {
        fun byId(id: String): ModuCategory? = entries.firstOrNull { it.id == id }
    }
}

enum class ModuModuleKey(val id: String) {
    AI_ASSISTANT("ai_assistant"),
    CLIPBOARD("clipboard"),
    CURSOR_TOUCHPAD("cursor_touchpad"),
    TEXT_EXPANDER("text_expander"),
    MULTILINGUAL("multilingual"),
    KEY_POPUPS("key_popups"),
    GLIDE_TYPING("glide_typing"),
    SPLIT_KEYBOARD("split_keyboard"),
    PRIVACY_INCOGNITO("privacy_incognito"),
    PHYSICAL_KEYBOARD("physical_keyboard");

    companion object {
        fun byId(id: String): ModuModuleKey? = entries.firstOrNull { it.id == id }
    }
}

data class ModuModule(
    val key: ModuModuleKey,
    val title: String,
    val description: String,
    val badge: String,
    val exclusive: Boolean,
    val accent: Color,
    val glyph: ModuGlyph,
)

val ModuModules = listOf(
    ModuModule(
        ModuModuleKey.AI_ASSISTANT,
        "Assistente de IA",
        "Slot superior acoplado acima das teclas para corrigir, formalizar, resumir e traduzir.",
        "Exclusivo · Slot Superior",
        true,
        Color(0xFFFF6EA0),
        ModuGlyph.SPARKLES,
    ),
    ModuModule(
        ModuModuleKey.CLIPBOARD,
        "Área de Transferência",
        "Histórico inteligente com itens fixados, retenção configurável e colagem rápida.",
        "Nativo",
        false,
        Color(0xFF6366F1),
        ModuGlyph.CLIPBOARD,
    ),
    ModuModule(
        ModuModuleKey.CURSOR_TOUCHPAD,
        "Cursor & Touchpad",
        "Deslize na barra de espaço e na tecla apagar para navegar e editar com precisão.",
        "Nativo",
        false,
        Color(0xFF0891B2),
        ModuGlyph.MOVE,
    ),
    ModuModule(
        ModuModuleKey.TEXT_EXPANDER,
        "Expansor de Texto",
        "Expanda atalhos como @@ ou end em frases completas e insira data/hora rápida.",
        "Nativo",
        false,
        Color(0xFF26A269),
        ModuGlyph.TYPE,
    ),
    ModuModule(
        ModuModuleKey.MULTILINGUAL,
        "Modo Multilíngue",
        "Escreva em múltiplos idiomas simultâneos e salve o idioma preferido por aplicativo.",
        "Nativo",
        false,
        Color(0xFF2E6B9E),
        ModuGlyph.LANGUAGES,
    ),
    ModuModule(
        ModuModuleKey.KEY_POPUPS,
        "Atalhos nas Teclas",
        "Configure dicas visuais, teclas TLD (.com/.br), moedas e pontuação sob pressão longa.",
        "Nativo",
        false,
        Color(0xFFE66100),
        ModuGlyph.WAND,
    ),
    ModuModule(
        ModuModuleKey.GLIDE_TYPING,
        "Digitação por Deslize",
        "Deslize o dedo entre letras com trilha personalizável e prévia flutuante dinâmica.",
        "Nativo",
        false,
        Color(0xFF813D9C),
        ModuGlyph.GLIDE,
    ),
    ModuModule(
        ModuModuleKey.SPLIT_KEYBOARD,
        "Teclado Dividido",
        "Separe o teclado ao meio em telas largas, modo paisagem ou aparelhos dobráveis.",
        "Nativo",
        false,
        Color(0xFFD93870),
        ModuGlyph.COLUMNS,
    ),
    ModuModule(
        ModuModuleKey.PRIVACY_INCOGNITO,
        "Privacidade & Modo Anônimo",
        "Pause o aprendizado de palavras e controle acesso a contatos e nomes de aplicativos.",
        "Nativo",
        false,
        Color(0xFF475569),
        ModuGlyph.EYE_OFF,
    ),
    ModuModule(
        ModuModuleKey.PHYSICAL_KEYBOARD,
        "Teclado Físico",
        "Atalhos Alt para emojis e barra superior dedicada ao usar teclados Bluetooth ou USB.",
        "Nativo",
        false,
        Color(0xFF1C71D8),
        ModuGlyph.USB,
    ),
)

fun moduModule(key: ModuModuleKey): ModuModule = ModuModules.first { it.key == key }

// ---------------------------------------------------------------------------------------------
// Glifos desenhados (estilo linear Adwaita, 24x24)
// ---------------------------------------------------------------------------------------------

enum class ModuGlyph {
    GLOBE, KEYBOARD, SPELLCHECK, PALETTE, SMILE, TOP_BAR, BOOK, INFO,
    SPARKLES, CLIPBOARD, MOVE, TYPE, LANGUAGES, WAND, GLIDE, COLUMNS, EYE_OFF, USB,
    SEARCH, HOME, GRID, BACK, CLOSE, CHECK, CHEVRON_DOWN, CHEVRON_RIGHT, PLUS, TRASH,
    MONITOR, SUN, MOON, RESET, SHIELD, SEND, COPY, PENCIL, IMAGE,
    MIC, GEAR, UNDO, REDO, SCISSORS, ARROWS,
}

@Composable
fun ModuIcon(
    glyph: ModuGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    color: Color = LocalContentColor.current,
    strokeWidth: Dp = 1.7.dp,
) {
    androidx.compose.foundation.Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w / 24f
        val sw = strokeWidth.toPx()
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, p(x1, y1), p(x2, y2), sw, StrokeCap.Round)

        fun roundRect(x: Float, y: Float, rw: Float, rh: Float, radius: Float, filled: Boolean = false) {
            val topLeft = p(x, y)
            val sz = Size(rw * s, rh * s)
            if (filled) drawRoundRect(color, topLeft, sz, cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius * s, radius * s))
            else drawRoundRect(
                color, topLeft, sz,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius * s, radius * s),
                style = Stroke(sw)
            )
        }

        fun dot(x: Float, y: Float, r: Float = 1f) = drawCircle(color, r * s, p(x, y))

        when (glyph) {
            ModuGlyph.GLOBE -> {
                drawCircle(color, 9f * s, p(12f, 12f), style = Stroke(sw))
                drawOval(color, p(7f, 3f), Size(10f * s, 18f * s), style = Stroke(sw))
                line(3f, 12f, 21f, 12f)
                line(4.6f, 7f, 19.4f, 7f)
                line(4.6f, 17f, 19.4f, 17f)
            }
            ModuGlyph.KEYBOARD -> {
                roundRect(2.5f, 5.5f, 19f, 13f, 3f)
                dot(7f, 10f, 1.1f); dot(12f, 10f, 1.1f); dot(17f, 10f, 1.1f)
                dot(7f, 14f, 1.1f); dot(17f, 14f, 1.1f)
                line(10.5f, 14f, 13.5f, 14f)
            }
            ModuGlyph.SPELLCHECK -> {
                roundRect(2.5f, 4.5f, 13f, 15f, 3f)
                line(7f, 15.8f, 7f, 15.8f)
                dot(6f, 9f, 0.9f); dot(9f, 9f, 0.9f); dot(12f, 9f, 0.9f)
                dot(6f, 12.5f, 0.9f); dot(9f, 12.5f, 0.9f)
                val path = Path().apply {
                    moveTo(14.6f * s, 16.2f * s)
                    lineTo(17.4f * s, 19f * s)
                    lineTo(21.8f * s, 12.6f * s)
                }
                drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round))
            }
            ModuGlyph.PALETTE -> {
                val path = Path().apply {
                    moveTo(12f * s, 3.2f * s)
                    cubicTo(6.2f * s, 3.2f * s, 3f * s, 7.1f * s, 3f * s, 11.8f * s)
                    cubicTo(3f * s, 16.6f * s, 6.6f * s, 20.6f * s, 11.2f * s, 20.6f * s)
                    cubicTo(12.8f * s, 20.6f * s, 13.6f * s, 19.6f * s, 13.2f * s, 18.3f * s)
                    cubicTo(12.8f * s, 17f * s, 13.6f * s, 15.9f * s, 15.1f * s, 15.9f * s)
                    lineTo(17.6f * s, 15.9f * s)
                    cubicTo(19.9f * s, 15.9f * s, 21f * s, 14.1f * s, 21f * s, 11.8f * s)
                    cubicTo(21f * s, 6.9f * s, 17f * s, 3.2f * s, 12f * s, 3.2f * s)
                }
                drawPath(path, color, style = Stroke(sw))
                dot(8f, 8.6f, 1.25f); dot(12.4f, 7.2f, 1.25f); dot(15.8f, 9.6f, 1.25f)
            }
            ModuGlyph.SMILE -> {
                drawCircle(color, 8.8f * s, p(12f, 12f), style = Stroke(sw))
                dot(9f, 10f, 1.05f); dot(15f, 10f, 1.05f)
                val path = Path().apply {
                    moveTo(8.4f * s, 14.2f * s)
                    cubicTo(9.6f * s, 16.6f * s, 14.4f * s, 16.6f * s, 15.6f * s, 14.2f * s)
                }
                drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round))
            }
            ModuGlyph.TOP_BAR -> {
                roundRect(2.5f, 4f, 19f, 16f, 3f)
                line(3f, 9.4f, 21f, 9.4f)
                dot(6.6f, 6.7f, 0.9f); dot(10f, 6.7f, 0.9f); dot(13.4f, 6.7f, 0.9f)
                line(6f, 13.5f, 18f, 13.5f); line(6f, 16.5f, 14f, 16.5f)
            }
            ModuGlyph.BOOK -> {
                val path = Path().apply {
                    moveTo(3f * s, 5.2f * s)
                    cubicTo(5.6f * s, 3.8f * s, 9.2f * s, 4.2f * s, 12f * s, 6f * s)
                    cubicTo(14.8f * s, 4.2f * s, 18.4f * s, 3.8f * s, 21f * s, 5.2f * s)
                    lineTo(21f * s, 18.4f * s)
                    cubicTo(18.4f * s, 17f * s, 14.8f * s, 17.4f * s, 12f * s, 19.2f * s)
                    cubicTo(9.2f * s, 17.4f * s, 5.6f * s, 17f * s, 3f * s, 18.4f * s)
                    close()
                }
                drawPath(path, color, style = Stroke(sw))
                line(12f, 6.2f, 12f, 19f)
            }
            ModuGlyph.INFO -> {
                drawCircle(color, 8.8f * s, p(12f, 12f), style = Stroke(sw))
                line(12f, 11f, 12f, 16.4f)
                dot(12f, 7.9f, 1.15f)
            }
            ModuGlyph.SPARKLES -> {
                fun star(cx: Float, cy: Float, r: Float) {
                    val path = Path().apply {
                        moveTo(cx * s, (cy - r) * s)
                        lineTo((cx + r * 0.28f) * s, (cy - r * 0.28f) * s)
                        lineTo((cx + r) * s, cy * s)
                        lineTo((cx + r * 0.28f) * s, (cy + r * 0.28f) * s)
                        lineTo(cx * s, (cy + r) * s)
                        lineTo((cx - r * 0.28f) * s, (cy + r * 0.28f) * s)
                        lineTo((cx - r) * s, cy * s)
                        lineTo((cx - r * 0.28f) * s, (cy - r * 0.28f) * s)
                        close()
                    }
                    drawPath(path, color)
                }
                star(10.5f, 11.5f, 7.5f)
                star(18.5f, 18.5f, 3.4f)
            }
            ModuGlyph.CLIPBOARD -> {
                roundRect(4.5f, 4.5f, 15f, 16.5f, 3f)
                roundRect(8.5f, 2.6f, 7f, 4f, 1.6f, filled = true)
                line(8f, 11f, 16f, 11f); line(8f, 14.5f, 16f, 14.5f); line(8f, 18f, 13f, 18f)
            }
            ModuGlyph.MOVE -> {
                line(12f, 3.5f, 12f, 20.5f); line(3.5f, 12f, 20.5f, 12f)
                line(12f, 3.5f, 9.2f, 6.3f); line(12f, 3.5f, 14.8f, 6.3f)
                line(12f, 20.5f, 9.2f, 17.7f); line(12f, 20.5f, 14.8f, 17.7f)
                line(3.5f, 12f, 6.3f, 9.2f); line(3.5f, 12f, 6.3f, 14.8f)
                line(20.5f, 12f, 17.7f, 9.2f); line(20.5f, 12f, 17.7f, 14.8f)
            }
            ModuGlyph.TYPE -> {
                line(5f, 4.5f, 19f, 4.5f)
                line(12f, 4.5f, 12f, 19.5f)
                line(8.4f, 19.5f, 15.6f, 19.5f)
                line(4.6f, 9.8f, 7.4f, 9.8f)
            }
            ModuGlyph.LANGUAGES -> {
                val path = Path().apply {
                    moveTo(4f * s, 5f * s)
                    lineTo(20f * s, 5f * s)
                    lineTo(20f * s, 16.4f * s)
                    lineTo(12.4f * s, 16.4f * s)
                    lineTo(8f * s, 20.2f * s)
                    lineTo(8f * s, 16.4f * s)
                    lineTo(4f * s, 16.4f * s)
                    close()
                }
                drawPath(path, color, style = Stroke(sw))
                line(8f, 10.5f, 16f, 10.5f)
                dot(8f, 7.6f, 0.85f); dot(12f, 7.6f, 0.85f); dot(16f, 7.6f, 0.85f)
            }
            ModuGlyph.WAND -> {
                line(4.5f, 19.5f, 15.5f, 8.5f)
                val path = Path().apply {
                    moveTo(18.6f * s, 3.4f * s)
                    lineTo(19.9f * s, 6.7f * s)
                    lineTo(23.2f * s, 8f * s)
                    lineTo(19.9f * s, 9.3f * s)
                    lineTo(18.6f * s, 12.6f * s)
                    lineTo(17.3f * s, 9.3f * s)
                    lineTo(14f * s, 8f * s)
                    lineTo(17.3f * s, 6.7f * s)
                    close()
                }
                drawPath(path, color)
                dot(6.5f, 7f, 1.2f); dot(11f, 4.4f, 0.9f)
            }
            ModuGlyph.GLIDE -> {
                val path = Path().apply {
                    moveTo(3.5f * s, 18f * s)
                    cubicTo(8f * s, 18f * s, 7f * s, 7f * s, 12f * s, 7f * s)
                    cubicTo(17f * s, 7f * s, 16f * s, 15f * s, 20.5f * s, 15f * s)
                }
                drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round))
                dot(3.5f, 18f, 1.6f); dot(12f, 7f, 2f); dot(20.5f, 15f, 1.6f)
            }
            ModuGlyph.COLUMNS -> {
                roundRect(2.5f, 5f, 8f, 14f, 2.6f)
                roundRect(13.5f, 5f, 8f, 14f, 2.6f)
                line(12f, 4f, 12f, 20f)
            }
            ModuGlyph.EYE_OFF -> {
                val path = Path().apply {
                    moveTo(2.5f * s, 12f * s)
                    cubicTo(5.5f * s, 7f * s, 8.6f * s, 5.4f * s, 12f * s, 5.4f * s)
                    cubicTo(15.4f * s, 5.4f * s, 18.5f * s, 7f * s, 21.5f * s, 12f * s)
                    cubicTo(18.5f * s, 17f * s, 15.4f * s, 18.6f * s, 12f * s, 18.6f * s)
                    cubicTo(8.6f * s, 18.6f * s, 5.5f * s, 17f * s, 2.5f * s, 12f * s)
                    close()
                }
                drawPath(path, color, style = Stroke(sw))
                drawCircle(color, 2.8f * s, p(12f, 12f), style = Stroke(sw))
                line(4f, 20f, 20f, 4f)
            }
            ModuGlyph.USB -> {
                roundRect(9f, 2.8f, 6f, 8f, 2f)
                line(12f, 10.8f, 12f, 21f)
                line(12f, 21f, 12f, 21f)
                line(8f, 15f, 8f, 18.5f); line(16f, 14f, 16f, 18.5f)
                dot(12f, 21f, 1.3f)
            }
            ModuGlyph.SEARCH -> {
                drawCircle(color, 6.6f * s, p(10.5f, 10.5f), style = Stroke(sw))
                line(15.4f, 15.4f, 20.5f, 20.5f)
            }
            ModuGlyph.HOME -> {
                val path = Path().apply {
                    moveTo(3.2f * s, 10.8f * s)
                    lineTo(12f * s, 3.4f * s)
                    lineTo(20.8f * s, 10.8f * s)
                }
                drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round))
                val body = Path().apply {
                    moveTo(5.6f * s, 10.2f * s)
                    lineTo(5.6f * s, 20.2f * s)
                    lineTo(18.4f * s, 20.2f * s)
                    lineTo(18.4f * s, 10.2f * s)
                }
                drawPath(body, color, style = Stroke(sw))
            }
            ModuGlyph.GRID -> {
                roundRect(3.5f, 3.5f, 7f, 7f, 2f)
                roundRect(13.5f, 3.5f, 7f, 7f, 2f)
                roundRect(3.5f, 13.5f, 7f, 7f, 2f)
                roundRect(13.5f, 13.5f, 7f, 7f, 2f)
            }
            ModuGlyph.BACK -> {
                line(19f, 12f, 5.5f, 12f)
                line(11f, 5.5f, 4.5f, 12f); line(11f, 18.5f, 4.5f, 12f)
            }
            ModuGlyph.CLOSE -> {
                line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f)
            }
            ModuGlyph.CHECK -> {
                line(5f, 12.6f, 9.8f, 17.4f); line(9.8f, 17.4f, 19f, 7f)
            }
            ModuGlyph.CHEVRON_DOWN -> {
                line(6.5f, 9.5f, 12f, 15f); line(17.5f, 9.5f, 12f, 15f)
            }
            ModuGlyph.CHEVRON_RIGHT -> {
                line(9.5f, 6.5f, 15f, 12f); line(15f, 12f, 9.5f, 17.5f)
            }
            ModuGlyph.PLUS -> {
                line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f)
            }
            ModuGlyph.PENCIL -> {
                line(5f, 19f, 6.4f, 15.4f)
                line(6.4f, 15.4f, 15.8f, 6f)
                line(15.8f, 6f, 18.2f, 8.4f)
                line(18.2f, 8.4f, 8.8f, 17.8f)
                line(8.8f, 17.8f, 5f, 19f)
            }
            ModuGlyph.IMAGE -> {
                roundRect(3.2f, 4.8f, 17.6f, 14.4f, 2.4f)
                drawCircle(color, 1.35f * s, p(8.6f, 9.6f))
                line(4.8f, 17.6f, 10.2f, 12.4f)
                line(10.2f, 12.4f, 13.8f, 16f)
                line(13.8f, 16f, 16.4f, 13.6f)
                line(16.4f, 13.6f, 20f, 17f)
            }
            ModuGlyph.TRASH -> {
                line(4.5f, 7f, 19.5f, 7f)
                line(9.5f, 7f, 9.5f, 4.6f); line(14.5f, 7f, 14.5f, 4.6f)
                line(9.5f, 4.6f, 14.5f, 4.6f)
                roundRect(6.5f, 7f, 11f, 13f, 2f)
                line(10.5f, 10.5f, 10.5f, 16.5f); line(13.5f, 10.5f, 13.5f, 16.5f)
            }
            ModuGlyph.MONITOR -> {
                roundRect(2.8f, 4.2f, 18.4f, 12.6f, 2.4f)
                line(9f, 20.2f, 15f, 20.2f); line(12f, 16.8f, 12f, 20.2f)
            }
            ModuGlyph.SUN -> {
                drawCircle(color, 4.3f * s, p(12f, 12f), style = Stroke(sw))
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45).toDouble())
                    val dx = (Math.cos(a) * 8).toFloat()
                    val dy = (Math.sin(a) * 8).toFloat()
                    line(12f + dx * 0.78f, 12f + dy * 0.78f, 12f + dx, 12f + dy)
                }
            }
            ModuGlyph.MOON -> {
                val path = Path().apply {
                    moveTo(15.4f * s, 3.6f * s)
                    cubicTo(9.6f * s, 5.2f * s, 6.4f * s, 11.2f * s, 8.6f * s, 16.4f * s)
                    cubicTo(10.8f * s, 21.6f * s, 16.6f * s, 21.4f * s, 20.4f * s, 18.6f * s)
                    cubicTo(14.6f * s, 18.4f * s, 11f * s, 12f * s, 13.4f * s, 6.4f * s)
                    close()
                }
                drawPath(path, color, style = Stroke(sw))
            }
            ModuGlyph.RESET -> {
                drawArc(
                    color, startAngle = 40f, sweepAngle = 285f, useCenter = false,
                    topLeft = p(4f, 4f), size = Size(16f * s, 16f * s), style = Stroke(sw, cap = StrokeCap.Round)
                )
                line(15.6f, 2.6f, 19.6f, 5.4f); line(19.6f, 5.4f, 15.4f, 7.4f)
            }
            ModuGlyph.SHIELD -> {
                val path = Path().apply {
                    moveTo(12f * s, 3f * s)
                    lineTo(20f * s, 6f * s)
                    lineTo(20f * s, 12.2f * s)
                    cubicTo(20f * s, 17f * s, 16.4f * s, 20f * s, 12f * s, 21.4f * s)
                    cubicTo(7.6f * s, 20f * s, 4f * s, 17f * s, 4f * s, 12.2f * s)
                    lineTo(4f * s, 6f * s)
                    close()
                }
                drawPath(path, color, style = Stroke(sw))
                line(8.6f, 12f, 11.2f, 14.6f); line(11.2f, 14.6f, 15.6f, 9.4f)
            }
            ModuGlyph.SEND -> {
                val path = Path().apply {
                    moveTo(3.5f * s, 11.4f * s)
                    lineTo(20.5f * s, 3.6f * s)
                    lineTo(14.6f * s, 20.4f * s)
                    lineTo(11.4f * s, 13.2f * s)
                    close()
                }
                drawPath(path, color, style = Stroke(sw))
            }
            ModuGlyph.COPY -> {
                roundRect(8.5f, 8.5f, 12f, 12f, 2.4f)
                val path = Path().apply {
                    moveTo(5.5f * s, 15.5f * s)
                    lineTo(3.5f * s, 15.5f * s)
                    lineTo(3.5f * s, 3.5f * s)
                    lineTo(15.5f * s, 3.5f * s)
                    lineTo(15.5f * s, 5.5f * s)
                }
                drawPath(path, color, style = Stroke(sw))
            }
            ModuGlyph.MIC -> {
                roundRect(8.6f, 3f, 6.8f, 11f, 3.4f)
                val path = Path().apply {
                    moveTo(5.4f * s, 11.4f * s)
                    cubicTo(5.4f * s, 15f * s, 8.2f * s, 17.4f * s, 12f * s, 17.4f * s)
                    cubicTo(15.8f * s, 17.4f * s, 18.6f * s, 15f * s, 18.6f * s, 11.4f * s)
                }
                drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round))
                line(12f, 17.6f, 12f, 21f); line(9f, 21f, 15f, 21f)
            }
            ModuGlyph.GEAR -> {
                drawCircle(color, 3.4f * s, p(12f, 12f), style = Stroke(sw))
                drawCircle(color, 7.4f * s, p(12f, 12f), style = Stroke(sw))
                for (i in 0 until 8) {
                    val a = Math.toRadians((i * 45).toDouble())
                    val dx = (Math.cos(a) * 9.4).toFloat()
                    val dy = (Math.sin(a) * 9.4).toFloat()
                    line(12f + dx * 0.74f, 12f + dy * 0.74f, 12f + dx, 12f + dy)
                }
            }
            ModuGlyph.UNDO -> {
                val path = Path().apply {
                    moveTo(4.6f * s, 10.4f * s)
                    cubicTo(6.4f * s, 6.4f * s, 10.6f * s, 4.6f * s, 14.4f * s, 6f * s)
                    cubicTo(18.4f * s, 7.4f * s, 20f * s, 11.6f * s, 18.2f * s, 15.4f * s)
                    cubicTo(17f * s, 18f * s, 14.4f * s, 19.4f * s, 11.8f * s, 19.6f * s)
                }
                drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round))
                line(4.4f, 4.4f, 4.4f, 10.6f); line(4.4f, 10.6f, 10.6f, 10.6f)
            }
            ModuGlyph.REDO -> {
                val path = Path().apply {
                    moveTo(19.4f * s, 10.4f * s)
                    cubicTo(17.6f * s, 6.4f * s, 13.4f * s, 4.6f * s, 9.6f * s, 6f * s)
                    cubicTo(5.6f * s, 7.4f * s, 4f * s, 11.6f * s, 5.8f * s, 15.4f * s)
                    cubicTo(7f * s, 18f * s, 9.6f * s, 19.4f * s, 12.2f * s, 19.6f * s)
                }
                drawPath(path, color, style = Stroke(sw, cap = StrokeCap.Round))
                line(19.6f, 4.4f, 19.6f, 10.6f); line(19.6f, 10.6f, 13.4f, 10.6f)
            }
            ModuGlyph.SCISSORS -> {
                drawCircle(color, 2.6f * s, p(6.4f, 17.6f), style = Stroke(sw))
                drawCircle(color, 2.6f * s, p(6.4f, 6.4f), style = Stroke(sw))
                line(8.6f, 8.2f, 19.6f, 18.4f)
                line(8.6f, 15.8f, 19.6f, 5.6f)
            }
            ModuGlyph.ARROWS -> {
                line(12f, 4f, 12f, 20f); line(4f, 12f, 20f, 12f)
                line(12f, 4f, 9.4f, 6.6f); line(12f, 4f, 14.6f, 6.6f)
                line(12f, 20f, 9.4f, 17.4f); line(12f, 20f, 14.6f, 17.4f)
                line(4f, 12f, 6.6f, 9.4f); line(4f, 12f, 6.6f, 14.6f)
                line(20f, 12f, 17.4f, 9.4f); line(20f, 12f, 17.4f, 14.6f)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Componentes base
// ---------------------------------------------------------------------------------------------

// ---------------------------------------------------------------------------------------------
// Componentes base (estilo Adwaita / ModuBoard-Design)
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    container: Color = moduPalette().surface,
    borderColor: Color = moduPalette().border,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(container)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) { content() }
}

@Composable
fun ModuSection(
    title: String? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val p = moduPalette()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (title != null || action != null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title ?: "",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary,
                    letterSpacing = 0.2.sp,
                )
                action?.invoke()
            }
        }
        content()
    }
}

@Composable
fun ModuBackButton(onClick: () -> Unit) {
    val p = moduPalette()
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(p.surface)
            .border(1.dp, p.border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        ModuIcon(ModuGlyph.BACK, size = 18.dp, color = p.text)
    }
}

@Composable
fun ModuPageHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = moduPalette()
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ModuBackButton(onBack)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                color = p.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(subtitle, fontSize = 12.5.sp, color = p.textSecondary, maxLines = 2)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun ModuSwitch(checked: Boolean, enabled: Boolean = true, onCheckedChange: (Boolean) -> Unit) {
    val p = moduPalette()
    val offset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        label = "moduSwitch",
    )
    val track = when {
        checked -> p.accent
        p.dark -> Color(0xFF4A4A4A)
        else -> Color(0xFFD5D8DC)
    }
    Box(
        Modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(CircleShape)
            .background(if (enabled) track else track.copy(alpha = 0.5f))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = offset)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun ModuToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    divider: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val p = moduPalette()
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) p.text else p.textSecondary,
                lineHeight = 18.sp,
            )
            if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = p.textSecondary, lineHeight = 16.sp)
        }
        ModuSwitch(checked, enabled, onCheckedChange)
    }
    if (divider) ModuDivider()
}

@Composable
fun ModuDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(moduPalette().divider))
}

@Composable
fun ModuSliderRow(
    title: String,
    subtitle: String? = null,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    valueLabel: (Float) -> String,
    onValueChange: (Float) -> Unit,
    enabled: Boolean = true,
    divider: Boolean = true,
    resetLabel: String? = null,
    onReset: (() -> Unit)? = null,
) {
    val p = moduPalette()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) p.text else p.textSecondary,
                    lineHeight = 18.sp,
                )
                if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = p.textSecondary, lineHeight = 16.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    valueLabel(value),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) p.accentText else p.textSecondary,
                )
                if (resetLabel != null && onReset != null) {
                    Text(
                        resetLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(1.dp, p.border, CircleShape)
                            .clickable(enabled = enabled) { onReset() }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = p.accent,
                inactiveTrackColor = if (p.dark) Color(0xFF484848) else Color(0xFFE2E8F0),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
    }
    if (divider) ModuDivider()
}

@Composable
fun ModuSelectRow(
    title: String,
    subtitle: String? = null,
    value: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    enabled: Boolean = true,
    divider: Boolean = true,
) {
    val p = moduPalette()
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.second == value }?.first ?: value
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(enabled = enabled) { expanded = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) p.text else p.textSecondary,
                    lineHeight = 18.sp,
                )
                if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = p.textSecondary, lineHeight = 16.sp)
            }
            Row(
                Modifier
                    .width(150.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(p.surfaceAlt)
                    .border(1.dp, p.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    selectedLabel,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                ModuIcon(ModuGlyph.CHEVRON_DOWN, size = 14.dp, color = p.textSecondary)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = p.surface) {
            options.forEach { (label, valueToSet) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            label,
                            fontSize = 13.5.sp,
                            color = if (valueToSet == value) p.accentText else p.text,
                            fontWeight = if (valueToSet == value) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        expanded = false
                        if (valueToSet != value) onSelect(valueToSet)
                    },
                )
            }
        }
    }
    if (divider) ModuDivider()
}

@Composable
fun ModuActionRow(
    title: String,
    subtitle: String? = null,
    valueText: String? = null,
    danger: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    divider: Boolean = true,
) {
    val p = moduPalette()
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (danger) p.danger else p.text,
                lineHeight = 18.sp,
            )
            if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = p.textSecondary, lineHeight = 16.sp)
        }
        if (valueText != null) {
            Text(
                valueText,
                fontSize = 12.5.sp,
                color = p.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        if (trailing != null) trailing() else if (onClick != null) {
            ModuIcon(ModuGlyph.CHEVRON_RIGHT, size = 16.dp, color = p.textSecondary)
        }
    }
    if (divider) ModuDivider()
}

@Composable
fun ModuSegmented(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    glyphs: List<ModuGlyph>? = null,
) {
    val p = moduPalette()
    Row(
        modifier
            .clip(RoundedCornerShape(999.dp))
            .background(p.surfaceAlt)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, (label, value) ->
            val active = value == selected
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) p.surface else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val glyph = glyphs?.getOrNull(index)
                if (glyph != null) {
                    ModuIcon(glyph, size = 13.dp, color = if (active) p.text else p.textSecondary)
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) p.text else p.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ModuPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: String = "primary",
    icon: ModuGlyph? = null,
    enabled: Boolean = true,
) {
    val p = moduPalette()
    val background = when (variant) {
        "primary" -> p.accent
        "secondary" -> p.accentSoft
        "danger" -> p.danger.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val content = when (variant) {
        "primary" -> p.textOnAccent
        "secondary" -> p.accentText
        "danger" -> p.danger
        else -> p.accentText
    }
    Row(
        modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(background)
            .then(if (variant == "outline") Modifier.border(1.dp, p.accent, CircleShape) else Modifier)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) ModuIcon(icon, size = 15.dp, color = content.copy(alpha = if (enabled) 1f else 0.5f))
        Text(
            text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = content.copy(alpha = if (enabled) 1f else 0.5f),
            maxLines = 1,
        )
    }
}

@Composable
fun ModuAdvancedAccordion(forceOpen: Boolean = false, content: @Composable () -> Unit) {
    val p = moduPalette()
    var open by rememberSaveable(forceOpen) { mutableStateOf(forceOpen) }
    LaunchedEffect(forceOpen) { if (forceOpen) open = true }
    val rotation by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        label = "accordion",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(p.surface)
            .border(1.dp, p.border, RoundedCornerShape(20.dp)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { open = !open }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Ajustes avançados", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                Text("Opções detalhadas de ajuste fino", fontSize = 12.sp, color = p.textSecondary)
            }
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(p.surfaceAlt),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.rotate(rotation)) {
                    ModuIcon(ModuGlyph.CHEVRON_DOWN, size = 15.dp, color = p.textSecondary)
                }
            }
        }
        if (open) {
            Column(Modifier.fillMaxWidth()) {
                ModuDivider()
                content()
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Utilidades de leitura/escrita
// ---------------------------------------------------------------------------------------------

fun Context.moduPrefs(): SharedPreferences = prefs()

fun readBool(prefs: SharedPreferences, key: String, default: Boolean) = prefs.getBoolean(key, default)
fun readInt(prefs: SharedPreferences, key: String, default: Int) = prefs.getInt(key, default)
fun readFloat(prefs: SharedPreferences, key: String, default: Float) = prefs.getFloat(key, default)
fun readString(prefs: SharedPreferences, key: String, default: String) = prefs.getString(key, default) ?: default

fun percentLabel(value: Float): String = "${value.roundToInt()}%"

fun msLabel(value: Float): String = "${value.roundToInt()} ms"

fun scalePercent(value: Float): Float = value * 100f
fun percentToScale(value: Float): Float = value / 100f
