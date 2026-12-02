// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import helium314.keyboard.latin.utils.getActivity
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SettingsActivity

/**
 * Estado de uma preferência booleana do SharedPreferences, com escrita imediata.
 * Relemos os valores sempre que [SettingsActivity.prefChanged] muda, para que telas
 * abertas em paralelo (ex.: módulos x tela inicial) fiquem sincronizadas.
 */

@Stable
class ModuBoolPref internal constructor(val key: String, initial: Boolean) {
    var value by mutableStateOf(initial)
        private set

    fun set(context: Context, newValue: Boolean, onChanged: (Boolean) -> Unit = {}) {
        if (newValue == value) return
        value = newValue
        context.prefs().edit { putBoolean(key, newValue) }
        (context.getActivity() as? SettingsActivity)?.prefChanged()
        onChanged(newValue)
    }
}

@Stable
class ModuIntPref internal constructor(val key: String, initial: Int) {
    var value by mutableStateOf(initial)
        private set

    fun set(context: Context, newValue: Int, commit: Boolean = true) {
        value = newValue
        if (commit) {
            context.prefs().edit { putInt(key, newValue) }
            (context.getActivity() as? SettingsActivity)?.prefChanged()
        }
    }
}

@Stable
class ModuFloatPref internal constructor(val key: String, initial: Float) {
    var value by mutableStateOf(initial)
        private set

    fun set(context: Context, newValue: Float, commit: Boolean = true) {
        value = newValue
        if (commit) {
            context.prefs().edit { putFloat(key, newValue) }
            (context.getActivity() as? SettingsActivity)?.prefChanged()
        }
    }
}

@Composable
private fun prefTick(): Int {
    val ctx = LocalContext.current
    val activity = ctx.getActivity() as? SettingsActivity
    val tick = activity?.prefChanged?.collectAsState()?.value ?: 0
    return tick
}

@Composable
fun rememberBoolPref(key: String, default: Boolean): ModuBoolPref {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    val tick = prefTick()
    return remember(key, tick) { ModuBoolPref(key, prefs.getBoolean(key, default)) }
}

@Composable
fun rememberIntPref(key: String, default: Int): ModuIntPref {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    val tick = prefTick()
    return remember(key, tick) { ModuIntPref(key, prefs.getInt(key, default)) }
}

@Composable
fun rememberFloatPref(key: String, default: Float): ModuFloatPref {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    val tick = prefTick()
    return remember(key, tick) { ModuFloatPref(key, prefs.getFloat(key, default)) }
}

@Composable
fun rememberStringPref(key: String, default: String): String {
    val ctx = LocalContext.current
    val tick = prefTick()
    return remember(key, tick) { ctx.prefs().getString(key, default) ?: default }
}

/** Escreve um valor de preferência e notifica a SettingsActivity. */
fun writePref(context: Context, key: String, block: android.content.SharedPreferences.Editor.() -> Unit) {
    context.prefs().edit { block() }
    (context.getActivity() as? SettingsActivity)?.prefChanged()
}

/** Catálogo dos 6 módulos do ModuBoard (flags prontas para as Fases 3–5). */
data class ModuModuleMeta(
    val key: String,
    val title: String,
    val description: String,
    val accent: Long,
)

val MODU_MODULES = listOf(
    ModuModuleMeta(
        key = "diagonal_gestures",
        title = "Gestos Diagonais nas Teclas",
        description = "Arrastar para os cantos da tecla insere números e símbolos sem abrir o popup.",
        accent = 0xFFFF6EA0,
    ),
    ModuModuleMeta(
        key = "offline_voice",
        title = "Voz Offline (Whisper)",
        description = "Transcrição local pelo microfone, sem depender de nuvem.",
        accent = 0xFF6366F1,
    ),
    ModuModuleMeta(
        key = "dev_terminal",
        title = "Modo Dev & Terminal",
        description = "Fileira extra com Esc, Tab, Ctrl, Alt, setas e símbolos de código.",
        accent = 0xFF26A269,
    ),
    ModuModuleMeta(
        key = "thumb_key",
        title = "Modo Uma Mão / Teclas Gigantes",
        description = "Grade ampliada para digitação rápida com um polegar.",
        accent = 0xFFE66100,
    ),
    ModuModuleMeta(
        key = "calculator",
        title = "Calculadora & Conversor",
        description = "Resolve contas e conversões na barra superior do teclado.",
        accent = 0xFF0891B2,
    ),
    ModuModuleMeta(
        key = "modudock_sync",
        title = "Ponte ModuDock PC Sync",
        description = "Sincroniza a área de transferência com o PC e cola textos enviados por ele.",
        accent = 0xFFD93870,
    ),
)

fun activeModuleCount(context: Context): Int {
    val prefs = context.prefs()
    return MODU_MODULES.count { prefs.getBoolean(ModuPrefKeys.module(it.key), false) }
}
