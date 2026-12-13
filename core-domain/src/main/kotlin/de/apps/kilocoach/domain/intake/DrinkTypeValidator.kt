// Diese Datei prüft die Eingaben für ein Getränk: Name (eindeutig, höchstens 60 Zeichen, D-11), kcal/l (1 bis 9000) und die Auswahl der Schnellmengen (mindestens eine, nur erlaubte).
// Aufgerufen wird sie vom DrinkTypeListViewModel (feature-intake); die vorhandenen Getränke kommen aus dem DrinkTypeRepository.
// Sie liefert entweder ein fertiges DrinkTypeInput oder Fehler je Feld (IntakeError, ergänzt um den Fehler der Mengen).
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.model.DrinkType

/** Gültige Eingabe für ein Getränk. */
data class DrinkTypeInput(val name: String, val kcalPerLiter: Int, val amountsMl: List<Int>)

/** Ergebnis von [DrinkTypeValidator.validate]: [input] ist `null`, wenn [nameError], [kcalError] oder [amountsInvalid] gesetzt sind. */
data class DrinkTypeValidation(
    val input: DrinkTypeInput?,
    val nameError: IntakeError? = null,
    val kcalError: IntakeError? = null,
    val amountsInvalid: Boolean = false,
)

object DrinkTypeValidator {
    fun validate(name: String, kcalText: String, amountsMl: Set<Int>, existing: List<DrinkType>, ownId: String? = null): DrinkTypeValidation {
        val trimmed = name.trim()
        val nameError = when {
            trimmed.isEmpty() -> IntakeError.REQUIRED
            trimmed.length > IntakeLimits.MAX_NAME_LENGTH -> IntakeError.TOO_LONG
            existing.any { it.id != ownId && it.name.trim().equals(trimmed, ignoreCase = true) } -> IntakeError.DUPLICATE
            else -> null
        }
        val kcalTrimmed = kcalText.trim()
        val kcal = DrinkKcal.parseKcalPerLiter(kcalTrimmed)
        val kcalError = when {
            kcal != null -> null
            kcalTrimmed.isEmpty() -> IntakeError.REQUIRED
            kcalTrimmed.matches(Regex("""\d{1,5}""")) -> IntakeError.OUT_OF_RANGE
            else -> IntakeError.INVALID
        }
        val sorted = DrinkAmounts.ALLOWED_ML.filter { it in amountsMl }
        val amountsInvalid = sorted.isEmpty() || sorted.size != amountsMl.size
        if (nameError != null || kcalError != null || amountsInvalid) return DrinkTypeValidation(null, nameError, kcalError, amountsInvalid)
        return DrinkTypeValidation(DrinkTypeInput(trimmed, kcal!!, sorted))
    }
}
