package br.app.eiclaude

/** Escolhe, pelos nomes dos botões na tela, qual inicia a conversa de voz. */
object VoiceButton {
    private val conversation = Regex(
        "voice (chat|mode|call|conversation)|talk to claude|(start|begin|new) (a )?call|^call\\b" +
            "|(conversa|chat|modo|chamada|ligação)( de| por)? voz|falar com o claude|^ligar\\b|^(iniciar )?chamada\\b",
        RegexOption.IGNORE_CASE,
    )
    // Gravar um recado, ditar ou encerrar não é iniciar conversa.
    private val notConversation = Regex(
        "message|mensagem|dictat|ditar|ditado|record|gravar|\\bend\\b|encerrar|desligar|leave|sair|setting|configura",
        RegexOption.IGNORE_CASE,
    )

    /** Índice do botão em [labels], ou -1. [chosen] é o nome exato escolhido pelo usuário. */
    fun pick(labels: List<String>, chosen: String): Int {
        if (chosen.isNotEmpty()) return labels.indexOfFirst { it.equals(chosen, ignoreCase = true) }
        return labels.indexOfFirst { conversation.containsMatchIn(it) && !notConversation.containsMatchIn(it) }
    }
}
