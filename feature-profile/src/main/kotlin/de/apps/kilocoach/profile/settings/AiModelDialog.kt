// Diese Datei zeigt den Dialog „Modell hinzufügen“ der KI-Einstellungen: Anbieter-Auswahl (Radio-Buttons ohne Nano), Feld „Modell-ID“ und ein Hilfetext.
// OK ist bei leerer ID gesperrt; die ID wird getrimmt übergeben. AiSection (AiSection.kt) öffnet ihn und gibt das Ergebnis an AiSettingsViewModel weiter.
package de.apps.kilocoach.profile.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.settings.AiProvider
import de.apps.kilocoach.profile.R

@Composable
fun AiModelDialog(onConfirm: (AiProvider, String) -> Unit, onDismiss: () -> Unit) {
    var provider by rememberSaveable { mutableStateOf(AiProvider.OPENROUTER) }
    var modelId by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_ai_model_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KEY_PROVIDERS.forEach { option ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = provider == option,
                            role = Role.RadioButton,
                            onClick = { provider = option },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = provider == option, onClick = null)
                        Text(stringResource(providerName(option)), modifier = Modifier.padding(start = 12.dp))
                    }
                }
                OutlinedTextField(
                    value = modelId,
                    onValueChange = { modelId = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.profile_ai_model_id_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                )
                Text(
                    stringResource(R.string.profile_ai_model_id_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(provider, modelId.trim()) }, enabled = modelId.isNotBlank()) {
                Text(stringResource(R.string.profile_ai_model_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_ai_model_cancel)) } },
    )
}
