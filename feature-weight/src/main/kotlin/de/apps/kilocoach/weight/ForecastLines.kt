// Diese Datei enthält die reine Textauswahl der Prognosekarte: forecastLines macht aus einem ForecastState (core-domain, ObserveForecast)
// eine Liste von Zeilen mit String-Resource und fertig formatierten Argumenten (Datum TT.MM.JJJJ über formatDate).
// ForecastCard löst die Zeilen auf; die Auswahl ist ohne Android per JVM-Test prüfbar (ForecastLinesTest).
package de.apps.kilocoach.weight

import de.apps.kilocoach.domain.forecast.ActualForecast
import de.apps.kilocoach.domain.forecast.ForecastState
import de.apps.kilocoach.domain.forecast.PlanForecast

/** Eine Textzeile der Karte: String-Resource [resId] mit Formatargumenten [args]. */
data class ForecastLine(val resId: Int, val args: List<String> = emptyList())

/** Zeilen der Prognosekarte; leer bei `NoMeasurement` (Karte ausgeblendet). Jede Prognosezahl trägt „Schätzung“ ([G5]). */
fun forecastLines(state: ForecastState): List<ForecastLine> = when (state) {
    ForecastState.NoMeasurement -> emptyList()
    ForecastState.NoTarget -> listOf(ForecastLine(R.string.weight_forecast_no_target))
    is ForecastState.Result -> resultLines(state)
}

private fun resultLines(state: ForecastState.Result): List<ForecastLine> {
    if (state.plan == PlanForecast.Reached || state.actual == ActualForecast.Reached) {
        return listOf(ForecastLine(R.string.weight_forecast_reached))
    }
    val plan = (state.plan as? PlanForecast.OnDate)?.let { ForecastLine(R.string.weight_forecast_plan, listOf(formatDate(it.date))) }
    val actual = when (val a = state.actual) {
        ActualForecast.TooLittleData -> ForecastLine(R.string.weight_forecast_too_little)
        ActualForecast.NotReachable -> ForecastLine(R.string.weight_forecast_not_reachable)
        ActualForecast.Reached -> ForecastLine(R.string.weight_forecast_reached)
        is ActualForecast.Range ->
            if (a.latest == null) {
                ForecastLine(R.string.weight_forecast_actual_earliest, listOf(formatDate(a.mid), formatDate(a.earliest)))
            } else {
                ForecastLine(R.string.weight_forecast_actual_range, listOf(formatDate(a.mid), formatDate(a.earliest), formatDate(a.latest!!)))
            }
    }
    return listOfNotNull(plan, actual)
}
