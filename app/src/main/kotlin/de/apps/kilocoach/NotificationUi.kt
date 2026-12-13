// Diese Datei enthält die zwei Compose-Teile rund um die Benachrichtigungsberechtigung: den einmaligen Erklärdialog mit Systemabfrage (ab API 33)
// und den dezenten Hinweis im Dashboard. Zustand kommt aus AppContainer (notificationsEnabled, Schalter der Abend-Erinnerung aus den Einstellungen).
// KilocoachRoot zeigt den Dialog nach dem Onboarding, KilocoachNavHost reicht den Hinweis als Slot an das Dashboard; bei ausgeschalteter Erinnerung erscheint keines von beiden.
package de.apps.kilocoach

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Einmalige Erklärung vor der Systemabfrage `POST_NOTIFICATIONS` (nur API 33+, nur bei eingeschalteter Erinnerung). Keine Wiederholung. */
@Composable
fun NotificationPermissionPrompt(container: AppContainer) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val settings by container.settingsRepository.observe().collectAsState(initial = null)
    val enabled by container.notificationsEnabled.collectAsState()
    var open by remember { mutableStateOf(!container.notificationPermissionAsked) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        container.refreshNotificationsEnabled()
    }
    if (!open || settings?.eveningReminderEnabled != true || enabled) return
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.notification_permission_title)) },
        text = { Text(stringResource(R.string.notification_permission_text)) },
        confirmButton = {
            TextButton(onClick = {
                container.notificationPermissionAsked = true
                open = false
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }) { Text(stringResource(R.string.notification_permission_continue)) }
        },
        dismissButton = {
            TextButton(onClick = {
                container.notificationPermissionAsked = true
                open = false
            }) { Text(stringResource(R.string.notification_permission_later)) }
        },
    )
}

/** Dezenter Dashboard-Hinweis: nur wenn die Erinnerung an ist und Benachrichtigungen fehlen. Der Knopf öffnet die Systemeinstellungen. */
@Composable
fun NotificationHint(container: AppContainer) {
    val settings by container.settingsRepository.observe().collectAsState(initial = null)
    val enabled by container.notificationsEnabled.collectAsState()
    if (settings?.eveningReminderEnabled != true || enabled) return
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.notification_hint_text),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
            onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            },
            modifier = Modifier.padding(0.dp),
        ) { Text(stringResource(R.string.notification_hint_open)) }
    }
}
