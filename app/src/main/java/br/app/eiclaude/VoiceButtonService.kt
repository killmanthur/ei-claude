package br.app.eiclaude

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Opcional: toca no botão de conversa por voz do Duet logo após a ativação.
 * Fora da janela de poucos segundos aberta por [arm] ou [listButtons], ignora tudo.
 */
class VoiceButtonService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onInterrupt() = Unit

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (SystemClock.elapsedRealtime() < armedUntil) tryTap()
    }

    private fun tryTap() {
        val buttons = duetButtons()
        val index = VoiceButton.pick(buttons.map { it.first }, Prefs(this).voiceButton)
        if (index >= 0 && buttons[index].second.performAction(AccessibilityNodeInfo.ACTION_CLICK)) armedUntil = 0
    }

    /** Pares (nome, nó clicável) da janela ativa, somente se ela for do Duet ou do Claude. */
    private fun duetButtons(): List<Pair<String, AccessibilityNodeInfo>> {
        val root = rootInActiveWindow ?: return emptyList()
        if (root.packageName?.toString() !in setOf(DuetLauncher.DUET, DuetLauncher.CLAUDE)) return emptyList()
        val found = mutableListOf<Pair<String, AccessibilityNodeInfo>>()
        fun visit(node: AccessibilityNodeInfo, clickable: AccessibilityNodeInfo?) {
            if (!node.isVisibleToUser || node.isEditable) return
            val target = if (node.isClickable && node.isEnabled) node else clickable
            // Só a descrição do botão, nunca o texto da conversa.
            val label = node.contentDescription?.toString()?.trim().orEmpty()
            if (target != null && label.isNotEmpty() && label.length <= 40) found += label to target
            for (i in 0 until node.childCount) node.getChild(i)?.let { visit(it, target) }
        }
        visit(root, null)
        return found
    }

    companion object {
        private const val ARM_MS = 8_000L
        private const val LIST_AFTER_MS = 5_000L

        @Volatile private var instance: VoiceButtonService? = null
        @Volatile private var armedUntil = 0L

        /** Passa a procurar o botão de voz pelos próximos segundos. */
        fun arm() {
            armedUntil = SystemClock.elapsedRealtime() + ARM_MS
            // Se o Duet já estava aberto pode não haver evento novo; tenta por conta própria.
            val service = instance ?: return
            for (delay in longArrayOf(800, 2_000, 4_000)) {
                service.main.postDelayed({ if (SystemClock.elapsedRealtime() < armedUntil) service.tryTap() }, delay)
            }
        }

        /** Alguns segundos depois de abrir o Duet, guarda os nomes dos botões para a tela mostrar. */
        fun listButtons(): Boolean {
            val service = instance ?: return false
            armedUntil = 0
            service.main.postDelayed({
                ListenerState.buttons.value = service.duetButtons().map { it.first }.distinct()
            }, LIST_AFTER_MS)
            return true
        }
    }
}
