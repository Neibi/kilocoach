// Diese Datei ist ein In-Memory-Fake des DrinkTypeRepository auf MutableStateFlow-Basis.
// Tests befüllen ihn über upsert oder setAll; observeAll liefert den ganzen Bestand.
// Genutzt wird er in den Tests von core-domain (Getränketypen) und feature-intake über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.model.DrinkType
import de.apps.kilocoach.domain.repository.DrinkTypeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Fake für [DrinkTypeRepository]; [setAll] ersetzt den gesamten Bestand. */
class FakeDrinkTypeRepository(initial: List<DrinkType> = emptyList()) : DrinkTypeRepository {
    private val state = MutableStateFlow(initial)

    fun setAll(items: List<DrinkType>) {
        state.value = items
    }

    override fun observeAll(): Flow<List<DrinkType>> = state

    override suspend fun upsert(item: DrinkType) {
        state.update { list -> list.filterNot { it.id == item.id } + item }
    }

    override suspend fun delete(id: String) {
        state.update { list -> list.filterNot { it.id == id } }
    }
}
