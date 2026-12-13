// Diese Datei entscheidet, ob der Dashboard-Hinweis „Gewicht eintragen“ fällig ist ([G1], D-29).
// Eingaben sind der Tag der letzten Messung, der heutige logische Tag und der Anlagetag des Profils; sie kommen aus dem AppContainer (:app).
// Genutzt wird sie für den Fluss weightReminderDays, den feature-dashboard als Hinweiskarte anzeigt.
package de.apps.kilocoach.domain.weight

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.temporal.ChronoUnit

/** Regel der Gewichtserinnerung [G1]: fällig, wenn die letzte Messung mindestens [DUE_AFTER_DAYS] Tage zurückliegt. */
object WeightReminder {
    /** Ab so vielen Tagen seit der letzten Messung erscheint der Hinweis. */
    const val DUE_AFTER_DAYS = 2

    /** Tage seit der letzten Messung; ohne Messung zählt [profileCreated] als letzte ([P2]). */
    fun daysSince(lastMeasurementDate: LogicalDate?, today: LogicalDate, profileCreated: LogicalDate): Int =
        ChronoUnit.DAYS.between((lastMeasurementDate ?: profileCreated).value, today.value).toInt()

    /** `true`, wenn [daysSince] ≥ [DUE_AFTER_DAYS]. */
    fun isDue(lastMeasurementDate: LogicalDate?, today: LogicalDate, profileCreated: LogicalDate): Boolean =
        daysSince(lastMeasurementDate, today, profileCreated) >= DUE_AFTER_DAYS

    /** Tage seit der letzten Messung, wenn der Hinweis fällig ist, sonst `null`. */
    fun dueDays(lastMeasurementDate: LogicalDate?, today: LogicalDate, profileCreated: LogicalDate): Int? =
        daysSince(lastMeasurementDate, today, profileCreated).takeIf { it >= DUE_AFTER_DAYS }
}
