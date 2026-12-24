package br.app.eiclaude

/** Detector da palavra de ativação. Recebe áudio mono, 16 kHz, 16 bits. */
interface WakeEngine : AutoCloseable {
    /** Processa um bloco e devolve o áudio da frase quando ela acaba de ser ouvida, ou null. */
    fun accept(pcm: ShortArray, length: Int): ShortArray?

    /** Esquece o áudio anterior; chamado sempre que o microfone reabre. */
    fun reset()
}
