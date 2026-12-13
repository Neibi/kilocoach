// Diese Datei speichert eine Gewichtsmessung: neu (Zeitstempel heute = jetzt, sonst 12:00 Ortszeit) oder bearbeitet (nur kg).
// Aufgerufen wird sie von WeightViewModel (feature-weight); gelesen und geschrieben wird über Gewichts- und Einstellungs-Repository.
// Am Starttag ersetzt eine neue Eingabe die Startmessung (D-72), ersetzt also die frühere Gewichtsregel von UpdateProfile.
package de.apps.kilocoach.domain.weight

import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import kotlinx.coroutines.flow.first
import java.time.LocalTime
import java.util.UUID

/**
 * Gewicht erfassen [G1]. Neu ([editId] = `null`): [kg] wird auf 0,1 gerundet, `timestamp` ist `Clock.now()` für den
 * logischen heutigen Tag, sonst 12:00 Ortszeit von [date]; `logicalDate` wird explizit gespeichert. Am Starttag gibt es genau
 * eine Messung (D-72): die vorhandene wird mit gleicher `id` ersetzt. Bearbeiten: nur `kg` (und `updatedAt`) ändern sich,
 * der Tag bleibt. Ungültige Eingabe führt zu [IllegalArgumentException].
 */
class SaveWeightMeasurement(
    private val weightRepo: WeightRepository,
    private val settingsRepo: SettingsRepository,
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    suspend operator fun invoke(date: LogicalDate, kg: Double, editId: String? = null) {
        require(WeightValidator.kgError(kg) == null) { "Ungültiges Gewicht" }
        val rounded = WeightValidator.round(kg)
        val now = clock.now()
        val zone = zoneProvider.zone()
        val today = LogicalDay.of(now, zone)
        val measurements = weightRepo.observeAll().first()

        if (editId != null) {
            val existing = requireNotNull(measurements.firstOrNull { it.id == editId }) { "Messung nicht gefunden" }
            weightRepo.upsert(existing.copy(kg = rounded, updatedAt = now))
            return
        }

        val startDate = settingsRepo.observe().first().startDate
        require(WeightValidator.dateError(date, startDate, today) == null) { "Ungültiges Datum" }
        val timestamp = if (date == today) now else date.value.atTime(LocalTime.NOON).atZone(zone).toInstant()
        val replaced = if (date == startDate) measurements.filter { it.logicalDate == date }.maxByOrNull { it.timestamp } else null
        weightRepo.upsert(
            WeightMeasurement(
                id = replaced?.id ?: newId(),
                updatedAt = now,
                logicalDate = date,
                timestamp = timestamp,
                kg = rounded,
            ),
        )
    }
}
