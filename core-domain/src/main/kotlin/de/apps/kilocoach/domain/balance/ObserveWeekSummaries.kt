// Diese Datei beobachtet die Wochenauswertungen von der Startwoche bis zur heutigen Woche als Flow.
// Eingabe ist allein ObserveDaySummaries; die Aggregation übernimmt WeekAggregator.
// Genutzt wird sie von der Wochenauswertung (Aufgabe 21) und dem Dashboard (Aufgabe 15).
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalWeek
import de.apps.kilocoach.domain.time.WeekId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Eine [WeekSummary] je Woche von `weekOf(startDate)` bis `weekOf(today)`, aufsteigend (älteste zuerst).
 * Bei `today < startDate` ist die Liste leer. Liefert ObserveDaySummaries nichts (z. B. kein Profil), bleiben die Wochen
 * mit x = 0 und korrektem n gelistet. Bewusst ohne Cache, alles ab Start wird bei jeder Emission neu berechnet, siehe D-67.
 */
class ObserveWeekSummaries(private val observeDaySummaries: ObserveDaySummaries) {
    operator fun invoke(startDate: LogicalDate, today: LogicalDate): Flow<List<WeekSummary>> =
        observeDaySummaries(startDate, today).map { days ->
            if (today < startDate) return@map emptyList()
            val weeks = ArrayList<WeekId>()
            var date = LogicalWeek.firstDay(LogicalWeek.weekOf(startDate))
            val last = LogicalWeek.weekOf(today)
            while (LogicalWeek.weekOf(date) <= last) {
                weeks.add(LogicalWeek.weekOf(date))
                date = date.plusDays(7)
            }
            weeks.map { WeekAggregator.summarize(it, days, startDate, today) }
        }
}
