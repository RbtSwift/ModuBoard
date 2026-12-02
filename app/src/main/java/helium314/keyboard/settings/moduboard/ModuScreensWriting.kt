// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.JniUtils
import helium314.keyboard.latin.utils.SubtypeLocaleUtils.displayName
import helium314.keyboard.latin.utils.SubtypeLocaleUtils.getMainLayoutDisplayName
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.locale
import helium314.keyboard.latin.utils.mainLayoutName
import helium314.keyboard.latin.utils.prefs
import java.util.Locale

/* ------------------------------------------ Idiomas ------------------------------------------- */

@Composable
fun ModuLanguagesScreen(onBack: () -> Unit, onManageLanguages: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val enabled = remember(tick) { SubtypeSettings.getEnabledSubtypes(true) }
    val savePerApp = rememberBoolPref(Settings.PREF_SAVE_SUBTYPE_PER_APP, Defaults.PREF_SAVE_SUBTYPE_PER_APP)
    val langKey = rememberBoolPref(Settings.PREF_SHOW_LANGUAGE_SWITCH_KEY, Defaults.PREF_SHOW_LANGUAGE_SWITCH_KEY)

    ModuScreen(title = "Idiomas", subtitle = "Escrita e Idiomas", onBack = onBack) {
        ModuGroup(title = "Idiomas Ativos") {
            enabled.forEachIndexed { index, subtype ->
                val layout = subtype.mainLayoutName()?.let { getMainLayoutDisplayName(it) }
                ModuSwitchRow(
                    title = subtype.displayName(),
                    subtitle = layout ?: "Layout padrão",
                    checked = true,
                    onCheckedChange = { on ->
                        if (!on && enabled.size > 1 && SubtypeSettings.removeEnabledSubtype(ctx, subtype)) tick++
                    },
                    showDivider = index < enabled.size - 1,
                )
            }
        }

        ModuGroup(title = "Idioma e Layout") {
            ModuActionRow(
                title = "Gerenciar idiomas e layouts",
                subtitle = "Adicionar idiomas, escolher o layout principal e o idioma secundário",
                onClick = onManageLanguages,
                leading = { ModuCategoryIcon(ModuCategory.LANGUAGES) },
            )
            ModuActionRow(
                title = "Sugestões em todos os idiomas ativos",
                subtitle = "Com ${enabled.size} idioma(s), o motor prevê e corrige sem trocar de layout",
                onClick = { },
                leading = { ModuColoredDot(androidx.compose.ui.graphics.Color(0xFF3584E4), glyph = ModuGlyph.GLOBE) },
                showDivider = false,
            )
        }

        ModuGroup(title = "Troca de Idioma") {
            ModuSwitchRow(
                title = "Tecla de troca de idioma",
                subtitle = "Mostra o globo ao lado da barra de espaço",
                checked = langKey.value,
                onCheckedChange = { langKey.set(ctx, it) },
                showDivider = false,
            )
        }

        ModuSettingsGroup(
            "Comportamento e Subtipos",
            listOf(Settings.PREF_LANGUAGE_SWITCH_KEY, Settings.PREF_SAVE_SUBTYPE_PER_APP),
        )

        ModuGroup(title = "Adicionar Idioma") {
            val candidates = listOf(
                Locale.forLanguageTag("pt-BR"),
                Locale.forLanguageTag("en-US"),
                Locale.forLanguageTag("es-ES"),
            )
            val pending = candidates.filter { locale ->
                enabled.none { it.locale().language == locale.language && it.locale().country == locale.country }
            }
            if (pending.isEmpty()) {
                ModuNote("Todos os idiomas sugeridos já estão ativos.")
            } else {
                pending.forEachIndexed { index, locale ->
                    val subtype = SubtypeSettings.getResourceSubtypesForLocale(locale).firstOrNull()
                    val label = locale.getDisplayName(Locale.forLanguageTag("pt-BR"))
                        .replaceFirstChar { it.uppercase() }
                    ModuActionRow(
                        title = label,
                        subtitle = if (subtype != null) "Adicionar ao teclado" else "Dicionário indisponível",
                        onClick = {
                            if (subtype != null) {
                                SubtypeSettings.addEnabledSubtype(ctx.prefs(), subtype)
                                tick++
                            }
                        },
                        leading = {
                            ModuColoredDot(
                                androidx.compose.ui.graphics.Color(0xFF3584E4),
                                glyph = ModuGlyph.GLOBE,
                            )
                        },
                        showDivider = index < pending.size - 1,
                    )
                }
            }
        }

        ModuNote(
            "O layout principal e o idioma secundário são definidos no gerenciador de idiomas; " +
                "o par por aplicativo usa save_subtype_per_app.",
        )
    }
}

