// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.latin.utils.prefs
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ModuThemeBackupTest {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun themeFileRoundTripAndValidation() {
        val file = ModuThemeFile(
            name = "Meu Tema",
            colors = listOf(
                ModuThemeColor("MAIN_BACKGROUND", 0xFF101010.toInt()),
                ModuThemeColor("KEY_BACKGROUND", 0xFF202020.toInt()),
            ),
        )
        val text = json.encodeToString(ModuThemeFile.serializer(), file)
        val parsed = json.decodeFromString(ModuThemeFile.serializer(), text)
        assertEquals("modutheme", parsed.format)
        assertEquals(MODU_THEME_VERSION, parsed.version)
        assertEquals("Meu Tema", parsed.name)
        assertEquals(2, parsed.colors.size)
        assertNull(validateThemeFile(parsed))

        assertNotNull(validateThemeFile(null))
        assertNotNull(validateThemeFile(parsed.copy(format = "outro")))
        assertNotNull(validateThemeFile(parsed.copy(version = 3)))
        assertNotNull(validateThemeFile(parsed.copy(name = " ")))
        assertNotNull(validateThemeFile(parsed.copy(colors = emptyList())))
        assertNotNull(validateThemeFile(parsed.copy(colors = listOf(ModuThemeColor("COR_INEXISTENTE", 0)))))
    }

    @Test
    fun backupKeepsTypesAndRestores() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val prefs = context.prefs()
        prefs.edit().clear()
            .putBoolean("modu_module_ai_assistant", true)
            .putInt("modu_int_teste", 7)
            .putLong("modu_long_teste", 9L)
            .putFloat("modu_float_teste", 1.5f)
            .putString("modu_string_teste", "abc")
            .putStringSet("modu_set_teste", setOf("a", "b"))
            .apply()

        val backup = buildBackup(prefs)
        val text = json.encodeToString(ModuBackupFile.serializer(), backup)
        val parsed = json.decodeFromString(ModuBackupFile.serializer(), text)
        assertEquals("modubackup", parsed.format)
        assertEquals(2, parsed.version)
        assertNull(validateBackup(parsed))
        assertEquals("bool", parsed.entries["modu_module_ai_assistant"]?.type)
        assertEquals("int", parsed.entries["modu_int_teste"]?.type)
        assertEquals("long", parsed.entries["modu_long_teste"]?.type)
        assertEquals("float", parsed.entries["modu_float_teste"]?.type)
        assertEquals("string", parsed.entries["modu_string_teste"]?.type)
        assertEquals("stringset", parsed.entries["modu_set_teste"]?.type)
        assertFalse(parsed.entries.containsKey(ModuPrefs.LAST_BACKUP))

        prefs.edit().clear().apply()
        restoreBackup(context, parsed)
        assertTrue(prefs.getBoolean("modu_module_ai_assistant", false))
        assertEquals(7, prefs.getInt("modu_int_teste", 0))
        assertEquals(9L, prefs.getLong("modu_long_teste", 0L))
        assertEquals(1.5f, prefs.getFloat("modu_float_teste", 0f), 0.0001f)
        assertEquals("abc", prefs.getString("modu_string_teste", null))
        assertEquals(setOf("a", "b"), prefs.getStringSet("modu_set_teste", emptySet()))

        assertNotNull(validateBackup(null))
        assertNotNull(validateBackup(parsed.copy(format = "outro")))
        assertNotNull(validateBackup(parsed.copy(entries = emptyMap())))
    }

    @Test
    fun backupV2PreviewCountsSkipSecretsAndRestoresSelectively() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val prefs = context.prefs()
        val theme = ModuThemeFile(name = "Meu tema", colors = listOf(ModuThemeColor("MAIN_BACKGROUND", 0xFF112233.toInt())))
        prefs.edit().clear()
            .putString(ModuPrefs.AI_KEY, "segredo-nao-deve-vazar")
            .putString(ModuPrefs.LAST_BACKUP, "2026-01-01")
            .putBoolean("modu_module_ai_assistant", true)
            .putString("modu_int_teste", "12")
            .apply()
        writeThemeStore(prefs, ModuThemeStore(listOf(theme)))

        val backup = buildBackup(context, prefs)
        val jsonText = json.encodeToString(ModuBackupFile.serializer(), backup)
        assertFalse("API key não pode ir para o backup", jsonText.contains("segredo-nao-deve-vazar"))
        assertFalse(backup.entries.containsKey(ModuPrefs.AI_KEY))
        assertFalse(backup.entries.containsKey(ModuPrefs.LAST_BACKUP))
        assertEquals(1, backup.themes.size)
        assertEquals("modubackup", backup.format)
        assertEquals(2, backup.version)
        assertNull(validateBackup(backup))

        // prévia: contagens reais do arquivo
        val preview = json.decodeFromString(ModuBackupFile.serializer(), jsonText)
        assertTrue(preview.entries.isNotEmpty())
        assertEquals(1, preview.themes.size)

        // restauração seletiva: só preferências, tema salvo permanece intacto
        prefs.edit().clear().putString("modu_int_teste", "0").apply()
        writeThemeStore(prefs, ModuThemeStore(listOf(theme.copy(name = "Tema atual"))))
        restoreBackup(context, preview, restorePrefs = true, restoreThemes = false, restorePersonal = false)
        assertEquals("12", prefs.getString("modu_int_teste", null))
        assertEquals(listOf("Tema atual"), readThemeStore(prefs).themes.map { it.name })

        // restauração de temas quando marcada
        restoreBackup(context, preview, restorePrefs = false, restoreThemes = true, restorePersonal = false)
        assertEquals(listOf("Meu tema"), readThemeStore(prefs).themes.map { it.name })
    }

    @Test
    fun corruptAndLegacyBackupsAreHandled() {
        val broken = runCatching { json.decodeFromString(ModuBackupFile.serializer(), "{ nao é json }") }.getOrNull()
        assertNull(broken)
        assertNotNull("mensagem amigável para arquivo inválido", validateBackup(broken))

        val v1 = ModuBackupFile(
            version = 1,
            createdAt = "2025-01-01",
            entries = mapOf("modu_module_ai_assistant" to ModuBackupEntry("bool", "true")),
            themes = emptyList(),
            personalWords = emptyList(),
        )
        assertNull("v1 deve continuar válido", validateBackup(v1))
        val context: Context = ApplicationProvider.getApplicationContext()
        restoreBackup(context, v1, restorePrefs = true, restoreThemes = false, restorePersonal = false)
        assertTrue(context.prefs().getBoolean("modu_module_ai_assistant", false))
        assertNotNull(validateBackup(v1.copy(version = 9)))
    }
}
