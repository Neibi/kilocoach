// Diese Datei testet FoodNameNormalizer, FoodMatchRanker und FakeFoodCatalog mit der Fixture aus Aufgabe 25a (keine echten BLS-Namen).
// Eingaben sind feste FoodItems; geprüft werden Normalisierung, Zustandsregel, Bindestrich und Umlaute.
// Die Tests laufen mit :core-domain:test.
package de.apps.kilocoach.domain.food

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FoodMatchTest {
    private val items = listOf(
        FoodItem("A1", "Spaghetti, roh", 350.0),
        FoodItem("A2", "Spaghetti, gekocht", 150.0),
        FoodItem("A3", "Spaghetti Bolognese, Gericht", 130.0),
        FoodItem("A4", "Bolognese-Soße", 110.0),
        FoodItem("A5", "Käse, Parmesan", 390.0),
        FoodItem("A6", "Rapsöl", 884.0),
    )
    private val catalog = FakeFoodCatalog(items)

    @Test fun normalize() {
        assertEquals("kaese spaghetti 2 ss", FoodNameNormalizer.normalize("  Käse,  SPAGHETTI-2 ß "))
        assertEquals("", FoodNameNormalizer.normalize(" ,- "))
    }

    @Test fun exactName() = runTest { assertEquals("Spaghetti, gekocht", catalog.bestMatch("Spaghetti, gekocht")?.name) }
    @Test fun preparedBeatsRaw() = runTest { assertEquals("Spaghetti, gekocht", catalog.bestMatch("Spaghetti")?.name) }
    @Test fun parmesan() = runTest { assertEquals("Käse, Parmesan", catalog.bestMatch("Parmesan")?.name) }
    @Test fun hyphenIsSpace() = runTest { assertEquals("Bolognese-Soße", catalog.bestMatch("Bolognese Soße")?.name) }
    @Test fun umlautVariants() = runTest {
        assertEquals(catalog.bestMatch("Käse"), catalog.bestMatch("kaese"))
        assertEquals("Käse, Parmesan", catalog.bestMatch("kaese")?.name)
    }
    @Test fun noMatch() = runTest {
        assertNull(catalog.bestMatch("Tofu"))
        assertNull(catalog.bestMatch(" "))
    }
    @Test fun searchOrder() = runTest {
        val r = catalog.search("spag").map { it.name }
        assertEquals(listOf("Spaghetti, gekocht", "Spaghetti, roh", "Spaghetti Bolognese, Gericht"), r)
        assertEquals(1, catalog.search("spag", limit = 1).size)
    }
    @Test fun allWordsMustMatch() = runTest { assertNull(catalog.bestMatch("Spaghetti Tofu")) }
    @Test fun codeTieBreak() {
        val r = FoodMatchRanker.rank("x", listOf(FoodItem("B", "X", 1.0), FoodItem("A", "X", 1.0)))
        assertEquals(listOf("A", "B"), r.map { it.blsCode })
    }

    @Test fun wholeWordAndLeadBeatPrefixAndLateMatch() {
        val real = listOf(
            FoodItem("1", "Butterreis", 152.0),
            FoodItem("2", "Couscous mit Butter", 209.0),
            FoodItem("3", "Butter mild gesäuert", 747.0),
            FoodItem("4", "Reiskroketten mit Parmesan", 290.0),
            FoodItem("5", "Parmesan mind. 30 % Fett i. Tr.", 391.0),
        )
        assertEquals("Butter mild gesäuert", FoodMatchRanker.rank("Butter", real).first().name)
        assertEquals("Parmesan mind. 30 % Fett i. Tr.", FoodMatchRanker.rank("Parmesan", real).first().name)
    }

    @Test fun sideIngredientAfterConnectorIsRejected() = runTest {
        val c = FakeFoodCatalog(listOf(
            FoodItem("1", "Bohnen weiß, in Tomatensoße, Konserve", 94.0),
            FoodItem("2", "Vollkornbrot mit Quark", 213.0),
            FoodItem("3", "Kartoffeln gekocht, mit Kräuterquark", 101.0),
        ))
        assertNull(c.bestMatch("Tomatensoße"))
        assertNull(c.bestMatch("Quark"))
        assertEquals("1", c.bestMatch("Bohnen")?.blsCode)
        assertEquals("3", c.bestMatch("Kartoffeln gekocht")?.blsCode)
        assertEquals(1, c.search("Quark").size)
    }

    @Test fun compoundOfOtherFoodIsRejected() = runTest {
        val c = FakeFoodCatalog(listOf(
            FoodItem("1", "Haferflocken-Nussplätzchen", 517.0),
            FoodItem("2", "Vollmilchpulver", 483.0),
            FoodItem("3", "Butterreis", 152.0),
            FoodItem("4", "Hafer Flocken", 348.0),
        ))
        assertEquals("4", c.bestMatch("Hafer Flocken")?.blsCode)
        assertNull(c.bestMatch("Haferflocken"))
        assertNull(c.bestMatch("Vollmilch"))
        assertEquals("3", c.bestMatch("Butter")?.blsCode)
        assertEquals("2", c.search("vollmi").single().blsCode)
    }
}
