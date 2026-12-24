package br.app.eiclaude

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechGateTest {
    private var passed = 0
    private val gate = SpeechGate { passed++ }
    private fun feed(amplitude: Int, chunks: Int) = repeat(chunks) {
        gate.accept(ShortArray(1_280) { i -> (if (i % 2 == 0) amplitude else -amplitude).toShort() })
    }

    @Test fun `silencio nao chega ao reconhecedor`() {
        feed(20, 500)
        assertEquals(0, passed)
    }

    @Test fun `fala passa com o trecho anterior e o silencio final`() {
        feed(20, 50)
        feed(3_000, 10)
        feed(20, 50)
        assertEquals(5 + 10 + 14, passed)
    }

    @Test fun `ruido constante deixa de contar como fala`() {
        feed(400, 1_000)
        passed = 0
        feed(400, 100)
        assertEquals(0, passed)
        feed(3_000, 1)
        assertTrue(passed > 0)
    }
}
