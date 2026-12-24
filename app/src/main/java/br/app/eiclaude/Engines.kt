package br.app.eiclaude

import android.content.Context
import java.io.File

/** Ponto único de troca do detector (por exemplo, para o Porcupine, se houver uma AccessKey). */
fun createEngine(context: Context, phrase: Phrase): WakeEngine =
    VoskEngine(unpackModel(context, "model-${phrase.language}").path, phrase)

/** O Vosk lê o modelo de uma pasta comum, então ele é copiado dos assets na primeira vez. */
private fun unpackModel(context: Context, name: String): File {
    val target = File(context.noBackupFilesDir, name)
    val version = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime.toString()
    val done = File(target, ".completo")
    if (done.exists() && done.readText() == version) return target
    // Só o modelo em uso fica copiado, para não ocupar espaço à toa.
    context.noBackupFilesDir.listFiles { it -> it.name.startsWith("model-") }?.forEach { it.deleteRecursively() }

    fun copy(asset: String, to: File) {
        val children = context.assets.list(asset).orEmpty()
        if (children.isEmpty()) {
            context.assets.open(asset).use { input -> to.outputStream().use { input.copyTo(it) } }
        } else {
            to.mkdirs()
            children.forEach { copy("$asset/$it", File(to, it)) }
        }
    }
    copy(name, target)
    done.writeText(version)
    return target
}
