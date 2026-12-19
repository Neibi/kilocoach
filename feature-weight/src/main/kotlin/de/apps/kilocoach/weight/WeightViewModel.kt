// Diese Datei ist das ViewModel des Gewicht-Tabs: es liest Messungen, Starttag und „heute“ (WeightDependencies), liefert Trendgewicht und kg/Woche
// ausschließlich über WeightTrend (core-domain), liefert die Prognose aus ObserveForecast, sortiert die Liste (neueste oben) und steuert Erfassungsdialog, Löschbestätigung und „Rückgängig“.
// Geprüft wird mit WeightValidator, gespeichert und gelöscht über SaveWeightMeasurement bzw. DeleteWeightMeasurement; WeightScreen zeigt den Zustand.
package de.apps.kilocoach.weight

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.forecast.ForecastState
import de.apps.kilocoach.domain.forecast.ObserveForecast
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.DeleteWeightMeasurement
import de.apps.kilocoach.domain.activity.GarminImportPlan
import de.apps.kilocoach.domain.weight.SaveWeightMeasurement
import de.apps.kilocoach.domain.weight.WeightError
import de.apps.kilocoach.domain.weight.WeightMeasurement
import de.apps.kilocoach.domain.weight.WeightTrend
import de.apps.kilocoach.domain.weight.WeightValidator
import de.apps.kilocoach.ui.format.parseDecimalDe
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

/** Eine Zeile der Liste; [canDelete] ist `false` für die Startmessung (D-79). */
data class WeightRow(val id: String, val date: LogicalDate, val kg: Double, val canDelete: Boolean, val isGarmin: Boolean = false)

/**
 * Erfassungsdialog. [id] ist `null` bei einer neuen Messung (Datum wählbar zwischen [minDate] und [maxDate]),
 * sonst ist das Datum schreibgeschützt. [error] ist der Fehler der letzten Prüfung beim Speichern.
 */
data class WeightEditState(
    val id: String?,
    val date: LogicalDate,
    val minDate: LogicalDate?,
    val maxDate: LogicalDate,
    val kgText: String,
    val error: WeightError? = null,
) {
    val isNew: Boolean get() = id == null
}

/**
 * Zustand des Tabs. [trendKg] und [weeklyChangeKg] sind ungerundet (`null` = „–“), [rows] neueste zuerst.
 * [chart] ist das Diagramm im gewählten Zeitraum (Standard 1 Woche), [forecast] die Prognose (`NoMeasurement` blendet die Karte aus). [confirmDelete] ist die Messung in der Löschbestätigung, [deleted] die zuletzt gelöschte (für „Rückgängig“).
 */
data class WeightUiState(
    val loaded: Boolean = false,
    val trendKg: Double? = null,
    val weeklyChangeKg: Double? = null,
    val rows: List<WeightRow> = emptyList(),
    val edit: WeightEditState? = null,
    val confirmDelete: WeightRow? = null,
    val deleted: WeightMeasurement? = null,
    val chart: WeightChartState = WeightChartState(ChartRange.WEEKS_1),
    val forecast: ForecastState = ForecastState.NoMeasurement,
)

