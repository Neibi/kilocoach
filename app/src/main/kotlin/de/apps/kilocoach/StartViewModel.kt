// Diese Datei hält den Ladezustand des Profils für die Startentscheidung. Das Profil kommt aus dem
// ProfileRepository (AppContainer), KilocoachRoot liest den Zustand und übergibt ihn an resolveStart
// (Start.kt). Im ViewModel überlebt der Zustand das Drehen, sodass kein Loading-Flackern entsteht.
package de.apps.kilocoach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.ui.state.Loadable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class StartViewModel(profileRepository: ProfileRepository) : ViewModel() {
    val profile: StateFlow<Loadable<Profile?>> = profileRepository.observe()
        .map<Profile?, Loadable<Profile?>> { Loadable.Loaded(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loadable.Loading)

    companion object {
        fun factory(profileRepository: ProfileRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { StartViewModel(profileRepository) }
        }
    }
}
