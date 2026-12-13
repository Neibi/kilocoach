// Diese Testdatei prüft Nutrition.kcalFor und MealEstimate.totalKcal: das Beispiel Spaghetti Bolognese (579 kcal),
// Runden erst am Ende der Summe (D-15), Fallback-Fälle und die leere Schätzung.
package de.apps.kilocoach.domain.meal

import kotlin.test.Test
import kotlin.test.assertEquals

class MealEstimateTest {
    @Test fun kcalForIsUnrounded() {
        assertEquals(375.0, Nutrition.kcalFor(250, 150.0), 1e-9)
        assertEquals(1.5, Nutrition.kcalFor(1, 150.0), 1e-9)
        assertEquals(0.0, Nutrition.kcalFor(100, 0.0), 1e-9)
    }

    @Test fun bologneseTotals579() {
        val estimate = MealEstimate(
            "Spaghetti Bolognese",
            listOf(
                EstimatedComponent("Spaghetti, gekocht", 250, 150.0),
                EstimatedComponent("Bolognese-Soße", 150, 110.0),
                EstimatedComponent("Parmesan", 10, 390.0),
            ),
        )
        assertEquals(579, estimate.totalKcal())
    }

    @Test fun roundsOnlyAtTheEnd() {
        // Einzeln gerundet wären es 2 + 2 = 4; ungerundet 1,5 + 1,5 = 3.
        val estimate = MealEstimate("X", listOf(EstimatedComponent("a", 1, 150.0), EstimatedComponent("b", 1, 150.0)))
        assertEquals(3, estimate.totalKcal())
    }

    @Test fun fallbackAndEmpty() {
        assertEquals(320, MealEstimate("Salat", emptyList(), 320).totalKcal())
        assertEquals(0, MealEstimate("Nichts", emptyList()).totalKcal())
    }
}
