package br.app.eiclaude

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoicePrintTest {
    private fun v(vararg x: Float) = VoicePrint.normalize(x)

    @Test fun `media fica perto das amostras e longe de outra voz`() {
        val mine = VoicePrint.average(listOf(v(1f, 0.1f, 0f), v(1f, -0.1f, 0f)))
        assertEquals(1f, VoicePrint.score(mine, v(1f, 0f, 0f)), 1e-5f)
        assertEquals(0f, VoicePrint.score(mine, v(0f, 0f, 1f)), 1e-5f)
    }

    @Test fun `uma amostra ruim nao derruba o limite`() {
        val good = List(7) { v(1f, 0.05f * it, 0f) }
        assertEquals(0.55f, VoicePrint.suggestThreshold(good + v(0f, 0f, 1f)), 1e-5f)
    }

    @Test fun `limite sugerido fica na faixa do ajuste`() {
        val scattered = List(8) { i -> FloatArray(8) { if (it == i) 1f else 0f } }
        assertTrue(VoicePrint.suggestThreshold(scattered) >= VoicePrint.MIN_THRESHOLD)
    }

    @Test fun `trecho curto demais nao gera quadros`() {
        assertEquals(0, Fbank.compute(ShortArray(399)).size)
        assertEquals(1, Fbank.compute(ShortArray(400)).size)
    }
}
