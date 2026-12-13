// Diese Datei enthält die Rechnung Liter mal kcal/l für Getränke mit Rundung nach D-15.
// Eingaben sind Liter und kcal/l eines DrinkType; genutzt wird sie von SaveDrinks (Eintrag-kcal zum Speicherzeitpunkt).
// Gerundet wird je Eintrag vor dem Summieren. Enthält auch die Grenzen und das Parsen der kcal/l für die Getränkeverwaltung (1 bis 9000, ganze Zahlen; Liköre liegen über 4000 kcal/l, D-106).
package de.apps.kilocoach.domain.intake

import kotlin.math.roundToInt

object DrinkKcal {
    /** kcal eines Getränkeeintrags [I7]: `roundToInt(liters * kcalPerLiter)` (D-15). */
    fun of(liters: Double, kcalPerLiter: Int): Int = (liters * kcalPerLiter).roundToInt()

    const val MIN_KCAL_PER_LITER = 1
    const val MAX_KCAL_PER_LITER = 9000

    /** Liest kcal/l als ganze Zahl in 1..9000; sonst `null`. */
    fun parseKcalPerLiter(text: String): Int? =
        text.trim().takeIf { it.matches(Regex("""\d{1,5}""")) }?.toInt()?.takeIf { it in MIN_KCAL_PER_LITER..MAX_KCAL_PER_LITER }
}
