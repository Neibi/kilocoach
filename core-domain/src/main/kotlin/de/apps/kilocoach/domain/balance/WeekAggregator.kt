// Diese Datei aggregiert die DaySummary-Werte einer ISO-Woche zur WeekSummary (Anzahl Tage, abgeschlossene Tage, Summe, Durchschnitt).
// Eingaben sind die Tage aus ObserveDaySummaries, das Startdatum und das heutige logische Datum.
// Genutzt wird sie von ObserveWeekSummaries und damit von der Wochenauswertung (Aufgabe 21) und dem Dashboard (Aufgabe 15).
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalWeek
import de.apps.kilocoach.domain.time.WeekId
import kotlin.math.roundToInt

/**
 * Wochenauswertung ([T6], [T7]). [daysInWeek] ist n (Tage der Woche ab Start bis heute, D-24),
 * [closedDays] ist x (nur `CLOSED`, [T3]). Ohne genug Daten sind [avgBalance] und [sumBalance] `null`.
 */
data class WeekSummary(
    val week: WeekId,
    val daysInWeek: Int,
    val closedDays: Int,
    val enoughData: Boolean,
    val avgBalance: Int?,
    val sumBalance: Int?,
)

object WeekAggregator {
    /** Mindestanzahl abgeschlossener Tage, ab der eine Woche Durchschnitt und Summe zeigt ([T7]). */
    const val MIN_CLOSED_DAYS_PER_WEEK = 3

    /**
     * Fasst [week] zusammen. n zählt die Tage der Woche ab [startDate] bis einschließlich [today] (D-24);
     * x zählt nur `CLOSED`-Tage dieser Woche im Bereich [startDate]..[today] (`OPEN` und `INVALID` nie, [T3]).
     * Der Durchschnitt ist `roundToInt(Summe / x)` (D-15, Kotlin-Semantik: −100,5 wird −100).
     */
    fun summarize(week: WeekId, days: List<DaySummary>, startDate: LogicalDate, today: LogicalDate): WeekSummary {
        val n = LogicalWeek.daysInWeek(week, startDate).count { it <= today }
        val closed = days.filter {
            it.status == DayStatus.CLOSED && it.date >= startDate && it.date <= today && LogicalWeek.weekOf(it.date) == week
        }
        val x = closed.size
        val enough = x >= MIN_CLOSED_DAYS_PER_WEEK
        val sum = closed.sumOf { it.balance }
        return WeekSummary(
            week = week,
            daysInWeek = n,
            closedDays = x,
            enoughData = enough,
            avgBalance = if (enough) (sum.toDouble() / x).roundToInt() else null,
            sumBalance = if (enough) sum else null,
        )
    }
}
