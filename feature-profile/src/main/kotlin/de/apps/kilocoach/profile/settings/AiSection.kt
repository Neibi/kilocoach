// Diese Datei zeigt den Abschnitt „KI“ der Einstellungen: je ein Key-Block für OpenRouter und Gemini (maskiertes Feld mit Anzeigen-Umschalter,
// „Speichern“, „Key löschen“, Statuszeile), die Modellliste mit Aktiv-Auswahl und Löschen (Nano als fester Eintrag mit Statuszeile, ohne Löschen) sowie „Modell hinzufügen“ (AiModelDialog.kt) und eine Hinweiszeile.
// Gespeicherte Keys werden nie angezeigt. Der Zustand kommt aus AiSettingsViewModel; SettingsScreen ruft die Funktion auf.
package de.apps.kilocoach.profile.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.settings.AiModelConfig
import de.apps.kilocoach.domain.settings.AiProvider
import de.apps.kilocoach.domain.settings.NANO_MODEL
import de.apps.kilocoach.domain.settings.OnDeviceStatus
import de.apps.kilocoach.profile.R

@Composable
fun AiSection(state: AiSettingsUiState, viewModel: AiSettingsViewModel) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.profile_ai_title), style = MaterialTheme.typography.titleMedium)
        KEY_PROVIDERS.forEach { provider ->
            KeyBlock(provider, state.key(provider), viewModel)
        }
        Text(stringResource(R.string.profile_ai_models_title), style = MaterialTheme.typography.titleSmall)
        state.models.forEach { config ->
            val isNano = config == NANO_MODEL
            ModelRow(
                config = config,
                selected = config == state.active,
                canDelete = !isNano && state.models.size > 2,
                enabled = !isNano || state.nanoStatus != OnDeviceStatus.UNAVAILABLE,
                supporting = if (isNano) nanoSupportingText(state.nanoStatus) else null,
                onSelect = { viewModel.setActive(config) },
                onDelete = { viewModel.removeModel(config) },
            )
        }
        OutlinedButton(onClick = { showAddDialog = true }) { Text(stringResource(R.string.profile_ai_model_add)) }
        Text(
            stringResource(R.string.profile_ai_free_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (showAddDialog) {
        AiModelDialog(
            onConfirm = { provider, id ->
                viewModel.addModel(provider, id)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
        )
    }
}

@Composable
private fun KeyBlock(provider: AiProvider, state: AiKeyUiState, viewModel: AiSettingsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(providerKeyTitle(provider)), style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = state.input,
            onValueChange = { viewModel.onInputChange(provider, it) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.profile_ai_key_label)) },
            visualTransformation = if (state.keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            trailingIcon = {
                TextButton(onClick = { viewModel.onToggleVisible(provider) }) {
                    Text(stringResource(if (state.keyVisible) R.string.profile_ai_key_hide else R.string.profile_ai_key_show))
                }
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.onSave(provider) }, enabled = state.input.isNotBlank()) {
                Text(stringResource(R.string.profile_ai_key_save))
            }
            OutlinedButton(onClick = { viewModel.onClear(provider) }, enabled = state.hasKey) {
                Text(stringResource(R.string.profile_ai_key_clear))
            }
        }
        Text(
            stringResource(if (state.hasKey) R.string.profile_ai_key_present else R.string.profile_ai_key_absent),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ModelRow(
    config: AiModelConfig,
    selected: Boolean,
    canDelete: Boolean,
    enabled: Boolean,
    supporting: Int?,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val textColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Row(
        modifier = Modifier.fillMaxWidth().selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            if (config == NANO_MODEL) {
                Text(stringResource(R.string.profile_ai_nano_label), style = MaterialTheme.typography.bodyMedium, color = textColor)
            } else {
                Text(stringResource(providerName(config.provider)), style = MaterialTheme.typography.labelMedium)
                Text(config.modelId, style = MaterialTheme.typography.bodyMedium)
            }
            if (supporting != null) {
                Text(stringResource(supporting), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (canDelete) {
            TextButton(onClick = onDelete) { Text(stringResource(R.string.profile_ai_model_delete)) }
        }
    }
}

private fun nanoSupportingText(status: OnDeviceStatus?): Int? = when (status) {
    OnDeviceStatus.UNAVAILABLE -> R.string.profile_ai_nano_unavailable
    OnDeviceStatus.DOWNLOADING -> R.string.profile_ai_nano_downloading
    OnDeviceStatus.DOWNLOADABLE -> R.string.profile_ai_nano_downloadable
    OnDeviceStatus.AVAILABLE -> R.string.profile_ai_nano_ready
    null -> null
}

internal fun providerName(provider: AiProvider): Int = when (provider) {
    AiProvider.OPENROUTER -> R.string.profile_ai_provider_openrouter
    AiProvider.GEMINI -> R.string.profile_ai_provider_gemini
    AiProvider.NANO -> R.string.profile_ai_nano_label
}

private fun providerKeyTitle(provider: AiProvider): Int = when (provider) {
    AiProvider.OPENROUTER -> R.string.profile_ai_key_title_openrouter
    AiProvider.GEMINI -> R.string.profile_ai_key_title_gemini
    AiProvider.NANO -> R.string.profile_ai_nano_label
}
