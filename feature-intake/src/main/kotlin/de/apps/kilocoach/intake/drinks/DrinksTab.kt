// Diese Datei zeigt den Reiter "Getränke" der Erfassung (D-101): die Getränke des gewählten Tages, die Favoriten und die per "Getränk hinzufügen" gewählten als DrinkCard (auch mit 0 l), die Tagessumme, "Getränk hinzufügen" (DrinkPickSheet) und "Getränke verwalten" (D-110).
// Der Tag kommt aus der Datumsleiste in IntakeScreen, der Zustand aus DrinksViewModel (showFavorites, Schlüssel "drinks-$date", wechselt mit dem Tag); onOpenTypes führt über IntakeGraph zur DrinkTypesRoute.
package de.apps.kilocoach.intake.drinks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.IntakeDependencies
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.ui.format.formatKcal

@Composable
fun DrinksTab(deps: IntakeDependencies, date: LogicalDate, onOpenTypes: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: DrinksViewModel = viewModel(key = "drinks-$date", factory = DrinksViewModel.factory(deps, date, showFavorites = true))
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showPick by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.drinks_sum, formatKcal(state.sumKcal)), style = MaterialTheme.typography.titleMedium)
        if (state.rows.isEmpty()) {
            val none = if (state.addable.isEmpty()) R.string.drinks_no_types else R.string.drinks_no_favorites
            Text(stringResource(none), style = MaterialTheme.typography.bodyMedium)
        }
        state.rows.forEach { row ->
            DrinkCard(
                row,
                onAmount = { viewModel.onAmount(row.typeId, it) },
                onReset = { viewModel.onReset(row.typeId) },
                onUndo = { viewModel.onUndo(row.typeId) },
                onDelete = { viewModel.onDelete(row.typeId) },
            )
        }
        Button(onClick = { showPick = true }, enabled = state.addable.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.drinks_add))
        }
        OutlinedButton(onClick = onOpenTypes, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.drinks_manage)) }
    }
    if (showPick) DrinkPickSheet(state.addable, onPick = viewModel::onAddType, onDismiss = { showPick = false })
}
