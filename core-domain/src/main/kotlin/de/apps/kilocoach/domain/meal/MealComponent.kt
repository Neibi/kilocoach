// Diese Datei definiert einen Bestandteil einer Mahlzeit (Name, Gramm, kcal/100 g, Sperrkennzeichen, Herkunft des Brennwerts).
// Bestandteile liegen nur im Speicher der Foto-/Bearbeiten-UI (26, 26a) und werden nie gespeichert (D-57, D-58).
package de.apps.kilocoach.domain.meal

import kotlin.math.roundToInt

/** Herkunft des Brennwerts: BLS-Treffer, KI-Schätzung oder Nutzereingabe. */
enum class KcalSource { BLS, AI, USER }

/** Ein Bestandteil: [grams] Gramm mit [kcalPer100g]; [locked] = Gewicht wurde vom Nutzer festgelegt (D-58). */
data class MealComponent(
    val id: String,
    val name: String,
    val grams: Int,
    val kcalPer100g: Double,
    val locked: Boolean = false,
    val source: KcalSource = KcalSource.AI,
    val blsCode: String? = null,
) {
    /** kcal dieses Bestandteils für die Anzeige: [Nutrition.kcalFor] auf ganze kcal gerundet (die Summe der Mahlzeit rundet erst am Ende, [MealComposition.kcal]). */
    fun kcal(): Int = Nutrition.kcalFor(grams, kcalPer100g).roundToInt()
}
