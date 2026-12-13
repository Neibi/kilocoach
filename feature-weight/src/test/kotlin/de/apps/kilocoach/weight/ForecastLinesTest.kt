// Diese Testdatei prüft die Textauswahl der Prognosekarte (forecastLines): Plan 77 Tage ab 2026-12-03, Band mit und ohne spätestes Datum,
// NotReachable, TooLittleData, NoTarget, Ziel erreicht und fehlender Plan. Sie sichert die Akzeptanzkriterien 2 und 3 der Aufgabe 23.
package de.apps.kilocoach.weight

import de.apps.kilocoach.domain.forecast.ActualForecast
import de.apps.kilocoach.domain.forecast.ForecastState
import de.apps.kilocoach.domain.forecast.PlanForecast
import de.apps.kilocoach.domain.time.LogicalDate
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ForecastLinesTest {
    private fun d(text: String) = LogicalDate.parse(text)

    private val tooLittle = ActualForecast.TooLittleData

    @Test fun `Plan 77 Tage ab 03 12 2026 ergibt 18 02 2027`() {
        val plan = PlanForecast.OnDate(d("2026-12-03").plusDays(77), 77)
        val lines = forecastLines(ForecastState.Result(plan, tooLittle))
        assertEquals(ForecastLine(R.string.weight_forecast_plan, listOf("18.02.2027")), lines[0])
        assertEquals(ForecastLine(R.string.weight_forecast_too_little), lines[1])
    }

    @Test fun `Band zwischen zwei Daten`() {
        val actual = ActualForecast.Range(d("2027-01-03"), d("2027-01-01"), d("2027-01-06"))
        assertEquals(
            listOf(ForecastLine(R.string.weight_forecast_actual_range, listOf("03.01.2027", "01.01.2027", "06.01.2027"))),
            forecastLines(ForecastState.Result(null, actual)),
        )
    }

    @Test fun `ohne spaetestes Datum fruehestens`() {
        val actual = ActualForecast.Range(d("2027-01-03"), d("2027-01-01"), null)
        assertEquals(
            listOf(ForecastLine(R.string.weight_forecast_actual_earliest, listOf("03.01.2027", "01.01.2027"))),
            forecastLines(ForecastState.Result(null, actual)),
        )
    }

    @Test fun `nicht erreichbar und zu wenig Daten ohne Plan`() {
        assertEquals(
            listOf(ForecastLine(R.string.weight_forecast_not_reachable)),
            forecastLines(ForecastState.Result(null, ActualForecast.NotReachable)),
        )
        assertEquals(
            listOf(ForecastLine(R.string.weight_forecast_too_little)),
            forecastLines(ForecastState.Result(null, tooLittle)),
        )
    }

    @Test fun `ohne Ziel Hinweis und ohne Messung keine Karte`() {
        assertEquals(listOf(ForecastLine(R.string.weight_forecast_no_target)), forecastLines(ForecastState.NoTarget))
        assertTrue(forecastLines(ForecastState.NoMeasurement).isEmpty())
    }

    @Test fun `Ziel erreicht nur einmal`() {
        val reached = listOf(ForecastLine(R.string.weight_forecast_reached))
        assertEquals(reached, forecastLines(ForecastState.Result(PlanForecast.Reached, ActualForecast.Reached)))
        assertEquals(reached, forecastLines(ForecastState.Result(null, ActualForecast.Reached)))
        assertEquals(reached, forecastLines(ForecastState.Result(PlanForecast.Reached, tooLittle)))
    }
}
