// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 8 — contrato do arquivo `.modutheme` e da galeria de fábrica. */
class ModuThemeEngineTest {

    /* ----------------------------------------- cores ---------------------------------------- */

    @Test
    fun parseColorAcceptsSixAndEightDigitHex() {
        assertEquals(0xFFFF6EA0.toInt(), ModuThemeJson.parseColor("#FF6EA0"))
        assertEquals(0xFFFF6EA0.toInt(), ModuThemeJson.parseColor("ff6ea0"))
        assertEquals(0x80FF6EA0.toInt(), ModuThemeJson.parseColor("#80FF6EA0"))
    }

    @Test
    fun parseColorRejectsInvalidValues() {
        assertNull(ModuThemeJson.parseColor(null))
        assertNull(ModuThemeJson.parseColor(""))
        assertNull(ModuThemeJson.parseColor("#FFF"))
        assertNull(ModuThemeJson.parseColor("#GGGGGG"))
        assertNull(ModuThemeJson.parseColor("#FF6EA0FF00"))
        assertNull(ModuThemeJson.parseColor("FF6EA"))
    }

    @Test
    fun toHexRoundTripsThroughParseColor() {
        val original = 0xFF26A269.toInt()
        val hex = ModuThemeJson.toHex(original)
        assertEquals("#26A269", hex)
        assertEquals(original, ModuThemeJson.parseColor(hex))
        assertEquals("#80FF6EA0", ModuThemeJson.toHex(0x80FF6EA0.toInt()))
    }

    /* ------------------------------------- serialização ------------------------------------- */

    @Test
    fun encodeDecodePreservesAllFields() {
        val theme = ModuTheme(
            id = "neon",
            name = "Neon",
            author = "Ravi",
            background = "#101820",
            keyBackground = "#1B2530",
            functionalKeyBackground = "#243040",
            textColor = "#F2F4F8",
            hintColor = "#8FA3B8",
            accent = "#00E5FF",
            borderColor = "#2E3B4A",
            gradient = ModuThemeGradient(true, ModuThemeGradient.TYPE_RADIAL, "#101820", "#1B2530"),
            keyStyle = ModuTheme.STYLE_PILL,
            cornerRadius = 22,
            gap = ModuTheme.GAP_ROOMY,
            shadow = true,
            fontStyle = ModuTheme.FONT_MONO,
            touchEffect = ModuTheme.EFFECT_GLOW,
            trailColor = "#00E5FF",
            trailWidth = 1.75f,
        )
        val decoded = ModuThemeJson.decode(ModuThemeJson.encode(theme))
        assertNotNull(decoded)
        assertEquals(theme.name, decoded!!.name)
        assertEquals(theme.author, decoded.author)
        assertEquals(theme.background, decoded.background)
        assertEquals(theme.keyBackground, decoded.keyBackground)
        assertEquals(theme.functionalKeyBackground, decoded.functionalKeyBackground)
        assertEquals(theme.textColor, decoded.textColor)
        assertEquals(theme.hintColor, decoded.hintColor)
        assertEquals(theme.accent, decoded.accent)
        assertEquals(theme.borderColor, decoded.borderColor)
        assertEquals(ModuThemeGradient.TYPE_RADIAL, decoded.gradient?.type)
        assertEquals(true, decoded.gradient?.enabled)
        assertEquals(ModuTheme.STYLE_PILL, decoded.keyStyle)
        assertEquals(22, decoded.cornerRadius)
        assertEquals(ModuTheme.GAP_ROOMY, decoded.gap)
        assertTrue(decoded.shadow)
        assertEquals(ModuTheme.FONT_MONO, decoded.fontStyle)
        assertEquals(ModuTheme.EFFECT_GLOW, decoded.touchEffect)
        assertEquals(1.75f, decoded.trailWidth, 0.0001f)
        assertEquals(ModuTheme.FORMAT_VERSION, decoded.formatVersion)
    }

    @Test
    fun encodedFileCarriesFormatVersionNameAndAuthor() {
        val json = ModuThemeJson.encode(ModuThemes.amoled())
        assertTrue(json.contains("\"formatVersion\": 1"))
        assertTrue(json.contains("\"name\": \"AMOLED Preto Puro\""))
        assertTrue(json.contains("\"author\": \"ModuBoard\""))
    }

