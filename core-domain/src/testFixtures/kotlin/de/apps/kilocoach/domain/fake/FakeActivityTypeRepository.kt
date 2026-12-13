// Diese Datei ist ein In-Memory-Fake des ActivityTypeRepository auf MutableStateFlow-Basis.
// Tests befüllen ihn über upsert oder setAll; es gibt keine Persistenz.
// Genutzt wird er in den Tests von core-domain (04a, 04b) und anderer Module über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Fake für [ActivityTypeRepository]; [setAll] ersetzt den gesamten Bestand. */
class FakeActivityTypeRepository(initial: List<ActivityType> = emptyList()) : ActivityTypeRepository {
    private val state = MutableStateFlow(initial)

    fun setAll(items: List<ActivityType>) {
        state.value = items
    }

    override fun observeAll(): Flow<List<ActivityType>> = state

    override suspend fun upsert(item: ActivityType) {
        state.update { list -> list.filterNot { it.id == item.id } + item }
    }

    override suspend fun delete(id: String) {
        state.update { list -> list.filterNot { it.id == id } }
    }
}
