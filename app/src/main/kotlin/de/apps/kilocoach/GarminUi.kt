package de.apps.kilocoach

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.healthconnect.GarminDayData
import de.apps.kilocoach.healthconnect.GarminHealthConnectSource
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun GarminPanel(container: AppContainer, date: LogicalDate? = null, showSetup: Boolean) {
    val day = date ?: LogicalDay.of(container.clock.now(), container.zoneProvider.zone())
    var revision by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var showDiagnostic by remember { mutableStateOf(false) }
    val diagnostic by container.garminImportReport.collectAsStateWithLifecycle()
    val data by produceState<GarminDayData?>(null, container, day, revision) {
        value = null
        value = container.garminSource.readDay(day)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { revision++ }
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        revision++
        scope.launch { container.syncStepsNow(); container.syncGarminNow(); revision++ }
    }

    // Activities: show panel only when Health Connect is permitted or data is present; setup is in settings.
    val snapshot = data
    if (!showSetup && snapshot?.hasData != true && snapshot?.grantedPermissions?.isNotEmpty() != true) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.garmin_title), style = MaterialTheme.typography.titleMedium)
            if (showSetup) Text(stringResource(R.string.garmin_setup), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.garmin_day), style = MaterialTheme.typography.bodySmall)
            when {
                snapshot == null -> Text(stringResource(R.string.garmin_loading))
                !snapshot.available -> Text(stringResource(R.string.garmin_unavailable))
                else -> {
                    if (!snapshot.allPermissions) {
                        Text(stringResource(R.string.garmin_missing_permissions), style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { launcher.launch(GarminHealthConnectSource.PERMISSIONS) }) {
                            Text(stringResource(R.string.garmin_grant))
                        }
                    }
                    if (!snapshot.hasData) Text(stringResource(R.string.garmin_no_data), style = MaterialTheme.typography.bodyMedium)
                    if (snapshot.readErrors > 0) Text(stringResource(R.string.garmin_read_error), color = MaterialTheme.colorScheme.error)
                    if (snapshot.hasData) {
                        GarminValue(R.string.garmin_steps, snapshot.steps?.let { String.format(Locale.GERMANY, "%,d", it) })
                        GarminValue(R.string.garmin_active, snapshot.activeKcal?.let { String.format(Locale.GERMANY, "%,.0f kcal", it) })
                        GarminValue(R.string.garmin_total, snapshot.totalKcal?.let { String.format(Locale.GERMANY, "%,.0f kcal", it) })
                        GarminValue(R.string.garmin_distance, snapshot.distanceKm?.let { String.format(Locale.GERMANY, "%.2f km", it) })
                        GarminValue(R.string.garmin_weight, snapshot.weightKg?.let { String.format(Locale.GERMANY, "%.1f kg", it) })
                        Text(stringResource(R.string.garmin_no_double), style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { scope.launch { container.syncStepsNow(); container.syncGarminNow(); revision++ } }) {
                        Text(stringResource(R.string.garmin_refresh))
                    }
                }
            }
            OutlinedButton(onClick = { showDiagnostic = !showDiagnostic }) {
                Text(if (showDiagnostic) "Importdiagnose einklappen" else "Garmin-Importdiagnose")
            }
            if (showDiagnostic) SelectionContainer { Text(diagnostic, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun GarminValue(label: Int, result: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(label), modifier = Modifier.weight(1f))
        Text(result ?: "–")
    }
}
