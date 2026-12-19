// Diese Datei ist das ViewModel der Aktivitäten eines Tages: es kombiniert den gewählten logischen Tag (Grenzen startDate und heute), die Einträge (ActivityRepository),
// die Typen (ActivityTypeRepository) und den BMR des Tages aus ObserveDaySummaries mit den Dialogzuständen zum Zustand für ActivityScreen.
// Die kcal je Eintrag kommen nur aus ActivityEnergy (core-domain) und werden nie gespeichert; Hinzufügen läuft über AddActivityEntry, Prüfung über ActivityValidator.
// Schritte-Einträge aus Health Connect (D-96) haben keinen Dialog, nur den Schalter „Zählt mit“ (excluded) und den abgeleiteten Hinweis „möglicherweise doppelt“ aus StepsSyncPlan.
package de.apps.kilocoach.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.activity.ActivityEnergy
import de.apps.kilocoach.domain.activity.ActivityError
import de.apps.kilocoach.domain.activity.ActivityField
import de.apps.kilocoach.domain.activity.ActivityValidator
import de.apps.kilocoach.domain.activity.AddActivityEntry
import de.apps.kilocoach.domain.activity.GarminImportPlan
import de.apps.kilocoach.domain.activity.StepsSyncPlan
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Vorbelegung der Dauer, wenn es noch keinen Eintrag des Typs gibt (D-62). */
internal const val DEFAULT_DURATION_MIN = 30

