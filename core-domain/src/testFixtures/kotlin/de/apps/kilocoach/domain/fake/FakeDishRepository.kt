// Diese Datei ist ein In-Memory-Fake des DishRepository auf MutableStateFlow-Basis.
// Tests befüllen ihn über upsert oder setAll; observeAll liefert den ganzen Bestand.
// Genutzt wird er in den Tests von core-domain (Gerichte) und feature-intake über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.repository.DishRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Fake für [DishRepository]; [setAll] ersetzt den gesamten Bestand. */
class FakeDishRepository(initial: List<Dish> = emptyList()) : DishRepository {
    private val state = MutableStateFlow(initial)

    fun setAll(items: List<Dish>) {
        state.value = items
    }

    override fun observeAll(): Flow<List<Dish>> = state

    override suspend fun upsert(item: Dish) {
        state.update { list -> list.filterNot { it.id == item.id } + item }
    }

    override suspend fun delete(id: String) {
        state.update { list -> list.filterNot { it.id == id } }
    }
}
