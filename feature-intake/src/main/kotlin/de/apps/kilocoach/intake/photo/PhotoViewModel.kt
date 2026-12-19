// Diese Datei ist das ViewModel der Foto-Erfassung (Aufgabe 26, D-56 bis D-59): Aufnahme/Auswahl, Vorschau, Schätzung über CalorieEstimator,
// BLS-Abgleich (ResolveComponents), Vorschlag als MealComposition mit Portionsregler und überschreibbarem kcal-Wert und Speichern über AddManualIntake (PHOTO_AI, inklusive Komposition).
// Mit entryId (Aufgabe 26c, D-90) lädt es stattdessen einen gespeicherten Foto-Eintrag aus dem IntakeRepository, speichert über UpdatePhotoIntake und kann ihn löschen. „Zur Gerichteliste“ (Aufgabe 26d) legt Name und kcal des Vorschlags über SaveDish (dishes) als Gericht an und meldet das Ergebnis als einmaliges DishAddResult.
// Mit dishMode (Aufgabe 36b, D-104) ist es die Gericht-Seite: Es lädt ein Gericht (bzw. eine leere Komposition) aus dem DishRepository, speichert über SaveDish mit rebased()-Komposition und löscht das Gericht; „Zur Gerichteliste“ im Foto-Vorschlag speichert die Komposition mit und fragt bei einer Dublette „Gericht ersetzen?“ (EditState.confirmReplaceDish).
// Mit manualMode (D-105, „Mit Zutaten erfassen“) startet es wie ein neues Gericht mit leerer Komposition, speichert aber einen MANUAL-Eintrag mit Komposition am Tag.
// Mit copyOf (D-113, Nachschlag über das + der Tagessumme) lädt es den Eintrag wie beim Bearbeiten (Portion wie beim Original), „Speichern“ legt aber über RepeatIntake einen neuen Eintrag an und das Original bleibt. Gerichte aus „Zur Gerichteliste“ tragen eine Herkunft: Foto → PHOTO, manueller Modus → MANUAL, sonst nach der Quelle des geladenen Eintrags.
// Es ist Android-frei (Bild lesen, BLS-Abgleich auf IO und Uri-Bau kommen als Lambdas aus PhotoCapture.kt); PhotoEntryScreen zeigt den Zustand. Es hängt am Foto-Graphen (IntakeGraph), damit die Bearbeiten-Seite (26a, photo/edit) denselben Zustand ändert; dazu kommen Edit-Zustand (EditState) und BLS-Suche über FoodCatalog.
package de.apps.kilocoach.intake.photo

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.apps.kilocoach.aiestimation.CalorieEstimator
import de.apps.kilocoach.aiestimation.EstimateError
import de.apps.kilocoach.aiestimation.EstimateResult
import de.apps.kilocoach.domain.food.FoodCatalog
import de.apps.kilocoach.domain.food.FoodItem
import de.apps.kilocoach.domain.intake.AddManualIntake
import de.apps.kilocoach.domain.intake.IntakeLimits
import de.apps.kilocoach.domain.intake.IntakeValidator
import de.apps.kilocoach.domain.intake.RepeatIntake
import de.apps.kilocoach.domain.intake.UpdatePhotoIntake
import de.apps.kilocoach.domain.meal.ComponentEdit
import de.apps.kilocoach.domain.meal.KcalSource
import de.apps.kilocoach.domain.meal.MealComponent
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.meal.MealEstimate
import de.apps.kilocoach.domain.meal.MealLimits
import de.apps.kilocoach.domain.meal.Nutrition
import de.apps.kilocoach.domain.meal.PortionChoice
import de.apps.kilocoach.domain.meal.PortionFactors
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.DishRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.intake.IntakeError
import de.apps.kilocoach.domain.intake.IntakeField
import de.apps.kilocoach.intake.dishes.SaveDish
import de.apps.kilocoach.intake.dishes.SaveDishResult
import de.apps.kilocoach.intake.dishes.toDishOrigin
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/** Fehlerarten der Foto-Schätzung; der Screen ordnet jeder einen eigenen deutschen Text zu. */
enum class PhotoErrorKind { NO_KEY, NETWORK, RATE_LIMITED, INVALID_RESPONSE, UNAVAILABLE, UNREADABLE }

