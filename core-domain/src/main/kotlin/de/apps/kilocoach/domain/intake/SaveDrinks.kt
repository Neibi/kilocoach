// Diese Datei speichert die Getränke eines Tages [I7]: je Getränketyp höchstens ein IntakeEntry (Quelle DRINK), Liter > 0 legt an oder aktualisiert, 0 oder leer löscht (samt Klickzählern, D-101).
// Eingaben sind Tag und Liter je Typ-id (DrinksViewModel in feature-intake); kcal werden mit dem kcal/l zum Speicherzeitpunkt berechnet (DrinkKcal).
// Gespeichert wird über IntakeRepository und DrinkTypeRepository; spätere Änderungen der kcal/l berühren bestehende Einträge nicht.
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.DrinkTypeRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.first
import java.util.UUID

class SaveDrinks(
    private val intakeRepo: IntakeRepository,
    private val drinkTypeRepo: DrinkTypeRepository,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    /**
     * Setzt die Getränke von [date]. [litersByType] enthält je Typ-id die Liter (`null` oder <= 0 löscht den Eintrag);
     * Typen, die nicht in der Map stehen, bleiben unberührt.
     * [tapsByType] (D-101): Typen mit Eintrag bekommen genau diese (normalisierten) Zähler, Typen ohne Eintrag behalten die Zähler des bestehenden Eintrags. Ein gelöschter Typ (Eintrag verweist noch auf ihn) kann nur noch zurückgesetzt, nicht erhöht werden (D-78). Liefert die Summe der Getränke-kcal des Tages nach dem Speichern.
     */
    suspend operator fun invoke(date: LogicalDate, litersByType: Map<String, Double?>,
        tapsByType: Map<String, Map<Int, Int>> = emptyMap(),
    ): Int {
        val types = drinkTypeRepo.observeAll().first().associateBy { it.id }
        val existing = intakeRepo.observeDay(date).first().filter { it.source == IntakeSource.DRINK }
        val now = clock.now()
        litersByType.forEach { (typeId, liters) ->
            val type = types[typeId]
            val own = existing.filter { it.drinkTypeId == typeId }
            val keep = own.firstOrNull()
            own.drop(1).forEach { intakeRepo.delete(it.id) }
            if (liters == null || liters <= 0.0) {
                keep?.let { intakeRepo.delete(it.id) }
            } else if (type != null) {
                intakeRepo.upsert(
                    IntakeEntry(
                        id = keep?.id ?: newId(),
                        updatedAt = now,
                        logicalDate = date,
                        timestamp = keep?.timestamp ?: now,
                        name = type.name,
                        kcal = DrinkKcal.of(liters, type.kcalPerLiter),
                        source = IntakeSource.DRINK,
                        dishId = null,
                        drinkTypeId = typeId,
                        liters = liters,
                        drinkTaps = tapsByType[typeId]?.let(DrinkTapCounts::normalize) ?: keep?.drinkTaps.orEmpty(),
                    ),
                )
            }
        }
        return intakeRepo.observeDay(date).first().filter { it.source == IntakeSource.DRINK }.sumOf { it.kcal }
    }
}
