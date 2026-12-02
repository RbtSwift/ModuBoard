// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.LayoutType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuSettingsMapTest {
    @Test
    fun `typing keys map to the real HeliBoard preferences`() {
        assertEquals(
            listOf(
                Settings.PREF_AUTO_CORRECTION,
                Settings.PREF_AUTO_CORRECT_CONFIDENCE,
                Settings.PREF_BACKSPACE_REVERTS_AUTOCORRECT,
                Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE,
                Settings.PREF_KEY_USE_DOUBLE_SPACE_PERIOD,
                Settings.PREF_AUTOSPACE_AFTER_PUNCTUATION,
                Settings.PREF_AUTOSPACE_AFTER_SUGGESTION,
                Settings.PREF_SHOW_SUGGESTIONS,
                Settings.PREF_BIGRAM_PREDICTIONS,
                Settings.PREF_SPELLCHECK_SUGGEST,
                Settings.PREF_MORE_AUTO_CORRECTION,
                Settings.PREF_AUTOCORRECT_CAPITALIZED_SUGGESTION,
                Settings.PREF_SHIFT_REMOVES_AUTOSPACE,
                Settings.PREF_ALWAYS_SHOW_SUGGESTIONS,
                Settings.PREF_ALWAYS_SHOW_SUGGESTIONS_EXCEPT_WEB_TEXT,
                Settings.PREF_CENTER_SUGGESTION_TEXT_TO_ENTER,
                Settings.PREF_SUGGEST_PUNCTUATION,
                Settings.PREF_URL_DETECTION,
            ),
            ModuPrefMap.typingKeys,
        )
        assertEquals(ModuPrefMap.typingKeys.size, ModuPrefMap.typingKeys.distinct().size)
        assertTrue(ModuPrefMap.typingKeys.all { it.isNotBlank() })
    }

    @Test
    fun `keyboard keys cover the visible keyboard and layout preferences`() {
        assertTrue(Settings.PREF_SHOW_NUMBER_ROW in ModuPrefMap.keyboardKeys)
        assertTrue(Settings.PREF_LOCALIZED_NUMBER_ROW in ModuPrefMap.keyboardKeys)
        assertTrue(Settings.PREF_VIBRATE_ON in ModuPrefMap.keyboardKeys)
        assertTrue(Settings.PREF_SOUND_ON in ModuPrefMap.keyboardKeys)
        assertTrue(Settings.PREF_KEY_LONGPRESS_TIMEOUT in ModuPrefMap.keyboardKeys)
        assertTrue(Settings.PREF_ABC_AFTER_SYMBOL_SPACE in ModuPrefMap.keyboardKeys)
        assertEquals(ModuPrefMap.keyboardKeys.size, ModuPrefMap.keyboardKeys.distinct().size)
    }

    @Test
    fun `scale prefixes use the four HeliBoard variants`() {
        assertEquals(5, ModuPrefMap.scalePrefixes.size)
        assertEquals(Settings.PREF_KEYBOARD_HEIGHT_SCALE_PREFIX, ModuPrefMap.scalePrefixes.first())
        assertEquals(Settings.PREF_KEY_GAP_SCALE_PREFIX, ModuPrefMap.scalePrefixes.last())
    }

    @Test
    fun `confidence levels map to real float values and home labels`() {
        assertEquals(listOf("Modesta", "Agressiva", "Muito agressiva"), ModuPrefMap.confidenceLevels.map { it.first })
        assertEquals("Modesta", ModuPrefMap.nearestConfidence(0.24f))
        assertEquals("Agressiva", ModuPrefMap.nearestConfidence(0.6f))
        assertEquals("Muito agressiva", ModuPrefMap.nearestConfidence(1f))
        assertEquals("Correção modesta", ModuPrefMap.confidenceHomeLabel(0.3f))
        assertEquals("Correção agressiva", ModuPrefMap.confidenceHomeLabel(0.6f))
        assertEquals("Correção muito agressiva", ModuPrefMap.confidenceHomeLabel(0.95f))
        assertTrue(ModuPrefMap.confidenceLevels.all { it.second in 0f..1f })
    }

    @Test
    fun `secondary layouts list the ten supported layout types`() {
        assertEquals(10, ModuPrefMap.secondaryLayoutTypes.size)
        assertEquals(
            listOf(
                LayoutType.SYMBOLS, LayoutType.MORE_SYMBOLS, LayoutType.FUNCTIONAL, LayoutType.NUMBER,
                LayoutType.NUMBER_ROW, LayoutType.NUMPAD, LayoutType.NUMPAD_LANDSCAPE, LayoutType.DPAD,
                LayoutType.PHONE, LayoutType.PHONE_SYMBOLS,
            ),
            ModuPrefMap.secondaryLayoutTypes,
        )
        assertFalse(LayoutType.MAIN in ModuPrefMap.secondaryLayoutTypes)
    }
}
