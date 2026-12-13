// Diese Datei definiert eine Getränkeart mit Kalorien pro Liter und den Schnellmengen, die der Nutzer für sie wählt (D-78).
// Getränkearten verwaltet das DrinkTypeRepository; der Nutzer legt sie in feature-intake an, bearbeitet und löscht sie.
// Das Flag favorite (D-110) bestimmt, ob die Getränkeart im Getränke-Reiter immer erscheint. Genutzt werden sie bei der Getränke-Eingabe über IntakeEntry.drinkTypeId und liters.
package de.apps.kilocoach.domain.model

import de.apps.kilocoach.domain.intake.DrinkAmounts
import java.time.Instant

/** Getränkeart; die kcal eines Eintrags ergeben sich aus [kcalPerLiter] mal Litern. [amountsMl] sind die Schnellmengen in ml (Teilmenge von [DrinkAmounts.ALLOWED_ML]); [favorite] = steht im Getränke-Reiter auch ohne Eintrag des Tages. */
data class DrinkType(
    val id: String,
    val updatedAt: Instant,
    val name: String,
    val kcalPerLiter: Int,
    val amountsMl: List<Int> = DrinkAmounts.DEFAULT_ML,
    val favorite: Boolean = false,
)
