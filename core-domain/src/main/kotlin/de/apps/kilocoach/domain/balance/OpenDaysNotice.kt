// Diese Datei enthält OpenDaysNotice, die Auswahl der vergangenen Tage ohne Einträge für den Dashboard-Hinweis [N4].
// Die Eingabe sind DaySummary-Listen aus ObserveDaySummaries, heute und der Starttag; genutzt wird sie von DashboardUiState (feature-dashboard).
// Es gibt keine Push-Benachrichtigung, der Hinweis erscheint nur im Dashboard.
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.time.LogicalDate

/** Vergangene Tage ohne Zufuhreintrag (Status OPEN, Aufgabe 15, D-75, D-81). */
object OpenDaysNotice {
    /** Größe des Fensters: die 7 logischen Tage vor heute. */
    const val WINDOW_DAYS = 7

    /**
     * `OPEN`-Tage in `[today − 7, today − 1]`, nie vor [startDate] und nie heute, aufsteigend sortiert.
     * Tage ohne Eintrag in [summaries] zählen nicht.
     */
    fun openPastDays(summaries: List<DaySummary>, today: LogicalDate, startDate: LogicalDate): List<LogicalDate> {
        val from = maxOf(today.minusDays(WINDOW_DAYS.toLong()), startDate)
        val to = today.minusDays(1)
        return summaries
            .filter { it.status == DayStatus.OPEN && it.date >= from && it.date <= to }
            .map { it.date }
            .distinct()
            .sorted()
    }
}
