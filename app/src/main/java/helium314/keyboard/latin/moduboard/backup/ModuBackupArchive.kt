// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.backup

import java.io.BufferedOutputStream
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Metadados gravados em `manifest.json` dentro do `.modubackup`. */
@Serializable
data class ModuBackupManifest(
    val formatVersion: Int = ModuBackupArchive.FORMAT_VERSION,
    val appVersion: String = "",
    val createdAtIso: String = "",
    val deviceName: String = "",
    val personalWordCount: Int = 0,
    val historyFileCount: Int = 0,
    val includesHistory: Boolean = false,
    val includesUserDictionary: Boolean = false,
    val includesPreferences: Boolean = false,
    /** Nomes originais dos arquivos de histórico incluídos (sem pastas). */
    val historyFiles: List<String> = emptyList(),
)

/** Uma entrada do dicionário pessoal (palavra, atalho, locale e frequência). */
@Serializable
data class ModuBackupWord(
    val word: String,
    val shortcut: String? = null,
    val locale: String? = null,
    val frequency: Int = 250,
)

/** Preferências do ModuBoard + idiomas ativos, sem chaves temporárias. */
@Serializable
data class ModuBackupPreferences(
    val values: Map<String, String> = emptyMap(),
    val enabledLocales: List<String> = emptyList(),
    val defaultLocale: String? = null,
)

/**
 * Formato `.modubackup`: um ZIP comum (abre no seletor de arquivos do Android)
 * com `manifest.json`, `history_dicts/`, `user_dictionary.json` e
 * `preferences.json`. Toda a lógica de ZIP/JSON vive aqui, sem Android, para
 * poder ser testada em JVM e para garantir validação e proteção contra Zip Slip.
 */
object ModuBackupArchive {
    const val FORMAT_VERSION = 1
    const val MANIFEST_ENTRY = "manifest.json"
    const val HISTORY_PREFIX = "history_dicts/"
    const val USER_DICTIONARY_ENTRY = "user_dictionary.json"
    const val PREFERENCES_ENTRY = "preferences.json"

    class InvalidBackupException(message: String) : Exception(message)

    /** Marcadores de preferências que guardam segredos e nunca saem no backup. */
    private val SENSITIVE_PREF_MARKERS = listOf("api_key", "apikey", "secret", "token", "password")

