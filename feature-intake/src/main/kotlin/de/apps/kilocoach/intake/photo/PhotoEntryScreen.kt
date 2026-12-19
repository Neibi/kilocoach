// Diese Datei zeigt die Foto-Erfassung (Aufgabe 26): startet Kamera oder Galerie automatisch einmal, (im Bearbeiten-Modus, 26c, stattdessen „Löschen“ mit Bestätigung unter dem Vorschlag) zeigt Vorschau mit Hinweiszeile zur Übertragung, Ladezustand mit „Abbrechen“,
// Fehlertexte je Fehlerart und den Vorschlag (Name, Gesamtgewicht, kcal, Bestandteile mit Herkunft, Portionsregler, „Bearbeiten“ führt über onEdit zur Bearbeiten-Seite photo/edit). „Zur Gerichteliste“ (26d) meldet das Ergebnis per Snackbar. Der Zustand kommt aus PhotoViewModel; Aufnahme-Uris und Vorschau-Bitmap aus PhotoCapture.kt.
// Im Gericht-Modus (36b, D-104) heißt die Seite „Gericht“, ohne Kamera, mit Hinweis bei leerer Komposition, ohne „Zur Gerichteliste“ und mit „Gericht löschen?“; bei einer Dublette fragt „Gericht ersetzen?“.
// IntakeGraph hängt den Screen an PhotoRoute; onClose verlässt den Foto-Graphen (nach Speichern, Abbruch oder „Manuell eintragen“), onOpenAiSettings führt zu Einstellungen → KI.
package de.apps.kilocoach.intake.photo

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.domain.meal.KcalSource
import de.apps.kilocoach.domain.meal.MealComponent
import de.apps.kilocoach.intake.R

/** [gallery]: Galerie statt Kamera für den automatischen Start und für „Anderes Foto“. */
@Composable
fun PhotoEntryScreen(
    viewModel: PhotoViewModel,
    gallery: Boolean,
    onClose: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onEdit: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val provider by viewModel.provider.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentOnClose by rememberUpdatedState(onClose)

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = viewModel.capturedFile()
        if (ok && file != null) viewModel.onCaptured(captureUri(context, file).toString()) else viewModel.onCaptureCancelled()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> viewModel.onPicked(uri?.toString()) }
    fun launchCamera() = camera.launch(captureUri(context, viewModel.newCaptureFile()))
    fun launchGallery() = picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    LaunchedEffect(Unit) {
        if (viewModel.consumeAutoLaunch()) if (gallery) launchGallery() else launchCamera()
    }
    LaunchedEffect(Unit) {
        viewModel.events.collect { currentOnClose() }
    }

    val snackbar = remember { SnackbarHostState() }
    val addedText = stringResource(R.string.intake_photo_dish_added)
    val duplicateText = stringResource(R.string.intake_photo_dish_duplicate)
    val replacedText = stringResource(R.string.intake_photo_dish_replaced)
    val invalidText = stringResource(R.string.intake_photo_dish_invalid)
    LaunchedEffect(Unit) {
        viewModel.dishEvents.collect {
            snackbar.showSnackbar(
                when (it) {
                    DishAddResult.ADDED -> addedText
                    DishAddResult.DUPLICATE -> duplicateText
                    DishAddResult.REPLACED -> replacedText
                    DishAddResult.INVALID -> invalidText
                },
            )
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (val s = state) {
            PhotoState.Idle -> if (viewModel.editingEntry || viewModel.copyMode || viewModel.dishMode || viewModel.manualMode) {
                CircularProgressIndicator()
            } else {
                Text(stringResource(R.string.intake_photo_idle), style = MaterialTheme.typography.bodyLarge)
                Button(onClick = ::launchCamera, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_photo_take)) }
                OutlinedButton(onClick = ::launchGallery, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_photo_gallery)) }
            }
            is PhotoState.Preview -> {
                PhotoImage(s.uri)
                if (provider.isNotEmpty()) {
                    Text(
                        stringResource(R.string.intake_photo_transfer_hint, provider),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(onClick = viewModel::onEstimate, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_photo_estimate)) }
                OutlinedButton(onClick = if (gallery) ::launchGallery else ::launchCamera, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.intake_photo_another))
                }
            }
            PhotoState.Loading -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.intake_photo_loading), style = MaterialTheme.typography.bodyLarge)
                    OutlinedButton(onClick = viewModel::onCancel) { Text(stringResource(R.string.intake_photo_cancel)) }
                }
            }
            is PhotoState.Error -> {
                ErrorContent(s.kind, onRetry = viewModel::onEstimate, onManual = onClose, onOpenAiSettings = onOpenAiSettings)
                s.diagnostic?.let { NanoDiagnosticContent(it) }
            }
            is PhotoState.Suggestion -> {
                SuggestionContent(s, viewModel, onEdit)
                s.diagnostic?.let { NanoDiagnosticContent(it) }
            }
        }
    }
    }
}

@Composable
private fun PhotoImage(uri: String) {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, uri) { value = loadPreviewBitmap(context, uri) }
    bitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = stringResource(R.string.intake_photo_image_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
        )
    }
}

