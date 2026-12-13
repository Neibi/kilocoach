// Diese Datei ist das ViewModel der Getränke im Tagescheck und im Reiter Getränke (D-78, D-101): je Getränk eine Zeile mit Liter, kcal und Tageszähler je Menge. Mengen-Buttons addieren
// (DrinkAmounts.addLiters) und speichern sofort über SaveDrinks (Zähler +1 nur, wenn die Liter wirklich steigen), "Zurücksetzen" entfernt das Getränk samt Zähler, "Rückgängig" nimmt Liter und Zähler des letzten Schritts zurück.
// Typen kommen aus dem DrinkTypeRepository, die Einträge des Tages live aus dem IntakeRepository; der Rückgängig-Stapel lebt nur im ViewModel dieses Screens.
// DrinksSection (Tagescheck) und DrinksTab (showFavorites = true: zusätzlich Favoriten und per onAddType hinzugefügte Typen, D-110) zeigen den Zustand; addable liefert die übrigen Typen für das DrinkPickSheet. Ein gelöschter Typ (Eintrag verweist noch auf ihn) hat keine Mengen-Buttons, kann aber zurückgesetzt werden.
package de.apps.kilocoach.intake.drinks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.intake.DrinkAmounts
import de.apps.kilocoach.domain.intake.DrinkTapCounts
import de.apps.kilocoach.domain.intake.SaveDrinks
import de.apps.kilocoach.domain.model.DrinkType
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.repository.DrinkTypeRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.IntakeDependencies
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Zeile eines Getränks: [amountsMl] ist leer, wenn der Typ gelöscht wurde. [liters] ist 0 bei einer gewählten, noch nicht gespeicherten oder zurückgesetzten Zeile. [canUndo]: Für dieses Getränk gibt es etwas zum Rückgängigmachen. [taps]: Tageszähler je Menge in ml (D-101). */
data class DrinkRow(
    val typeId: String,
    val name: String,
    val liters: Double,
    val kcal: Int,
    val amountsMl: List<Int>,
    val canUndo: Boolean = false,
    val taps: Map<Int, Int> = emptyMap(),
) {
    /** Zähler des Knopfs [ml], 0 ohne Tipp. */
    fun tapCount(ml: Int): Int = DrinkTapCounts.count(taps, ml)
}

/** Zustand: [rows] des Tages (mit showFavorites auch Favoriten), [sumKcal] die Getränke-kcal des Tages, [addable] die Typen ohne Zeile (nach Name) für „Getränk hinzufügen“. */
data class DrinksUiState(
    val rows: List<DrinkRow> = emptyList(),
    val sumKcal: Int = 0,
    val addable: List<DrinkType> = emptyList(),
)

