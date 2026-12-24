package br.app.eiclaude

/**
 * Decide se o microfone pode ficar aberto. Sem dependências do Android, para poder ser testado.
 *
 * O Duet precisa do microfone na conversa de voz, então a escuta fica fechada enquanto
 * qualquer outro app grava, e só volta depois de um tempo sem ninguém gravando.
 */
class ListenGate(
    private val afterWakeMs: Long = 15_000,
    private val afterOtherAppMs: Long = 4_000,
) {
    private var otherAppRecording = false
    private var quietUntil = 0L
    private var wakeUntil = 0L

    fun onWake(now: Long) {
        wakeUntil = now + afterWakeMs
    }

    fun onOtherAppRecording(recording: Boolean, now: Long) {
        if (otherAppRecording && !recording) quietUntil = now + afterOtherAppMs
        otherAppRecording = recording
    }

    fun decide(now: Long, screenOn: Boolean, listenScreenOff: Boolean): Status = when {
        otherAppRecording || now < quietUntil -> Status.PAUSED_OTHER_APP
        now < wakeUntil -> Status.PAUSED_AFTER_WAKE
        !screenOn && !listenScreenOff -> Status.PAUSED_SCREEN_OFF
        else -> Status.LISTENING
    }

    /** Milissegundos até valer a pena decidir de novo, ou null se só um evento muda o estado. */
    fun recheckIn(now: Long): Long? =
        maxOf(quietUntil, wakeUntil).let { if (it > now) it - now else null }
}
