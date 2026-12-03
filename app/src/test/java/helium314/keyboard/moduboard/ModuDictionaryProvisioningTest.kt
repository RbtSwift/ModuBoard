// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.utils.DictionaryInfoUtils
import helium314.keyboard.latin.utils.prefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class ModuDictionaryProvisioningTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun cacheDir(locale: String) =
        File(DictionaryInfoUtils.getWordListCacheDirectory(context), locale)

    @Test
    fun provisioningExtractsPortugueseMainAndEmojiDictionaries() {
        val prefs = context.prefs()
        prefs.edit().clear().apply()
        cacheDir("pt-BR").deleteRecursively()

        DictionaryInfoUtils.provisionBundledDictionaries(context)

        val ptBr = cacheDir("pt-BR")
        assertTrue("main.dict ausente", File(ptBr, "main.dict").let { it.exists() && it.length() > 0 })
        assertEquals("main.dict", DictionaryInfoUtils.getCachedDictForLocaleAndType(Locale.forLanguageTag("pt-BR"), "main", context)?.name)
        assertEquals("emoji.dict", DictionaryInfoUtils.getCachedDictForLocaleAndType(Locale.forLanguageTag("pt-BR"), "emoji", context)?.name)
        assertTrue(DictionaryInfoUtils.getLocalesWithEmojiDicts(context).isNotEmpty())
        assertEquals(BuildConfig.VERSION_CODE, prefs.getInt("modu_bundled_dicts_version", 0))
    }

    @Test
    fun removedDictionaryIsNotReinstalledOnNextLaunch() {
        val prefs = context.prefs()
        prefs.edit().clear().apply()
        DictionaryInfoUtils.provisionBundledDictionaries(context)
        val main = File(cacheDir("pt-BR"), "main.dict")
        assertTrue(main.exists())
        assertTrue(main.delete())

        // simula a próxima abertura do app na mesma versão
        DictionaryInfoUtils.provisionBundledDictionaries(context)
        assertFalse("dicionário removido não deve voltar", main.exists())
    }

    @Test
    fun newVersionOnlyRestoresMissingDictionaries() {
        val prefs = context.prefs()
        prefs.edit().clear().putInt("modu_bundled_dicts_version", BuildConfig.VERSION_CODE - 1).apply()
        val main = File(cacheDir("pt-BR"), "main.dict")
        main.parentFile?.mkdirs()
        main.writeText("customizado")
        DictionaryInfoUtils.provisionBundledDictionaries(context)
        assertEquals("arquivo existente não é sobrescrito", "customizado", main.readText())
        assertTrue(File(cacheDir("pt-BR"), "emoji.dict").exists())
    }
}
