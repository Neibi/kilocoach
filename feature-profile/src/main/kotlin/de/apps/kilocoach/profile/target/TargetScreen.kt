// Diese Datei zeigt die Zielmarke: Defizit-Regler mit 6-Monats-Schätzung und das optionale Zielgewicht. Alle Werte kommen fertig aus
// TargetViewModel; hier wird nur formatiert und angezeigt. Erreichbar über „Mehr“ in :app (ProfileGraph).
package de.apps.kilocoach.profile.target

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.profile.R
import de.apps.kilocoach.profile.formatOneDecimal
import de.apps.kilocoach.ui.components.HintCard
import de.apps.kilocoach.ui.components.NumberField
import de.apps.kilocoach.ui.format.formatKcal
import kotlin.math.roundToInt

@Composable
fun TargetScreen(viewModel: TargetViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.profile_title_target_mark), style = MaterialTheme.typography.headlineMedium)
        val max = state.max
        if (max != null) {
            Text(stringResource(R.string.profile_target_deficit, formatKcal(state.deficit)), style = MaterialTheme.typography.bodyLarge)
            if (state.steps.size > 1 && !max.locked) {
                Slider(
                    value = state.deficit.toFloat(),
                    onValueChange = { viewModel.onSliderChange(it.roundToInt()) },
                    onValueChangeFinished = viewModel::onSliderFinished,
                    valueRange = state.steps.first().toFloat()..state.steps.last().toFloat(),
                    steps = state.steps.size - 2,
                )
            }
            if (max.locked) HintCard(stringResource(R.string.profile_target_locked_hint))
            Text(stringResource(R.string.profile_target_loss_estimate, formatOneDecimal(state.sixMonthLossKg)))
        }
        val min = state.minTargetKg
        if (min != null) {
            val minText = formatOneDecimal(min)
            NumberField(
                text = state.targetWeightText,
                onTextChange = viewModel::onTargetWeightChange,
                label = stringResource(R.string.profile_target_weight_label),
                modifier = Modifier.fillMaxWidth(),
                errorText = if (state.targetWeightError) stringResource(R.string.profile_target_weight_error, minText) else null,
            )
            Text(stringResource(R.string.profile_target_weight_min_hint, minText), style = MaterialTheme.typography.bodySmall)
            Button(onClick = viewModel::onTargetWeightApply) { Text(stringResource(R.string.profile_target_weight_apply)) }
        }
    }
}
