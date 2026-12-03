// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import helium314.keyboard.latin.common.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuEmojiToolbarTest {
    private val entry = Constants.Separators.ENTRY
    private val kv = Constants.Separators.KV

    @Test
    fun toolbarKeysParseRealEngineFormat() {
        val raw = listOf(
            "AI${kv}true",
            "VOICE${kv}true",
            "CLIPBOARD${kv}false",
            "UNDO${kv}true",
        ).joinToString(entry)
        val states = parseToolbarKeys(raw)
        assertEquals(4, states.size)
        assertEquals("AI", states.first().name)
        assertTrue(states.first().enabled)
        assertFalse(states.first { it.name == "CLIPBOARD" }.enabled)
        assertEquals(raw, serializeToolbarKeys(states))
        assertEquals(3, enabledToolbarCount(states))
    }

    @Test
    fun toolbarParseToleratesEmptyAndBrokenEntries() {
        assertTrue(parseToolbarKeys(null).isEmpty())
        assertTrue(parseToolbarKeys("").isEmpty())
        val states = parseToolbarKeys("AI${kv}true${entry}${entry}LIXO")
        assertEquals(2, states.size)
        assertFalse(states.last().enabled)
        assertEquals("LIXO", states.last().name)
    }

    @Test
    fun mergeKeepsUnknownKeysAndAddsMissingOnes() {
        val parsed = listOf(ModuToolbarKeyState("VOICE", true), ModuToolbarKeyState("FUTURO", true))
        val merged = mergeToolbarKeys(parsed, listOf("AI", "VOICE", "EMOJI"))
        assertEquals(4, merged.size)
        assertEquals(listOf("VOICE", "FUTURO", "AI", "EMOJI"), merged.map { it.name })
        assertFalse(merged.first { it.name == "AI" }.enabled)
        assertTrue(merged.first { it.name == "FUTURO" }.enabled)
    }

    @Test
    fun reorderMovesWithinBoundsOnly() {
        val states = listOf(
            ModuToolbarKeyState("AI", true),
            ModuToolbarKeyState("VOICE", true),
            ModuToolbarKeyState("EMOJI", false),
        )
        assertEquals(listOf("VOICE", "AI", "EMOJI"), moveToolbarKey(states, 0, 1).map { it.name })
        assertEquals(listOf("AI", "EMOJI", "VOICE"), moveToolbarKey(states, 2, -1).map { it.name })
        assertEquals(states, moveToolbarKey(states, 0, -1))
        assertEquals(states, moveToolbarKey(states, 2, 1))
    }

    @Test
    fun catalogUsesPortugueseNamesAndHidesAiWhenModuleIsOff() {
        val sample = listOf("CLIPBOARD", "EMOJI", "VOICE", "UNDO", "REDO", "SETTINGS", "ONE_HANDED", "SPLIT", "NUMPAD", "INCOGNITO", "SELECT_ALL", "CUT", "COPY", "PASTE")
        sample.forEach { name ->
            val info = ModuToolbarCatalog.info(name)
            assertTrue("$name sem rótulo", info != null && info.label.isNotBlank())
            assertTrue("$name com rótulo técnico", info!!.label.any { it.isUpperCase() } && info.label.length > 2)
        }
        assertEquals("Área de Transferência", ModuToolbarCatalog.info("CLIPBOARD")!!.label)
        assertEquals("Emojis", ModuToolbarCatalog.info("EMOJI")!!.label)
        assertEquals("Configurações", ModuToolbarCatalog.info("SETTINGS")!!.label)
        assertEquals("Modo uma mão", ModuToolbarCatalog.info("ONE_HANDED")!!.label)

        val withAi = ModuToolbarCatalog.visibleKeys(aiEnabled = true).map { it.name }
        val withoutAi = ModuToolbarCatalog.visibleKeys(aiEnabled = false).map { it.name }
        assertTrue(withAi.contains("AI"))
        assertFalse(withoutAi.contains("AI"))
        assertFalse(withAi.contains("CLOSE_HISTORY"))
    }

    @Test
    fun modesAndSubtitleMatchEngineValues() {
        assertEquals(listOf("EXPANDABLE", "TOOLBAR_KEYS", "SUGGESTION_STRIP", "HIDDEN"), ModuToolbarModeValues)
        assertEquals("Teclas + sugestões", ModuToolbarCatalog.modeLabel("EXPANDABLE"))
        assertEquals("Apenas teclas", ModuToolbarCatalog.modeLabel("TOOLBAR_KEYS"))
        assertEquals("Apenas sugestões", ModuToolbarCatalog.modeLabel("SUGGESTION_STRIP"))
        assertEquals("Oculta", ModuToolbarCatalog.modeLabel("HIDDEN"))

        assertEquals("Oculta", ModuToolbarCatalog.homeSubtitle("HIDDEN", 3))
        assertEquals("Teclas + sugestões · 1 fixada", ModuToolbarCatalog.homeSubtitle("EXPANDABLE", 1))
        assertEquals("Teclas + sugestões · 2 fixadas", ModuToolbarCatalog.homeSubtitle("EXPANDABLE", 2))
    }

    @Test
    fun emojiSkinTonesAndSubtitle() {
        assertEquals(6, ModuEmoji.skinTones.size)
        assertEquals("", ModuEmoji.skinTones.first().value)
        assertEquals("\uD83D\uDC4B", ModuEmoji.skinTones.first().emoji)
        assertEquals("\uD83C\uDFFF", ModuEmoji.skinTones.last().value)
        assertEquals("Escuro", ModuEmoji.skinToneShortLabel("\uD83C\uDFFF"))
        assertEquals("escuro", ModuEmoji.skinToneLabel("\uD83C\uDFFF"))
        assertEquals("neutro", ModuEmoji.skinToneLabel(""))
        assertEquals("neutro", ModuEmoji.skinToneLabel("desconhecido"))

        assertEquals("Tecla ativa · Busca integrada", ModuEmoji.homeSubtitle(true, true))
        assertEquals("Tecla ativa · Busca desligada", ModuEmoji.homeSubtitle(true, false))
        assertEquals("Painel nativo", ModuEmoji.homeSubtitle(false, true))
    }

    @Test
    fun emojiVersionsCoverEngineRange() {
        assertEquals(21, ModuEmoji.versions.first().sdk)
        assertEquals(36, ModuEmoji.versions.last().sdk)
        assertEquals("Android 7.0", ModuEmoji.versions.first { it.sdk == 24 }.label)
        assertEquals("Android 12L", ModuEmoji.versions.first { it.sdk == 32 }.label)
        assertEquals("Android 15", ModuEmoji.versions.first { it.sdk == 35 }.label)
        assertEquals("system", ModuEmoji.SYSTEM_DEFAULT_VERSION)
    }

    @Test
    fun customCodesParseSerializeAndClear() {
        val raw = "VOICE,100,101;COPY,42,;"
        val parsed = parseToolbarCodes(raw)
        assertEquals(2, parsed.size)
        assertEquals(ModuToolbarCode("VOICE", 100, 101), parsed.first())
        assertEquals(ModuToolbarCode("COPY", 42, null), parsed.last())
        assertEquals("VOICE,100,101;COPY,42,", serializeToolbarCodes(parsed))

        val cleared = parsed.map { it.copy(code = null, longPress = null) }
        assertEquals("", serializeToolbarCodes(cleared))

        assertTrue(parseToolbarCodes(null).isEmpty())
        assertTrue(parseToolbarCodes("quebrado").isEmpty())
        assertNull(parseToolbarCodeInput(""))
        assertNull(parseToolbarCodeInput("abc"))
        assertNull(parseToolbarCodeInput("-3"))
        assertEquals(101, parseToolbarCodeInput(" 101 "))
        assertEquals("", toolbarCodeText(null))
        assertEquals("7", toolbarCodeText(7))
    }
}
