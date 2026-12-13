// Diese Datei zeigt das Sheet „Lebensmittel wählen“ der Bearbeiten-Seite: Suchfeld, Trefferliste (Name, kcal/100 g) und das Feld „Eigener Wert kcal/100 g“ mit „Übernehmen“.
// Titel, Suchfeld und Gramm-Feld bleiben oben stehen, die Trefferliste (LazyColumn, bis 200 Treffer, D-106) scrollt für sich und „Eigener Wert“ bleibt darunter sichtbar. Suchfeld und Trefferliste liegen als FoodSearchField/FoodResultList getrennt, damit das Getränke-Sheet (drinks/DrinkCatalogSheet.kt, D-106) sie ohne Gramm- und Eigenwert-Feld nutzt.
// Im Hinzufügen-Modus steht unter der Suche das Gramm-Feld mit „Hinzufügen“ und Live-Hinweis „= N kcal“; eine Wahl ohne Gramm wird markiert und beim Bestätigen (Done oder Button) hinzugefügt. Zustand und Suche (300 ms Entprellung) liegen im PhotoViewModel (FoodSheetState), damit das Sheet die Rotation übersteht; ComponentEditScreen öffnet es.
package de.apps.kilocoach.intake.photo.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.remember
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import de.apps.kilocoach.domain.meal.KcalSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.food.FoodCatalog
import de.apps.kilocoach.domain.food.FoodItem
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.intake.photo.FoodSheetState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FoodSearchSheet(
    state: FoodSheetState,
    onQuery: (String) -> Unit,
    onGrams: (String) -> Unit,
    onKcal: (String) -> Unit,
    onPick: (FoodItem) -> Unit,
    onApplyOwn: () -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(if (state.adding) R.string.intake_food_sheet_title_add else R.string.intake_food_sheet_title_change),
                style = MaterialTheme.typography.titleMedium,
            )
            FoodSearchField(state.query, onQuery)
            if (state.adding) AmountRow(state, onGrams, onAdd)
            FoodResultList(
                results = state.results,
                query = state.query,
                selectedCode = state.chosen?.takeIf { it.source == KcalSource.BLS }?.blsCode,
                onPick = onPick,
                modifier = Modifier.weight(1f, fill = false),
            )
            HorizontalDivider()
            OutlinedTextField(
                value = state.kcalText,
                onValueChange = onKcal,
                label = { Text(stringResource(R.string.intake_food_own_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = onApplyOwn, enabled = state.canApplyOwn, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.intake_food_own_apply))
            }
        }
    }
}

/** Gramm-Feld (Fokus springt hierher, sobald eine Wahl ohne Gramm vorliegt; Done = Hinzufügen) mit „Gewählt“, Live-Hinweis und „Hinzufügen“. */
@Composable
private fun AmountRow(state: FoodSheetState, onGrams: (String) -> Unit, onAdd: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(state.chosen) { if (state.chosen != null) focus.requestFocus() }
    OutlinedTextField(
        value = state.gramsText,
        onValueChange = onGrams,
        label = { Text(stringResource(R.string.intake_food_grams_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onAdd() }),
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
    )
    state.chosen?.let { c ->
        Text(stringResource(R.string.intake_food_chosen, c.name), style = MaterialTheme.typography.titleSmall)
        state.kcalHint?.let { Text(stringResource(R.string.intake_food_amount_kcal_hint, it), style = MaterialTheme.typography.bodyMedium) }
        Button(onClick = onAdd, enabled = state.canAdd, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_food_add)) }
    }
}

/** Suchfeld „Suche im BLS“; gemeinsam genutzt vom Foto-Sheet und vom Getränke-Sheet (D-106). */
@Composable
internal fun FoodSearchField(query: String, onQuery: (String) -> Unit, label: String = stringResource(R.string.intake_food_search_label)) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Trefferliste (Name, kcal/100 g, Tippen wählt) als eigene Scrollfläche mit Hinweis „Keine Treffer“ bei nicht leerer Suche; [selectedCode] wird fett gesetzt.
 * Bei genau [FoodCatalog.SEARCH_LIMIT] Treffern steht am Ende der Hinweis „Weitere Treffer – Suchbegriff verfeinern“ (D-106). Der Aufrufer gibt die Höhe vor, z. B. `Modifier.weight(1f, fill = false)`.
 */
@Composable
internal fun FoodResultList(results: List<FoodItem>, query: String, selectedCode: String?, onPick: (FoodItem) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        if (results.isEmpty() && query.isNotBlank()) {
            item {
                Text(stringResource(R.string.intake_food_search_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(results, key = { it.blsCode }) { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().clickable { onPick(item) }.padding(vertical = 8.dp),
            ) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selectedCode == item.blsCode) FontWeight.Bold else null,
                    modifier = Modifier.weight(1f),
                )
                Text(stringResource(R.string.intake_food_result_kcal, formatKcal(item.kcalPer100g)), style = MaterialTheme.typography.bodySmall)
            }
        }
        if (results.size >= FoodCatalog.SEARCH_LIMIT) {
            item {
                Text(
                    stringResource(R.string.intake_food_search_more),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
    }
}
