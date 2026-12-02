// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.voice

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Ponte JNI sobre o whisper.cpp (`libmoduwhisper.so`, build CMake/NDK).
 *
 * A biblioteca nativa só é carregada quando a voz é realmente usada, então a
 * abertura normal do teclado não paga nada por ela.
 */
internal object ModuWhisper {
    private const val TAG = "ModuWhisper"
    private var loaded = false

    fun load(): Boolean {
        if (loaded) return true
        return runCatching {
            System.loadLibrary("moduwhisper")
            loaded = true
            true
        }.onFailure { Log.w(TAG, "biblioteca nativa do Whisper indisponível", it) }
            .getOrDefault(false)
    }

    external fun initContext(modelPath: String): Long

    external fun transcribePcm(contextPtr: Long, pcm: FloatArray, language: String, threads: Int): String

    external fun releaseContext(contextPtr: Long)
}

/**
 * Mantém um contexto do Whisper carregado e reutilizável enquanto o teclado está
 * em uso. O carregamento acontece em `Dispatchers.IO` na primeira transcrição e a
 * troca de modelo recarrega o contexto.
 */
object ModuWhisperEngine {
    private val mutex = Mutex()
    private var contextPtr = 0L
    private var loadedPath: String? = null

    val isLoaded: Boolean
        get() = contextPtr != 0L

    suspend fun transcribe(
        modelPath: String,
        pcm: FloatArray,
        language: String,
        threads: Int = defaultThreads(),
    ): Result<String> = mutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                check(ModuWhisper.load()) { "Biblioteca nativa do Whisper indisponível" }
                check(pcm.isNotEmpty()) { "Nenhum áudio capturado" }
                val ctx = ensureContext(modelPath)
                ModuWhisper.transcribePcm(ctx, pcm, language, threads)
            }
        }
    }

    /** Libera o contexto (chamado ao fechar o teclado ou trocar de modelo). */
    fun release() {
        val ptr = contextPtr
        contextPtr = 0L
        loadedPath = null
        if (ptr != 0L) runCatching { ModuWhisper.releaseContext(ptr) }
    }

    private fun ensureContext(modelPath: String): Long {
        if (contextPtr != 0L && loadedPath == modelPath) return contextPtr
        release()
        val ptr = ModuWhisper.initContext(modelPath)
        check(ptr != 0L) { "Não foi possível carregar o modelo" }
        contextPtr = ptr
        loadedPath = modelPath
        return ptr
    }

    private fun defaultThreads(): Int =
        (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 6)
}