/** Eine Stufe des Portionsreglers mit den Werten, die sich ergeben, wenn sie jetzt gewählt würde (gerechnet von [MealComposition]). */
data class PortionRow(val choice: PortionChoice, val grams: Int, val kcal: Int)

sealed interface PhotoState {
    /** Noch kein Foto (Kamera/Galerie wird gestartet oder wurde verworfen). */
    data object Idle : PhotoState

    /** Foto da, noch nicht geschätzt; [uri] ist die Content-Uri zum Anzeigen. */
    data class Preview(val uri: String) : PhotoState

    data object Loading : PhotoState

    data class Error(val kind: PhotoErrorKind, val diagnostic: String? = null) : PhotoState

    /**
     * Editierbarer Vorschlag. [kcalOverride] ist der von Hand eingegebene kcal-Wert (0 = Feld geleert, nicht speicherbar);
     * Regler und Bearbeiten (26a) setzen ihn zurück auf `null`. [factors] sind die Portionsfaktoren zum Zeitpunkt der Schätzung (D-57).
     */
    data class Suggestion(
        val composition: MealComposition,
        val name: String,
        val kcalOverride: Int? = null,
        val factors: PortionFactors = PortionFactors(),
        val diagnostic: String? = null,
    ) : PhotoState {
        val kcal: Int get() = kcalOverride ?: composition.kcal()
        val totalGrams: Int get() = composition.totalGrams
        val canSave: Boolean
            get() = (kcalOverride?.let { it in IntakeLimits.MIN_KCAL_PER_ENTRY..IntakeLimits.MAX_KCAL_PER_ENTRY } ?: composition.canSave) &&
                IntakeValidator.validate(name, kcal.toString()).input != null

        /** Werte je Stufe klein/mittel/groß, ausgehend vom aktuellen Stand (Rechnung nur in [MealComposition.applyPortion]). */
        val rows: List<PortionRow>
            get() = listOf(PortionChoice.SMALL, PortionChoice.MEDIUM, PortionChoice.LARGE).map {
                val c = composition.applyPortion(it, factors)
                PortionRow(it, c.totalGrams, c.kcal())
            }
    }
}

/** Im Hinzufügen-Modus gewählte Zutat, die noch auf gültige Gramm wartet und dann über onSheetAdd hinzugefügt wird. */
data class ChosenFood(val name: String, val kcalPer100g: Double, val source: KcalSource, val blsCode: String? = null)

/**
 * Zustand des Sheets „Lebensmittel wählen“: [componentId] = Bestandteil, den es ändert, `null` = Hinzufügen-Modus.
 * [query] ist der Suchtext (im Hinzufügen-Modus bei eigenem Wert zugleich der Name), [results] die Treffer.
 * Im Hinzufügen-Modus ist [chosen] die Wahl ohne gültige Gramm (sonst wird sofort hinzugefügt).
 */
data class FoodSheetState(
    val componentId: String?,
    val query: String,
    val results: List<FoodItem> = emptyList(),
    val kcalText: String = "",
    val gramsText: String = "",
    val chosen: ChosenFood? = null,
) {
    val adding: Boolean get() = componentId == null
    val grams: Int? get() = gramsText.toIntOrNull()?.takeIf { it in MealLimits.MIN_COMPONENT_GRAMS..MealLimits.MAX_COMPONENT_GRAMS }
    val ownKcal: Int? get() = kcalText.toIntOrNull()?.takeIf { it in 0..MealLimits.MAX_KCAL_PER_100G }

    /** „Übernehmen“ mit eigenem Wert: gültiger kcal-Wert, beim Hinzufügen zusätzlich ein Name. */
    val canApplyOwn: Boolean get() = ownKcal != null && (!adding || query.isNotBlank())

    /** „Hinzufügen“ ist mit Wahl und gültigen Gramm möglich. */
    val canAdd: Boolean get() = chosen != null && grams != null

    /** Live-Hinweis „= N kcal“ aus der Domain-Formel, `null` ohne gültige Gramm. */
    val kcalHint: Int? get() = chosen?.let { c -> grams?.let { Nutrition.kcalFor(it, c.kcalPer100g).roundToInt() } }
}

