// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.view.Gravity
import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Fase 7: chaves reais dos 5 módulos nativos, ordem de pop-ups e busca global. */
@RunWith(RobolectricTestRunner::class)
class ModuNativeModulesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs get() = context.prefs()

    @Before
    fun clearPrefs() {
        prefs.edit().clear().apply()
    }

    @Test
    fun masterSwitchesUseRealEngineKeys() {
        assertTrue(ModuModuleState.isEnabled(prefs, ModuModuleKey.GLIDE_TYPING))
        ModuModuleState.setEnabled(prefs, ModuModuleKey.GLIDE_TYPING, false)
        assertFalse(prefs.getBoolean(Settings.PREF_GESTURE_INPUT, true))
        assertFalse(ModuModuleState.isEnabled(prefs, ModuModuleKey.GLIDE_TYPING))

        assertTrue(ModuModuleState.isEnabled(prefs, ModuModuleKey.KEY_POPUPS))
        ModuModuleState.setEnabled(prefs, ModuModuleKey.KEY_POPUPS, false)
        assertFalse(prefs.getBoolean(Settings.PREF_SHOW_HINTS, true))

        assertFalse(ModuModuleState.isEnabled(prefs, ModuModuleKey.PRIVACY_INCOGNITO))
        ModuModuleState.setEnabled(prefs, ModuModuleKey.PRIVACY_INCOGNITO, true)
        assertTrue(prefs.getBoolean(Settings.PREF_ALWAYS_INCOGNITO_MODE, false))

        assertFalse(ModuModuleState.isEnabled(prefs, ModuModuleKey.PHYSICAL_KEYBOARD))
        ModuModuleState.setEnabled(prefs, ModuModuleKey.PHYSICAL_KEYBOARD, true)
        assertTrue(prefs.getBoolean(Settings.PREF_ENABLE_HARDWARE_KEYBOARD, false))
    }

    @Test
    fun ergonomicMasterReflectsSplitAndOneHanded() {
        assertFalse(ModuModuleState.isEnabled(prefs, ModuModuleKey.SPLIT_KEYBOARD))

        // Modo uma mão sozinho já deixa o módulo ativo.
        prefs.edit().putBoolean(ModuModuleState.oneHandedModeKeys.first(), true).apply()
        assertTrue(ModuModuleState.isEnabled(prefs, ModuModuleKey.SPLIT_KEYBOARD))

        // Ligar pelo mestre ativa o dividido em retrato (chave real visível no teclado).
        ModuModuleState.setEnabled(prefs, ModuModuleKey.SPLIT_KEYBOARD, false)
        assertFalse(ModuModuleState.splitEnabled(prefs))
        assertFalse(ModuModuleState.oneHandedEnabled(prefs))

        ModuModuleState.setEnabled(prefs, ModuModuleKey.SPLIT_KEYBOARD, true)
        assertTrue(prefs.getBoolean(Settings.PREF_ENABLE_SPLIT_KEYBOARD, false))
        assertTrue(ModuModuleState.isEnabled(prefs, ModuModuleKey.SPLIT_KEYBOARD))
    }

    @Test
    fun indexedKeysMatchEngineNaming() {
        assertEquals(8, ModuModuleState.oneHandedModeKeys.size)
        assertEquals("one_handed_mode_enabled_false_false_false", ModuModuleState.oneHandedModeKeys.first())
        assertEquals("one_handed_mode_enabled_true_true_true", ModuModuleState.oneHandedModeKeys.last())
        assertEquals("one_handed_mode_gravity_false_false_true", ModuModuleState.oneHandedGravityKeys[4])
        assertEquals(4, ModuModuleState.splitKeys.size)

        assertEquals("split_spacer_scale_false_false", splitSpacerKey(landscape = false))
        assertEquals("split_spacer_scale_true_false", splitSpacerKey(landscape = true))
        assertEquals("split_spacer_scale_false_true", splitSpacerKey(landscape = false, folded = true))
        assertEquals(Defaults.PREF_ONE_HANDED_GRAVITY, Gravity.LEFT)
    }

    @Test
    fun resetTurnsErgonomicModesBackToFactory() {
        prefs.edit()
            .putBoolean(Settings.PREF_ENABLE_SPLIT_KEYBOARD, true)
            .putBoolean(Settings.PREF_ENABLE_SPLIT_KEYBOARD_LANDSCAPE, true)
            .putBoolean(ModuModuleState.oneHandedModeKeys[3], true)
            .putBoolean(ModuModuleState.oneHandedModeKeys[5], true)
            .putInt(ModuModuleState.oneHandedGravityKeys[0], Gravity.RIGHT)
            .putFloat(ModuModuleState.oneHandedScaleKeys[0], 0.5f)
            .apply()
        assertTrue(ModuModuleState.splitEnabled(prefs))
        assertTrue(ModuModuleState.oneHandedEnabled(prefs))

        ModuModuleState.resetToDefaults(prefs)

        assertFalse(ModuModuleState.splitEnabled(prefs))
        assertFalse(ModuModuleState.oneHandedEnabled(prefs))
        assertFalse(prefs.contains(ModuModuleState.oneHandedGravityKeys[0]))
        assertFalse(prefs.contains(ModuModuleState.oneHandedScaleKeys[0]))
        assertEquals(5, ModuModuleState.activeCount(prefs))
    }

    @Test
    fun popupOrderParsesReordersAndRoundTripsInEngineFormat() {
        val entries = parsePopupOrder(Defaults.PREF_POPUP_KEYS_ORDER)
        assertEquals(5, entries.size)
        assertEquals("language_priority", entries.first().name)
        assertTrue(entries.all { it.enabled })

        val moved = movePopupOrder(entries, 0, entries.lastIndex)
        assertEquals("number", moved.first().name)
        assertEquals("language_priority", moved.last().name)
        assertEquals(entries.map { it.name }.toSet(), moved.map { it.name }.toSet())

        val raw = serializePopupOrder(moved)
        assertTrue("formato do motor: $raw", raw.contains("language_priority:true"))
        assertEquals(moved, parsePopupOrder(raw))

        val disabled = moved.toMutableList().also { it[1] = it[1].copy(enabled = false) }
        assertEquals(disabled, parsePopupOrder(serializePopupOrder(disabled)))
        assertFalse(parsePopupOrder(serializePopupOrder(disabled))[1].enabled)

        assertEquals(entries, movePopupOrder(entries, 9, 0))
        assertEquals(entries, movePopupOrder(entries, 1, 1))
        assertTrue(parsePopupOrder("").isEmpty())

        assertEquals(5, parsePopupOrder(Defaults.PREF_POPUP_KEYS_HINT_ORDER).size)
        assertTrue(parsePopupOrder(Defaults.PREF_POPUP_KEYS_HINT_ORDER).any { !it.enabled })
    }

    @Test
    fun popupOrderLabelsAreHumanInPortuguese() {
        assertEquals("Acentos do idioma (prioridade)", popupOrderLabel("language_priority"))
        assertEquals("Linha de números", popupOrderLabel("number"))
        assertEquals("Símbolos do layout", popupOrderLabel("symbols"))
        assertEquals("Variantes do layout", popupOrderLabel("layout"))
        assertEquals("Acentos do idioma (complementares)", popupOrderLabel("language"))
        assertEquals("outro tipo", popupOrderLabel("outro_tipo"))
        parsePopupOrder(Defaults.PREF_POPUP_KEYS_ORDER).forEach {
            assertFalse("rótulo cru para ${it.name}", popupOrderLabel(it.name).contains('_'))
        }
    }

    @Test
    fun glideDefaultsComeFromEngine() {
        assertTrue(Defaults.PREF_GESTURE_PREVIEW_TRAIL)
        assertTrue(Defaults.PREF_GESTURE_FLOATING_PREVIEW_TEXT)
        assertEquals(500, Defaults.PREF_GESTURE_FAST_TYPING_COOLDOWN)
        assertEquals(Defaults.PREF_GESTURE_TRAIL_FADEOUT_DURATION, 800)
        assertTrue(Defaults.PREF_AUTOSPACE_BEFORE_GESTURE_TYPING)
        assertFalse(Defaults.PREF_GESTURE_SPACE_AWARE)
    }

    @Test
    fun searchIndexCoversPhase7Modules() {
        val index = moduSearchIndex()
        fun firstModule(query: String): ModuSearchTarget.Module? =
            searchModuItems(index, query).firstOrNull { it.target is ModuSearchTarget.Module }
                ?.let { it.target as ModuSearchTarget.Module }

        assertEquals(ModuModuleKey.SPLIT_KEYBOARD, firstModule("uma mao")?.module)
        assertEquals(ModuModuleKey.SPLIT_KEYBOARD, firstModule("dividido")?.module)
        assertEquals(ModuModuleKey.PRIVACY_INCOGNITO, firstModule("incognito")?.module)
        assertEquals(ModuModuleKey.GLIDE_TYPING, firstModule("trilha")?.module)
        assertEquals(ModuModuleKey.KEY_POPUPS, firstModule("popup")?.module)
        assertEquals(ModuModuleKey.PHYSICAL_KEYBOARD, firstModule("fisico")?.module)
        assertEquals(ModuModuleKey.GLIDE_TYPING, firstModule("glide")?.module)
        assertEquals(ModuModuleKey.GLIDE_TYPING, firstModule("biblioteca .so")?.module)
        assertEquals(ModuModuleKey.SPLIT_KEYBOARD, firstModule("espacador")?.module)
        assertEquals(ModuModuleKey.PHYSICAL_KEYBOARD, firstModule("bluetooth")?.module)

        val advancedIds = listOf(
            "mod_glide_fadeout", "mod_glide_cooldown", "mod_popup_hint_scale",
            "mod_split_folded", "mod_privacy_bigram", "mod_physical_android",
        )
        advancedIds.forEach { id ->
            val item = index.firstOrNull { it.id == id }
            assertNotNull("item $id no índice", item)
            val target = item!!.target as ModuSearchTarget.Module
            assertTrue("$id abre com a sanfona expandida", target.advanced)
            assertTrue(item.breadcrumb.contains("Ajustes avançados"))
        }

        val essential = index.firstOrNull { it.id == "mod_split_one_hand" }!!
        assertFalse((essential.target as ModuSearchTarget.Module).advanced)

        val phase7 = index.filter { it.target is ModuSearchTarget.Module }.map { (it.target as ModuSearchTarget.Module).module }.toSet()
        assertTrue(phase7.containsAll(
            listOf(
                ModuModuleKey.GLIDE_TYPING,
                ModuModuleKey.KEY_POPUPS,
                ModuModuleKey.SPLIT_KEYBOARD,
                ModuModuleKey.PRIVACY_INCOGNITO,
                ModuModuleKey.PHYSICAL_KEYBOARD,
            )
        ))
    }

    @Test
    fun privacyNeverMentionsGestureDataCollection() {
        val privacy = moduSearchIndex().filter {
            (it.target as? ModuSearchTarget.Module)?.module == ModuModuleKey.PRIVACY_INCOGNITO
        }
        assertTrue(privacy.isNotEmpty())
        privacy.forEach { item ->
            val text = (listOf(item.title, item.subtitle) + item.keywords).joinToString(" ").lowercase()
            assertFalse("${item.id}: coleta de dados", text.contains("coleta de dados"))
            assertFalse("${item.id}: gesture data", text.contains("gesture data"))
            assertFalse("${item.id}: dados de gestos", text.contains("dados de gestos"))
        }
    }
}
