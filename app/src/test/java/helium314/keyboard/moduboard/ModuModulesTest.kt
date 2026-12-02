// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.moduboard.AiProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ModuModulesTest {
    @Test
    fun catalogHasOneExclusiveAndNineNativeModules() {
        assertEquals(10, ModuModules.size)
        assertEquals(10, ModuModules.map { it.key }.distinct().size)
        assertEquals(1, ModuModules.count { it.exclusive })
        assertEquals(ModuModuleKey.AI_ASSISTANT, ModuModules.first { it.exclusive }.key)
        assertEquals(9, ModuModules.count { !it.exclusive })
        assertEquals(ModuModuleKey.entries.toSet(), ModuModules.map { it.key }.toSet())
        ModuModules.forEach { assertEquals(it.key, moduModule(it.key).key) }
        ModuModules.forEach { assertTrue(it.title.isNotBlank()) }
        assertEquals(ModuModuleKey.CLIPBOARD, ModuModuleKey.byId("clipboard"))
        assertNull(ModuModuleKey.byId("inexistente"))
    }

    @Test
    fun moduleSwitchesPersistInPreferences() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val prefs = context.prefs()
        prefs.edit().clear().apply()

        ModuModules.forEach { assertFalse(ModuPrefs.module(prefs, it.key)) }

        ModuPrefs.setModule(prefs, ModuModuleKey.AI_ASSISTANT, true)
        ModuPrefs.setModule(prefs, ModuModuleKey.SPLIT_KEYBOARD, true)
        assertTrue(ModuPrefs.module(prefs, ModuModuleKey.AI_ASSISTANT))
        assertTrue(ModuPrefs.module(prefs, ModuModuleKey.SPLIT_KEYBOARD))
        assertTrue(prefs.getBoolean("modu_module_ai_assistant", false))
        assertTrue(prefs.getBoolean("modu_module_split_keyboard", false))
        assertFalse(ModuPrefs.module(prefs, ModuModuleKey.CLIPBOARD))

        ModuPrefs.setModule(prefs, ModuModuleKey.AI_ASSISTANT, false)
        assertFalse(ModuPrefs.module(prefs, ModuModuleKey.AI_ASSISTANT))
        assertTrue(ModuPrefs.module(prefs, ModuModuleKey.SPLIT_KEYBOARD))
    }

    @Test
    fun aiDefaultsAndProvidersStayConsistent() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val prefs = context.prefs()
        prefs.edit().clear().apply()
        assertEquals(AiProvider.GEMINI, ModuPrefs.aiProvider(prefs))
        assertEquals(AiProvider.GEMINI.defaultModel, ModuPrefs.aiModel(prefs))
        assertEquals("", ModuPrefs.aiKey(prefs))
        assertEquals(4, DefaultAiActions.size)
        val actions = readAiActions(prefs)
        assertEquals(4, actions.size)
        writeAiActions(prefs, listOf(AiAction("Teste", "prompt de teste")))
        val stored = readAiActions(prefs)
        assertEquals(1, stored.size)
        assertEquals("Teste", stored.first().label)
        assertEquals("prompt de teste", stored.first().prompt)
    }
}
