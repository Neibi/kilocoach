// Diese Datei prüft Name und kcal eines Gerichts: dieselben Regeln wie IntakeValidator, zusätzlich muss der Name unter den vorhandenen Gerichten eindeutig sein (ohne Groß-/Kleinschreibung, D-11).
// Aufgerufen wird sie vom DishListViewModel (feature-intake) beim Anlegen und Bearbeiten; die vorhandenen Gerichte kommen aus dem DishRepository.
// Sie liefert das Ergebnis von IntakeValidator, ergänzt um IntakeError.DUPLICATE.
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.model.Dish

object DishValidator {
    /** Prüft wie [IntakeValidator.validate]; ein gleicher Name (ignoriert Groß-/Kleinschreibung) bei einem anderen Gericht als [ownId] ergibt [IntakeError.DUPLICATE]. */
    fun validate(name: String, kcalText: String, existing: List<Dish>, ownId: String? = null): IntakeValidation {
        val base = IntakeValidator.validate(name, kcalText)
        val trimmed = name.trim()
        val duplicate = base.errors[IntakeField.NAME] == null &&
            existing.any { it.id != ownId && it.name.trim().equals(trimmed, ignoreCase = true) }
        if (!duplicate) return base
        return IntakeValidation(null, base.errors + (IntakeField.NAME to IntakeError.DUPLICATE))
    }
}
