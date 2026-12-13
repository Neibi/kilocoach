// Diese Datei ändert einen vorhandenen Foto-Eintrag (Name, kcal, Bestandteile) nach der Nachbearbeitung (Aufgabe 26c, D-90).
// Aufgerufen wird sie vom PhotoViewModel (feature-intake) im Bearbeiten-Modus; gespeichert wird über das IntakeRepository.
// id, logicalDate, timestamp und Quelle bleiben erhalten, updatedAt kommt aus der Clock.
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.time.Clock

/** Speichert Änderungen an einem Foto-Eintrag (D-90); [composition] wird bei jeder Quelle außer `DRINK` und nur bei `editable` übernommen. */
class UpdatePhotoIntake(
    private val intakeRepo: IntakeRepository,
    private val clock: Clock,
) {
    /** Liefert den gespeicherten Eintrag oder `null`, wenn [IntakeValidator] Name oder kcal ablehnt (dann wird nichts geschrieben). */
    suspend operator fun invoke(entry: IntakeEntry, name: String, kcal: Int, composition: MealComposition?): IntakeEntry? {
        val input = IntakeValidator.validate(name, kcal.toString()).input ?: return null
        val updated = entry.copy(
            updatedAt = clock.now(),
            name = input.name,
            kcal = input.kcal,
            composition = composition.takeIf { entry.source != IntakeSource.DRINK && it?.editable == true },
        )
        intakeRepo.upsert(updated)
        return updated
    }
}
