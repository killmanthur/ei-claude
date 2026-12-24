package br.app.eiclaude

import kotlinx.coroutines.flow.MutableStateFlow

enum class Status { OFF, LOADING, LISTENING, PAUSED_OTHER_APP, PAUSED_SCREEN_OFF, PAUSED_AFTER_WAKE, ERROR }

/** Estado do serviço, observado pela tela. Tudo roda no mesmo processo. */
object ListenerState {
    val status = MutableStateFlow(Status.OFF)
    val error = MutableStateFlow<String?>(null)
    val level = MutableStateFlow(0f)
    val wakeCount = MutableStateFlow(0)

    /** Amostras já gravadas no treino de voz; null = não está treinando. */
    val enrolling = MutableStateFlow<Int?>(null)

    /** Muda a cada treino concluído, para a tela reler a voz salva. */
    val enrollments = MutableStateFlow(0)

    /** Semelhança da última voz conferida e se ela foi aceita. */
    val lastVoice = MutableStateFlow<Pair<Float, Boolean>?>(null)

    /** Botões do Duet encontrados na última listagem; null = nenhuma feita ainda. */
    val buttons = MutableStateFlow<List<String>?>(null)
}
