// Diese Testdatei prüft splitDishes: Favoriten und übrige Gerichte alphabetisch ohne Groß-/Kleinschreibung, Teiltext-Suche nur in den übrigen, leere Liste.
// Eingaben sind einfache Dish-Objekte ohne Fakes.
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.model.Dish
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class DishSplitTest {
    private fun dish(id: String, name: String, fav: Boolean = false) = Dish(id, Instant.EPOCH, name, 100, null, favorite = fav)

    private val all = listOf(dish("1", "birne"), dish("2", "Zwiebel", true), dish("3", "Apfel"), dish("4", "ananas", true), dish("5", "Käse"))

    @Test fun favoritesAndOthersAreSplitAndSorted() {
        val split = splitDishes(all)
        assertEquals(listOf("4", "2"), split.favorites.map { it.id })
        assertEquals(listOf("3", "1", "5"), split.others.map { it.id })
    }

    @Test fun querySearchesSubstringIgnoringCaseOnlyInOthers() {
        val split = splitDishes(all, " EL")
        assertEquals(listOf("4", "2"), split.favorites.map { it.id })
        assertEquals(listOf("3"), split.others.map { it.id })
        assertEquals(listOf("3"), splitDishes(all, "pF").others.map { it.id })
    }

    @Test fun emptyInput() = assertEquals(DishSplit(emptyList(), emptyList()), splitDishes(emptyList(), "x"))
}
