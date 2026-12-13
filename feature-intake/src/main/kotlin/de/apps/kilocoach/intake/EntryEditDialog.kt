// Diese Datei enthält die gemeinsamen Eingabefelder (Name, kcal) samt Fehlertexten und den Dialog zum Bearbeiten eines Eintrags.
// Die Felder nutzen IntakeScreen (Hinzufügen), EntryEditDialog und DishEditDialog (Gerichte); Zustand und Aktionen kommen aus IntakeViewModel (EditState).
// Der Dialog bietet unten Abbrechen und Speichern, darüber „Löschen“ (danach Snackbar mit „Rückgängig“ im IntakeScreen) und „Zur Gerichteliste“ (D-93, Ergebnis als Zeile im Dialog). RepeatDialog („Noch einmal“, D-113) nutzt dieselben Felder für den Nachschlag.
package de.apps.kilocoach.intake

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.intake.IntakeError
import de.apps.kilocoach.domain.intake.IntakeField
import de.apps.kilocoach.domain.intake.IntakeLimits
import de.apps.kilocoach.intake.photo.DishAddResult

@Composable
internal fun errorText(field: IntakeField, error: IntakeError?): String? = when (error) {
    null -> null
    IntakeError.REQUIRED -> stringResource(if (field == IntakeField.NAME) R.string.intake_error_name_required else R.string.intake_error_kcal_required)
    IntakeError.TOO_LONG -> stringResource(R.string.intake_error_name_too_long, IntakeLimits.MAX_NAME_LENGTH)
    IntakeError.INVALID -> stringResource(R.string.intake_error_kcal_invalid)
    IntakeError.DUPLICATE -> stringResource(R.string.intake_error_dish_duplicate)
    IntakeError.OUT_OF_RANGE -> stringResource(R.string.intake_error_kcal_range, IntakeLimits.MIN_KCAL_PER_ENTRY, IntakeLimits.MAX_KCAL_PER_ENTRY)
}

/** Name- und kcal-Feld (Ganzzahl-Tastatur); [onDone] wird mit der Tastatur-Aktion „Fertig“ im kcal-Feld ausgelöst. */
@Composable
internal fun EntryFields(
    name: String,
    kcalText: String,
    errors: Map<IntakeField, IntakeError>,
    onNameChange: (String) -> Unit,
    onKcalChange: (String) -> Unit,
    onDone: () -> Unit,
    nameModifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            modifier = nameModifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.intake_name_label)) },
            singleLine = true,
            isError = IntakeField.NAME in errors,
            supportingText = errorText(IntakeField.NAME, errors[IntakeField.NAME])?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        OutlinedTextField(
            value = kcalText,
            onValueChange = onKcalChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.intake_kcal_label)) },
            singleLine = true,
            isError = IntakeField.KCAL in errors,
            supportingText = errorText(IntakeField.KCAL, errors[IntakeField.KCAL])?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
        )
    }
}

@Composable
fun EntryEditDialog(
    state: EditState,
    onNameChange: (String) -> Unit,
    onKcalChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onAddToDishes: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.intake_edit_title)) },
        text = {
            Column {
                EntryFields(state.name, state.kcalText, state.errors, onNameChange, onKcalChange, onDone = onSave)
                // Nebenaktionen in einer Zeile: Löschen links (Fehlerfarbe), Zur Gerichteliste rechts.
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.intake_edit_delete), color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.weight(1f))
                    if (state.canAddToDishes) {
                        TextButton(onClick = onAddToDishes, enabled = state.dishResult == null) {
                            Text(stringResource(R.string.intake_photo_to_dishes))
                        }
                    }
                }
                state.dishResult?.let { result ->
                    Text(
                        stringResource(
                            if (result == DishAddResult.ADDED) R.string.intake_photo_dish_added else R.string.intake_photo_dish_duplicate,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (result == DishAddResult.ADDED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.End),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.intake_edit_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.intake_edit_cancel)) } },
    )
}

/** Dialog „Noch einmal“ (D-113): Name und kcal des Eintrags vorbelegt, „Hinzufügen“ legt einen neuen Eintrag an. */
@Composable
fun RepeatDialog(
    state: RepeatState,
    onNameChange: (String) -> Unit,
    onKcalChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.intake_repeat_title)) },
        text = { EntryFields(state.name, state.kcalText, state.errors, onNameChange, onKcalChange, onDone = onConfirm) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.intake_add)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.intake_edit_cancel)) } },
    )
}
