// Diese Datei zeigt das Sheet „Gericht hinzufügen“ im Modus „Liste“ (D-113): Titel, Suchfeld und alphabetische Liste der Nicht-Favoriten mit Herkunftssymbol, Name, kcal und Stern.
// Die Gerichte und der Suchtext kommen aus DishListViewModel (über DishList); ein Tipp auf die Zeile ruft onPick (Eintrag für den Tag) auf und schließt das Sheet, der Stern macht das Gericht zum Favoriten.
// Aufbau und Suchfeld (FoodSearchField) wie DrinkPickSheet.
package de.apps.kilocoach.intake.dishes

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.intake.OriginIcon
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.intake.photo.edit.FoodSearchField
import de.apps.kilocoach.intake.toOriginIcon
import de.apps.kilocoach.ui.components.KcalText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DishPickSheet(
    dishes: List<Dish>,
    search: String,
    onSearchChange: (String) -> Unit,
    onPick: (Dish) -> Unit,
    onToggleFavorite: (Dish) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().imePadding().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.intake_dish_pick), style = MaterialTheme.typography.titleMedium)
            FoodSearchField(search, onSearchChange, stringResource(R.string.intake_dish_pick_search))
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(dishes, key = { it.id }) { dish ->
                    ListItem(
                        modifier = Modifier.clickable {
                            onPick(dish)
                            onDismiss()
                        },
                        leadingContent = { OriginIcon(dish.origin.toOriginIcon()) },
                        headlineContent = { Text(dish.name) },
                        supportingContent = { KcalText(dish.kcal) },
                        trailingContent = { DishStarButton(dish, onToggleFavorite) },
                    )
                }
            }
        }
    }
}
