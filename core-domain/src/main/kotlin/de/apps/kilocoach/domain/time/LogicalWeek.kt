// Diese Datei definiert die Wochenregel (ISO, Montag bis Sonntag) und die Teilwoche ab dem Starttag.
// Eingaben sind LogicalDate-Werte, etwa aus LogicalDay.of oder gespeicherten Einträgen.
// Genutzt wird sie später von der Wochenaggregation (Aufgabe 04) und den Verlaufsansichten.
package de.apps.kilocoach.domain.time

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** ISO-Woche: [weekBasedYear] ist das wochenbasierte Jahr (kann vom Kalenderjahr abweichen), [week] die Nummer 1..53. */
data class WeekId(val weekBasedYear: Int, val week: Int) : Comparable<WeekId> {
    override fun compareTo(other: WeekId): Int =
        compareValuesBy(this, other, WeekId::weekBasedYear, WeekId::week)

    override fun toString(): String = String.format(Locale.ROOT, "%04d-W%02d", weekBasedYear, week)
}

/**
 * Wochenregel nach [T6]: ISO-Wochen, Montag bis Sonntag. Die Regel ist nur hier definiert
 * (`IsoFields.WEEK_BASED_YEAR` / `WEEK_OF_WEEK_BASED_YEAR`).
 */
object LogicalWeek {

    fun weekOf(date: LogicalDate): WeekId = WeekId(
        weekBasedYear = date.value.get(IsoFields.WEEK_BASED_YEAR),
        week = date.value.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
    )

    /** Montag der Woche. */
    fun firstDay(week: WeekId): LogicalDate = LogicalDate(monday(week))

    /** Sonntag der Woche. */
    fun lastDay(week: WeekId): LogicalDate = LogicalDate(monday(week).plusDays(6))

    /**
     * Tage der Woche, die am oder nach [startDate] liegen (Teilwoche, die erste Teilwoche ist eine eigene Woche).
     * Start vor der Woche: alle 7 Tage; Start nach der Woche: leere Liste; Start in der Woche: Start bis Sonntag.
     * Das Kürzen auf "heute" passiert nicht hier (Aufgabe 04).
     */
    fun daysInWeek(week: WeekId, startDate: LogicalDate): List<LogicalDate> {
        val monday = monday(week)
        return (0L..6L)
            .map { monday.plusDays(it) }
            .filter { it >= startDate.value }
            .map { LogicalDate(it) }
    }

    /**
     * Laufende Wochennummer seit dem Start (D-111): die Woche von [startDate] ist 1, jede weitere ISO-Woche zählt eins hoch
     * (die erste Teilwoche ist eine eigene Woche, D-61). [date] vor dem Start ergibt 1.
     */
    fun numberSinceStart(startDate: LogicalDate, date: LogicalDate): Int {
        val weeks = ChronoUnit.WEEKS.between(monday(weekOf(startDate)), monday(weekOf(date))).toInt()
        return maxOf(1, weeks + 1)
    }

    private fun monday(week: WeekId): LocalDate =
        LocalDate.of(week.weekBasedYear, 1, 4) // der 4. Januar liegt immer in Woche 1
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusWeeks(week.week - 1L)
}
