// Diese Datei ist das ViewModel der Wochenauswertung: Starttag (SettingsRepository) und „heute“ (ObserveCurrentLogicalDate) steuern
// ObserveWeekSummaries, ObserveCumulative und ObserveDaySummaries (core-domain, für Tagesleiste und Wochenplaketten); buildWeeksState macht daraus den Zustand für WeeksScreen. Es gibt keine eigene Formel,
// neue Einträge ändern die Anzeige über den Flow. Erzeugt wird es in DashboardGraph.kt.
package de.apps.kilocoach.dashboard.weeks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.dashboard.DashboardDependencies
import de.apps.kilocoach.domain.balance.ObserveCumulative
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.balance.ObserveWeekSummaries
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class WeeksViewModel(
    observeWeekSummaries: ObserveWeekSummaries,
    observeCumulative: ObserveCumulative,
    observeDaySummaries: ObserveDaySummaries,
    settingsRepo: SettingsRepository,
    today: Flow<LogicalDate>,
) : ViewModel() {
    val state: StateFlow<WeeksUiState> = combine(settingsRepo.observe().map { it.startDate }.distinctUntilChanged(), today) { start, now -> start to now }
        .flatMapLatest { (start, now) ->
            if (start == null) {
                flowOf(WeeksUiState.Loading)
            } else {
                combine(observeWeekSummaries(start, now), observeCumulative(start, now), observeDaySummaries(start, now)) { weeks, cumulative, days ->
                    buildWeeksState(weeks, cumulative, start, now, days)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeeksUiState.Loading)

    companion object {
        fun factory(deps: DashboardDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                WeeksViewModel(
                    ObserveWeekSummaries(deps.observeDaySummaries),
                    ObserveCumulative(deps.observeDaySummaries),
                    deps.observeDaySummaries,
                    deps.settingsRepository,
                    deps.observeCurrentLogicalDate(),
                )
            }
        }
    }
}
