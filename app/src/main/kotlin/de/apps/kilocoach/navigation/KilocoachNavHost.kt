// Diese Datei baut die beiden Navigationsbereiche der App: OnboardingNavHost (ohne Scaffold und
// Bottom-Bar) und KilocoachNavHost (Scaffold mit Bottom-Bar und flacher Tab-Navigation). Die Graphen
// stammen aus den Feature-Modulen; KilocoachRoot wählt über resolveStart (Start.kt), welcher Bereich
// erscheint.
package de.apps.kilocoach.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import de.apps.kilocoach.AppContainer
import de.apps.kilocoach.KilocoachBottomBar
import de.apps.kilocoach.MoreScreen
import de.apps.kilocoach.TopLevelDestination
import de.apps.kilocoach.activity.ActivityGraphRoute
import de.apps.kilocoach.activity.ActivityRoute
import de.apps.kilocoach.HealthConnectButton
import de.apps.kilocoach.GarminPanel
import de.apps.kilocoach.NotificationHint
import de.apps.kilocoach.activity.activityGraph
import de.apps.kilocoach.dashboard.DashboardGraphRoute
import de.apps.kilocoach.dashboard.dashboardGraph
import de.apps.kilocoach.dashboard.daycheck.DAY_CHECK_SHOWN_DATE_KEY
import de.apps.kilocoach.dashboard.daycheck.DayCheckRoute
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.dashboard.weeks.WeeksRoute
import de.apps.kilocoach.intake.InputMode
import de.apps.kilocoach.intake.IntakeGraphRoute
import de.apps.kilocoach.intake.IntakeRoute
import de.apps.kilocoach.intake.drinks.DrinksSection
import de.apps.kilocoach.intake.intakeGraph
import de.apps.kilocoach.profile.OnboardingGraphRoute
import de.apps.kilocoach.profile.onboardingGraph
import de.apps.kilocoach.profile.SettingsRoute
import de.apps.kilocoach.profile.profileGraph
import de.apps.kilocoach.weight.WeightGraphRoute
import de.apps.kilocoach.weight.weightGraph
import kotlinx.serialization.Serializable

/** Screen „Mehr“ (Liste mit Profil, Zielmarke, Einstellungen); liegt in :app, weil er zwei Features verbindet. */
@Serializable
data object MoreRoute

/** Onboarding ohne Bottom-Bar; die Insets setzt der Onboarding-Screen selbst. */
@Composable
fun OnboardingNavHost(container: AppContainer) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = OnboardingGraphRoute) {
        onboardingGraph(deps = container)
    }
}

