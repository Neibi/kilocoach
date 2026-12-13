// Diese Datei enthält das Interface WeightDependencies mit allem, was das Feature weight von außen braucht:
// Gewichts- und Einstellungs-Repository (Messungen, Starttag), „heute“ (ObserveCurrentLogicalDate), die Use Cases zum Speichern und Löschen
// sowie ObserveForecast für die Prognosekarte.
// AppContainer (:app) implementiert es und übergibt es an weightGraph in WeightGraph.kt; WeightViewModel liest daraus.
package de.apps.kilocoach.weight

import de.apps.kilocoach.domain.forecast.ObserveForecast
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.time.ObserveCurrentLogicalDate
import de.apps.kilocoach.domain.weight.DeleteWeightMeasurement
import de.apps.kilocoach.domain.weight.SaveWeightMeasurement

/** Abhängigkeiten des Features weight. */
interface WeightDependencies {
    val weightRepository: WeightRepository
    val settingsRepository: SettingsRepository
    val observeCurrentLogicalDate: ObserveCurrentLogicalDate
    val saveWeightMeasurement: SaveWeightMeasurement
    val deleteWeightMeasurement: DeleteWeightMeasurement
    val observeForecast: ObserveForecast
}
