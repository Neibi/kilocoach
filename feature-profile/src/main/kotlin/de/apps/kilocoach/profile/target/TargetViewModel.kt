// Diese Datei ist das ViewModel der Zielmarke: es kombiniert das Defizit-Maximum (ObserveDeficitLimits), die heutige Einstellungsperiode,
// das Zielgewicht und die Profilgröße zum Zustand für TargetScreen. Gespeichert wird das Defizit über UpdateSettingsPeriod nur beim
// Loslassen des Reglers, das Zielgewicht über das SettingsRepository; Formeln stammen aus core-domain (EnergyCalculator, DeficitLimits).
package de.apps.kilocoach.profile.target

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.balance.SettingsHistory
import de.apps.kilocoach.domain.energy.DeficitLimits
import de.apps.kilocoach.domain.energy.DeficitMax
import de.apps.kilocoach.domain.energy.EnergyCalculator
import de.apps.kilocoach.domain.energy.EnergyConstants
import de.apps.kilocoach.domain.energy.ObserveDeficitLimits
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.settings.UpdateSettingsPeriod
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.profile.ProfileDependencies
import de.apps.kilocoach.profile.formatOneDecimal
import de.apps.kilocoach.ui.format.parseDecimalDe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Zustand der Zielmarke. [deficit] ist der angezeigte Reglerwert (gespeichert, auf 100..Maximum begrenzt, beim Ziehen der Zwischenwert);
 * [minTargetKg] ist die Untergrenze des Zielgewichts bei der Profilgröße, [targetWeightError] zeigt einen abgewiesenen Wert.
 */
data class TargetUiState(
    val max: DeficitMax? = null,
    val steps: List<Int> = emptyList(),
    val deficit: Int = 0,
    val sixMonthLossKg: Double = 0.0,
    val targetWeightText: String = "",
    val minTargetKg: Double? = null,
    val targetWeightError: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TargetViewModel(
    private val settingsRepository: SettingsRepository,
    profileRepository: ProfileRepository,
    observeDeficitLimits: ObserveDeficitLimits,
    private val updateSettingsPeriod: UpdateSettingsPeriod,
    private val today: Flow<LogicalDate>,
    private val clock: Clock,
) : ViewModel() {
    private class Source(val storedDeficit: Int?, val storedTargetKg: Double?, val heightCm: Int?, val max: DeficitMax?)

    private val dragValue = MutableStateFlow<Int?>(null)
    private val editedText = MutableStateFlow<String?>(null)
    private val weightError = MutableStateFlow(false)

    private val source: Flow<Source> = today.flatMapLatest { day ->
        combine(
            settingsRepository.observe(),
            settingsRepository.observePeriods(),
            profileRepository.observe(),
            observeDeficitLimits(day),
        ) { settings, periods, profile, max ->
            Source(SettingsHistory.settingsAt(day, periods)?.targetDeficitKcal, settings.targetWeightKg, profile?.heightCm, max)
        }
    }

    val state: StateFlow<TargetUiState> = combine(source, dragValue, editedText, weightError) { src, drag, text, error ->
        val max = src.max
        val steps = max?.let { DeficitLimits.steps(it.valueKcal) }.orEmpty()
        val stored = src.storedDeficit ?: 0
        val shown = when {
            max == null || max.locked -> stored
            else -> (drag ?: stored).coerceIn(EnergyConstants.DEFICIT_MIN, max.valueKcal)
        }
        TargetUiState(
            max = max,
            steps = steps,
            deficit = shown,
            sixMonthLossKg = EnergyCalculator.sixMonthLossKg(shown),
            targetWeightText = text ?: src.storedTargetKg?.let(::formatOneDecimal).orEmpty(),
            minTargetKg = src.heightCm?.let { EnergyCalculator.targetWeightRange(it.toDouble()).start },
            targetWeightError = error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TargetUiState())

    /** Während des Ziehens: nur die Anzeige ändert sich, es wird nichts gespeichert. */
    fun onSliderChange(value: Int) {
        dragValue.value = value
    }

    /** Beim Loslassen: speichert den angezeigten Wert als neue Periode ab heute, wenn er vom gespeicherten abweicht. */
    fun onSliderFinished() {
        val value = state.value.deficit
        viewModelScope.launch {
            updateSettingsPeriod(today.first(), targetDeficitKcal = value)
            dragValue.value = null
        }
    }

    fun onTargetWeightChange(text: String) {
        editedText.value = text
        weightError.value = false
    }

    /** „Übernehmen“: leer löscht das Zielgewicht, ein Wert unter der Untergrenze oder nicht lesbar wird abgewiesen. */
    fun onTargetWeightApply() {
        val min = state.value.minTargetKg ?: return
        val text = state.value.targetWeightText
        val kg = if (text.isBlank()) null else parseDecimalDe(text)
        if (text.isNotBlank() && (kg == null || kg < min)) {
            weightError.value = true
            return
        }
        viewModelScope.launch {
            settingsRepository.save(settingsRepository.observe().first().copy(targetWeightKg = kg, updatedAt = clock.now()))
            editedText.value = null
        }
    }

    companion object {
        fun factory(deps: ProfileDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TargetViewModel(
                    deps.settingsRepository,
                    deps.profileRepository,
                    deps.observeDeficitLimits,
                    deps.updateSettingsPeriod,
                    deps.observeCurrentLogicalDate(),
                    deps.clock,
                )
            }
        }
    }
}
