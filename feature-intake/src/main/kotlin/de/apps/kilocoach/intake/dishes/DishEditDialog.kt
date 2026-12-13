// Diese Datei enthält den Dialog zum Anlegen und Bearbeiten eines Gerichts (Name, kcal, Speichern, Löschen mit Bestätigung, „Mit Zutaten“ für die Gericht-Seite, 36b).
// Nebenaktionen stehen wie im EntryEditDialog (D-93) in einer Zeile unter den Feldern; er nutzt die gemeinsamen EntryFields, Zustand und Aktionen kommen aus DishListViewModel (DishEditState), eingebunden in IntakeScreen.
package de.apps.kilocoach.intake.dishes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.apps.kilocoach.intake.EntryFields
import de.apps.kilocoach.intake.R

@Composable
fun DishEditDialog(
    state: DishEditState,
    onNameChange: (String) -> Unit,
    onKcalChange: (String) -> Unit,
    onSave: () -> Unit,
    onDeleteRequest: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onDeleteCancel: () -> Unit,
    onEditWithComponents: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (state.confirmDelete) {
        AlertDialog(
            onDismissRequest = onDeleteCancel,
            title = { Text(stringResource(R.string.intake_dish_delete_title)) },
            text = { Text(stringResource(R.string.intake_dish_delete_text, state.name)) },
            confirmButton = {
                TextButton(onClick = onDeleteConfirm) {
                    Text(stringResource(R.string.intake_edit_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = onDeleteCancel) { Text(stringResource(R.string.intake_edit_cancel)) } },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (state.dish == null) R.string.intake_dish_new_title else R.string.intake_dish_edit_title)) },
        text = {
            Column {
                EntryFields(state.name, state.kcalText, state.errors, onNameChange, onKcalChange, onDone = onSave)
                // Nebenaktionen wie im EntryEditDialog (D-93): Löschen links (nur bestehendes Gericht), Zutaten rechts.
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (state.dish != null) {
                        TextButton(onClick = onDeleteRequest) {
                            Text(stringResource(R.string.intake_edit_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onEditWithComponents) { Text(stringResource(R.string.intake_dish_with_components)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.intake_edit_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.intake_edit_cancel)) } },
    )
}
