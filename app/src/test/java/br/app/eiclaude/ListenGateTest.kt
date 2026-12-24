package br.app.eiclaude

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListenGateTest {
    private val gate = ListenGate(afterWakeMs = 15_000, afterOtherAppMs = 4_000)
    private fun decide(now: Long, screenOn: Boolean = true, screenOff: Boolean = false) =
        gate.decide(now, screenOn, screenOff)

    @Test fun `fica fechado durante toda a conversa e volta depois`() {
        gate.onWake(0)
        assertEquals(Status.PAUSED_AFTER_WAKE, decide(1_000))
        gate.onOtherAppRecording(true, 3_000)
        assertEquals(Status.PAUSED_OTHER_APP, decide(600_000))
        gate.onOtherAppRecording(false, 600_000)
        assertEquals(Status.PAUSED_OTHER_APP, decide(603_000))
        assertEquals(1_000L, gate.recheckIn(603_000))
        assertEquals(Status.LISTENING, decide(604_000))
        assertNull(gate.recheckIn(604_000))
    }

    @Test fun `volta sozinho se o Duet nunca usar o microfone`() {
        gate.onWake(0)
        assertEquals(15_000L, gate.recheckIn(0))
        assertEquals(Status.LISTENING, decide(15_000))
    }

    @Test fun `tela apagada so escuta se o usuario quiser`() {
        assertEquals(Status.PAUSED_SCREEN_OFF, decide(0, screenOn = false))
        assertEquals(Status.LISTENING, decide(0, screenOn = false, screenOff = true))
    }
}
