// Diese Datei zeigt das Dashboard „Start“ (Titel „Kilocoach – Woche i“, D-111): Hinweise zuerst (offene Vortage, Gewicht, Benachrichtigung), dann eine Karte mit Wochenfächer (links) und Tagesringe (rechts), die Karte „Streak“ (gamification/StreakCard.kt) und die Karte „Erfassen“ mit den Knöpfen „Mahlzeit“, „Aktivität“, „Getränk“ und abgesetztem „Tagescheck“.
// Alle Werte kommen fertig als DashboardUiState aus DashboardViewModel; die Fächersegmente baut weeks/WeekFanSegments.kt, gezeichnet wird mit WeekFan und DayRainbow (core-ui). Tipp auf die Woche öffnet die Wochenauswertung, Tipp auf den Tag den Tagescheck.
// Erreichbar über den Tab „Start“ (DashboardGraph.kt).
package de.apps.kilocoach.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.dashboard.gamification.StreakCard
import de.apps.kilocoach.dashboard.daycheck.BalanceTone
import de.apps.kilocoach.dashboard.daycheck.balanceTone
import de.apps.kilocoach.dashboard.weeks.fanSegments
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.ui.components.DayRainbow
import de.apps.kilocoach.ui.components.HintCard
import de.apps.kilocoach.ui.components.WeekFan
import de.apps.kilocoach.ui.format.formatKcal
import de.apps.kilocoach.ui.theme.LocalStatusColors

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onAddMeal: () -> Unit,
    onAddActivity: () -> Unit,
    onAddDrink: () -> Unit,
    onOpenDay: (LogicalDate) -> Unit,
    onOpenWeight: () -> Unit,
    onOpenWeeks: () -> Unit,
    notificationHint: @Composable () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val weightDays by viewModel.weightHintDays.collectAsStateWithLifecycle()
    DashboardContent(state, weightDays, onAddMeal, onAddActivity, onAddDrink, onOpenDay, onOpenWeight, onOpenWeeks, notificationHint)
}

@Composable
private fun DashboardContent(
    state: DashboardUiState,
    weightDays: Int?,
    onAddMeal: () -> Unit,
    onAddActivity: () -> Unit,
    onAddDrink: () -> Unit,
    onOpenDay: (LogicalDate) -> Unit,
    onOpenWeight: () -> Unit,
    onOpenWeeks: () -> Unit,
    notificationHint: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val title = (state as? DashboardUiState.Content)?.let { stringResource(R.string.dashboard_title_week, it.weekNumber) }
            ?: stringResource(R.string.dashboard_title)
        Text(title, style = MaterialTheme.typography.headlineMedium)
        when (state) {
            DashboardUiState.Loading -> Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is DashboardUiState.Content -> OpenDaysHint(state, onOpenDay)
        }
        WeightHintSlot(weightDays, onOpenWeight)
        notificationHint()
        if (state is DashboardUiState.Content) {
            GaugeCard(state, onOpenDay, onOpenWeeks)
            state.streak?.let { StreakCard(it, onOpenDay) }
        }
        AddGroupCard(
            onAddMeal = onAddMeal,
            onAddActivity = onAddActivity,
            onAddDrink = onAddDrink,
            onOpenDayCheck = (state as? DashboardUiState.Content)?.let { { onOpenDay(it.today) } },
        )
    }
}

/** Karte „Erfassen“: drei gleich breite Symbol-Knöpfe, Trennlinie, darunter „Tagescheck“ (nur mit Inhalt, D-107). */
@Composable
private fun AddGroupCard(onAddMeal: () -> Unit, onAddActivity: () -> Unit, onAddDrink: () -> Unit, onOpenDayCheck: (() -> Unit)?) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AddButton(R.drawable.ic_add_meal, R.string.dashboard_add_meal, onAddMeal, Modifier.weight(1f))
                AddButton(R.drawable.ic_add_activity, R.string.dashboard_add_activity, onAddActivity, Modifier.weight(1f))
                AddButton(R.drawable.ic_add_drink, R.string.dashboard_add_drink, onAddDrink, Modifier.weight(1f))
            }
            if (onOpenDayCheck != null) {
                HorizontalDivider()
                TextButton(onClick = onOpenDayCheck, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.dashboard_open_day_check), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AddButton(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit, modifier: Modifier) {
    FilledTonalButton(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
            Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun OpenDaysHint(state: DashboardUiState.Content, onOpenDay: (LogicalDate) -> Unit) {
    val oldest = state.openDays.firstOrNull() ?: return
    HintCard(
        text = pluralStringResource(R.plurals.dashboard_open_days, state.openDays.size, state.openDays.size),
        modifier = Modifier.fillMaxWidth().clickable { onOpenDay(oldest) },
    )
}

/** Karte mit Wochenfächer (ca. 60 %) und Tagesregenbogen (ca. 40 %) nebeneinander. */
@Composable
private fun GaugeCard(state: DashboardUiState.Content, onOpenDay: (LogicalDate) -> Unit, onOpenWeeks: () -> Unit) {
    val status = LocalStatusColors.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    val tone = when (balanceTone(state.balanceKcal, state.todayInvalid)) {
        BalanceTone.DEFICIT -> status.deficit
        BalanceTone.SURPLUS -> status.surplus
        BalanceTone.NEUTRAL -> onSurface
        BalanceTone.MUTED -> status.muted
    }
    val week = state.week
    val avg = week.avgBalance
    val enough = week.enoughData && avg != null
    val days = stringResource(R.string.dashboard_week_days, week.closedDays, week.daysInWeek)
    val centerText = if (enough) stringResource(R.string.dashboard_week_avg, formatKcal(avg!!, signed = true, includeUnit = false)) else stringResource(R.string.dashboard_week_few)
    val subText = stringResource(R.string.dashboard_week_sub, week.week.week, days)
    val weekDescription = if (enough) {
        stringResource(R.string.dashboard_week_description, formatKcal(avg!!, signed = true), days)
    } else {
        stringResource(R.string.dashboard_week_description_few, days)
    }
    val segments = fanSegments(
        cells = state.weekCells,
        labels = stringArrayResource(R.array.weeks_weekdays_short).toList(),
        todayIndex = state.today.value.dayOfWeek.value - 1,
        todayBalance = state.balanceKcal,
        todayInvalid = state.todayInvalid,
        nothingLogged = state.nothingLogged,
        targetDeficit = state.targetDeficit,
        colors = status,
        neutral = onSurface,
    )
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(0.6f).clickable(onClick = onOpenWeeks), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.dashboard_week_title), style = MaterialTheme.typography.titleSmall)
                    WeekFan(segments, centerText, subText, weekDescription)
                }
                Column(Modifier.weight(0.4f).clickable { onOpenDay(state.today) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.dashboard_today_title), style = MaterialTheme.typography.titleSmall)
                    DayRainbow(state.intakeKcal, state.tdeeKcal, state.activityKcal, state.balanceKcal, tone, Modifier.padding(top = 8.dp))
                }
            }
            if (state.nothingLogged) {
                Text(
                    stringResource(R.string.dashboard_nothing_logged),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
