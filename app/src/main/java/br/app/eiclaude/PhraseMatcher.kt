package br.app.eiclaude

/** Uma palavra reconhecida, com início e fim em segundos no áudio entregue ao reconhecedor. */
data class Word(val text: String, val start: Double, val end: Double)

/**
 * Diz se uma fala reconhecida é a [phrase] de ativação.
 *
 * As formas aceitas trazem falsos parecidos ("e como", "e corre"), então o chamado precisa vir
 * sozinho: depois de uma pausa e sem mais nada na mesma fala.
 */
class PhraseMatcher(private val phrase: Phrase) {

    /** Gramática do Vosk, em JSON. */
    val grammar: String =
        (phrase.triggers + phrase.decoys + "[unk]").joinToString(prefix = "[", postfix = "]") { "\"$it\"" }

    private var lastSpeechEnd: Double? = null

    /**
     * Chamar a cada fala concluída, em ordem. [now] é a posição atual no áudio, em segundos.
     * Fala sem palavras conhecidas também conta como conversa em andamento.
     */
    fun onUtterance(words: List<Word>, now: Double): Boolean {
        if (words.isEmpty()) {
            lastSpeechEnd = now - ENDPOINT_S
            return false
        }
        val afterPause = lastSpeechEnd.let { it == null || words.first().start - it >= MIN_PAUSE_S }
        lastSpeechEnd = words.last().end
        return afterPause && words.joinToString(" ") { it.text } in phrase.triggers
    }

    fun reset() {
        lastSpeechEnd = null
    }

    companion object {
        private const val MIN_PAUSE_S = 1.0

        /** Silêncio que o Vosk espera antes de encerrar uma fala. */
        private const val ENDPOINT_S = 0.5
    }
}
