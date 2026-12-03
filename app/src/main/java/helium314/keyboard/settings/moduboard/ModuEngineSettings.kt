// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.content.SharedPreferences
import android.view.inputmethod.InputMethodSubtype
import androidx.core.content.edit
import helium314.keyboard.latin.common.Constants.Subtype.ExtraValue
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.SettingsSubtype.Companion.toSettingsSubtype
import helium314.keyboard.latin.utils.LayoutType
import helium314.keyboard.latin.utils.LayoutUtils
import helium314.keyboard.latin.utils.LayoutUtilsCustom
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.SubtypeUtilsAdditional
import helium314.keyboard.latin.utils.getHasLocalizedNumberRow
import helium314.keyboard.latin.utils.getStringResourceOrName
import helium314.keyboard.latin.utils.locale
import helium314.keyboard.latin.utils.mainLayoutName
import helium314.keyboard.latin.utils.prefs
import java.io.File
import java.util.Locale

/**
 * Mapeamento das chaves reais do HeliBoard usadas nas três primeiras categorias.
 * Mantido num objeto puro para ser coberto por teste unitário (sem Context).
 */
object ModuPrefMap {
    /** Chaves de "Escrita & Correção" na ordem em que aparecem na tela. */
    val typingKeys = listOf(
        Settings.PREF_AUTO_CORRECTION,
        Settings.PREF_AUTO_CORRECT_CONFIDENCE,
        Settings.PREF_BACKSPACE_REVERTS_AUTOCORRECT,
        Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE,
        Settings.PREF_KEY_USE_DOUBLE_SPACE_PERIOD,
        Settings.PREF_AUTOSPACE_AFTER_PUNCTUATION,
        Settings.PREF_AUTOSPACE_AFTER_SUGGESTION,
        Settings.PREF_SHOW_SUGGESTIONS,
        Settings.PREF_BIGRAM_PREDICTIONS,
        Settings.PREF_SPELLCHECK_SUGGEST,
        Settings.PREF_MORE_AUTO_CORRECTION,
        Settings.PREF_AUTOCORRECT_CAPITALIZED_SUGGESTION,
        Settings.PREF_SHIFT_REMOVES_AUTOSPACE,
        Settings.PREF_ALWAYS_SHOW_SUGGESTIONS,
        Settings.PREF_ALWAYS_SHOW_SUGGESTIONS_EXCEPT_WEB_TEXT,
        Settings.PREF_CENTER_SUGGESTION_TEXT_TO_ENTER,
        Settings.PREF_SUGGEST_PUNCTUATION,
        Settings.PREF_URL_DETECTION,
    )

    /** Chaves de "Teclado & Layout" (fora as escalas indexadas por orientação). */
    val keyboardKeys = listOf(
        Settings.PREF_SHOW_NUMBER_ROW,
        Settings.PREF_LOCALIZED_NUMBER_ROW,
        Settings.PREF_SHOW_NUMBER_ROW_HINTS,
        Settings.PREF_SHOW_NUMBER_ROW_IN_SYMBOLS,
        Settings.PREF_POPUP_ON,
        Settings.PREF_VIBRATE_ON,
        Settings.PREF_VIBRATION_DURATION_SETTINGS,
        Settings.PREF_VIBRATE_IN_DND_MODE,
        Settings.PREF_SOUND_ON,
        Settings.PREF_KEYPRESS_SOUND_VOLUME,
        Settings.PREF_KEY_LONGPRESS_TIMEOUT,
        Settings.PREF_ABC_AFTER_SYMBOL_SPACE,
        Settings.PREF_ABC_AFTER_NUMPAD_SPACE,
    )

    /** Escalas salvas como Float com quatro variantes (retrato/paisagem/dobrável/tablet). */
    val scalePrefixes = listOf(
        Settings.PREF_KEYBOARD_HEIGHT_SCALE_PREFIX,
        Settings.PREF_BOTTOM_ROW_SCALE_PREFIX,
        Settings.PREF_BOTTOM_PADDING_SCALE_PREFIX,
        Settings.PREF_SIDE_PADDING_SCALE_PREFIX,
        Settings.PREF_KEY_GAP_SCALE_PREFIX,
    )