/* ------------------------------------- Digitação e Tamanho ------------------------------------ */

@Composable
fun ModuTypingScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val sound = rememberBoolPref(Settings.PREF_SOUND_ON, Defaults.PREF_SOUND_ON)
    val vibrate = rememberBoolPref(Settings.PREF_VIBRATE_ON, Defaults.PREF_VIBRATE_ON)
    val hints = rememberBoolPref(Settings.PREF_SHOW_HINTS, Defaults.PREF_SHOW_HINTS)
    val numberRow = rememberBoolPref(Settings.PREF_SHOW_NUMBER_ROW, Defaults.PREF_SHOW_NUMBER_ROW)
    val gesture = rememberBoolPref(Settings.PREF_GESTURE_INPUT, Defaults.PREF_GESTURE_INPUT)

    ModuScreen(title = "Digitação e Tamanho", subtitle = "Escrita e Idiomas", onBack = onBack) {
        ModuSettingsGroup(
            "Geometria do Teclado",
            listOf(
                Settings.PREF_KEYBOARD_HEIGHT_SCALE_PREFIX,
                Settings.PREF_BOTTOM_ROW_SCALE_PREFIX,
                Settings.PREF_BOTTOM_PADDING_SCALE_PREFIX,
                Settings.PREF_SIDE_PADDING_SCALE_PREFIX,
                Settings.PREF_KEY_GAP_SCALE_PREFIX,
                Settings.PREF_SPACE_BAR_TEXT,
            ),
        )

        ModuSettingsGroup(
            "Fontes e Dicas",
            listOf(Settings.PREF_FONT_SCALE) +
                (if (hints.value) listOf(Settings.PREF_HINT_FONT_SCALE) else emptyList()),
        )

        ModuSettingsGroup(
            "Linha Numérica",
            listOf(Settings.PREF_SHOW_NUMBER_ROW) +
                (if (numberRow.value) listOf(Settings.PREF_LOCALIZED_NUMBER_ROW)
                else listOf(Settings.PREF_SHOW_NUMBER_ROW_IN_SYMBOLS)) +
                (if (numberRow.value && hints.value) listOf(Settings.PREF_SHOW_NUMBER_ROW_HINTS) else emptyList()),
        )

        ModuSettingsGroup(
            "Som e Vibração",
            listOf(Settings.PREF_SOUND_ON) +
                (if (sound.value) listOf(Settings.PREF_KEYPRESS_SOUND_VOLUME) else emptyList()) +
                listOf(Settings.PREF_VIBRATE_ON) +
                (if (vibrate.value) listOf(
                    Settings.PREF_VIBRATION_DURATION_SETTINGS,
                    Settings.PREF_VIBRATE_IN_DND_MODE,
                ) else emptyList()),
        )

        ModuSettingsGroup(
            "Teclas e Pop-ups",
            listOf(Settings.PREF_POPUP_ON, Settings.PREF_KEY_LONGPRESS_TIMEOUT),
        )

        ModuNote(
            "Altura, espaçamentos e fontes usam as mesmas chaves do motor " +
                "(keyboard_height_scale, bottom_row_scale, font_scale, hint_font_scale…); " +
                "gestos: digitação por deslize ${if (JniUtils.sHaveGestureLib) "disponível" else "indisponível"}.",
        )
    }
}

/* ------------------------------------ Correção e Sugestões ----------------------------------- */

