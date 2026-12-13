// Diese Datei zeigt die Erfassung: Titel „Mahlzeiten“, gemeinsame Datumsleiste (core-ui DayNavigator) mit Datumsauswahl, Schaltfläche „Tagescheck“ rechts in der Datumszeile (onOpenDayCheck), je nach Modus Eingabefelder (manuell), Gerichteliste, den Reiter Getränke (Slot drinksTab, D-101) oder die zwei Foto-Buttons (Aufgabe 26, öffnen den Foto-Graphen über onOpenPhoto) plus „Barcode scannen“ (BarcodeEntry, 26b, im Reiter Foto), Tagessumme und Tagesliste (Herkunftssymbol links, Name, kcal und ein + für den Nachschlag außer bei Getränken, keine Uhrzeit; D-113), beide nur im Modus „Manuell" (26d). Ein Tipp auf einen Eintrag mit Komposition öffnet über onOpenPhotoEntry den Foto-Graphen im Bearbeiten-Modus (26c, 36b); onOpenCopyEntry öffnet die Vorschlag-Seite im Kopier-Modus (+ an Einträgen mit Zutaten, D-113); onOpenDish öffnet die Gericht-Seite (36b); „Mit Zutaten erfassen“ im Modus „Manuell“ öffnet über onOpenManual die Zutaten-Seite (D-105).
// Alle Werte kommen fertig aus IntakeViewModel und DishListViewModel (Gerichte); hier wird nur angezeigt. Tippen auf einen Eintrag öffnet EntryEditDialog,
// nach dem Löschen erscheint eine Snackbar mit „Rückgängig“. Erreichbar über den Tab „Erfassen“ (IntakeGraph).
package de.apps.kilocoach.intake

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.dishes.DishEditDialog
import de.apps.kilocoach.intake.dishes.DishList
import de.apps.kilocoach.intake.barcode.BarcodeEntry
import de.apps.kilocoach.intake.barcode.BarcodeViewModel
import de.apps.kilocoach.intake.dishes.DishListViewModel
import de.apps.kilocoach.ui.components.DayNavigator
import de.apps.kilocoach.ui.components.DayPickerDialog
import de.apps.kilocoach.ui.components.KcalText
import de.apps.kilocoach.ui.format.formatKcal

/** Alle Reiter des Mahlzeiten-Tabs. */
private val availableInputModes = InputMode.entries

