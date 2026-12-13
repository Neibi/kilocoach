// Diese Datei enthält die Getränkeverwaltung (D-78): Liste der Getränketypen mit kcal/l und Schnellmengen, "Neues Getränk" und den Dialog zum Anlegen, Bearbeiten und Löschen.
// Zustand und Aktionen kommen aus DrinkTypeListViewModel; erreichbar über DrinkTypesRoute (IntakeGraph.kt) über den Knopf "Getränke verwalten" im Reiter Getränke. Der Stern in der Zeile und der Schalter "Favorit" im Dialog setzen das Favoriten-Flag (D-110).
// Im Dialog öffnet „Aus Katalog suchen“ das DrinkCatalogSheet (D-106). Der Aufbau folgt der Gerichteliste (dishes/DishList.kt, DishEditDialog.kt).
package de.apps.kilocoach.intake.drinks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.domain.intake.DrinkAmounts
import de.apps.kilocoach.domain.intake.DrinkKcal
import de.apps.kilocoach.domain.intake.IntakeError
import de.apps.kilocoach.domain.intake.IntakeLimits
import de.apps.kilocoach.domain.model.DrinkType
import de.apps.kilocoach.intake.R

@Composable
fun DrinkTypeListScreen(viewModel: DrinkTypeListViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.drink_types_title), style = MaterialTheme.typography.titleLarge)
        Button(onClick = viewModel::onNew, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.drink_types_new)) }
        if (state.types.isEmpty()) Text(stringResource(R.string.drink_types_empty))
        LazyColumn {
            items(state.types, key = { it.id }) { type -> DrinkTypeItem(type, onClick = { viewModel.onEdit(type) }, onToggleFavorite = { viewModel.onToggleFavorite(type) }) }
        }
    }
    state.edit?.let { edit ->
        DrinkTypeEditDialog(
            edit, viewModel::onNameChange, viewModel::onKcalChange, viewModel::onToggleAmount, viewModel::onFavoriteChange, viewModel::onSave,
            viewModel::onDeleteRequest, viewModel::onDeleteConfirm, viewModel::onDeleteCancel, viewModel::onDismiss, viewModel::onOpenCatalog,
        )
        edit.catalog?.let { DrinkCatalogSheet(it, viewModel::onCatalogQuery, viewModel::onCatalogPick, viewModel::onCatalogDismiss) }
    }
}

@Composable
private fun DrinkTypeItem(type: DrinkType, onClick: () -> Unit, onToggleFavorite: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(type.name) },
        supportingContent = {
            Text(stringResource(R.string.drink_types_summary, type.kcalPerLiter, type.amountsMl.joinToString(" / ") { DrinkAmounts.formatMl(it) }))
        },
        trailingContent = {
            Row {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        painterResource(if (type.favorite) R.drawable.ic_star else R.drawable.ic_star_outline),
                        contentDescription = stringResource(if (type.favorite) R.string.drink_types_favorite_on_cd else R.string.drink_types_favorite_off_cd, type.name),
                    )
                }
                IconButton(onClick = onClick) {
                    Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.intake_dish_edit_cd, type.name))
                }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DrinkTypeEditDialog(
    state: DrinkTypeEditState,
    onNameChange: (String) -> Unit,
    onKcalChange: (String) -> Unit,
    onToggleAmount: (Int) -> Unit,
    onFavoriteChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDeleteRequest: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onDeleteCancel: () -> Unit,
    onDismiss: () -> Unit,
    onOpenCatalog: () -> Unit,
) {
    if (state.confirmDelete) {
        AlertDialog(
            onDismissRequest = onDeleteCancel,
            title = { Text(stringResource(R.string.drink_types_delete_title)) },
            text = { Text(stringResource(R.string.drink_types_delete_text, state.name)) },
            confirmButton = {
                TextButton(onClick = onDeleteConfirm) { Text(stringResource(R.string.intake_edit_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = onDeleteCancel) { Text(stringResource(R.string.intake_edit_cancel)) } },
        )
        return
    }
    val v = state.validation
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (state.type == null) R.string.drink_types_new_title else R.string.drink_types_edit_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpenCatalog, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.drink_types_catalog_button)) }
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.intake_name_label)) },
                    singleLine = true,
                    isError = v?.nameError != null,
                    supportingText = v?.nameError?.let { { Text(nameErrorText(it)) } },
                )
                OutlinedTextField(
                    value = state.kcalText,
                    onValueChange = onKcalChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.drink_types_kcal_label)) },
                    singleLine = true,
                    isError = v?.kcalError != null,
                    supportingText = v?.kcalError?.let { { Text(stringResource(R.string.drink_types_kcal_error, DrinkKcal.MIN_KCAL_PER_LITER, DrinkKcal.MAX_KCAL_PER_LITER)) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Text(stringResource(R.string.drink_types_amounts_label), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DrinkAmounts.ALLOWED_ML.forEach { ml ->
                        FilterChip(
                            selected = ml in state.amountsMl,
                            onClick = { onToggleAmount(ml) },
                            label = { Text(stringResource(R.string.drinks_amount_chip, DrinkAmounts.formatMl(ml))) },
                        )
                    }
                }
                if (v?.amountsInvalid == true) {
                    Text(stringResource(R.string.drink_types_amounts_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.drink_types_favorite), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = state.favorite, onCheckedChange = onFavoriteChange)
                }
                Text(stringResource(R.string.drink_types_hint), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.intake_edit_save)) } },
        dismissButton = {
            Column {
                if (state.type != null) {
                    TextButton(onClick = onDeleteRequest) { Text(stringResource(R.string.intake_edit_delete), color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.intake_edit_cancel)) }
            }
        },
    )
}

@Composable
private fun nameErrorText(error: IntakeError): String = when (error) {
    IntakeError.REQUIRED -> stringResource(R.string.intake_error_name_required)
    IntakeError.TOO_LONG -> stringResource(R.string.intake_error_name_too_long, IntakeLimits.MAX_NAME_LENGTH)
    else -> stringResource(R.string.drink_types_duplicate)
}
