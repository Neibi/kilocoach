// Diese Datei ist das ViewModel der Erfassung: es kombiniert den gewählten logischen Tag (Grenzen startDate und heute),
// die Einträge des Tags (IntakeRepository), und die Formularzustände zum Zustand für IntakeScreen.
// Ein Tipp auf einen Eintrag mit Komposition (Foto-Eintrag 26c, Gericht-Eintrag 36b) löst stattdessen das Ereignis openPhotoEntry aus, das IntakeScreen an IntakeGraph weitergibt.
// Hinzufügen läuft über AddManualIntake, Bearbeiten und Löschen mit Rückgängig direkt über das IntakeRepository; geprüft wird mit IntakeValidator.
// „Zur Gerichteliste“ im Dialog (D-93) legt Name und kcal über SaveDish (dishes) als Gericht an, mit der Herkunft des Eintrags (D-113); das Ergebnis steht in EditState.dishResult.
// Das + einer Zeile (Nachschlag, D-113) öffnet bei Einträgen ohne Zutaten den Dialog RepeatState („Noch einmal“, speichert über RepeatIntake), bei Einträgen mit Zutaten sendet es das Ereignis openCopyEntry; die Herkunftssymbole löst der Zustand über die Gerichteliste (dishOrigins) auf.
package de.apps.kilocoach.intake

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.intake.AddManualIntake
import de.apps.kilocoach.domain.intake.IntakeError
import de.apps.kilocoach.domain.intake.IntakeField
import de.apps.kilocoach.domain.intake.IntakeValidator
import de.apps.kilocoach.domain.intake.RepeatIntake
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.DishRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.dishes.SaveDish
import de.apps.kilocoach.intake.dishes.SaveDishResult
import de.apps.kilocoach.intake.dishes.toDishOrigin
import de.apps.kilocoach.intake.photo.DishAddResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Bearbeiten-Dialog: der ursprüngliche [entry] plus die Eingaben und Fehler. */
data class EditState(
    val entry: IntakeEntry,
    val name: String,
    val kcalText: String,
    val errors: Map<IntakeField, IntakeError> = emptyMap(),
    /** Ergebnis von „Zur Gerichteliste“ (D-93); `null` = noch nicht getippt oder Eingabe seitdem geändert. */
    val dishResult: DishAddResult? = null,
) {
    /** „Zur Gerichteliste“ gibt es nicht für Einträge, die schon aus der Gerichteliste oder von einem Getränk stammen. */
    val canAddToDishes: Boolean get() = entry.source != IntakeSource.DISH && entry.source != IntakeSource.DRINK
}

/** Dialog „Noch einmal“ (D-113): Name und kcal des [entry] vorbelegt und änderbar. */
data class RepeatState(
    val entry: IntakeEntry,
    val name: String,
    val kcalText: String,
    val errors: Map<IntakeField, IntakeError> = emptyMap(),
)

/** Getränke-Zeilen haben kein + (die Menge läuft über den Getränke-Reiter, D-113). */
val IntakeEntry.canRepeat: Boolean get() = source != IntakeSource.DRINK

/**
 * Zustand der Erfassung. [date] ist `null`, bis Heute und Startdatum bekannt sind. [minDate] (startDate) kann fehlen,
 * [maxDate] ist heute. [focusNameTick] zählt hoch, wenn der Fokus auf das Namensfeld soll; [deleted] ist der zuletzt
 * gelöschte Eintrag (für „Rückgängig“).
 */
data class IntakeUiState(
    val date: LogicalDate? = null,
    val minDate: LogicalDate? = null,
    val maxDate: LogicalDate? = null,
    val entries: List<IntakeEntry> = emptyList(),
    val sumKcal: Int = 0,
    val name: String = "",
    val kcalText: String = "",
    val errors: Map<IntakeField, IntakeError> = emptyMap(),
    val focusNameTick: Int = 0,
    val edit: EditState? = null,
    val deleted: IntakeEntry? = null,
    val repeat: RepeatState? = null,
    /** Herkunft der Gerichte nach Id, für das Symbol von DISH-Einträgen (D-113). */
    val dishOrigins: Map<String, DishOrigin> = emptyMap(),
) {
    val canGoBack: Boolean get() = date != null && (minDate == null || date > minDate)
    val canGoForward: Boolean get() = date != null && maxDate != null && date < maxDate
    val isToday: Boolean get() = date != null && date == maxDate
}

