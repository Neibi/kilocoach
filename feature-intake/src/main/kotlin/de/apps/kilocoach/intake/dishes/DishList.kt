// Diese Datei zeigt die Gerichteliste im Modus „Liste“: Knöpfe „Neues Gericht“ und „Gericht hinzufügen“ (DishPickSheet), darunter die Favoriten mit Stern und Stift-Symbol zum Bearbeiten.
// Zustand und Aktionen kommen aus DishListViewModel; IntakeScreen bindet sie ein und gibt den gewählten Tag mit (D-113). Vor dem Namen steht das Herkunftssymbol (D-113: Kamera, Barcode oder Zettel). Tippen auf das Gericht fügt es hinzu; Gerichte mit Bestandteilen tragen die Zeile „mit Bestandteilen“ (36b).
package de.apps.kilocoach.intake.dishes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.intake.OriginIcon
import de.apps.kilocoach.intake.toOriginIcon
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.ui.components.KcalText

@Composable
fun DishList(
    favorites: List<Dish>,
    others: List<Dish>,
    search: String,
    onSearchChange: (String) -> Unit,
    onDishClick: (Dish) -> Unit,
    onToggleFavorite: (Dish) -> Unit,
    onEdit: (Dish) -> Unit,
    onNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPick by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        Button(onClick = onNew, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_dish_new)) }
        OutlinedButton(onClick = { showPick = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_dish_pick)) }
        if (favorites.isEmpty()) Text(stringResource(R.string.intake_dish_empty))
        LazyColumn {
            items(favorites, key = { it.id }) { dish ->
                ListItem(
                    modifier = Modifier.clickable { onDishClick(dish) },
                    leadingContent = { OriginIcon(dish.origin.toOriginIcon()) },
                    headlineContent = { Text(dish.name) },
                    supportingContent = {
                        Column {
                            KcalText(dish.kcal)
                            if (dish.composition != null) Text(stringResource(R.string.intake_dish_has_components))
                        }
                    },
                    trailingContent = {
                        Row {
                            DishStarButton(dish, onToggleFavorite)
                            IconButton(onClick = { onEdit(dish) }) {
                                Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.intake_dish_edit_cd, dish.name))
                            }
                        }
                    },
                )
            }
        }
    }
    if (showPick) {
        DishPickSheet(
            dishes = others,
            search = search,
            onSearchChange = onSearchChange,
            onPick = onDishClick,
            onToggleFavorite = onToggleFavorite,
            onDismiss = {
                showPick = false
                onSearchChange("")
            },
        )
    }
}

/** Stern einer Gerichtezeile: gefüllt = Favorit; ein Tipp schaltet um. */
@Composable
internal fun DishStarButton(dish: Dish, onToggleFavorite: (Dish) -> Unit) {
    IconButton(onClick = { onToggleFavorite(dish) }) {
        Icon(
            painterResource(if (dish.favorite) R.drawable.ic_star else R.drawable.ic_star_outline),
            contentDescription = stringResource(if (dish.favorite) R.string.intake_dish_favorite_on_cd else R.string.intake_dish_favorite_off_cd, dish.name),
        )
    }
}
