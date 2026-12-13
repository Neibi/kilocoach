// Diese Datei enthält die Grenzen für manuell erfasste Mahlzeiten als benannte Konstanten.
// IntakeValidator prüft Eingaben dagegen; die Oberfläche (feature-intake) zeigt die Grenzen in Fehlermeldungen.
// Die Werte sind eine Vorgabe der Aufgabe 12 (D-75), nicht aus PROJECT.
package de.apps.kilocoach.domain.intake

/** Grenzen für einen Zufuhr-Eintrag ([I1]). */
object IntakeLimits {
    /** Höchstens so viele kcal pro Eintrag. */
    const val MAX_KCAL_PER_ENTRY = 5000

    /** Mindestens so viele kcal pro Eintrag. */
    const val MIN_KCAL_PER_ENTRY = 1

    /** Höchstens so viele Zeichen im (getrimmten) Namen. */
    const val MAX_NAME_LENGTH = 60
}
