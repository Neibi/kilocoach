// Diese Datei hält die Portionsfaktoren für klein und groß (D-57); mittel ist fest 1,00.
// Die Einstellung kommt aus den Settings (26a); MealComposition.applyPortion nutzt die Faktoren.
package de.apps.kilocoach.domain.meal

/** Auswahl des Portionsreglers; [ADJUSTED] = Gesamtgewicht wurde von Hand geändert (D-57). */
enum class PortionChoice { SMALL, MEDIUM, LARGE, ADJUSTED }

/**
 * Faktoren für klein (0,50–0,95) und groß (1,05–2,00). Ungültige Werte werfen [IllegalArgumentException]
 * (Konstruktor); [snapped] rundet vorher auf 0,05.
 */
data class PortionFactors(val small: Double = 0.75, val large: Double = 1.25) {
    init {
        require(small in SMALL_RANGE) { "small out of range: $small" }
        require(large in LARGE_RANGE) { "large out of range: $large" }
    }

    /** Faktor der Auswahl; [PortionChoice.ADJUSTED] hat keinen eigenen Faktor (null). */
    fun factorFor(choice: PortionChoice): Double? = when (choice) {
        PortionChoice.SMALL -> small
        PortionChoice.MEDIUM -> 1.0
        PortionChoice.LARGE -> large
        PortionChoice.ADJUSTED -> null
    }

    companion object {
        val SMALL_RANGE = 0.50..0.95
        val LARGE_RANGE = 1.05..2.00

        /** Rundet auf Schritte von 0,05. */
        fun snap(value: Double): Double = Math.round(value * 20.0) / 20.0

        /** Rundet beide Werte auf 0,05 und prüft dann die Bereiche. */
        fun snapped(small: Double, large: Double): PortionFactors = PortionFactors(snap(small), snap(large))
    }
}
