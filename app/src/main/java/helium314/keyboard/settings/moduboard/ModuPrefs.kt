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
import helium314.keyboard.latin.moduboard.ModuOneHand
import helium314.keyboard.latin.moduboard.ModuOneHandState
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

/** Catálogo dos 6 módulos reais do ModuBoard. */
data class ModuModuleMeta(
    val key: String,
    val title: String,
    val description: String,
    val accent: Long,
)

val MODU_MODULES = listOf(
    ModuModuleMeta(
        key = "calc",
        title = "Calculadora & Conversor",
        description = "Resolve contas (1250*0.15=) e conversões (10km, 25c, 100usd) numa pílula clicável na barra superior.",
        accent = 0xFF0891B2,
    ),
    ModuModuleMeta(
        key = "dev",
        title = "Modo Dev & Terminal",
        description = "Fileira com Esc, Tab, Ctrl, Alt, setas e símbolos de código, aberta pelo botão Dev da barra superior.",
        accent = 0xFF26A269,
    ),
    ModuModuleMeta(
        key = "onehand",
        title = "Modo Uma Mão / Teclas Gigantes",
        description = "Ativa o one-handed com escala ampliada e um botão na barra superior para alternar rápido.",
        accent = 0xFFE66100,
    ),
    ModuModuleMeta(
        key = "gestures",
        title = "Gestos Diagonais (Cantos)",
        description = "Arrastar para o canto da tecla insere números, símbolos e atalhos (Ctrl+Z/C/V) sem abrir o popup.",
        accent = 0xFFFF6EA0,
    ),
    ModuModuleMeta(
        key = "voice",
        title = "Voz Offline (Whisper)",
        description = "Ditado local pelo microfone da barra superior, com modelo baixado sob demanda — nada sai do aparelho.",
        accent = 0xFF6366F1,
    ),
    ModuModuleMeta(
        key = "ai",
        title = "Assistente de IA",
        description = "Painel ✨ sobre o teclado para corrigir, reescrever, resumir e traduzir com a sua própria API Key.",
        accent = 0xFF8B5CF6,
    ),
    ModuModuleMeta(
        key = "clipboard",
        title = "Área de Transferência",
        description = "Histórico de cópias com fixados no topo, retenção configurável, imagens/arquivos e sugestões no teclado.",
        accent = 0xFF0D9488,
    ),
    ModuModuleMeta(
        key = "touchpad",
        title = "Cursor e Touchpad",
        description = "Deslizes da barra de espaço para mover o cursor, trocar idioma, abrir numérico/D-pad ou ativar o touchpad.",
        accent = 0xFF0284C7,
    ),
    ModuModuleMeta(
        key = "split",
        title = "Teclado Dividido (Split)",
        description = "Ativa o split em retrato, paisagem, dobrado e dobrado em paisagem, com espaçamento do divisor.",
        accent = 0xFFEA580C,
    ),
    ModuModuleMeta(
        key = "glide",
        title = "Digitação por Deslize",
        description = "Glide typing com trilha na cor do tema, prévia flutuante, gestos com frases e intervalo de digitação rápida.",
        accent = 0xFF16A34A,
    ),
)

/**
 * Efeitos colaterais de ligar/desligar um módulo. Os módulos implementados
 * apenas ajustam o motor do teclado; os futuros só guardam a flag.
 */
fun applyModuleEffects(context: Context, moduleKey: String, enabled: Boolean) {
    when (moduleKey) {
        // liga já lateralizado à esquerda; o botão da barra superior cicla esquerda/direita/off
        "onehand" -> ModuOneHand.setState(
            context,
            if (enabled) ModuOneHandState.LEFT else ModuOneHandState.OFF,
        )
        "dev" -> if (!enabled) {
            context.prefs().edit { putBoolean("moduboard_dev_row_visible", false) }
        }
        // dicas e detecção são lidas do motor: recarrega para refletir na hora
        "gestures" -> runCatching {
            helium314.keyboard.keyboard.KeyboardSwitcher.getInstance().setThemeNeedsReload()
        }
        // a barra superior recria o botão de microfone ao recarregar o tema
        "voice" -> runCatching {
            helium314.keyboard.keyboard.KeyboardSwitcher.getInstance().setThemeNeedsReload()
            helium314.keyboard.latin.moduboard.voice.ModuVoiceHost.closePanel()
            if (!enabled) helium314.keyboard.latin.moduboard.voice.ModuWhisperEngine.release()
        }
        // o botão ✨ aparece/desaparece com a recarga do tema; fecha o painel ao desligar
        "ai" -> runCatching {
            helium314.keyboard.keyboard.KeyboardSwitcher.getInstance().setThemeNeedsReload()
            helium314.keyboard.latin.moduboard.ai.ModuAiHost.closePanel()
        }
        // histórico de cópias do motor
        "clipboard" -> {
            context.prefs().edit {
                putBoolean(
                    helium314.keyboard.latin.settings.Settings.PREF_ENABLE_CLIPBOARD_HISTORY,
                    enabled,
                )
            }
            if (!enabled) {
                context.prefs().edit {
                    putBoolean(
                        helium314.keyboard.latin.settings.Settings.PREF_SUGGEST_CLIPBOARD_CONTENT,
                        false,
                    )
                }
            }
        }
        // deslize horizontal da barra de espaço: move o cursor quando ligado
        "touchpad" -> {
            context.prefs().edit {
                putString(
                    helium314.keyboard.latin.settings.Settings.PREF_SPACE_HORIZONTAL_SWIPE,
                    if (enabled) helium314.keyboard.keyboard.KeyboardActionListener.SwipeAction.MOVE_CURSOR.name
                    else helium314.keyboard.keyboard.KeyboardActionListener.SwipeAction.NONE.name,
                )
            }
        }
        // split: liga em retrato por padrão ao ativar, desliga tudo ao desativar
        "split" -> {
            val keys = listOf(
                helium314.keyboard.latin.settings.Settings.PREF_ENABLE_SPLIT_KEYBOARD,
                helium314.keyboard.latin.settings.Settings.PREF_ENABLE_SPLIT_KEYBOARD_LANDSCAPE,
                helium314.keyboard.latin.settings.Settings.PREF_ENABLE_SPLIT_KEYBOARD_FOLDED,
                helium314.keyboard.latin.settings.Settings.PREF_ENABLE_SPLIT_KEYBOARD_FOLDED_LANDSCAPE,
            )
            context.prefs().edit {
                if (enabled) {
                    putBoolean(helium314.keyboard.latin.settings.Settings.PREF_ENABLE_SPLIT_KEYBOARD, true)
                } else {
                    keys.forEach { putBoolean(it, false) }
                }
            }
            runCatching {
                helium314.keyboard.keyboard.KeyboardSwitcher.getInstance().setThemeNeedsReload()
            }
        }
        // glide typing depende da biblioteca de gestos presente no APK
        "glide" -> {
            context.prefs().edit {
                putBoolean(
                    helium314.keyboard.latin.settings.Settings.PREF_GESTURE_INPUT,
                    enabled && helium314.keyboard.latin.utils.JniUtils.sHaveGestureLib,
                )
            }
            runCatching {
                helium314.keyboard.keyboard.KeyboardSwitcher.getInstance().setThemeNeedsReload()
            }
        }
    }
}

fun activeModuleCount(context: Context): Int {
    val prefs = context.prefs()
    return MODU_MODULES.count { prefs.getBoolean(ModuPrefKeys.module(it.key), false) }
}
