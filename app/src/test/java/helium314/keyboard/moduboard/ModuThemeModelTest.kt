// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.core.content.edit
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ModuThemeModelTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.prefs().edit().clear().apply()
    }

    @Test
    fun v2RoundTripKeepsBordersOpacityAndDim() {
        val theme = ModuThemeFile(
            name = "Vidro",
            colors = listOf(
                ModuThemeColor(ColorType.MAIN_BACKGROUND.name, 0xFF101010.toInt()),
                ModuThemeColor(ColorType.KEY_BACKGROUND.name, 0x80FFFFFF.toInt()),
                ModuThemeColor(ColorType.ACTION_KEY_BACKGROUND.name, 0xFFFF6EA0.toInt()),
            ),
            keyBorders = true,
            keyOpacity = 45,
            backgroundDim = 30,
            hasBackgroundImage = true,
            id = "t1",
            engineName = "Vidro",
        )
        val text = moduJson.encodeToString(theme)
        val parsed = moduJson.decodeFromString<ModuThemeFile>(text)
        assertNull(validateThemeFile(parsed))
        assertEquals(2, parsed.version)
        assertTrue(parsed.keyBorders)
        assertEquals(45, parsed.keyOpacity)
        assertEquals(30, parsed.backgroundDim)
        assertTrue(parsed.hasBackgroundImage)
        assertEquals("t1", parsed.id)
    }

    @Test
    fun v1FileWithoutNewFieldsStillLoads() {
        val legacy = """
            {
              "format": "modutheme",
              "version": 1,
              "name": "Antigo",
              "colors": [
                {"name": "MAIN_BACKGROUND", "color": -16777216},
                {"name": "KEY_BACKGROUND", "color": -12303292}
              ]
            }
        """.trimIndent()
        val parsed = moduJson.decodeFromString<ModuThemeFile>(legacy)
        assertNull(validateThemeFile(parsed))
        assertEquals(1, parsed.version)
        assertFalse(parsed.keyBorders)
        assertEquals(100, parsed.keyOpacity)
        assertEquals(0, parsed.backgroundDim)
        assertFalse(parsed.hasBackgroundImage)
        assertEquals(2, parsed.colorMap().size)
    }

    @Test
    fun validationRejectsUnsupportedValues() {
        val base = ModuThemeFile(
            name = "Tema",
            colors = listOf(ModuThemeColor(ColorType.MAIN_BACKGROUND.name, 0xFF000000.toInt())),
        )
        assertNull(validateThemeFile(base))
        assertNotNull(validateThemeFile(base.copy(name = " ")))
        assertNotNull(validateThemeFile(base.copy(colors = emptyList())))
        assertNotNull(validateThemeFile(base.copy(keyOpacity = 150)))
        assertNotNull(validateThemeFile(base.copy(backgroundDim = 90)))
        assertNotNull(validateThemeFile(base.copy(colors = listOf(ModuThemeColor("COR_INEXISTENTE", 0)))))
        assertNotNull(validateThemeFile(base.copy(format = "outro")))
    }

    @Test
    fun legacyColorNamesMapToEngineTokens() {
        val theme = ModuThemeFile(
            name = "Legado",
            colors = listOf(
                ModuThemeColor("background", 0xFF202020.toInt()),
                ModuThemeColor("keys", 0xFF303030.toInt()),
                ModuThemeColor("accent", 0xFFFF0000.toInt()),
                ModuThemeColor("MAIN_BACKGROUND", 0xFF111111.toInt()),
            ),
        )
        val map = theme.colorMap()
        assertEquals(0xFF111111.toInt(), map[ColorType.MAIN_BACKGROUND])
        assertEquals(0xFF303030.toInt(), map[ColorType.KEY_BACKGROUND])
        assertEquals(0xFFFF0000.toInt(), map[ColorType.ACTION_KEY_BACKGROUND])
    }

    @Test
    fun alphaHelperKeepsRgbAndScalesAlpha() {
        val half = moduApplyAlpha(0xFF112233.toInt(), 50)
        assertEquals(0x80, (half ushr 24) and 0xFF)
        assertEquals(0x112233, half and 0xFFFFFF)
        assertEquals(0xFF112233.toInt(), moduApplyAlpha(0xFF112233.toInt(), 100))
        assertNotNull(moduApplyAlpha(0x80FFFFFF.toInt(), 15))
    }

    @Test
    fun themeStoreUpsertsAndDeletes() {
        val first = ModuThemeFile(
            name = "Meu",
            colors = listOf(ModuThemeColor(ColorType.MAIN_BACKGROUND.name, 0xFF000000.toInt())),
            id = "t1",
            engineName = "Meu",
        )
        upsertTheme(context.prefs(), first)
        assertEquals(1, readThemeStore(context.prefs()).themes.size)
        assertEquals("Meu", readThemeStore(context.prefs()).themes.first().name)

        upsertTheme(context.prefs(), first.copy(name = "Meu 2"))
        assertEquals(1, readThemeStore(context.prefs()).themes.size)
        assertEquals("Meu 2", readThemeStore(context.prefs()).themes.first().name)

        upsertTheme(context.prefs(), first.copy(id = "t2", name = "Outro"))
        assertEquals(2, readThemeStore(context.prefs()).themes.size)

        deleteTheme(context.prefs(), "t1")
        assertEquals(1, readThemeStore(context.prefs()).themes.size)
        assertEquals("Outro", readThemeStore(context.prefs()).themes.first().name)
    }

    @Test
    fun appearanceStateReadsRealKeys() {
        val prefs = context.prefs()
        prefs.edit {
            putString(Settings.PREF_THEME_COLORS, "meu_tema")
            putBoolean(Settings.PREF_THEME_KEY_BORDERS, true)
            putBoolean(Settings.PREF_THEME_DAY_NIGHT, false)
            putBoolean(Settings.PREF_NAVBAR_COLOR, false)
            putFloat(Settings.PREF_FONT_SCALE, 1.1f)
            putFloat(Settings.PREF_HINT_FONT_SCALE, 0.9f)
            putString(Settings.PREF_CUSTOM_ICON_NAMES, "{}")
            putString(Settings.PREF_SPACE_BAR_TEXT, "ModuBoard")
            putBoolean(Settings.PREF_ACCENT_SHIFTED_ICON, true)
        }
        val state = readAppearanceState(prefs)
        assertEquals("meu_tema", state.themeKey)
        assertTrue(state.keyBorders)
        assertFalse(state.dayNight)
        assertFalse(state.navbarColor)
        assertEquals(1.1f, state.fontScale, 0.0001f)
        assertEquals(0.9f, state.hintFontScale, 0.0001f)
        assertTrue(state.customIcons)
        assertEquals("ModuBoard", state.spaceBarText)
        assertTrue(state.shiftAccentIcon)

        val defaults = readAppearanceState(context.prefs().also { it.edit().clear().apply() })
        assertEquals(Defaults.PREF_THEME_COLORS, defaults.themeKey)
        assertFalse(defaults.keyBorders)
    }

    @Test
    fun presetsCoverAmoledAndDynamic() {
        val amoled = moduGalleryPresets.first { it.id == "amoled" }
        assertEquals(0xFF000000.toInt(), amoled.colors[ColorType.MAIN_BACKGROUND])
        assertEquals(0xFF000000.toInt(), amoled.colors[ColorType.STRIP_BACKGROUND])
        assertEquals(0xFF000000.toInt(), amoled.colors[ColorType.EMOJI_SEARCH_BACKGROUND])
        assertNull(amoled.enginePreset)
        assertTrue(amoled.dark)

        val dynamic = moduGalleryPresets.first { it.id == "dynamic" }
        assertTrue(dynamic.requiresDynamicColor)
        assertEquals("dynamic", dynamic.enginePreset)

        val standard = moduPresetByEngineId("light")
        assertNotNull(standard)
        assertEquals("Padrão (Adwaita)", standard!!.name)
    }
}
