// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import helium314.keyboard.latin.common.Constants.Separators
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.SettingsSubtype
import helium314.keyboard.latin.settings.createPrefKeyForBooleanSettings
import helium314.keyboard.latin.settings.SettingsSubtype.Companion.toSettingsSubtype
import helium314.keyboard.latin.RichInputMethodManager
import helium314.keyboard.latin.utils.ScriptUtils.script
import helium314.keyboard.latin.utils.SubtypeUtilsAdditional
import helium314.keyboard.latin.utils.getDictionaryLocales
import helium314.keyboard.latin.utils.getSecondaryLocales
import helium314.keyboard.latin.utils.prefs
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ---------------------------------------------------------------------------------------------
// Estado real de cada módulo
// ---------------------------------------------------------------------------------------------

/**
 * Estado padrão de fábrica de cada módulo, derivado das chaves reais do motor HeliBoard 4.2
 * (`Defaults.kt`). O Assistente de IA é exclusivo do ModuBoard e nasce desligado.
 */
object ModuModuleDefaults {
    val enabled: Map<ModuModuleKey, Boolean> = mapOf(
        ModuModuleKey.AI_ASSISTANT to false,
        ModuModuleKey.CLIPBOARD to Defaults.PREF_ENABLE_CLIPBOARD_HISTORY,
        ModuModuleKey.CURSOR_TOUCHPAD to Defaults.PREF_DELETE_SWIPE,
        ModuModuleKey.TEXT_EXPANDER to Defaults.PREF_AUTOCORRECT_SHORTCUTS,
        ModuModuleKey.MULTILINGUAL to false,
        ModuModuleKey.KEY_POPUPS to Defaults.PREF_SHOW_HINTS,
        ModuModuleKey.GLIDE_TYPING to Defaults.PREF_GESTURE_INPUT,
        ModuModuleKey.SPLIT_KEYBOARD to Defaults.PREF_ENABLE_SPLIT_KEYBOARD,
        ModuModuleKey.PRIVACY_INCOGNITO to Defaults.PREF_ALWAYS_INCOGNITO_MODE,
        ModuModuleKey.PHYSICAL_KEYBOARD to Defaults.PREF_ENABLE_HARDWARE_KEYBOARD,
    )

    fun of(key: ModuModuleKey): Boolean = enabled[key] ?: false

    fun activeCount(): Int = ModuModules.count { of(it.key) }
}

/** Chaves do ModuBoard usadas para guardar o último estado dos gestos de cursor. */
private const val CURSOR_SAVED_HORIZONTAL = "modu_cursor_saved_horizontal"
private const val CURSOR_SAVED_VERTICAL = "modu_cursor_saved_vertical"
private const val CURSOR_SAVED_DELETE = "modu_cursor_saved_delete"

object ModuModuleState {
    /** Interruptor mestre do módulo: sempre a chave real do motor quando ela existe. */
    fun isEnabled(prefs: SharedPreferences, key: ModuModuleKey): Boolean = when (key) {
        ModuModuleKey.AI_ASSISTANT -> ModuPrefs.module(prefs, key)
        ModuModuleKey.CLIPBOARD ->
            prefs.getBoolean(Settings.PREF_ENABLE_CLIPBOARD_HISTORY, Defaults.PREF_ENABLE_CLIPBOARD_HISTORY)
        ModuModuleKey.TEXT_EXPANDER ->
            prefs.getBoolean(Settings.PREF_AUTOCORRECT_SHORTCUTS, Defaults.PREF_AUTOCORRECT_SHORTCUTS)
        ModuModuleKey.CURSOR_TOUCHPAD -> cursorEnabled(prefs)
        ModuModuleKey.KEY_POPUPS ->
            prefs.getBoolean(Settings.PREF_SHOW_HINTS, Defaults.PREF_SHOW_HINTS)
        ModuModuleKey.GLIDE_TYPING ->
            prefs.getBoolean(Settings.PREF_GESTURE_INPUT, Defaults.PREF_GESTURE_INPUT)
        ModuModuleKey.SPLIT_KEYBOARD -> ergonomicEnabled(prefs)
        ModuModuleKey.PRIVACY_INCOGNITO ->
            prefs.getBoolean(Settings.PREF_ALWAYS_INCOGNITO_MODE, Defaults.PREF_ALWAYS_INCOGNITO_MODE)
        ModuModuleKey.PHYSICAL_KEYBOARD ->
            prefs.getBoolean(Settings.PREF_ENABLE_HARDWARE_KEYBOARD, Defaults.PREF_ENABLE_HARDWARE_KEYBOARD)
        else -> prefs.getBoolean(
            ModuPrefs.MODULE_PREFIX + key.id,
            ModuModuleDefaults.of(key),
        )
    }

