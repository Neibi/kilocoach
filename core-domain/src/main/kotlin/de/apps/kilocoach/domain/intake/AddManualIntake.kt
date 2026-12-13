// Diese Datei legt einen Zufuhr-Eintrag an (Standardquelle MANUAL, für die Foto-Erfassung PHOTO_AI): UUID, Erfassungszeit aus der Clock, logischer Tag explizit vom Aufrufer.
// Aufgerufen wird sie vom IntakeViewModel und vom PhotoViewModel (feature-intake); gespeichert wird über das IntakeRepository (AppContainer verdrahtet es).
// Der Abschluss-Status des Tages bleibt unberührt ([T4]).
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import java.util.UUID

/**
 * Manuelle Erfassung [I1]; [composition] wird bei jeder Quelle außer `DRINK` und nur bei `editable` gespeichert (D-90, „Mit Zutaten erfassen“).
 * `timestamp` ist der Erfassungszeitpunkt, `logicalDate` der gewählte Tag (auch rückwirkend, [T4]).
 */
class AddManualIntake(
    private val intakeRepo: IntakeRepository,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    /** Speichert und liefert den Eintrag; wirft [IllegalArgumentException], wenn [IntakeValidator] die Eingabe ablehnt. */
    suspend operator fun invoke(
        date: LogicalDate,
        name: String,
        kcal: Int,
        source: IntakeSource = IntakeSource.MANUAL,
        composition: MealComposition? = null,
    ): IntakeEntry {
        val input = requireNotNull(IntakeValidator.validate(name, kcal.toString()).input) { "Ungültige Eingabe" }
        val now = clock.now()
        val entry = IntakeEntry(
            id = newId(),
            updatedAt = now,
            logicalDate = date,
            timestamp = now,
            name = input.name,
            kcal = input.kcal,
            source = source,
            dishId = null,
            drinkTypeId = null,
            liters = null,
            composition = composition.takeIf { source != IntakeSource.DRINK && it?.editable == true },
        )
        intakeRepo.upsert(entry)
        return entry
    }
}
