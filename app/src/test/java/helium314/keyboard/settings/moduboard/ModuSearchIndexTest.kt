// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Índice da busca unificada: precisa cobrir a Home, os 10 módulos e os itens de Extras,
 * sempre apontando para rotas nativas do ModuBoard.
 */
class ModuSearchIndexTest {

    private fun found(query: String) =
        ModuSearchIndex.search(query).map { normalizeSearch(it.title) }

    @Test
    fun homeHasTenNativeCategories() {
        assertEquals(10, ModuCategory.entries.size)
        assertTrue(ModuCategory.entries.all { it.route.startsWith("moduboard/") })
    }

    @Test
    fun indexStartsWithHomeEntries() {
        val homeTitles = ModuCategory.entries.map { normalizeSearch(it.title) }
        val indexed = ModuSearchIndex.all.take(ModuCategory.entries.size).map { normalizeSearch(it.title) }
        assertEquals(homeTitles, indexed)
    }

    @Test
    fun tenModulesAreIndexed() {
        val modules = listOf(
            "calculadora", "modo dev", "uma mao", "gestos diagonais",
            "voz offline", "assistente de ia", "area de transferencia",
            "cursor", "teclado dividido", "digitacao por deslize",
        )
        modules.forEach { module ->
            assertTrue("módulo não indexado: $module", found(module).isNotEmpty())
        }
    }

    @Test
    fun newModuleSettingsAreIndexed() {
        listOf(
            "tempo de retencao do clipboard",
            "deslize horizontal na barra de espaco",
            "split em paisagem",
            "ativar gestos de digitacao",
        ).forEach { assertTrue("ajuste não indexado: $it", found(it).isNotEmpty()) }
    }

    @Test
    fun extrasAreIndexed() {
        listOf(
            "layout personalizado",
            "ordem das teclas pop-up",
            "procurar nomes de contatos",
            "modo de depuracao",
            "mostrar dicas nas teclas",
        ).forEach { assertTrue("extra não indexado: $it", found(it).isNotEmpty()) }
    }

    @Test
    fun aboutEntriesAreIndexed() {
        listOf("salvar log", "licenca", "github").forEach {
            assertTrue("entrada de Sobre não indexada: $it", found(it).isNotEmpty())
        }
    }

    @Test
    fun everyEntryTargetsAKnownNativeRoute() {
        val routes = ModuCategory.entries.map { it.route }.toSet()
        ModuSearchIndex.all.forEach { entry ->
            assertTrue("rota desconhecida (${entry.route}) em ${entry.title}", entry.route in routes)
        }
    }

    @Test
    fun searchIgnoresAccentsAndCase() {
        assertEquals(found("correcao"), found("CORREÇÃO"))
        assertTrue(found("dicionario").isNotEmpty())
    }

    @Test
    fun blankQueryReturnsNothing() {
        assertTrue(ModuSearchIndex.search("").isEmpty())
        assertTrue(ModuSearchIndex.search("   ").isEmpty())
    }
}
