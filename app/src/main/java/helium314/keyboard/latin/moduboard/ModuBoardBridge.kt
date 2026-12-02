// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import helium314.keyboard.latin.LatinIME
import java.lang.ref.WeakReference

/**
 * Ponte entre os módulos do ModuBoard (views da barra de sugestões) e o serviço
 * de IME, para ler o texto antes do cursor e inserir/substituir conteúdo.
 */
object ModuBoardBridge {
    private var imeRef: WeakReference<LatinIME>? = null

    private fun keyEvent(action: Int, keyCode: Int, metaState: Int) =
        KeyEvent(0L, 0L, action, keyCode, 0, metaState, -1, 0, 0)

    /** true enquanto o Ctrl sticky do módulo Dev estiver armado. */
    var ctrlArmed: Boolean = false
    /** true enquanto o Alt sticky do módulo Dev estiver armado. */
    var altArmed: Boolean = false

    fun attach(ime: LatinIME) {
        imeRef = WeakReference(ime)
    }

    fun detach() {
        imeRef = null
        ctrlArmed = false
        altArmed = false
    }

    val inputConnection: InputConnection?
        get() = imeRef?.get()?.currentInputConnection

    fun textBeforeCursor(maxChars: Int = 60): String? =
        runCatching { inputConnection?.getTextBeforeCursor(maxChars, 0)?.toString() }.getOrNull()

    /** Reaproveita o pipeline normal de teclas do teclado (ex.: alternar one-handed). */
    fun sendCode(code: Int) {
        runCatching { imeRef?.get()?.onCodeInput(code, -1, -1, false) }
    }

    fun commit(text: String) {
        runCatching { inputConnection?.commitText(text, 1) }
    }

    /** Substitui [length] caracteres antes do cursor por [text]. */
    fun replaceBeforeCursor(length: Int, text: String) {
        val ic = inputConnection ?: return
        runCatching {
            ic.beginBatchEdit()
            if (length > 0) ic.deleteSurroundingText(length, 0)
            ic.commitText(text, 1)
            ic.endBatchEdit()
        }
    }

    /**
     * Envia uma tecla física. Usado pelo módulo Dev (Esc, Tab, setas), respeitando
     * os modificadores sticky Ctrl/Alt.
     */
    fun sendKey(keyCode: Int, withCtrl: Boolean = false, withAlt: Boolean = false) {
        val ic = inputConnection ?: return
        var meta = 0
        if (withCtrl || ctrlArmed) meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        if (withAlt || altArmed) meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        runCatching {
            ic.sendKeyEvent(keyEvent(KeyEvent.ACTION_DOWN, keyCode, meta))
            ic.sendKeyEvent(keyEvent(KeyEvent.ACTION_UP, keyCode, meta))
        }
        ctrlArmed = false
        altArmed = false
    }
}
