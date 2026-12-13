// Diese Datei ist das ViewModel des Onboardings: sie hält den Formularzustand der vier Felder und ruft beim
// „Weiter“ CompleteOnboarding aus core-domain auf. Die Abhängigkeiten kommen über ProfileDependencies (AppContainer),
// der Zustand geht an OnboardingScreen. Nach Erfolg schaltet :app (resolveStart) selbst auf Home um.
package de.apps.kilocoach.profile.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.profile.CompleteOnboarding
import de.apps.kilocoach.domain.profile.ProfileField
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import de.apps.kilocoach.profile.ProfileDependencies
import de.apps.kilocoach.profile.ProfileFormState
import de.apps.kilocoach.profile.ProfileFormUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Zustand des Onboardings: Formular, laufendes Speichern und Speicherfehler. */
data class OnboardingUiState(
    val formUi: ProfileFormUi,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
)

class OnboardingViewModel(
    private val completeOnboarding: CompleteOnboarding,
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(OnboardingUiState(ProfileFormUi.empty(today())))
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    private fun today(): LogicalDate = LogicalDay.of(clock.now(), zoneProvider.zone())

    fun onHeightChange(text: String) = edit(ProfileField.HEIGHT) { it.copy(heightText = text) }
    fun onBirthYearChange(text: String) = edit(ProfileField.BIRTH_YEAR) { it.copy(birthYearText = text) }
    fun onSexChange(sex: Sex) = edit(ProfileField.SEX) { it.copy(sex = sex) }
    fun onWeightChange(text: String) = edit(ProfileField.WEIGHT) { it.copy(weightText = text) }

    private fun edit(field: ProfileField, change: (ProfileFormState) -> ProfileFormState) {
        val today = today()
        _state.update { it.copy(formUi = it.formUi.edit(field, today, change), saveFailed = false) }
    }

    /** „Weiter“: nur bei gültigem Formular; Fehler beim Speichern setzt [OnboardingUiState.saveFailed]. */
    fun onContinue() {
        val current = _state.value
        val input = current.formUi.input
        if (input == null || current.saving) return
        _state.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                completeOnboarding(input)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(saving = false, saveFailed = true) }
            }
        }
    }

    companion object {
        fun factory(deps: ProfileDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer { OnboardingViewModel(deps.completeOnboarding, deps.clock, deps.zoneProvider) }
        }
    }
}
