// Diese Datei zeigt den Abschnitt „Abend-Erinnerung“ der Einstellungen (D-79): Schalter, Zeile „Uhrzeit 22:00“ und den 24-h-TimePicker als Dialog.
// Der Zustand und die Änderungs-Callbacks kommen aus SettingsViewModel (SettingsScreen ruft die Funktion auf).
// Der Picker lässt nur Zeiten von 12:00 bis 23:59 zu (EveningSchedule aus core-domain); die Zeile ist bei ausgeschaltetem Schalter ausgegraut.
package de.apps.kilocoach.profile.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.time.EveningSchedule
import de.apps.kilocoach.profile.R
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun ReminderSection(
    state: SettingsUiState,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
) {
    var pickerOpen by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.profile_reminder_title), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.profile_reminder_switch), Modifier.weight(1f).padding(end = 16.dp))
            Switch(checked = state.reminderEnabled, onCheckedChange = onEnabledChange)
        }
        val timeText = stringResource(R.string.profile_reminder_time, state.reminderTime.format(TIME_FORMAT))
        val rowModifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        if (state.reminderEnabled) {
            Text(timeText, rowModifier.clickable { pickerOpen = true }, style = MaterialTheme.typography.bodyLarge)
        } else {
            Text(timeText, rowModifier.alpha(0.38f), style = MaterialTheme.typography.bodyLarge)
        }
    }
    if (pickerOpen && state.reminderEnabled) {
        ReminderTimeDialog(state.reminderTime, onDismiss = { pickerOpen = false }, onConfirm = {
            pickerOpen = false
            onTimeChange(it)
        })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(initial: LocalTime, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    val picker = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    val chosen = LocalTime.of(picker.hour, picker.minute)
    val allowed = EveningSchedule.isAllowed(chosen)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_reminder_time_title)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TimePicker(state = picker)
                Text(
                    stringResource(R.string.profile_reminder_time_range),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (allowed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(chosen) }, enabled = allowed) { Text(stringResource(R.string.profile_reminder_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_reminder_cancel)) } },
    )
}