/** Home mit Bottom-Bar und eigenem NavHost; Startziel ist „Heute“. */
@Composable
fun KilocoachNavHost(container: AppContainer) {
    val navController = rememberNavController()
    // singleTop: Ein Deep Link der Benachrichtigung (kilocoach://daycheck/{date}) kommt als neuer Intent in die laufende Activity.
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity, navController) {
        val listener = androidx.core.util.Consumer<android.content.Intent> { navController.handleDeepLink(it) }
        activity?.addOnNewIntentListener(listener)
        onDispose { activity?.removeOnNewIntentListener(listener) }
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    Scaffold(
        bottomBar = {
            KilocoachBottomBar(
                currentDestination = backStackEntry?.destination,
                onSelect = { navController.navigateToTab(it.route) },
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DashboardGraphRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            dashboardGraph(
                container,
                onAddMeal = { navController.navigateToTab(IntakeGraphRoute) },
                onAddActivity = { navController.navigateToTab(ActivityGraphRoute) },
                // „Getränk erfassen“: Mahlzeiten-Tab direkt im Reiter Getränke (heute); navigateToTab räumt bis „Heute“ ab, es gibt keinen doppelten Eintrag (D-101).
                onAddDrink = { navController.navigateToTab(IntakeRoute(null, InputMode.DRINKS)) },
                // Hinweis „offene Vortage“ und Link „Tagescheck“ öffnen den Tagescheck des Tages (auch per Deep Link, D-75).
                onOpenDay = { navController.navigate(DayCheckRoute(it.toString())) },
                // Einträge im Tagescheck öffnen „Mahlzeiten“ bzw. „Aktivitäten“ für diesen Tag direkt im aktuellen Back-Stack
                // (kein Tab-Wechsel): System-Zurück führt so zum Tagescheck zurück, die Bottom-Bar zeigt den passenden Tab.
                onOpenIntake = { navController.navigate(IntakeRoute(it.toString())) },
                onOpenActivity = { navController.navigate(ActivityRoute(it.toString())) },
                // Hinweiskarte „Gewicht eintragen“ (Aufgabe 19): Tab „Gewicht“.
                onOpenWeight = { navController.navigateToTab(WeightGraphRoute) },
                // Karte „Diese Woche“ (Aufgabe 21): Wochenauswertung im Back-Stack von Heute, Zurück führt zum Dashboard.
                onOpenWeeks = { navController.navigate(WeeksRoute) },
                onBack = { navController.popBackStack() },
                // Getränke im Tagescheck (Aufgabe 17); „Getränk ergänzen“ öffnet den Reiter Getränke für den Tag im aktuellen Back-Stack (wie onOpenIntake, D-78, D-101).
                drinksSection = { date ->
                    DrinksSection(container, date, onAddDrink = { navController.navigate(IntakeRoute(date.toString(), InputMode.DRINKS)) })
                },
                // Hinweis auf ausgeschaltete Benachrichtigungen (Aufgabe 18), nur bei eingeschalteter Abend-Erinnerung.
                notificationHint = { NotificationHint(container) },
            )
            intakeGraph(
                container,
                navController,
                // Fehlertexte der Foto-Schätzung (kein Key, Modell nicht verfügbar) führen zu Einstellungen → KI (Aufgabe 26).
                onOpenAiSettings = { navController.navigate(SettingsRoute) },
                onOpenDayCheck = { navController.openDayCheck(it) },
            )
            weightGraph(container)
            composable<MoreRoute> { MoreScreen(onOpen = { navController.navigate(it) }) }
            // Knopf „Mit Health Connect verbinden“ (Aufgabe 29): der Berechtigungsdialog braucht connect-client, daher als Slot aus :app.
            profileGraph(container, healthConnectButton = { enabled, onResult -> HealthConnectButton(container, enabled, onResult) }, garminPanel = { GarminPanel(container, showSetup = true) })
            activityGraph(container, onNavigate = { navController.navigate(it) }, onOpenDayCheck = { navController.openDayCheck(it) }, garminPanel = { date -> GarminPanel(container, date, showSetup = false) })
        }
    }
}

/**
 * Link „Zum Tagescheck“ in Mahlzeiten und Aktivitäten: Kam man aus dem Tagescheck desselben Tages (vorheriger Back-Stack-Eintrag zeigt ihn,
 * [DAY_CHECK_SHOWN_DATE_KEY] bzw. Routenargument), führt der Link zurück, sonst öffnet er den Tagescheck im aktuellen Back-Stack (wie D-78).
 */
private fun NavHostController.openDayCheck(date: LogicalDate) {
    val previous = previousBackStackEntry
    val previousDate = if (previous?.destination?.hasRoute<DayCheckRoute>() == true) {
        previous.savedStateHandle.get<String>(DAY_CHECK_SHOWN_DATE_KEY) ?: runCatching { previous.toRoute<DayCheckRoute>().date }.getOrNull()
    } else {
        null
    }
    if (previousDate == date.toString()) popBackStack() else navigate(DayCheckRoute(date.toString()))
}

/**
 * Tab-Wechsel: zurück bis zum Startziel („Heute“) und das Ziel des Tabs oben auf den Stack. Ein Tipp zeigt immer
 * die Wurzel des Tabs (auch „Heute“ aus einem über den Tagescheck geöffneten Screen); es wird bewusst kein
 * Zustand gespeichert oder wiederhergestellt (D-71: „Mehr“ öffnet immer die Liste, D-78). Zurück führt aus jedem Tab
 * zu „Heute“, dort beendet es die App. Bottom-Bar und Dashboard-Schnellzugriffe nutzen denselben Weg.
 */
private fun NavHostController.navigateToTab(route: Any) {
    val start = graph.findStartDestination().id
    // „Heute“ ist das Startziel: alles darüber (Tagescheck, geöffnete Screens) abräumen, ohne ein zweites Dashboard zu stapeln.
    if (route == DashboardGraphRoute) {
        if (!popBackStack(start, inclusive = false)) navigate(route) { popUpTo(start) { inclusive = true } }
        return
    }
    navigate(route) {
        popUpTo(start)
        launchSingleTop = true
    }
}