    @Test
    fun missingFieldsFallBackToDefaults() {
        val decoded = ModuThemeJson.decode("{}")
        assertNotNull(decoded)
        assertEquals(ModuTheme.FORMAT_VERSION, decoded!!.formatVersion)
        assertEquals("#FAFAFA", decoded.background)
        assertEquals("#FFFFFF", decoded.keyBackground)
        assertEquals("#FF6EA0", decoded.accent)
        assertEquals(ModuTheme.STYLE_ROUNDED, decoded.keyStyle)
        assertEquals(ModuTheme.GAP_STANDARD, decoded.gap)
        assertEquals(ModuTheme.FONT_SANS, decoded.fontStyle)
        assertEquals(ModuTheme.EFFECT_DEFAULT, decoded.touchEffect)
        assertEquals(8, decoded.cornerRadius)
        assertEquals(1f, decoded.trailWidth, 0.0001f)
        assertEquals("Meu Tema", decoded.name)
    }

    @Test
    fun unknownFieldsAreIgnored() {
        val decoded = ModuThemeJson.decode("""{"formatVersion":1,"name":"X","futureKey":42}""")
        assertNotNull(decoded)
        assertEquals("X", decoded!!.name)
    }

    @Test
    fun malformedJsonReturnsNull() {
        assertNull(ModuThemeJson.decode("not a theme"))
        assertNull(ModuThemeJson.decode("""{"formatVersion":1,"cornerRadius":"oito"}"""))
        assertNull(ModuThemeJson.decode(""))
        assertNull(ModuThemeJson.decode("[]"))
    }

    @Test
    fun newerFormatVersionIsRejected() {
        assertNull(ModuThemeJson.decode("""{"formatVersion":2,"name":"Futuro"}"""))
    }

    /* --------------------------------------- sanitização ------------------------------------ */

    @Test
    fun sanitizeClampsNumericRanges() {
        val theme = ModuTheme(cornerRadius = 90, trailWidth = 9f).sanitized()
        assertEquals(24, theme.cornerRadius)
        assertEquals(2f, theme.trailWidth, 0.0001f)
        assertEquals(0, ModuTheme(cornerRadius = -5).sanitized().cornerRadius)
        assertEquals(0.5f, ModuTheme(trailWidth = 0.1f).sanitized().trailWidth, 0.0001f)
    }

    @Test
    fun sanitizeReplacesUnknownEnums() {
        val theme = ModuTheme(
            keyStyle = "holographic",
            gap = "wide",
            fontStyle = "comic",
            touchEffect = "explosive",
            gradient = ModuThemeGradient(true, "spiral", "#FF6EA0", "#1E1E1E"),
        ).sanitized()
        assertEquals(ModuTheme.STYLE_ROUNDED, theme.keyStyle)
        assertEquals(ModuTheme.GAP_STANDARD, theme.gap)
        assertEquals(ModuTheme.FONT_SANS, theme.fontStyle)
        assertEquals(ModuTheme.EFFECT_DEFAULT, theme.touchEffect)
        assertEquals(ModuThemeGradient.TYPE_LINEAR, theme.gradient?.type)
    }

    @Test
    fun sanitizeFallsBackOnInvalidColors() {
        val theme = ModuTheme(
            background = "nope",
            keyBackground = "#12345",
            textColor = "#ZZZZZZ",
            hintColor = "",
            accent = "rgb(1,2,3)",
            borderColor = "#FFF",
            gradient = ModuThemeGradient(true, ModuThemeGradient.TYPE_LINEAR, "bad", "#000000"),
        ).sanitized()
        assertEquals("#FAFAFA", theme.background)
        assertEquals("#FFFFFF", theme.keyBackground)
        assertEquals("#1E1E1E", theme.textColor)
        assertEquals("#64748B", theme.hintColor)
        assertEquals("#FF6EA0", theme.accent)
        assertEquals("#D9DEE7", theme.borderColor)
        assertEquals("#FF6EA0", theme.gradient?.startColor)
        assertEquals("#000000", theme.gradient?.endColor)
    }

    @Test
    fun sanitizeFillsBlankNameAndAuthor() {
        val theme = ModuTheme(name = "   ", author = "").sanitized()
        assertEquals("Meu Tema", theme.name)
        assertEquals("ModuBoard", theme.author)
    }

    @Test
    fun trailColorFallsBackToAccent() {
        val theme = ModuTheme(accent = "#0891B2", trailColor = "").sanitized()
        assertEquals(0xFF0891B2.toInt(), theme.trailColorInt)
        val custom = ModuTheme(accent = "#0891B2", trailColor = "#FFFFFF").sanitized()
        assertEquals(0xFFFFFFFF.toInt(), custom.trailColorInt)
    }