    /** Confiança da autocorreção: rótulo apresentado ↔ valor real (Float 0..1). */
    val confidenceLevels = listOf(
        "Modesta" to 0.3f,
        "Agressiva" to 0.6f,
        "Muito agressiva" to 0.9f,
    )

    fun confidenceLabel(value: Float): String = when {
        value <= 0.4f -> "Modesta"
        value <= 0.8f -> "Agressiva"
        else -> "Muito agressiva"
    }

    fun nearestConfidence(value: Float): String =
        confidenceLevels.minByOrNull { kotlin.math.abs(it.second - value) }?.first ?: "Agressiva"

    /** Rótulo curto usado no subtítulo do card da Home. */
    fun confidenceHomeLabel(value: Float): String = when {
        value <= 0.4f -> "Correção modesta"
        value <= 0.8f -> "Correção agressiva"
        else -> "Correção muito agressiva"
    }

    /** Tipos de layout listados em "Layouts secundários" (sem MAIN, emoji e clipboard). */
    val secondaryLayoutTypes = listOf(
        LayoutType.SYMBOLS,
        LayoutType.MORE_SYMBOLS,
        LayoutType.FUNCTIONAL,
        LayoutType.NUMBER,
        LayoutType.NUMBER_ROW,
        LayoutType.NUMPAD,
        LayoutType.NUMPAD_LANDSCAPE,
        LayoutType.DPAD,
        LayoutType.PHONE,
        LayoutType.PHONE_SYMBOLS,
    )
}

// ---------------------------------------------------------------------------------------------
// Idiomas / subtipos reais
// ---------------------------------------------------------------------------------------------

fun moduActiveSubtypes(): List<InputMethodSubtype> = SubtypeSettings.getEnabledSubtypes(true)

fun moduSubtypeLocale(subtype: InputMethodSubtype): Locale = subtype.locale()

fun moduSubtypeLanguageLabel(subtype: InputMethodSubtype): String {
    val locale = subtype.locale()
    val name = locale.getDisplayName(locale)
    return name.replaceFirstChar { it.uppercase() }
}

fun moduSubtypeLayoutLabel(subtype: InputMethodSubtype): String =
    moduLayoutLabel(subtype.mainLayoutName() ?: "qwerty")

fun moduAvailableLanguages(): List<InputMethodSubtype> =
    SubtypeSettings.getAllAvailableSubtypes().distinctBy { it.locale().toLanguageTag() }

fun moduEnableSubtype(context: Context, subtype: InputMethodSubtype) {
    SubtypeSettings.addEnabledSubtype(context.prefs(), subtype)
    SubtypeSettings.reloadEnabledSubtypes(context)
    ModuIme.refresh(context)
}

/** @return false quando é o último idioma ativo (não pode ser desativado). */
fun moduDisableSubtype(context: Context, subtype: InputMethodSubtype): Boolean {
    if (moduActiveSubtypes().size <= 1) return false
    val removed = SubtypeSettings.removeEnabledSubtype(context, subtype)
    if (removed) {
        SubtypeSettings.reloadEnabledSubtypes(context)
        ModuIme.refresh(context)
    }
    return removed
}

fun moduLayoutsForLocale(context: Context, locale: Locale): List<String> =
    LayoutUtils.getAvailableLayouts(LayoutType.MAIN, context, locale)
        .filter { it.isNotBlank() }
        .distinct()
        .sorted()

fun moduLayoutLabel(name: String): String = when (name.lowercase()) {
    "emoji_bottom_row" -> "Clássica (categorias)"
    "emoji_bottom_row_with_action" -> "Compacta com ações"
    "clip_bottom_row" -> "Padrão (alfabeto, espaço e apagar)"
    "clip_bottom_row_with_action" -> "Com tecla de ação"
    "qwerty" -> "QWERTY"
    "azerty" -> "AZERTY"
    "qwertz" -> "QWERTZ"
    "dvorak" -> "Dvorak"
    "colemak" -> "Colemak"
    "qwerty_es" -> "QWERTY ES"
    else -> name.replaceFirstChar { it.uppercase() }
}

