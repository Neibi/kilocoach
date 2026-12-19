// Diese Datei registriert die Navigationsgraphen des Features profile: Onboarding (eigener Graph ohne Bottom-Bar) sowie
// Profil, Zielmarke und Einstellungen. Die Routen stehen in
// Routes.kt, die Abhängigkeiten kommen über ProfileDependencies; :app (KilocoachNavHost) ruft die Funktionen auf.
package de.apps.kilocoach.profile

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import de.apps.kilocoach.profile.onboarding.OnboardingScreen
import de.apps.kilocoach.profile.onboarding.OnboardingViewModel
import de.apps.kilocoach.profile.settings.AiSettingsViewModel
import de.apps.kilocoach.profile.settings.DataViewModel
import de.apps.kilocoach.profile.settings.SettingsScreen
import de.apps.kilocoach.profile.settings.SettingsViewModel
import de.apps.kilocoach.profile.target.TargetScreen
import de.apps.kilocoach.profile.target.TargetViewModel

/**
 * Onboarding-Graph (ohne Bottom-Bar, die :app nur im Home-Teil zeigt). Startziel ist [OnboardingRoute]. Nach dem Speichern
 * ersetzt :app den ganzen Onboarding-Bereich durch Home (resolveStart); es gibt kein Zurück ins Onboarding.
 */
fun NavGraphBuilder.onboardingGraph(deps: ProfileDependencies) {
    navigation<OnboardingGraphRoute>(startDestination = OnboardingRoute) {
        composable<OnboardingRoute> {
            val viewModel: OnboardingViewModel = viewModel(factory = OnboardingViewModel.factory(deps))
            OnboardingScreen(viewModel)
        }
    }
}

/**
 * Graph für Profil, Zielmarke und Einstellungen (Tab „Mehr“); Startziel ist [ProfileRoute]. [healthConnectButton] ist der Knopf
 * „Mit Health Connect verbinden“ aus :app (der Berechtigungsdialog braucht connect-client); `onResult` meldet das Ergebnis des Dialogs.
 */
fun NavGraphBuilder.profileGraph(
    deps: ProfileDependencies,
    healthConnectButton: @Composable (enabled: Boolean, onResult: () -> Unit) -> Unit,
    garminPanel: @Composable () -> Unit = {},
) {
    navigation<ProfileGraphRoute>(startDestination = ProfileRoute) {
        composable<ProfileRoute> {
            val viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.factory(deps))
            ProfileScreen(viewModel)
        }
        composable<TargetMarkRoute> {
            val viewModel: TargetViewModel = viewModel(factory = TargetViewModel.factory(deps))
            TargetScreen(viewModel)
        }
        composable<SettingsRoute> {
            val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(deps))
            val dataViewModel: DataViewModel = viewModel(factory = DataViewModel.factory(deps))
            val aiViewModel: AiSettingsViewModel = viewModel(factory = AiSettingsViewModel.factory(deps))
            SettingsScreen(viewModel, dataViewModel, aiViewModel, healthConnectButton, garminPanel)
        }
    }
}
