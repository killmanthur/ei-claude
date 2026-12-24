package br.app.eiclaude

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin

/**
 * Energias mel em log, iguais às do Kaldi (80 faixas, janela Hamming de 25 ms, passo de 10 ms),
 * que é o formato em que o modelo de voz foi treinado. A média de cada faixa é removida.
 */
object Fbank {
    const val BINS = 80
    private const val FRAME = 400
    private const val SHIFT = 160
    private const val FFT = 512
    private const val RATE = 16_000.0

    private val window = DoubleArray(FRAME) { 0.54 - 0.46 * cos(2 * PI * it / (FRAME - 1)) }

    /** Pesos triangulares de cada faixa sobre os pontos da FFT. */
    private val filters: Array<DoubleArray> = run {
        fun mel(hz: Double) = 1127.0 * ln(1 + hz / 700)
        val low = mel(20.0)
        val step = (mel(RATE / 2) - low) / (BINS + 1)
        Array(BINS) { bin ->
            val left = low + bin * step
            DoubleArray(FFT / 2) { i ->
                val m = mel(i * RATE / FFT)
                max(0.0, minOf((m - left) / step, (left + 2 * step - m) / step))
            }
        }
    }

    fun compute(pcm: ShortArray): Array<FloatArray> {
        if (pcm.size < FRAME) return emptyArray()
        val out = Array(1 + (pcm.size - FRAME) / SHIFT) { frame(pcm, it * SHIFT) }
        for (bin in 0 until BINS) {
            val mean = out.sumOf { it[bin].toDouble() } / out.size
            for (row in out) row[bin] = (row[bin] - mean).toFloat()
        }
        return out
    }

    private fun frame(pcm: ShortArray, offset: Int): FloatArray {
        val x = DoubleArray(FRAME) { pcm[offset + it].toDouble() }
        val dc = x.average()
        for (i in x.indices) x[i] -= dc
        for (i in FRAME - 1 downTo 1) x[i] -= 0.97 * x[i - 1]
        x[0] -= 0.97 * x[0]
        val re = DoubleArray(FFT) { if (it < FRAME) x[it] * window[it] else 0.0 }
        val im = DoubleArray(FFT)
        fft(re, im)
        val power = DoubleArray(FFT / 2) { re[it] * re[it] + im[it] * im[it] }
        return FloatArray(BINS) { bin ->
            var sum = 0.0
            for (i in power.indices) sum += filters[bin][i] * power[i]
            ln(max(sum, 1.1920929e-7)).toFloat()
        }
    }

    /** FFT radix-2 no próprio vetor. */
    private fun fft(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j or bit
            if (i < j) {
                re[i] = re[j].also { re[j] = re[i] }
                im[i] = im[j].also { im[j] = im[i] }
            }
        }
        var len = 2
        while (len <= n) {
            for (k in 0 until len / 2) {
                val wr = cos(-2 * PI * k / len)
                val wi = sin(-2 * PI * k / len)
                for (a in k until n step len) {
                    val b = a + len / 2
                    val tr = re[b] * wr - im[b] * wi
                    val ti = re[b] * wi + im[b] * wr
                    re[b] = re[a] - tr
                    im[b] = im[a] - ti
                    re[a] += tr
                    im[a] += ti
                }
            }
            len *= 2
        }
    }
}
