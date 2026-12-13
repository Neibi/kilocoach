// Diese Datei plant und löscht den Abend-Alarm per AlarmManager.setAndAllowWhileIdle (inexakt, ohne Exact-Alarm-Berechtigung, D-10).
// Eingaben sind AppSettings (Schalter, Uhrzeit), Clock und ZoneProvider; den Zeitpunkt berechnet EveningSchedule (core-domain).
// Genutzt wird sie von ReminderHandler (Receiver), von :app (bei jeder Einstellungsänderung und beim Start) und vom Debug-Receiver.
package de.apps.kilocoach.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.EveningSchedule
import de.apps.kilocoach.domain.time.ZoneProvider
import java.time.Instant

/** Plant genau einen Alarm; ein neuer ersetzt den alten (gleicher PendingIntent). */
class EveningAlarmScheduler(
    context: Context,
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
) {
    private val context = context.applicationContext
    private val alarmManager = this.context.getSystemService(AlarmManager::class.java)

    /** Aus: Alarm löschen. An: nächsten Zeitpunkt zur eingestellten Uhrzeit planen (D-79). */
    fun reschedule(settings: AppSettings) {
        if (!settings.eveningReminderEnabled) {
            cancel()
            return
        }
        scheduleAt(EveningSchedule.nextTrigger(clock.now(), zoneProvider.zone(), settings.eveningReminderTime))
    }

    /** Plant den Alarm für [trigger]; auch der Debug-Receiver nutzt diesen Weg. */
    fun scheduleAt(trigger: Instant) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.toEpochMilli(), pendingIntent())
    }

    fun cancel() {
        alarmManager.cancel(pendingIntent())
    }

    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, EveningAlarmReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        const val REQUEST_CODE = 1800
    }
}