    fun setEnabled(prefs: SharedPreferences, key: ModuModuleKey, enabled: Boolean) {
        when (key) {
            ModuModuleKey.CLIPBOARD -> {
                prefs.edit { putBoolean(Settings.PREF_ENABLE_CLIPBOARD_HISTORY, enabled) }
                ModuPrefs.setModule(prefs, key, enabled)
            }
            ModuModuleKey.TEXT_EXPANDER -> {
                prefs.edit { putBoolean(Settings.PREF_AUTOCORRECT_SHORTCUTS, enabled) }
                ModuPrefs.setModule(prefs, key, enabled)
            }
            ModuModuleKey.CURSOR_TOUCHPAD -> setCursorEnabled(prefs, enabled)
            ModuModuleKey.KEY_POPUPS -> {
                prefs.edit { putBoolean(Settings.PREF_SHOW_HINTS, enabled) }
                ModuPrefs.setModule(prefs, key, enabled)
            }
            ModuModuleKey.GLIDE_TYPING -> {
                prefs.edit { putBoolean(Settings.PREF_GESTURE_INPUT, enabled) }
                ModuPrefs.setModule(prefs, key, enabled)
            }
            ModuModuleKey.SPLIT_KEYBOARD -> setErgonomicEnabled(prefs, enabled)
            ModuModuleKey.PRIVACY_INCOGNITO -> {
                prefs.edit { putBoolean(Settings.PREF_ALWAYS_INCOGNITO_MODE, enabled) }
                ModuPrefs.setModule(prefs, key, enabled)
            }
            ModuModuleKey.PHYSICAL_KEYBOARD -> {
                prefs.edit { putBoolean(Settings.PREF_ENABLE_HARDWARE_KEYBOARD, enabled) }
                ModuPrefs.setModule(prefs, key, enabled)
            }
            else -> ModuPrefs.setModule(prefs, key, enabled)
        }
    }

    // -----------------------------------------------------------------------------------------
    // Modo ergonômico: teclado dividido + uma mão (chaves reais indexadas do motor)
    // -----------------------------------------------------------------------------------------

    /** Quatro chaves reais de teclado dividido (retrato, paisagem, dobrado, dobrado em paisagem). */
    val splitKeys: List<String> get() = SplitKeyboardKeys

    /** Modo uma mão é indexado por 3 condições (paisagem, dividido, dobrado) → 8 chaves reais. */
    val oneHandedModeKeys: List<String> get() = OneHandedModeKeysAll
    val oneHandedGravityKeys: List<String> get() = OneHandedGravityKeysAll
    val oneHandedScaleKeys: List<String> get() = OneHandedScaleKeysAll

    fun splitEnabled(prefs: SharedPreferences): Boolean =
        splitKeys.any { prefs.getBoolean(it, Defaults.PREF_ENABLE_SPLIT_KEYBOARD) }

    fun oneHandedEnabled(prefs: SharedPreferences): Boolean =
        oneHandedModeKeys.any { prefs.getBoolean(it, Defaults.PREF_ONE_HANDED_MODE) }

    /** O módulo "Teclado Dividido & Uma Mão" está ativo com qualquer modo ergonômico real ligado. */
    fun ergonomicEnabled(prefs: SharedPreferences): Boolean = splitEnabled(prefs) || oneHandedEnabled(prefs)

    /** Desliga todos os modos ergonômicos ou liga o dividido em retrato (efeito visível imediato). */
    fun setErgonomicEnabled(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit {
            if (!enabled) {
                splitKeys.forEach { putBoolean(it, false) }
                oneHandedModeKeys.forEach { putBoolean(it, false) }
            } else {
                putBoolean(Settings.PREF_ENABLE_SPLIT_KEYBOARD, true)
            }
        }
        ModuPrefs.setModule(prefs, ModuModuleKey.SPLIT_KEYBOARD, enabled)
    }

