// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuSearchIndexTest {
    private val index = moduSearchIndex()

    private fun first(query: String): ModuSearchItem =
        searchModuItems(index, query).firstOrNull() ?: error("sem resultado para '$query'")

    private fun moduleFor(query: String): List<ModuModuleKey> =
        searchModuItems(index, query).take(3).mapNotNull { (it.target as? ModuSearchTarget.Module)?.module }

    @Test
    fun indexCoversAllEightCategories() {
        val categories = index.mapNotNull { (it.target as? ModuSearchTarget.Category)?.category }.toSet()
        assertEquals(ModuCategory.entries.toSet(), categories)
        ModuCategory.entries.forEach { category ->
            assertTrue(
                "categoria ${category.title} sem card no índice",
                index.any { it.id == "cat_${category.id}" },
            )
        }
    }

    @Test
    fun indexCoversAllTenModules() {
        val modules = index.mapNotNull { (it.target as? ModuSearchTarget.Module)?.module }.toSet()
        assertEquals(ModuModuleKey.entries.toSet(), modules)
        assertEquals(10, modules.size)
    }

    @Test
    fun everyCategoryHasAdvancedEntries() {
        ModuCategory.entries.forEach { category ->
            // itens avançados de módulos têm destino próprio (Module) e são validados em ModuModulesTest
            val advanced = index.filter { it.isAdvanced && it.category == category && it.target is ModuSearchTarget.Category }
            assertTrue("${category.title} sem itens avançados", advanced.size >= 2)
            advanced.forEach { item ->
                assertEquals(ModuSearchTarget.Category(category), item.target)
                assertTrue(item.breadcrumb.contains("Ajustes avançados"))
            }
        }
    }

    @Test
    fun advancedEmojiAndToolbarTermsResolve() {
        val versions = first("versões máximas")
        assertTrue(versions.isAdvanced)
        assertEquals(ModuCategory.EMOJIS, versions.category)

        val ttf = first("fonte de emojis ttf")
        assertTrue(ttf.isAdvanced)
        assertEquals(ModuCategory.EMOJIS, ttf.category)

        val codes = first("códigos")
        assertTrue(codes.isAdvanced)
        assertEquals(ModuCategory.TOP_BAR, codes.category)

        val pinned = first("teclas fixadas")
        assertEquals(ModuCategory.TOP_BAR, pinned.category)

        val hidden = first("ocultar globalmente")
        assertEquals(ModuCategory.TOP_BAR, hidden.category)
    }

    @Test
    fun synonymsFromEarlierPhasesResolve() {
        val photo = first("foto")
        assertTrue(photo.category == ModuCategory.APPEARANCE_THEMES || photo.target == ModuSearchTarget.ThemeStudio)

        val amoled = first("amoled")
        assertEquals(ModuCategory.APPEARANCE_THEMES, amoled.category)

        val black = first("preto")
        assertEquals(ModuCategory.APPEARANCE_THEMES, black.category)

        val opacity = first("opacidade")
        assertTrue(opacity.isAdvanced)
        assertEquals(ModuCategory.APPEARANCE_THEMES, opacity.category)

        val urls = first("urls")
        assertTrue(urls.isAdvanced)
        assertEquals(ModuCategory.TYPING_CORRECTION, urls.category)

        val height = first("altura")
        assertEquals(ModuCategory.KEYBOARD_LAYOUT, height.category)

        val backup = first("backup")
        assertEquals(ModuCategory.DICTIONARIES_BACKUP, backup.category)

        val studio = first("modutheme")
        assertTrue(studio.target == ModuSearchTarget.ThemeStudio || studio.category == ModuCategory.APPEARANCE_THEMES)
    }

    @Test
    fun moduleSynonymsResolve() {
        assertTrue(moduleFor("gemini").contains(ModuModuleKey.AI_ASSISTANT))
        assertTrue(moduleFor("openai").contains(ModuModuleKey.AI_ASSISTANT))
        assertTrue(moduleFor("swipe").contains(ModuModuleKey.GLIDE_TYPING))
        assertTrue(searchModuItems(index, "deslize").any { (it.target as? ModuSearchTarget.Module)?.module == ModuModuleKey.GLIDE_TYPING })
        assertTrue(moduleFor("gesto").contains(ModuModuleKey.GLIDE_TYPING))
        assertTrue(moduleFor("transferência").contains(ModuModuleKey.CLIPBOARD))
        assertTrue(moduleFor("copiar").contains(ModuModuleKey.CLIPBOARD))
        assertTrue(moduleFor("anônimo").contains(ModuModuleKey.PRIVACY_INCOGNITO))
        assertTrue(moduleFor("incognito").contains(ModuModuleKey.PRIVACY_INCOGNITO))
        assertTrue(moduleFor("expansor").contains(ModuModuleKey.TEXT_EXPANDER))
    }

    @Test
    fun accentInsensitiveSearchWorks() {
        assertEquals(first("autocorrecao").id, first("autocorreção").id)
        assertTrue(searchModuItems(index, "correcao").isNotEmpty())
        assertTrue(searchModuItems(index, "   ").isEmpty())
    }

    @Test
    fun everyItemHasBreadcrumbAndKeywords() {
        index.forEach { item ->
            assertTrue("${item.id} sem título", item.title.isNotBlank())
            assertTrue("${item.id} sem trilha", item.breadcrumb.isNotBlank())
            assertTrue("${item.id} sem palavra-chave", item.keywords.isNotEmpty() || item.target is ModuSearchTarget.Category)
        }
        val advanced = index.filter { it.isAdvanced }
        assertTrue("esperava dezenas de itens avançados", advanced.size >= 30)
        assertNotNull(advanced.firstOrNull())
        // itens avançados de módulos (Fase 6) usam a trilha "Módulos › … › Ajustes avançados"
        assertTrue(advanced.any { it.breadcrumb.contains("Ajustes avançados") })
    }

    @Test
    fun dictionaryAndSystemTermsResolve() {
        val personal = first("dicionário pessoal")
        assertEquals(ModuCategory.DICTIONARIES_BACKUP, personal.category)

        val dict = first("dict")
        assertEquals(ModuCategory.DICTIONARIES_BACKUP, dict.category)

        val backup = first("backup")
        assertEquals(ModuCategory.DICTIONARIES_BACKUP, backup.category)

        // "restaurar" também encontra o módulo Expansor (restaurar formato de data/hora).
        val restore = searchModuItems(index, "restaurar").first { it.category == ModuCategory.DICTIONARIES_BACKUP }
        assertEquals(ModuCategory.DICTIONARIES_BACKUP, restore.category)

        val weight = first("peso das palavras")
        assertTrue(weight.isAdvanced)
        assertEquals(ModuCategory.DICTIONARIES_BACKUP, weight.category)

        val zip = first("zip do heliboard")
        assertTrue(zip.isAdvanced)
        assertEquals(ModuCategory.DICTIONARIES_BACKUP, zip.category)

        val license = first("licença")
        assertEquals(ModuCategory.SYSTEM_ABOUT, license.category)

        val log = first("log")
        assertEquals(ModuCategory.SYSTEM_ABOUT, log.category)

        assertTrue(
            "depuração deve ter item avançado de Sistema",
            searchModuItems(index, "depuração").any { it.isAdvanced && it.category == ModuCategory.SYSTEM_ABOUT },
        )

        val onboarding = first("onboarding")
        assertEquals(ModuCategory.SYSTEM_ABOUT, onboarding.category)

        val dynamic = first("dicionários dinâmicos")
        assertTrue(dynamic.isAdvanced)
        assertEquals(ModuCategory.SYSTEM_ABOUT, dynamic.category)
    }

    @Test
    fun chipsCoverAdvancedAndModuleTerms() {
        assertTrue(moduSearchChips.contains("versões máximas"))
        assertTrue(moduSearchChips.contains("gemini"))
        assertTrue(moduSearchChips.contains("foto"))
        moduSearchChips.forEach { chip ->
            assertTrue("chip '$chip' sem resultado", searchModuItems(index, chip).isNotEmpty())
        }
    }
}
