package br.app.eiclaude

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** O Android não deixa ligar o microfone sozinho após reiniciar; então pedimos um toque. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED || !Prefs(context).enabled) return
        val open = Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_START, true)
        context.getSystemService(NotificationManager::class.java).notify(
            3,
            Notification.Builder(context, ListenerService.alertChannel(context))
                .setSmallIcon(R.drawable.ic_mic)
                .setContentTitle(context.getString(R.string.boot_title, Prefs(context).phrase.text))
                .setContentText(context.getString(R.string.boot_text))
                .setContentIntent(PendingIntent.getActivity(context, 2, open, PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true)
                .build(),
        )
    }
}
