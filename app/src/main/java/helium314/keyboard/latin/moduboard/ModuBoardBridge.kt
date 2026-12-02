// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import android.os.SystemClock
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import helium314.keyboard.keyboard.KeyboardActionListenerImpl
import helium314.keyboard.latin.LatinIME
import java.lang.ref.WeakReference

/**
 * Ponte entre os módulos do ModuBoard (views da barra de sugestões) e o serviço de IME.
 *
 * Modificadores (Ctrl/Alt) NÃO são enviados à mão aqui: a fileira Dev despacha os
 * `KeyCode.CTRL` / `KeyCode.ALT` pelo pipeline normal do teclado
 * (`LatinIME.onCodeInput`), como o Hacker's Keyboard faz com seu "chording". Assim o
 * `metaState` do motor é a única fonte de verdade, a próxima tecla (inclusive as do
 * teclado principal) sai como `KeyEvent` com `META_CTRL_ON` via
 * `InputLogic.sendDownUpKeyEventWithMetaState` — que já usa
 * `KeyCharacterMap.VIRTUAL_KEYBOARD` e `FLAG_SOFT_KEYBOARD | FLAG_KEEP_TOUCH_MODE`,
 * exatamente o que Termux/SSH esperam — e o estado decai sozinho após a tecla.
 */
object ModuBoardBridge {
    private var imeRef: WeakReference<LatinIME>? = null

    fun attach(ime: LatinIME) {
        imeRef = WeakReference(ime)
    }

    fun detach() {
        imeRef = null
        onEngineMetaChanged = null
    }

    val inputConnection: InputConnection?
        get() = imeRef?.get()?.currentInputConnection

    /** Serviço do teclado, quando ele está vivo (usado pelo backup da memória). */
    val ime: LatinIME?
        get() = imeRef?.get()

    /** Índice do metaState atual do motor (`META_CTRL_ON`, `META_ALT_ON`, …). */
    val engineMeta: Int
        get() = KeyboardActionListenerImpl.currentMetaState

    val ctrlActive: Boolean
        get() = engineMeta and KeyEvent.META_CTRL_MASK != 0

    val altActive: Boolean
        get() = engineMeta and KeyEvent.META_ALT_MASK != 0

    /** Notifica as views da fileira Dev sempre que Ctrl/Alt mudam de estado. */
    var onEngineMetaChanged: ((Int) -> Unit)?
        get() = KeyboardActionListenerImpl.moduMetaListener
        set(value) {
            KeyboardActionListenerImpl.moduMetaListener = value
        }

    fun textBeforeCursor(maxChars: Int = 60): String? =
        runCatching { inputConnection?.getTextBeforeCursor(maxChars, 0)?.toString() }.getOrNull()

    /** Texto selecionado no campo ativo (usado pelo Assistente de IA). */
    fun selectedText(maxChars: Int = 4000): String? =
        runCatching { inputConnection?.getSelectedText(maxChars)?.toString() }.getOrNull()

    /**
     * Substitui a seleção ou o trecho capturado antes do cursor por [text].
     * Com seleção ativa, `commitText` já troca o trecho selecionado.
     */
    fun replaceCaptured(captured: String, fromSelection: Boolean, text: String) {
        val ic = inputConnection ?: return
        runCatching {
            ic.beginBatchEdit()
            if (!fromSelection && captured.isNotEmpty()) ic.deleteSurroundingText(captured.length, 0)
            ic.commitText(text, 1)
            ic.endBatchEdit()
        }
    }

    /** Insere [text] numa nova linha depois do trecho capturado. */
    fun insertBelow(captured: String, fromSelection: Boolean, text: String) {
        val ic = inputConnection ?: return
        runCatching {
            ic.beginBatchEdit()
            if (fromSelection && captured.isNotEmpty()) ic.commitText(captured, 1)
            ic.commitText("\n" + text.trim(), 1)
            ic.endBatchEdit()
        }
    }

    /**
     * Despacha um `KeyCode` do teclado pelo caminho nativo (inclui modificadores
     * sticky, repetição, troca de layout e feedback de tecla).
     */
    fun sendCode(code: Int) {
        runCatching { imeRef?.get()?.onCodeInput(code, -1, -1, false) }
    }

    /**
     * Atalho completo (ex.: Ctrl+Z, Ctrl+C, Ctrl+V) usado pelos cantos das teclas.
     * Um par down/up com `KeyCharacterMap.VIRTUAL_KEYBOARD` e as flags de teclado
     * virtual, igual ao `sendDownUpKeyEvent` do Thumb-Key — funciona em apps e em
     * terminais (Termux/SSH).
     */
    fun sendKeyChord(keyCode: Int, metaState: Int) {
        val ic = inputConnection ?: return
        val now = SystemClock.uptimeMillis()
        val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        runCatching {
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
        }
    }

    fun commit(text: String) {
        runCatching { inputConnection?.commitText(text, 1) }
    }

    /** Substitui [length] caracteres antes do cursor por [text] (usado pela calculadora). */
    fun replaceBeforeCursor(length: Int, text: String) {
        val ic = inputConnection ?: return
        runCatching {
            ic.beginBatchEdit()
            if (length > 0) ic.deleteSurroundingText(length, 0)
            ic.commitText(text, 1)
            ic.endBatchEdit()
        }
    }
}
