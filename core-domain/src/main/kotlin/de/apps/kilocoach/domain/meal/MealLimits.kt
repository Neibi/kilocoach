// Diese Datei legt die Grenzen eines Mahlzeit-Bestandteils fest (D-56, D-58): Gramm und kcal/100 g.
// EstimateJsonParser (ai-estimation) prüft damit die KI-Antwort, PhotoViewModel (feature-intake) die Eingaben im Lebensmittel-Sheet (26a).
package de.apps.kilocoach.domain.meal

/** Grenzen eines Bestandteils ([I4], D-56, D-58). */
object MealLimits {
    /** Mindestgewicht eines Bestandteils in g. */
    const val MIN_COMPONENT_GRAMS = 1

    /** Höchstgewicht eines Bestandteils in g. */
    const val MAX_COMPONENT_GRAMS = 2000

    /** Höchster Energiegehalt in kcal/100 g (reines Fett liegt bei etwa 900). */
    const val MAX_KCAL_PER_100G = 900
}
