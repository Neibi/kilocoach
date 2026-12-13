// Diese Datei definiert das Interface für den Zugriff auf Zufuhr-Einträge.
// Implementiert wird es in core-data (Aufgabe 05), in Tests durch FakeIntakeRepository.
// Genutzt wird es von ObserveDaySummaries und den Erfassungsansichten.
package de.apps.kilocoach.domain.repository

import kotlinx.coroutines.flow.Flow
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.model.IntakeEntry

/**
 * Zugriff auf Zufuhr-Einträge.
 */
interface IntakeRepository {

    /** Beobachtet alle Einträge des logischen Tages [date]. */
    fun observeDay(date: LogicalDate): Flow<List<IntakeEntry>>

    /** Beobachtet alle Einträge von [from] bis [to], beide Grenzen inklusive. */
    fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<IntakeEntry>>

    /** Legt einen Eintrag an oder ersetzt den mit gleicher id. */
    suspend fun upsert(entry: IntakeEntry)

    /** Löscht den Eintrag mit der [id]. */
    suspend fun delete(id: String)
}
