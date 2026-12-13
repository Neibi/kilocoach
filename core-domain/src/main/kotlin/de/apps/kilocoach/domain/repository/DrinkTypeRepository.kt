// Diese Datei definiert das Interface für den Zugriff auf Getränkearten.
// Implementiert wird es in core-data (Aufgabe 05), in Tests ggf. durch einen Fake.
// Genutzt wird es von den Erfassungs- und Verwaltungsansichten.
package de.apps.kilocoach.domain.repository

import kotlinx.coroutines.flow.Flow
import de.apps.kilocoach.domain.model.DrinkType

/**
 * Zugriff auf Getränkearten.
 */
interface DrinkTypeRepository {

    /** Beobachtet alle Getränkearten. */
    fun observeAll(): Flow<List<DrinkType>>

    /** Legt einen Eintrag an oder ersetzt den mit gleicher id. */
    suspend fun upsert(item: DrinkType)

    /** Löscht den Eintrag mit der [id]. */
    suspend fun delete(id: String)
}
