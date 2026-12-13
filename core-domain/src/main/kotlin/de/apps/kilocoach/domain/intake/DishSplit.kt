// Diese Datei teilt die Gerichte für die Erfassung in Favoriten und übrige Gerichte (D-113): beide alphabetisch ohne Groß-/Kleinschreibung, die übrigen zusätzlich nach Suchtext gefiltert.
// Eingabe ist die Liste aus dem DishRepository und der Suchtext des Sheets „Gericht hinzufügen“; genutzt wird sie vom DishListViewModel (feature-intake).
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.model.Dish

/** Ergebnis von [splitDishes]: [favorites] für die Liste, [others] für das Sheet „Gericht hinzufügen“. */
data class DishSplit(val favorites: List<Dish>, val others: List<Dish>)

/** Favoriten alphabetisch; [DishSplit.others] = Nicht-Favoriten alphabetisch, gefiltert nach Teiltext von [query] (ohne Groß-/Kleinschreibung, leer = alle). */
fun splitDishes(dishes: List<Dish>, query: String = ""): DishSplit {
    val byName = compareBy<Dish> { it.name.lowercase() }
    val (favorites, rest) = dishes.partition { it.favorite }
    val q = query.trim()
    return DishSplit(favorites.sortedWith(byName), rest.filter { it.name.contains(q, ignoreCase = true) }.sortedWith(byName))
}
