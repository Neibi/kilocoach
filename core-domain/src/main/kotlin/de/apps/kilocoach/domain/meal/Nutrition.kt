// Diese Datei enthält die einzige Formel für kcal aus Gramm und Brennwert pro 100 g (D-56).
// Eingaben kommen aus EstimatedComponent (KI-Schätzung, Aufgabe 25) bzw. später aus Bestandteil-Listen (Aufgabe 25b);
// MealEstimate.totalKcal und die Vorschlag-UI nutzen sie. Gerundet wird nie hier, sondern erst am Ende (D-15).
package de.apps.kilocoach.domain.meal

object Nutrition {
    /** kcal für [grams] eines Lebensmittels mit [kcalPer100g]: g · kcal/100 g / 100 (ungerundet). */
    fun kcalFor(grams: Int, kcalPer100g: Double): Double = grams * kcalPer100g / 100.0
}
