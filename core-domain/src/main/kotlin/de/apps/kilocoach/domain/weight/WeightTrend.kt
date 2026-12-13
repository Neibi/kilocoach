// Diese Datei berechnet den zeitabhängigen Gewichtstrend (EWMA), das Trendgewicht an einem Tag und die Wochenveränderung.
// Eingabe ist eine Liste von WeightMeasurement, die später das Gewichts-Repository (05) liefert.
// Die Variante trendAt auf vorberechneter Reihe nutzt ObserveDaySummaries (04a).
// Genutzt wird sie für BMR und Aktivität über die Tageszusammenfassung (04a/04b), das Gewichtsdiagramm (20) und die Gewichtsansicht (19).
package de.apps.kilocoach.domain.weight

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.temporal.ChronoUnit

/** Trendwert [trendKg] (ungerundet) für den gemessenen logischen Tag [date]. */
data class TrendPoint(val date: LogicalDate, val trendKg: Double)

/** Reine Funktionen für den Gewichtstrend nach [G2] und [G3]. Es wird nirgends gerundet (Anzeige: UI, D-15). */
object WeightTrend {
    /** Glättungsfaktor pro Kalendertag, [G2]. */
    const val ALPHA_DAY = 0.1

    private const val WEEKLY_WINDOW_DAYS = 14L
    private const val WEEKS_IN_WINDOW = 2.0

    /**
     * Trendreihe nach [G2]: Messungen werden nach [WeightMeasurement.logicalDate] gruppiert (nicht nach Zeitstempel-Datum)
     * und je Tag arithmetisch gemittelt. `T₀ = w₀`, danach `T = T_vorher + α·(w − T_vorher)` mit
     * `α = 1 − (1 − ALPHA_DAY)^Δ`, Δ = Kalendertage zwischen zwei gemessenen Tagen (immer ≥ 1).
     * Ergebnis: ein [TrendPoint] je gemessenem Tag, aufsteigend; unabhängig von der Eingabereihenfolge.
     * Vorbedingung: jedes `kg` ist endlich und > 0 (sonst `IllegalArgumentException`).
     */
    fun series(measurements: List<WeightMeasurement>): List<TrendPoint> {
        measurements.forEach { require(it.kg.isFinite() && it.kg > 0.0) { "kg muss endlich und > 0 sein" } }
        val dailyMeans = measurements
            .sortedWith(compareBy<WeightMeasurement> { it.logicalDate }.thenBy { it.timestamp })
            .groupBy { it.logicalDate }
            .map { (date, day) -> date to day.sumOf { it.kg } / day.size }
        val points = ArrayList<TrendPoint>(dailyMeans.size)
        for ((date, mean) in dailyMeans) {
            val previous = points.lastOrNull()
            val trend = if (previous == null) {
                mean
            } else {
                val days = ChronoUnit.DAYS.between(previous.date.value, date.value).toDouble()
                val alpha = 1.0 - Math.pow(1.0 - ALPHA_DAY, days)
                previous.trendKg + alpha * (mean - previous.trendKg)
            }
            points.add(TrendPoint(date, trend))
        }
        return points
    }

    /**
     * Trendgewicht am Tag [date]: letzter Trendwert mit Tag ≤ [date]. Liegt [date] vor der ersten Messung,
     * gilt der Wert der ersten Messung (Profilgewicht, [P2]). Spätere Messungen werden ignoriert.
     * `null` ohne Messungen. Vorbedingung wie bei [series].
     */
    fun trendAt(date: LogicalDate, measurements: List<WeightMeasurement>): Double? {
        return trendAt(date, series(measurements))
    }

    /**
     * Wie [trendAt] mit Messungen, nutzt aber eine bereits berechnete Reihe [series] (aufsteigend, aus [series]),
     * damit viele Tage ohne erneute Berechnung nachgeschlagen werden können (D-65): letzter Punkt ≤ [date],
     * davor der erste Punkt, bei leerer Reihe `null`.
     */
    @JvmName("trendAtSeries")
    fun trendAt(date: LogicalDate, series: List<TrendPoint>): Double? {
        if (series.isEmpty()) return null
        return (series.lastOrNull { it.date <= date } ?: series.first()).trendKg
    }

    /**
     * Wochenveränderung in kg/Woche nach [G3]: `(Trend(today) − Trend(today − 14)) / 2`.
     * `null` ohne Messungen oder wenn der erste gemessene Tag nach `today − 14` liegt (auch wenn [today] vor der ersten Messung liegt).
     */
    fun weeklyChangeKg(today: LogicalDate, measurements: List<WeightMeasurement>): Double? {
        val start = today.minusDays(WEEKLY_WINDOW_DAYS)
        val first = measurements.minOfOrNull { it.logicalDate } ?: return null
        if (first > start) return null
        val now = trendAt(today, measurements) ?: return null
        val before = trendAt(start, measurements) ?: return null
        return (now - before) / WEEKS_IN_WINDOW
    }
}
