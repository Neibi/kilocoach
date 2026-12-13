// Diese Datei zeigt den Abschnitt „Portionsgrößen“ der Einstellungen: je ein Stepper für klein (50–95 %) und groß (105–200 %) in 5-Prozent-Schritten.
// Zustand und Aktionen kommen aus SettingsViewModel (Werte aus PortionFactors, D-57); SettingsScreen ruft die Funktion direkt unter dem KI-Abschnitt auf.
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
import de.apps.kilocoach.profile.R
import kotlin.math.roundToInt

@Composable
fun PortionSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.profile_portion_title), style = MaterialTheme.typography.titleMedium)
        PortionStepper(
            label = stringResource(R.string.profile_portion_small),
            value = state.portionSmall,
            canDecrease = state.canDecreaseSmall,
            canIncrease = state.canIncreaseSmall,
            onDecrease = viewModel::onPortionSmallDecrease,
            onIncrease = viewModel::onPortionSmallIncrease,
        )
        PortionStepper(
            label = stringResource(R.string.profile_portion_large),
            value = state.portionLarge,
            canDecrease = state.canDecreaseLarge,
            canIncrease = state.canIncreaseLarge,
            onDecrease = viewModel::onPortionLargeDecrease,
            onIncrease = viewModel::onPortionLargeIncrease,
        )
        Text(
            stringResource(R.string.profile_portion_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PortionStepper(
    label: String,
    value: Double,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val less = stringResource(R.string.profile_portion_decrease)
    val more = stringResource(R.string.profile_portion_increase)
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Button(onClick = onDecrease, enabled = canDecrease, modifier = Modifier.semantics { contentDescription = less }) {
            Text(stringResource(R.string.profile_settings_factor_decrease))
        }
        Text(stringResource(R.string.profile_portion_value, (value * 100).roundToInt()), style = MaterialTheme.typography.titleLarge)
        Button(onClick = onIncrease, enabled = canIncrease, modifier = Modifier.semantics { contentDescription = more }) {
            Text(stringResource(R.string.profile_settings_factor_increase))
        }
    }
}
