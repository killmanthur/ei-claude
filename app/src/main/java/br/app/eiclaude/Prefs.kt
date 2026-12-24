package br.app.eiclaude

import android.content.Context
import androidx.core.content.edit
import java.io.File

class Prefs(context: Context) {
    private val voiceFile = File(context.applicationContext.noBackupFilesDir, "voz.txt")
    private val sp = context.applicationContext.getSharedPreferences("ei_claude", Context.MODE_PRIVATE)

    /** Se o usuário deixou a escuta ligada (usado para lembrar após reiniciar). */
    var enabled: Boolean
        get() = sp.getBoolean("enabled", false)
        set(v) = sp.edit { putBoolean("enabled", v) }

    var listenScreenOff: Boolean
        get() = sp.getBoolean("listen_screen_off", false)
        set(v) = sp.edit { putBoolean("listen_screen_off", v) }

    /** Também ativar com "Cláudio"; vale a partir da próxima vez que a escuta for ligada. */
    var acceptClaudio: Boolean
        get() = sp.getBoolean("accept_claudio", false)
        set(v) = sp.edit { putBoolean("accept_claudio", v) }

    /** Vetor da voz treinada (nunca o áudio), ou null se não houver treino. */
    var voicePrint: FloatArray?
        get() = if (voiceFile.exists()) {
            voiceFile.readText().split(' ').mapNotNull { it.toFloatOrNull() }.toFloatArray().takeIf { it.isNotEmpty() }
        } else {
            null
        }
        set(v) {
            if (v == null) voiceFile.delete() else voiceFile.writeText(v.joinToString(" "))
        }

    /** Só ativar quando a voz parecer com [voicePrint]. */
    var onlyMyVoice: Boolean
        get() = sp.getBoolean("only_my_voice", false)
        set(v) = sp.edit { putBoolean("only_my_voice", v) }

    var voiceThreshold: Float
        get() = sp.getFloat("voice_threshold", 0.5f)
        set(v) = sp.edit { putFloat("voice_threshold", v) }

    /** Nome exato do botão de voz escolhido pelo usuário; vazio = procurar sozinho. */
    var voiceButton: String
        get() = sp.getString("voice_button", "")!!
        set(v) = sp.edit { putString("voice_button", v) }

    /** Intent (toUri) de uma entrada do Duet escolhida pelo usuário; vazio = abrir normal. */
    var entryUri: String
        get() = sp.getString("entry_uri", "")!!
        set(v) = sp.edit { putString("entry_uri", v) }
}
