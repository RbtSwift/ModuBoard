// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.backup

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ModuMemoryBackupTest {

    @get:Rule
    val temp = TemporaryFolder()

    private fun sampleContent(
        history: Map<String, ByteArray> = mapOf(
            "UserHistoryDictionary.pt-BR.dict" to byteArrayOf(1, 2, 3, 4),
            "UserHistoryDictionary.en-US.dict" to byteArrayOf(5, 6, 7),
        ),
        words: List<ModuBackupWord> = listOf(
            ModuBackupWord("ModuBoard", "mb", "pt-BR", 200),
            ModuBackupWord("Whisper", null, "pt-BR", 180),
        ),
        preferences: ModuBackupPreferences? = ModuBackupPreferences(
            values = mapOf("moduboard_module_calc" to "b:true"),
            enabledLocales = listOf("pt-BR"),
            defaultLocale = "pt-BR",
        ),
    ) = ModuBackupArchive.Content(
        appVersion = "0.6.0-phase6",
        createdAtIso = "2026-12-02T10:00:00Z",
        deviceName = "Pixel de teste",
        history = history,
        userDictionary = words,
        preferences = preferences,
    )

    private fun writeArchive(content: ModuBackupArchive.Content): File {
        val file = File(temp.root, "backup.modubackup")
        file.outputStream().use { ModuBackupArchive.write(content, it) }
        return file
    }

    @Test
    fun geraArquivoZipComManifestoEConteudo() {
        val content = sampleContent()
        val file = writeArchive(content)

        assertTrue(file.length() > 0)
        ZipFile(file).use { zip ->
            assertNotNull(zip.getEntry(ModuBackupArchive.MANIFEST_ENTRY))
            assertNotNull(zip.getEntry("history_dicts/UserHistoryDictionary.pt-BR.dict"))
            assertNotNull(zip.getEntry("history_dicts/UserHistoryDictionary.en-US.dict"))
            assertNotNull(zip.getEntry(ModuBackupArchive.USER_DICTIONARY_ENTRY))
            assertNotNull(zip.getEntry(ModuBackupArchive.PREFERENCES_ENTRY))
        }
    }

    @Test
    fun manifestoDescreveOMeuConteudo() {
        val file = writeArchive(sampleContent())
        val manifest = ModuBackupArchive.readManifest(file)

        assertEquals(ModuBackupArchive.FORMAT_VERSION, manifest.formatVersion)
        assertEquals("0.6.0-phase6", manifest.appVersion)
        assertEquals("Pixel de teste", manifest.deviceName)
        assertEquals("2026-12-02T10:00:00Z", manifest.createdAtIso)
        assertEquals(2, manifest.personalWordCount)
        assertEquals(2, manifest.historyFileCount)
        assertTrue(manifest.includesHistory)
        assertTrue(manifest.includesUserDictionary)
        assertTrue(manifest.includesPreferences)
        assertEquals(
            listOf("UserHistoryDictionary.en-US.dict", "UserHistoryDictionary.pt-BR.dict"),
            manifest.historyFiles,
        )
    }

    @Test
    fun leDicionarioPessoalEPreferencias() {
        val file = writeArchive(sampleContent())
        val words = ModuBackupArchive.readUserDictionary(file)
        val prefs = ModuBackupArchive.readPreferences(file)

        assertEquals(2, words.size)
        assertEquals("ModuBoard", words[0].word)
        assertEquals("mb", words[0].shortcut)
        assertEquals("pt-BR", words[0].locale)
        assertEquals(200, words[0].frequency)
        assertEquals(setOf("moduboard_module_calc"), prefs?.values?.keys)
        assertEquals(listOf("pt-BR"), prefs?.enabledLocales)
    }

    @Test
    fun restauraArquivosDeHistorico() {
        val file = writeArchive(sampleContent())
        val target = temp.newFolder("restore")

        val restored = ModuBackupArchive.extractHistory(file, target)

        assertEquals(2, restored.size)
        assertEquals(4, File(target, "UserHistoryDictionary.pt-BR.dict").readBytes().size)
        assertEquals(3, File(target, "UserHistoryDictionary.en-US.dict").readBytes().size)
    }

    @Test
    fun rejeitaManifestoAusente() {
        val file = File(temp.root, "invalido.modubackup")
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("outra_coisa.txt"))
            zip.write("nada aqui".toByteArray())
            zip.closeEntry()
        }

        assertFailsWith<ModuBackupArchive.InvalidBackupException> {
            ModuBackupArchive.readManifest(file)
        }
    }

    @Test
    fun rejeitaJsonMalformado() {
        val file = File(temp.root, "corrompido.modubackup")
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry(ModuBackupArchive.MANIFEST_ENTRY))
            zip.write("{ isto não é json".toByteArray())
            zip.closeEntry()
        }

        assertFailsWith<ModuBackupArchive.InvalidBackupException> {
            ModuBackupArchive.readManifest(file)
        }
    }

    @Test
    fun rejeitaVersaoDeFormatoDesconhecida() {
        val file = File(temp.root, "futuro.modubackup")
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry(ModuBackupArchive.MANIFEST_ENTRY))
            zip.write("""{"formatVersion": 99, "appVersion": "9.9"}""".toByteArray())
            zip.closeEntry()
        }

        assertFailsWith<ModuBackupArchive.InvalidBackupException> {
            ModuBackupArchive.readManifest(file)
        }
    }

    @Test
    fun protegeContraZipSlip() {
        val file = File(temp.root, "zipslip.modubackup")
        file.outputStream().use { out ->
            ZipOutputStream(out).use { zip ->
                zip.putNextEntry(ZipEntry(ModuBackupArchive.MANIFEST_ENTRY))
                val manifestJson = "{\"formatVersion\":1,\"appVersion\":\"x\"," +
                    "\"createdAtIso\":\"2026-12-02T10:00:00Z\",\"deviceName\":\"x\"," +
                    "\"personalWordCount\":0,\"historyFileCount\":1}"
                zip.write(manifestJson.toByteArray())
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("history_dicts/../../fora.dict"))
                zip.write(byteArrayOf(9))
                zip.closeEntry()
            }
        }
        val target = temp.newFolder("zipslip_target")

        assertFailsWith<ModuBackupArchive.InvalidBackupException> {
            ModuBackupArchive.extractHistory(file, target)
        }
        assertTrue(target.listFiles().isNullOrEmpty())
        assertTrue(!File(temp.root, "fora.dict").exists())
    }

    @Test
    fun nomesInsegurosSaoRejeitados() {
        assertNull(ModuBackupArchive.safeFileName("../evil.dict"))
        assertNull(ModuBackupArchive.safeFileName("/absoluto.dict"))
        assertNull(ModuBackupArchive.safeFileName("sub/pasta.dict"))
        assertNull(ModuBackupArchive.safeFileName("C:arquivo.dict"))
        assertNull(ModuBackupArchive.safeFileName(""))
        assertEquals("ok.dict", ModuBackupArchive.safeFileName("ok.dict"))
    }

    @Test
    fun mesclaSemDuplicatasPreservandoOExistente() {
        val existing = listOf(
            ModuBackupWord("ModuBoard", "mb", "pt-BR", 255),
            ModuBackupWord("Casa", null, "pt-BR", 120),
        )
        val incoming = listOf(
            ModuBackupWord("moduboard", "MB", "pt-br", 100), // duplicata (case-insensitive)
            ModuBackupWord("Whisper", null, "pt-BR", 180),   // nova
            ModuBackupWord("Whisper", null, "pt-BR", 190),   // duplicata dentro do próprio backup
            ModuBackupWord("casa", null, null, 50),          // mesma palavra, locale diferente: entra
            ModuBackupWord("   ", null, "pt-BR", 10),        // vazia: ignorada
        )

        val merged = ModuBackupArchive.mergeUserDictionary(existing, incoming)

        assertEquals(4, merged.size)
        val board = merged.first { it.word.equals("ModuBoard", true) || it.word.equals("moduboard", true) }
        assertEquals(255, board.frequency) // existente vence
        assertEquals("mb", board.shortcut)
        assertEquals(1, merged.count { it.word.equals("Whisper", true) })
        assertEquals(2, merged.count { it.word.equals("casa", true) })
        assertTrue(merged.none { it.word.isBlank() })
    }

    @Test
    fun resumoDaPrevisaoDescreveOConteudo() {
        val preview = ModuMemoryBackupManager.Preview(
            manifest = ModuBackupManifest(historyFileCount = 3, personalWordCount = 48, includesPreferences = true),
            historyEntries = 3,
            personalWords = 48,
            hasPreferences = true,
        )

        assertEquals(
            "3 arquivos de aprendizado histórico · 48 palavras pessoais · Preferências incluídas",
            preview.summary,
        )
    }
}
