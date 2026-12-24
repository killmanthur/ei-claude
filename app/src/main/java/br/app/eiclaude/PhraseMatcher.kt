package br.app.eiclaude

/** Uma palavra reconhecida, com início e fim em segundos no áudio entregue ao reconhecedor. */
data class Word(val text: String, val start: Double, val end: Double)

/**
 * Diz se uma fala reconhecida é um chamado "Ei Claude".
 *
 * O modelo em português conhece "claude", mas ouve a pronúncia brasileira ("ei clódi") como
 * "eclode" ou "e code". Aceitar essas formas traz falsos parecidos ("e como", "e corre"),
 * então o chamado precisa vir sozinho: depois de uma pausa e sem mais nada na mesma fala.
 *
 * Com [acceptClaudio], "Cláudio" também ativa. É um nome comum, por isso é opcional.
 */
class PhraseMatcher(acceptClaudio: Boolean = false) {
    private val triggers = if (acceptClaudio) baseTriggers + claudio else baseTriggers

    /** Gramática do Vosk, em JSON. */
    val grammar: String =
        (triggers + decoys + "[unk]").joinToString(prefix = "[", postfix = "]") { "\"$it\"" }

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
        return afterPause && words.joinToString(" ") { it.text } in triggers
    }

    fun reset() {
        lastSpeechEnd = null
    }

    companion object {
        private const val MIN_PAUSE_S = 1.0

        /** Silêncio que o Vosk espera antes de encerrar uma fala. */
        private const val ENDPOINT_S = 0.5

        private val baseTriggers = setOf(
            "ei claude", "e claude", "ei code", "e code", "eclode", "eclodir", "e eclode", "ei eclode",
            // "iCloud", como o ditado costuma escrever a frase; a palavra não existe no modelo.
            "ai claude", "aí claude", "ai code", "aí code",
        )
        private val claudio = setOf("cláudio", "ei cláudio", "e cláudio")

        /** Palavras que disputam com a frase; sem elas, "Ei Cláudio" ou "claro" viram "Ei Claude". */
        private val decoys = setOf(
            "cláudio", "cláudia", "ei cláudio", "ei cláudia", "e a cláudia", "e o cláudio", "claro",
            "o claude", "com o claude", "pode", "colhe", "cole", "hoje", "ei", "e", "sei", "lei",
            "clara", "clube", "aula", "código", "nublado", "cloro", "cadê", "cara", "de", "que",
            "o", "a", "não", "você", "para", "eu", "pra", "ele", "mais", "acorde", "corre", "core",
            "como", "com", "moço", "gente", "calma", "quanto", "cedo", "acordei", "onde", "agora",
        )
    }
}
