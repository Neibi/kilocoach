// Diese Datei definiert das Ergebnis einer KI-Schätzung: Name, Bestandteile mit Gramm und kcal/100 g (D-56) oder ersatzweise nur eine Gesamt-kcal-Zahl.
// Erzeugt wird es vom EstimateJsonParser (ai-estimation); Aufgabe 25b rechnet darauf. totalKcal summiert ungerundet und rundet erst am Ende (D-15).
package de.apps.kilocoach.domain.meal

/** Ein geschätzter Bestandteil: [grams] Gramm mit [kcalPer100g] kcal je 100 g. */
data class EstimatedComponent(val name: String, val grams: Int, val kcalPer100g: Double)

/** Geschätzte Mahlzeit. Genau eins von beidem ist gefüllt: [components] oder [fallbackKcal]. */
data class MealEstimate(
    val name: String,
    val components: List<EstimatedComponent>,
    val fallbackKcal: Int? = null,
) {
    /** Summe aller Bestandteile, erst am Ende gerundet; ohne Bestandteile der [fallbackKcal] (sonst 0). */
    fun totalKcal(): Int =
        if (components.isEmpty()) {
            fallbackKcal ?: 0
        } else {
            Math.round(components.sumOf { Nutrition.kcalFor(it.grams, it.kcalPer100g) }).toInt()
        }
}
