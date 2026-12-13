// Diese Datei definiert einen Zufuhr-Eintrag (Essen oder Getränk) samt seiner Herkunft.
// Einträge entstehen durch Eingabe, Gerichte, Foto-KI, Barcode oder Getränke und liegen im IntakeRepository.
// Genutzt werden sie von ObserveDaySummaries für die Tageszufuhr; Foto-Einträge tragen zusätzlich ihre MealComposition (D-90), Getränke ihre Klickzähler (D-101).
package de.apps.kilocoach.domain.model

import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant

/** Herkunft eines [IntakeEntry]. */
enum class IntakeSource { MANUAL, DISH, PHOTO_AI, BARCODE, DRINK }

/**
 * Zufuhr-Eintrag in kcal (PROJECT [T2]). [logicalDate] wird explizit gespeichert ([T1]).
 * [dishId] gehört zu [IntakeSource.DISH], [drinkTypeId] und [liters] zu [IntakeSource.DRINK].
 * [composition] (D-90) hält die Bestandteile eines Foto-Eintrags ([IntakeSource.PHOTO_AI], nur bei `editable`), sonst `null`.
 * [drinkTaps] (D-101, nur [IntakeSource.DRINK], sonst leer): Zähler je Menge in ml, Liter bleiben maßgeblich für kcal.
 */
data class IntakeEntry(
    val id: String,
    val updatedAt: Instant,
    val logicalDate: LogicalDate,
    val timestamp: Instant,
    val name: String,
    val kcal: Int,
    val source: IntakeSource,
    val dishId: String?,
    val drinkTypeId: String?,
    val liters: Double?,
    val composition: MealComposition? = null,
    val drinkTaps: Map<Int, Int> = emptyMap(),
)
