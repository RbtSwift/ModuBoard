// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.moduboard.voice

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class ModuSpeechTest {

    @Test
    fun pcm16ToFloat_mapeiaFaixaCompleta() {
        val pcm = shortArrayOf(0, 16384, -16384, Short.MAX_VALUE, Short.MIN_VALUE)
        val floats = ModuSpeech.pcm16ToFloat(pcm)

        assertEquals(pcm.size, floats.size)
        assertEquals(0f, floats[0], 0.0001f)
        assertEquals(0.5f, floats[1], 0.001f)
        assertEquals(-0.5f, floats[2], 0.001f)
        assertTrue(floats[3] > 0.99f)
        assertEquals(-1f, floats[4], 0.0001f)
        floats.forEach { assertTrue(it in -1f..1f) }
    }

    @Test
    fun pcm16ToFloat_respeitaOffsetELength() {
        val pcm = shortArrayOf(100, 200, 300, 400)
        val floats = ModuSpeech.pcm16ToFloat(pcm, offset = 1, length = 2)

        assertEquals(2, floats.size)
        assertEquals(200 / 32768f, floats[0], 0.0001f)
        assertEquals(300 / 32768f, floats[1], 0.0001f)
        assertEquals(0, ModuSpeech.pcm16ToFloat(pcm, offset = 4, length = 4).size)
        assertEquals(0, ModuSpeech.pcm16ToFloat(pcm, offset = 0, length = 0).size)
    }

    @Test
    fun rms_calculaValorQuadraticoMedio() {
        assertEquals(0f, ModuSpeech.rms(FloatArray(0)), 0f)
        assertEquals(0f, ModuSpeech.rms(floatArrayOf(0f, 0f, 0f)), 0f)
        assertEquals(0.5f, ModuSpeech.rms(floatArrayOf(0.5f, -0.5f, 0.5f, -0.5f)), 0.0001f)
        val full = ModuSpeech.rms(floatArrayOf(1f, -1f))
        assertEquals(1f, full, 0.0001f)
    }

    @Test
    fun levelFromRms_ficaEntreZeroEUm() {
        assertEquals(0f, ModuSpeech.levelFromRms(0f), 0f)
        val quiet = ModuSpeech.levelFromRms(0.001f)
        val loud = ModuSpeech.levelFromRms(0.5f)
        assertTrue(quiet in 0f..1f)
        assertTrue(loud in 0f..1f)
        assertTrue(loud > quiet)
        assertEquals(1f, ModuSpeech.levelFromRms(1f), 0.0001f)
    }

    @Test
    fun cleanTranscript_removeMarcacoesNaoFaladas() {
        assertEquals("Olá mundo", ModuSpeech.cleanTranscript("  olá   mundo  "))
        assertEquals("Bom dia", ModuSpeech.cleanTranscript("[MÚSICA] bom dia (risos) *suspiro*"))
        assertEquals("Tudo certo", ModuSpeech.cleanTranscript("- tudo certo"))
        assertEquals("Vamos lá!", ModuSpeech.cleanTranscript("... vamos lá!"))
        assertEquals("", ModuSpeech.cleanTranscript("   "))
        assertEquals("", ModuSpeech.cleanTranscript("[MÚSICA]"))
        assertEquals("", ModuSpeech.cleanTranscript("?!..."))
    }

    @Test
    fun withSmartSpacing_soAbreEspacoQuandoPrecisa() {
        assertEquals("Olá", ModuSpeech.withSmartSpacing(null, "olá"))
        assertEquals("Olá", ModuSpeech.withSmartSpacing("", "olá"))
        assertEquals(" Olá", ModuSpeech.withSmartSpacing("texto", "olá"))
        assertEquals("Olá", ModuSpeech.withSmartSpacing("texto ", "olá"))
        assertEquals("Olá", ModuSpeech.withSmartSpacing("texto\n", "olá"))
        assertEquals("", ModuSpeech.withSmartSpacing("texto", "[MÚSICA]"))
    }

    @Test
    fun formatElapsed_usaMinutosESegundos() {
        assertEquals("0:00", ModuSpeech.formatElapsed(0))
        assertEquals("0:04", ModuSpeech.formatElapsed(4_400))
        assertEquals("1:05", ModuSpeech.formatElapsed(65_000))
        assertEquals("0:00", ModuSpeech.formatElapsed(-500))
    }
}
