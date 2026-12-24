package br.app.eiclaude

import kotlin.math.sqrt

/**
 * Deixa passar só os trechos com som acima do ruído de fundo, para o reconhecedor (a parte
 * cara) ficar parado no silêncio. Guarda um pouco do áudio anterior para não cortar o "Ei".
 */
class SpeechGate(private val sink: (ShortArray) -> Unit) {
    private val preRoll = ArrayDeque<ShortArray>()
    private var floor = INITIAL_FLOOR
    private var hang = 0

    fun reset() {
        preRoll.clear()
        floor = INITIAL_FLOOR
        hang = 0
    }

    /** Recebe um bloco de 80 ms. */
    fun accept(chunk: ShortArray) {
        val level = rms(chunk)
        val loud = level > maxOf(MIN_LEVEL, floor * RATIO)
        // O piso cai rápido e sobe devagar: fala não vira "ruído", mas um ventilador ligado sim.
        floor = if (level < floor) floor * 0.7 + level * 0.3 else floor * 0.99 + level * 0.01

        if (loud) {
            if (hang == 0) while (preRoll.isNotEmpty()) sink(preRoll.removeFirst())
            hang = HANG_CHUNKS
        }
        if (hang > 0) {
            hang--
            sink(chunk)
        } else {
            preRoll.addLast(chunk)
            if (preRoll.size > PRE_ROLL_CHUNKS) preRoll.removeFirst()
        }
    }

    private fun rms(pcm: ShortArray): Double {
        if (pcm.isEmpty()) return 0.0
        var sum = 0.0
        for (s in pcm) sum += s.toDouble() * s
        return sqrt(sum / pcm.size)
    }

    private companion object {
        const val INITIAL_FLOOR = 100.0
        const val MIN_LEVEL = 60.0
        const val RATIO = 1.8
        const val PRE_ROLL_CHUNKS = 5 // 400 ms
        const val HANG_CHUNKS = 15 // 1,2 s: o reconhecedor precisa do silêncio para fechar a fala
    }
}
