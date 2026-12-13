// Diese Datei enthält das Interface DashboardDependencies mit allem, was das Feature dashboard von außen braucht:
// ObserveDaySummaries (alle Tageswerte), ObserveCurrentLogicalDate (heute, wechselt um 03:00) sowie für den Tagescheck die Repositories
// für Einträge, Aktivitäten und Einstellungen (Starttag) und weightReminderDays (Tage seit der letzten Wägung, wenn fällig [G1]). AppContainer (:app) implementiert es und übergibt es
// an dashboardGraph in DashboardGraph.kt; DashboardViewModel und DayCheckViewModel lesen daraus.
package de.apps.kilocoach.dashboard

import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.ObserveCurrentLogicalDate
import kotlinx.coroutines.flow.Flow

/** Abhängigkeiten des Features dashboard. */
interface DashboardDependencies {
    val observeDaySummaries: ObserveDaySummaries
    val observeCurrentLogicalDate: ObserveCurrentLogicalDate
    val intakeRepository: IntakeRepository
    val activityRepository: ActivityRepository
    val activityTypeRepository: ActivityTypeRepository
    val settingsRepository: SettingsRepository

    /** Tage seit der letzten Wägung, solange der Hinweis fällig ist ([G1], ab 2 Tage); `null` wenn nichts fällig ist. */
    val weightReminderDays: Flow<Int?>
}