@Composable
fun IntakeScreen(
    viewModel: IntakeViewModel,
    dishViewModel: DishListViewModel,
    barcodeViewModel: BarcodeViewModel,
    /** Öffnet die Foto-Erfassung für den gewählten Tag; `gallery` = Galerie statt Kamera. */
    onOpenPhoto: (date: LogicalDate, gallery: Boolean) -> Unit = { _, _ -> },
    /** Öffnet einen gespeicherten Foto-Eintrag mit Bestandteilen zum Bearbeiten (26c). */
    onOpenPhotoEntry: (entryId: String, date: LogicalDate) -> Unit = { _, _ -> },
    /** Öffnet die Vorschlag-Seite im Kopier-Modus (D-113): „Speichern“ legt einen neuen Eintrag an. */
    onOpenCopyEntry: (entryId: String, date: LogicalDate) -> Unit = { _, _ -> },
    /** Öffnet die Gericht-Seite (36b): [dishId] = bestehendes Gericht (`null` = neues), [name] vorbelegt. */
    onOpenDish: (dishId: String?, name: String) -> Unit = { _, _ -> },
    /** Öffnet „Mit Zutaten erfassen“ (D-105) für den gewählten Tag mit dem Namen aus dem Eingabefeld. */
    onOpenManual: (date: LogicalDate, name: String) -> Unit = { _, _ -> },
    /** Öffnet den Tagescheck des gewählten Tages. */
    onOpenDayCheck: (LogicalDate) -> Unit = {},
    /** Anfangs-Reiter aus der Route (`null` = Manuell); gilt nur beim ersten Anzeigen. */
    initialMode: InputMode? = null,
    /** Inhalt des Reiters Getränke für den gewählten Tag (IntakeGraph liefert DrinksTab). */
    drinksTab: @Composable (LogicalDate) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dishState by dishViewModel.state.collectAsStateWithLifecycle()
    val snackbarHost = remember { SnackbarHostState() }
    val nameFocus = remember { FocusRequester() }
    var mode by rememberSaveable { mutableStateOf(initialMode(initialMode)) }
    var showBarcode by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = mode == InputMode.PHOTO && showBarcode) {
        barcodeViewModel.onReset()
        showBarcode = false
    }
    var showPicker by remember { mutableStateOf(false) }

    val currentOpenPhotoEntry by rememberUpdatedState(onOpenPhotoEntry)
    LaunchedEffect(viewModel) {
        viewModel.openPhotoEntry.collect { currentOpenPhotoEntry(it.id, it.logicalDate) }
    }
    val currentOpenCopyEntry by rememberUpdatedState(onOpenCopyEntry)
    LaunchedEffect(viewModel) {
        viewModel.openCopyEntry.collect { currentOpenCopyEntry(it.id, it.logicalDate) }
    }
    val currentOpenDish by rememberUpdatedState(onOpenDish)
    LaunchedEffect(dishViewModel) {
        dishViewModel.openDish.collect { currentOpenDish(it.dishId, it.name) }
    }
    LaunchedEffect(state.focusNameTick) {
        if (state.focusNameTick > 0) nameFocus.requestFocus()
    }
    val deletedText = stringResource(R.string.intake_deleted)
    val undoText = stringResource(R.string.intake_undo)
    LaunchedEffect(state.deleted) {
        if (state.deleted == null) return@LaunchedEffect
        val result = snackbarHost.showSnackbar(deletedText, undoText, duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) viewModel.onUndoDelete() else viewModel.onDeletedDismissed()
    }

    val addedText = stringResource(R.string.intake_dish_added)
    LaunchedEffect(dishState.added) {
        if (dishState.added == null) return@LaunchedEffect
        val result = snackbarHost.showSnackbar(addedText, undoText, duration = SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) dishViewModel.onUndoAdd() else dishViewModel.onAddedDismissed()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val date = state.date
            if (date == null) return@Column
            Text(stringResource(R.string.intake_title_meals), style = MaterialTheme.typography.headlineSmall)
            DayNavigator(
                date = date.value,
                isToday = state.isToday,
                canGoBack = state.canGoBack,
                canGoForward = state.canGoForward,
                onPrevious = viewModel::onPreviousDay,
                onNext = viewModel::onNextDay,
                onPick = { showPicker = true },
                trailing = { OutlinedButton(onClick = { onOpenDayCheck(date) }) { Text(stringResource(R.string.intake_open_daycheck)) } },
            )
            InputModeSwitch(availableInputModes, mode, onSelect = { mode = it; showBarcode = false })
            if (mode == InputMode.LIST) {
                DishList(
                    favorites = dishState.favorites,
                    others = dishState.others,
                    search = dishState.search,
                    onSearchChange = dishViewModel::onSearchChange,
                    onToggleFavorite = dishViewModel::onToggleFavorite,
                    onDishClick = { dishViewModel.onDishClick(it, date) },
                    onEdit = dishViewModel::onEditDish,
                    onNew = dishViewModel::onNewDish,
                    modifier = Modifier.weight(1f),
                )
            } else if (mode == InputMode.DRINKS) {
                Column(Modifier.weight(1f)) { drinksTab(date) }
            } else if (mode == InputMode.PHOTO && showBarcode) {
                BarcodeEntry(
                    viewModel = barcodeViewModel,
                    date = date,
                    snackbarHost = snackbarHost,
                    onManual = { showBarcode = false; mode = InputMode.MANUAL },
                    onSaved = { showBarcode = false; mode = InputMode.MANUAL },
                    modifier = Modifier.weight(1f),
                )
            } else if (mode == InputMode.PHOTO) {
                Button(onClick = { onOpenPhoto(date, false) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.intake_photo_take))
                }
                OutlinedButton(onClick = { onOpenPhoto(date, true) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.intake_photo_gallery))
                }
                OutlinedButton(onClick = { showBarcode = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.intake_photo_barcode))
                }
            } else {
                EntryFields(
                    name = state.name,
                    kcalText = state.kcalText,
                    errors = state.errors,
                    onNameChange = viewModel::onNameChange,
                    onKcalChange = viewModel::onKcalChange,
                    onDone = viewModel::onAdd,
                    nameModifier = Modifier.focusRequester(nameFocus),
                )
                Button(onClick = viewModel::onAdd, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.intake_add)) }
                OutlinedButton(onClick = { onOpenManual(date, state.name) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.intake_manual_with_components))
                }
            }
            if (mode == InputMode.MANUAL) {
                Text(
                    stringResource(R.string.intake_sum, formatKcal(state.sumKcal)),
                    style = MaterialTheme.typography.titleMedium,
                )
                HorizontalDivider()
                if (state.entries.isEmpty()) {
                    Text(stringResource(R.string.intake_empty), style = MaterialTheme.typography.bodyMedium)
                }
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(state.entries, key = { it.id }) { entry ->
                        ListItem(
                            modifier = Modifier.clickable { viewModel.onEntryClick(entry) },
                            leadingContent = { OriginIcon(entry.originIcon(state.dishOrigins)) },
                            headlineContent = { Text(entry.name) },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    KcalText(entry.kcal)
                                    if (entry.canRepeat) {
                                        IconButton(onClick = { viewModel.onRepeatClick(entry) }, modifier = Modifier.size(36.dp)) {
                                            Icon(
                                                painterResource(R.drawable.ic_add),
                                                contentDescription = stringResource(R.string.intake_repeat_cd, entry.name),
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    state.edit?.let { edit ->
        EntryEditDialog(
            state = edit,
            onNameChange = viewModel::onEditNameChange,
            onKcalChange = viewModel::onEditKcalChange,
            onSave = viewModel::onEditSave,
            onDelete = viewModel::onEditDelete,
            onAddToDishes = viewModel::onEditAddToDishes,
            onDismiss = viewModel::onEditDismiss,
        )
    }
    state.repeat?.let { repeat ->
        RepeatDialog(
            state = repeat,
            onNameChange = viewModel::onRepeatNameChange,
            onKcalChange = viewModel::onRepeatKcalChange,
            onConfirm = viewModel::onRepeatConfirm,
            onDismiss = viewModel::onRepeatDismiss,
        )
    }
    dishState.edit?.let { edit ->
        DishEditDialog(
            state = edit,
            onNameChange = dishViewModel::onNameChange,
            onKcalChange = dishViewModel::onKcalChange,
            onSave = dishViewModel::onSave,
            onDeleteRequest = dishViewModel::onDeleteRequest,
            onDeleteConfirm = dishViewModel::onDeleteConfirm,
            onDeleteCancel = dishViewModel::onDeleteCancel,
            onEditWithComponents = dishViewModel::onEditWithComponents,
            onDismiss = dishViewModel::onDismiss,
        )
    }
    val current = state.date
    if (showPicker && current != null) {
        DayPickerDialog(
            current = current.value,
            min = state.minDate?.value,
            max = state.maxDate?.value,
            onSelect = { viewModel.onDateSelected(LogicalDate(it)); showPicker = false },
            onDismiss = { showPicker = false },
        )
    }
}
