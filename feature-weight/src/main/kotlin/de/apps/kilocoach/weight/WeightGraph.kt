// Diese Datei registriert den Navigationsgraphen des Features weight: Startziel ist WeightRoute mit WeightScreen (samt WeightViewModel).
// Die Routen stehen in Routes.kt, die Abhängigkeiten kommen über WeightDependencies; :app (KilocoachNavHost) ruft die Funktion auf.
package de.apps.kilocoach.weight

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation

/** Graph des Features weight; Startziel ist [WeightRoute] (Tab „Gewicht“). */
fun NavGraphBuilder.weightGraph(deps: WeightDependencies) {
    navigation<WeightGraphRoute>(startDestination = WeightRoute) {
        composable<WeightRoute> {
            val viewModel: WeightViewModel = viewModel(factory = WeightViewModel.factory(deps))
            WeightScreen(viewModel)
        }
    }
}
