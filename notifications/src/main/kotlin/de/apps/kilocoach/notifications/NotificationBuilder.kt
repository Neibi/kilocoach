// Diese Datei baut die Abend-Erinnerung (D-81): Tippen und die Aktion „Ergänzen“ öffnen über den Deep Link kilocoach://daycheck/{date}
// den Tagescheck (kein Trampolin aus einem Receiver). Eingabe ist das Datum aus ReminderHandler; die Anzeige übernimmt NotificationController.
// Alle PendingIntents sind FLAG_IMMUTABLE.
package de.apps.kilocoach.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import de.apps.kilocoach.domain.time.LogicalDate

internal object NotificationBuilder {
    const val CHANNEL_ID = "evening_reminder"
    private const val REQUEST_OPEN = 1802
    private const val REQUEST_ADD = 1803

    /** Deep Link zum Tagescheck; der Intent geht ausdrücklich an dieses Paket. */
    fun deepLinkIntent(context: Context, date: LogicalDate): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("kilocoach://daycheck/$date")).setPackage(context.packageName)

    fun build(context: Context, date: LogicalDate): Notification =
        Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notifications_evening_title))
            .setContentText(context.getString(R.string.notifications_evening_text))
            .setContentIntent(activity(context, REQUEST_OPEN, date))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(null, context.getString(R.string.notifications_action_add), activity(context, REQUEST_ADD, date)).build())
            .build()

    private fun activity(context: Context, requestCode: Int, date: LogicalDate): PendingIntent =
        PendingIntent.getActivity(context, requestCode, deepLinkIntent(context, date), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}
