// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuSearchTest {
    private val index = moduSearchIndex()

    @Test
    fun indexCoversCategoriesModulesAndAdvancedItems() {
        val categories = index.mapNotNull { (it.target as? ModuSearchTarget.Category)?.category }.distinct()
        val modules = index.mapNotNull { (it.target as? ModuSearchTarget.Module)?.module }.distinct()
        assertEquals(ModuCategory.entries.size, categories.size)
        assertEquals(8, categories.size)
        assertEquals(ModuModuleKey.entries.size, modules.size)
        assertEquals(10, modules.size)
        assertTrue("o índice precisa conter itens de Ajustes avançados", index.any { it.isAdvanced })
        assertEquals("ids precisam ser únicos", index.size, index.map { it.id }.distinct().size)
        assertTrue(index.any { it.target == ModuSearchTarget.KeyboardTest })
        assertTrue(index.any { it.target == ModuSearchTarget.ThemeStudio })
    }

    @Test
    fun advancedItemsBelongToACategory() {
        val advanced = index.filter { it.isAdvanced }
        assertTrue(advanced.size >= 8)
        advanced.forEach { item ->
            // Ajustes avançados de módulos (Fase 6) abrem o módulo já expandido.
            val categoryTarget = item.target as? ModuSearchTarget.Category
            val moduleTarget = (item.target as? ModuSearchTarget.Module)
            assertTrue(
                "item avançado sem destino válido: ${item.id}",
                categoryTarget != null || moduleTarget?.advanced == true,
            )
            assertNotNull("item avançado sem categoria: ${item.id}", item.category)
            assertTrue(item.category!! in ModuCategory.entries)
        }
    }

    @Test
    fun findsCategoriesModulesAndAdvancedOptions() {
        assertTrue(searchModuItems(index, "emoji").any { it.target == ModuSearchTarget.Category(ModuCategory.EMOJIS) })
        assertTrue(searchModuItems(index, "gemini").any { it.target == ModuSearchTarget.Module(ModuModuleKey.AI_ASSISTANT) })
        assertTrue(searchModuItems(index, "autocorrecao").any { it.target == ModuSearchTarget.Category(ModuCategory.TYPING_CORRECTION) })
        assertTrue(searchModuItems(index, "touchpad").any { it.target == ModuSearchTarget.Module(ModuModuleKey.CURSOR_TOUCHPAD) })
        val advanced = index.first { it.isAdvanced }
        assertTrue(searchModuItems(index, advanced.title).any { it.id == advanced.id })
        assertTrue(searchModuItems(index, "nanotecnologia").isEmpty())
    }

    @Test
    fun normalizesAccentsAndCase() {
        assertEquals("correcao", normalizeSearch("  CORREÇÃO "))
        assertEquals("", normalizeSearch("  "))
        assertTrue(searchModuItems(index, "").isEmpty())
    }
}
