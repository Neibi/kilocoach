// Diese Datei trägt ein Gericht als Zufuhr-Eintrag für einen gewählten Tag ein: Name, kcal und Bestandteile (D-104) werden kopiert, danach rückt das Gericht per lastUsedAt nach oben.
// Aufgerufen wird sie vom DishListViewModel (feature-intake); gespeichert wird über IntakeRepository und DishRepository (AppContainer verdrahtet sie).
// Reihenfolge: erst der Eintrag, dann das Gericht (Risiko ohne Transaktion: höchstens kein Sortier-Update).
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.DishRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.first
import java.util.UUID

/** Gericht antippen [I3]: `timestamp` ist der Erfassungszeitpunkt, `logicalDate` der gewählte Tag. */
class AddDishToDay(
    private val dishRepo: DishRepository,
    private val intakeRepo: IntakeRepository,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    /** Speichert und liefert den Eintrag (für „Rückgängig“); unbekannte [dishId] wirft [IllegalArgumentException]. */
    suspend operator fun invoke(dishId: String, date: LogicalDate): IntakeEntry {
        val dish = requireNotNull(dishRepo.observeAll().first().firstOrNull { it.id == dishId }) { "Gericht nicht gefunden" }
        val now = clock.now()
        val entry = IntakeEntry(
            id = newId(),
            updatedAt = now,
            logicalDate = date,
            timestamp = now,
            name = dish.name,
            kcal = dish.kcal,
            source = IntakeSource.DISH,
            dishId = dish.id,
            drinkTypeId = null,
            liters = null,
            composition = dish.composition,
        )
        intakeRepo.upsert(entry)
        dishRepo.upsert(dish.copy(lastUsedAt = now, updatedAt = now))
        return entry
    }
}