fun moduLayoutDisplayName(name: String, context: Context): String =
    if (LayoutUtilsCustom.isCustomLayout(name)) LayoutUtilsCustom.getDisplayName(name)
    else name.getStringResourceOrName("layout_", context)

/** Troca o layout principal do subtipo, criando um subtipo adicional quando necessário. */
fun moduChangeMainLayout(context: Context, subtype: InputMethodSubtype, layoutName: String) {
    val from = subtype.toSettingsSubtype()
    if (from.layoutName(LayoutType.MAIN) == layoutName) return
    val to = from.withLayout(LayoutType.MAIN, layoutName)
    SubtypeUtilsAdditional.changeAdditionalSubtype(from, to, context)
    SubtypeSettings.reloadEnabledSubtypes(context)
    ModuIme.refresh(context)
}

fun moduIsLocalizedNumberRow(context: Context, subtype: InputMethodSubtype): Boolean =
    getHasLocalizedNumberRow(subtype, context.prefs())

fun moduSetLocalizedNumberRow(context: Context, subtype: InputMethodSubtype, enabled: Boolean) {
    val from = subtype.toSettingsSubtype()
    val to = from.with(ExtraValue.LOCALIZED_NUMBER_ROW, enabled.toString())
    SubtypeUtilsAdditional.changeAdditionalSubtype(from, to, context)
    SubtypeSettings.reloadEnabledSubtypes(context)
    ModuIme.refresh(context)
}

// ---------------------------------------------------------------------------------------------
// Teclado & Layout — layouts reais
// ---------------------------------------------------------------------------------------------

fun moduLayoutsForType(context: Context, type: LayoutType): List<String> =
    LayoutUtils.getAvailableLayouts(type, context).distinct().sorted()

fun moduDefaultLayout(type: LayoutType, prefs: SharedPreferences): String =
    Settings.readDefaultLayoutName(type, prefs)

fun moduSetDefaultLayout(context: Context, type: LayoutType, name: String?) {
    Settings.writeDefaultLayoutName(name, type, context.prefs())
    applyPrefChange(context, Settings.PREF_LAYOUT_PREFIX + type.name)
    helium314.keyboard.keyboard.KeyboardSwitcher.getInstance().setThemeNeedsReload()
}

fun moduCustomLayoutFiles(context: Context, type: LayoutType): List<File> =
    LayoutUtilsCustom.getLayoutFiles(type, context).sortedBy { it.name }

fun moduAllCustomLayouts(context: Context): List<Pair<LayoutType, File>> =
    LayoutType.entries.flatMap { type -> moduCustomLayoutFiles(context, type).map { type to it } }

fun moduCreateCustomLayout(
    context: Context,
    type: LayoutType,
    displayName: String,
    content: String,
    locale: Locale? = null,
): String? {
    if (displayName.isBlank() || !LayoutUtilsCustom.checkLayout(content, context)) return null
    val name = LayoutUtilsCustom.getLayoutName(displayName.trim(), type, locale)
    LayoutUtilsCustom.getLayoutFile(name, type, context).writeText(content)
    LayoutUtilsCustom.onLayoutFileChanged()
    return name
}

fun moduDeleteCustomLayout(context: Context, type: LayoutType, file: File) {
    LayoutUtilsCustom.deleteLayout(file.name, type, context)
}

fun moduResetKeyboardHeight(context: Context) {
    val prefs = context.prefs()
    val defaults = Defaults.PREF_KEYBOARD_HEIGHT_SCALE
    (defaults.indices).forEach { index ->
        val key = helium314.keyboard.latin.settings.createPrefKeyForBooleanSettings(
            Settings.PREF_KEYBOARD_HEIGHT_SCALE_PREFIX, index, 2
        )
        prefs.edit { putFloat(key, defaults[index]) }
        applyPrefChange(context, key)
    }
}
