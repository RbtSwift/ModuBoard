// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.voice

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Um modelo ggml do whisper.cpp oferecido para download sob demanda. */
data class ModuVoiceModel(
    val id: String,
    val title: String,
    val fileName: String,
    val approxMb: Int,
    val hint: String,
)

/**
 * Gerenciador do modelo offline. Nada é embutido no APK: os arquivos vivem em
 * `filesDir/whisper/` e são baixados por HTTPS do repositório oficial do
 * whisper.cpp no Hugging Face, com retomada por `Range` e limpeza do `.part`.
 */
object ModuVoice {
    private const val TAG = "ModuVoice"
    private const val BASE_URL = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/"
    private const val MIN_VALID_BYTES = 1_000_000L

    const val PREF_MODEL = "moduboard_voice_model"
    const val PREF_LANGUAGE = "moduboard_voice_language"
    const val DEFAULT_MODEL = "tiny"
    const val DEFAULT_LANGUAGE = "pt"

    val MODELS = listOf(
        ModuVoiceModel(
            id = "tiny",
            title = "Rápido",
            fileName = "ggml-tiny-q5_1.bin",
            approxMb = 32,
            hint = "Respostas instantâneas, ótimo para ditados curtos",
        ),
        ModuVoiceModel(
            id = "base",
            title = "Equilibrado",
            fileName = "ggml-base-q5_1.bin",
            approxMb = 60,
            hint = "Maior precisão em português",
        ),
    )

    fun directory(context: Context): File =
        File(context.filesDir, "whisper").apply { if (!exists()) mkdirs() }

    fun file(context: Context, model: ModuVoiceModel): File = File(directory(context), model.fileName)

    private fun partFile(context: Context, model: ModuVoiceModel): File =
        File(directory(context), "${model.fileName}.part")

    fun isDownloaded(context: Context, model: ModuVoiceModel): Boolean =
        file(context, model).let { it.isFile && it.length() > MIN_VALID_BYTES }

    fun modelById(id: String): ModuVoiceModel = MODELS.firstOrNull { it.id == id } ?: MODELS.first()

    fun selectedModelId(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(PREF_MODEL, DEFAULT_MODEL)
            ?.takeIf { id -> MODELS.any { it.id == id } } ?: DEFAULT_MODEL

    fun selectedModel(context: Context): ModuVoiceModel = modelById(selectedModelId(context))

    fun setSelectedModel(context: Context, id: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(PREF_MODEL, id).apply()
        ModuWhisperEngine.release()
    }

    fun language(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(PREF_LANGUAGE, DEFAULT_LANGUAGE) ?: DEFAULT_LANGUAGE

    fun setLanguage(context: Context, code: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(PREF_LANGUAGE, code).apply()
    }

    fun urlFor(model: ModuVoiceModel): String = BASE_URL + model.fileName

    /**
     * Baixa (ou retoma) o modelo. O progresso é reportado na thread principal com
     * o percentual (0..100) e os bytes já gravados. Em falha, o `.part` é mantido
     * para que a próxima tentativa retome de onde parou.
     */
    suspend fun download(
        context: Context,
        model: ModuVoiceModel,
        onProgress: suspend (Int, Long) -> Unit = { _, _ -> },
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val target = file(context, model)
            if (target.isFile && target.length() > MIN_VALID_BYTES) return@runCatching target

            val part = partFile(context, model)
            var existing = if (part.isFile) part.length() else 0L
            val connection = (URL(urlFor(model)).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "ModuBoard/0.5")
                if (existing > 0) setRequestProperty("Range", "bytes=$existing-")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    if (part.isFile) part.delete()
                    error("HTTP $code ao baixar ${model.fileName}")
                }
                if (code == HttpURLConnection.HTTP_OK && existing > 0) {
                    // o servidor ignorou o Range: recomeça do zero
                    existing = 0
                    if (part.isFile) part.delete()
                }
                val total = connection.contentLengthLong.let { if (it > 0) it + existing else -1L }
                connection.inputStream.use { input ->
                    FileOutputStream(part, existing > 0).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var written = existing
                        var lastPercent = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            written += read
                            val percent = if (total > 0) ((written * 100) / total).toInt() else -1
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent.coerceIn(0, 100), written)
                            }
                        }
                        output.flush()
                    }
                }
                if (part.length() <= MIN_VALID_BYTES) {
                    part.delete()
                    error("Download incompleto de ${model.fileName}")
                }
                if (target.exists()) target.delete()
                if (!part.renameTo(target)) {
                    part.copyTo(target, overwrite = true)
                    part.delete()
                }
                onProgress(100, target.length())
                target
            } finally {
                connection.disconnect()
            }
        }.onFailure { Log.w(TAG, "falha no download de ${model.fileName}", it) }
    }

    /** Remove o modelo baixado (e qualquer parcial) e libera o contexto em memória. */
    fun delete(context: Context, model: ModuVoiceModel): Boolean {
        val removedModel = runCatching { file(context, model).takeIf { it.exists() }?.delete() ?: false }
            .getOrDefault(false)
        runCatching { partFile(context, model).takeIf { it.exists() }?.delete() }
        ModuWhisperEngine.release()
        return removedModel
    }

    private const val PREFS_NAME = "moduboard_voice"
}
