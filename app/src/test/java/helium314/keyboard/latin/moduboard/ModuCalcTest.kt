// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuCalcTest {

    @Test
    fun evaluatesArithmeticWithParenthesesAndDecimals() {
        assertEquals(187.5, ModuCalc.evaluate("1250*0.15")!!, 0.0001)
        assertEquals(30.0, ModuCalc.evaluate("(45+15)/2")!!, 0.0001)
        assertEquals(16.0, ModuCalc.evaluate("48/3")!!, 0.0001)
        assertEquals(425.0, ModuCalc.evaluate("150+275")!!, 0.0001)
        assertEquals(7.5, ModuCalc.evaluate("10*0.75")!!, 0.0001)
        assertEquals(1.0, ModuCalc.evaluate("(2+2)/4")!!, 0.0001)
    }

    @Test
    fun rejectsInvalidExpressions() {
        assertNull(ModuCalc.evaluate("(45+15"))
        assertNull(ModuCalc.evaluate("48/0"))
        assertNull(ModuCalc.evaluate("++"))
    }

    @Test
    fun suggestsResultOnlyForTheExpressionBeforeCursor() {
        val suggestion = ModuCalc.suggestionFor("total: 1250*0.15=")!!
        // substitui apenas "1250*0.15=", mantendo "total: "
        assertEquals("1250*0.15=", suggestion.expression)
        assertEquals(10, suggestion.replaceLength)
        assertTrue(suggestion.result.contains("187"))

        val parentheses = ModuCalc.suggestionFor("(45+15)/2=")!!
        assertEquals(10, parentheses.replaceLength)
        assertTrue(parentheses.result.contains("30"))

        assertNull(ModuCalc.suggestionFor("total="))
        assertNull(ModuCalc.suggestionFor("form10km"))
        assertNull(ModuCalc.suggestionFor(""))
    }

    @Test
    fun convertsUnits() {
        assertTrue(ModuCalc.suggestionFor("10km")!!.result.contains("mi"))
        assertTrue(ModuCalc.suggestionFor("25c")!!.result.contains("°F"))
        assertTrue(ModuCalc.suggestionFor("5kg")!!.result.contains("lb"))
        assertTrue(ModuCalc.suggestionFor("100usd")!!.result.contains("BRL"))
    }
}
