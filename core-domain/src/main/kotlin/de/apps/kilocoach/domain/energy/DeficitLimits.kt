// Diese Datei berechnet die Obergrenze des Defizit-Sliders und die wählbaren Slider-Stufen.
// Eingaben sind das ⌀-TDEE der letzten Tage (Aufgabe 04/10, null ohne Historie), der Grundumsatz und der Basisfaktor.
// Genutzt wird sie von der Zielmarke (10) und dem Onboarding (09); bei locked zeigt die UI einen Hinweis.
package de.apps.kilocoach.domain.energy

import kotlin.math.floor

/**
 * Obergrenze des Defizit-Sliders in kcal ([valueKcal], nie negativ). [locked] ist `true`, wenn der Wert
 * unter [EnergyConstants.DEFICIT_MIN] liegt; die UI zeigt dann einen Hinweis statt des Sliders.
 */
data class DeficitMax(val valueKcal: Int, val locked: Boolean)

/** Slider-Grenzen für das Tagesdefizit, [E6]/D-26. */
object DeficitLimits {

    /**
     * Maximales Defizit, [E6]/D-26/D-64: min(500, Basis − Mindestzufuhr), abgerundet auf Vielfache von 25 und nie negativ.
     * Basis ist [avgTdee], ohne Historie (null) [bmr]·[baseFactor]. Mindestzufuhr siehe [EnergyCalculator.minIntake].
     * [DeficitMax.locked] ist `true` bei Maximum < 100 (genau 100 ist nicht gesperrt).
     */
    fun maxDeficit(avgTdee: Double?, bmr: Double, baseFactor: Double): DeficitMax {
        val base = avgTdee ?: (bmr * baseFactor)
        val diff = base - EnergyCalculator.minIntake(bmr)
        val step = EnergyConstants.DEFICIT_STEP
        val floored = (floor(diff / step) * step).toInt()
        val value = minOf(EnergyConstants.DEFICIT_MAX, floored).coerceAtLeast(0)
        return DeficitMax(value, locked = value < EnergyConstants.DEFICIT_MIN)
    }

    /** Wählbare Defizit-Stufen von 100 bis [max] in 25er-Schritten; leer, wenn [max] < 100, [E6]/D-26/D-64. */
    fun steps(max: Int): List<Int> =
        if (max < EnergyConstants.DEFICIT_MIN) {
            emptyList()
        } else {
            (EnergyConstants.DEFICIT_MIN..max step EnergyConstants.DEFICIT_STEP).toList()
        }
}