    /** Gestos de cursor/touchpad estão ativos se algum deslize real estiver configurado. */
    fun cursorEnabled(prefs: SharedPreferences): Boolean =
        readString(prefs, Settings.PREF_SPACE_HORIZONTAL_SWIPE, Defaults.PREF_SPACE_HORIZONTAL_SWIPE) != SWIPE_NONE ||
            readString(prefs, Settings.PREF_SPACE_VERTICAL_SWIPE, Defaults.PREF_SPACE_VERTICAL_SWIPE) != SWIPE_NONE ||
            readBool(prefs, Settings.PREF_DELETE_SWIPE, Defaults.PREF_DELETE_SWIPE)

    /**
     * Desligar o módulo zera os deslizes reais (o que de fato desativa cursor/touchpad) guardando
     * a configuração anterior; ligar restaura exatamente o que estava configurado.
     */
    fun setCursorEnabled(prefs: SharedPreferences, enabled: Boolean) {
        if (!enabled) {
            prefs.edit {
                putString(CURSOR_SAVED_HORIZONTAL, readString(prefs, Settings.PREF_SPACE_HORIZONTAL_SWIPE, Defaults.PREF_SPACE_HORIZONTAL_SWIPE))
                putString(CURSOR_SAVED_VERTICAL, readString(prefs, Settings.PREF_SPACE_VERTICAL_SWIPE, Defaults.PREF_SPACE_VERTICAL_SWIPE))
                putBoolean(CURSOR_SAVED_DELETE, readBool(prefs, Settings.PREF_DELETE_SWIPE, Defaults.PREF_DELETE_SWIPE))
                putString(Settings.PREF_SPACE_HORIZONTAL_SWIPE, SWIPE_NONE)
                putString(Settings.PREF_SPACE_VERTICAL_SWIPE, SWIPE_NONE)
                putBoolean(Settings.PREF_DELETE_SWIPE, false)
            }
            ModuPrefs.setModule(prefs, ModuModuleKey.CURSOR_TOUCHPAD, false)
        } else {
            val horizontal = prefs.getString(CURSOR_SAVED_HORIZONTAL, null) ?: Defaults.PREF_SPACE_HORIZONTAL_SWIPE
            val vertical = prefs.getString(CURSOR_SAVED_VERTICAL, null) ?: Defaults.PREF_SPACE_VERTICAL_SWIPE
            val delete = if (prefs.contains(CURSOR_SAVED_DELETE)) {
                prefs.getBoolean(CURSOR_SAVED_DELETE, Defaults.PREF_DELETE_SWIPE)
            } else Defaults.PREF_DELETE_SWIPE
            prefs.edit {
                putString(Settings.PREF_SPACE_HORIZONTAL_SWIPE, if (horizontal == SWIPE_NONE) Defaults.PREF_SPACE_HORIZONTAL_SWIPE else horizontal)
                putString(Settings.PREF_SPACE_VERTICAL_SWIPE, vertical)
                putBoolean(Settings.PREF_DELETE_SWIPE, delete)
            }
            ModuPrefs.setModule(prefs, ModuModuleKey.CURSOR_TOUCHPAD, true)
        }
    }

    /** "Redefinir padrão": devolve os 10 módulos ao estado real de fábrica. */
    fun resetToDefaults(prefs: SharedPreferences) {
        ModuModules.forEach { module ->
            when (module.key) {
                ModuModuleKey.CURSOR_TOUCHPAD -> {
                    prefs.edit {
                        remove(CURSOR_SAVED_HORIZONTAL)
                        remove(CURSOR_SAVED_VERTICAL)
                        remove(CURSOR_SAVED_DELETE)
                        putString(Settings.PREF_SPACE_HORIZONTAL_SWIPE, Defaults.PREF_SPACE_HORIZONTAL_SWIPE)
                        putString(Settings.PREF_SPACE_VERTICAL_SWIPE, Defaults.PREF_SPACE_VERTICAL_SWIPE)
                        putBoolean(Settings.PREF_DELETE_SWIPE, Defaults.PREF_DELETE_SWIPE)
                    }
                    ModuPrefs.setModule(prefs, module.key, ModuModuleDefaults.of(module.key))
                }
                ModuModuleKey.SPLIT_KEYBOARD -> {
                    prefs.edit {
                        splitKeys.forEach { remove(it) }
                        oneHandedModeKeys.forEach { remove(it) }
                        oneHandedGravityKeys.forEach { remove(it) }
                        oneHandedScaleKeys.forEach { remove(it) }
                    }
                    ModuPrefs.setModule(prefs, module.key, ModuModuleDefaults.of(module.key))
                }
                else -> setEnabled(prefs, module.key, ModuModuleDefaults.of(module.key))
            }
        }
    }

