// Diese Datei beschreibt die fünf Ziele der Bottom-Bar (Start, Mahlzeiten, Aktivitäten, Gewicht, Mehr) und zeichnet die
// Leiste. KilocoachNavHost gibt die aktuelle Destination hinein und bekommt das gewählte Ziel zurück;
// markiert wird über die Route-Hierarchie (hasRoute), nicht über Strings. Aufbau begründet in [U1].
package de.apps.kilocoach

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavDestination.Companion.hasRoute
import de.apps.kilocoach.activity.ActivityGraphRoute
import de.apps.kilocoach.dashboard.DashboardGraphRoute
import de.apps.kilocoach.intake.IntakeGraphRoute
import de.apps.kilocoach.navigation.MoreRoute
import de.apps.kilocoach.profile.ProfileGraphRoute
import de.apps.kilocoach.weight.WeightGraphRoute
import kotlin.reflect.KClass

/**
 * Ein Ziel der Bottom-Bar. [route] ist das Navigationsziel beim Antippen, [selectedFor] sind die
 * Route-Klassen, bei denen der Tab als aktiv gilt (z. B. gehört unter „Mehr“ auch der Profil-Graph).
 */
enum class TopLevelDestination(
    val route: Any,
    val selectedFor: List<KClass<*>>,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    Today(DashboardGraphRoute, listOf(DashboardGraphRoute::class), R.string.tab_today, R.drawable.ic_tab_today),
    Intake(IntakeGraphRoute, listOf(IntakeGraphRoute::class), R.string.tab_intake, R.drawable.ic_tab_intake),
    Activity(
        ActivityGraphRoute,
        listOf(ActivityGraphRoute::class),
        R.string.tab_activity,
        R.drawable.ic_tab_activity,
    ),
    Weight(WeightGraphRoute, listOf(WeightGraphRoute::class), R.string.tab_weight, R.drawable.ic_tab_weight),
    More(
        MoreRoute,
        listOf(MoreRoute::class, ProfileGraphRoute::class),
        R.string.tab_more,
        R.drawable.ic_tab_more,
    ),
}

@Composable
fun KilocoachBottomBar(
    currentDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit,
) {
    NavigationBar {
        TopLevelDestination.entries.forEach { tab ->
            val selected = currentDestination?.hierarchy?.any { destination ->
                tab.selectedFor.any { destination.hasRoute(it) }
            } == true
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}
