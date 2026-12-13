// Diese Datei enthält die Dialoge des Daten-Abschnitts: Import-Vorschau mit Moduswahl, Ergebnis, Fehler und einfache Hinweise.
// Sie bekommt den Dialogzustand vom DataViewModel und ordnet Fehler- und Warncodes (core-domain, D-70) deutschen Texten aus strings.xml zu.
// DataSection ruft DataDialogs auf; Zahlen und Daten werden mit formatDate (ProfileFormat.kt) bzw. deutscher Locale gezeigt.
package de.apps.kilocoach.profile.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.domain.repository.BackupDataType
import de.apps.kilocoach.domain.repository.BackupError
import de.apps.kilocoach.domain.repository.BackupErrorCode
import de.apps.kilocoach.domain.repository.BackupWarning
import de.apps.kilocoach.domain.repository.BackupWarningCode
import de.apps.kilocoach.domain.repository.ImportMode
import de.apps.kilocoach.domain.repository.ImportPreview
import de.apps.kilocoach.domain.repository.ImportResult
import de.apps.kilocoach.profile.R
import de.apps.kilocoach.profile.formatDate

@Composable
fun DataDialogs(dialog: DataDialog?, viewModel: DataViewModel) {
    when (dialog) {
        null -> Unit
        is DataDialog.Preview -> ImportPreviewDialog(dialog, viewModel::onModeChange, viewModel::onConfirmImport, viewModel::onDismiss)
        is DataDialog.Result -> InfoDialog(R.string.profile_data_result_title, viewModel::onDismiss) { ResultContent(dialog.result) }
        is DataDialog.Invalid -> InfoDialog(R.string.profile_data_error_title, viewModel::onDismiss) { ErrorContent(dialog.errors) }
        is DataDialog.Message -> InfoDialog(R.string.profile_data_title, viewModel::onDismiss) {
            Text(stringResource(messageText(dialog.message)))
        }
    }
}

@Composable
private fun InfoDialog(@StringRes title: Int, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() } },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_data_ok)) } },
    )
}

@Composable
fun ImportPreviewDialog(
    dialog: DataDialog.Preview,
    onModeChange: (ImportMode) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = dialog.preview
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_data_preview_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PreviewContent(p)
                ModeOption(ImportMode.MERGE, dialog.mode, R.string.profile_data_mode_merge, R.string.profile_data_mode_merge_hint, onModeChange)
                ModeOption(ImportMode.REPLACE, dialog.mode, R.string.profile_data_mode_replace, null, onModeChange)
                if (dialog.mode == ImportMode.REPLACE) {
                    Text(
                        stringResource(R.string.profile_data_replace_warning),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.profile_data_import_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.profile_cancel)) } },
    )
}

@Composable
private fun PreviewContent(p: ImportPreview) {
    Text(stringResource(R.string.profile_data_preview_version, p.schemaVersion))
    val from = p.dateFrom
    val to = p.dateTo
    if (from != null && to != null) Text(stringResource(R.string.profile_data_preview_range, formatDate(from), formatDate(to)))
    BackupDataType.entries.forEach { type ->
        Text(stringResource(R.string.profile_data_count_line, stringResource(typeLabel(type)), p.counts[type] ?: 0))
    }
    WarningLines(p.warnings)
}

@Composable
private fun WarningLines(warnings: List<BackupWarning>) {
    warnings.groupingBy { it.code }.eachCount().forEach { (code, count) ->
        Text(stringResource(R.string.profile_data_warning_line, count, stringResource(warningText(code))), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun ModeOption(mode: ImportMode, selected: ImportMode, @StringRes label: Int, @StringRes hint: Int?, onChange: (ImportMode) -> Unit) {
    Row(
        Modifier.selectable(selected = mode == selected, role = Role.RadioButton, onClick = { onChange(mode) }).padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = mode == selected, onClick = null)
        Column(Modifier.padding(start = 8.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
            if (hint != null) Text(stringResource(hint), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ResultContent(result: ImportResult) {
    BackupDataType.entries.forEach { type ->
        val r = result.perType[type] ?: return@forEach
        Text(stringResource(R.string.profile_data_result_line, stringResource(typeLabel(type)), r.added, r.updated, r.unchanged))
    }
    WarningLines(result.warnings)
    Text(stringResource(R.string.profile_data_result_backup), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun ErrorContent(errors: List<BackupError>) {
    Text(stringResource(R.string.profile_data_error_intro))
    errors.map { it.code }.distinct().forEach { Text("• " + stringResource(errorText(it))) }
}

@StringRes
private fun messageText(m: DataMessage) = when (m) {
    DataMessage.EXPORT_OK -> R.string.profile_data_export_ok
    DataMessage.EXPORT_FAILED -> R.string.profile_data_export_failed
    DataMessage.READ_FAILED -> R.string.profile_data_read_failed
    DataMessage.IMPORT_FAILED -> R.string.profile_data_import_failed
}

@StringRes
private fun typeLabel(t: BackupDataType) = when (t) {
    BackupDataType.PROFILE -> R.string.profile_data_type_profile
    BackupDataType.WEIGHTS -> R.string.profile_data_type_weights
    BackupDataType.INTAKE -> R.string.profile_data_type_intake
    BackupDataType.DISHES -> R.string.profile_data_type_dishes
    BackupDataType.DRINK_TYPES -> R.string.profile_data_type_drink_types
    BackupDataType.ACTIVITY_TYPES -> R.string.profile_data_type_activity_types
    BackupDataType.ACTIVITIES -> R.string.profile_data_type_activities
    BackupDataType.DAY_RECORDS -> R.string.profile_data_type_day_records
    BackupDataType.SETTINGS -> R.string.profile_data_type_settings
    BackupDataType.SETTINGS_PERIODS -> R.string.profile_data_type_periods
}

@StringRes
private fun errorText(c: BackupErrorCode) = when (c) {
    BackupErrorCode.NOT_JSON -> R.string.profile_data_err_not_json
    BackupErrorCode.MISSING_SCHEMA_VERSION -> R.string.profile_data_err_no_version
    BackupErrorCode.NEWER_VERSION -> R.string.profile_data_err_newer
    BackupErrorCode.UNKNOWN_VERSION -> R.string.profile_data_err_unknown_version
    BackupErrorCode.MISSING_FIELD -> R.string.profile_data_err_missing_field
    BackupErrorCode.DUPLICATE_ID -> R.string.profile_data_err_duplicate
    BackupErrorCode.NEGATIVE_KCAL -> R.string.profile_data_err_negative_kcal
    BackupErrorCode.NON_POSITIVE_KG -> R.string.profile_data_err_kg
    BackupErrorCode.UNKNOWN_ENUM_VALUE -> R.string.profile_data_err_enum
    BackupErrorCode.INVALID_VALUE -> R.string.profile_data_err_invalid
    BackupErrorCode.MIGRATION_FAILED -> R.string.profile_data_err_migration
}

@StringRes
private fun warningText(c: BackupWarningCode) = when (c) {
    BackupWarningCode.ORPHAN_DISH_ID -> R.string.profile_data_warn_dish
    BackupWarningCode.ORPHAN_DRINK_TYPE_ID -> R.string.profile_data_warn_drink
    BackupWarningCode.ORPHAN_ACTIVITY_TYPE_ID -> R.string.profile_data_warn_activity
}
