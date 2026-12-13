// Diese Datei berechnet die kumulierte Bilanz seit Start aus den abgeschlossenen Tagen (Soll, Ist, Differenz, Durchschnitt).
// Eingaben sind die DaySummary-Werte aus ObserveDaySummaries; nur CLOSED-Tage zählen.
// Genutzt wird sie von ObserveCumulative, der Wochenauswertung (Aufgabe 21) und dem Dashboard (Aufgabe 15).
package de.apps.kilocoach.domain.balance

import kotlin.math.roundToInt

/**
 * Kumulierte Bilanz ([T8], D-36). Vorzeichen: [soll] = −Σ Zieldefizit (negativ, geplantes Defizit),
 * [ist] = Σ Bilanz (negativ = Defizit), [differenz] = [ist] − [soll] (positiv = weniger Defizit als geplant).
 * [avgBalance] ist `null` ohne abgeschlossene Tage.
 */
data class CumulativeSummary(
    val closedDays: Int,
    val soll: Int,
    val ist: Int,
    val differenz: Int,
    val avgBalance: Int?,
)

object CumulativeBalance {
    /** Summiert nur `CLOSED`-Tage ([T3]); kein Mindestwert an Tagen. Durchschnitt: `roundToInt(ist / closedDays)` (D-15). */
    fun of(days: List<DaySummary>): CumulativeSummary {
        val closed = days.filter { it.status == DayStatus.CLOSED }
        if (closed.isEmpty()) return CumulativeSummary(0, 0, 0, 0, null)
        val soll = -closed.sumOf { it.targetDeficit }
        val ist = closed.sumOf { it.balance }
        return CumulativeSummary(
            closedDays = closed.size,
            soll = soll,
            ist = ist,
            differenz = ist - soll,
            avgBalance = (ist.toDouble() / closed.size).roundToInt(),
        )
    }
}
