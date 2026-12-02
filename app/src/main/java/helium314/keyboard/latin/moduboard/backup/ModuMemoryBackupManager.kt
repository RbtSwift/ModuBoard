// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.backup

import android.content.Context
import android.net.Uri
import android.provider.UserDictionary
import android.util.Log
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.DeviceProtectedUtils
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.locale
import helium314.keyboard.latin.utils.prefs
import java.io.File
import java.time.Instant
import java.util.Locale

/**
 * Exporta e restaura a memória de escrita do teclado em arquivos `.modubackup`.
 *
 * Antes de ler os `.dict` o facilitador é fechado (o que faz flush das alterações
 * pendentes em memória para o disco) e, ao final, é recarregado com
 * `resetDictionaries`, então o teclado passa a usar a memória restaurada na hora.
 */
object ModuMemoryBackupManager {
    private const val TAG = "ModuMemoryBackup"
    private const val HISTORY_PREFIX = "UserHistoryDictionary"
    private const val CACHE_DIR = "modubackup"

    data class ExportOptions(
        val history: Boolean = true,
        val userDictionary: Boolean = true,
        val preferences: Boolean = false,
    )

    data class ImportOptions(
        val history: Boolean = true,
        val userDictionary: Boolean = true,
        val preferences: Boolean = false,
    )

    data class Preview(
        val manifest: ModuBackupManifest,
        val historyEntries: Int,
        val personalWords: Int,
        val hasPreferences: Boolean,
    ) {
        /** "3 arquivos de aprendizado histórico · 48 palavras pessoais · Preferências incluídas" */
        val summary: String
            get() {
                val parts = ArrayList<String>()
                if (historyEntries > 0) parts.add("$historyEntries ${if (historyEntries == 1) "arquivo" else "arquivos"} de aprendizado histórico")
                if (personalWords > 0) parts.add("$personalWords ${if (personalWords == 1) "palavra pessoal" else "palavras pessoais"}")
                if (hasPreferences) parts.add("Preferências incluídas")
                if (parts.isEmpty()) parts.add("Backup sem conteúdo restaurável")
                return parts.joinToString(" · ")
            }
    }

    data class ImportSummary(
        val historyFiles: Int = 0,
        val wordsAdded: Int = 0,
        val wordsSkipped: Int = 0,
        val preferencesApplied: Int = 0,
    )

    // ------------------------------------------------------------------ exportação

    /** Serializa a memória em [out]. Deve rodar fora da thread principal. */
    fun export(
        context: Context,
        ime: LatinIME?,
        options: ExportOptions,
        out: java.io.OutputStream,
    ): ModuBackupManifest {
        // flush: fecha os dicionários para que o histórico pendente vá para o disco
        runCatching { ime?.moduDictionaryFacilitator?.closeDictionaries() }
            .onFailure { Log.w(TAG, "não foi possível fechar os dicionários antes do backup", it) }

        val history = if (options.history) collectHistoryFiles(context) else emptyMap()
        val words = if (options.userDictionary) readPersonalDictionary(context) else emptyList()
        val preferences = if (options.preferences) readPreferences(context) else null

        val content = ModuBackupArchive.Content(
            appVersion = BuildConfig.VERSION_NAME,
            createdAtIso = Instant.now().toString(),
            deviceName = android.os.Build.MODEL.orEmpty(),
            history = history,
            userDictionary = words,
            preferences = preferences,
        )
        ModuBackupArchive.write(content, out)
        out.flush()

        // devolve o teclado ao estado normal (recarrega do disco)
        runCatching { ime?.moduReloadDictionaries() }
        return ModuBackupArchive.manifestFor(content)
    }

