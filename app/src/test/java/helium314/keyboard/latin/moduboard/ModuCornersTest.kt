// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModuCornersTest {

    @Test
    fun mapsDragDirectionToCorner() {
        assertEquals(ModuCorners.NW, ModuCorners.cornerFor(-20f, -20f))
        assertEquals(ModuCorners.NE, ModuCorners.cornerFor(20f, -20f))
        assertEquals(ModuCorners.SW, ModuCorners.cornerFor(-20f, 20f))
        assertEquals(ModuCorners.SE, ModuCorners.cornerFor(20f, 20f))
        // arrastos retos não são gesto de canto
        assertEquals(ModuCorners.NONE, ModuCorners.cornerFor(0f, 30f))
        assertEquals(ModuCorners.NONE, ModuCorners.cornerFor(30f, 2f))
    }

    @Test
    fun resolvesLetterFromCodeOrLabel() {
        assertEquals('q', ModuCorners.letterFor('q'.code, "q"))
        assertEquals('q', ModuCorners.letterFor('Q'.code, "Q"))
        assertEquals('z', ModuCorners.letterFor('z'.code, null))
        assertEquals('\u0000', ModuCorners.letterFor(' '.code, "space"))
        assertEquals('\u0000', ModuCorners.letterFor(0, null))
    }

    @Test
    fun upperRowHasNumbersAndSymbols() {
        assertEquals("1", ModuCorners.actionFor('q', ModuCorners.NW)!!.text)
        assertEquals("0", ModuCorners.actionFor('p', ModuCorners.NW)!!.text)
        assertEquals("@", ModuCorners.actionFor('q', ModuCorners.SW)!!.text)
        assertEquals("$", ModuCorners.actionFor('p', ModuCorners.SE)!!.text)
        assertEquals("!", ModuCorners.actionFor('q', ModuCorners.NE)!!.text)
    }

    @Test
    fun middleAndLowerRowsHavePunctuationAndShortcuts() {
        assertEquals("?", ModuCorners.actionFor('a', ModuCorners.NE)!!.text)
        assertEquals("\\", ModuCorners.actionFor('l', ModuCorners.SE)!!.text)
        assertEquals("~", ModuCorners.actionFor('z', ModuCorners.SW)!!.text)

        val undo = ModuCorners.actionFor('z', ModuCorners.NE)!!
        assertEquals("^Z", undo.label)
        assertEquals(null, undo.text)
        assertEquals(android.view.KeyEvent.KEYCODE_Z, undo.keyCode)
        assertEquals(android.view.KeyEvent.META_CTRL_ON, undo.metaState)

        assertEquals(android.view.KeyEvent.KEYCODE_C, ModuCorners.actionFor('c', ModuCorners.NE)!!.keyCode)
        assertEquals(android.view.KeyEvent.KEYCODE_V, ModuCorners.actionFor('v', ModuCorners.NE)!!.keyCode)
    }

    @Test
    fun unmappedKeyHasNoCorners() {
        assertNull(ModuCorners.actionFor('q', ModuCorners.NONE))
        assertNull(ModuCorners.actionFor('\u0000', ModuCorners.NW))
    }
}
