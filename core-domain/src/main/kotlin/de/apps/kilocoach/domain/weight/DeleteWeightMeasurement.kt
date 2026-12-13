// Diese Datei löscht eine Gewichtsmessung, außer der Startmessung (sie ist das Startgewicht, D-79).
// Aufgerufen wird sie von WeightViewModel (feature-weight); die UI blendet das Papierkorb-Symbol über canDelete aus.
// Gelesen und gelöscht wird über Gewichts- und Einstellungs-Repository.
package de.apps.kilocoach.domain.weight

import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.first

/** Messung löschen; die Messung am Starttag ist gesperrt (D-72, D-79). */
class DeleteWeightMeasurement(
    private val weightRepo: WeightRepository,
    private val settingsRepo: SettingsRepository,
) {
    /** Löscht [id] und liefert die gelöschte Messung (für „Rückgängig“); wirft [IllegalArgumentException] bei unbekannter oder gesperrter Messung. */
    suspend operator fun invoke(id: String): WeightMeasurement {
        val measurement = requireNotNull(weightRepo.observeAll().first().firstOrNull { it.id == id }) { "Messung nicht gefunden" }
        require(canDelete(measurement, settingsRepo.observe().first().startDate)) { "Startmessung kann nicht gelöscht werden" }
        weightRepo.delete(id)
        return measurement
    }

    companion object {
        /** `false` für die Messung am [startDate]. */
        fun canDelete(measurement: WeightMeasurement, startDate: LogicalDate?): Boolean = measurement.logicalDate != startDate
    }
}
