package br.app.eiclaude

import android.content.Context
import androidx.core.content.edit
import java.io.File

class Prefs(context: Context) {
    private val resources = context.resources
    private val filesDir = context.applicationContext.noBackupFilesDir
    private val voiceFile get() = File(filesDir, "voz$suffix.txt")
    private val sp = context.applicationContext.getSharedPreferences("ei_claude", Context.MODE_PRIVATE)

    /** Se o usuário deixou a escuta ligada (usado para lembrar após reiniciar). */
    var enabled: Boolean
        get() = sp.getBoolean("enabled", false)
        set(v) = sp.edit { putBoolean("enabled", v) }

    var listenScreenOff: Boolean
        get() = sp.getBoolean("listen_screen_off", false)
        set(v) = sp.edit { putBoolean("listen_screen_off", v) }

    /** Frase de ativação; enquanto ninguém escolhe, segue o idioma do app. */
    var phrase: Phrase
        get() = Phrase.of(sp.getString("phrase", null) ?: resources.configuration.locales[0].language)
        set(v) = sp.edit { putString("phrase", v.language) }

    /** Cada frase tem o próprio treino de voz. O português fica sem sufixo, como nas versões antigas. */
    private val suffix get() = phrase.let { if (it == Phrase.PT) "" else "-${it.language}" }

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
        get() = sp.getBoolean("only_my_voice$suffix", false)
        set(v) = sp.edit { putBoolean("only_my_voice$suffix", v) }

    var voiceThreshold: Float
        get() = sp.getFloat("voice_threshold$suffix", 0.5f)
        set(v) = sp.edit { putFloat("voice_threshold$suffix", v) }

    /** Nome exato do botão de voz escolhido pelo usuário; vazio = procurar sozinho. */
    var voiceButton: String
        get() = sp.getString("voice_button", "")!!
        set(v) = sp.edit { putString("voice_button", v) }

    /** Intent (toUri) de uma entrada do Duet escolhida pelo usuário; vazio = abrir normal. */
    var entryUri: String
        get() = sp.getString("entry_uri", "")!!
        set(v) = sp.edit { putString("entry_uri", v) }
}
