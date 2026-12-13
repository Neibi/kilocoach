// Diese Datei ist die Bearbeiten-Seite für Bestandteile (Aufgabe 26a, D-58): Kopf mit Gesamtgewicht (mit Schloss, D-102) und kcal, scrollbare Liste der Bestandteile (ComponentRow),
// „Bestandteil hinzufügen“, „Zurücksetzen“ mit Snackbar „Rückgängig“ und das Sheet FoodSearchSheet. Alle Werte und Regeln kommen aus PhotoViewModel (state, edit) und MealComposition; der Screen rechnet nichts.
// IntakeGraph hängt ihn an ComponentEditRoute; „Fertig“ und Zurück rufen onBack und kehren zum Vorschlag (PhotoEntryScreen) zurück.
package de.apps.kilocoach.intake.photo.edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.intake.photo.PhotoState
import de.apps.kilocoach.intake.photo.PhotoViewModel

@Composable
fun ComponentEditScreen(viewModel: PhotoViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val edit by viewModel.edit.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    val suggestion = state as? PhotoState.Suggestion
    val composition = suggestion?.composition

    fun leave() {
        focus.clearFocus()
        viewModel.onUndoDismissed()
        onBack()
    }
    BackHandler { leave() }

    val resetText = stringResource(R.string.intake_edit_reset_done)
    val undoText = stringResource(R.string.intake_edit_undo)
    LaunchedEffect(edit.undo) {
        if (edit.undo != null) {
            val result = snackbar.showSnackbar(resetText, undoText, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) viewModel.onUndoReset() else viewModel.onUndoDismissed()
        }
    }

    if (composition == null || !composition.editable) {
        // Kein Vorschlag mit Bestandteilen (z. B. nach Prozessende): zurück zum Vorschlag bzw. zur Aufnahme.
        LaunchedEffect(Unit) { onBack() }
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Button(onClick = ::leave, modifier = Modifier.fillMaxWidth().padding(16.dp)) { Text(stringResource(R.string.intake_edit_done)) }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 16.dp)) {
                    Text(stringResource(R.string.intake_edit_components_title), style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CommitNumberField(
                            value = composition.totalGrams,
                            onCommit = viewModel::onTotalGrams,
                            label = stringResource(R.string.intake_edit_total_label),
                            enabled = composition.totalEditable,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = viewModel::onToggleTotalLock) {
                            Icon(
                                painterResource(if (composition.totalOpen) R.drawable.ic_lock_open else R.drawable.ic_lock),
                                contentDescription = stringResource(
                                    if (composition.totalOpen) R.string.intake_edit_total_open_cd else R.string.intake_edit_total_closed_cd,
                                ),
                            )
                        }
                    }
                    Text(
                        stringResource(if (composition.totalOpen) R.string.intake_edit_total_open_hint else R.string.intake_edit_total_closed_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(stringResource(R.string.intake_edit_total_kcal, composition.kcal()), style = MaterialTheme.typography.headlineSmall)
                    if (!composition.totalEditable) {
                        Text(
                            stringResource(R.string.intake_edit_all_locked_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider()
                }
            }
            items(composition.components, key = { it.id }) { c ->
                ComponentRow(
                    component = c,
                    hint = edit.clamped[c.id],
                    canDelete = composition.components.size > 1,
                    onGrams = { viewModel.onComponentGrams(c.id, it) },
                    onToggleLock = { viewModel.onToggleLock(c.id) },
                    onDelete = { viewModel.onRemoveComponent(c.id) },
                    onChangeFood = { viewModel.onOpenFoodSheet(c.id) },
                )
                HorizontalDivider()
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 12.dp)) {
                    OutlinedButton(onClick = { viewModel.onOpenFoodSheet(null) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.intake_edit_add))
                    }
                    OutlinedButton(onClick = viewModel::onReset, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.intake_edit_reset))
                    }
                }
            }
        }
    }

    edit.sheet?.let { sheet ->
        FoodSearchSheet(
            state = sheet,
            onQuery = viewModel::onSheetQuery,
            onGrams = viewModel::onSheetGrams,
            onKcal = viewModel::onSheetKcal,
            onPick = viewModel::onPickFood,
            onApplyOwn = viewModel::onApplyOwnValue,
            onAdd = viewModel::onSheetAdd,
            onDismiss = viewModel::onSheetDismiss,
        )
    }
}
