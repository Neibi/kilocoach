// Diese Datei löscht einen Aktivitätstyp nur, wenn kein Eintrag ihn mehr verwendet (die kcal werden aus dem Typ abgeleitet, D-75).
// Eingaben sind ActivityTypeRepository und ActivityRepository (hasEntriesForType); das Ergebnis zeigt die Typenliste im feature-activity.
// Aufgerufen wird sie vom ActivityTypeViewModel; AppContainer verdrahtet die Repositories.
package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.repository.ActivityTypeRepository

enum class DeleteActivityTypeResult { DELETED, BLOCKED_HAS_ENTRIES }

class DeleteActivityType(
    private val typeRepo: ActivityTypeRepository,
    private val activityRepo: ActivityRepository,
) {
    suspend operator fun invoke(typeId: String): DeleteActivityTypeResult {
        if (activityRepo.hasEntriesForType(typeId)) return DeleteActivityTypeResult.BLOCKED_HAS_ENTRIES
        typeRepo.delete(typeId)
        return DeleteActivityTypeResult.DELETED
    }
}