@Composable
fun ModuCorrectionScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val autocorrect = rememberBoolPref(Settings.PREF_AUTO_CORRECTION, Defaults.PREF_AUTO_CORRECTION)
    val suggestions = rememberBoolPref(Settings.PREF_SHOW_SUGGESTIONS, Defaults.PREF_SHOW_SUGGESTIONS)
    val always = rememberBoolPref(Settings.PREF_ALWAYS_SHOW_SUGGESTIONS, Defaults.PREF_ALWAYS_SHOW_SUGGESTIONS)
    val gesture = rememberBoolPref(Settings.PREF_GESTURE_INPUT, Defaults.PREF_GESTURE_INPUT)
    val punctuation = rememberBoolPref(Settings.PREF_SUGGEST_PUNCTUATION, Defaults.PREF_SUGGEST_PUNCTUATION)
    val personalized = rememberBoolPref(Settings.PREF_KEY_USE_PERSONALIZED_DICTS, Defaults.PREF_KEY_USE_PERSONALIZED_DICTS)

    ModuScreen(title = "Correção e Sugestões", subtitle = "Escrita e Idiomas", onBack = onBack) {
        ModuSettingsGroup(
            "Autocorreção",
            listOf(Settings.PREF_AUTO_CORRECTION) +
                (if (autocorrect.value) listOf(
                    Settings.PREF_MORE_AUTO_CORRECTION,
                    Settings.PREF_AUTO_CORRECT_CONFIDENCE,
                    Settings.PREF_AUTOCORRECT_SHORTCUTS,
                    Settings.PREF_AUTOCORRECT_CAPITALIZED_SUGGESTION,
                    Settings.PREF_BACKSPACE_REVERTS_AUTOCORRECT,
                ) else emptyList()) +
                listOf(Settings.PREF_AUTO_CAP, Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE),
        )

        ModuSettingsGroup(
            "Regras de Espaço",
            listOf(
                Settings.PREF_KEY_USE_DOUBLE_SPACE_PERIOD,
                Settings.PREF_AUTOSPACE_AFTER_PUNCTUATION,
                Settings.PREF_AUTOSPACE_AFTER_SUGGESTION,
            ) + (if (gesture.value) listOf(
                Settings.PREF_AUTOSPACE_BEFORE_GESTURE_TYPING,
                Settings.PREF_AUTOSPACE_AFTER_GESTURE_TYPING,
            ) else emptyList()) + listOf(Settings.PREF_SHIFT_REMOVES_AUTOSPACE),
        )

        ModuSettingsGroup(
            "Sugestões",
            listOf(Settings.PREF_SHOW_SUGGESTIONS) +
                (if (suggestions.value) listOf(Settings.PREF_ALWAYS_SHOW_SUGGESTIONS) else emptyList()) +
                (if (suggestions.value && always.value)
                    listOf(Settings.PREF_ALWAYS_SHOW_SUGGESTIONS_EXCEPT_WEB_TEXT) else emptyList()) +
                (if (suggestions.value) listOf(Settings.PREF_CENTER_SUGGESTION_TEXT_TO_ENTER) else emptyList()) +
                listOf(Settings.PREF_SUGGEST_EMOJIS, Settings.PREF_INLINE_EMOJI_SEARCH) +
                (if (personalized.value) listOf(
                    Settings.PREF_KEY_USE_PERSONALIZED_DICTS,
                    Settings.PREF_ADD_TO_PERSONAL_DICTIONARY,
                ) else listOf(Settings.PREF_KEY_USE_PERSONALIZED_DICTS)) +
                listOf(Settings.PREF_BIGRAM_PREDICTIONS),
        )

        ModuSettingsGroup(
            "Pontuação e Corretor",
            listOf(Settings.PREF_SUGGEST_PUNCTUATION) +
                (if (punctuation.value) listOf(Settings.PREF_PUNCTUATION_SUGGESTIONS) else emptyList()) +
                listOf(Settings.PREF_SUGGEST_CLIPBOARD_CONTENT, Settings.PREF_SPELLCHECK_SUGGEST),
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Os toggles gravam nas chaves nativas do motor e valem na hora no teclado.",
                    color = moduColors().subtle,
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
