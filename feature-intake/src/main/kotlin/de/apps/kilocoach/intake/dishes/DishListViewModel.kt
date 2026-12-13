// Diese Datei ist das ViewModel der Gerichteliste: sie teilt die Gerichte aus dem DishRepository in Favoriten und übrige (splitDishes, Suchtext, Stern), fügt ein angetipptes Gericht
// über AddDishToDay dem gewählten Tag hinzu (Rückgängig löscht nur den neuen Eintrag) und verwaltet den Dialog zum Anlegen, Bearbeiten und Löschen.
// Das Stift-Symbol eines Gerichts mit Bestandteilen und „Mit Bestandteilen bearbeiten“ im Dialog lösen das Ereignis openDish aus (36b, D-104), das IntakeScreen an IntakeGraph weitergibt.
// IntakeScreen zeigt den Zustand mit DishList und DishEditDialog; Anlegen und Ändern laufen über SaveDish (DishValidator, Dublette), den gewählten Tag liefert IntakeViewModel.
package de.apps.kilocoach.intake.dishes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.intake.AddDishToDay
import de.apps.kilocoach.domain.intake.IntakeError
import de.apps.kilocoach.domain.intake.IntakeField
import de.apps.kilocoach.domain.intake.splitDishes
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.repository.DishRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.IntakeDependencies
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** Dialog „Gericht“: [dish] ist `null` bei „Neues Gericht“; [confirmDelete] zeigt die Löschbestätigung. */
data class DishEditState(
    val dish: Dish?,
    val name: String,
    val kcalText: String,
    val errors: Map<IntakeField, IntakeError> = emptyMap(),
    val confirmDelete: Boolean = false,
)

/** Zustand der Liste: alphabetische [favorites], die übrigen Gerichte [others] (gefiltert nach [search], fürs Sheet), offener [edit]-Dialog und der zuletzt hinzugefügte Eintrag [added] (für „Rückgängig“). */
data class DishListUiState(
    val favorites: List<Dish> = emptyList(),
    val others: List<Dish> = emptyList(),
    val search: String = "",
    val edit: DishEditState? = null,
    val added: IntakeEntry? = null,
)

/** Ziel der Gericht-Seite: [dishId] = bestehendes Gericht (`null` = neues), [name] = vorbelegter Name. */
data class DishPageTarget(val dishId: String?, val name: String)

class DishListViewModel(
    private val dishRepository: DishRepository,
    private val intakeRepository: IntakeRepository,
    private val addDishToDay: AddDishToDay,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : ViewModel() {
    private data class Local(val edit: DishEditState? = null, val added: IntakeEntry? = null, val search: String = "")

    private val saveDish = SaveDish(dishRepository, clock, newId)
    private val local = MutableStateFlow(Local())
    private val openDishChannel = Channel<DishPageTarget>(Channel.BUFFERED)

    /** Einmaliges Ereignis: die Gericht-Seite öffnen (Gericht mit Bestandteilen bzw. „Mit Bestandteilen bearbeiten“). */
    val openDish: Flow<DishPageTarget> = openDishChannel.receiveAsFlow()

    val state: StateFlow<DishListUiState> = combine(dishRepository.observeAll(), local) { dishes, l ->
        val split = splitDishes(dishes, l.search)
        DishListUiState(split.favorites, split.others, l.search, l.edit, l.added)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DishListUiState())

    fun onSearchChange(text: String) = local.update { it.copy(search = text) }

    /** Stern: schaltet das Favoriten-Flag um (upsert mit neuem `updatedAt`). */
    fun onToggleFavorite(dish: Dish) {
        viewModelScope.launch { dishRepository.upsert(dish.copy(favorite = !dish.favorite, updatedAt = clock.now())) }
    }

    /** Antippen: fügt das Gericht dem Tag [date] hinzu. */
    fun onDishClick(dish: Dish, date: LogicalDate) {
        viewModelScope.launch {
            val entry = addDishToDay(dish.id, date)
            local.update { it.copy(added = entry) }
        }
    }

    /** „Rückgängig“: löscht nur den neuen Eintrag; `lastUsedAt` bleibt bewusst. */
    fun onUndoAdd() {
        val entry = local.value.added ?: return
        viewModelScope.launch {
            intakeRepository.delete(entry.id)
            local.update { it.copy(added = null) }
        }
    }

    fun onAddedDismissed() = local.update { it.copy(added = null) }

    fun onNewDish() = local.update { it.copy(edit = DishEditState(null, "", "")) }

    /** Stift-Symbol: Gericht mit Bestandteilen öffnet direkt die Gericht-Seite, sonst der Dialog. */
    fun onEditDish(dish: Dish) {
        if (dish.composition != null) {
            openDishChannel.trySend(DishPageTarget(dish.id, dish.name))
            return
        }
        local.update { it.copy(edit = DishEditState(dish, dish.name, dish.kcal.toString())) }
    }

    /** „Mit Bestandteilen bearbeiten“: schließt den Dialog und öffnet die Gericht-Seite mit dem eingegebenen Namen. */
    fun onEditWithComponents() {
        val edit = local.value.edit ?: return
        openDishChannel.trySend(DishPageTarget(edit.dish?.id, edit.name.trim()))
        local.update { it.copy(edit = null) }
    }

    fun onNameChange(text: String) = updateEdit { it.copy(name = text, errors = it.errors - IntakeField.NAME) }

    fun onKcalChange(text: String) = updateEdit { it.copy(kcalText = text, errors = it.errors - IntakeField.KCAL) }

    private fun updateEdit(change: (DishEditState) -> DishEditState) = local.update { l -> l.copy(edit = l.edit?.let(change)) }

    fun onDismiss() = local.update { it.copy(edit = null) }

    /** Speichert: neues Gericht oder Änderung von Name/kcal (`lastUsedAt` bleibt); bestehende Einträge sind Kopien und bleiben unberührt. */
    fun onSave() {
        val edit = local.value.edit ?: return
        viewModelScope.launch {
            when (val result = saveDish(edit.name, edit.kcalText, edit.dish)) {
                is SaveDishResult.Invalid -> updateEdit { it.copy(errors = result.errors) }
                is SaveDishResult.Saved -> local.update { it.copy(edit = null) }
            }
        }
    }

    fun onDeleteRequest() = updateEdit { it.copy(confirmDelete = true) }

    fun onDeleteCancel() = updateEdit { it.copy(confirmDelete = false) }

    /** Löschen nach Bestätigung; bestehende Einträge mit `dishId` bleiben erhalten. */
    fun onDeleteConfirm() {
        val dish = local.value.edit?.dish ?: return
        viewModelScope.launch {
            dishRepository.delete(dish.id)
            local.update { it.copy(edit = null) }
        }
    }

    companion object {
        fun factory(deps: IntakeDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer { DishListViewModel(deps.dishRepository, deps.intakeRepository, deps.addDishToDay, deps.clock) }
        }
    }
}
