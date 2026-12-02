// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import android.content.Context
import helium314.keyboard.latin.utils.prefs

/**
 * Chaves dos módulos do ModuBoard no motor do teclado.
 *
 * Todas nascem `false`: o teclado abre idêntico ao HeliBoard/Gboard na primeira
 * execução e cada módulo é ativado sob demanda nas configurações.
 */
object ModuModules {
    /** Calculadora & Conversor na barra superior. */
    const val CALC = "moduboard_module_calc"

    /** Modo Dev & Terminal (fileira com Esc, Tab, Ctrl, Alt, setas e símbolos). */
    const val DEV = "moduboard_module_dev"

    /** Modo Uma Mão / Teclas Gigantes (one-handed com escala ampliada). */
    const val ONE_HAND = "moduboard_module_onehand"

    /** Gestos diagonais / cantos nas teclas. */
    const val GESTURES = "moduboard_module_gestures"

    /** Voz Offline Local (Whisper) com microfone na barra superior. */
    const val VOICE = "moduboard_module_voice"

    /** Assistente de IA (provedor próprio) com painel ✨ na barra superior. */
    const val AI = "moduboard_module_ai"

    /** Área de Transferência: histórico, fixados, arquivos e sugestões. */
    const val CLIPBOARD = "moduboard_module_clipboard"

    /** Cursor & Touchpad: deslizes da barra de espaço e tecla apagar. */
    const val TOUCHPAD = "moduboard_module_touchpad"

    /** Teclado Dividido: split por orientação e espaçamento do divisor. */
    const val SPLIT = "moduboard_module_split"

    /** Digitação por Deslize (Glide Typing). */
    const val GLIDE = "moduboard_module_glide"

    /** Preferências próprias do ModuBoard lidas pelo renderizador. */
    const val THEME_MODE = "moduboard_theme_mode"
    const val ACTION_ICONS_ON_ENTER = "moduboard_action_icons_on_enter"
    const val ONBOARDING_DISMISSED = "moduboard_onboarding_dismissed"
    const val DEV_ROW_VISIBLE = "moduboard_dev_row_visible"

    fun isEnabled(context: Context, key: String): Boolean = context.prefs().getBoolean(key, false)

    fun calcEnabled(context: Context) = isEnabled(context, CALC)

    fun devEnabled(context: Context) = isEnabled(context, DEV)

    fun oneHandEnabled(context: Context) = isEnabled(context, ONE_HAND)

    fun voiceEnabled(context: Context) = isEnabled(context, VOICE)

    fun aiEnabled(context: Context) = isEnabled(context, AI)

    fun clipboardEnabled(context: Context) = isEnabled(context, CLIPBOARD)

    fun touchpadEnabled(context: Context) = isEnabled(context, TOUCHPAD)

    fun splitEnabled(context: Context) = isEnabled(context, SPLIT)

    fun glideEnabled(context: Context) = isEnabled(context, GLIDE)
}
