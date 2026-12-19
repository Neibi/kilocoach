// Diese Datei zeigt den Einstellungsscreen: den Basisfaktor als Stepper mit −/+, den Abschnitt „Abend-Erinnerung“ (ReminderSection.kt), den KI-Abschnitt (AiSection, AiSettingsViewModel) samt Portionsgrößen (PortionSection) und
// den Abschnitt „Health Connect“ (HealthConnectSection, Knopf als Slot aus :app), den Daten-Abschnitt (DataSection, DataViewModel) und den Abschnitt „Quellen“ (SourcesSection). Der Zustand kommt aus SettingsViewModel; erreichbar über „Mehr“ in :app (ProfileGraph).
package de.apps.kilocoach.profile.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.profile.R
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    dataViewModel: DataViewModel,
    aiViewModel: AiSettingsViewModel,
    healthConnectButton: @Composable (enabled: Boolean, onResult: () -> Unit) -> Unit,
    garminPanel: @Composable () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val aiState by aiViewModel.state.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.profile_title_settings), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.profile_settings_base_factor), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = viewModel::onDecrease, enabled = state.canDecrease) {
                Text(stringResource(R.string.profile_settings_factor_decrease))
            }
            Text(state.baseFactor?.let { String.format(Locale.GERMANY, "%.2f", it) }.orEmpty(), style = MaterialTheme.typography.titleLarge)
            Button(onClick = viewModel::onIncrease, enabled = state.canIncrease) {
                Text(stringResource(R.string.profile_settings_factor_increase))
            }
        }
        ReminderSection(state, viewModel::onReminderEnabledChange, viewModel::onReminderTimeChange)
        AiSection(aiState, aiViewModel)
        PortionSection(state, viewModel)
        HealthConnectSection(state, viewModel, healthConnectButton)
        garminPanel()
        DataSection(dataViewModel)
        SourcesSection()
    }
}
