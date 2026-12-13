// Diese Datei beobachtet die kumulierte Bilanz seit Start als Flow.
// Eingabe ist allein ObserveDaySummaries; die Berechnung übernimmt CumulativeBalance.
// Genutzt wird sie von der Wochenauswertung (Aufgabe 21) und dem Dashboard (Aufgabe 15).
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Kumulierte Bilanz von [startDate] bis [today]. Bei `today < startDate` die Null-Zusammenfassung.
 * Bewusst ohne Cache, alles ab Start wird bei jeder Emission neu berechnet, siehe D-67.
 */
class ObserveCumulative(private val observeDaySummaries: ObserveDaySummaries) {
    operator fun invoke(startDate: LogicalDate, today: LogicalDate): Flow<CumulativeSummary> =
        observeDaySummaries(startDate, today).map { CumulativeBalance.of(it) }
}
