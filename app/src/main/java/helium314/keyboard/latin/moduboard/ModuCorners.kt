// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.content.edit
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Módulo Gestos Diagonais / Cantos nas Teclas (`moduboard_module_gestures`).
 *
 * Inspirado no Unexpected Keyboard: um arrasto curto **dentro da própria tecla**
 * passa de um *deadzone* (soma |dx|+|dy|), vira direção e escolhe um dos quatro
 * cantos; abaixo do deadzone o toque continua sendo letra, e saindo da tecla o
 * fluxo volta a ser o de sempre (seleção por arrasto / glide typing).
 *
 * Do FlickBoard veio o cancelamento limpo: voltar para o centro da tecla desarma
 * o canto (sem disparar nada) e o canto só dispara no dedo levantar.
 */
object ModuCorners {
    const val NONE = 0
    const val NW = 1
    const val NE = 2
    const val SW = 3
    const val SE = 4

    const val SENSITIVITY_KEY = "moduboard_gestures_sensitivity"
    const val HINTS_KEY = "moduboard_gestures_hints"
    const val SENSITIVITY_SHORT = "short"
    const val SENSITIVITY_DEFAULT = "default"
    const val SENSITIVITY_LONG = "long"

    /** Ação de um canto: texto simples ou atalho (KeyEvent + meta). */
    class CornerAction(
        @JvmField val label: String,
        @JvmField val text: String?,
        @JvmField val keyCode: Int = 0,
        @JvmField val metaState: Int = 0,
    )

    private fun t(label: String) = CornerAction(label, label)

    private val CTRL_Z = CornerAction("^Z", null, KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON)
    private val CTRL_C = CornerAction("^C", null, KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON)
    private val CTRL_V = CornerAction("^V", null, KeyEvent.KEYCODE_V, KeyEvent.META_CTRL_ON)

    /** Índice 0 é `NONE`; as posições 1..4 são NW, NE, SW, SE. */
    private val TABLE: Map<Char, Array<CornerAction?>> = buildMap {
        fun put4(key: Char, nw: CornerAction?, ne: CornerAction?, sw: CornerAction?, se: CornerAction?) {
            put(key, arrayOf(null, nw, ne, sw, se))
        }

        // Fileira superior: número no canto superior esquerdo, símbolo shiftado no
        // superior direito e símbolos frequentes nos cantos inferiores.
        put4('q', t("1"), t("!"), t("@"), t("#"))
        put4('w', t("2"), t("@"), t("$"), t("_"))
        put4('e', t("3"), t("#"), t("&"), t("-"))
        put4('r', t("4"), t("$"), t("+"), t("("))
        put4('t', t("5"), t("%"), t(")"), t("@"))
        put4('y', t("6"), t("^"), t("#"), t("$"))
        put4('u', t("7"), t("&"), t("_"), t("&"))
        put4('i', t("8"), t("*"), t("-"), t("+"))
        put4('o', t("9"), t("("), t("("), t(")"))
        put4('p', t("0"), t(")"), t("@"), t("$"))

        // Fileira do meio: pontuação e programação.
        put4('a', t("!"), t("?"), t("/"), t(":"))
        put4('s', t("?"), t("/"), t(":"), t(";"))
        put4('d', t("/"), t(":"), t(";"), t("\""))
        put4('f', t(":"), t(";"), t("\""), t("'"))
        put4('g', t(";"), t("\""), t("'"), t("="))
        put4('h', t("\""), t("'"), t("="), t("*"))
        put4('j', t("'"), t("="), t("*"), t("<"))
        put4('k', t("="), t("*"), t("<"), t(">"))
        put4('l', t("*"), t("<"), t(">"), t("\\"))

        // Fileira inferior: símbolos estruturais e atalhos nas teclas Z/C/V.
        put4('z', t("{"), CTRL_Z, t("~"), t("\\"))
        put4('x', t("}"), t("["), t("<"), t(">"))
        put4('c', t("["), CTRL_C, t("_"), t("|"))
        put4('v', t("]"), CTRL_V, t("+"), t("~"))
        put4('b', t("\\"), t("~"), t("`"), t("{"))
        put4('n', t("|"), t("<"), t("}"), t("["))
        put4('m', t("~"), t(">"), t("["), t("]"))
    }

    private fun prefs() = runCatching { Settings.getCurrentContext().prefs() }.getOrNull()

    // cache curto: o desenho das teclas consulta isso dezenas de vezes por frame
    @Volatile private var cachedEnabled = false
    @Volatile private var cachedHints = true
    @Volatile private var cacheTime = 0L

    private fun refreshCache() {
        val now = SystemClock.uptimeMillis()
        if (now - cacheTime < 500L) return
        cacheTime = now
        val prefs = prefs()
        cachedEnabled = prefs?.getBoolean(ModuModules.GESTURES, false) == true
        cachedHints = prefs?.getBoolean(HINTS_KEY, true) == true
    }

    @JvmStatic
    fun enabled(): Boolean {
        refreshCache()
        return cachedEnabled
    }

    @JvmStatic
    fun hintsVisible(): Boolean {
        refreshCache()
        return cachedHints
    }

    fun sensitivity(context: android.content.Context): String =
        context.prefs().getString(SENSITIVITY_KEY, SENSITIVITY_DEFAULT) ?: SENSITIVITY_DEFAULT

    fun setSensitivity(context: android.content.Context, value: String) {
        context.prefs().edit { putString(SENSITIVITY_KEY, value) }
    }

    private fun sensitivityFactor(): Float = when (prefs()?.getString(SENSITIVITY_KEY, SENSITIVITY_DEFAULT)) {
        SENSITIVITY_SHORT -> 0.15f
        SENSITIVITY_LONG -> 0.38f
        else -> 0.25f
    }

    /**
     * Deadzone em pixels: fração da menor dimensão da tecla, com piso para telas
     * pequenas (o Unexpected Keyboard usa uma distância fixa em px).
     */
    @JvmStatic
    fun thresholdPx(keyHeight: Int, keyWidth: Int): Float {
        val base = min(keyHeight.toFloat(), keyWidth * 1.2f)
        return max(base * sensitivityFactor(), 10f)
    }

    /** Canto mais próximo do arrasto, ou [NONE] em arrastos puramente retos. */
    @JvmStatic
    fun cornerFor(dx: Float, dy: Float): Int {
        val ax = abs(dx)
        val ay = abs(dy)
        if (ax < 0.30f * ay || ay < 0.30f * ax) return NONE
        return when {
            dy < 0 && dx < 0 -> NW
            dy < 0 -> NE
            dx < 0 -> SW
            else -> SE
        }
    }

    /** Letra mapeada para a tecla, ou `\u0000` quando o módulo não tem cantos ali. */
    @JvmStatic
    fun letterFor(code: Int, label: String?): Char {
        if (label != null && label.length == 1) {
            val c = label[0].lowercaseChar()
            if (TABLE.containsKey(c)) return c
        }
        val lower = code.toChar().lowercaseChar()
        return if (TABLE.containsKey(lower)) lower else '\u0000'
    }

    @JvmStatic
    fun actionFor(letter: Char, corner: Int): CornerAction? {
        if (corner !in NW..SE) return null
        return TABLE[letter.lowercaseChar()]?.get(corner)
    }

    @JvmStatic
    fun labelFor(letter: Char, corner: Int): String? = actionFor(letter, corner)?.label
}
