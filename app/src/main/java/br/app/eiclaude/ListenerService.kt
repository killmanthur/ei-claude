package br.app.eiclaude

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Serviço em primeiro plano que escuta a frase de ativação.
 * Todo o estado mutável é tocado apenas na thread [control].
 */
class ListenerService : Service() {
    private val controlThread = HandlerThread("listener-control").apply { start() }
    private val control by lazy { Handler(controlThread.looper) }
    private val prefs by lazy { Prefs(this) }
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val wakeLock by lazy {
        power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "eiclaude:escuta").apply { setReferenceCounted(false) }
    }

    private val gate = ListenGate()
    private var engine: WakeEngine? = null
    private var enginePhrase: Phrase? = null
    private var mic: MicLoop? = null

    /** Usados só na thread do microfone; fechados depois que ela termina. */
    private var voiceId: VoiceId? = null
    private val voiceSamples = mutableListOf<FloatArray>()
    @Volatile private var started = false
    private val recheck = Runnable { evaluate() }

    private val recordings = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: List<AudioRecordingConfiguration>) = evaluate()
    }
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = evaluate()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            startForeground(NOTIFICATION_ID, notification(ListenerState.status.value.takeIf { started } ?: Status.LOADING), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } catch (e: Exception) {
            // O Android recusa serviço de microfone iniciado em segundo plano ou sem permissão.
            Log.w(TAG, "startForeground recusado", e)
            ListenerState.error.value = getString(R.string.error_start)
            ListenerState.status.value = Status.ERROR
            stopSelf()
            return START_NOT_STICKY
        }
        control.post { startOnce() }
        return START_NOT_STICKY
    }

    private fun startOnce() {
        val phrase = prefs.phrase
        if (started && phrase == enginePhrase) return evaluate()
        // Primeira vez, ou a frase mudou: (re)carrega o detector.
        closeMic()
        engine?.close()
        engine = null
        ListenerState.error.value = null
        setStatus(Status.LOADING)
        try {
            engine = createEngine(this, phrase)
            enginePhrase = phrase
        } catch (e: Throwable) { // inclui UnsatisfiedLinkError da biblioteca nativa
            Log.e(TAG, "detector não carregou", e)
            return fail(getString(R.string.error_detector, e.message.orEmpty()))
        }
        if (started) return evaluate()
        started = true
        audio.registerAudioRecordingCallback(recordings, control)
        ContextCompat.registerReceiver(
            this, screen,
            IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_SCREEN_OFF) },
            null, control, ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        evaluate()
    }

    /** Abre ou fecha o microfone conforme o [gate]. */
    private fun evaluate() {
        val engine = engine ?: return
        if (ListenerState.status.value == Status.ERROR) return
        val now = SystemClock.elapsedRealtime()
        val own = mic?.sessionId
        gate.onOtherAppRecording(audio.activeRecordingConfigurations.any { it.clientAudioSessionId != own }, now)

        val next = gate.decide(now, power.isInteractive, prefs.listenScreenOff)
        if (next == Status.LISTENING) {
            if (mic == null) {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    return fail(getString(R.string.error_mic_permission))
                }
                mic = MicLoop(
                    this,
                    engine,
                    onPhrase = ::onPhrase,
                    onError = { control.post { fail(it) } },
                ).also { it.start() }
                wakeLock.acquire()
            }
        } else {
            closeMic()
        }
        if (ListenerState.status.value != Status.ERROR) setStatus(next)

        control.removeCallbacks(recheck)
        gate.recheckIn(now)?.let { control.postDelayed(recheck, it) }
    }

    /** Na thread do microfone. Devolve true se é para abrir o Duet. */
    private fun onPhrase(audio: ShortArray): Boolean {
        val collected = ListenerState.enrolling.value
        val trained = if (prefs.onlyMyVoice) prefs.voicePrint else null
        if (collected == null && trained == null) {
            control.post { onWake() }
            return true
        }
        val voice = (voiceId ?: VoiceId(assets.open("voice-id.onnx").use { it.readBytes() }).also { voiceId = it })
            .embed(audio) ?: return false
        if (collected != null) {
            enroll(collected, voice)
            return false
        }
        val score = VoicePrint.score(voice, trained!!)
        val accepted = score >= prefs.voiceThreshold
        ListenerState.lastVoice.value = score to accepted
        if (accepted) control.post { onWake() }
        return accepted
    }

    private fun enroll(collected: Int, voice: FloatArray) {
        if (collected == 0) voiceSamples.clear()
        voiceSamples += voice
        // Se a tela cancelou o treino neste meio-tempo, não ressuscita.
        if (voiceSamples.size < VoicePrint.SAMPLES) {
            ListenerState.enrolling.compareAndSet(collected, voiceSamples.size)
        } else if (ListenerState.enrolling.compareAndSet(collected, null)) {
            prefs.voicePrint = VoicePrint.average(voiceSamples)
            prefs.voiceThreshold = VoicePrint.suggestThreshold(voiceSamples)
            prefs.onlyMyVoice = true
            ListenerState.lastVoice.value = null
            ListenerState.enrollments.value++
        }
    }

    private fun onWake() {
        if (mic == null) return
        ListenerState.wakeCount.value++
        // Primeiro solta o microfone, para o Duet poder usá-lo.
        closeMic()
        gate.onWake(SystemClock.elapsedRealtime())
        evaluate()
        openDuet()
    }

    private fun openDuet() {
        val wake = Intent(this, WakeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Settings.canDrawOverlays(this)) {
            startActivity(wake)
            return
        }
        // Sem a permissão de sobreposição o Android bloqueia a abertura: resta uma notificação.
        val tap = PendingIntent.getActivity(this, 1, wake, PendingIntent.FLAG_IMMUTABLE)
        getSystemService(NotificationManager::class.java).notify(
            WAKE_NOTIFICATION_ID,
            Notification.Builder(this, alertChannel(this))
                .setSmallIcon(R.drawable.ic_mic)
                .setContentTitle(getString(R.string.heard_title, prefs.phrase.text))
                .setContentText(getString(R.string.heard_text))
                .setContentIntent(tap)
                .setAutoCancel(true)
                .build(),
        )
    }

    private fun closeMic() {
        mic?.stop()
        mic = null
        if (wakeLock.isHeld) wakeLock.release()
    }

    private fun fail(message: String) {
        closeMic()
        ListenerState.error.value = message
        setStatus(Status.ERROR)
    }

    private fun setStatus(status: Status) {
        if (ListenerState.status.value == status) return
        ListenerState.status.value = status
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(status))
    }

    private fun notification(status: Status): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.channel_listening), NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle(status.label(this))
            .setContentIntent(open)
            .setOngoing(true)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    override fun onDestroy() {
        control.post {
            if (started) {
                audio.unregisterAudioRecordingCallback(recordings)
                unregisterReceiver(screen)
            }
            closeMic()
            voiceId?.close()
            engine?.close()
            engine = null
            if (ListenerState.status.value != Status.ERROR) ListenerState.status.value = Status.OFF
            getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
            controlThread.quitSafely()
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ListenerService"
        private const val CHANNEL = "listening"
        private const val NOTIFICATION_ID = 1
        const val WAKE_NOTIFICATION_ID = 2

        fun alertChannel(context: Context): String {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel("alerts", context.getString(R.string.channel_alerts), NotificationManager.IMPORTANCE_HIGH),
            )
            return "alerts"
        }

        fun start(context: Context) {
            Prefs(context).enabled = true
            context.startForegroundService(Intent(context, ListenerService::class.java))
        }

        fun stop(context: Context) {
            Prefs(context).enabled = false
            ListenerState.status.value = Status.OFF
            context.stopService(Intent(context, ListenerService::class.java))
        }
    }
}

fun Status.label(context: Context): String = when (this) {
    Status.OFF -> context.getString(R.string.status_off)
    Status.LOADING -> context.getString(R.string.status_loading)
    Status.LISTENING -> context.getString(R.string.status_listening, Prefs(context).phrase.text)
    Status.PAUSED_OTHER_APP -> context.getString(R.string.status_other_app)
    Status.PAUSED_SCREEN_OFF -> context.getString(R.string.status_screen_off)
    Status.PAUSED_AFTER_WAKE -> context.getString(R.string.status_opening)
    Status.ERROR -> context.getString(R.string.status_error)
}