/** Zustand der Bearbeiten-Seite außerhalb der Komposition: Kappungshinweise (je Bestandteil-Id, Grenze und Gesamtgewicht), Sheet und Stand für „Rückgängig“ nach „Zurücksetzen“. */
data class EditState(
    val clamped: Map<String, ClampHint> = emptyMap(),
    val sheet: FoodSheetState? = null,
    val undo: MealComposition? = null,
    val confirmDelete: Boolean = false,
    /** Gleichnamiges Gericht, das „Zur Gerichteliste“ ersetzen würde; gesetzt = Dialog „Gericht ersetzen?“ (D-104). */
    val confirmReplaceDish: Dish? = null,
)

/** R2: Der Wert wurde auf [max] gekappt, solange das Gesamtgewicht [total] ist. */
data class ClampHint(val max: Int, val total: Int)

/** Einmalige Ereignisse für den Screen. */
enum class PhotoEvent {
    /** Eintrag gespeichert: den Foto-Graphen verlassen (zurück zur Mahlzeiten-Liste des Tages). */
    SAVED,

    /** Aufnahme/Auswahl ohne Foto abgebrochen: zurück. */
    CLOSE,
}

/** Ergebnis von „Zur Gerichteliste“ (einmaliges Ereignis für die Snackbar). */
/** [REPLACED] = bestehendes Gericht ersetzt, [INVALID] = Eingabe nicht speicherbar (Gericht-Seite). */
enum class DishAddResult { ADDED, DUPLICATE, REPLACED, INVALID }

