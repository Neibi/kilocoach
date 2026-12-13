// Diese Datei ist das ViewModel des Dashboards: ObserveCurrentLogicalDate liefert „heute“ (wechselt um 03:00 ohne Polling), daraus folgt
// ObserveDaySummaries(Starttag, heute) (Starttag aus SettingsRepository; ohne ihn heute − 7), und buildDashboardState (DashboardUiState.kt) macht den Zustand für DashboardScreen daraus.
// Dazu kommt der Gewichtshinweis (weightHintDays, [G1]). Neue Einträge ändern die Anzeige über den Flow ohne Neuladen; die Abhängigkeiten kommen über DashboardDependencies (DashboardGraph.kt).
package de.apps.kilocoach.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.balance.OpenDaysNotice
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
class DashboardViewModel(
    observeDaySummaries: ObserveDaySummaries,
    today: Flow<LogicalDate>,
    weightReminderDays: Flow<Int?> = flowOf(null),
    startDate: Flow<LogicalDate?> = flowOf(null),
) : ViewModel() {
    /** Tage seit der letzten Wägung für die Hinweiskarte [G1]; `null` = kein Hinweis. */
    val weightHintDays: StateFlow<Int?> = weightReminderDays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // Fenster ab dem Starttag für die Serie (30b); ohne Starttag (noch kein Onboarding) das alte Fenster heute − 7.
    val state: StateFlow<DashboardUiState> = combine(today, startDate.distinctUntilChanged()) { date, start -> date to start }
        .flatMapLatest { (date, start) ->
            observeDaySummaries(start ?: date.minusDays(OpenDaysNotice.WINDOW_DAYS.toLong()), date)
                .map { if (start != null) buildDashboardState(it, date, start) else buildDashboardState(it, date) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState.Loading)

    companion object {
        fun factory(deps: DashboardDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DashboardViewModel(
                    deps.observeDaySummaries,
                    deps.observeCurrentLogicalDate(),
                    deps.weightReminderDays,
                    deps.settingsRepository.observe().map { it.startDate },
                )
            }
        }
    }
}
