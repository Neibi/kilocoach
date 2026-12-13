// Diese Datei definiert das Interface für den lesenden Zugriff auf Tagesdatensätze.
// Implementiert wird es in core-data (Aufgabe 05), in Tests durch FakeDayRepository.
// Genutzt wird es von ObserveDaySummaries und IntakeViewModel; der Status wird seit D-81 abgeleitet, nicht gespeichert.
package de.apps.kilocoach.domain.repository

import kotlinx.coroutines.flow.Flow
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.model.DayRecord

/**
 * Lesezugriff auf die Tagesdatensätze (D-7). Das Feld `closed` bleibt in Room und Export, wird aber ignoriert (D-81).
 */
interface DayRepository {

    /** Beobachtet die vorhandenen [DayRecord] von [from] bis [to], beide inklusive. Tage ohne Datensatz fehlen in der Liste. */
    fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<DayRecord>>
}
