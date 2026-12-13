// Diese Datei definiert ein gespeichertes Gericht mit fester Kalorienzahl.
// Gerichte verwaltet das DishRepository, angelegt werden sie in der Gerichte-Verwaltung.
// Genutzt werden sie bei der Zufuhr-Eingabe über IntakeEntry.dishId; optional tragen sie ihre Bestandteile (D-104), ihre Herkunft (D-113) und ein Favoriten-Flag.
package de.apps.kilocoach.domain.model

import de.apps.kilocoach.domain.meal.MealComposition
import java.time.Instant

/** Herkunft eines Gerichts (D-113): von Hand, aus einem Foto oder per Barcode angelegt; bestimmt das Symbol in Tagessumme und Gerichteliste. */
enum class DishOrigin { MANUAL, PHOTO, BARCODE }

/** Gespeichertes Gericht; [lastUsedAt] sortiert die Vorschläge nach letzter Nutzung, [composition] sind die optionalen Bestandteile (D-104), [origin] die Herkunft (D-113), [favorite] das Favoriten-Flag (Logik in Aufgabe 44). */
data class Dish(
    val id: String,
    val updatedAt: Instant,
    val name: String,
    val kcal: Int,
    val lastUsedAt: Instant?,
    val composition: MealComposition? = null,
    val origin: DishOrigin = DishOrigin.MANUAL,
    val favorite: Boolean = false,
)
