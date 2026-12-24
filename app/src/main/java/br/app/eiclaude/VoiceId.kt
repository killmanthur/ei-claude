package br.app.eiclaude

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.FloatBuffer
import kotlin.math.sqrt

/** Transforma um trecho de fala em um vetor que representa quem falou. */
class VoiceId(model: ByteArray) : AutoCloseable {
    private val env = OrtEnvironment.getEnvironment()
    private val session = OrtSession.SessionOptions().use {
        it.setIntraOpNumThreads(2)
        env.createSession(model, it)
    }

    /** null se o trecho for curto demais. */
    fun embed(pcm: ShortArray): FloatArray? {
        val frames = Fbank.compute(pcm)
        if (frames.size < MIN_FRAMES) return null
        val flat = FloatBuffer.allocate(frames.size * Fbank.BINS)
        frames.forEach(flat::put)
        flat.rewind()
        val shape = longArrayOf(1, frames.size.toLong(), Fbank.BINS.toLong())
        return OnnxTensor.createTensor(env, flat, shape).use { input ->
            session.run(mapOf(session.inputNames.first() to input)).use { result ->
                @Suppress("UNCHECKED_CAST")
                VoicePrint.normalize((result[0].value as Array<FloatArray>)[0])
            }
        }
    }

    override fun close() = session.close()

    private companion object {
        const val MIN_FRAMES = 30 // 0,3 s
    }
}

/** A voz treinada: a média dos vetores das amostras. Sem Android, para poder ser testada. */
object VoicePrint {
    const val SAMPLES = 8

    /** Semelhança (cosseno) entre dois vetores normalizados. */
    fun score(a: FloatArray, b: FloatArray): Float {
        var sum = 0f
        for (i in a.indices) sum += a[i] * b[i]
        return sum
    }

    fun normalize(v: FloatArray): FloatArray {
        val norm = sqrt(v.sumOf { it.toDouble() * it }).toFloat()
        return if (norm == 0f) v else FloatArray(v.size) { v[it] / norm }
    }

    fun average(samples: List<FloatArray>): FloatArray =
        normalize(FloatArray(samples[0].size) { i -> samples.sumOf { it[i].toDouble() }.toFloat() })

    /**
     * Limite sugerido: um pouco abaixo de quanto cada amostra se parece com as outras.
     * Usa a segunda pior, para uma amostra ruim não afrouxar tudo.
     */
    fun suggestThreshold(samples: List<FloatArray>): Float {
        val scores = samples.indices.map { i -> score(samples[i], average(samples.filterIndexed { j, _ -> j != i })) }
        return (scores.sorted()[1] - 0.05f).coerceIn(MIN_THRESHOLD, 0.55f)
    }

    const val MIN_THRESHOLD = 0.3f
    const val MAX_THRESHOLD = 0.75f
}