@Composable
private fun NanoDiagnosticContent(details: String) {
    var expanded by remember(details) { mutableStateOf(false) }
    HorizontalDivider()
    OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(if (expanded) R.string.intake_photo_nano_diagnostics_hide else R.string.intake_photo_nano_diagnostics_show))
    }
    if (expanded) {
        Text(stringResource(R.string.intake_photo_nano_diagnostics), style = MaterialTheme.typography.titleMedium)
        SelectionContainer { Text(details, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun ErrorContent(kind: PhotoErrorKind, onRetry: () -> Unit, onManual: () -> Unit, onOpenAiSettings: () -> Unit) {
    Text(stringResource(errorText(kind)), style = MaterialTheme.typography.bodyLarge)
    if (kind == PhotoErrorKind.NO_KEY || kind == PhotoErrorKind.UNAVAILABLE) {
        Button(onClick = onOpenAiSettings, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_photo_to_settings)) }
    }
    OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_photo_retry)) }
    OutlinedButton(onClick = onManual, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_photo_manual)) }
}

private fun errorText(kind: PhotoErrorKind): Int = when (kind) {
    PhotoErrorKind.NO_KEY -> R.string.intake_photo_error_no_key
    PhotoErrorKind.NETWORK -> R.string.intake_photo_error_network
    PhotoErrorKind.RATE_LIMITED -> R.string.intake_photo_error_rate_limited
    PhotoErrorKind.INVALID_RESPONSE -> R.string.intake_photo_error_invalid_response
    PhotoErrorKind.UNAVAILABLE -> R.string.intake_photo_error_unavailable
    PhotoErrorKind.UNREADABLE -> R.string.intake_photo_error_unreadable
}

@Composable
private fun SuggestionContent(s: PhotoState.Suggestion, viewModel: PhotoViewModel, onEdit: () -> Unit) {
    val editable = s.composition.editable
    if (viewModel.dishMode) {
        Text(stringResource(R.string.intake_dish_page_title), style = MaterialTheme.typography.titleLarge)
    }
    if (viewModel.dishMode || viewModel.manualMode) {
        if (s.composition.components.isEmpty()) {
            Text(
                stringResource(R.string.intake_dish_page_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    OutlinedTextField(
        value = s.name,
        onValueChange = viewModel::onNameChange,
        label = { Text(stringResource(R.string.intake_photo_name_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        if (editable) {
            Text(
                stringResource(R.string.intake_photo_total_grams, s.totalGrams),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = if (s.kcalOverride == 0) "" else s.kcal.toString(),
            onValueChange = viewModel::onKcalChange,
            label = { Text(stringResource(R.string.intake_photo_kcal_label)) },
            suffix = { Text(stringResource(R.string.intake_kcal_label)) },
            textStyle = MaterialTheme.typography.headlineMedium,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
    }
    if (editable) {
        Column {
            s.composition.components.forEach { SuggestionComponentRow(it) }
        }
        HorizontalDivider()
    }
    Text(stringResource(R.string.intake_photo_portion_title), style = MaterialTheme.typography.titleSmall)
    PortionSelector(s.rows, s.composition.portion, showGrams = editable, onSelect = viewModel::onPortion)
    if (editable) {
        OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_photo_edit)) }
    } else {
        Text(
            stringResource(R.string.intake_photo_edit_fallback),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Button(onClick = viewModel::onSave, enabled = s.canSave, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_photo_save)) }
    if (!viewModel.dishMode) {
        TextButton(onClick = viewModel::onAddToDishes, enabled = s.canSave, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.intake_photo_to_dishes))
        }
    }
    val edit by viewModel.edit.collectAsStateWithLifecycle()
    edit.confirmReplaceDish?.let { dish ->
        AlertDialog(
            onDismissRequest = viewModel::onReplaceCancel,
            title = { Text(stringResource(R.string.intake_photo_replace_title, dish.name)) },
            text = { Text(stringResource(R.string.intake_photo_replace_text)) },
            confirmButton = { TextButton(onClick = viewModel::onReplaceConfirm) { Text(stringResource(R.string.intake_photo_replace_confirm)) } },
            dismissButton = { TextButton(onClick = viewModel::onReplaceCancel) { Text(stringResource(R.string.intake_photo_cancel)) } },
        )
    }
    if (viewModel.canDelete) {
        TextButton(onClick = viewModel::onDeleteRequest, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.intake_edit_delete), color = MaterialTheme.colorScheme.error)
        }
        if (edit.confirmDelete) {
            AlertDialog(
                onDismissRequest = viewModel::onDeleteCancel,
                title = { Text(stringResource(if (viewModel.dishMode) R.string.intake_dish_delete_title else R.string.intake_photo_delete_title)) },
                confirmButton = {
                    TextButton(onClick = viewModel::onDeleteConfirm) {
                        Text(stringResource(R.string.intake_edit_delete), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = viewModel::onDeleteCancel) { Text(stringResource(R.string.intake_photo_cancel)) } },
            )
        }
    }
}

@Composable
private fun SuggestionComponentRow(component: MealComponent) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Text(component.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(stringResource(R.string.intake_photo_component_grams, component.grams), style = MaterialTheme.typography.bodyMedium)
        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Text(
                stringResource(sourceLabel(component.source)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

internal fun sourceLabel(source: KcalSource): Int = when (source) {
    KcalSource.BLS -> R.string.intake_photo_source_bls
    KcalSource.AI -> R.string.intake_photo_source_ai
    KcalSource.USER -> R.string.intake_photo_source_user
}
