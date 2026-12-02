// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import helium314.keyboard.latin.utils.prefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// ---------------------------------------------------------------------------------------------
// Aparência do aplicativo — fonte única de verdade reativa
// ---------------------------------------------------------------------------------------------

enum class ModuAppearanceMode(val id: String, val label: String) {
    SYSTEM("system", "Sistema"),
    LIGHT("light", "Claro"),
    DARK("dark", "Escuro");

    companion object {
        fun from(id: String?): ModuAppearanceMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

object ModuAppearance {
    private val _mode = MutableStateFlow(ModuAppearanceMode.SYSTEM)
    val mode: StateFlow<ModuAppearanceMode> = _mode.asStateFlow()

    /** Relê a preferência gravada (usado ao abrir o app e quando o backup é restaurado). */
    fun sync(context: Context) {
        _mode.value = ModuAppearanceMode.from(
            context.prefs().getString(ModuPrefs.APPEARANCE, ModuAppearanceMode.SYSTEM.id)
        )
    }

    /** Aplica instantaneamente em toda a UI e persiste a escolha. */
    fun set(context: Context, mode: ModuAppearanceMode) {
        context.prefs().edit { putString(ModuPrefs.APPEARANCE, mode.id) }
        _mode.value = mode
    }
}

// ---------------------------------------------------------------------------------------------
// Tokens de cor (Claro/Escuro) — mesmos valores do ModuBoard-Design
// ---------------------------------------------------------------------------------------------

data class ModuPalette(
    val dark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val divider: Color,
    val text: Color,
    val textSecondary: Color,
    val textOnAccent: Color,
    val accent: Color,
    val accentText: Color,
    val accentSoft: Color,
    val green: Color,
    val greenFill: Color,
    val greenSoft: Color,
    val amber: Color,
    val amberFill: Color,
    val amberSoft: Color,
    val danger: Color,
    val heroGlow: Color,
    val navSurface: Color,
    val scrim: Color,
)

val ModuLightPalette = ModuPalette(
    dark = false,
    background = Color(0xFFFAFAFA),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF4F6F9),
    border = Color(0xFFE2E8F0),
    divider = Color(0xFFF1F5F9),
    text = Color(0xFF1E1E1E),
    textSecondary = Color(0xFF64748B),
    textOnAccent = Color(0xFFFFFFFF),
    accent = Color(0xFFFF6EA0),
    accentText = Color(0xFFD93870),
    accentSoft = Color(0x1FFF6EA0),
    green = Color(0xFF1D7A4F),
    greenFill = Color(0xFF26A269),
    greenSoft = Color(0x1F26A269),
    amber = Color(0xFFB54B00),
    amberFill = Color(0xFFE66100),
    amberSoft = Color(0x24E66100),
    danger = Color(0xFFC01C28),
    heroGlow = Color(0xFFFCECF2),
    navSurface = Color(0xFFFFFFFF),
    scrim = Color(0x73000000),
)

val ModuDarkPalette = ModuPalette(
    dark = true,
    background = Color(0xFF1E1E1E),
    surface = Color(0xFF2A2A2A),
    surfaceAlt = Color(0xFF323232),
    border = Color(0xFF3A3A3A),
    divider = Color(0xFF363636),
    text = Color(0xFFF3F4F6),
    textSecondary = Color(0xFF9CA3AF),
    textOnAccent = Color(0xFFFFFFFF),
    accent = Color(0xFFFF6EA0),
    accentText = Color(0xFFFFA3C2),
    accentSoft = Color(0x2EFF6EA0),
    green = Color(0xFF8FF0A4),
    greenFill = Color(0xFF57E389),
    greenSoft = Color(0x3826A269),
    amber = Color(0xFFFFBE6F),
    amberFill = Color(0xFFE66100),
    amberSoft = Color(0x38E66100),
    danger = Color(0xFFF66151),
    heroGlow = Color(0xFF36222B),
    navSurface = Color(0xFF252525),
    scrim = Color(0x8C000000),
)

val LocalModuPalette = staticCompositionLocalOf { ModuLightPalette }

val ModuPalette.extended: ModuPalette get() = this

@Composable
fun moduPalette(): ModuPalette = LocalModuPalette.current

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/**
 * Tema raiz do ModuBoard. Observa [ModuAppearance.mode], então trocar entre Sistema/Claro/Escuro
 * recompõe a árvore inteira na hora e atualiza os ícones das barras do sistema.
 */
@Composable
fun ModuTheme(content: @Composable () -> Unit) {
    val mode by ModuAppearance.mode.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) {
        ModuAppearanceMode.LIGHT -> false
        ModuAppearanceMode.DARK -> true
        ModuAppearanceMode.SYSTEM -> systemDark
    }
    val palette = if (dark) ModuDarkPalette else ModuLightPalette
    val scheme = if (dark) darkColorScheme(
        primary = palette.accent,
        onPrimary = Color.White,
        background = palette.background,
        onBackground = palette.text,
        surface = palette.surface,
        onSurface = palette.text,
        surfaceVariant = palette.surfaceAlt,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border,
        error = palette.danger,
    ) else lightColorScheme(
        primary = palette.accent,
        onPrimary = Color.White,
        background = palette.background,
        onBackground = palette.text,
        surface = palette.surface,
        onSurface = palette.text,
        surfaceVariant = palette.surfaceAlt,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border,
        error = palette.danger,
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity() ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalModuPalette provides palette) {
        MaterialTheme(colorScheme = scheme) {
            Surface(color = palette.background, contentColor = palette.text) {
                Box(Modifier.fillMaxSize().background(palette.background)) { content() }
            }
        }
    }
}

