package br.app.eiclaude

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceButtonTest {
    @Test fun `acha o botao de conversa e ignora recado, ditado e encerrar`() {
        assertEquals(2, VoiceButton.pick(listOf("Menu", "Record voice message", "Start voice chat"), ""))
        assertEquals(1, VoiceButton.pick(listOf("Gravar mensagem de voz", "Conversa por voz"), ""))
        assertEquals(1, VoiceButton.pick(listOf("Settings", "Call"), ""))
        assertEquals(1, VoiceButton.pick(listOf("Grabar mensaje de voz", "Conversación por voz"), ""))
        assertEquals(-1, VoiceButton.pick(listOf("End call", "Encerrar chamada", "Enviar", "Configurações de voz", "Finalizar llamada"), ""))
    }

    @Test fun `o botao escolhido manda`() {
        assertEquals(1, VoiceButton.pick(listOf("Call", "Falar"), "falar"))
        assertEquals(-1, VoiceButton.pick(listOf("Call"), "falar"))
    }
}
