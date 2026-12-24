package br.app.eiclaude

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlin.concurrent.thread
import kotlin.math.sqrt

/** Lê o microfone em uma thread própria e entrega os blocos ao detector. */
class MicLoop(
    private val context: Context,
    private val engine: WakeEngine,
    /** Recebe o áudio da frase, na thread do microfone; devolve true para encerrar a captura. */
    private val onPhrase: (ShortArray) -> Boolean,
    private val onError: (String) -> Unit,
) {
    @SuppressLint("MissingPermission") // O serviço só cria o MicLoop com a permissão concedida.
    private val record = AudioRecord(
        MediaRecorder.AudioSource.VOICE_RECOGNITION,
        SAMPLE_RATE,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
        maxOf(
            AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT),
            SAMPLE_RATE, // meio segundo de folga
        ),
    )
    @Volatile private var running = true
    private var worker: Thread? = null

    val sessionId: Int get() = record.audioSessionId

    fun start() {
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            onError(context.getString(R.string.error_mic_open))
            return
        }
        worker = thread(name = "mic-loop") {
            try {
                engine.reset()
                record.startRecording()
                val chunk = ShortArray(CHUNK)
                while (running) {
                    val n = record.read(chunk, 0, chunk.size)
                    if (n < 0) {
                        if (running) onError(context.getString(R.string.error_mic_stopped, n))
                        break
                    }
                    ListenerState.level.value = level(chunk, n)
                    val phrase = engine.accept(chunk, n)
                    if (running && phrase != null && onPhrase(phrase)) break
                }
            } catch (e: Exception) {
                Log.e("MicLoop", "captura falhou", e)
                if (running) onError(e.message ?: context.getString(R.string.error_capture))
            } finally {
                ListenerState.level.value = 0f
            }
        }
    }

    /** Fecha o microfone e espera a thread acabar. Não chamar a partir dela. */
    fun stop() {
        running = false
        if (record.state == AudioRecord.STATE_INITIALIZED) runCatching { record.stop() }
        worker?.join()
        record.release()
    }

    private fun level(pcm: ShortArray, n: Int): Float {
        if (n == 0) return 0f
        var sum = 0.0
        for (i in 0 until n) sum += pcm[i].toDouble() * pcm[i]
        return (sqrt(sum / n) / 6000.0).toFloat().coerceIn(0f, 1f)
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val CHUNK = 1_280 // 80 ms
    }
}
