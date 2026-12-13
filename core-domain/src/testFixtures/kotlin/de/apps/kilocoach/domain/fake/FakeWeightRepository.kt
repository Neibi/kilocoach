// Diese Datei ist ein In-Memory-Fake des WeightRepository auf MutableStateFlow-Basis.
// Tests befüllen ihn über upsert oder setAll; es gibt keine Persistenz.
// Genutzt wird er in den Tests von core-domain (04a, 04b) und anderer Module über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Fake für [WeightRepository]; [setAll] ersetzt den gesamten Bestand. */
class FakeWeightRepository(initial: List<WeightMeasurement> = emptyList()) : WeightRepository {
    private val state = MutableStateFlow(initial)

    fun setAll(items: List<WeightMeasurement>) {
        state.value = items
    }

    override fun observeAll(): Flow<List<WeightMeasurement>> = state

    override suspend fun upsert(m: WeightMeasurement) {
        state.update { list -> list.filterNot { it.id == m.id } + m }
    }

    override suspend fun delete(id: String) {
        state.update { list -> list.filterNot { it.id == id } }
    }
}