class DrinksViewModel(
    private val date: LogicalDate,
    private val drinkTypeRepository: DrinkTypeRepository,
    private val intakeRepository: IntakeRepository,
    private val saveDrinks: SaveDrinks,
    private val showFavorites: Boolean = false,
) : ViewModel() {
    /** Ein Rückgängig-Schritt: Liter (0 = kein Eintrag) und Zähler vor der Änderung. */
    private data class Step(val liters: Double, val taps: Map<Int, Int>)

    /** [pending]: Typen ohne Eintrag, die nach „Zurücksetzen“ sichtbar bleiben; [undo]: je Typ-id die früheren Schritte, neueste zuletzt. Zeilen mit Verlauf bleiben sichtbar, auch bei 0 l. */
    private data class Local(val pending: List<String> = emptyList(), val undo: Map<String, List<Step>> = emptyMap())

    private fun List<IntakeEntry>.taps(): Map<Int, Int> =
        fold(emptyMap<Int, Int>()) { acc, e -> e.drinkTaps.entries.fold(acc) { m, (ml, n) -> m + (ml to DrinkTapCounts.count(m, ml) + n) } }.let(DrinkTapCounts::normalize)

    private val local = MutableStateFlow(Local())
    private val mutex = Mutex()

    val state: StateFlow<DrinksUiState> = combine(
        drinkTypeRepository.observeAll(),
        intakeRepository.observeDay(date),
        local,
    ) { allTypes, entries, l ->
        val types = allTypes.sortedBy { it.name.lowercase() }.associateBy { it.id }
        val drinks = entries.filter { it.source == IntakeSource.DRINK }
        val saved = drinks.filter { it.drinkTypeId != null }.groupBy { it.drinkTypeId!! }.map { (key, list) ->
            val type = types[key]
            DrinkRow(key, type?.name ?: list.first().name, list.sumOf { it.liters ?: 0.0 }, list.sumOf { it.kcal }, type?.amountsMl.orEmpty(), l.undo[key].orEmpty().isNotEmpty(), list.taps())
        }
        val savedIds = saved.mapTo(mutableSetOf()) { it.typeId }
        val favorites = if (showFavorites) types.values.filter { it.favorite }.map { it.id } else emptyList()
        val extra = (favorites + l.pending).distinct().filter { it !in savedIds }
            .mapNotNull { id -> types[id]?.let { DrinkRow(id, it.name, 0.0, 0, it.amountsMl, l.undo[id].orEmpty().isNotEmpty()) } }
        val rows = (saved + extra).sortedBy { it.name.lowercase() }
        val shown = rows.mapTo(mutableSetOf()) { it.typeId }
        DrinksUiState(rows, drinks.sumOf { it.kcal }, types.values.filter { it.id !in shown })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DrinksUiState())

    /** Mengen-Button: addiert [amountMl] zur Tagesmenge des Typs (höchstens 10 l) und zählt den Tipp, aber nur wenn die Liter wirklich steigen; speichert sofort. */
    fun onAmount(typeId: String, amountMl: Int) = change(typeId, amountMl) { DrinkAmounts.addLiters(it, amountMl) }

    /** „Getränk hinzufügen“: zeigt die Karte des Typs mit 0 l; ohne Menge ist sie nach dem Tageswechsel weg (das ViewModel gehört zum Tag). */
    fun onAddType(typeId: String) = local.update { it.copy(pending = (it.pending + typeId).distinct()) }

    /** „Zurücksetzen“: entfernt das Getränk für den Tag samt Zähler. */
    fun onReset(typeId: String) {
        change(typeId, null) { 0.0 }
    }

    /** „Löschen“: entfernt das Getränk für den Tag samt Zeile und Verlauf (ohne Rückfrage, nicht rückgängig zu machen). */
    fun onDelete(typeId: String) {
        viewModelScope.launch {
            mutex.withLock {
                local.update { it.copy(pending = it.pending - typeId, undo = it.undo - typeId) }
                saveDrinks(date, mapOf(typeId to 0.0))
            }
        }
    }

    /** „Rückgängig“ eines Getränks: stellt dessen Menge und Zähler vor der letzten Änderung wieder her (Antippen oder Zurücksetzen). */
    fun onUndo(typeId: String) {
        viewModelScope.launch {
            mutex.withLock {
                val before = local.value.undo[typeId]?.lastOrNull() ?: return@withLock
                local.update { it.copy(undo = it.undo + (typeId to it.undo.getValue(typeId).dropLast(1))) }
                saveDrinks(date, mapOf(typeId to before.liters), mapOf(typeId to before.taps))
            }
        }
    }

    private fun change(typeId: String, tapMl: Int?, newLiters: (Double) -> Double) {
        viewModelScope.launch {
            mutex.withLock {
                val own = intakeRepository.observeDay(date).first().filter { it.source == IntakeSource.DRINK && it.drinkTypeId == typeId }
                val before = own.sumOf { it.liters ?: 0.0 }
                val beforeTaps = own.taps()
                val after = newLiters(before)
                if (tapMl != null && after <= before) return@withLock // Deckel: nichts ändert sich, auch kein Zähler und kein Undo-Schritt
                val afterTaps = when {
                    after <= 0.0 -> emptyMap()
                    tapMl != null -> DrinkTapCounts.add(beforeTaps, tapMl)
                    else -> beforeTaps
                }
                local.update { it.copy(pending = (it.pending + typeId).distinct(), undo = it.undo + (typeId to (it.undo[typeId].orEmpty() + Step(before, beforeTaps)))) }
                saveDrinks(date, mapOf(typeId to after), mapOf(typeId to afterTaps))
            }
        }
    }

    companion object {
        fun factory(deps: IntakeDependencies, date: LogicalDate, showFavorites: Boolean = false): ViewModelProvider.Factory = viewModelFactory {
            initializer { DrinksViewModel(date, deps.drinkTypeRepository, deps.intakeRepository, deps.saveDrinks, showFavorites) }
        }
    }
}
