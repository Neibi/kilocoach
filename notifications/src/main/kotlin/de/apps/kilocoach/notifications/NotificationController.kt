// Diese Datei zeigt, aktualisiert und entfernt die Abend-Benachrichtigung und legt den Kanal evening_reminder an.
// Eingabe ist das Datum (ReminderHandler); der Inhalt kommt aus NotificationBuilder.
// cancel() entfernt die Erinnerung bei Bedarf; :app fragt areNotificationsEnabled() für den Dashboard-Hinweis ab.
package de.apps.kilocoach.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import de.apps.kilocoach.domain.time.LogicalDate

class NotificationController(context: Context) {
    private val context = context.applicationContext
    private val manager = this.context.getSystemService(NotificationManager::class.java)

    /** Zeigt die Erinnerung oder ersetzt sie (gleiche ID). Ohne Berechtigung verwirft das System sie still. */
    fun show(date: LogicalDate) {
        ensureChannel()
        manager.notify(NOTIFICATION_ID, NotificationBuilder.build(context, date))
    }

    /** Entfernt die Erinnerung. */
    fun cancel() {
        manager.cancel(NOTIFICATION_ID)
    }

    /** `false`, wenn die Berechtigung (ab API 33) oder der Kanal abgelehnt wurde. */
    fun areNotificationsEnabled(): Boolean = manager.areNotificationsEnabled()

    private fun ensureChannel() {
        val channel = NotificationChannel(
            NotificationBuilder.CHANNEL_ID,
            context.getString(R.string.notifications_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.notifications_channel_description) }
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val NOTIFICATION_ID = 1800
    }
}
