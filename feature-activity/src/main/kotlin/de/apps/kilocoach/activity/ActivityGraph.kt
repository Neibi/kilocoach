// Diese Datei registriert den Navigationsgraphen des Features activity: Startziel ist ActivityRoute (Tagesliste) mit ActivityScreen,
// dazu ActivityTypesRoute mit der Typenverwaltung. Die Routen stehen in Routes.kt, die Abhängigkeiten kommen über ActivityDependencies;
// :app (KilocoachNavHost) ruft die Funktion auf.
package de.apps.kilocoach.activity

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable
import de.apps.kilocoach.domain.time.LogicalDate
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import de.apps.kilocoach.activity.types.ActivityTypeScreen
import de.apps.kilocoach.activity.types.ActivityTypeViewModel

/** Graph des Features activity; Startziel ist [ActivityRoute] (heute). [onOpenDayCheck] öffnet den Tagescheck des gewählten Tages (:app verdrahtet es). */
fun NavGraphBuilder.activityGraph(deps: ActivityDependencies, onNavigate: (Any) -> Unit, onOpenDayCheck: (LogicalDate) -> Unit = {}, garminPanel: @Composable (LogicalDate) -> Unit = {}) {
    navigation<ActivityGraphRoute>(startDestination = ActivityRoute()) {
        composable<ActivityRoute> { entry ->
            val route = entry.toRoute<ActivityRoute>()
            val viewModel: ActivityViewModel = viewModel(factory = ActivityViewModel.factory(deps, route.dateIso))
            ActivityScreen(
                viewModel,
                onOpenTypes = { onNavigate(ActivityTypesRoute()) },
                onEditType = { onNavigate(ActivityTypesRoute(it)) },
                onOpenDayCheck = onOpenDayCheck,
                garminPanel = garminPanel,
            )
        }
        composable<ActivityTypesRoute> { entry ->
            val route = entry.toRoute<ActivityTypesRoute>()
            val viewModel: ActivityTypeViewModel = viewModel(factory = ActivityTypeViewModel.factory(deps, route.editTypeId))
            ActivityTypeScreen(viewModel)
        }
    }
}
