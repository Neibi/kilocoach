// Diese Datei definiert das Interface für den Zugriff auf Gewichtsmessungen.
// Implementiert wird es in core-data (Aufgabe 05), in Tests durch FakeWeightRepository.
// Genutzt wird es von ObserveDaySummaries und der Gewichtsansicht.
package de.apps.kilocoach.domain.repository

import kotlinx.coroutines.flow.Flow
import de.apps.kilocoach.domain.weight.WeightMeasurement

/**
 * Zugriff auf alle Gewichtsmessungen.
 */
interface WeightRepository {

    /** Beobachtet alle Messungen (der Trend braucht die gesamte Historie, [G2]). */
    fun observeAll(): Flow<List<WeightMeasurement>>

    /** Legt eine Messung an oder ersetzt die mit gleicher [WeightMeasurement.id]. */
    suspend fun upsert(m: WeightMeasurement)

    /** Löscht die Messung mit der [id]. */
    suspend fun delete(id: String)
}