    /* ------------------------------------ galeria de fábrica -------------------------------- */

    @Test
    fun builtInGalleryHasExactlyFourThemes() {
        val themes = ModuThemes.builtIn(isNight = false)
        assertEquals(4, themes.size)
        assertEquals(
            listOf("moduboard", "amoled", "minimal", "dynamic"),
            themes.map { it.id },
        )
        assertTrue(themes.all { it.builtin })
    }

    @Test
    fun builtInThemesUseValidColorsAndAccent() {
        ModuThemes.builtIn(isNight = true).forEach { theme ->
            assertNotNull("cor de fundo inválida em ${theme.name}", ModuThemeJson.parseColor(theme.background))
            assertNotNull("cor de tecla inválida em ${theme.name}", ModuThemeJson.parseColor(theme.keyBackground))
            assertNotNull("cor funcional inválida em ${theme.name}", ModuThemeJson.parseColor(theme.functionalKeyBackground))
            assertNotNull("texto inválido em ${theme.name}", ModuThemeJson.parseColor(theme.textColor))
            assertNotNull("dica inválida em ${theme.name}", ModuThemeJson.parseColor(theme.hintColor))
            assertNotNull("accent inválido em ${theme.name}", ModuThemeJson.parseColor(theme.accent))
            // os três temas ModuBoard mantêm o rosa de marca; o dinâmico usa a paleta do sistema
            if (theme.id != ModuThemes.BUILTIN_DYNAMIC) assertEquals("#FF6EA0", theme.accent)
        }
    }

    @Test
    fun amoledIsAbsoluteBlack() {
        val amoled = ModuThemes.builtInById(ModuThemes.BUILTIN_AMOLED, isNight = false)!!
        assertEquals("#000000", amoled.background)
        assertEquals(0xFF000000.toInt(), amoled.backgroundInt)
    }

    @Test
    fun minimalHasNoKeyBorders() {
        val minimal = ModuThemes.builtInById(ModuThemes.BUILTIN_MINIMAL, isNight = false)!!
        assertEquals(ModuTheme.STYLE_FLAT, minimal.keyStyle)
        assertEquals(ModuTheme.EFFECT_MINIMAL, minimal.touchEffect)
    }

    @Test
    fun moduboardAdaptsToLightAndDark() {
        val light = ModuThemes.moduboard(isNight = false)
        val dark = ModuThemes.moduboard(isNight = true)
        assertNotEquals(light.background, dark.background)
        assertNotEquals(light.textColor, dark.textColor)
        assertEquals("#FF6EA0", light.accent)
        assertEquals("#FF6EA0", dark.accent)
        assertFalse(light.dark)
        assertTrue(dark.dark)
    }

    @Test
    fun unknownBuiltInIdReturnsNull() {
        assertNull(ModuThemes.builtInById("does-not-exist", isNight = false))
    }

    /* ------------------------------------- nome de arquivo ---------------------------------- */

    @Test
    fun fileNameIsSlugifiedWithExtension() {
        val theme = ModuTheme(name = "Meu Tema Rosa 2!")
        assertEquals("meu-tema-rosa-2.modutheme", ModuThemeJson.fileName(theme))
        assertEquals("meu-tema.modutheme", ModuThemeJson.fileName(ModuTheme(name = "  Meu   Tema  ")))
        // acentos não podem vazar para o nome do arquivo portátil
        assertEquals("neon-copia", ModuThemeJson.slug("Neon Cópia"))
        assertEquals("vibe-importada.modutheme", ModuThemeJson.fileName(ModuTheme(name = "Vibe Importada")))
        assertEquals("", ModuThemeJson.slug("!!!"))
        assertEquals("modu-theme.modutheme", ModuThemeJson.fileName(ModuTheme(name = "!!!")))
    }

    @Test
    fun exportEncodeProducesPortableFile() {
        val text = ModuThemeJson.encode(ModuThemes.minimal(isNight = true))
        val back = ModuThemeJson.decode(text)!!
        assertEquals(ModuThemes.BUILTIN_MINIMAL, back.id)
        assertEquals(ModuTheme.STYLE_FLAT, back.keyStyle)
        assertEquals(ModuTheme.FORMAT_VERSION, back.formatVersion)
    }
}
