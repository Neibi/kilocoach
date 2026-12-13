// Diese Datei definiert das Interface für den Zugriff auf Aktivitäts-Einträge.
// Implementiert wird es in core-data (Aufgabe 05), in Tests durch FakeActivityRepository.
// Genutzt wird es von ObserveDaySummaries und den Erfassungsansichten.
package de.apps.kilocoach.domain.repository

import kotlinx.coroutines.flow.Flow
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.model.ActivityEntry

/**
 * Zugriff auf Aktivitäts-Einträge.
 */
interface ActivityRepository {

    /** Beobachtet alle Einträge des logischen Tages [date]. */
    fun observeDay(date: LogicalDate): Flow<List<ActivityEntry>>

    /** Beobachtet alle Einträge von [from] bis [to], beide Grenzen inklusive. */
    fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<ActivityEntry>>

    /** Legt einen Eintrag an oder ersetzt den mit gleicher id. */
    suspend fun upsert(entry: ActivityEntry)

    /** Löscht den Eintrag mit der [id]. */
    suspend fun delete(id: String)

    /** `true`, wenn mindestens ein Eintrag (auch ausgeblendeter) den Typ [typeId] verwendet. */
    suspend fun hasEntriesForType(typeId: String): Boolean

    /** Der zuletzt gespeicherte Eintrag (größtes `updatedAt`) des Typs [typeId] oder `null`; dient der Vorbelegung der Dauer (D-62). */
    suspend fun lastEntryOfType(typeId: String): ActivityEntry?
}
