// Diese Datei bündelt die Grenzen für die Profileingaben und das Standarddefizit des Onboardings.
// Die Werte stammen aus D-72 (Aufgabe 09); ProfileValidator prüft gegen sie, CompleteOnboarding nutzt das Standarddefizit.
// Die Features zeigen die Grenzen in ihren Fehlertexten an, damit sie nur hier stehen.
package de.apps.kilocoach.domain.profile

/** Grenzen der Profileingaben [P1] und Standarddefizit, D-72. */
object ProfileLimits {
    /** Kleinste zulässige Körpergröße in cm, D-72. */
    const val HEIGHT_MIN_CM = 120

    /** Größte zulässige Körpergröße in cm, D-72. */
    const val HEIGHT_MAX_CM = 230

    /** Kleinstes zulässiges Gewicht in kg, D-72. */
    const val WEIGHT_MIN_KG = 30.0

    /** Größtes zulässiges Gewicht in kg, D-72. */
    const val WEIGHT_MAX_KG = 300.0

    /** Kleinstes zulässiges Alter (Jahr des logischen Tages minus Geburtsjahr), D-72. */
    const val AGE_MIN = 14

    /** Größtes zulässiges Alter, D-72. */
    const val AGE_MAX = 100

    /**
     * Standardzieldefizit in kcal/Tag der ersten Einstellungsperiode, D-72 ([E6]-Bereich, laut [E7] etwa 7,1 kg in 6 Monaten).
     * Bei gesperrtem Regler gilt stattdessen 0.
     */
    const val DEFAULT_TARGET_DEFICIT_KCAL = 300

    /** Zulässiger Geburtsjahr-Bereich am logischen Tag [todayYear], D-72. */
    fun birthYearRange(todayYear: Int): IntRange = (todayYear - AGE_MAX)..(todayYear - AGE_MIN)
}
