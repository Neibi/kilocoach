// Diese Datei zeigt die Barcode-Erfassung (Aufgabe 26b) anstelle der manuellen Felder: Hinweiszeile und „Scannen“, Ladezustand, Produktkarte (Name, kcal/100 g, Gramm, berechnete kcal,
// „Speichern“, „Zur Gerichteliste“, „Neu scannen“, „Abbrechen“) und je Fehlerfall einen Text mit „Erneut scannen“ und „Manuell eintragen“.
// Der Zustand kommt aus BarcodeViewModel, der Scanner wird hier aus der aktuellen Activity erzeugt (GmsBarcodeScanner); IntakeScreen bindet die Funktion im Reiter Foto nach „Barcode scannen“ ein und nimmt „Manuell“ bzw. das Speichern entgegen.
package de.apps.kilocoach.intake.barcode

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.R
import de.apps.kilocoach.intake.photo.DishAddResult
import de.apps.kilocoach.domain.meal.MealLimits
import de.apps.kilocoach.ui.format.formatKcal

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Scanner, falls keine Activity gefunden wird (kann nicht scannen). */
private object NoScanner : BarcodeScanner {
    override suspend fun scan(): ScanResult = ScanResult.Unavailable
}

@Composable
fun BarcodeEntry(
    viewModel: BarcodeViewModel,
    date: LogicalDate,
    snackbarHost: SnackbarHostState,
    onManual: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    val scan = { viewModel.onScan(activity?.let(::GmsBarcodeScanner) ?: NoScanner) }
    val manual = { viewModel.onReset(); onManual() }

    val currentOnSaved by rememberUpdatedState(onSaved)
    val addedText = stringResource(R.string.intake_photo_dish_added)
    val duplicateText = stringResource(R.string.intake_photo_dish_duplicate)
    LaunchedEffect(viewModel) {
        viewModel.saved.collect { currentOnSaved() }
    }
    LaunchedEffect(viewModel, addedText, duplicateText) {
        viewModel.dishEvents.collect { result ->
            snackbarHost.showSnackbar(if (result == DishAddResult.ADDED) addedText else duplicateText)
        }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (val s = state) {
            BarcodeState.Idle, BarcodeState.Scanning -> {
                Text(stringResource(R.string.intake_barcode_hint), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = scan, enabled = s == BarcodeState.Idle, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.intake_barcode_scan))
                }
            }
            BarcodeState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator()
                Text(stringResource(R.string.intake_barcode_loading))
            }
            is BarcodeState.Card -> CardContent(s.card, viewModel, date, onRescan = scan)
            is BarcodeState.Error -> {
                Text(stringResource(errorText(s.kind)), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                Button(onClick = scan, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_barcode_rescan)) }
                OutlinedButton(onClick = manual, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_photo_manual)) }
            }
        }
    }
}

private fun errorText(kind: BarcodeError): Int = when (kind) {
    BarcodeError.SCANNER_UNAVAILABLE -> R.string.intake_barcode_error_scanner
    BarcodeError.NOT_FOUND -> R.string.intake_barcode_error_not_found
    BarcodeError.NETWORK -> R.string.intake_barcode_error_network
    BarcodeError.UNAVAILABLE -> R.string.intake_barcode_error_unavailable
}

@Composable
private fun CardContent(card: ProductCard, viewModel: BarcodeViewModel, date: LogicalDate, onRescan: () -> Unit) {
    OutlinedTextField(
        value = card.name,
        onValueChange = viewModel::onNameChange,
        label = { Text(stringResource(R.string.intake_barcode_name_label)) },
        singleLine = true,
        isError = card.name.isBlank(),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = card.kcalPer100gText,
        onValueChange = viewModel::onKcalPer100gChange,
        label = { Text(stringResource(R.string.intake_barcode_kcal100_label)) },
        supportingText = {
            if (card.kcalPer100g == null) Text(stringResource(R.string.intake_barcode_kcal100_error, MealLimits.MAX_KCAL_PER_100G))
        },
        isError = card.kcalPer100g == null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = card.gramsText,
        onValueChange = viewModel::onGramsChange,
        label = { Text(stringResource(R.string.intake_barcode_grams_label)) },
        supportingText = {
            if (card.grams == null) Text(stringResource(R.string.intake_barcode_grams_error, MealLimits.MAX_COMPONENT_GRAMS))
        },
        isError = card.grams == null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        card.kcal?.let { formatKcal(it) } ?: stringResource(R.string.intake_barcode_kcal_total_empty),
        style = MaterialTheme.typography.titleLarge,
    )
    Button(onClick = { viewModel.onSave(date) }, enabled = card.canSave, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.intake_photo_save))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        TextButton(onClick = viewModel::onAddToDishes, enabled = card.canSave) { Text(stringResource(R.string.intake_photo_to_dishes)) }
        TextButton(onClick = onRescan) { Text(stringResource(R.string.intake_barcode_rescan_new)) }
        TextButton(onClick = viewModel::onReset) { Text(stringResource(R.string.intake_photo_cancel)) }
    }
}
