// Diese Datei ist das ViewModel des Tagescheck: Es hält den gewählten Tag (Startwert aus der Route, sonst heute), begrenzt ihn auf
// [Starttag, heute] ([T1], D-25) und kombiniert DaySummary (ObserveDaySummaries), Einträge, Aktivitäten und Typen zum DayCheckUiState.
// Es gibt kein Abschließen von Hand: der Status ist abgeleitet und wird nie gespeichert (D-7, D-81). Erzeugt wird es in DashboardGraph.kt.
package de.apps.kilocoach.dashboard.daycheck

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.dashboard.DashboardDependencies
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

/** Gewählter Tag samt Navigationsgrenzen (Zwischenobjekt). */
private data class DayNav(
    val date: LogicalDate,
    val canGoBack: Boolean,
    val canGoForward: Boolean,
    val isToday: Boolean,
    val min: LogicalDate?,
    val max: LogicalDate,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DayCheckViewModel(
    observeDaySummaries: ObserveDaySummaries,
    intakeRepo: IntakeRepository,
    activityRepo: ActivityRepository,
    typeRepo: ActivityTypeRepository,
    settingsRepo: SettingsRepository,
    today: Flow<LogicalDate>,
    initialDate: LogicalDate?,
) : ViewModel() {
    private val selected = MutableStateFlow(initialDate)

    val state: StateFlow<DayCheckUiState> = combine(
        selected,
        today,
        settingsRepo.observe().map { it.startDate },
    ) { sel, now, start ->
        // Grenzen: nie nach heute, nie vor dem Starttag.
        var date = sel ?: now
        if (date > now) date = now
        if (start != null && date < start) date = start
        DayNav(date, start != null && date > start, date < now, date == now, start, now)
    }.flatMapLatest { (date, canGoBack, canGoForward, isToday, min, max) ->
        combine(
            observeDaySummaries(date, date),
            intakeRepo.observeDay(date),
            activityRepo.observeDay(date),
            typeRepo.observeAll(),
        ) { summaries, intakes, activities, types ->
            val summary = summaries.firstOrNull() ?: return@combine DayCheckUiState.Loading
            val names = types.associate { it.id to it.name }
            val meals = intakes.filter { it.source != IntakeSource.DRINK }.sortedBy { it.timestamp }
            DayCheckUiState.Content(
                date = date,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                minDate = min,
                maxDate = max,
                isToday = isToday,
                summary = summary,
                meals = meals,
                mealsKcal = meals.sumOf { it.kcal },
                activities = activities.filterNot { it.excluded }
                    .map { DayCheckActivity(it.id, names[it.typeId] ?: "", it.durationMin) },
                activitiesKcal = summary.activityKcal.roundToInt(),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DayCheckUiState.Loading)

    fun onEvent(event: DayCheckEvent) {
        val content = state.value as? DayCheckUiState.Content ?: return
        when (event) {
            DayCheckEvent.PreviousDay -> if (content.canGoBack) moveTo(content.date.minusDays(1))
            DayCheckEvent.NextDay -> if (content.canGoForward) moveTo(content.date.plusDays(1))
            is DayCheckEvent.SelectDate -> {
                var date = event.date
                if (date > content.maxDate) date = content.maxDate
                content.minDate?.let { if (date < it) date = it }
                moveTo(date)
            }
        }
    }

    private fun moveTo(date: LogicalDate) {
        selected.value = date
    }

    companion object {
        fun factory(deps: DashboardDependencies, initialDate: LogicalDate?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DayCheckViewModel(
                    deps.observeDaySummaries, deps.intakeRepository, deps.activityRepository, deps.activityTypeRepository,
                    deps.settingsRepository, deps.observeCurrentLogicalDate(), initialDate,
                )
            }
        }
    }
}
