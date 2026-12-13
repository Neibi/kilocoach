// Diese Datei ist ein Fake der StepsSource für Tests: Status, Berechtigung und Tagesschritte sind frei setzbar.
// dailySteps liefert nur Tage, für die Schritte gesetzt sind, und merkt sich die angefragten Tage.
// Genutzt wird er in den Tests von core-domain und anderer Module über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.activity.StepsAvailability
import de.apps.kilocoach.domain.activity.StepsSource
import de.apps.kilocoach.domain.time.LogicalDate

class FakeStepsSource(
    var availability: StepsAvailability = StepsAvailability.AVAILABLE,
    var permitted: Boolean = true,
    var steps: Map<LogicalDate, Long> = emptyMap(),
) : StepsSource {
    /** Beim letzten Aufruf von [dailySteps] angefragte Tage; `null`, wenn nie gelesen wurde. */
    var requested: List<LogicalDate>? = null

    override fun availability(): StepsAvailability = availability

    override suspend fun hasPermission(): Boolean = permitted

    override suspend fun dailySteps(dates: List<LogicalDate>): Map<LogicalDate, Long> {
        requested = dates
        return steps.filterKeys { it in dates }
    }
}
