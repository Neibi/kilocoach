// Diese Datei zeigt das Sheet „Getränk hinzufügen“ im Reiter Getränke (D-110): Titel, Suchfeld und alphabetische Liste der übrigen Getränke mit Name und kcal/l.
// Die Suche ist ein einfacher Teiltext-Filter über den Namen ohne Groß-/Kleinschreibung; ein Tipp ruft onPick auf und schließt das Sheet. DrinksTab öffnet es mit DrinksUiState.addable.
// Das Suchfeld ist FoodSearchField aus photo/edit, wie im DrinkCatalogSheet.
package de.apps.kilocoach.intake.drinks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.model.DrinkType
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.intake.photo.edit.FoodSearchField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DrinkPickSheet(types: List<DrinkType>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = types.filter { it.name.contains(query.trim(), ignoreCase = true) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.drinks_pick_title), style = MaterialTheme.typography.titleMedium)
            FoodSearchField(query, { query = it }, stringResource(R.string.drinks_pick_search))
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(shown, key = { it.id }) { type ->
                    ListItem(
                        modifier = Modifier.clickable {
                            onPick(type.id)
                            onDismiss()
                        },
                        headlineContent = { Text(type.name) },
                        supportingContent = { Text(stringResource(R.string.drinks_pick_kcal, type.kcalPerLiter)) },
                    )
                }
            }
        }
    }
}
