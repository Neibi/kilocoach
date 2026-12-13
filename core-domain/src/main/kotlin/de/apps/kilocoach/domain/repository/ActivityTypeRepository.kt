// Diese Datei definiert das Interface für den Zugriff auf Aktivitätstypen.
// Implementiert wird es in core-data (Aufgabe 05), in Tests ggf. durch einen Fake.
// Genutzt wird es von den Erfassungs- und Verwaltungsansichten, ObserveDaySummaries.
package de.apps.kilocoach.domain.repository

import kotlinx.coroutines.flow.Flow
import de.apps.kilocoach.domain.model.ActivityType

/**
 * Zugriff auf Aktivitätstypen.
 */
interface ActivityTypeRepository {

    /** Beobachtet alle Aktivitätstypen. */
    fun observeAll(): Flow<List<ActivityType>>

    /** Legt einen Eintrag an oder ersetzt den mit gleicher id. */
    suspend fun upsert(item: ActivityType)

    /** Löscht den Eintrag mit der [id]. */
    suspend fun delete(id: String)
}