    fun activeCount(prefs: SharedPreferences): Int = ModuModules.count { isEnabled(prefs, it.key) }
}

const val SWIPE_NONE = "NONE"

private fun prefKeys3(prefix: String): List<String> =
    (0 until 8).map { createPrefKeyForBooleanSettings(prefix, it, 3) }

// Listas de nível de arquivo: evitam ciclo de inicialização com [ENGINE_KEYS].
private val SplitKeyboardKeys = listOf(
    Settings.PREF_ENABLE_SPLIT_KEYBOARD,
    Settings.PREF_ENABLE_SPLIT_KEYBOARD_LANDSCAPE,
    Settings.PREF_ENABLE_SPLIT_KEYBOARD_FOLDED,
    Settings.PREF_ENABLE_SPLIT_KEYBOARD_FOLDED_LANDSCAPE,
)
private val OneHandedModeKeysAll = prefKeys3(Settings.PREF_ONE_HANDED_MODE_PREFIX)
private val OneHandedGravityKeysAll = prefKeys3(Settings.PREF_ONE_HANDED_GRAVITY_PREFIX)
private val OneHandedScaleKeysAll = prefKeys3(Settings.PREF_ONE_HANDED_SCALE_PREFIX)

/** Tamanho do espaçador central: 2 condições (paisagem, dobrado) → 4 chaves reais. */
fun splitSpacerKey(landscape: Boolean, folded: Boolean = false): String =
    createPrefKeyForBooleanSettings(Settings.PREF_SPLIT_SPACER_SCALE_PREFIX, (if (landscape) 1 else 0) + (if (folded) 2 else 0), 2)

/** Chaves do motor recarregadas quando um interruptor mestre muda. */
val ENGINE_KEYS = listOf(
    Settings.PREF_SPACE_HORIZONTAL_SWIPE,
    Settings.PREF_SPACE_VERTICAL_SWIPE,
    Settings.PREF_DELETE_SWIPE,
    Settings.PREF_ENABLE_CLIPBOARD_HISTORY,
    Settings.PREF_AUTOCORRECT_SHORTCUTS,
    Settings.PREF_SHOW_LANGUAGE_SWITCH_KEY,
    Settings.PREF_SPACE_TO_CHANGE_LANG,
    Settings.PREF_SHOW_HINTS,
    Settings.PREF_GESTURE_INPUT,
    Settings.PREF_ALWAYS_INCOGNITO_MODE,
    Settings.PREF_ENABLE_HARDWARE_KEYBOARD,
) + SplitKeyboardKeys + OneHandedModeKeysAll

// ---------------------------------------------------------------------------------------------
// Área de transferência
// ---------------------------------------------------------------------------------------------

/** Rótulo do tempo de retenção real (minutos, > 120 = sem limite no motor). */
fun clipboardRetentionLabel(minutes: Int): String = when {
    minutes > 120 -> "Sem limite"
    minutes >= 120 -> "2 horas"
    minutes >= 60 -> "1 hora"
    else -> "$minutes min"
}

val ClipboardRetentionOptions: List<Pair<String, String>> = listOf(
    "5 min" to "5",
    "10 min" to "10",
    "30 min" to "30",
    "1 hora" to "60",
    "2 horas" to "120",
    "Sem limite" to "121",
)

val ClipboardHorizontalSwipeOptions: List<Pair<String, String>> = listOf(
    "Mover cursor" to "MOVE_CURSOR",
    "Trocar idioma" to "SWITCH_LANGUAGE",
    "Teclado numérico" to "TOGGLE_NUMPAD",
    "Setas (D-pad)" to "TOGGLE_DPAD",
    "Desativado" to "NONE",
)

val ClipboardVerticalSwipeOptions: List<Pair<String, String>> = ClipboardHorizontalSwipeOptions + listOf(
    "Modo touchpad" to "TOUCHPAD_MODE",
    "Ocultar teclado" to "HIDE_KEYBOARD",
)

