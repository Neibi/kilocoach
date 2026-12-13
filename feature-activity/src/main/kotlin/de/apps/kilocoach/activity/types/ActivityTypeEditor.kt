// Diese Datei enthält den Dialog zum Anlegen und Bearbeiten eines Aktivitätstyps: Name, MET und ein Erklärtext (D-113).
// Zustand und Aktionen kommen aus ActivityTypeViewModel (TypeEditState), eingebunden in ActivityTypeScreen. „Löschen“ ist nur bei bestehenden Typen sichtbar;
// verwenden noch Einträge den Typ, zeigt der Dialog stattdessen den Hinweistext.
package de.apps.kilocoach.activity.types

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.activity.NumberInput
import de.apps.kilocoach.activity.R
import de.apps.kilocoach.activity.activityErrorText
import de.apps.kilocoach.domain.activity.ActivityField

@Composable
internal fun ActivityTypeEditor(
    state: TypeEditState,
    onNameChange: (String) -> Unit,
    onMetChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (state.type == null) R.string.activity_type_new_title else R.string.activity_type_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.activity_type_name_label)) },
                    singleLine = true,
                    isError = ActivityField.NAME in state.errors,
                    supportingText = activityErrorText(ActivityField.NAME, state.errors[ActivityField.NAME])?.let { { Text(it) } },
                )
                Text(stringResource(R.string.activity_type_met_explanation), style = MaterialTheme.typography.bodyMedium)
                NumberInput(
                    state.metText, onMetChange, stringResource(R.string.activity_type_met_label),
                    ActivityField.MET, state.errors[ActivityField.MET], decimal = true,
                )
                if (state.deleteBlocked) {
                    Text(stringResource(R.string.activity_type_delete_blocked), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.activity_dialog_save)) } },
        dismissButton = {
            Column {
                if (state.type != null) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.activity_dialog_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.activity_dialog_cancel)) }
            }
        },
    )
}
