// Diese Datei zeigt den Daten-Abschnitt der Einstellungen: Knöpfe für JSON-Export, Import und CSV-Export plus die zugehörigen Dialoge.
// Dateien wählt der Nutzer über das Storage Access Framework (CreateDocument/OpenDocument, kein Speicher-Recht); die Streams gehen an
// DataViewModel. SettingsScreen bindet den Abschnitt ein, die Dialoge stehen in ImportPreviewDialog.kt.
package de.apps.kilocoach.profile.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.profile.R

@Composable
fun DataSection(viewModel: DataViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) viewModel.exportJson { context.openOutput(uri) }
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri != null) viewModel.exportCsv { context.openOutput(uri) }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.onImportFile { context.contentResolver.openInputStream(uri) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.profile_data_title), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(
            onClick = { jsonLauncher.launch(viewModel.suggestedJsonName()) },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.profile_data_export_json)) }
        OutlinedButton(
            onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream")) },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.profile_data_import)) }
        OutlinedButton(
            onClick = { csvLauncher.launch(viewModel.suggestedCsvName()) },
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.profile_data_export_csv)) }
    }
    DataDialogs(state.dialog, viewModel)
}

private fun Context.openOutput(uri: Uri) = contentResolver.openOutputStream(uri, "wt")
