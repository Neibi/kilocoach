// Diese Datei enthält die Compose-Teile für Health Connect in :app: den Knopf „Mit Health Connect verbinden“ (Berechtigungsdialog über connect-client) und die Rationale-Activity.
// Der Knopf wird als Slot an die Einstellungen (profileGraph) gereicht und stößt nach erteilter Berechtigung sofort einen Schritte-Sync an (AppContainer.syncStepsNow).
// Die Rationale-Activity zeigt den Datenschutztext, den Health Connect im Berechtigungsdialog und in den HC-Einstellungen verlinkt (Manifest, D-96).
package de.apps.kilocoach

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import de.apps.kilocoach.healthconnect.HealthConnectStepsSource
import de.apps.kilocoach.ui.theme.KilocoachTheme
import kotlinx.coroutines.launch

/** Knopf „Mit Health Connect verbinden“; [onResult] meldet das Ende des Systemdialogs (die Einstellungen lesen den Status neu). */
@Composable
fun HealthConnectButton(container: AppContainer, enabled: Boolean, onResult: () -> Unit) {
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        onResult()
        if (granted.containsAll(HealthConnectStepsSource.REQUIRED_PERMISSIONS)) scope.launch { container.syncStepsNow() }
    }
    Button(onClick = { launcher.launch(HealthConnectStepsSource.REQUIRED_PERMISSIONS) }, enabled = enabled) {
        Text(stringResource(R.string.hc_connect))
    }
}

/** Datenschutztext für Health Connect (`ACTION_SHOW_PERMISSIONS_RATIONALE` und `VIEW_PERMISSION_USAGE`, siehe Manifest). */
class HealthConnectRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KilocoachTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.hc_rationale_title), style = MaterialTheme.typography.headlineSmall)
                        Text(stringResource(R.string.hc_rationale_text), Modifier.padding(top = 12.dp))
                    }
                }
            }
        }
    }
}
