// Diese Datei legt einen manuell erfassten Aktivitäts-Eintrag an: UUID, Quelle MANUAL, Zeit aus der Clock, logischer Tag explizit vom Aufrufer.
// Aufgerufen wird sie vom ActivityViewModel (feature-activity); gespeichert wird über das ActivityRepository (AppContainer verdrahtet es).
// Der Eintrag speichert nur die Dauer in Minuten (D-113), kcal werden nie gespeichert.
package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import java.util.UUID

/** Manuelle Erfassung [A1]-[A4]. Mehrere Einträge pro Tag und Typ sind erlaubt. */
class AddActivityEntry(
    private val activityRepo: ActivityRepository,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    /**
     * Speichert und liefert den Eintrag mit [durationMin] Minuten (`distanceKm` bleibt `null`).
     * Wirft [IllegalArgumentException], wenn der Typ gesperrt ist ([ActivityEnergy.isEntryBlocked]).
     */
    suspend operator fun invoke(date: LogicalDate, type: ActivityType, durationMin: Int): ActivityEntry {
        require(!ActivityEnergy.isEntryBlocked(type)) { "Typ ist gesperrt" }
        val entry = ActivityEntry(
            id = newId(),
            updatedAt = clock.now(),
            logicalDate = date,
            typeId = type.id,
            durationMin = durationMin,
            distanceKm = null,
            source = ActivitySource.MANUAL,
            sourceApp = null,
            externalId = null,
            excluded = false,
        )
        activityRepo.upsert(entry)
        return entry
    }
}