    /**
     * Só preferências do ModuBoard e nenhum segredo. Assim a API Key do Assistente de
     * IA (e qualquer token futuro) fica de fora do `.modubackup` compartilhado.
     */
    fun isExportablePreference(key: String): Boolean {
        if (!key.startsWith("moduboard_")) return false
        val lower = key.lowercase()
        return SENSITIVE_PREF_MARKERS.none { lower.contains(it) }
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Conteúdo pronto para virar arquivo. */
    data class Content(
        val appVersion: String,
        val createdAtIso: String,
        val deviceName: String,
        val history: Map<String, ByteArray> = emptyMap(),
        val userDictionary: List<ModuBackupWord> = emptyList(),
        val preferences: ModuBackupPreferences? = null,
    )

    fun manifestFor(content: Content): ModuBackupManifest = ModuBackupManifest(
        formatVersion = FORMAT_VERSION,
        appVersion = content.appVersion,
        createdAtIso = content.createdAtIso,
        deviceName = content.deviceName,
        personalWordCount = content.userDictionary.size,
        historyFileCount = content.history.size,
        includesHistory = content.history.isNotEmpty(),
        includesUserDictionary = content.userDictionary.isNotEmpty(),
        includesPreferences = content.preferences != null,
        historyFiles = content.history.keys.map { File(it).name }.sorted(),
    )

    /** Escreve o ZIP completo (manifesto primeiro). */
    fun write(content: Content, out: OutputStream) {
        ZipOutputStream(BufferedOutputStream(out)).use { zip ->
            fun put(name: String, bytes: ByteArray) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
            put(MANIFEST_ENTRY, json.encodeToString(manifestFor(content)).toByteArray(Charsets.UTF_8))
            content.history
                .mapKeys { (name, _) -> safeFileName(File(name).name) ?: error("nome de histórico inválido: $name") }
                .toSortedMap()
                .forEach { (name, bytes) -> put(HISTORY_PREFIX + name, bytes) }
            if (content.userDictionary.isNotEmpty()) {
                put(USER_DICTIONARY_ENTRY, json.encodeToString(content.userDictionary).toByteArray(Charsets.UTF_8))
            }
            content.preferences?.let {
                put(PREFERENCES_ENTRY, json.encodeToString(it).toByteArray(Charsets.UTF_8))
            }
        }
    }

    /** Lê e valida só o manifesto (usado na pré-visualização). */
    fun readManifest(file: File): ModuBackupManifest = ZipFile(file).use { zip ->
        val entry = zip.getEntry(MANIFEST_ENTRY)
            ?: throw InvalidBackupException("manifest.json ausente — o arquivo não é um .modubackup")
        val text = zip.getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8) }
        val manifest = try {
            json.decodeFromString<ModuBackupManifest>(text)
        } catch (e: Exception) {
            throw InvalidBackupException("manifest.json inválido ou corrompido")
        }
        if (manifest.formatVersion != FORMAT_VERSION) {
            throw InvalidBackupException("formato ${manifest.formatVersion} não suportado (esperado $FORMAT_VERSION)")
        }
        manifest
    }

    fun readUserDictionary(file: File): List<ModuBackupWord> = ZipFile(file).use { zip ->
        val entry = zip.getEntry(USER_DICTIONARY_ENTRY) ?: return emptyList()
        val text = zip.getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8) }
        try {
            json.decodeFromString<List<ModuBackupWord>>(text)
        } catch (e: Exception) {
            throw InvalidBackupException("user_dictionary.json inválido")
        }
    }

    fun readPreferences(file: File): ModuBackupPreferences? = ZipFile(file).use { zip ->
        val entry = zip.getEntry(PREFERENCES_ENTRY) ?: return null
        val text = zip.getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8) }
        try {
            json.decodeFromString<ModuBackupPreferences>(text)
        } catch (e: Exception) {
            throw InvalidBackupException("preferences.json inválido")
        }
    }

    fun countHistoryEntries(file: File): Int = ZipFile(file).use { zip ->
        zip.entries().asSequence().count { it.name.startsWith(HISTORY_PREFIX) && !it.isDirectory }
    }

    /** Lê os arquivos de histórico para a memória (testes e pré-visualização). */
    fun readHistory(file: File): Map<String, ByteArray> = ZipFile(file).use { zip ->
        val result = LinkedHashMap<String, ByteArray>()
        zip.entries().asSequence().forEach { entry ->
            if (entry.isDirectory || !entry.name.startsWith(HISTORY_PREFIX)) return@forEach
            val name = safeFileName(entry.name.removePrefix(HISTORY_PREFIX))
                ?: throw InvalidBackupException("entrada insegura no backup: ${entry.name}")
            result[name] = zip.getInputStream(entry).use { it.readBytes() }
        }
        result
    }

    /**
     * Restaura os arquivos de histórico em [targetDir]. Entradas com caminhos
     * absolutos, `..`, barras invertidas ou subpastas são rejeitadas (Zip Slip),
     * e todo destino é conferido pelo caminho canônico antes da escrita.
     */
    fun extractHistory(file: File, targetDir: File): List<File> {
        val restored = ArrayList<File>()
        ZipFile(file).use { zip ->
            zip.entries().asSequence().forEach { entry ->
                if (entry.isDirectory || !entry.name.startsWith(HISTORY_PREFIX)) return@forEach
                val relative = entry.name.removePrefix(HISTORY_PREFIX)
                if (relative.contains('/') || relative.contains('\\')) {
                    throw InvalidBackupException("entrada insegura no backup: ${entry.name}")
                }
                val name = safeFileName(relative)
                    ?: throw InvalidBackupException("entrada insegura no backup: ${entry.name}")
                val target = File(targetDir, name)
                val canonicalTarget = target.canonicalFile
                if (!canonicalTarget.toPath().startsWith(targetDir.canonicalFile.toPath())) {
                    throw InvalidBackupException("entrada fora do diretório de destino: ${entry.name}")
                }
                if (!targetDir.exists() && !targetDir.mkdirs()) error("não foi possível criar ${targetDir.path}")
                zip.getInputStream(entry).use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                restored.add(target)
            }
        }
        return restored
    }

    /** Nome de arquivo seguro ou `null` se houver tentativa de escapar da pasta. */
    fun safeFileName(name: String): String? {
        if (name.isBlank()) return null
        if (name.startsWith("/") || name.startsWith("\\")) return null
        if (name.contains("..") || name.contains('/') || name.contains('\\') || name.contains(':')) return null
        return name
    }

    /**
     * Mescla o dicionário pessoal sem duplicatas: a chave é
     * `palavra|atalho|locale` (palavra e atalho sem diferenciar maiúsculas), e as
     * entradas já existentes sempre vencem, preservando a frequência local.
     */
    fun mergeUserDictionary(
        existing: List<ModuBackupWord>,
        incoming: List<ModuBackupWord>,
    ): List<ModuBackupWord> {
        fun key(entry: ModuBackupWord) = buildString {
            append(entry.word.trim().lowercase())
            append('|')
            append(entry.shortcut?.trim()?.lowercase().orEmpty())
            append('|')
            append(entry.locale?.trim()?.lowercase().orEmpty())
        }
        val merged = LinkedHashMap<String, ModuBackupWord>()
        existing.filter { it.word.isNotBlank() }.forEach { merged[key(it)] = it }
        incoming.filter { it.word.isNotBlank() }.forEach { entry ->
            val k = key(entry)
            if (!merged.containsKey(k)) merged[k] = entry
        }
        return merged.values.toList()
    }
}
