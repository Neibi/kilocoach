// Diese Datei ist der Receiver für den Abend-Alarm: Er lässt ReminderHandler die Benachrichtigung zeigen und den nächsten Alarm planen.
// Ausgelöst wird er vom AlarmManager über den PendingIntent des EveningAlarmScheduler; die Abhängigkeiten kommen aus NotificationDependenciesProvider.
// Er läuft mit goAsync(), damit der Room-Zugriff nicht im Hauptthread passiert.
package de.apps.kilocoach.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class EveningAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync { createHandler(context).onAlarm() }
    }
}

internal fun createHandler(context: Context): ReminderHandler {
    val deps = context.notificationDependencies()
    return ReminderHandler(deps, EveningAlarmScheduler(context, deps.clock, deps.zoneProvider), NotificationController(context))
}
