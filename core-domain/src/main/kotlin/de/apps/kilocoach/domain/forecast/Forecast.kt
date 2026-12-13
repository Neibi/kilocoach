// Diese Datei enthält Forecast mit der Plan- und der Ist-Prognose des Zielgewichts ([G5], D-21) samt Ergebnistypen.
// Beide Funktionen sind rein und rechnen nur mit Kalenderdaten (kein Clock, keine Stunden), sodass Zeitumstellungen keine Rolle spielen.
// Genutzt werden sie vom Dashboard und der Wochenansicht; die Umrechnung 7700 kcal je kg kommt aus EnergyConstants.
package de.apps.kilocoach.domain.forecast

import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.energy.EnergyConstants
import de.apps.kilocoach.domain.time.LogicalDate
import kotlin.math.ceil
import kotlin.math.sqrt

/** Ergebnis der Planprognose (aus dem Zieldefizit). */
sealed interface PlanForecast {
    /** Trend liegt bereits auf oder unter dem Zielgewicht. */
    data object Reached : PlanForecast

    /** Zielgewicht wird am [date] erreicht, [days] Tage ab heute. */
    data class OnDate(val date: LogicalDate, val days: Int) : PlanForecast
}

/** Ergebnis der Ist-Prognose (aus der tatsächlichen Bilanz der letzten 28 Tage, D-21). */
sealed interface ActualForecast {
    /** Weniger als [FORECAST_MIN_DAYS] abgeschlossene Tage im Fenster. */
    data object TooLittleData : ActualForecast

    /** Durchschnittliche Bilanz ≥ 0: kein Abnehmen, Ziel so nicht erreichbar. */
    data object NotReachable : ActualForecast

    /** Trend liegt bereits auf oder unter dem Zielgewicht. */
    data object Reached : ActualForecast

    /**
     * Mittleres Datum [mid] mit Band [earliest] bis [latest]; `latest == null`, wenn ⌀ + Standardfehler ≥ 0
     * (die UI zeigt dann „frühestens …“). Alle Daten sind aufgerundete Tage ab heute.
     */
    data class Range(val mid: LogicalDate, val earliest: LogicalDate, val latest: LogicalDate?) : ActualForecast
}

/** Prognose des Zielgewichts ([G5], D-21). Abnahme ist negativ, Defizit positiv. */
object Forecast {
    /**
     * Planprognose: Tage = ceil((trendKg − targetKg) · 7700 / targetDeficitKcal), Datum = [today] + Tage.
     * `null` bei Zieldefizit ≤ 0 (kein Plan); [PlanForecast.Reached] bei Trend ≤ Ziel.
     */
    fun plan(trendKg: Double, targetKg: Double, targetDeficitKcal: Int, today: LogicalDate): PlanForecast? {
        if (targetDeficitKcal <= 0) return null
        if (trendKg <= targetKg) return PlanForecast.Reached
        val days = daysFor(trendKg - targetKg, targetDeficitKcal.toDouble())
        return PlanForecast.OnDate(today.plusDays(days.toLong()), days)
    }

    /**
     * Ist-Prognose (D-21): berücksichtigt nur `CLOSED`-Tage in `[today − 28, today − 1]`. Trend ≤ Ziel →
     * [ActualForecast.Reached]; < 7 Tage → [ActualForecast.TooLittleData]; ⌀ Bilanz ≥ 0 → [ActualForecast.NotReachable].
     * Sonst früh mit |⌀| + SE, spät mit |⌀| − SE (SD mit n − 1, SE = SD/√n), jeweils aufgerundet.
     */
    fun actual(summaries: List<DaySummary>, trendKg: Double, targetKg: Double, today: LogicalDate): ActualForecast {
        if (trendKg <= targetKg) return ActualForecast.Reached
        val from = today.minusDays(FORECAST_WINDOW_DAYS.toLong())
        val to = today.minusDays(1)
        val balances = summaries
            .filter { it.status == DayStatus.CLOSED && it.date >= from && it.date <= to }
            .distinctBy { it.date }
            .map { it.balance.toDouble() }
        val n = balances.size
        if (n < FORECAST_MIN_DAYS) return ActualForecast.TooLittleData
        val mean = balances.average()
        if (mean >= 0) return ActualForecast.NotReachable
        val sd = sqrt(balances.sumOf { (it - mean) * (it - mean) } / (n - 1))
        val se = sd / sqrt(n.toDouble())
        val diff = trendKg - targetKg
        val deficit = -mean
        fun at(rate: Double) = today.plusDays(daysFor(diff, rate).toLong())
        return ActualForecast.Range(
            mid = at(deficit),
            earliest = at(deficit + se),
            latest = if (mean + se >= 0) null else at(deficit - se),
        )
    }

    /** Aufgerundete Tage; die Toleranz fängt Gleitkommafehler bei exakten Ergebnissen ab. */
    private fun daysFor(diffKg: Double, deficitPerDay: Double): Int =
        ceil(diffKg * EnergyConstants.KCAL_PER_KG / deficitPerDay - 1e-9).toInt()
}
