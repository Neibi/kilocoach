// Diese Datei enthält den Getränke-Abschnitt des Tagescheck [I7] (D-78, D-101): Überschrift mit kcal-Summe (SectionHeader aus core-ui), darunter je Getränk des Tages
// eine DrinkCard, bei leerem Tag "Keine Einträge", und der Knopf "Getränk ergänzen". Zustand kommt aus DrinksViewModel.
// :app (KilocoachNavHost) hängt die Sektion in den Slot drinksSection des Dashboards und liefert onAddDrink (öffnet den Reiter Getränke im Mahlzeiten-Tab).
package de.apps.kilocoach.intake.drinks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.IntakeDependencies
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.ui.components.SectionHeader

/** Getränke für [date]; [onAddDrink] öffnet den Reiter Getränke der Erfassung für diesen Tag. */
@Composable
fun DrinksSection(deps: IntakeDependencies, date: LogicalDate, onAddDrink: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: DrinksViewModel = viewModel(key = "drinks-$date", factory = DrinksViewModel.factory(deps, date))
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(stringResource(R.string.drinks_title), state.sumKcal)
        if (state.rows.isEmpty()) {
            Text(stringResource(R.string.drinks_none), style = MaterialTheme.typography.bodyMedium)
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
        OutlinedButton(onClick = onAddDrink, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.drinks_add_more)) }
    }
}
