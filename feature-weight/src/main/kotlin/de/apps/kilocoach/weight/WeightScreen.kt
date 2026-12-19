// Diese Datei zeigt den Gewicht-Tab: Trendgewicht als Hauptzahl mit kg/Woche darunter, Knopf „Gewicht erfassen“ und die Liste der Messungen
// (neueste oben) mit Stift- und Papierkorb-Symbol; unter dem Diagramm steht die ForecastCard. Alle Werte kommen fertig aus WeightViewModel; hier wird nur formatiert und angezeigt.
// Nach dem Löschen erscheint eine Snackbar mit „Rückgängig“ (wie bei den Gerichten, feature-intake). Erreichbar über WeightGraph.
package de.apps.kilocoach.weight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun WeightScreen(viewModel: WeightViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val deletedText = stringResource(R.string.weight_deleted)
    val undoText = stringResource(R.string.weight_undo)
    LaunchedEffect(state.deleted) {
        if (state.deleted == null) return@LaunchedEffect
        val result = snackbarHost.showSnackbar(deletedText, undoText, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) viewModel.onUndoDelete() else viewModel.onDeletedDismissed()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.weight_title), style = MaterialTheme.typography.headlineMedium)
                    Text(stringResource(R.string.weight_trend, formatKg(state.trendKg)), style = MaterialTheme.typography.displaySmall)
                    Text(formatWeeklyChange(state.weeklyChangeKg), style = MaterialTheme.typography.titleMedium)
                    WeightChartSection(state.chart, viewModel::onRangeSelected)
                    ForecastCard(state.forecast)
                    Button(onClick = viewModel::onNewClick, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.weight_new))
                    }
                    HorizontalDivider()
                    if (state.loaded && state.rows.isEmpty()) Text(stringResource(R.string.weight_empty))
                }
            }
            items(state.rows, key = { it.id }) { row ->
                val date = formatDate(row.date)
                ListItem(
                    headlineContent = { Text(date) },
                    supportingContent = if (row.isGarmin) ({ Text("Garmin Connect") }) else null,
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(formatKg(row.kg), style = MaterialTheme.typography.titleMedium)
                            if (!row.isGarmin) IconButton(onClick = { viewModel.onEditClick(row) }) {
                                Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.weight_edit_cd, date))
                            }
                            if (row.canDelete) {
                                IconButton(onClick = { viewModel.onDeleteRequest(row) }) {
                                    Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.weight_delete_cd, date))
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    state.edit?.let { edit ->
        WeightEditDialog(
            state = edit,
            onDateChange = viewModel::onDateChange,
            onKgChange = viewModel::onKgChange,
            onSave = viewModel::onSave,
            onDismiss = viewModel::onEditDismiss,
        )
    }
    state.confirmDelete?.let { row ->
        AlertDialog(
            onDismissRequest = viewModel::onDeleteCancel,
            title = { Text(stringResource(R.string.weight_delete_title)) },
            text = { Text(stringResource(R.string.weight_delete_text, formatKg(row.kg), formatDate(row.date))) },
            confirmButton = {
                TextButton(onClick = viewModel::onDeleteConfirm) {
                    Text(stringResource(R.string.weight_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = viewModel::onDeleteCancel) { Text(stringResource(R.string.weight_cancel)) } },
        )
    }
}