class PhotoViewModel(
    private val date: suspend () -> LogicalDate,
    private val estimator: CalorieEstimator,
    private val resolveComponents: suspend (MealEstimate) -> List<MealComponent>?,
    private val addManualIntake: AddManualIntake,
    private val updatePhotoIntake: UpdatePhotoIntake,
    private val intakeRepository: IntakeRepository,
    private val readFactors: suspend () -> PortionFactors,
    private val providerName: suspend () -> String,
    private val onDevice: suspend () -> Boolean = { false },
    private val readImage: suspend (String) -> ByteArray,
    private val tempStore: TempPhotoStore,
    private val foodCatalog: FoodCatalog,
    private val saveDish: SaveDish,
    private val saved: SavedStateHandle = SavedStateHandle(),
    /** Bearbeiten-Modus (26c): Id des gespeicherten Foto-Eintrags am Tag [date]; `null` = neue Aufnahme. */
    private val entryId: String? = null,
    private val dishRepository: DishRepository,
    /** Gericht-Modus (36b, D-104): die Seite zeigt ein Gericht ([dishId], `null` = neues mit [dishName]) statt eines Fotos. */
    val dishMode: Boolean = false,
    private val dishId: String? = null,
    private val dishName: String = "",
    /** Manueller Modus (D-105): wie ein neues Gericht mit leerer Komposition ([dishName]), „Speichern“ legt aber einen MANUAL-Eintrag am Tag an. */
    val manualMode: Boolean = false,
    private val repeatIntake: RepeatIntake,
    /** Kopier-Modus (D-113): Id des Eintrags am Tag [date], dessen Kopie „Speichern“ als neuen Eintrag anlegt; `null` = aus. */
    private val copyOf: String? = null,
) : ViewModel() {
    /** `true` im Kopier-Modus (Nachschlag): wie das Bearbeiten, aber „Speichern“ legt einen neuen Eintrag an. */
    val copyMode: Boolean = copyOf != null
    /** `true` im Bearbeiten-Modus: „Speichern“ ändert den Eintrag, „Löschen“ ist möglich, Kamera und Hinweiszeile entfallen. */
    val editingEntry: Boolean = entryId != null
    /** `true`, wenn die Seite einen gespeicherten Eintrag bzw. ein bestehendes Gericht zeigt (dann gibt es „Löschen“). */
    val canDelete: Boolean = entryId != null || (dishMode && dishId != null)
    private var loadedEntry: IntakeEntry? = null
    private var loadedDish: Dish? = null

    private val _state = MutableStateFlow<PhotoState>(PhotoState.Idle)
    val state: StateFlow<PhotoState> = _state.asStateFlow()

    private val _provider = MutableStateFlow("")

    /** Anbieter des aktiven Modells für die Hinweiszeile „Das Foto wird … übertragen“; leer bei einem Gerätemodell (Nano, D-94), dann entfällt die Zeile. */
    val provider: StateFlow<String> = _provider.asStateFlow()

    private val _edit = MutableStateFlow(EditState())
    val edit: StateFlow<EditState> = _edit.asStateFlow()
    private val searchQuery = MutableStateFlow("")

    private val eventChannel = Channel<PhotoEvent>(Channel.BUFFERED)
    val events: Flow<PhotoEvent> = eventChannel.receiveAsFlow()

    private val dishChannel = Channel<DishAddResult>(Channel.BUFFERED)
    val dishEvents: Flow<DishAddResult> = dishChannel.receiveAsFlow()

    private var job: Job? = null
    private var addingDish = false
    private var saving = false
    private var imageBytes: ByteArray? = null

    /** Temp-Datei des aktuellen Fotos (nur bei Kamera-Aufnahme); wird nach der Schätzung gelöscht. */
    private var photoFile: File? = saved.get<String>(KEY_PHOTO_FILE)?.let(::File)

    /** Temp-Datei einer laufenden Aufnahme, solange die Kamera offen ist. */
    private var pendingFile: File? = saved.get<String>(KEY_PENDING_FILE)?.let(::File)

    init {
        val uri = saved.get<String>(KEY_PHOTO_URI)
        val file = photoFile
        if (entryId != null) {
            viewModelScope.launch { loadEntry(entryId) }
        } else if (copyOf != null) {
            viewModelScope.launch { loadEntry(copyOf) }
        } else if (dishMode || manualMode) {
            viewModelScope.launch { loadDish() }
        } else if (uri != null && (file == null || file.exists())) {
            _state.value = PhotoState.Preview(uri)
        } else {
            forgetPhoto()
        }
        viewModelScope.launch { _provider.value = currentProvider() }
        viewModelScope.launch { observeSearch() }
    }

    /** Lädt den Eintrag (über den Tag [date]); fehlt er oder hat er keine Komposition, geht es zurück ([PhotoEvent.CLOSE]). */
    private suspend fun loadEntry(id: String) {
        val entry = runCatching { intakeRepository.observeDay(date()).first().firstOrNull { it.id == id } }.getOrNull()
        val composition = entry?.composition
        if (entry == null || composition == null) {
            eventChannel.send(PhotoEvent.CLOSE)
            return
        }
        loadedEntry = entry
        val factors = runCatching { readFactors() }.getOrDefault(PortionFactors())
        _state.value = PhotoState.Suggestion(
            composition,
            entry.name,
            kcalOverride = entry.kcal.takeIf { it != composition.kcal() },
            factors = factors,
        )
    }

    /** Gericht-Modus: lädt das Gericht ([dishId]) oder startet mit einer leeren Komposition (ein einfaches Gericht mit seinen kcal, D-112); ein fehlendes Gericht schließt die Seite. */
    private suspend fun loadDish() {
        val dish = dishId?.let { id -> runCatching { dishRepository.observeAll().first().firstOrNull { it.id == id } }.getOrNull() }
        if (dishId != null && dish == null) {
            eventChannel.send(PhotoEvent.CLOSE)
            return
        }
        loadedDish = dish
        val stored = dish?.composition
        val composition = stored ?: MealComposition.empty(dish?.name ?: dishName)
        val factors = runCatching { readFactors() }.getOrDefault(PortionFactors())
        _state.value = PhotoState.Suggestion(
            composition,
            dish?.name ?: dishName,
            // Ein einfaches Gericht behält seine kcal als Override, bis die erste Zutat sie ersetzt (D-112).
            kcalOverride = dish?.kcal?.takeIf { stored == null || it != composition.kcal() },
            factors = factors,
        )
    }

    /** Suche mit 300 ms Entprellung; leerer Text ergibt keine Treffer. Ergebnisse gelten nur, solange das Sheet offen ist. */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private suspend fun observeSearch() {
        searchQuery.debounce(SEARCH_DEBOUNCE_MS).mapLatest { q ->
            if (q.isBlank()) emptyList() else runCatching { foodCatalog.search(q.trim()) }.getOrDefault(emptyList())
        }.collect { results -> _edit.update { e -> e.copy(sheet = e.sheet?.copy(results = results)) } }
    }

    /** `true` genau einmal: der Screen startet dann die Kamera bzw. die Galerie automatisch (überlebt Rotation und Prozesstod). */
    fun consumeAutoLaunch(): Boolean {
        if (editingEntry || copyMode || dishMode || manualMode || saved.get<Boolean>(KEY_LAUNCHED) == true || _state.value !is PhotoState.Idle) return false
        saved[KEY_LAUNCHED] = true
        return true
    }

    /** Neue Temp-Datei für die Kamera; ein bereits angezeigtes Foto bleibt, bis die Aufnahme gelingt. */
    fun newCaptureFile(): File {
        pendingFile?.let(tempStore::delete)
        return tempStore.newFile().also {
            pendingFile = it
            saved[KEY_PENDING_FILE] = it.path
        }
    }

    /** Die Datei der laufenden Aufnahme (für die Uri-Berechnung im Screen nach dem Ergebnis). */
    fun capturedFile(): File? = pendingFile

    /** Kamera lieferte ein Foto; [uri] ist die FileProvider-Uri der [capturedFile]. */
    fun onCaptured(uri: String) {
        val file = pendingFile ?: return
        discardPhoto()
        pendingFile = null
        saved.remove<String>(KEY_PENDING_FILE)
        photoFile = file
        saved[KEY_PHOTO_FILE] = file.path
        showPreview(uri)
    }

    /** Galerie lieferte [uri] (`null` = abgebrochen). */
    fun onPicked(uri: String?) {
        if (uri == null) {
            onNoPhoto()
            return
        }
        discardPhoto()
        showPreview(uri)
    }

    /** Kamera abgebrochen. */
    fun onCaptureCancelled() {
        pendingFile?.let(tempStore::delete)
        pendingFile = null
        saved.remove<String>(KEY_PENDING_FILE)
        onNoPhoto()
    }

    private suspend fun currentProvider(): String = if (onDevice()) "" else providerName()

    /** Ohne bereits vorhandenes Foto geht es zurück, sonst bleibt die Vorschau. */
    private fun onNoPhoto() {
        if (_state.value is PhotoState.Idle) eventChannel.trySend(PhotoEvent.CLOSE)
    }

    /** „Kalorien schätzen“ bzw. „Erneut versuchen“ (mit den schon gelesenen Bytes, falls vorhanden). */
    fun onEstimate() {
        val uri = (_state.value as? PhotoState.Preview)?.uri ?: saved.get<String>(KEY_PHOTO_URI)
        if (job?.isActive == true || (uri == null && imageBytes == null)) return
        _state.value = PhotoState.Loading
        job = viewModelScope.launch {
            try {
                _provider.value = currentProvider()
                val bytes = imageBytes ?: try {
                    readImage(requireNotNull(uri)).also { imageBytes = it }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.value = PhotoState.Error(PhotoErrorKind.UNREADABLE)
                    return@launch
                }
                _state.value = when (val result = estimator.estimate(bytes)) {
                    is EstimateResult.Failure -> PhotoState.Error(result.error.toKind(), result.diagnostic)
                    is EstimateResult.Success -> {
                        val factors = readFactors()
                        val composition = MealComposition.fromEstimate(result.estimate, resolveComponents(result.estimate))
                        PhotoState.Suggestion(composition, composition.name, factors = factors, diagnostic = result.diagnostic)
                    }
                }
            } finally {
                deletePhotoFile()
            }
        }
    }

    /** „Abbrechen“ während der Schätzung: Anfrage beenden und Temp-Datei löschen; ohne Datei (Galerie) zurück zur Vorschau, sonst zur Auswahl. */
    fun onCancel() {
        if (_state.value !is PhotoState.Loading) return
        val hadFile = photoFile != null
        job?.cancel()
        deletePhotoFile()
        val uri = saved.get<String>(KEY_PHOTO_URI)
        if (hadFile || uri == null) {
            forgetPhoto()
            _state.value = PhotoState.Idle
        } else {
            _state.value = PhotoState.Preview(uri)
        }
    }

    fun onNameChange(text: String) = updateSuggestion { it.copy(name = text) }

    /** Von Hand eingegebener kcal-Wert; nur Ziffern, leer = 0 (nicht speicherbar). */
    fun onKcalChange(text: String) {
        val value = text.filter(Char::isDigit).take(5).toIntOrNull() ?: 0
        updateSuggestion { it.copy(kcalOverride = value) }
    }

    /** Portionsregler (D-57); der gerechnete Wert gilt wieder statt der Eingabe. */
    fun onPortion(choice: PortionChoice) = updateComposition { it.applyPortion(choice, factorsOrDefault()) }

    /** Alle Änderungen an der Zusammensetzung laufen hierüber (Regler und Bearbeiten-Seite); die kcal-Eingabe entfällt dabei. */
    private fun updateComposition(transform: (MealComposition) -> MealComposition) =
        updateSuggestion { it.copy(composition = transform(it.composition), kcalOverride = null) }

    /** Wie [updateComposition]; Kappungshinweise verfallen, außer dem der Operation selbst ([hint] erhält den neuen Stand). */
    private fun editComposition(hintFor: String? = null, op: (MealComposition) -> ComponentEdit) {
        var hint: ClampHint? = null
        updateComposition {
            val r = op(it)
            hint = r.clampedTo?.let { max -> ClampHint(max, r.composition.totalGrams) }
            r.composition
        }
        _edit.update { it.copy(clamped = if (hintFor != null && hint != null) mapOf(hintFor to hint!!) else emptyMap()) }
    }

    private fun editPlain(op: (MealComposition) -> MealComposition) = editComposition { ComponentEdit(op(it), null) }

    /** R1–R3: Gramm eines Bestandteils (Eingabe gilt erst nach Fokusverlust bzw. „Fertig“, das erledigt der Screen). */
    fun onComponentGrams(id: String, grams: Int) = editComposition(id) { it.setComponentGrams(id, grams) }

    /** R4: Gesamtgewicht. */
    fun onTotalGrams(grams: Int) = editPlain { it.setTotalGrams(grams) }

    /** R5. */
    fun onToggleLock(id: String) = editPlain { it.toggleLock(id) }

    /** D-102: Schloss am Gesamtgewicht umschalten (Werte springen nicht, nicht gespeichert). */
    fun onToggleTotalLock() = editPlain { it.toggleTotalLock() }

    /** R6: Löschen (der letzte Bestandteil bleibt, das prüft die Domain). */
    fun onRemoveComponent(id: String) = editPlain { it.removeComponent(id) }

    /** R9: zurück auf die KI-Schätzung; der Stand davor bleibt für [onUndoReset]. */
    fun onReset() {
        val before = (_state.value as? PhotoState.Suggestion)?.composition ?: return
        editPlain { it.reset() }
        _edit.update { it.copy(undo = before) }
    }

    fun onUndoReset() {
        val before = _edit.value.undo ?: return
        editPlain { before }
        _edit.update { it.copy(undo = null) }
    }

    fun onUndoDismissed() = _edit.update { it.copy(undo = null) }

    /** Öffnet das Sheet für [componentId] (`null` = Hinzufügen); der Suchtext ist mit dem Namen vorbelegt. */
    fun onOpenFoodSheet(componentId: String?) {
        val name = (_state.value as? PhotoState.Suggestion)?.composition?.components?.firstOrNull { it.id == componentId }?.name.orEmpty()
        _edit.update { it.copy(sheet = FoodSheetState(componentId, name)) }
        searchQuery.value = name
    }

    fun onSheetQuery(text: String) {
        _edit.update { e -> e.copy(sheet = e.sheet?.copy(query = text)) }
        searchQuery.value = text
    }

    fun onSheetKcal(text: String) = _edit.update { e -> e.copy(sheet = e.sheet?.copy(kcalText = text.filter(Char::isDigit).take(3))) }

    fun onSheetGrams(text: String) = _edit.update { e -> e.copy(sheet = e.sheet?.copy(gramsText = text.filter(Char::isDigit).take(4))) }

    fun onSheetDismiss() {
        _edit.update { it.copy(sheet = null) }
        searchQuery.value = ""
    }

    /** BLS-Treffer gewählt (R7): ändert Name, kcal/100 g, Herkunft BLS und BLS-Code; im Hinzufügen-Modus kommt sofort ein neuer Bestandteil dazu, wenn die Gramm gültig sind, sonst wird die Wahl gemerkt. */
    fun onPickFood(item: FoodItem) {
        val sheet = _edit.value.sheet ?: return
        val id = sheet.componentId
        if (id == null) {
            choose(ChosenFood(item.name, item.kcalPer100g, KcalSource.BLS, item.blsCode))
            return
        }
        editPlain { it.setFood(id, item.name, item.kcalPer100g, KcalSource.BLS, item.blsCode) }
        onSheetDismiss()
    }

    /** „Übernehmen“ mit eigenem kcal/100 g (R7): Herkunft „eigener Wert“, der Name bleibt; beim Hinzufügen ist der Suchtext der Name (Gramm wie bei onPickFood). */
    fun onApplyOwnValue() {
        val sheet = _edit.value.sheet ?: return
        val kcal = sheet.ownKcal?.toDouble() ?: return
        if (!sheet.canApplyOwn) return
        val id = sheet.componentId
        if (id == null) {
            choose(ChosenFood(sheet.query.trim(), kcal, KcalSource.USER))
            return
        }
        editPlain { it.setKcalPer100g(id, kcal, KcalSource.USER) }
        onSheetDismiss()
    }

    private fun choose(food: ChosenFood) {
        _edit.update { e -> e.copy(sheet = e.sheet?.copy(chosen = food)) }
        onSheetAdd()
    }

    /** Fügt die gewählte Zutat mit den Gramm hinzu (R6) und schließt das Sheet; ohne Wahl oder gültige Gramm passiert nichts. */
    fun onSheetAdd() {
        val sheet = _edit.value.sheet ?: return
        val food = sheet.chosen ?: return
        val grams = sheet.grams ?: return
        editPlain { it.addComponent(food.name, grams, food.kcalPer100g, food.source, food.blsCode) }
        onSheetDismiss()
    }

    private fun factorsOrDefault(): PortionFactors = (_state.value as? PhotoState.Suggestion)?.factors ?: PortionFactors()

    private fun updateSuggestion(change: (PhotoState.Suggestion) -> PhotoState.Suggestion) {
        _state.update { if (it is PhotoState.Suggestion) change(it) else it }
    }

    /** „Speichern“: nur bei gültigem Namen und 1–5000 kcal; danach Ereignis [PhotoEvent.SAVED]. */
    fun onSave() {
        val s = _state.value as? PhotoState.Suggestion ?: return
        if (!s.canSave || saving) return
        saving = true
        viewModelScope.launch {
            try {
                val entry = loadedEntry
                if (dishMode) {
                    when (val result = saveDish(s.name, s.kcal.toString(), loadedDish, s.composition.rebased())) {
                        is SaveDishResult.Saved -> eventChannel.send(PhotoEvent.SAVED)
                        is SaveDishResult.Invalid -> dishChannel.send(
                            if (result.errors[IntakeField.NAME] == IntakeError.DUPLICATE) DishAddResult.DUPLICATE else DishAddResult.INVALID,
                        )
                    }
                    return@launch
                }
                if (copyMode) {
                    if (entry == null || repeatIntake(entry, s.name, s.kcal, s.composition) == null) return@launch
                } else if (editingEntry) {
                    if (entry == null || updatePhotoIntake(entry, s.name, s.kcal, s.composition) == null) return@launch
                } else {
                    addManualIntake(date(), s.name, s.kcal, if (manualMode) IntakeSource.MANUAL else IntakeSource.PHOTO_AI, s.composition)
                }
                eventChannel.send(PhotoEvent.SAVED)
            } finally {
                saving = false
                deletePhotoFile()
            }
        }
    }

    /**
     * „Zur Gerichteliste“: Name, aktuelle kcal und Komposition (`rebased()`, nur wenn editierbar) des Vorschlags als Gericht anlegen.
     * Bei einer Dublette wird [EditState.confirmReplaceDish] gesetzt (Dialog „Gericht ersetzen?“, D-104). Im Gericht-Modus wirkungslos.
     */
    fun onAddToDishes() {
        val s = _state.value as? PhotoState.Suggestion ?: return
        if (dishMode || !s.canSave || addingDish) return
        addingDish = true
        viewModelScope.launch {
            try {
                when (val result = saveDish(s.name, s.kcal.toString(), composition = s.composition.rebased(), origin = newDishOrigin())) {
                    is SaveDishResult.Saved -> dishChannel.send(DishAddResult.ADDED)
                    is SaveDishResult.Invalid -> {
                        val duplicate = if (result.errors[IntakeField.NAME] == IntakeError.DUPLICATE) {
                            dishRepository.observeAll().first().firstOrNull { it.name.trim().equals(s.name.trim(), ignoreCase = true) }
                        } else {
                            null
                        }
                        if (duplicate != null) _edit.update { it.copy(confirmReplaceDish = duplicate) } else dishChannel.send(DishAddResult.INVALID)
                    }
                }
            } finally {
                addingDish = false
            }
        }
    }

    /** Herkunft eines Gerichts aus „Zur Gerichteliste“ (D-113): manueller Modus MANUAL, geladener Eintrag nach seiner Quelle, sonst (neues Foto) PHOTO. */
    private fun newDishOrigin(): DishOrigin = when {
        manualMode -> DishOrigin.MANUAL
        loadedEntry != null -> loadedEntry!!.source.toDishOrigin()
        else -> DishOrigin.PHOTO
    }

    fun onReplaceCancel() = _edit.update { it.copy(confirmReplaceDish = null) }

    /** „Ersetzen“: überschreibt das gleichnamige Gericht (kcal, Komposition); Id, Name und `lastUsedAt` bleiben. */
    fun onReplaceConfirm() {
        val s = _state.value as? PhotoState.Suggestion ?: return
        if (_edit.value.confirmReplaceDish == null || addingDish) return
        _edit.update { it.copy(confirmReplaceDish = null) }
        addingDish = true
        viewModelScope.launch {
            try {
                val result = saveDish(s.name, s.kcal.toString(), composition = s.composition.rebased(), replace = true, origin = newDishOrigin())
                dishChannel.send(if (result is SaveDishResult.Saved) DishAddResult.REPLACED else DishAddResult.INVALID)
            } finally {
                addingDish = false
            }
        }
    }

    /** „Löschen“ im Bearbeiten-Modus: fragt zuerst nach (D-90, ohne Rückgängig). */
    fun onDeleteRequest() {
        if ((editingEntry && loadedEntry != null) || (dishMode && loadedDish != null)) _edit.update { it.copy(confirmDelete = true) }
    }

    fun onDeleteCancel() = _edit.update { it.copy(confirmDelete = false) }

    /** Bestätigt: Eintrag bzw. im Gericht-Modus das Gericht löschen (Einträge behalten ihre Kopie), danach [PhotoEvent.SAVED] (Graph verlassen). */
    fun onDeleteConfirm() {
        val entry = loadedEntry
        val dish = loadedDish
        if (entry == null && dish == null) return
        _edit.update { it.copy(confirmDelete = false) }
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
                if (dish != null && dishMode) dishRepository.delete(dish.id) else if (entry != null) intakeRepository.delete(entry.id)
                eventChannel.send(PhotoEvent.SAVED)
            } finally {
                saving = false
            }
        }
    }

    override fun onCleared() {
        job?.cancel()
        pendingFile?.let(tempStore::delete)
        deletePhotoFile()
    }

    private fun showPreview(uri: String) {
        saved[KEY_PHOTO_URI] = uri
        imageBytes = null
        _state.value = PhotoState.Preview(uri)
    }

    /** Verwirft das aktuelle Foto samt Datei und Bytes. */
    private fun discardPhoto() {
        deletePhotoFile()
        forgetPhoto()
    }

    private fun forgetPhoto() {
        imageBytes = null
        saved.remove<String>(KEY_PHOTO_URI)
    }

    private fun deletePhotoFile() {
        photoFile?.let(tempStore::delete)
        photoFile = null
        saved.remove<String>(KEY_PHOTO_FILE)
    }

    private fun EstimateError.toKind(): PhotoErrorKind = when (this) {
        EstimateError.NoKey -> PhotoErrorKind.NO_KEY
        EstimateError.Network -> PhotoErrorKind.NETWORK
        EstimateError.RateLimited -> PhotoErrorKind.RATE_LIMITED
        EstimateError.InvalidResponse -> PhotoErrorKind.INVALID_RESPONSE
        EstimateError.Unavailable -> PhotoErrorKind.UNAVAILABLE
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
        const val KEY_PHOTO_URI = "photoUri"
        const val KEY_PHOTO_FILE = "photoFile"
        const val KEY_PENDING_FILE = "pendingFile"
        const val KEY_LAUNCHED = "launched"
    }
}