class WeightViewModel(
    private val weightRepository: WeightRepository,
    settingsRepository: SettingsRepository,
    private val saveWeightMeasurement: SaveWeightMeasurement,
    private val deleteWeightMeasurement: DeleteWeightMeasurement,
    private val today: Flow<LogicalDate>,
    observeForecast: ObserveForecast,
) : ViewModel() {
    private data class Local(
        val edit: WeightEditState? = null,
        val confirmDelete: WeightRow? = null,
        val deleted: WeightMeasurement? = null,
        val range: ChartRange = ChartRange.WEEKS_1,
    )

    private val startDate: Flow<LogicalDate?> = settingsRepository.observe().map { it.startDate }
    private val local = MutableStateFlow(Local())
    private val forecast: Flow<ForecastState> = today.flatMapLatest { observeForecast(it) }

    val state: StateFlow<WeightUiState> = combine(weightRepository.observeAll(), startDate, today, local, forecast) { weights, start, day, l, fc ->
        WeightUiState(
            loaded = true,
            trendKg = WeightTrend.trendAt(day, weights),
            weeklyChangeKg = WeightTrend.weeklyChangeKg(day, weights),
            rows = weights
                .sortedWith(compareByDescending<WeightMeasurement> { it.logicalDate }.thenByDescending { it.timestamp })
                .map { WeightRow(it.id, it.logicalDate, it.kg, DeleteWeightMeasurement.canDelete(it, start) && !GarminImportPlan.isWeight(it.id), GarminImportPlan.isWeight(it.id)) },
            edit = l.edit,
            confirmDelete = l.confirmDelete,
            deleted = l.deleted,
            chart = buildWeightChart(l.range, day, weights),
            forecast = fc,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeightUiState())

    /** Zeitraum des Diagramms; bleibt bei Rotation erhalten (ViewModel), wird nicht gespeichert. */
    fun onRangeSelected(range: ChartRange) = local.update { it.copy(range = range) }

    /** „Gewicht erfassen“: Standarddatum ist der logische heutige Tag ([T1]). */
    fun onNewClick() {
        viewModelScope.launch {
            val day = today.first()
            val min = startDate.first()?.takeIf { it <= day }
            local.update { it.copy(edit = WeightEditState(null, day, min, day, "")) }
        }
    }

    /** Stift-Symbol: nur das Gewicht ist änderbar, das Datum bleibt (D-79). */
    fun onEditClick(row: WeightRow) {
        viewModelScope.launch {
            val day = today.first()
            local.update { it.copy(edit = WeightEditState(row.id, row.date, startDate.first(), day, formatOneDecimal(row.kg))) }
        }
    }

    fun onDateChange(date: LogicalDate) = updateEdit { it.copy(date = date, error = null) }

    fun onKgChange(text: String) = updateEdit { it.copy(kgText = text, error = null) }

    private fun updateEdit(change: (WeightEditState) -> WeightEditState) = local.update { l -> l.copy(edit = l.edit?.let(change)) }

    fun onEditDismiss() = local.update { it.copy(edit = null) }

    /** Prüft und speichert; bei einem Fehler bleibt der Dialog mit dem Fehlercode offen. */
    fun onSave() {
        val edit = local.value.edit ?: return
        val kg = parseDecimalDe(edit.kgText)
        val error = WeightValidator.kgError(kg)
            ?: if (edit.isNew) WeightValidator.dateError(edit.date, edit.minDate, edit.maxDate) else null
        if (error != null || kg == null) {
            updateEdit { it.copy(error = error ?: WeightError.KG_INVALID) }
            return
        }
        viewModelScope.launch {
            saveWeightMeasurement(edit.date, kg, edit.id)
            local.update { it.copy(edit = null) }
        }
    }

    /** Papierkorb-Symbol: öffnet die Bestätigung. */
    fun onDeleteRequest(row: WeightRow) = local.update { it.copy(confirmDelete = row) }

    fun onDeleteCancel() = local.update { it.copy(confirmDelete = null) }

    /** Löscht nach Bestätigung und merkt die Messung für „Rückgängig“. */
    fun onDeleteConfirm() {
        val row = local.value.confirmDelete ?: return
        viewModelScope.launch {
            val removed = deleteWeightMeasurement(row.id)
            local.update { it.copy(confirmDelete = null, deleted = removed) }
        }
    }

    /** „Rückgängig“: stellt die gelöschte Messung unverändert (gleiche `id`) wieder her. */
    fun onUndoDelete() {
        val measurement = local.value.deleted ?: return
        viewModelScope.launch {
            weightRepository.upsert(measurement)
            local.update { it.copy(deleted = null) }
        }
    }

    /** Die Snackbar ist verschwunden: kein Rückgängig mehr. */
    fun onDeletedDismissed() = local.update { it.copy(deleted = null) }

    companion object {
        fun factory(deps: WeightDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                WeightViewModel(
                    deps.weightRepository,
                    deps.settingsRepository,
                    deps.saveWeightMeasurement,
                    deps.deleteWeightMeasurement,
                    deps.observeCurrentLogicalDate(),
                    deps.observeForecast,
                )
            }
        }
    }
}
