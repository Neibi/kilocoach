// Diese Testdatei prüft Forecast.plan und Forecast.actual mit den Zahlen der Testtabelle aus Aufgabe 22.
// Sie sichert Rundung, Band, Mindestdaten, das Fenster [heute − 28, gestern] und den Ausschluss von OPEN und INVALID.
// Darauf bauen die Prognoseanzeigen im Dashboard auf.
package de.apps.kilocoach.domain.forecast

import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.time.LogicalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ForecastTest {
    private val today = LogicalDate.parse("2026-12-03")
    private fun d(text: String) = LogicalDate.parse(text)

    private fun day(date: LogicalDate, balance: Int, status: DayStatus = DayStatus.CLOSED) = DaySummary(
        date = date, trendKg = 80.0, bmr = 1730.0, baseFactor = 1.2, targetDeficit = 500, activityKcal = 0.0,
        tdee = 2500, intakeKcal = 2500 + balance, minIntake = 1530, balance = balance, status = status,
    )

    /** Tage gestern, vorgestern, ... mit den gegebenen Bilanzen. */
    private fun days(vararg balances: Int) = balances.mapIndexed { i, b -> day(today.minusDays(i + 1L), b) }

    private fun alternating(n: Int) = days(*IntArray(n) { if (it % 2 == 0) -400 else -600 })

    private fun actual(summaries: List<DaySummary>, trend: Double = 80.0, target: Double = 78.0) =
        Forecast.actual(summaries, trend, target, today)

    // --- Plan ---

    @Test fun `Plan 77 Tage`() {
        assertEquals(PlanForecast.OnDate(d("2027-02-18"), 77), Forecast.plan(80.0, 75.0, 500, today))
    }

    @Test fun `Plan 25,67 wird auf 26 aufgerundet`() {
        assertEquals(PlanForecast.OnDate(today.plusDays(26), 26), Forecast.plan(80.0, 79.0, 300, today))
    }

    @Test fun `Plan Defizit 0 oder negativ ergibt null`() {
        assertNull(Forecast.plan(80.0, 75.0, 0, today))
        assertNull(Forecast.plan(80.0, 75.0, -100, today))
    }

    @Test fun `Plan Trend auf oder unter Ziel ist Reached`() {
        assertEquals(PlanForecast.Reached, Forecast.plan(75.0, 75.0, 500, today))
        assertEquals(PlanForecast.Reached, Forecast.plan(74.0, 75.0, 500, today))
    }

    // --- Ist ---

    @Test fun `Ist Band 29 31 34 Tage mittig 2027-01-03`() {
        assertEquals(
            ActualForecast.Range(mid = d("2027-01-03"), earliest = today.plusDays(29), latest = today.plusDays(34)),
            actual(alternating(8)),
        )
    }

    @Test fun `Ist ohne Streuung sind frueh und spaet gleich`() {
        assertEquals(
            ActualForecast.Range(today.plusDays(16), today.plusDays(16), today.plusDays(16)),
            actual(days(*IntArray(8) { -500 }), trend = 79.0, target = 78.0),
        )
    }

    @Test fun `Ist 6 Tage zu wenig 7 Tage genug`() {
        assertEquals(ActualForecast.TooLittleData, actual(days(*IntArray(6) { -500 })))
        assertEquals(true, actual(days(*IntArray(7) { -500 })) is ActualForecast.Range)
    }

    @Test fun `Ist Durchschnitt plus 50 ist NotReachable`() {
        assertEquals(ActualForecast.NotReachable, actual(days(*IntArray(8) { 50 })))
    }

    @Test fun `Ist Durchschnitt minus 20 mit SE 30 hat kein spaetes Datum`() {
        // Mittel -20, SD = sqrt(51200/7) = 85,5, SE = 30,2: Mittel + SE >= 0
        val summaries = days(-100, 60, -100, 60, -100, 60, -100, 60)
        val result = actual(summaries) as ActualForecast.Range
        assertNull(result.latest)
        assertEquals(today.plusDays(Math.ceil(15400.0 / (20 + Math.sqrt(51200.0 / 7) / Math.sqrt(8.0)) - 1e-9).toLong()), result.earliest)
    }

    @Test fun `Ist Trend auf oder unter Ziel ist Reached vor den anderen Pruefungen`() {
        assertEquals(ActualForecast.Reached, actual(emptyList(), trend = 78.0))
        assertEquals(ActualForecast.Reached, actual(days(*IntArray(8) { 50 }), trend = 77.0))
    }

    @Test fun `Ist ignoriert OPEN und INVALID`() {
        val closed = days(*IntArray(6) { -500 })
        val others = listOf(
            day(today.minusDays(7), -500, DayStatus.OPEN),
            day(today.minusDays(8), -500, DayStatus.INVALID),
        )
        assertEquals(ActualForecast.TooLittleData, actual(closed + others))
        // ein siebter CLOSED-Tag reicht, und OPEN/INVALID mit Ausreisser-Bilanz veraendern das Mittel nicht
        val withSeventh = closed + day(today.minusDays(7), -500) + day(today.minusDays(8), 9000, DayStatus.OPEN)
        assertEquals(
            ActualForecast.Range(today.plusDays(31), today.plusDays(31), today.plusDays(31)),
            actual(withSeventh),
        )
    }

    @Test fun `Ist ignoriert heute und Tage vor dem 28-Tage-Fenster`() {
        val inside = days(*IntArray(6) { -500 })
        val outside = listOf(
            day(today, -500),
            day(today.minusDays(29), -500),
            day(today.plusDays(1), -500),
        )
        assertEquals(ActualForecast.TooLittleData, actual(inside + outside))
        // Randtage [heute - 28, gestern] zaehlen
        assertEquals(true, actual(inside + day(today.minusDays(28), -500)) is ActualForecast.Range)
    }
}
