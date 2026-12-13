// Diese Datei enthält den Dialog zum Erfassen und Bearbeiten eines Aktivitäts-Eintrags (Minuten) mit Live-Vorschau der kcal
// und die Auswahl des Typs. Zustand und Aktionen kommen aus ActivityViewModel (EntryDialogState), eingebunden in ActivityScreen.
// Bei gesperrtem Typ (Typ ohne MET) erscheint ein Hinweis mit Knopf zum Typ-Editor statt der Eingabe.
package de.apps.kilocoach.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.activity.ActivityField
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.ui.format.formatKcal

@Composable
internal fun TypePickerDialog(types: List<ActivityType>, onPick: (ActivityType) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.activity_pick_type)) },
        text = {
            Column {
                types.forEach { type ->
                    ListItem(headlineContent = { Text(type.name) }, modifier = Modifier.clickable { onPick(type) })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.activity_dialog_cancel)) } },
    )
}

@Composable
internal fun EntryDialog(
    state: ActivityUiState,
    onDurationChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onEditType: (String) -> Unit,
) {
    val dialog = state.dialog ?: return
    val type = dialog.type
    val isEdit = dialog.entry != null
    val name = type?.name ?: stringResource(R.string.activity_unknown_type)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) stringResource(R.string.activity_dialog_edit_title, name) else name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.dialogBlocked && type != null) {
                    Text(stringResource(R.string.activity_blocked_hint))
                    TextButton(onClick = { onEditType(type.id) }) { Text(stringResource(R.string.activity_blocked_edit)) }
                } else {
                    NumberInput(
                        dialog.durationText, onDurationChange, stringResource(R.string.activity_duration_label),
                        ActivityField.DURATION, dialog.errors[ActivityField.DURATION], decimal = false,
                    )
                    state.previewKcal?.let {
                        Text(stringResource(R.string.activity_preview_kcal, formatKcal(it)), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !state.dialogBlocked) {
                Text(stringResource(if (isEdit) R.string.activity_dialog_save else R.string.activity_dialog_add))
            }
        },
        dismissButton = {
            Column {
                if (isEdit) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.activity_dialog_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.activity_dialog_cancel)) }
            }
        },
    )
}
