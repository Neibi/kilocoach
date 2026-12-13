// Diese Datei registriert den Navigationsgraphen des Features dashboard: Startziel ist DashboardRoute mit DashboardScreen (samt DashboardViewModel).
// Die Routen stehen in Routes.kt, die Abhängigkeiten kommen über DashboardDependencies; :app (KilocoachNavHost) ruft die Funktion auf
// und übergibt die Navigationsziele der Schnellzugriffe, des Tagescheck und der Einträge darin als Callbacks. Der Tagescheck (DayCheckRoute, legt den gezeigten Tag im SavedStateHandle ab)
// ist auch per Deep Link kilocoach://daycheck/{date} erreichbar; die Wochenauswertung (WeeksRoute) liegt im selben Graph.
package de.apps.kilocoach.dashboard

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.dashboard.daycheck.DAY_CHECK_SHOWN_DATE_KEY
import de.apps.kilocoach.dashboard.daycheck.DayCheckUiState
import de.apps.kilocoach.dashboard.daycheck.DAY_CHECK_DEEP_LINK_BASE
import de.apps.kilocoach.dashboard.daycheck.DayCheckRoute
import de.apps.kilocoach.dashboard.daycheck.DayCheckScreen
import de.apps.kilocoach.dashboard.daycheck.DayCheckViewModel
import de.apps.kilocoach.dashboard.weeks.WeeksEvent
import de.apps.kilocoach.dashboard.weeks.WeeksRoute
import de.apps.kilocoach.dashboard.weeks.WeeksScreen
import de.apps.kilocoach.dashboard.weeks.WeeksViewModel
import de.apps.kilocoach.domain.time.LogicalDate

/**
 * Graph des Features dashboard; Startziel ist [DashboardRoute]. [onOpenDay] bekommt den Tag für den Tagescheck (heute oder ältester offener Vortag).
 * [onAddDrink] ist der Schnellzugriff „Getränk erfassen“ (Reiter Getränke, heute, D-101). [onOpenIntake] und [onOpenActivity] öffnen „Erfassen“ bzw. „Aktivität“ für den Tag des Tagescheck; [onOpenWeight] öffnet den Gewicht-Tab (Hinweiskarte [G1]); [onOpenWeeks] öffnet [WeeksRoute] (Karte „Diese Woche“), [onBack] schließt sie wieder (Aufgabe 21); die Tagesleiste dort ruft ebenfalls [onOpenDay] (Aufgabe 30c); [drinksSection] ist der Slot für Aufgabe 17.
 * [notificationHint] ist der Slot für den Hinweis auf fehlende Benachrichtigungsrechte (Aufgabe 18, kommt aus :app).
 */
fun NavGraphBuilder.dashboardGraph(
    deps: DashboardDependencies,
    onAddMeal: () -> Unit,
    onAddActivity: () -> Unit,
    onAddDrink: () -> Unit,
    onOpenDay: (LogicalDate) -> Unit,
    onOpenIntake: (LogicalDate) -> Unit,
    onOpenActivity: (LogicalDate) -> Unit,
    onOpenWeight: () -> Unit,
    onOpenWeeks: () -> Unit,
    onBack: () -> Unit,
    drinksSection: @Composable (LogicalDate) -> Unit = {},
    notificationHint: @Composable () -> Unit = {},
) {
    navigation<DashboardGraphRoute>(startDestination = DashboardRoute) {
        composable<DashboardRoute> {
            val viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(deps))
            DashboardScreen(viewModel, onAddMeal, onAddActivity, onAddDrink, onOpenDay, onOpenWeight, onOpenWeeks, notificationHint)
        }
        composable<DayCheckRoute>(deepLinks = listOf(navDeepLink<DayCheckRoute>(basePath = DAY_CHECK_DEEP_LINK_BASE))) { entry ->
            // Ungültiges Datum im Deep Link: heute zeigen statt abzustürzen.
            val date = runCatching { LogicalDate.parse(entry.toRoute<DayCheckRoute>().date) }.getOrNull()
            val viewModel: DayCheckViewModel = viewModel(factory = DayCheckViewModel.factory(deps, date))
            // Der gezeigte Tag (nach Pfeilen/Datumsauswahl) steht im SavedStateHandle des Eintrags, damit :app den Link „Zum Tagescheck“ ohne Schleife auflösen kann.
            val shown = (viewModel.state.collectAsStateWithLifecycle().value as? DayCheckUiState.Content)?.date
            LaunchedEffect(shown) { shown?.let { entry.savedStateHandle[DAY_CHECK_SHOWN_DATE_KEY] = it.toString() } }
            DayCheckScreen(viewModel, onOpenIntake, onOpenActivity, drinksSection)
        }
        composable<WeeksRoute> {
            val viewModel: WeeksViewModel = viewModel(factory = WeeksViewModel.factory(deps))
            WeeksScreen(viewModel, { event -> if (event == WeeksEvent.Back) onBack() }, onOpenDay)
        }
    }
}
