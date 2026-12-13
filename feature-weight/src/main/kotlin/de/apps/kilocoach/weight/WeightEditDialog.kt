// Diese Datei enthält den Dialog zum Erfassen und Bearbeiten einer Messung: Datum (neu: Auswahl zwischen Starttag und heute, Bearbeiten: nur Anzeige)
// und kg über NumberField. Der Zustand samt Fehlercode kommt aus WeightViewModel (WeightEditState), eingebunden in WeightScreen;
// die Fehlercodes aus core-domain (WeightError) werden hier auf Texte abgebildet, die Grenzen stammen aus ProfileLimits.
package de.apps.kilocoach.weight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.profile.ProfileLimits
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightError
import de.apps.kilocoach.ui.components.NumberField
import java.time.Instant
import java.time.ZoneOffset

@Composable
fun WeightEditDialog(
    state: WeightEditState,
    onDateChange: (LogicalDate) -> Unit,
    onKgChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    val kgError = when (state.error) {
        WeightError.KG_INVALID -> stringResource(R.string.weight_error_invalid)
        WeightError.KG_OUT_OF_RANGE ->
            stringResource(R.string.weight_error_range, ProfileLimits.WEIGHT_MIN_KG.toInt(), ProfileLimits.WEIGHT_MAX_KG.toInt())
        else -> null
    }
    val dateError = when (state.error) {
        WeightError.DATE_BEFORE_START -> stringResource(R.string.weight_error_before_start)
        WeightError.DATE_IN_FUTURE -> stringResource(R.string.weight_error_future)
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (state.isNew) R.string.weight_new_title else R.string.weight_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.isNew) {
                    OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.weight_date, formatDate(state.date)))
                    }
                } else {
                    Text(stringResource(R.string.weight_date, formatDate(state.date)), style = MaterialTheme.typography.bodyLarge)
                }
                if (dateError != null) Text(dateError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                NumberField(
                    text = state.kgText,
                    onTextChange = onKgChange,
                    label = stringResource(R.string.weight_field_kg),
                    modifier = Modifier.fillMaxWidth(),
                    errorText = kgError,
                )
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.weight_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.weight_cancel)) } },
    )
    if (showPicker) {
        DayPickerDialog(
            current = state.date,
            min = state.minDate,
            max = state.maxDate,
            onSelect = { onDateChange(it); showPicker = false },
            onDismiss = { showPicker = false },
        )
    }
}

/** Datumsauswahl; der DatePicker rechnet in UTC-Millisekunden, die Grenzen [min]..[max] sind inklusive. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPickerDialog(
    current: LogicalDate,
    min: LogicalDate?,
    max: LogicalDate,
    onSelect: (LogicalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    fun toDate(utcMillis: Long) = LogicalDate(Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate())
    val selectable = remember(min, max) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val d = toDate(utcTimeMillis)
                return (min == null || d >= min) && d <= max
            }
        }
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = current.value.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = selectable,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { pickerState.selectedDateMillis?.let { onSelect(toDate(it)) } ?: onDismiss() }) {
                Text(stringResource(R.string.weight_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.weight_cancel)) } },
    ) { DatePicker(state = pickerState) }
}
