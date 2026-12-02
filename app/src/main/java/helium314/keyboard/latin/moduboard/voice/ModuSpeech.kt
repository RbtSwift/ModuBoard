// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.voice

import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Funções puras do pipeline de voz: conversão PCM, nível RMS e limpeza do texto.
 *
 * Ficam separadas das classes Android para serem testáveis em JVM pura.
 */
object ModuSpeech {
    /** Taxa de amostragem exigida pelo whisper.cpp. */
    const val SAMPLE_RATE = 16000

    /** Converte PCM 16 bits ([-32768, 32767]) para float normalizado em [-1.0, 1.0]. */
    fun pcm16ToFloat(samples: ShortArray, offset: Int = 0, length: Int = samples.size - offset): FloatArray {
        if (length <= 0 || offset < 0 || offset >= samples.size) return FloatArray(0)
        val count = minOf(length, samples.size - offset)
        val out = FloatArray(count)
        for (i in 0 until count) {
            out[i] = (samples[offset + i] / 32768f).coerceIn(-1f, 1f)
        }
        return out
    }

    /** RMS de um bloco normalizado; 0 quando vazio. */
    fun rms(samples: FloatArray): Float {
        if (samples.isEmpty()) return 0f
        var sum = 0.0
        for (sample in samples) sum += sample.toDouble() * sample
        return sqrt(sum / samples.size).toFloat()
    }

    /**
     * Converte o RMS em um nível 0..1 para o visualizador, em escala logarítmica
     * (-60 dBFS .. 0 dBFS), que acompanha melhor a voz humana que o valor linear.
     */
    fun levelFromRms(rms: Float): Float {
        if (rms <= 1e-6f) return 0f
        val db = 20.0 * log10(rms.toDouble())
        return (((db + 60.0) / 60.0).coerceIn(0.0, 1.0)).toFloat()
    }

    /**
     * Remove marcações não faladas (`[MÚSICA]`, `(risos)`, `*suspiro*`), colapsa
     * espaços, descarta lixo de pontuação nas pontas e capitaliza a primeira letra.
     */
    fun cleanTranscript(raw: String): String {
        if (raw.isBlank()) return ""
        var text = raw
            .replace(Regex("\\[[^\\]]*]"), " ")
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("\\*[^*]*\\*"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        text = text.trimStart('-', '–', '—', '…', '.', ',', ';', ':', '!', '?').trim()
        while (text.isNotEmpty() && !text[0].isLetterOrDigit()) text = text.drop(1)
        text = text.trim()
        if (text.isEmpty() || text.none { it.isLetterOrDigit() }) return ""
        return text.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    /**
     * Espaçamento inteligente: só abre espaço quando já existe texto antes do cursor
     * e ele não termina em espaço/quebra de linha.
     */
    fun withSmartSpacing(textBeforeCursor: String?, transcript: String): String {
        val cleaned = cleanTranscript(transcript)
        if (cleaned.isEmpty()) return ""
        val before = textBeforeCursor.orEmpty()
        val needsSpace = before.isNotEmpty() && !before.last().isWhitespace()
        return if (needsSpace) " $cleaned" else cleaned
    }

    /** Formata o tempo decorrido da gravação como `m:ss`. */
    fun formatElapsed(millis: Int): String {
        val totalSeconds = (millis / 1000).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%d:%02d".format(minutes, seconds)
    }
}
