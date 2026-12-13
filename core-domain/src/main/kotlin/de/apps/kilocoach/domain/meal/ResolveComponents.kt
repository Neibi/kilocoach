// Diese Datei gleicht die Bestandteile einer KI-Schätzung mit dem Nährwertkatalog ab (D-59): ein BLS-Treffer ersetzt den KI-Brennwert, sonst bleibt der KI-Wert.
// Eingabe ist ein MealEstimate (CalorieEstimator, ai-estimation) und der FoodCatalog; das Ergebnis geht an MealComposition.fromEstimate (PhotoViewModel in feature-intake).
package de.apps.kilocoach.domain.meal

import de.apps.kilocoach.domain.food.FoodCatalog

/** BLS-Abgleich der Bestandteile (D-59). Gramm und Name bleiben die der KI; Ids wie in [MealComposition.fromEstimate] (`c0`, `c1`, …). */
class ResolveComponents(private val foodCatalog: FoodCatalog) {
    /** Bestandteile mit Herkunft; `null`, wenn die Schätzung keine Bestandteile hat (Fallback, D-56). */
    suspend operator fun invoke(estimate: MealEstimate): List<MealComponent>? {
        if (estimate.components.isEmpty()) return null
        return estimate.components.mapIndexed { i, c ->
            val match = foodCatalog.bestMatch(c.name)
            if (match != null) {
                MealComponent("c$i", c.name, c.grams, match.kcalPer100g, false, KcalSource.BLS, match.blsCode)
            } else {
                MealComponent("c$i", c.name, c.grams, c.kcalPer100g, false, KcalSource.AI, null)
            }
        }
    }
}
