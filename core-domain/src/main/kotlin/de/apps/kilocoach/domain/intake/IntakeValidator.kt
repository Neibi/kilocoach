// Diese Datei prüft die Eingaben für einen manuellen Zufuhr-Eintrag (Name und kcal als Text) und liefert je Feld einen Fehlerschlüssel.
// Sie nutzt IntakeLimits; aufgerufen wird sie von AddManualIntake und vom IntakeViewModel (feature-intake) beim Hinzufügen und Bearbeiten.
// DishValidator nutzt dieselben Typen (inkl. DUPLICATE für doppelte Gerichtenamen). Texte gehören der Oberfläche, hier gibt es nur Schlüssel.
package de.apps.kilocoach.domain.intake

/** Felder der Erfassung. */
enum class IntakeField { NAME, KCAL }

/** Fehlerschlüssel: leer, zu lang, keine Ganzzahl, außerhalb von 1..[IntakeLimits.MAX_KCAL_PER_ENTRY]; [DUPLICATE] nur beim Gericht (Name existiert schon). */
enum class IntakeError { REQUIRED, TOO_LONG, INVALID, OUT_OF_RANGE, DUPLICATE }

/** Geprüfte Eingabe: [name] getrimmt, [kcal] ganzzahlig. */
data class IntakeInput(val name: String, val kcal: Int)

/** Ergebnis der Prüfung: [input] ist genau dann gesetzt, wenn [errors] leer ist. */
data class IntakeValidation(val input: IntakeInput?, val errors: Map<IntakeField, IntakeError>)

object IntakeValidator {
    private val wholeNumber = Regex("-?\\d{1,9}")

    /** Prüft [name] (getrimmt, nicht leer, höchstens [IntakeLimits.MAX_NAME_LENGTH]) und [kcalText] (Ganzzahl 1..5000; Dezimal oder Text = [IntakeError.INVALID]). */
    fun validate(name: String, kcalText: String): IntakeValidation {
        val errors = mutableMapOf<IntakeField, IntakeError>()
        val trimmed = name.trim()
        when {
            trimmed.isEmpty() -> errors[IntakeField.NAME] = IntakeError.REQUIRED
            trimmed.length > IntakeLimits.MAX_NAME_LENGTH -> errors[IntakeField.NAME] = IntakeError.TOO_LONG
        }
        val text = kcalText.trim()
        var kcal: Int? = null
        when {
            text.isEmpty() -> errors[IntakeField.KCAL] = IntakeError.REQUIRED
            !wholeNumber.matches(text) -> errors[IntakeField.KCAL] = IntakeError.INVALID
            else -> {
                val value = text.toInt()
                if (value < IntakeLimits.MIN_KCAL_PER_ENTRY || value > IntakeLimits.MAX_KCAL_PER_ENTRY) {
                    errors[IntakeField.KCAL] = IntakeError.OUT_OF_RANGE
                } else {
                    kcal = value
                }
            }
        }
        return if (errors.isEmpty()) IntakeValidation(IntakeInput(trimmed, kcal!!), errors) else IntakeValidation(null, errors)
    }
}
