// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.voice

import android.annotation.SuppressLint
import android.content.Context
import android.os.SystemClock
import android.util.Log
import kotlin.math.max
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder

/**
 * Gravação contínua em 16 kHz mono PCM 16 bits com [AudioRecord], calculando o
 * nível RMS a cada bloco (para o visualizador) e acumulando as amostras
 * normalizadas para o Whisper.
 *
 * Os callbacks chegam na thread de captura: a view deve reencaminhá-los para a
 * thread principal.
 */
class ModuVoiceRecorder(
    private val onLevel: (Float) -> Unit,
    private val onElapsed: (Int) -> Unit,
) {
    @Volatile
    private var running = false
    private var thread: Thread? = null
    private var record: AudioRecord? = null
    private val chunks = ArrayList<FloatArray>()
    private var totalSamples = 0

    val isRecording: Boolean
        get() = running

    val elapsedMillis: Int
        get() = totalSamples * 1000 / ModuSpeech.SAMPLE_RATE

    /** Abre o microfone; retorna `false` se o aparelho não permitir a captura. */
    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (running) return false
        val minBuffer = try {
            AudioRecord.getMinBufferSize(
                ModuSpeech.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "configuração de áudio inválida", e)
            return false
        }
        if (minBuffer <= 0) return false
        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                ModuSpeech.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                max(minBuffer * 2, ModuSpeech.SAMPLE_RATE),
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "sem permissão de gravação", e)
            return false
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "AudioRecord indisponível", e)
            return false
        }
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return false
        }
        chunks.clear()
        totalSamples = 0
        this.record = record
        running = true
        thread = Thread({ capture(record) }, "ModuVoiceRecorder").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
        return true
    }

    private fun capture(record: AudioRecord) {
        val buffer = ShortArray(ModuSpeech.SAMPLE_RATE / 10) // blocos de 100 ms
        var lastTick = 0L
        try {
            record.startRecording()
            while (running) {
                val read = record.read(buffer, 0, buffer.size)
                if (read <= 0) continue
                val floats = ModuSpeech.pcm16ToFloat(buffer, 0, read)
                if (floats.isEmpty()) continue
                synchronized(chunks) {
                    chunks.add(floats)
                    totalSamples += floats.size
                }
                onLevel(ModuSpeech.levelFromRms(ModuSpeech.rms(floats)))
                val now = SystemClock.elapsedRealtime()
                if (now - lastTick >= 200) {
                    lastTick = now
                    onElapsed(totalSamples * 1000 / ModuSpeech.SAMPLE_RATE)
                }
            }
        } catch (e: IllegalStateException) {
            Log.w(TAG, "falha ao ler o microfone", e)
        } finally {
            runCatching { record.stop() }
        }
    }

    /** Para a captura e devolve as amostras acumuladas em [-1.0, 1.0]. */
    fun stopAndCollect(): FloatArray {
        stop()
        synchronized(chunks) {
            val out = FloatArray(totalSamples)
            var offset = 0
            for (chunk in chunks) {
                System.arraycopy(chunk, 0, out, offset, chunk.size)
                offset += chunk.size
            }
            return out
        }
    }

    fun stop() {
        running = false
        runCatching { thread?.join(600) }
        thread = null
        runCatching { record?.release() }
        record = null
        onLevel(0f)
    }

    /** Descarta o áudio gravado. */
    fun cancel() {
        stop()
        synchronized(chunks) {
            chunks.clear()
            totalSamples = 0
        }
    }

    private companion object {
        const val TAG = "ModuVoiceRecorder"
    }
}
