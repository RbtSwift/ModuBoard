// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
import java.util.Locale

/** Fase 6: defaults reais dos 10 módulos, chaves reais dos 4 módulos e busca global. */
@RunWith(RobolectricTestRunner::class)
class ModuModulesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs get() = context.prefs()

    @Before
    fun clearPrefs() {
        prefs.edit().clear().apply()
    }

    @Test
    fun factoryDefaultsFollowEngineDefaults() {
        assertFalse(ModuModuleDefaults.of(ModuModuleKey.AI_ASSISTANT))
        assertTrue(ModuModuleDefaults.of(ModuModuleKey.CLIPBOARD))
        assertTrue(ModuModuleDefaults.of(ModuModuleKey.CURSOR_TOUCHPAD))
        assertTrue(ModuModuleDefaults.of(ModuModuleKey.TEXT_EXPANDER))
        assertFalse(ModuModuleDefaults.of(ModuModuleKey.MULTILINGUAL))
        assertTrue(ModuModuleDefaults.of(ModuModuleKey.KEY_POPUPS))
        assertTrue(ModuModuleDefaults.of(ModuModuleKey.GLIDE_TYPING))
        assertFalse(ModuModuleDefaults.of(ModuModuleKey.SPLIT_KEYBOARD))
        assertFalse(ModuModuleDefaults.of(ModuModuleKey.PRIVACY_INCOGNITO))
        assertFalse(ModuModuleDefaults.of(ModuModuleKey.PHYSICAL_KEYBOARD))
        assertEquals(5, ModuModuleDefaults.activeCount())
    }

    @Test
    fun resetRestoresFactoryStateInsteadOfTurningEverythingOff() {
        ModuModules.forEach { ModuPrefs.setModule(prefs, it.key, false) }
        prefs.edit()
            .putBoolean(Settings.PREF_ENABLE_CLIPBOARD_HISTORY, false)
            .putBoolean(Settings.PREF_AUTOCORRECT_SHORTCUTS, false)
            .putString(Settings.PREF_SPACE_HORIZONTAL_SWIPE, SWIPE_NONE)
            .putString(Settings.PREF_SPACE_VERTICAL_SWIPE, SWIPE_NONE)
            .putBoolean(Settings.PREF_DELETE_SWIPE, false)
            .putBoolean(Settings.PREF_SHOW_HINTS, false)
            .putBoolean(Settings.PREF_GESTURE_INPUT, false)
            .putBoolean(Settings.PREF_ALWAYS_INCOGNITO_MODE, false)
            .putBoolean(Settings.PREF_ENABLE_HARDWARE_KEYBOARD, false)
            .apply()
        assertEquals(0, ModuModuleState.activeCount(prefs))

        ModuModuleState.resetToDefaults(prefs)

        assertEquals(5, ModuModuleState.activeCount(prefs))
        assertTrue(prefs.getBoolean(Settings.PREF_ENABLE_CLIPBOARD_HISTORY, false))
        assertTrue(prefs.getBoolean(Settings.PREF_AUTOCORRECT_SHORTCUTS, false))
        assertTrue(prefs.getBoolean(Settings.PREF_DELETE_SWIPE, false))
        assertEquals(Defaults.PREF_SPACE_HORIZONTAL_SWIPE, prefs.getString(Settings.PREF_SPACE_HORIZONTAL_SWIPE, null))
        assertFalse(prefs.getBoolean("modu_module_ai_assistant", true))
        assertTrue(ModuModuleState.isEnabled(prefs, ModuModuleKey.CLIPBOARD))
        assertTrue(ModuModuleState.isEnabled(prefs, ModuModuleKey.TEXT_EXPANDER))
        assertTrue(prefs.getBoolean(Settings.PREF_SHOW_HINTS, false))
        assertTrue(prefs.getBoolean(Settings.PREF_GESTURE_INPUT, false))
        assertFalse(ModuModuleState.isEnabled(prefs, ModuModuleKey.SPLIT_KEYBOARD))
    }

    @Test
    fun clipboardAndExpanderMastersUseRealEngineKeys() {
        assertTrue(ModuModuleState.isEnabled(prefs, ModuModuleKey.CLIPBOARD))
        ModuModuleState.setEnabled(prefs, ModuModuleKey.CLIPBOARD, false)
        assertFalse(prefs.getBoolean(Settings.PREF_ENABLE_CLIPBOARD_HISTORY, true))
        assertFalse(ModuModuleState.isEnabled(prefs, ModuModuleKey.CLIPBOARD))

        assertTrue(ModuModuleState.isEnabled(prefs, ModuModuleKey.TEXT_EXPANDER))
        ModuModuleState.setEnabled(prefs, ModuModuleKey.TEXT_EXPANDER, false)
        assertFalse(prefs.getBoolean(Settings.PREF_AUTOCORRECT_SHORTCUTS, true))
        assertEquals(3, ModuModuleState.activeCount(prefs)) // cursor, popups e deslize seguem no padrão
    }

    @Test
    fun cursorMasterZeroesAndRestoresRealSwipes() {
        assertTrue(ModuModuleState.isEnabled(prefs, ModuModuleKey.CURSOR_TOUCHPAD))

        ModuModuleState.setEnabled(prefs, ModuModuleKey.CURSOR_TOUCHPAD, false)
        assertEquals(SWIPE_NONE, prefs.getString(Settings.PREF_SPACE_HORIZONTAL_SWIPE, null))
        assertEquals(SWIPE_NONE, prefs.getString(Settings.PREF_SPACE_VERTICAL_SWIPE, null))
        assertFalse(prefs.getBoolean(Settings.PREF_DELETE_SWIPE, true))
        assertFalse(ModuModuleState.isEnabled(prefs, ModuModuleKey.CURSOR_TOUCHPAD))

        ModuModuleState.setEnabled(prefs, ModuModuleKey.CURSOR_TOUCHPAD, true)
        assertEquals(Defaults.PREF_SPACE_HORIZONTAL_SWIPE, prefs.getString(Settings.PREF_SPACE_HORIZONTAL_SWIPE, null))
        assertTrue(prefs.getBoolean(Settings.PREF_DELETE_SWIPE, false))
        assertTrue(ModuModuleState.isEnabled(prefs, ModuModuleKey.CURSOR_TOUCHPAD))
    }

    @Test
    fun retentionLabelsAreHuman() {
        assertEquals("5 min", clipboardRetentionLabel(5))
        assertEquals("1 hora", clipboardRetentionLabel(60))
        assertEquals("2 horas", clipboardRetentionLabel(120))
        assertEquals("Sem limite", clipboardRetentionLabel(121))
        assertTrue(ClipboardRetentionOptions.any { it.second == "121" })
    }

    @Test
    fun clipboardToolbarReordersAndRoundTrips() {
        val keys = mergeToolbarKeys(parseToolbarKeys(Defaults.PREF_CLIPBOARD_TOOLBAR_KEYS), ModuToolbarCatalog.names)
        assertEquals(11, enabledToolbarCount(keys))

        val firstTwo = keys.take(2).map { it.name }
        assertEquals(listOf("CLEAR_CLIPBOARD", "UP"), firstTwo)
        val moved = moveToolbarKey(keys, 0, 1)
        assertEquals(firstTwo.reversed(), moved.take(2).map { it.name })

        val roundTrip = parseToolbarKeys(serializeToolbarKeys(moved))
        assertEquals(moved, roundTrip)
        assertEquals(11, enabledToolbarCount(roundTrip))
    }

    @Test
    fun timestampValidationAndLivePreview() {
        val locale = Locale.forLanguageTag("pt-BR")
        assertTrue(isValidTimestampFormat("dd/MM/yyyy", locale))
        assertTrue(isValidTimestampFormat("HH:mm", locale))
        assertTrue(isValidTimestampFormat(Defaults.PREF_TIMESTAMP_FORMAT, locale))
        assertFalse(isValidTimestampFormat("", locale))
        assertFalse("formato sem campo de data/hora não é útil", isValidTimestampFormat("abc", locale))
        assertFalse(isValidTimestampFormat("'", locale))
        assertNull(timestampPreview("", locale))

        val preview = timestampPreview("dd/MM/yyyy HH:mm", locale)
        assertNotNull(preview)
        assertTrue("prévia deveria ter 16 caracteres: $preview", preview!!.length == 16)
        assertTrue(TimestampFormatPresets.any { it.second == "dd/MM/yyyy" })
    }

    @Test
    fun secondaryLocalesSerializeInEngineFormat() {
        val locales = listOf(Locale.forLanguageTag("en-US"), Locale.forLanguageTag("es-ES"))
        assertEquals("en-US:es-ES", serializeSecondaryLocales(locales))
        assertEquals(listOf("en-US", "es-ES"), parseSecondaryLocales("en-US:es-ES").map { it.toLanguageTag() })
        assertTrue(parseSecondaryLocales("").isEmpty())
    }

    @Test
    fun searchIndexCoversProductivityModulesWithAdvancedFlags() {
        val index = moduSearchIndex()
        fun moduleOf(query: String): ModuSearchItem? =
            searchModuItems(index, query).firstOrNull { it.target is ModuSearchTarget.Module }

        val timestamp = moduleOf("timestamp")
        assertNotNull("busca por timestamp", timestamp)
        assertEquals(ModuModuleKey.TEXT_EXPANDER, (timestamp!!.target as ModuSearchTarget.Module).module)

        val languages = moduleOf("idiomas secundarios")
        assertNotNull("busca por idiomas secundários", languages)
        assertEquals(ModuModuleKey.MULTILINGUAL, (languages!!.target as ModuSearchTarget.Module).module)

        val sensitivity = moduleOf("sensibilidade")
        assertNotNull("busca por sensibilidade", sensitivity)
        val sensitivityTarget = sensitivity!!.target as ModuSearchTarget.Module
        assertEquals(ModuModuleKey.CURSOR_TOUCHPAD, sensitivityTarget.module)
        assertTrue("sensibilidade é item avançado", sensitivityTarget.advanced)
        assertTrue(sensitivity.breadcrumb.contains("Ajustes avançados"))

        val clipboardBar = index.firstOrNull { it.id == "mod_clipboard_keys" }
        assertNotNull("item de teclas da barra de clipboard", clipboardBar)
        val clipboardTarget = clipboardBar!!.target as ModuSearchTarget.Module
        assertEquals(ModuModuleKey.CLIPBOARD, clipboardTarget.module)
        assertTrue("teclas da barra de clipboard é item avançado", clipboardTarget.advanced)
        assertTrue(searchModuItems(index, "barra de clipboard").any { it.id == "mod_clipboard_keys" })

        val cursor = moduleOf("touchpad")
        assertNotNull("busca por touchpad", cursor)
        assertEquals(ModuModuleKey.CURSOR_TOUCHPAD, (cursor!!.target as ModuSearchTarget.Module).module)

        assertTrue("nenhum item pode expor a tag · Nativo", index.none { it.title.contains("· Nativo") })
    }
}
