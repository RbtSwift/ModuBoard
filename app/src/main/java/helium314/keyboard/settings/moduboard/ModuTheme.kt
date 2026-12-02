// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import helium314.keyboard.latin.utils.prefs

/**
 * Design system do protótipo (Fase 2): paleta Adwaita + destaque ModuDock (#FF6EA0),
 * raios de borda, cartões agrupados e tipografia do `_ui-prototype/`.
 */
@Immutable
data class ModuColors(
    val isDark: Boolean,
    val accent: Color,
    val accentText: Color,
    val onAccent: Color,
    val background: Color,
    val card: Color,
    val border: Color,
    val divider: Color,
    val text: Color,
    val subtle: Color,
    val press: Color,
    val switchOff: Color,
    val track: Color,
    val successBg: Color,
    val successText: Color,
    val accentSoft: Color,
)

val ModuLightColors = ModuColors(
    isDark = false,
    accent = Color(0xFFFF6EA0),
    accentText = Color(0xFFD93870),
    onAccent = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAFA),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFE2E8F0),
    divider = Color(0xFFF1F5F9),
    text = Color(0xFF1E1E1E),
    subtle = Color(0xFF64748B),
    press = Color(0xFFF4F6F9),
    switchOff = Color(0xFFD5D8DC),
    track = Color(0x4794A3B8),
    successBg = Color(0x1F26A269),
    successText = Color(0xFF1D7A4F),
    accentSoft = Color(0x1FFFC2D8),
)

val ModuDarkColors = ModuColors(
    isDark = true,
    accent = Color(0xFFFF6EA0),
    accentText = Color(0xFFFF8BB3),
    onAccent = Color(0xFF2A1220),
    background = Color(0xFF1E1E1E),
    card = Color(0xFF2A2A2A),
    border = Color(0xFF3A3A3A),
    divider = Color(0xFF363636),
    text = Color(0xFFF3F4F6),
    subtle = Color(0xFF9CA3AF),
    press = Color(0xFF303030),
    switchOff = Color(0xFF484848),
    track = Color(0x24FFFFFF),
    successBg = Color(0x2957E389),
    successText = Color(0xFF8FF0A4),
    accentSoft = Color(0x33FF6EA0),
)

val LocalModuColors = staticCompositionLocalOf { ModuLightColors }

@Composable
fun moduColors(): ModuColors = LocalModuColors.current

@Composable
fun ModuTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (dark) ModuDarkColors else ModuLightColors
    val base = Typography()
    val typography = Typography(
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.Bold),
    )
    val scheme = if (dark) darkColorScheme(
        primary = c.accent,
        onPrimary = Color.White,
        secondary = c.subtle,
        background = c.background,
        onBackground = c.text,
        surface = c.card,
        onSurface = c.text,
        surfaceVariant = c.card,
        onSurfaceVariant = c.subtle,
        outline = c.border,
        error = Color(0xFFE01B24),
    ) else lightColorScheme(
        primary = c.accent,
        onPrimary = Color.White,
        secondary = c.subtle,
        background = c.background,
        onBackground = c.text,
        surface = c.card,
        onSurface = c.text,
        surfaceVariant = c.card,
        onSurfaceVariant = c.subtle,
        outline = c.border,
        error = Color(0xFFC01C28),
    )
    CompositionLocalProvider(LocalModuColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

/** Chaves das preferências próprias do ModuBoard (fora do motor do HeliBoard). */
object ModuPrefKeys {
    const val THEME_MODE = "moduboard_theme_mode" // system | light | dark
    const val MODULE_PREFIX = "moduboard_module_"
    const val ACTION_ICONS_ON_ENTER = "moduboard_action_icons_on_enter"

    const val THEME_SYSTEM = "system"
    const val THEME_LIGHT = "light"
    const val THEME_DARK = "dark"

    fun module(key: String) = MODULE_PREFIX + key
}

/** Resolve o tema do app a partir da preferência ModuBoard (Sistema/Claro/Escuro). */
@Composable
fun moduThemeDark(context: Context = LocalContext.current): Boolean {
    val mode = context.prefs().getString(ModuPrefKeys.THEME_MODE, ModuPrefKeys.THEME_SYSTEM)
        ?: ModuPrefKeys.THEME_SYSTEM
    return when (mode) {
        ModuPrefKeys.THEME_LIGHT -> false
        ModuPrefKeys.THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }
}
