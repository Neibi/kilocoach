// Diese Datei ist das ViewModel der Getränkeverwaltung (D-78, nach dem Muster der Gerichteliste): sortierte Liste der Getränketypen aus dem DrinkTypeRepository
// und ein Dialog zum Anlegen, Bearbeiten und Löschen (Name, kcal/l, Schnellmengen, Favorit; neue Getränke sind Favorit, D-110). Geprüft wird mit DrinkTypeValidator, die Uhr liefert updatedAt.
// Dazu kommt die Katalogsuche (D-106): FoodCatalog.search, gefiltert auf DRINK_GROUPS, mit 300 ms Entprellung; eine Wahl füllt Name und kcal/l. DrinkTypeListScreen und DrinkCatalogSheet zeigen den Zustand. Bestehende Getränkeeinträge speichern Name und kcal selbst und bleiben bei Änderung oder Löschen unberührt.
package de.apps.kilocoach.intake.drinks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.food.FoodCatalog
import de.apps.kilocoach.domain.food.FoodItem
import de.apps.kilocoach.domain.intake.DrinkAmounts
import de.apps.kilocoach.domain.intake.DrinkTypeValidation
import de.apps.kilocoach.domain.intake.IntakeLimits
import de.apps.kilocoach.domain.intake.DrinkTypeValidator
import de.apps.kilocoach.domain.model.DrinkType
import de.apps.kilocoach.domain.repository.DrinkTypeRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.intake.IntakeDependencies
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

/** Katalogsuche im Dialog (D-106): Vorhandensein = Sheet offen; [results] gehören zu [query]. */
data class DrinkCatalogState(val query: String = "", val results: List<FoodItem> = emptyList())

/** Dialog „Getränk“: [type] ist `null` bei „Neues Getränk“; [validation] enthält die Fehler nach einem Speicherversuch. */
data class DrinkTypeEditState(
    val type: DrinkType?,
    val name: String,
    val kcalText: String,
    val amountsMl: Set<Int>,
    val validation: DrinkTypeValidation? = null,
    val confirmDelete: Boolean = false,
    val catalog: DrinkCatalogState? = null,
    val favorite: Boolean = true,
)

data class DrinkTypeListUiState(val types: List<DrinkType> = emptyList(), val edit: DrinkTypeEditState? = null)

class DrinkTypeListViewModel(
    private val repository: DrinkTypeRepository,
    private val clock: Clock,
    private val foodCatalog: FoodCatalog,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : ViewModel() {
    private val edit = MutableStateFlow<DrinkTypeEditState?>(null)
    private val searchQuery = MutableStateFlow("")

    init {
        viewModelScope.launch { observeSearch() }
    }

    /** Suche mit 300 ms Entprellung; leerer Text ergibt keine Treffer. Ergebnisse gelten nur, solange das Sheet offen ist. */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private suspend fun observeSearch() {
        searchQuery.debounce(SEARCH_DEBOUNCE_MS).mapLatest { q ->
            if (q.isBlank()) emptyList() else runCatching { foodCatalog.search(q.trim(), codePrefixes = FoodCatalog.DRINK_GROUPS) }.getOrDefault(emptyList())
        }.collect { results -> update { e -> e.copy(catalog = e.catalog?.copy(results = results)) } }
    }

    val state: StateFlow<DrinkTypeListUiState> = combine(repository.observeAll(), edit) { types, e ->
        DrinkTypeListUiState(types.sortedBy { it.name.lowercase() }, e)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DrinkTypeListUiState())

    fun onNew() = edit.update { DrinkTypeEditState(null, "", "", DrinkAmounts.DEFAULT_ML.toSet(), favorite = true) }

    fun onEdit(type: DrinkType) = edit.update { DrinkTypeEditState(type, type.name, type.kcalPerLiter.toString(), type.amountsMl.toSet(), favorite = type.favorite) }

    fun onNameChange(text: String) = update { it.copy(name = text, validation = null) }

    fun onKcalChange(text: String) = update { it.copy(kcalText = text, validation = null) }

    /** Schaltet eine Schnellmenge ein oder aus. */
    fun onToggleAmount(ml: Int) = update { it.copy(amountsMl = if (ml in it.amountsMl) it.amountsMl - ml else it.amountsMl + ml, validation = null) }

    fun onFavoriteChange(value: Boolean) = update { it.copy(favorite = value) }

    /** Stern in der Zeile (D-110): schaltet den Favoriten sofort um und speichert mit neuem updatedAt. */
    fun onToggleFavorite(type: DrinkType) {
        viewModelScope.launch { repository.upsert(type.copy(favorite = !type.favorite, updatedAt = clock.now())) }
    }

    fun onOpenCatalog() {
        searchQuery.value = ""
        update { it.copy(catalog = DrinkCatalogState()) }
    }

    fun onCatalogQuery(text: String) {
        searchQuery.value = text
        update { e -> e.copy(catalog = e.catalog?.copy(query = text)) }
    }

    fun onCatalogDismiss() = update { it.copy(catalog = null) }

    /** Übernimmt Name (höchstens 60 Zeichen, D-11) und kcal/l = round(kcal/100 g × 10) aus dem Katalog; die Dichte bleibt unberücksichtigt (D-106). */
    fun onCatalogPick(item: FoodItem) {
        searchQuery.value = ""
        update {
            it.copy(
                name = item.name.take(IntakeLimits.MAX_NAME_LENGTH),
                kcalText = (item.kcalPer100g * 10).roundToInt().toString(),
                validation = null,
                catalog = null,
            )
        }
    }

    private fun update(change: (DrinkTypeEditState) -> DrinkTypeEditState) = edit.update { e -> e?.let(change) }

    fun onDismiss() = edit.update { null }

    /** Speichert ein neues Getränk oder die Änderung; ein neuer kcal/l-Wert gilt nur für künftige Eingaben. */
    fun onSave() {
        val e = edit.value ?: return
        viewModelScope.launch {
            val validation = DrinkTypeValidator.validate(e.name, e.kcalText, e.amountsMl, repository.observeAll().first(), e.type?.id)
            val input = validation.input
            if (input == null) {
                update { it.copy(validation = validation) }
                return@launch
            }
            val now = clock.now()
            val type = e.type?.copy(name = input.name, kcalPerLiter = input.kcalPerLiter, amountsMl = input.amountsMl, favorite = e.favorite, updatedAt = now)
                ?: DrinkType(newId(), now, input.name, input.kcalPerLiter, input.amountsMl, e.favorite)
            repository.upsert(type)
            edit.update { null }
        }
    }

    fun onDeleteRequest() = update { it.copy(confirmDelete = true) }

    fun onDeleteCancel() = update { it.copy(confirmDelete = false) }

    /** Löschen nach Bestätigung; bestehende Einträge behalten Name und kcal. */
    fun onDeleteConfirm() {
        val type = edit.value?.type ?: return
        viewModelScope.launch {
            repository.delete(type.id)
            edit.update { null }
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 300L

        fun factory(deps: IntakeDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer { DrinkTypeListViewModel(deps.drinkTypeRepository, deps.clock, deps.foodCatalog) }
        }
    }
}
