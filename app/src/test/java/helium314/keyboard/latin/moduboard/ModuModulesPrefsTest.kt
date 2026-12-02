// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.latin.utils.prefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Os quatro módulos novos da Fase 9 usam as preferências reais do motor e nascem desligados.
 */
@RunWith(RobolectricTestRunner::class)
class ModuModulesPrefsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private val newModules = listOf(
        ModuModules.CLIPBOARD,
        ModuModules.TOUCHPAD,
        ModuModules.SPLIT,
        ModuModules.GLIDE,
    )

    @Test
    fun registryHasTenUniqueModules() {
        val all = listOf(
            ModuModules.CALC, ModuModules.DEV, ModuModules.ONE_HAND, ModuModules.GESTURES,
            ModuModules.VOICE, ModuModules.AI,
        ) + newModules
        assertEquals(10, all.size)
        assertEquals(10, all.toSet().size)
        assertTrue(all.all { it.startsWith("moduboard_module_") })
    }

    @Test
    fun newModulesStartDisabled() {
        context.prefs().edit { clear() }
        assertFalse(ModuModules.clipboardEnabled(context))
        assertFalse(ModuModules.touchpadEnabled(context))
        assertFalse(ModuModules.splitEnabled(context))
        assertFalse(ModuModules.glideEnabled(context))
    }

    @Test
    fun enablingEachNewModulePersists() {
        context.prefs().edit { clear() }
        newModules.forEach { key -> context.prefs().edit { putBoolean(key, true) } }
        assertTrue(ModuModules.clipboardEnabled(context))
        assertTrue(ModuModules.touchpadEnabled(context))
        assertTrue(ModuModules.splitEnabled(context))
        assertTrue(ModuModules.glideEnabled(context))
    }

    @Test
    fun disablingKeepsOtherModulesUntouched() {
        context.prefs().edit { clear() }
        context.prefs().edit { putBoolean(ModuModules.CALC, true); putBoolean(ModuModules.SPLIT, true) }
        context.prefs().edit { putBoolean(ModuModules.SPLIT, false) }
        assertTrue(ModuModules.calcEnabled(context))
        assertFalse(ModuModules.splitEnabled(context))
    }
}
