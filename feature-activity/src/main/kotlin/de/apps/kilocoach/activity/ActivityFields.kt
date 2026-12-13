// Diese Datei enthält die gemeinsamen Eingabehilfen des Features: ein Zahlenfeld mit Fehlertext und die Zuordnung ActivityError -> deutscher Text.
// Genutzt werden sie vom Erfassen-Dialog (ActivityEntryDialog.kt) und vom Typ-Editor (types/ActivityTypeEditor.kt); die Fehler kommen aus ActivityValidator.
package de.apps.kilocoach.activity

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import de.apps.kilocoach.domain.activity.ActivityError
import de.apps.kilocoach.domain.activity.ActivityField
import de.apps.kilocoach.domain.activity.ActivityLimits

@Composable
internal fun activityErrorText(field: ActivityField, error: ActivityError?): String? = when (error) {
    null -> null
    ActivityError.REQUIRED -> stringResource(if (field == ActivityField.NAME) R.string.activity_error_name_required else R.string.activity_error_required)
    ActivityError.TOO_LONG -> stringResource(R.string.activity_error_name_too_long, ActivityLimits.MAX_NAME_LENGTH)
    ActivityError.DUPLICATE -> stringResource(R.string.activity_error_name_duplicate)
    ActivityError.INVALID ->
        stringResource(if (field == ActivityField.DURATION) R.string.activity_error_whole else R.string.activity_error_number)
    ActivityError.OUT_OF_RANGE -> when (field) {
        ActivityField.MET -> stringResource(R.string.activity_error_range, ActivityLimits.MET_MIN.toInt(), ActivityLimits.MET_MAX.toInt())
        else -> stringResource(R.string.activity_error_range, ActivityLimits.DURATION_MIN, ActivityLimits.DURATION_MAX)
    }
}

/** Einzeiliges Zahlenfeld; [error] kommt aus dem ViewModel. */
@Composable
internal fun NumberInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    field: ActivityField,
    error: ActivityError?,
    decimal: Boolean,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = activityErrorText(field, error)?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
    )
}
