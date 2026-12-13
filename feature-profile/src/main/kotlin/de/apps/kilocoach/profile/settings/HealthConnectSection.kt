// Diese Datei zeigt den Abschnitt „Health Connect“ der Einstellungen (D-96): Status, Verbinden-Knopf (Slot aus :app), Schritte-Sockel als Stepper und Erklärtexte.
// Zustand und Aktionen kommen aus SettingsViewModel; SettingsScreen ruft die Funktion unter den Portionsgrößen auf.
// Der Knopf selbst liegt in :app, weil der Berechtigungsdialog connect-client braucht (wie der Benachrichtigungshinweis im Dashboard).
package de.apps.kilocoach.profile.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import de.apps.kilocoach.profile.R

@Composable
fun HealthConnectSection(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    healthConnectButton: @Composable (enabled: Boolean, onResult: () -> Unit) -> Unit,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshHealthConnect() }
    val status = when (state.healthStatus) {
        HealthConnectStatus.CONNECTED -> R.string.profile_hc_status_connected
        HealthConnectStatus.NOT_CONNECTED -> R.string.profile_hc_status_not_connected
        HealthConnectStatus.NEEDS_INSTALL -> R.string.profile_hc_status_needs_install
        HealthConnectStatus.UNAVAILABLE -> R.string.profile_hc_status_unavailable
    }
    val less = stringResource(R.string.profile_hc_baseline_decrease)
    val more = stringResource(R.string.profile_hc_baseline_increase)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.profile_hc_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(status), style = MaterialTheme.typography.bodyLarge)
        if (state.healthStatus != HealthConnectStatus.CONNECTED) {
            healthConnectButton(state.healthStatus == HealthConnectStatus.NOT_CONNECTED) { viewModel.refreshHealthConnect(afterRequest = true) }
        }
        if (state.permissionDenied) {
            Text(stringResource(R.string.profile_hc_denied), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        if (!state.hasWalkingType) {
            Text(stringResource(R.string.profile_hc_no_walking_type), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.profile_hc_baseline), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Button(
                onClick = viewModel::onStepBaselineDecrease,
                enabled = state.canDecreaseBaseline,
                modifier = Modifier.semantics { contentDescription = less },
            ) { Text(stringResource(R.string.profile_settings_factor_decrease)) }
            Text(stringResource(R.string.profile_hc_baseline_value, state.stepBaseline), style = MaterialTheme.typography.titleLarge)
            Button(
                onClick = viewModel::onStepBaselineIncrease,
                enabled = state.canIncreaseBaseline,
                modifier = Modifier.semantics { contentDescription = more },
            ) { Text(stringResource(R.string.profile_settings_factor_increase)) }
        }
        Text(
            stringResource(R.string.profile_hc_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(R.string.profile_hc_privacy),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
