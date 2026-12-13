// Diese Datei enthält den Use Case ObserveForecast: er kombiniert Einstellungen (Zielgewicht, Perioden), Gewichtsmessungen und die Tageszusammenfassungen
// der letzten 28 Tage zu einem ForecastState. Die Eingaben kommen aus SettingsRepository, WeightRepository und ObserveDaySummaries;
// die Formeln stehen ausschließlich in Forecast und WeightTrend. Genutzt wird er vom WeightViewModel (feature-weight) über AppContainer.
package de.apps.kilocoach.domain.forecast

import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.balance.SettingsHistory
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightTrend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Zustand der Prognose für die UI (Aufgabe 23, D-83). */
sealed interface ForecastState {
    /** Kein Zielgewicht gesetzt. */
    data object NoTarget : ForecastState

    /** Zielgewicht gesetzt, aber noch keine Messung (kein Trend). */
    data object NoMeasurement : ForecastState

    /** [plan] ist `null` bei Zieldefizit ≤ 0 (keine Planzeile). */
    data class Result(val plan: PlanForecast?, val actual: ActualForecast) : ForecastState
}

/** Beobachtet die Prognose für den logischen Tag `today` ([G5], D-21). */
class ObserveForecast(
    private val settingsRepo: SettingsRepository,
    private val weightRepo: WeightRepository,
    private val observeDaySummaries: ObserveDaySummaries,
) {
    operator fun invoke(today: LogicalDate): Flow<ForecastState> = combine(
        settingsRepo.observe(),
        settingsRepo.observePeriods(),
        weightRepo.observeAll(),
        observeDaySummaries(today.minusDays(FORECAST_WINDOW_DAYS.toLong()), today.minusDays(1)),
    ) { settings, periods, weights, summaries ->
        val target = settings.targetWeightKg ?: return@combine ForecastState.NoTarget
        val trend = WeightTrend.trendAt(today, weights) ?: return@combine ForecastState.NoMeasurement
        val deficit = SettingsHistory.settingsAt(today, periods)?.targetDeficitKcal ?: 0
        ForecastState.Result(
            plan = Forecast.plan(trend, target, deficit, today),
            actual = Forecast.actual(summaries, trend, target, today),
        )
    }
}