/** Gradiente rosa suave no topo, igual ao cabeçalho do ModuBoard-Design. */
@Composable
fun ModuTopGlow(modifier: Modifier = Modifier, height: Dp = 300.dp) {
    val p = moduPalette()
    Box(
        modifier
            .fillMaxWidth()
            .size(height = height, width = Dp.Unspecified)
            .background(
                Brush.verticalGradient(
                    listOf(
                        p.heroGlow.copy(alpha = if (p.dark) 0.58f else 1f),
                        p.heroGlow.copy(alpha = if (p.dark) 0.18f else 0.55f),
                        Color.Transparent,
                    )
                )
            )
    )
}

// ---------------------------------------------------------------------------------------------
// Marca e ilustração do teclado com o Slot Superior de IA
// ---------------------------------------------------------------------------------------------

@Composable
fun ModuLogo(size: Dp = 34.dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.linearGradient(listOf(Color(0xFFFF6EA0), Color(0xFFD93870)))),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = this.size.width / 36f
            fun key(x: Float, y: Float, alpha: Float) = drawRoundRect(
                Color.White.copy(alpha = alpha),
                Offset(x * s, y * s),
                Size(5.5f * s, 5.5f * s),
                CornerRadius(1.8f * s),
            )
            key(7f, 8f, 0.96f); key(15.25f, 8f, 0.96f); key(23.5f, 8f, 0.72f)
            key(7f, 15.5f, 0.82f); key(15.25f, 15.5f, 0.96f); key(23.5f, 15.5f, 0.96f)
            drawRoundRect(Color.White, Offset(9 * s, 23.2f * s), Size(18 * s, 4.8f * s), CornerRadius(2.4f * s))
        }
    }
}

