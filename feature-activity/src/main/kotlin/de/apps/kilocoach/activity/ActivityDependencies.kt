// Diese Datei enthält das Interface ActivityDependencies mit allem, was das Feature activity von außen braucht:
// Repositories für Einträge, Typen und Einstellungen (startDate), die Uhr, ObserveDaySummaries (BMR des Tages) und die Use Cases AddActivityEntry und DeleteActivityType.
// AppContainer (:app) implementiert es und übergibt es an activityGraph in ActivityGraph.kt; die ViewModels lesen daraus.
package de.apps.kilocoach.activity

import de.apps.kilocoach.domain.activity.AddActivityEntry
import de.apps.kilocoach.domain.activity.DeleteActivityType
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.ObserveCurrentLogicalDate

/** Abhängigkeiten des Features activity. */
interface ActivityDependencies {
    val activityRepository: ActivityRepository
    val activityTypeRepository: ActivityTypeRepository
    val settingsRepository: SettingsRepository
    val clock: Clock
    val observeCurrentLogicalDate: ObserveCurrentLogicalDate
    val observeDaySummaries: ObserveDaySummaries
    val addActivityEntry: AddActivityEntry
    val deleteActivityType: DeleteActivityType
}
