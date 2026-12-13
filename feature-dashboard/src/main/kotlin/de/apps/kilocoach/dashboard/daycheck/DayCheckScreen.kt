// Diese Datei zeigt den Tagescheck: gemeinsame Datumsleiste (core-ui DayNavigator, Tipp aufs Datum öffnet DayPickerDialog), Bilanzkopf (Ring mit Bilanz, Zufuhr, Verbrauch), Abschnittsköpfe mit Summen, Listen der Mahlzeiten (ohne Getränke) und Aktivitäten,
// den Slot für die Getränke (Aufgabe 17) und eine Statuszeile (heute, zählt, ungültig, ohne Einträge; kein Abschließen von Hand, D-81). Der Zustand kommt aus DayCheckViewModel
// (DayCheckUiState); Tippen auf einen Eintrag öffnet „Erfassen“ bzw. „Aktivität“ für diesen Tag über Callbacks, die :app verdrahtet.
package de.apps.kilocoach.dashboard.daycheck

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.dashboard.R
import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.ui.components.BalanceRing
import de.apps.kilocoach.ui.components.DayNavigator
import de.apps.kilocoach.ui.components.DayPickerDialog
import de.apps.kilocoach.ui.components.HintCard
import de.apps.kilocoach.ui.components.SectionHeader
import de.apps.kilocoach.ui.format.formatKcal
import de.apps.kilocoach.ui.theme.LocalStatusColors

@Composable
fun DayCheckScreen(
    viewModel: DayCheckViewModel,
    onOpenIntake: (LogicalDate) -> Unit,
    onOpenActivity: (LogicalDate) -> Unit,
    drinksSection: @Composable (LogicalDate) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DayCheckScreen(state, viewModel::onEvent, onOpenIntake, onOpenActivity, drinksSection)
}

@Composable
fun DayCheckScreen(
    state: DayCheckUiState,
    onEvent: (DayCheckEvent) -> Unit,
    onOpenIntake: (LogicalDate) -> Unit,
    onOpenActivity: (LogicalDate) -> Unit,
    drinksSection: @Composable (LogicalDate) -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.daycheck_title), style = MaterialTheme.typography.headlineSmall)
        when (state) {
            DayCheckUiState.Loading -> Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is DayCheckUiState.Content -> DayCheckContent(state, onEvent, onOpenIntake, onOpenActivity, drinksSection)
        }
    }
}

@Composable
private fun DayCheckContent(
    state: DayCheckUiState.Content,
    onEvent: (DayCheckEvent) -> Unit,
    onOpenIntake: (LogicalDate) -> Unit,
    onOpenActivity: (LogicalDate) -> Unit,
    drinksSection: @Composable (LogicalDate) -> Unit,
) {
    val summary = state.summary
    var showPicker by remember { mutableStateOf(false) }
    DayNavigator(
        date = state.date.value,
        isToday = state.isToday,
        canGoBack = state.canGoBack,
        canGoForward = state.canGoForward,
        onPrevious = { onEvent(DayCheckEvent.PreviousDay) },
        onNext = { onEvent(DayCheckEvent.NextDay) },
        onPick = { showPicker = true },
    )
    if (showPicker) {
        DayPickerDialog(
            current = state.date.value,
            min = state.minDate?.value,
            max = state.maxDate.value,
            onSelect = { onEvent(DayCheckEvent.SelectDate(LogicalDate(it))); showPicker = false },
            onDismiss = { showPicker = false },
        )
    }
    DayCheckHeader(summary.intakeKcal, summary.tdee, summary.balance, summary.status == DayStatus.INVALID)
    if (summary.status == DayStatus.INVALID) {
        HintCard(invalidText(summary.intakeKcal, summary.minIntake), Modifier.fillMaxWidth())
    }

    SectionHeader(stringResource(R.string.daycheck_meals), state.mealsKcal)
    if (state.meals.isEmpty()) {
        Text(stringResource(R.string.daycheck_none), style = MaterialTheme.typography.bodyMedium)
    }
    state.meals.forEach {
        EntryRow(it.name, formatKcal(it.kcal), Modifier.clickable { onOpenIntake(state.date) })
    }
    OutlinedButton(onClick = { onOpenIntake(state.date) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.daycheck_add_meal))
    }

    SectionHeader(stringResource(R.string.daycheck_activities), state.activitiesKcal)
    if (state.activities.isEmpty()) {
        Text(stringResource(R.string.daycheck_none), style = MaterialTheme.typography.bodyMedium)
    }
    state.activities.forEach {
        EntryRow(it.name, stringResource(R.string.daycheck_minutes, it.durationMin), Modifier.clickable { onOpenActivity(state.date) })
    }
    OutlinedButton(onClick = { onOpenActivity(state.date) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.daycheck_add_activity))
    }

    drinksSection(state.date)

    val statusRes = when {
        summary.status == DayStatus.INVALID -> R.string.daycheck_status_invalid
        summary.status == DayStatus.CLOSED -> R.string.daycheck_status_closed
        state.isToday -> R.string.daycheck_status_today
        else -> R.string.daycheck_status_open_past
    }
    Text(stringResource(statusRes), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun invalidText(intake: Int, minIntake: Int) =
    stringResource(R.string.daycheck_invalid_hint, formatKcal(intake), formatKcal(minIntake))

/** Kopf: Ring mit Bilanz und daneben Zufuhr und Verbrauch; unter 360 dp stehen die Zahlen unter dem Ring. */
@Composable
private fun DayCheckHeader(intake: Int, tdee: Int, balance: Int, invalid: Boolean) {
    val colors = LocalStatusColors.current
    val color = when (balanceTone(balance, invalid)) {
        BalanceTone.DEFICIT -> colors.deficit
        BalanceTone.SURPLUS -> colors.surplus
        BalanceTone.MUTED -> colors.muted
        BalanceTone.NEUTRAL -> MaterialTheme.colorScheme.onSurface
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val ring = Modifier.size(160.dp)
        val numbers: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HeaderValue(stringResource(R.string.daycheck_intake_label), formatKcal(intake))
                HeaderValue(stringResource(R.string.daycheck_tdee_label), formatKcal(tdee))
            }
        }
        if (maxWidth < 360.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BalanceRing(intake, tdee, balance, color, ring)
                numbers(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                BalanceRing(intake, tdee, balance, color, ring)
                numbers(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeaderValue(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun EntryRow(title: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