/** Nome amigável de um SwipeAction real do motor. */
fun swipeActionLabel(action: String): String =
    (ClipboardVerticalSwipeOptions.firstOrNull { it.second == action }?.first)
        ?: ClipboardHorizontalSwipeOptions.firstOrNull { it.second == action }?.first
        ?: action

// ---------------------------------------------------------------------------------------------
// Expansor de texto: timestamp
// ---------------------------------------------------------------------------------------------

val TimestampFormatPresets: List<Pair<String, String>> = listOf(
    "dd/MM/yyyy" to "dd/MM/yyyy",
    "HH:mm" to "HH:mm",
    "dd/MM/yyyy HH:mm" to "dd/MM/yyyy HH:mm",
    "yyyy-MM-dd" to "yyyy-MM-dd",
    "Completo" to Defaults.PREF_TIMESTAMP_FORMAT,
)

/**
 * Valida o formato com a mesma regra do motor (`SimpleDateFormat`) e exige pelo menos um
 * campo de data/hora de verdade: `abc` é aceito pelo Java (`a` = AM/PM, `b` = período, `c` = dia
 * da semana) e geraria uma prévia sem sentido como "PMThu".
 */
fun isValidTimestampFormat(format: String, locale: Locale = Locale.getDefault()): Boolean {
    if (format.isBlank()) return false
    val pattern = StringBuilder()
    var quoted = false
    format.forEach { char ->
        when {
            char == '\'' -> quoted = !quoted
            !quoted -> pattern.append(char)
        }
    }
    if (pattern.none { it in "yMdHhms" }) return false
    return runCatching { SimpleDateFormat(format, locale) }.isSuccess
}

/** Prévia da data/hora atual com o formato informado. */
fun timestampPreview(format: String, locale: Locale = Locale.getDefault()): String? {
    if (!isValidTimestampFormat(format, locale)) return null
    return runCatching {
        SimpleDateFormat(format, locale).format(Calendar.getInstance().time)
    }.getOrNull()
}

// ---------------------------------------------------------------------------------------------
// Modo multilíngue: idiomas secundários do subtipo real
// ---------------------------------------------------------------------------------------------

fun selectedSettingsSubtype(prefs: SharedPreferences): SettingsSubtype =
    runCatching {
        prefs.getString(Settings.PREF_SELECTED_SUBTYPE, Defaults.PREF_SELECTED_SUBTYPE)!!.toSettingsSubtype()
    }.getOrNull() ?: SettingsSubtype.fallbackSubtype

fun secondaryLocalesOf(subtype: SettingsSubtype): List<Locale> =
    runCatching { getSecondaryLocales(subtype.extraValues) }.getOrDefault(emptyList())

/** Formato real do extra value: `SecondaryLocales=en-US:es-ES`. */
fun serializeSecondaryLocales(locales: List<Locale>): String =
    locales.joinToString(Separators.KV) { it.toLanguageTag() }

fun parseSecondaryLocales(raw: String): List<Locale> =
    raw.split(Separators.KV).mapNotNull { tag -> tag.takeIf { it.isNotBlank() }?.let { Locale.forLanguageTag(it) } }

/** Idiomas que podem virar secundários: têm dicionário instalado e usam o mesmo alfabeto. */
fun availableSecondaryLocales(context: Context, main: Locale): List<Locale> =
    runCatching {
        getDictionaryLocales(context)
            .filter { it != main && it.script() == main.script() }
            .distinctBy { it.toLanguageTag() }
            .sortedBy { it.toLanguageTag() }
    }.getOrDefault(emptyList())

/** Grava os idiomas secundários no subtipo selecionado de verdade (motor HeliBoard). */
fun writeSecondaryLocales(context: Context, from: SettingsSubtype, locales: List<Locale>): SettingsSubtype {
    val to = if (locales.isEmpty()) {
        from.without(helium314.keyboard.latin.common.Constants.Subtype.ExtraValue.SECONDARY_LOCALES)
    } else {
        from.with(
            helium314.keyboard.latin.common.Constants.Subtype.ExtraValue.SECONDARY_LOCALES,
            serializeSecondaryLocales(locales),
        )
    }
    runCatching { SubtypeUtilsAdditional.changeAdditionalSubtype(from, to, context) }
    runCatching { RichInputMethodManager.getInstance().refreshSubtypeCaches() }
    return to
}