@OptIn(ExperimentalCoroutinesApi::class)
class IntakeViewModel(
    private val intakeRepository: IntakeRepository,
    settingsRepository: SettingsRepository,
    private val addManualIntake: AddManualIntake,
    private val clock: Clock,
    today: Flow<LogicalDate>,
    initialDate: LogicalDate?,
    private val saveDish: SaveDish,
    private val dishRepository: DishRepository,
    private val repeatIntake: RepeatIntake,
) : ViewModel() {
    private class DayCtx(val date: LogicalDate, val min: LogicalDate?, val max: LogicalDate)
    private class DayData(val ctx: DayCtx, val entries: List<IntakeEntry>)
    private data class Form(
        val name: String = "",
        val kcalText: String = "",
        val errors: Map<IntakeField, IntakeError> = emptyMap(),
        val tick: Int = 0,
        val edit: EditState? = null,
        val deleted: IntakeEntry? = null,
        val repeat: RepeatState? = null,
    )

    private val openPhotoChannel = Channel<IntakeEntry>(Channel.BUFFERED)

    /** Einmaliges Ereignis: Foto-Eintrag mit Komposition angetippt (Detail-Bearbeitung statt Dialog, 26c). */
    val openPhotoEntry: Flow<IntakeEntry> = openPhotoChannel.receiveAsFlow()

    private val copyChannel = Channel<IntakeEntry>(Channel.BUFFERED)

    /** Einmaliges Ereignis: + an einem Eintrag mit Zutaten (Vorschlag-Seite im Kopier-Modus, D-113). */
    val openCopyEntry: Flow<IntakeEntry> = copyChannel.receiveAsFlow()

    private val selected = MutableStateFlow(initialDate)
    private val form = MutableStateFlow(Form())

    /** Gewählter Tag, begrenzt auf startDate..heute; folgt „heute“, solange nichts gewählt ist. */
    private val dayCtx: Flow<DayCtx> = combine(selected, today, settingsRepository.observe().map { it.startDate }) { sel, t, start ->
        val min = start?.takeIf { it <= t }
        var d = (sel ?: t).let { if (it > t) t else it }
        if (min != null && d < min) d = min
        DayCtx(d, min, t)
    }

    private val data: Flow<DayData> = dayCtx.flatMapLatest { ctx ->
        intakeRepository.observeDay(ctx.date).map { entries -> DayData(ctx, entries.sortedBy { it.timestamp }) }
    }

    private val dishOrigins: Flow<Map<String, DishOrigin>> =
        dishRepository.observeAll().map { dishes -> dishes.associate { it.id to it.origin } }

    val state: StateFlow<IntakeUiState> = combine(data, form, dishOrigins) { d, f, origins ->
        IntakeUiState(
            date = d.ctx.date,
            minDate = d.ctx.min,
            maxDate = d.ctx.max,
            entries = d.entries,
            sumKcal = d.entries.sumOf { it.kcal },
            name = f.name,
            kcalText = f.kcalText,
            errors = f.errors,
            focusNameTick = f.tick,
            edit = f.edit,
            deleted = f.deleted,
            repeat = f.repeat,
            dishOrigins = origins,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IntakeUiState())

    fun onPreviousDay() = shiftDay(-1)

    fun onNextDay() = shiftDay(1)

    private fun shiftDay(delta: Long) {
        viewModelScope.launch {
            val ctx = dayCtx.first()
            val target = ctx.date.plusDays(delta)
            if (target <= ctx.max && (ctx.min == null || target >= ctx.min)) selected.value = target
        }
    }

    /** Wählt [date] (aus dem Datumsdialog); die Grenzen werden in [dayCtx] erzwungen. */
    fun onDateSelected(date: LogicalDate) {
        selected.value = date
    }

    fun onNameChange(text: String) = form.update { it.copy(name = text, errors = it.errors - IntakeField.NAME) }

    fun onKcalChange(text: String) = form.update { it.copy(kcalText = text, errors = it.errors - IntakeField.KCAL) }

    /** „Hinzufügen“: prüft, legt den Eintrag am gewählten Tag an, leert die Felder und holt den Fokus auf den Namen. */
    fun onAdd() {
        val f = form.value
        val validation = IntakeValidator.validate(f.name, f.kcalText)
        val input = validation.input
        if (input == null) {
            form.update { it.copy(errors = validation.errors) }
            return
        }
        viewModelScope.launch {
            addManualIntake(dayCtx.first().date, input.name, input.kcal)
            form.update { Form(tick = it.tick + 1, edit = it.edit, deleted = it.deleted, repeat = it.repeat) }
        }
    }

    fun onEntryClick(entry: IntakeEntry) {
        if (entry.composition != null) {
            openPhotoChannel.trySend(entry)
            return
        }
        form.update { it.copy(edit = EditState(entry, entry.name, entry.kcal.toString())) }
    }

    /** + an einer Zeile (D-113): mit Zutaten ein Ereignis für die Vorschlag-Seite, sonst der Dialog „Noch einmal“; Getränke-Zeilen tun nichts. */
    fun onRepeatClick(entry: IntakeEntry) {
        if (!entry.canRepeat) return
        if (entry.composition != null) {
            copyChannel.trySend(entry)
            return
        }
        form.update { it.copy(repeat = RepeatState(entry, entry.name, entry.kcal.toString())) }
    }

    fun onRepeatNameChange(text: String) = updateRepeat { it.copy(name = text, errors = it.errors - IntakeField.NAME) }

    fun onRepeatKcalChange(text: String) = updateRepeat { it.copy(kcalText = text, errors = it.errors - IntakeField.KCAL) }

    private fun updateRepeat(change: (RepeatState) -> RepeatState) = form.update { f -> f.copy(repeat = f.repeat?.let(change)) }

    fun onRepeatDismiss() = form.update { it.copy(repeat = null) }

    /** „Hinzufügen“ im Dialog: legt die Kopie über [RepeatIntake] an (neue Id, jetzt), das Original bleibt. */
    fun onRepeatConfirm() {
        val repeat = form.value.repeat ?: return
        val validation = IntakeValidator.validate(repeat.name, repeat.kcalText)
        val input = validation.input
        if (input == null) {
            updateRepeat { it.copy(errors = validation.errors) }
            return
        }
        viewModelScope.launch {
            repeatIntake(repeat.entry, input.name, input.kcal)
            form.update { it.copy(repeat = null) }
        }
    }

    fun onEditNameChange(text: String) = updateEdit { it.copy(name = text, errors = it.errors - IntakeField.NAME, dishResult = null) }

    fun onEditKcalChange(text: String) = updateEdit { it.copy(kcalText = text, errors = it.errors - IntakeField.KCAL, dishResult = null) }

    private fun updateEdit(change: (EditState) -> EditState) = form.update { f -> f.copy(edit = f.edit?.let(change)) }

    fun onEditDismiss() = form.update { it.copy(edit = null) }

    /** Speichert Name/kcal; `id`, `timestamp` und `logicalDate` bleiben, `updatedAt` wird neu gesetzt. */
    fun onEditSave() {
        val edit = form.value.edit ?: return
        val validation = IntakeValidator.validate(edit.name, edit.kcalText)
        val input = validation.input
        if (input == null) {
            updateEdit { it.copy(errors = validation.errors) }
            return
        }
        viewModelScope.launch {
            intakeRepository.upsert(edit.entry.copy(name = input.name, kcal = input.kcal, updatedAt = clock.now()))
            form.update { it.copy(edit = null) }
        }
    }

    /** „Zur Gerichteliste“ im Dialog (D-93): legt Name und kcal der Eingabe als Gericht an; Dublette wird gemeldet, andere Fehler stehen am Feld. */
    fun onEditAddToDishes() {
        val edit = form.value.edit ?: return
        if (!edit.canAddToDishes) return
        viewModelScope.launch {
            val result = saveDish(edit.name, edit.kcalText, origin = edit.entry.source.toDishOrigin())
            updateEdit {
                when {
                    result is SaveDishResult.Saved -> it.copy(errors = emptyMap(), dishResult = DishAddResult.ADDED)
                    result is SaveDishResult.Invalid && result.errors[IntakeField.NAME] == IntakeError.DUPLICATE ->
                        it.copy(errors = result.errors - IntakeField.NAME, dishResult = DishAddResult.DUPLICATE)
                    result is SaveDishResult.Invalid -> it.copy(errors = result.errors, dishResult = null)
                    else -> it
                }
            }
        }
    }

    /** „Löschen“ im Dialog: entfernt den Eintrag und merkt ihn für „Rückgängig“. */
    fun onEditDelete() {
        val edit = form.value.edit ?: return
        viewModelScope.launch {
            intakeRepository.delete(edit.entry.id)
            form.update { it.copy(edit = null, deleted = edit.entry) }
        }
    }

    /** „Rückgängig“: stellt den gelöschten Eintrag unverändert (gleiche `id`) wieder her. */
    fun onUndoDelete() {
        val entry = form.value.deleted ?: return
        viewModelScope.launch {
            intakeRepository.upsert(entry)
            form.update { it.copy(deleted = null) }
        }
    }

    /** Die Snackbar ist verschwunden: kein Rückgängig mehr. */
    fun onDeletedDismissed() = form.update { it.copy(deleted = null) }

    companion object {
        fun factory(deps: IntakeDependencies, dateIso: String?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                IntakeViewModel(
                    deps.intakeRepository,
                    deps.settingsRepository,
                    deps.addManualIntake,
                    deps.clock,
                    deps.observeCurrentLogicalDate(),
                    dateIso?.let { runCatching { LogicalDate.parse(it) }.getOrNull() },
                    SaveDish(deps.dishRepository, deps.clock),
                    deps.dishRepository,
                    RepeatIntake(deps.intakeRepository, deps.clock),
                )
            }
        }
    }
}
