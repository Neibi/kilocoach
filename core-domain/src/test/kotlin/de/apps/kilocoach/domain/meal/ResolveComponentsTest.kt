// Diese Testdatei prüft ResolveComponents mit FakeFoodCatalog: BLS-Treffer ersetzt den KI-Wert (Quelle BLS, Code), Nicht-Treffer bleiben KI, Ids c0, c1, …, Fallback ergibt null.
package de.apps.kilocoach.domain.meal

import de.apps.kilocoach.domain.food.FakeFoodCatalog
import de.apps.kilocoach.domain.food.FoodItem
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResolveComponentsTest {
    private val catalog = FakeFoodCatalog(listOf(FoodItem("E100", "Spaghetti, gekocht", 158.0)))

    @Test fun matchesOnlyKnownComponents() = runTest {
        val estimate = MealEstimate(
            "Spaghetti Bolognese",
            listOf(
                EstimatedComponent("Spaghetti, gekocht", 250, 150.0),
                EstimatedComponent("Bolognese-Soße", 150, 110.0),
                EstimatedComponent("Parmesan", 10, 390.0),
            ),
        )
        val result = ResolveComponents(catalog)(estimate)!!
        assertEquals(listOf("c0", "c1", "c2"), result.map { it.id })
        assertEquals(158.0, result[0].kcalPer100g, 1e-9)
        assertEquals(KcalSource.BLS, result[0].source)
        assertEquals("E100", result[0].blsCode)
        assertEquals(250, result[0].grams)
        assertEquals(110.0, result[1].kcalPer100g, 1e-9)
        assertEquals(KcalSource.AI, result[1].source)
        assertNull(result[1].blsCode)
        assertEquals(390.0, result[2].kcalPer100g, 1e-9)
        assertEquals(KcalSource.AI, result[2].source)
    }

    @Test fun withoutComponentsReturnsNull() = runTest {
        assertNull(ResolveComponents(catalog)(MealEstimate("Pizza", emptyList(), 850)))
    }
}
