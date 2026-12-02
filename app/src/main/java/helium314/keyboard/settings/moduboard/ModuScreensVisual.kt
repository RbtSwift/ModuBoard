// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import helium314.keyboard.latin.moduboard.emoji.ModuEmojiIndex
import helium314.keyboard.latin.moduboard.emoji.ModuEmojiRecents
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs

/* ------------------------------------------ Aparência ----------------------------------------- */

@Composable
fun ModuAppearanceScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val themeMode = rememberStringPref(ModuPrefKeys.THEME_MODE, ModuPrefKeys.THEME_SYSTEM)

    // Estúdio de temas (Fase 8): abre em tela cheia por cima da Aparência
    var studio by remember { mutableStateOf<Pair<helium314.keyboard.latin.moduboard.theme.ModuTheme, Boolean>?>(null) }
    studio?.let { (theme, isNew) ->
        ModuThemeStudioScreen(initial = theme, isNew = isNew, onBack = { studio = null })
        return
    }

    ModuScreen(title = "Aparência e Temas", subtitle = "Visual, Emojis e Barra", onBack = onBack) {
        ModuGroup(title = "Tema do Aplicativo") {
            Column(Modifier.padding(16.dp)) {
                ModuThemePicker(themeMode) { setModuThemeMode(ctx, it) }
            }
            ModuDivider()
            ModuNote("Claro e Escuro valem para o ModuBoard; o teclado segue o sistema quando o modo é Sistema.")
        }

        // Galeria de temas (Fase 8): 4 básicos + Meus Temas + criar/importar
        ModuThemeGallery(onEdit = { theme, isNew -> studio = theme to isNew })

        ModuSettingsGroup(
            "Fundo e Cores",
            listOf(
                Settings.PREF_THEME_STYLE,
                Settings.PREF_NAVBAR_COLOR,
                "background_image",
                "background_image_landscape",
            ),
        )

        ModuSettingsGroup(
            "Teclas e Ícones",
            listOf(
                Settings.PREF_THEME_KEY_BORDERS,
                Settings.PREF_ICON_STYLE,
                Settings.PREF_ACCENT_SHIFTED_ICON,
                Settings.PREF_CUSTOM_ICON_NAMES,
            ),
        )

        ModuSettingsGroup(
            "Fontes e Texto",
            listOf(
                "custom_font",
                Settings.PREF_FONT_SCALE,
                Settings.PREF_SPACE_BAR_TEXT,
            ),
        )

        ModuNote(
            "Galeria e Estúdio .modutheme vivem neste app; fundo, fontes e cores usam as chaves do motor " +
                "(background_image, custom_font, theme_colors, navbar_color…).",
        )
    }
}

/* -------------------------------------------- Emojis ------------------------------------------ */

@Composable
fun ModuEmojiScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val dataset = remember { ModuEmojiIndex.load(ctx) }
    val recents = remember { ModuEmojiRecents.load(ctx) }

    ModuScreen(title = "Emojis", subtitle = "Visual, Emojis e Barra", onBack = onBack) {
        ModuGroup(title = "Central Emojibase Offline") {
            ModuActionRow(
                title = "${dataset.emojis.size} emojis · ${dataset.groups.size} categorias",
                subtitle = dataset.source.ifBlank { "Emojibase" } +
                    " · nomes e tags em PT-BR e EN, busca sem acentos",
                onClick = { },
                leading = { ModuColoredDot(Color(0xFFF59E0B), glyph = ModuGlyph.EMOJI) },
            )
            ModuActionRow(
                title = "Limpar recentes",
                subtitle = "${recents.size} emoji(s) no histórico do painel",
                onClick = { ModuEmojiRecents.clear(ctx) },
                leading = { ModuColoredDot(Color(0xFF64748B), glyph = ModuGlyph.CLOSE) },
                showDivider = false,
            )
        }

        ModuSettingsGroup(
            "Tecla e Painel",
            listOf(
                Settings.PREF_SHOW_EMOJI_KEY,
                Settings.PREF_EMOJI_SKIN_TONE,
                Settings.PREF_EMOJI_KEY_FIT,
            ),
        )

        ModuSettingsGroup(
            "Aparência dos Emojis",
            listOf(
                Settings.PREF_EMOJI_FONT_SCALE,
                "custom_emoji_font",
                Settings.PREF_SHOW_EMOJI_DESCRIPTIONS,
            ),
        )

        ModuSettingsGroup(
            "Sugestões e Busca",
            listOf(
                Settings.PREF_SUGGEST_EMOJIS,
                Settings.PREF_INLINE_EMOJI_SEARCH,
            ),
        )

        ModuNote(
            "O painel do teclado usa este mesmo índice (assets/emojibase/emojibase.json), " +
                "com abas por categoria, recentes persistidos e tons de pele no toque longo.",
        )
    }
}

/* ------------------------------------------ Barra Superior ------------------------------------ */

@Composable
fun ModuToolbarScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val mode = rememberStringPref(Settings.PREF_TOOLBAR_MODE, helium314.keyboard.latin.settings.Defaults.PREF_TOOLBAR_MODE)
    val hidden = mode == "HIDDEN"
    val expandable = mode == "EXPANDABLE"
    val prefs = ctx.prefs()
    // Algumas chaves só existem no catálogo para o modo atual; lidas aqui para as condições.
    val toolbarActive = !hidden

    ModuScreen(title = "Barra Superior", subtitle = "Visual, Emojis e Barra", onBack = onBack) {
        ModuSettingsGroup(
            "Modo e Visibilidade",
            listOf(Settings.PREF_TOOLBAR_MODE) +
                (if (hidden) listOf(Settings.PREF_TOOLBAR_HIDING_GLOBAL) else listOf(Settings.PREF_TOOLBAR_SWIPE_DOWN_TO_HIDE)) +
                (if (toolbarActive) listOf(
                    Settings.PREF_VARIABLE_TOOLBAR_DIRECTION,
                    Settings.PREF_SHOW_ONLY_TOOLBAR_WITH_HARDWARE_KEYBOARD,
                ) else emptyList()),
        )

        ModuSettingsGroup(
            "Teclas da Barra",
            (if (expandable) listOf(Settings.PREF_TOOLBAR_KEYS) else emptyList()) +
                listOf(Settings.PREF_PINNED_TOOLBAR_KEYS) +
                (if (toolbarActive) listOf(Settings.PREF_CLIPBOARD_TOOLBAR_KEYS) else emptyList()) +
                (if (expandable) listOf(
                    Settings.PREF_QUICK_PIN_TOOLBAR_KEYS,
                    Settings.PREF_AUTO_SHOW_TOOLBAR,
                    Settings.PREF_AUTO_HIDE_TOOLBAR,
                ) else emptyList()),
        )

        Text(
            text = "Modo atual: ${mode.lowercase()} · ${prefs.getString(Settings.PREF_TOOLBAR_KEYS, "")?.count { it == ';' } ?: 0} entradas de teclas.",
            fontSize = 11.5.sp,
            color = moduColors().subtle,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}
