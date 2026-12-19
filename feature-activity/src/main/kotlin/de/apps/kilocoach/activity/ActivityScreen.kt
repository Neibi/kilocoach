// Diese Datei zeigt die Aktivitäten eines Tages: gemeinsame Datumsleiste (core-ui DayNavigator) mit Datumsauswahl, Schaltfläche „Tagescheck“ rechts in der Datumszeile, Knöpfe „Aktivität hinzufügen“ und „Typen verwalten“, die Tagesliste
// (Typ, Dauer, km bei Rad, kcal, Quelle) und die Summe. Schritte-Einträge aus Health Connect heißen „Gehen (Schritte)“, zeigen „8.234 Schritte · Health Connect“ statt der Minuten, zeigen den Hinweis „möglicherweise doppelt“ und haben den Schalter „Zählt mit“. Alle Werte kommen fertig aus ActivityViewModel; tippen auf einen Eintrag öffnet EntryDialog,
// nach dem Löschen erscheint eine Snackbar mit „Rückgängig“. Erreichbar über „Mehr“ und das Dashboard (ActivityGraph).
package de.apps.kilocoach.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.activity.GarminImportPlan
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.ui.components.DayNavigator
import de.apps.kilocoach.ui.components.DayPickerDialog
import de.apps.kilocoach.ui.format.formatKcal
import java.util.Locale

/** [onOpenTypes] öffnet die Typenverwaltung, [onEditType] direkt den Editor eines Typs (z. B. Hallensport ohne kcal pro Stunde), [onOpenDayCheck] den Tagescheck des gewählten Tages. */
@Composable
fun ActivityScreen(
    viewModel: ActivityViewModel,
    onOpenTypes: () -> Unit,
    onEditType: (String) -> Unit,
    onOpenDayCheck: (LogicalDate) -> Unit = {},
    garminPanel: @Composable (LogicalDate) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    var showPicker by remember { mutableStateOf(false) }

    val deletedText = stringResource(R.string.activity_deleted)
    val undoText = stringResource(R.string.activity_undo)
    LaunchedEffect(state.deleted) {
        if (state.deleted == null) return@LaunchedEffect
        val result = snackbarHost.showSnackbar(deletedText, undoText, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) viewModel.onUndoDelete() else viewModel.onDeletedDismissed()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val date = state.date ?: return@Column
            Text(stringResource(R.string.activity_title), style = MaterialTheme.typography.headlineSmall)
            DayNavigator(
                date = date.value,
                isToday = state.isToday,
                canGoBack = state.canGoBack,
                canGoForward = state.canGoForward,
                onPrevious = viewModel::onPreviousDay,
                onNext = viewModel::onNextDay,
                onPick = { showPicker = true },
                trailing = { OutlinedButton(onClick = { onOpenDayCheck(date) }) { Text(stringResource(R.string.activity_open_daycheck)) } },
            )
            Button(onClick = viewModel::onAddClick, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.activity_add)) }
            OutlinedButton(onClick = onOpenTypes, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.activity_manage_types)) }
            state.sumKcal?.let { Text(stringResource(R.string.activity_sum, formatKcal(it)), style = MaterialTheme.typography.titleMedium) }
            HorizontalDivider()
            if (state.rows.isEmpty()) Text(stringResource(R.string.activity_empty), style = MaterialTheme.typography.bodyMedium)
            LazyColumn(modifier = Modifier.weight(1f)) {
                item(key = "garmin-day-panel") { garminPanel(date) }
                items(state.rows, key = { it.entry.id }) { row -> ActivityRowItem(row, onClick = { viewModel.onEntryClick(row) }, onCountsChange = { viewModel.onCountsChange(row, it) }) }
            }
        }
    }

    if (state.showTypePicker) TypePickerDialog(state.types, onPick = viewModel::onTypePicked, onDismiss = viewModel::onPickerDismiss)
    EntryDialog(
        state = state,
        onDurationChange = viewModel::onDurationChange,
        onConfirm = viewModel::onDialogConfirm,
        onDelete = viewModel::onDialogDelete,
        onDismiss = viewModel::onDialogDismiss,
        onEditType = { viewModel.onDialogDismiss(); onEditType(it) },
    )
    val current = state.date
    if (showPicker && current != null) {
        DayPickerDialog(
            current = current.value,
            min = state.minDate?.value,
            max = state.maxDate?.value,
            onSelect = { viewModel.onDateSelected(LogicalDate(it)); showPicker = false },
            onDismiss = { showPicker = false },
        )
    }
}

@Composable
private fun ActivityRowItem(row: ActivityRow, onClick: () -> Unit, onCountsChange: (Boolean) -> Unit) {
    val entry = row.entry
    val isGarmin = GarminImportPlan.isTraining(entry)
    val details = buildList {
        val steps = entry.steps
        if (row.isSteps && steps != null) {
            add(LocalContext.current.resources.getQuantityString(R.plurals.activity_steps_count, steps, String.format(Locale.GERMANY, "%,d", steps)))
        } else {
            add(stringResource(R.string.activity_minutes, entry.durationMin))
        }
        entry.distanceKm?.let { add(stringResource(R.string.activity_km, inputText(it))) }
        add(
            stringResource(
                if (entry.source == ActivitySource.MANUAL) R.string.activity_source_manual else R.string.activity_source_health_connect,
            ),
        )
    }.joinToString(" · ")
    val typeName = row.typeName ?: stringResource(R.string.activity_unknown_type)
    val counts = stringResource(R.string.activity_counts)
    ListItem(
        modifier = if (row.isSteps || isGarmin) Modifier else Modifier.clickable(onClick = onClick),
        headlineContent = { Text(if (row.isSteps) stringResource(R.string.activity_steps_name, typeName) else typeName) },
        supportingContent = {
            Column {
                Text(details)
                if (isGarmin) Text(if (entry.garminActiveKcal != null) "Garmin-Aktivkalorien" else "MET-Schätzung (falls verfügbar)", style = MaterialTheme.typography.bodySmall)
                if (row.possiblyDouble) {
                    Text(
                        stringResource(R.string.activity_possibly_double),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        trailingContent = {
            if (row.isSteps || isGarmin) {
                Column(horizontalAlignment = Alignment.End) {
                    row.kcal?.let { Text(formatKcal(it)) }
                    Text(counts, style = MaterialTheme.typography.labelSmall)
                    Switch(checked = !row.entry.excluded, onCheckedChange = onCountsChange)
                }
            } else {
                row.kcal?.let { Text(formatKcal(it)) }
            }
        },
    )
}
