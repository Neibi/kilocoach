// Diese Datei ist das ViewModel des Profilscreens: sie kombiniert Profil, Messungen, Starttag und den heutigen logischen Tag
// zu ProfileOverview (core-domain) und steuert den Bearbeiten-Dialog (ohne Gewicht, D-79). Die Quellen kommen über ProfileDependencies (AppContainer),
// gespeichert wird über UpdateProfile; der Zustand geht an ProfileScreen.
package de.apps.kilocoach.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.profile.ProfileField
import de.apps.kilocoach.domain.profile.ProfileOverview
import de.apps.kilocoach.domain.profile.ProfileOverviewCalculator
import de.apps.kilocoach.domain.profile.UpdateProfile
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Zustand des Bearbeiten-Dialogs. */
data class ProfileEditState(
    val formUi: ProfileFormUi,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
)

/** Zustand des Profilscreens; [loaded] ist erst nach dem ersten Laden `true`, [overview] fehlt ohne Profil oder Messung. */
data class ProfileUiState(
    val loaded: Boolean = false,
    val profile: Profile? = null,
    val overview: ProfileOverview? = null,
    val edit: ProfileEditState? = null,
)

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val weightRepository: WeightRepository,
    settingsRepository: SettingsRepository,
    today: Flow<LogicalDate>,
    private val updateProfile: UpdateProfile,
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
) : ViewModel() {
    private val edit = MutableStateFlow<ProfileEditState?>(null)

    val state: StateFlow<ProfileUiState> = combine(
        profileRepository.observe(),
        weightRepository.observeAll(),
        settingsRepository.observe().map { it.startDate },
        today,
        edit,
    ) { profile, weights, startDate, day, editState ->
        ProfileUiState(
            loaded = true,
            profile = profile,
            overview = profile?.let { ProfileOverviewCalculator.compute(it, weights, startDate, day) },
            edit = editState,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    private fun today(): LogicalDate = LogicalDay.of(clock.now(), zoneProvider.zone())

    /** Öffnet den Dialog, vorbelegt mit den Profilwerten (ohne Gewicht, das gibt es nur im Gewicht-Tab, D-79). */
    fun onEditClick() {
        val overview = state.value.overview ?: return
        val profile = state.value.profile ?: return
        val form = ProfileFormState(
            heightText = profile.heightCm.toString(),
            birthYearText = profile.birthYear.toString(),
            sex = profile.sex,
        )
        edit.value = ProfileEditState(ProfileFormUi.evaluate(form, emptySet(), today(), includeWeight = false))
    }

    fun onEditDismiss() {
        edit.value = null
    }

    fun onHeightChange(text: String) = change(ProfileField.HEIGHT) { it.copy(heightText = text) }
    fun onBirthYearChange(text: String) = change(ProfileField.BIRTH_YEAR) { it.copy(birthYearText = text) }
    fun onSexChange(sex: Sex) = change(ProfileField.SEX) { it.copy(sex = sex) }

    private fun change(field: ProfileField, change: (ProfileFormState) -> ProfileFormState) {
        val day = today()
        edit.update { e -> e?.copy(formUi = e.formUi.edit(field, day, change), saveFailed = false) }
    }

    /** Speichert Größe, Geburtsjahr und Geschlecht über [UpdateProfile]; schließt den Dialog bei Erfolg. */
    fun onEditSave() {
        val current = edit.value ?: return
        val input = current.formUi.input
        if (input == null || current.saving) return
        edit.update { it?.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                updateProfile(input.heightCm, input.birthYear, input.sex)
                edit.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                edit.update { it?.copy(saving = false, saveFailed = true) }
            }
        }
    }

    companion object {
        fun factory(deps: ProfileDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    deps.profileRepository,
                    deps.weightRepository,
                    deps.settingsRepository,
                    deps.observeCurrentLogicalDate(),
                    deps.updateProfile,
                    deps.clock,
                    deps.zoneProvider,
                )
            }
        }
    }
}
