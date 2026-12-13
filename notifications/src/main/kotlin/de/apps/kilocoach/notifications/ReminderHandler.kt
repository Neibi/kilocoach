// Diese Datei enthält die Logik hinter den Receivern: Alarm auslösen (neu planen, dann die Erinnerung zeigen) und Neuplanung nach Systemereignissen.
// Eingaben sind NotificationDependencies (Einstellungen, Uhr), der EveningAlarmScheduler und der NotificationController.
// Genutzt wird sie von EveningAlarmReceiver und SystemEventReceiver; getrennt von ihnen, damit sie ohne Broadcast testbar ist.
package de.apps.kilocoach.notifications

import de.apps.kilocoach.domain.time.LogicalDay
import kotlinx.coroutines.flow.first

class ReminderHandler(
    private val deps: NotificationDependencies,
    private val scheduler: EveningAlarmScheduler,
    private val controller: NotificationController,
) {
    /** Plant den Alarm nach den aktuellen Einstellungen neu (Aus: löschen). */
    suspend fun reschedule() {
        scheduler.reschedule(deps.settingsRepository.observe().first())
    }

    /** Alarm ausgelöst: zuerst neu planen, dann (bei An) die Erinnerung für den logischen Heute-Tag zeigen, ohne Statusprüfung (D-81). */
    suspend fun onAlarm() {
        val settings = deps.settingsRepository.observe().first()
        scheduler.reschedule(settings)
        if (!settings.eveningReminderEnabled) return
        controller.show(LogicalDay.of(deps.clock.now(), deps.zoneProvider.zone()))
    }
}
