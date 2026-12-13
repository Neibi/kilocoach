// Diese Datei ist die oberste Composable der App: sie entscheidet über resolveStart (Start.kt) zwischen
// leerer Fläche, Onboarding ohne Bottom-Bar und Home mit Bottom-Bar. Der Container kommt von
// MainActivity; die beiden Navigationsbereiche stehen in navigation/KilocoachNavHost.kt.
package de.apps.kilocoach

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.apps.kilocoach.navigation.KilocoachNavHost
import de.apps.kilocoach.navigation.OnboardingNavHost

@Composable
fun KilocoachRoot(container: AppContainer) {
    val viewModel: StartViewModel = viewModel(factory = StartViewModel.factory(container.profileRepository))
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    // Die Surface liefert die Hintergrundfarbe auch im Zustand Loading, damit nichts aufblitzt.
    Surface(modifier = Modifier.fillMaxSize()) {
        when (resolveStart(profile)) {
            StartDestination.Loading -> Unit
            StartDestination.Onboarding -> OnboardingNavHost(container)
            StartDestination.Home -> {
                KilocoachNavHost(container)
                // Einmalige Erklärung und Systemabfrage für Benachrichtigungen (Aufgabe 18).
                NotificationPermissionPrompt(container)
            }
        }
    }
}
