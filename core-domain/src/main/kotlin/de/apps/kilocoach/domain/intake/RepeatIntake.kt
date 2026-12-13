// Diese Datei legt einen „Nachschlag“ an (D-113): eine Kopie eines vorhandenen Zufuhr-Eintrags mit neuer Id und aktuellem Zeitstempel aus der Clock.
// Aufgerufen wird sie vom IntakeViewModel (Dialog „Noch einmal“) und vom PhotoViewModel (Kopier-Modus der Vorschlag-Seite); gespeichert wird über das IntakeRepository.
// Quelle, dishId, Tag und (sofern nicht ersetzt) Bestandteile bleiben vom Original; das Original und lastUsedAt eines Gerichts werden nicht verändert.
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.time.Clock
import java.util.UUID

/** Nachschlag (D-113): neuer Eintrag nach dem Muster von [source]; [name]/[kcal] werden wie bei der manuellen Eingabe geprüft. */
class RepeatIntake(
    private val intakeRepo: IntakeRepository,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    /**
     * Liefert den neuen Eintrag oder `null`, wenn [IntakeValidator] Name oder kcal ablehnt (dann wird nichts geschrieben).
     * [composition] ersetzt die Bestandteile des Originals (Vorschlag-Seite im Kopier-Modus), sonst werden sie kopiert;
     * sie wird wie bei [UpdatePhotoIntake] nur bei `editable` und nie bei `DRINK` gespeichert. Getränke-Einträge behalten ihre Liter und Klickzähler.
     */
    suspend operator fun invoke(
        source: IntakeEntry,
        name: String = source.name,
        kcal: Int = source.kcal,
        composition: MealComposition? = source.composition,
    ): IntakeEntry? {
        val input = IntakeValidator.validate(name, kcal.toString()).input ?: return null
        val now = clock.now()
        val entry = source.copy(
            id = newId(),
            updatedAt = now,
            timestamp = now,
            name = input.name,
            kcal = input.kcal,
            composition = composition.takeIf { source.source != IntakeSource.DRINK && it?.editable == true },
        )
        intakeRepo.upsert(entry)
        return entry
    }
}
