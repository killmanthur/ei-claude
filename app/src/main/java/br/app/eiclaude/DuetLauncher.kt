package br.app.eiclaude

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log

/** Uma forma de entrar no Duet que o próprio app oferece a outros apps. */
data class Entry(val name: String, val uri: String)

object DuetLauncher {
    private const val TAG = "DuetLauncher"
    const val DUET = "com.anthropic.aibo"
    const val CLAUDE = "com.anthropic.claude"

    /** O Duet, ou o app Claude se o Duet não estiver instalado; null se nenhum estiver. */
    fun target(context: Context): String? =
        listOf(DUET, CLAUDE).firstOrNull { context.packageManager.getLaunchIntentForPackage(it) != null }

    fun open(context: Context) {
        val target = target(context) ?: return openStore(context)
        val chosen = Prefs(context).entryUri.takeIf { it.isNotEmpty() }
        if (chosen != null && start(context, chosen)) return
        val launch = context.packageManager.getLaunchIntentForPackage(target) ?: return openStore(context)
        context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun start(context: Context, uri: String): Boolean = try {
        val intent = Intent.parseUri(uri, Intent.URI_INTENT_SCHEME)
        // Uma atualização do Duet pode ter removido a entrada; nunca abrir outro app no lugar.
        require((intent.component?.packageName ?: intent.`package`) in setOf(DUET, CLAUDE))
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        Log.w(TAG, "entrada recusada: $uri", e)
        false
    }

    /**
     * Lista as entradas públicas do Duet. Não há link documentado para a conversa de voz,
     * então o usuário testa cada uma na tela e escolhe a que servir.
     */
    fun entries(context: Context): List<Entry> {
        val target = target(context) ?: return emptyList()
        val pm = context.packageManager
        val byAction = listOf(
            Intent.ACTION_VOICE_COMMAND,
            "android.intent.action.VOICE_ASSIST",
            Intent.ACTION_ASSIST,
        ).mapNotNull { action ->
            pm.resolveActivity(Intent(action).setPackage(target), PackageManager.MATCH_DEFAULT_ONLY)
                ?.takeIf { it.activityInfo.exported }
                ?.let { found ->
                    val intent = Intent(action).setClassName(target, found.activityInfo.name)
                    Entry(action.substringAfterLast('.'), intent.toUri(Intent.URI_INTENT_SCHEME))
                }
        }
        val activities = pm.getPackageInfo(target, PackageManager.GET_ACTIVITIES).activities.orEmpty()
            .filter { it.exported && it.enabled && it.permission == null }
            .map {
                val intent = Intent(Intent.ACTION_MAIN).setClassName(target, it.name)
                Entry(it.name.substringAfterLast('.'), intent.toUri(Intent.URI_INTENT_SCHEME))
            }
        return byAction + activities
    }

    private fun openStore(context: Context) {
        val web = Uri.parse("https://play.google.com/store/apps/details?id=$DUET")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, web).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "sem navegador nem Play Store", e)
        }
    }
}
