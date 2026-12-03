// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.moduboard

import android.content.Context
import android.net.Uri
import helium314.keyboard.latin.utils.prefs
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Backup/restauração no formato .zip do HeliBoard (preferências + arquivos de dicionários,
 * layouts e fontes). É o "caminho de compatibilidade" pedido na Categoria 7, além do
 * .modubackup próprio do ModuBoard.
 */
private const val ZIP_PREFS_FILE_NAME = "preferences.json"

private val zipPatterns = listOf(
    "dicts${File.separator}.*${File.separator}.*",
    "layouts${File.separator}.*",
    "blacklists${File.separator}.*\\.txt",
    "custom_background_image.*",
    "custom_font",
    "custom_emoji_font",
    "clipboard${File.separator}.*",
)

private fun matchesZipPattern(path: String): Boolean =
    zipPatterns.any { path.matches(it.toRegex()) }

/** Exporta um .zip compatível com o HeliBoard. Retorna false em caso de erro. */
fun exportHeliboardZip(context: Context, uri: Uri): Boolean = runCatching {
    val filesDir = context.filesDir ?: return false
    val basePath = filesDir.path + File.separator
    val files = filesDir.walkTopDown()
        .filter { it.isFile }
        .filter { matchesZipPattern(it.path.replace(basePath, "")) }
        .toList()
    context.contentResolver.openOutputStream(uri)?.use { os ->
        ZipOutputStream(os).use { zip ->
            files.forEach { file ->
                zip.putNextEntry(ZipEntry(file.path.replace(basePath, "")))
                FileInputStream(file).buffered().use { it.copyTo(zip, 1024) }
                zip.closeEntry()
            }
            zip.putNextEntry(ZipEntry(ZIP_PREFS_FILE_NAME))
            val prefs: Map<String?, Any?> = context.prefs().all
                .filterKeys { it is String && it != ModuPrefs.AI_KEY }
            zip.write(heliboardPrefsJson(prefs).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
    } != null
}.getOrDefault(false)

/** Restaura um .zip do HeliBoard. Retorna null em sucesso ou uma mensagem amigável. */
fun importHeliboardZip(context: Context, uri: Uri): String? = runCatching {
    val filesDir = context.filesDir ?: return "armazenamento indisponível"
    val base = filesDir.canonicalFile
    var restored = false
    context.contentResolver.openInputStream(uri)?.use { input ->
        ZipInputStream(input).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name == ZIP_PREFS_FILE_NAME) {
                    val restoredPrefs = readHeliboardPrefsJson(String(zip.readBytes()))
                    if (restoredPrefs != null) {
                        val editor = context.prefs().edit()
                        restoredPrefs.forEach { (key, apply) -> apply(editor, key) }
                        editor.apply()
                        restoredPrefs.keys.forEach { applyPrefChange(context, it) }
                        restored = true
                    }
                } else if (matchesZipPattern(name) && !entry.isDirectory) {
                    val target = File(filesDir, name).canonicalFile
                    if (target.path.startsWith(base.path + File.separator)) {
                        target.parentFile?.mkdirs()
                        target.outputStream().use { out -> zip.copyTo(out, 1024) }
                        restored = true
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }
    if (!restored) "arquivo .zip sem dados reconhecíveis" else null
}.getOrElse { "não foi possível ler o .zip (${it.message ?: "arquivo inválido"})" }

/** Exporta apenas os dicionários dinâmicos instalados (files/dicts) como .zip. */
fun exportDynamicDictionaries(context: Context, uri: Uri): Boolean = runCatching {
    val dictDir = File(context.filesDir, "dicts")
    if (!dictDir.exists()) return false
    context.contentResolver.openOutputStream(uri)?.use { os ->
        ZipOutputStream(os).use { zip ->
            dictDir.walkTopDown().filter { it.isFile }.forEach { file ->
                zip.putNextEntry(ZipEntry("dicts/" + file.relativeTo(dictDir).path.replace(File.separatorChar, '/')))
                FileInputStream(file).buffered().use { it.copyTo(zip, 1024) }
                zip.closeEntry()
            }
        }
    } != null
}.getOrDefault(false)

private val zipJson = Json { ignoreUnknownKeys = true }

/** Mesmo layout do HeliBoard: cabeçalho de tipo seguido de um JSON de key → valor. */
private fun heliboardPrefsJson(all: Map<String?, Any?>): String {
    val booleans = all.filter { it.key is String && it.value is Boolean }.mapKeys { it.key as String }.mapValues { it.value as Boolean }
    val ints = all.filter { it.key is String && it.value is Int }.mapKeys { it.key as String }.mapValues { it.value as Int }
    val longs = all.filter { it.key is String && it.value is Long }.mapKeys { it.key as String }.mapValues { it.value as Long }
    val floats = all.filter { it.key is String && it.value is Float }.mapKeys { it.key as String }.mapValues { it.value as Float }
    val strings = all.filter { it.key is String && it.value is String }.mapKeys { it.key as String }.mapValues { it.value as String }
    val sets = all.filter { it.key is String && it.value is Set<*> }
        .mapKeys { it.key as String }
        .mapValues { (_, v) -> (v as Set<*>).filterIsInstance<String>().toSet() }
    return buildString {
        append("boolean settings\n").append(zipJson.encodeToString(booleans))
        append("\nint settings\n").append(zipJson.encodeToString(ints))
        append("\nlong settings\n").append(zipJson.encodeToString(longs))
        append("\nfloat settings\n").append(zipJson.encodeToString(floats))
        append("\nstring settings\n").append(zipJson.encodeToString(strings))
        append("\nstring set settings\n").append(zipJson.encodeToString(sets))
    }
}

/** Devolve escritores tipados para não perder o tipo original de cada preferência. */
private fun readHeliboardPrefsJson(text: String): Map<String, (android.content.SharedPreferences.Editor, String) -> Unit>? {
    val lines = text.split("\n")
    val result = LinkedHashMap<String, (android.content.SharedPreferences.Editor, String) -> Unit>()
    var i = 0
    fun nextJson(): String? = if (i < lines.size) lines[i++] else null
    return try {
        while (i < lines.size) {
            when (lines[i++]) {
                "boolean settings" -> zipJson.decodeFromString<Map<String, Boolean>>(nextJson() ?: return null)
                    .forEach { (k, v) -> result[k] = { e, key -> e.putBoolean(key, v) } }
                "int settings" -> zipJson.decodeFromString<Map<String, Int>>(nextJson() ?: return null)
                    .forEach { (k, v) -> result[k] = { e, key -> e.putInt(key, v) } }
                "long settings" -> zipJson.decodeFromString<Map<String, Long>>(nextJson() ?: return null)
                    .forEach { (k, v) -> result[k] = { e, key -> e.putLong(key, v) } }
                "float settings" -> zipJson.decodeFromString<Map<String, Float>>(nextJson() ?: return null)
                    .forEach { (k, v) -> result[k] = { e, key -> e.putFloat(key, v) } }
                "string settings" -> zipJson.decodeFromString<Map<String, String>>(nextJson() ?: return null)
                    .forEach { (k, v) -> result[k] = { e, key -> e.putString(key, v) } }
                "string set settings" -> zipJson.decodeFromString<Map<String, Set<String>>>(nextJson() ?: return null)
                    .forEach { (k, v) -> result[k] = { e, key -> e.putStringSet(key, v) } }
                "" -> Unit
                else -> return null
            }
        }
        result
    } catch (_: Exception) {
        null
    }
}