    /** Cópia do `.modubackup` em `cacheDir/modubackup/` para o compartilhamento rápido. */
    fun exportToCache(context: Context, ime: LatinIME?, options: ExportOptions, fileName: String): File {
        val dir = File(context.cacheDir, CACHE_DIR).apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, fileName)
        file.outputStream().use { export(context, ime, options, it) }
        return file
    }

    /** Sugestão de nome: `ModuBoard_Memoria_AAAA-MM-DD.modubackup`. */
    fun defaultFileName(now: Instant = Instant.now()): String {
        val date = now.atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
        return "ModuBoard_Memoria_$date.modubackup"
    }

    private fun collectHistoryFiles(context: Context): Map<String, ByteArray> {
        val dirs = listOfNotNull(context.filesDir, runCatching { DeviceProtectedUtils.getFilesDir(context) }.getOrNull())
            .distinctBy { it.absolutePath }
        val result = LinkedHashMap<String, ByteArray>()
        dirs.forEach { dir ->
            dir.listFiles()?.forEach { file ->
                if (!file.isFile) return@forEach
                if (!file.name.startsWith(HISTORY_PREFIX)) return@forEach
                if (!file.name.contains(".dict")) return@forEach
                if (result.containsKey(file.name)) return@forEach
                runCatching { result[file.name] = file.readBytes() }
                    .onFailure { Log.w(TAG, "falha ao ler ${file.name}", it) }
            }
        }
        return result
    }

    // -------------------------------------------------------------------- leitura

    fun readPreview(context: Context, uri: Uri): Preview {
        val file = copyToCache(context, uri)
        try {
            val manifest = ModuBackupArchive.readManifest(file)
            val historyEntries = ModuBackupArchive.countHistoryEntries(file)
            val words = runCatching { ModuBackupArchive.readUserDictionary(file) }.getOrDefault(emptyList())
            val hasPreferences = runCatching { ModuBackupArchive.readPreferences(file) }.getOrNull() != null
            return Preview(manifest, historyEntries, words.size, hasPreferences)
        } finally {
            file.delete()
        }
    }

    // -------------------------------------------------------------------- importação

    /** Restaura as camadas selecionadas e recarrega o facilitador. */
    fun import(
        context: Context,
        ime: LatinIME?,
        uri: Uri,
        options: ImportOptions,
    ): ImportSummary {
        val file = copyToCache(context, uri)
        try {
            // valida o manifesto antes de tocar em qualquer arquivo local
            ModuBackupArchive.readManifest(file)
            runCatching { ime?.moduDictionaryFacilitator?.closeDictionaries() }
                .onFailure { Log.w(TAG, "não foi possível fechar os dicionários antes da restauração", it) }

            var historyCount = 0
            if (options.history) {
                val dirs = listOfNotNull(context.filesDir, runCatching { DeviceProtectedUtils.getFilesDir(context) }.getOrNull())
                    .distinctBy { it.absolutePath }
                dirs.forEach { dir ->
                    historyCount = maxOf(historyCount, ModuBackupArchive.extractHistory(file, dir).size)
                }
            }

            var added = 0
            var skipped = 0
            if (options.userDictionary) {
                val existing = readPersonalDictionary(context)
                val existingKeys = existing.map { it.key() }.toSet()
                val incoming = ModuBackupArchive.readUserDictionary(file)
                val merged = ModuBackupArchive.mergeUserDictionary(existing, incoming)
                val toInsert = merged.filter { it.key() !in existingKeys }
                skipped = (incoming.size - toInsert.size).coerceAtLeast(0)
                toInsert.forEach { entry -> if (writePersonalWord(context, entry)) added++ }
            }

            var prefsApplied = 0
            if (options.preferences) {
                val preferences = ModuBackupArchive.readPreferences(file)
                if (preferences != null) prefsApplied = applyPreferences(context, preferences)
            }

            runCatching { ime?.moduReloadDictionaries() }
                .onFailure { Log.w(TAG, "falha ao recarregar os dicionários após importar", it) }

            return ImportSummary(
                historyFiles = historyCount,
                wordsAdded = added,
                wordsSkipped = skipped.coerceAtLeast(0),
                preferencesApplied = prefsApplied,
            )
        } finally {
            file.delete()
        }
    }

    private fun copyToCache(context: Context, uri: Uri): File {
        val dir = File(context.cacheDir, CACHE_DIR).apply { mkdirs() }
        val file = File(dir, "import_${System.currentTimeMillis()}.modubackup")
        val input = context.contentResolver.openInputStream(uri)
            ?: throw ModuBackupArchive.InvalidBackupException("não foi possível abrir o arquivo selecionado")
        input.use { source -> file.outputStream().use { source.copyTo(it) } }
        return file
    }

    // ------------------------------------------------------- dicionário pessoal

    private data class WordKey(val word: String, val shortcut: String?, val locale: String?)

    private fun ModuBackupWord.key() = WordKey(word.trim().lowercase(), shortcut?.trim()?.lowercase(), locale?.trim()?.lowercase())

    fun readPersonalDictionary(context: Context): List<ModuBackupWord> {
        val projection = arrayOf(
            UserDictionary.Words.WORD,
            UserDictionary.Words.SHORTCUT,
            UserDictionary.Words.LOCALE,
            UserDictionary.Words.FREQUENCY,
        )
        val result = ArrayList<ModuBackupWord>()
        runCatching {
            context.contentResolver.query(UserDictionary.Words.CONTENT_URI, projection, null, null, null)?.use { cursor ->
                val wordIndex = cursor.getColumnIndexOrThrow(UserDictionary.Words.WORD)
                val shortcutIndex = cursor.getColumnIndex(UserDictionary.Words.SHORTCUT)
                val localeIndex = cursor.getColumnIndex(UserDictionary.Words.LOCALE)
                val frequencyIndex = cursor.getColumnIndex(UserDictionary.Words.FREQUENCY)
                while (cursor.moveToNext()) {
                    val word = cursor.getString(wordIndex) ?: continue
                    if (word.isBlank()) continue
                    result.add(
                        ModuBackupWord(
                            word = word,
                            shortcut = shortcutIndex.takeIf { it >= 0 }?.let { cursor.getString(it) },
                            locale = localeIndex.takeIf { it >= 0 }?.let { cursor.getString(it) },
                            frequency = frequencyIndex.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 250,
                        )
                    )
                }
            }
        }.onFailure { Log.w(TAG, "falha ao ler o dicionário pessoal", it) }
        return result
    }

    private fun writePersonalWord(context: Context, entry: ModuBackupWord): Boolean = runCatching {
        val locale = entry.locale?.takeIf { it.isNotBlank() }?.let { Locale.forLanguageTag(it) }
        UserDictionary.Words.addWord(
            context,
            entry.word,
            entry.frequency.coerceIn(1, 255),
            entry.shortcut?.takeIf { it.isNotBlank() },
            locale,
        )
        true
    }.onFailure { Log.w(TAG, "falha ao gravar a palavra ${entry.word}", it) }.getOrDefault(false)

    // ---------------------------------------------------------------- preferências

    private fun readPreferences(context: Context): ModuBackupPreferences {
        val values = LinkedHashMap<String, String>()
        runCatching {
            context.prefs().all.forEach { (key, value) ->
                // segredos (API Key de IA etc.) nunca entram no arquivo compartilhado
                if (!ModuBackupArchive.isExportablePreference(key)) return@forEach
                when (value) {
                    is Boolean -> values[key] = "b:$value"
                    is Int -> values[key] = "i:$value"
                    is Long -> values[key] = "l:$value"
                    is Float -> values[key] = "f:$value"
                    is String -> values[key] = "s:$value"
                }
            }
        }
        val locales = runCatching {
            SubtypeSettings.getEnabledSubtypes(false).map { it.locale().toLanguageTag() }.distinct().sorted()
        }.getOrDefault(emptyList())
        return ModuBackupPreferences(
            values = values,
            enabledLocales = locales,
            defaultLocale = runCatching { Settings.getValues()?.mLocale?.toLanguageTag() }.getOrNull(),
        )
    }

    private fun applyPreferences(context: Context, preferences: ModuBackupPreferences): Int {
        val editor = context.prefs().edit()
        var applied = 0
        preferences.values.forEach { (key, encoded) ->
            if (!ModuBackupArchive.isExportablePreference(key)) return@forEach
            val separator = encoded.indexOf(':')
            if (separator <= 0) return@forEach
            val value = encoded.substring(separator + 1)
            when (encoded.substring(0, separator)) {
                "b" -> editor.putBoolean(key, value.toBoolean())
                "i" -> value.toIntOrNull()?.let { editor.putInt(key, it) } ?: return@forEach
                "l" -> value.toLongOrNull()?.let { editor.putLong(key, it) } ?: return@forEach
                "f" -> value.toFloatOrNull()?.let { editor.putFloat(key, it) } ?: return@forEach
                else -> editor.putString(key, value)
            }
            applied++
        }
        editor.apply()
        return applied
    }
}
