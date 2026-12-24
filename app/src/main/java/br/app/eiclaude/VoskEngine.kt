package br.app.eiclaude

import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer

/** Detector gratuito e offline: reconhecedor Vosk em português preso a uma lista curta de palavras. */
class VoskEngine(modelPath: String, acceptClaudio: Boolean = false) : WakeEngine {
    private val model = Model(modelPath)
    private val matcher = PhraseMatcher(acceptClaudio)
    private var recognizer = newRecognizer()

    /** Últimos segundos entregues ao reconhecedor, para recortar a frase e conferir a voz. */
    private val recent = ShortArray(RECENT_SECONDS * RATE)
    private var samples = 0L
    private var phrase: ShortArray? = null

    private val gate = SpeechGate { chunk ->
        for (s in chunk) recent[(samples++ % recent.size).toInt()] = s
        if (recognizer.acceptWaveForm(chunk, chunk.size)) {
            val words = words(recognizer.result)
            if (matcher.onUtterance(words, samples / RATE.toDouble())) {
                phrase = cut(words.first().start - MARGIN_S, words.last().end + MARGIN_S)
            }
        }
    }

    override fun accept(pcm: ShortArray, length: Int): ShortArray? {
        phrase = null
        gate.accept(pcm.copyOf(length))
        return phrase
    }

    override fun reset() {
        gate.reset()
        matcher.reset()
        // Um reconhecedor novo garante que o relógio das palavras recomeça junto com [samples].
        recognizer.close()
        recognizer = newRecognizer()
        samples = 0
    }

    override fun close() {
        recognizer.close()
        model.close()
    }

    private fun newRecognizer() = Recognizer(model, RATE.toFloat(), matcher.grammar).apply { setWords(true) }

    private fun cut(startS: Double, endS: Double): ShortArray {
        val end = (endS * RATE).toLong().coerceAtMost(samples)
        val start = (startS * RATE).toLong().coerceIn(maxOf(0, samples - recent.size), end)
        return ShortArray((end - start).toInt()) { recent[((start + it) % recent.size).toInt()] }
    }

    private fun words(json: String): List<Word> {
        val result = JSONObject(json).optJSONArray("result") ?: return emptyList()
        return List(result.length()) {
            val word = result.getJSONObject(it)
            Word(word.getString("word"), word.getDouble("start"), word.getDouble("end"))
        }
    }

    private companion object {
        const val RATE = 16_000
        const val RECENT_SECONDS = 5
        const val MARGIN_S = 0.1
    }
}
