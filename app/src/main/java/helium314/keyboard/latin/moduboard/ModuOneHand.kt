// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import android.content.Context
import android.view.Gravity
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.utils.prefs

enum class ModuOneHandState { OFF, LEFT, RIGHT }

/**
 * Modo Uma Mão do ModuBoard.
 *
 * Segue a ideia do Thumb-Key: o teclado inteiro vai para o lado da mão que digita,
 * com escala confortável (alvos grandes) e alternância de um toque entre esquerda,
 * direita e desligado — em vez de obrigar a abrir as configurações do HeliBoard.
 *
 * Escreve nas chaves reais do motor (`one_handed_mode_enabled/gravity/scale_...`),
 * então o desenho continua sendo o nativo de one-handed do HeliBoard.
 */
object ModuOneHand {
    const val ENABLED_KEY = "one_handed_mode_enabled_false_false_false"
    const val GRAVITY_KEY = "one_handed_mode_gravity_false_false_false"
    const val SCALE_KEY = "one_handed_mode_scale_false_false_false"

    /** Escala de referência (~90%): menor que a tela toda, mas com teclas folgadas. */
    const val SCALE_VALUE = 0.92f

    fun currentState(context: Context): ModuOneHandState {
        val prefs = context.prefs()
        if (!prefs.getBoolean(ENABLED_KEY, false)) return ModuOneHandState.OFF
        return if (prefs.getInt(GRAVITY_KEY, Gravity.LEFT) == Gravity.RIGHT)
            ModuOneHandState.RIGHT else ModuOneHandState.LEFT
    }

    fun setState(context: Context, state: ModuOneHandState) {
        val prefs = context.prefs()
        prefs.edit {
            putBoolean(ENABLED_KEY, state != ModuOneHandState.OFF)
            if (state != ModuOneHandState.OFF) {
                putInt(GRAVITY_KEY, if (state == ModuOneHandState.RIGHT) Gravity.RIGHT else Gravity.LEFT)
                putFloat(SCALE_KEY, SCALE_VALUE)
            }
        }
        // pode ser chamado a partir das configurações, sem teclado inflado: nesse caso
        // a preferência já basta e o modo entra na próxima vez que o teclado aparecer.
        runCatching {
            KeyboardSwitcher.getInstance().apply {
                setOneHandedModeEnabled(state != ModuOneHandState.OFF, true)
                setThemeNeedsReload()
            }
        }
    }

    /** Ciclo desligado → esquerda → direita → desligado. */
    fun cycle(context: Context): ModuOneHandState {
        val next = when (currentState(context)) {
            ModuOneHandState.OFF -> ModuOneHandState.LEFT
            ModuOneHandState.LEFT -> ModuOneHandState.RIGHT
            ModuOneHandState.RIGHT -> ModuOneHandState.OFF
        }
        setState(context, next)
        return next
    }
}
