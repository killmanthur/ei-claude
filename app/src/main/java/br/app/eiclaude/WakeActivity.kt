package br.app.eiclaude

import android.app.Activity
import android.app.KeyguardManager

/**
 * Tela invisível que faz a ponte entre o serviço e o Duet: acende a tela, pede o desbloqueio
 * se preciso e, já em primeiro plano, abre o app.
 */
class WakeActivity : Activity() {
    private var handled = false

    override fun onResume() {
        super.onResume()
        if (handled) return
        handled = true
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (!keyguard.isKeyguardLocked) return openAndFinish()
        keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() = openAndFinish()
            override fun onDismissCancelled() = finish()
            override fun onDismissError() = finish()
        })
    }

    private fun openAndFinish() {
        VoiceButtonService.arm()
        DuetLauncher.open(this)
        finish()
    }
}
