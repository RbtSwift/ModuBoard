// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Módulo Calculadora & Conversor.
 *
 * Detecta expressões simples antes do cursor (`1250*0.15=`, `48/3=`) e conversões
 * (`10km`, `25c`, `100usd`) e devolve o resultado que a barra de sugestões mostra
 * como pílula clicável.
 */
object ModuCalc {

    data class CalcSuggestion(
        /** Texto original (o que será substituído ao tocar na pílula). */
        val expression: String,
        /** Resultado formatado. */
        val result: String,
        /** Quantidade de caracteres antes do cursor a substituir. */
        val replaceLength: Int,
    )

    /** Taxa fixa usada para conversões de USD (offline, sem rede). */
    private const val USD_TO_BRL = 5.40

    private val tokenRegex = Regex("^(\\d+(?:[.,]\\d+)?)\\s*(km|kg|cm|mm|mi|lb|g|m|ft|in|c|f|usd)$", RegexOption.IGNORE_CASE)

    @JvmStatic
    fun suggestionFor(textBeforeCursor: String?): CalcSuggestion? {
        val text = textBeforeCursor?.trimEnd().orEmpty()
        if (text.isEmpty()) return null
        val token = text.takeLastWhile { !it.isWhitespace() }
        if (token.length < 3 || token.length > 32) return null

        // não dispara no meio de uma palavra/identificador (ex.: "form10km", "x=25c")
        val prefix = text.dropLast(token.length)
        if (prefix.isNotEmpty() && (prefix.last().isLetterOrDigit() || prefix.last() == '_')) return null

        if (token.endsWith("=")) {
            val expression = token.dropLast(1)
            if (expression.length < 3 || expression.none { it.isDigit() }) return null
            val value = evaluate(expression) ?: return null
            return CalcSuggestion(token, formatNumber(value), token.length)
        }

        val conversion = convert(token) ?: return null
        return CalcSuggestion(token, conversion, token.length)
    }

    private fun convert(token: String): String? {
        val match = tokenRegex.find(token) ?: return null
        val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        return when (match.groupValues[2].lowercase(Locale.US)) {
            "km" -> "${formatNumber(value * 0.621371)} mi"
            "mi" -> "${formatNumber(value / 0.621371)} km"
            "m" -> "${formatNumber(value * 3.28084)} ft"
            "ft" -> "${formatNumber(value / 3.28084)} m"
            "cm" -> "${formatNumber(value / 2.54)} in"
            "in" -> "${formatNumber(value * 2.54)} cm"
            "mm" -> "${formatNumber(value / 10)} cm"
            "kg" -> "${formatNumber(value * 2.20462)} lb"
            "lb" -> "${formatNumber(value / 2.20462)} kg"
            "g" -> "${formatNumber(value / 1000)} kg"
            "c" -> "${formatNumber(value * 9 / 5 + 32)} °F"
            "f" -> "${formatNumber((value - 32) * 5 / 9)} °C"
            "usd" -> "${formatNumber(value * USD_TO_BRL)} BRL"
            else -> null
        }
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        val symbols = DecimalFormatSymbols.getInstance(Locale.getDefault())
        val df = DecimalFormat("0.######", symbols)
        df.isGroupingUsed = value >= 10000
        return df.format(value)
    }

    /** Avalia +, -, *, /, % e parênteses. Retorna null quando a expressão é inválida. */
    fun evaluate(expression: String): Double? = runCatching {
        val parser = Parser(expression.replace('×', '*').replace('÷', '/').replace('−', '-'))
        parser.parse()
    }.getOrNull()

    private class Parser(private val input: String) {
        private var index = 0

        fun parse(): Double? {
            val value = expression() ?: return null
            skipSpaces()
            return if (index >= input.length) value else null
        }

        private fun expression(): Double? {
            var value = term() ?: return null
            while (true) {
                skipSpaces()
                if (index >= input.length) return value
                when (input[index]) {
                    '+' -> { index++; value += term() ?: return null }
                    '-' -> { index++; value -= term() ?: return null }
                    else -> return value
                }
            }
        }

        private fun term(): Double? {
            var value = factor() ?: return null
            while (true) {
                skipSpaces()
                if (index >= input.length) return value
                when (input[index]) {
                    '*' -> { index++; value *= factor() ?: return null }
                    '/' -> {
                        index++
                        val divisor = factor() ?: return null
                        if (divisor == 0.0) return null
                        value /= divisor
                    }
                    '%' -> {
                        index++
                        val divisor = factor() ?: return null
                        if (divisor == 0.0) return null
                        value %= divisor
                    }
                    else -> return value
                }
            }
        }

        private fun factor(): Double? {
            skipSpaces()
            if (index >= input.length) return null
            if (input[index] == '(') {
                index++
                val value = expression() ?: return null
                skipSpaces()
                if (index >= input.length || input[index] != ')') return null
                index++
                return value
            }
            val start = index
            while (index < input.length && (input[index].isDigit() || input[index] == '.' || input[index] == ',')) index++
            if (start == index) return null
            return input.substring(start, index).replace(',', '.').toDoubleOrNull()
        }

        private fun skipSpaces() {
            while (index < input.length && input[index].isWhitespace()) index++
        }
    }
}
