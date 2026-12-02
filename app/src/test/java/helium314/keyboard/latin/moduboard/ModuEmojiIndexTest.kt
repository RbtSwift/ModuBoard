// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.latin.moduboard.emoji.ModuEmojiIndex
import helium314.keyboard.latin.moduboard.emoji.ModuEmojiRecents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Dataset offline do Emojibase: parser, busca sem acento em PT-BR/EN, tons de pele e recentes.
 */
@RunWith(RobolectricTestRunner::class)
class ModuEmojiIndexTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dataset by lazy { ModuEmojiIndex.load(context) }

    private fun emojiByEnglish(name: String) =
        dataset.emojis.first { ModuEmojiIndex.normalize(it.en) == name }

    private fun find(query: String) = ModuEmojiIndex.search(dataset, query).map { it.e }

    @Test
    fun datasetLoadsFromAssets() {
        assertTrue("dataset do Emojibase deveria ter mais de 1800 emojis", dataset.emojis.size > 1800)
        assertEquals(10, dataset.groups.size)
        assertTrue(dataset.emojis.any { it.k.size >= 5 })
    }

    @Test
    fun normalizeRemovesAccentsAndCase() {
        assertEquals("coracao", ModuEmojiIndex.normalize("Coração"))
        assertEquals("dicionario", ModuEmojiIndex.normalize("DICIONÁRIO"))
    }

    @Test
    fun searchPtBrWithoutAccentsFindsHeart() {
        val heart = emojiByEnglish("red heart")
        assertTrue(find("coracao").contains(heart.e))
        assertTrue(find("coração").contains(heart.e))
    }

    @Test
    fun searchPtBrFindsLaughingFace() {
        val joy = emojiByEnglish("face with tears of joy")
        assertTrue(find("risada").contains(joy.e))
        assertTrue(find("chorando").contains(joy.e))
    }

    @Test
    fun searchEnglishFindsFire() {
        val fire = emojiByEnglish("fire")
        assertTrue(find("fire").contains(fire.e))
        assertTrue(find("FIRE").contains(fire.e))
    }

    @Test
    fun searchWithMultipleWordsRequiresAllTokens() {
        val results = ModuEmojiIndex.search(dataset, "rosto sorridente")
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { emoji ->
            ModuEmojiIndex.normalize("${emoji.pt} ${emoji.en} ${emoji.t}").contains("rosto")
        })
    }

    @Test
    fun emptyOrUnknownQueryReturnsNothing() {
        assertTrue(ModuEmojiIndex.search(dataset, "   ").isEmpty())
        assertTrue(ModuEmojiIndex.search(dataset, "zzzzzzzz").isEmpty())
    }

    @Test
    fun groupsAndCharactersResolve() {
        val faces = ModuEmojiIndex.inGroup(dataset, 0)
        assertTrue(faces.isNotEmpty())
        assertTrue(faces.all { it.g == 0 })
        val byChar = ModuEmojiIndex.byCharacter(dataset)
        assertEquals(dataset.emojis.size, byChar.size)
        assertTrue(byChar.containsKey(faces.first().e))
    }

    @Test
    fun skinIndexMapsPreferenceToVariant() {
        assertEquals(0, ModuEmojiIndex.skinIndex(""))
        assertEquals(0, ModuEmojiIndex.skinIndex("🙂"))
        assertEquals(1, ModuEmojiIndex.skinIndex("🏻"))
        assertEquals(3, ModuEmojiIndex.skinIndex("🏽"))
        assertEquals(5, ModuEmojiIndex.skinIndex("🏿"))
    }

    @Test
    fun withSkinAppliesToneOnlyWhenVariantsExist() {
        val wave = dataset.emojis.first { it.k.size >= 5 }
        assertEquals(wave.e, ModuEmojiIndex.withSkin(wave, 0))
        assertEquals(wave.k[1], ModuEmojiIndex.withSkin(wave, 2))
        assertEquals(wave.k[4], ModuEmojiIndex.withSkin(wave, 5))
        val noSkin = dataset.emojis.first { it.k.isEmpty() }
        assertEquals(noSkin.e, ModuEmojiIndex.withSkin(noSkin, 3))
    }

    @Test
    fun recentsMergeKeepsMostRecentFirstWithoutDuplicates() {
        val merged = ModuEmojiRecents.merge(listOf("😂", "🔥"), "😂")
        assertEquals(listOf("😂", "🔥"), merged)
        val added = ModuEmojiRecents.merge(listOf("😂"), "🔥")
        assertEquals(listOf("🔥", "😂"), added)
        assertEquals(ModuEmojiRecents.MAX, ModuEmojiRecents.merge((1..80).map { "e$it" }, "novo").size)
    }

    @Test
    fun recentsRoundTripAndPersistence() {
        val encoded = ModuEmojiIndex.encodeRecents(listOf("😂", "🔥"))
        assertEquals(listOf("😂", "🔥"), ModuEmojiIndex.parseRecents(encoded))
        assertTrue(ModuEmojiIndex.parseRecents("").isEmpty())
        assertTrue(ModuEmojiIndex.parseRecents("não é json").isEmpty())

        ModuEmojiRecents.clear(context)
        assertTrue(ModuEmojiRecents.load(context).isEmpty())
        ModuEmojiRecents.add(context, "🔥")
        ModuEmojiRecents.add(context, "😂")
        assertEquals(listOf("😂", "🔥"), ModuEmojiRecents.load(context))
        ModuEmojiRecents.clear(context)
        assertTrue(ModuEmojiRecents.load(context).isEmpty())
        assertFalse(ModuEmojiRecents.load(context).contains("🔥"))
    }
}