/** Zahl für ein Eingabefeld: ganzzahlig ohne Nachkommastelle, sonst mit Komma. */
internal fun inputText(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString().replace('.', ',')

/**
 * Eine Zeile der Tagesliste; [kcal] ist `null`, wenn der BMR fehlt oder der Eintrag ausgeschlossen ist. [isSteps]: Schritte-Eintrag aus
 * Health Connect (kein Dialog, Schalter „Zählt mit“); [possiblyDouble]: am Tag gibt es einen manuellen Eintrag desselben Typs (abgeleitet).
 */
data class ActivityRow(
    val entry: ActivityEntry,
    val typeName: String?,
    val kcal: Int?,
    val isSteps: Boolean = false,
    val possiblyDouble: Boolean = false,
)

/** Dialog zum Erfassen ([entry] `null`) oder Bearbeiten der Dauer. [type] ist bei Einträgen mit unbekanntem Typ `null`. */
data class EntryDialogState(
    val type: ActivityType?,
    val entry: ActivityEntry?,
    val durationText: String,
    val errors: Map<ActivityField, ActivityError> = emptyMap(),
)

/**
 * Zustand der Aktivitäten. [date] ist `null`, bis Heute und Startdatum bekannt sind. [previewKcal] gehört zum offenen [dialog]. [deleted] ist der zuletzt gelöschte Eintrag (für „Rückgängig“).
 */
data class ActivityUiState(
    val date: LogicalDate? = null,
    val minDate: LogicalDate? = null,
    val maxDate: LogicalDate? = null,
    val rows: List<ActivityRow> = emptyList(),
    val sumKcal: Int? = null,
    val types: List<ActivityType> = emptyList(),
    val showTypePicker: Boolean = false,
    val dialog: EntryDialogState? = null,
    val dialogBlocked: Boolean = false,
    val previewKcal: Int? = null,
    val deleted: ActivityEntry? = null,
) {
    val canGoBack: Boolean get() = date != null && (minDate == null || date > minDate)
    val canGoForward: Boolean get() = date != null && maxDate != null && date < maxDate
    val isToday: Boolean get() = date != null && date == maxDate
}

@OptIn(ExperimentalCoroutinesApi::class)
class ActivityViewModel(
    private val activityRepository: ActivityRepository,
    typeRepository: ActivityTypeRepository,
    settingsRepository: SettingsRepository,
    observeDaySummaries: ObserveDaySummaries,
    private val addActivityEntry: AddActivityEntry,
    private val clock: Clock,
    today: Flow<LogicalDate>,
    initialDate: LogicalDate?,
) : ViewModel() {
    private class DayCtx(val date: LogicalDate, val min: LogicalDate?, val max: LogicalDate)
    private class DayData(val ctx: DayCtx, val entries: List<ActivityEntry>, val types: List<ActivityType>, val bmr: Double?)
    private data class Form(
        val picker: Boolean = false,
        val dialog: EntryDialogState? = null,
        val deleted: ActivityEntry? = null,
    )

    private val selected = MutableStateFlow(initialDate)
    private val form = MutableStateFlow(Form())

    /** Gewählter Tag, begrenzt auf startDate..heute; folgt „heute“, solange nichts gewählt ist. */
    private val dayCtx: Flow<DayCtx> = combine(selected, today, settingsRepository.observe().map { it.startDate }) { sel, t, start ->
        val min = start?.takeIf { it <= t }
        var d = (sel ?: t).let { if (it > t) t else it }
        if (min != null && d < min) d = min
        DayCtx(d, min, t)
    }

    /** Der BMR kommt aus der Tageszusammenfassung und ändert sich mit dem Trendgewicht. */
    private val data: Flow<DayData> = dayCtx.flatMapLatest { ctx ->
        combine(
            activityRepository.observeDay(ctx.date),
            typeRepository.observeAll(),
            observeDaySummaries(ctx.date, ctx.date),
        ) { entries, types, summaries ->
            DayData(ctx, entries.sortedWith(compareBy({ it.updatedAt }, { it.id })), types, summaries.firstOrNull()?.bmr)
        }
    }

    val state: StateFlow<ActivityUiState> = combine(data, form) { d, f -> buildState(d, f) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ActivityUiState())

    private fun buildState(d: DayData, f: Form): ActivityUiState {
        val typesById = d.types.associateBy { it.id }
        val rows = d.entries.map { e ->
            val kcal = d.bmr?.takeIf { !e.excluded }?.let { ActivityEnergy.netKcal(e, typesById[e.typeId], it, d.entries) }
            ActivityRow(
                e, typesById[e.typeId]?.name, kcal?.roundToInt(),
                isSteps = StepsSyncPlan.isStepsEntry(e), possiblyDouble = StepsSyncPlan.isPossiblyDouble(e, d.entries),
            )
        }
        val sum = d.bmr?.let { bmr ->
            d.entries.filter { !it.excluded }.sumOf { ActivityEnergy.netKcal(it, typesById[it.typeId], bmr, d.entries) }.roundToInt()
        }
        val dialog = f.dialog
        var previewKcal: Int? = null
        val blocked = dialog?.type?.let { ActivityEnergy.isEntryBlocked(it) } ?: false
        if (dialog != null && !blocked) {
            val minutes = ActivityValidator.validateEntry(dialog.durationText).durationMin
            previewKcal = minutes?.let { m -> d.bmr?.let { ActivityEnergy.netKcal(dialog.type, m, it).roundToInt() } }
        }
        return ActivityUiState(
            date = d.ctx.date,
            minDate = d.ctx.min,
            maxDate = d.ctx.max,
            rows = rows,
            sumKcal = sum,
            types = d.types.filterNot { GarminImportPlan.isType(it.id) }.sortedBy { it.name.lowercase() },
            showTypePicker = f.picker,
            dialog = dialog,
            dialogBlocked = blocked,
            previewKcal = previewKcal,
            deleted = f.deleted,
        )
    }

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

    fun onAddClick() = form.update { it.copy(picker = true) }

    fun onPickerDismiss() = form.update { it.copy(picker = false) }

    /** Typ gewählt: öffnet den Erfassen-Dialog, mit der Dauer des letzten Eintrags dieses Typs (D-62) bzw. 30 min. */
    fun onTypePicked(type: ActivityType) {
        viewModelScope.launch {
            val lastMin = activityRepository.lastEntryOfType(type.id)?.durationMin ?: DEFAULT_DURATION_MIN
            form.update { it.copy(picker = false, dialog = EntryDialogState(type, null, lastMin.toString())) }
        }
    }

    fun onEntryClick(row: ActivityRow) {
        val e = row.entry
        if (row.isSteps || GarminImportPlan.isTraining(row.entry)) return
        val type = state.value.types.firstOrNull { it.id == e.typeId }
        val dialog = EntryDialogState(type, e, e.durationMin.toString())
        form.update { it.copy(dialog = dialog) }
    }

    fun onDurationChange(text: String) = updateDialog { it.copy(durationText = text, errors = it.errors - ActivityField.DURATION) }

    private fun updateDialog(change: (EntryDialogState) -> EntryDialogState) = form.update { f -> f.copy(dialog = f.dialog?.let(change)) }

    /** Schalter „Zählt mit“ eines Schritte-Eintrags: setzt `excluded` (Bilanz rechnet danach automatisch neu, [T4]). */
    fun onCountsChange(row: ActivityRow, counts: Boolean) {
        viewModelScope.launch { activityRepository.upsert(row.entry.copy(excluded = !counts, updatedAt = clock.now())) }
    }

    fun onDialogDismiss() = form.update { it.copy(dialog = null) }

    /** „Hinzufügen“ bzw. „Speichern“: prüft und legt den Eintrag am gewählten Tag an oder ändert die Dauer (der Typ bleibt; ein altes `distanceKm` bleibt unverändert). */
    fun onDialogConfirm() {
        val dialog = form.value.dialog ?: return
        val type = dialog.type
        if (type != null && ActivityEnergy.isEntryBlocked(type)) return
        val v = ActivityValidator.validateEntry(dialog.durationText)
        if (v.errors.isNotEmpty()) {
            updateDialog { it.copy(errors = v.errors) }
            return
        }
        viewModelScope.launch {
            val existing = dialog.entry
            if (existing == null) {
                addActivityEntry(dayCtx.first().date, requireNotNull(type), requireNotNull(v.durationMin))
            } else {
                activityRepository.upsert(existing.copy(durationMin = requireNotNull(v.durationMin), updatedAt = clock.now()))
            }
            form.update { it.copy(dialog = null) }
        }
    }

    /** „Löschen“ im Dialog: entfernt den Eintrag und merkt ihn für „Rückgängig“. */
    fun onDialogDelete() {
        val entry = form.value.dialog?.entry ?: return
        viewModelScope.launch {
            activityRepository.delete(entry.id)
            form.update { it.copy(dialog = null, deleted = entry) }
        }
    }

    /** „Rückgängig“: stellt den gelöschten Eintrag unverändert (gleiche `id`) wieder her. */
    fun onUndoDelete() {
        val entry = form.value.deleted ?: return
        viewModelScope.launch {
            activityRepository.upsert(entry)
            form.update { it.copy(deleted = null) }
        }
    }

    /** Die Snackbar ist verschwunden: kein Rückgängig mehr. */
    fun onDeletedDismissed() = form.update { it.copy(deleted = null) }

    companion object {
        fun factory(deps: ActivityDependencies, dateIso: String?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ActivityViewModel(
                    deps.activityRepository,
                    deps.activityTypeRepository,
                    deps.settingsRepository,
                    deps.observeDaySummaries,
                    deps.addActivityEntry,
                    deps.clock,
                    deps.observeCurrentLogicalDate(),
                    dateIso?.let { runCatching { LogicalDate.parse(it) }.getOrNull() },
                )
            }
        }
    }
}