@Composable
fun KeyboardHeroIllustration(modifier: Modifier = Modifier, aiEnabled: Boolean) {
    val p = moduPalette()
    val frameBg = if (p.dark) Color(0xFF202227) else Color(0xFFF4F1F4)
    val frameBorder = if (p.dark) Color(0xFF3A3E48) else Color(0xFFE5D8E0)
    val keyBg = if (p.dark) Color(0xFF32353D) else Color(0xFFFFFFFF)
    val fnKeyBg = if (p.dark) Color(0xFF292C33) else Color(0xFFEAE0E6)
    val keyStroke = if (p.dark) Color(0xFF424651) else Color(0xFFE2D6DD)
    val slotBg = if (p.dark) Color(0xFF33202A) else Color(0xFFFFF0F5)
    val slotBorder = if (p.dark) Color(0xFF6E3550) else Color(0xFFFFC4D9)
    val accent = p.accent

    Canvas(modifier.fillMaxWidth().aspectRatio(320f / 144f)) {
        val sx = size.width / 320f
        val sy = size.height / 144f
        fun line(w: Float, color: Color, x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * sx, y1 * sy), Offset(x2 * sx, y2 * sy), w * sx)

        drawRoundRect(frameBg, Offset(8 * sx, 8 * sy), Size(304 * sx, 128 * sy), CornerRadius(18 * sx))
        drawRoundRect(
            frameBorder, Offset(8 * sx, 8 * sy), Size(304 * sx, 128 * sy),
            CornerRadius(18 * sx), style = Stroke(1.5f * sx)
        )

        val slotAlpha = if (aiEnabled) 1f else 0.45f
        drawRoundRect(slotBg.copy(alpha = slotAlpha), Offset(18 * sx, 16 * sy), Size(284 * sx, 24 * sy), CornerRadius(12 * sx))
        drawRoundRect(
            slotBorder.copy(alpha = slotAlpha), Offset(18 * sx, 16 * sy), Size(284 * sx, 24 * sy),
            CornerRadius(12 * sx), style = Stroke(1.2f * sx)
        )
        drawCircle(accent.copy(alpha = slotAlpha), 6.5f * sx, Offset(31 * sx, 28 * sy))
        val chips = listOf(44f to 44f, 94f to 50f, 150f to 44f, 200f to 46f)
        chips.forEachIndexed { index, (x, w) ->
            drawRoundRect(keyBg.copy(alpha = slotAlpha), Offset(x * sx, 21.5f * sy), Size(w * sx, 13 * sy), CornerRadius(6.5f * sx))
            drawRoundRect(
                slotBorder.copy(alpha = slotAlpha), Offset(x * sx, 21.5f * sy), Size(w * sx, 13 * sy),
                CornerRadius(6.5f * sx), style = Stroke(0.9f * sx)
            )
            val barColor = if (index == 0) accent else p.textSecondary
            drawRoundRect(
                barColor.copy(alpha = slotAlpha * if (index == 0) 1f else 0.7f),
                Offset((x + 8) * sx, 26.5f * sy),
                Size((w - 16) * sx, 3 * sy),
                CornerRadius(1.5f * sx),
            )
        }
        drawCircle(fnKeyBg.copy(alpha = slotAlpha), 5 * sx, Offset(288 * sx, 28 * sy))
        line(1.2f, p.textSecondary.copy(alpha = slotAlpha), 286.2f, 26.2f, 289.8f, 29.8f)
        line(1.2f, p.textSecondary.copy(alpha = slotAlpha), 289.8f, 26.2f, 286.2f, 29.8f)

        for (i in 0 until 10) {
            drawRoundRect(keyBg, Offset((18 + i * 28.8f) * sx, 48 * sy), Size(24.5f * sx, 19 * sy), CornerRadius(5.5f * sx))
            drawRoundRect(
                keyStroke, Offset((18 + i * 28.8f) * sx, 48 * sy), Size(24.5f * sx, 19 * sy),
                CornerRadius(5.5f * sx), style = Stroke(1f * sx)
            )
        }
        for (i in 0 until 9) {
            drawRoundRect(keyBg, Offset((32 + i * 28.8f) * sx, 72 * sy), Size(24.5f * sx, 19 * sy), CornerRadius(5.5f * sx))
            drawRoundRect(
                keyStroke, Offset((32 + i * 28.8f) * sx, 72 * sy), Size(24.5f * sx, 19 * sy),
                CornerRadius(5.5f * sx), style = Stroke(1f * sx)
            )
        }
        drawRoundRect(fnKeyBg, Offset(18 * sx, 96 * sy), Size(36 * sx, 19 * sy), CornerRadius(5.5f * sx))
        for (i in 0 until 7) {
            drawRoundRect(keyBg, Offset((59 + i * 29) * sx, 96 * sy), Size(24.5f * sx, 19 * sy), CornerRadius(5.5f * sx))
            drawRoundRect(
                keyStroke, Offset((59 + i * 29) * sx, 96 * sy), Size(24.5f * sx, 19 * sy),
                CornerRadius(5.5f * sx), style = Stroke(1f * sx)
            )
        }
        drawRoundRect(fnKeyBg, Offset(264 * sx, 96 * sy), Size(38 * sx, 19 * sy), CornerRadius(5.5f * sx))

        drawRoundRect(fnKeyBg, Offset(18 * sx, 119 * sy), Size(40 * sx, 11.5f * sy), CornerRadius(5 * sx))
        drawRoundRect(fnKeyBg, Offset(63 * sx, 119 * sy), Size(26 * sx, 11.5f * sy), CornerRadius(5 * sx))
        drawRoundRect(keyBg, Offset(94 * sx, 119 * sy), Size(128 * sx, 11.5f * sy), CornerRadius(5.75f * sx))
        drawRoundRect(
            keyStroke, Offset(94 * sx, 119 * sy), Size(128 * sx, 11.5f * sy),
            CornerRadius(5.75f * sx), style = Stroke(1f * sx)
        )
        drawRoundRect(
            p.textSecondary.copy(alpha = 0.45f), Offset(140 * sx, 123.3f * sy),
            Size(36 * sx, 2.8f * sy), CornerRadius(1.4f * sx)
        )
        drawRoundRect(fnKeyBg, Offset(227 * sx, 119 * sy), Size(24 * sx, 11.5f * sy), CornerRadius(5 * sx))
        drawRoundRect(accent, Offset(256 * sx, 119 * sy), Size(46 * sx, 11.5f * sy), CornerRadius(5.75f * sx))
    }
}
