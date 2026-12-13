// Diese Datei ist das ViewModel der Typenverwaltung: es zeigt die Aktivitätstypen aus dem ActivityTypeRepository und verwaltet den Editor-Dialog.
// Geprüft wird mit ActivityValidator, Löschen läuft über DeleteActivityType (blockiert, solange Einträge den Typ verwenden); ActivityTypeScreen zeigt den Zustand.
// Alle Typen haben nur Name und MET (D-113).
package de.apps.kilocoach.activity.types

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.activity.ActivityDependencies
import de.apps.kilocoach.activity.inputText
import de.apps.kilocoach.domain.activity.ActivityError
import de.apps.kilocoach.domain.activity.ActivityField
import de.apps.kilocoach.domain.activity.ActivityValidator
import de.apps.kilocoach.domain.activity.DeleteActivityType
import de.apps.kilocoach.domain.activity.DeleteActivityTypeResult
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import de.apps.kilocoach.domain.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** Editor: [type] ist `null` bei „Neuer Typ“. [deleteBlocked] zeigt den Hinweis, dass Einträge den Typ verwenden. */
data class TypeEditState(
    val type: ActivityType?,
    val name: String,
    val metText: String,
    val errors: Map<ActivityField, ActivityError> = emptyMap(),
    val deleteBlocked: Boolean = false,
)

data class TypeListUiState(val types: List<ActivityType> = emptyList(), val edit: TypeEditState? = null)

class ActivityTypeViewModel(
    private val typeRepository: ActivityTypeRepository,
    private val deleteActivityType: DeleteActivityType,
    private val clock: Clock,
    initialEditId: String? = null,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : ViewModel() {
    private val edit = MutableStateFlow<TypeEditState?>(null)

    val state: StateFlow<TypeListUiState> = combine(typeRepository.observeAll(), edit) { types, e ->
        TypeListUiState(types.sortedBy { it.name.lowercase() }, e)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TypeListUiState())

    init {
        if (initialEditId != null) {
            viewModelScope.launch {
                typeRepository.observeAll().first().firstOrNull { it.id == initialEditId }?.let(::onEdit)
            }
        }
    }

    fun onNew() {
        edit.value = TypeEditState(null, "", "")
    }

    fun onEdit(type: ActivityType) {
        edit.value = TypeEditState(
            type = type,
            name = type.name,
            metText = type.met?.let(::inputText) ?: "",
        )
    }

    fun onNameChange(text: String) = update { it.copy(name = text, errors = it.errors - ActivityField.NAME) }

    fun onMetChange(text: String) = update { it.copy(metText = text, errors = it.errors - ActivityField.MET) }

    private fun update(change: (TypeEditState) -> TypeEditState) = edit.update { it?.let(change) }

    fun onDismiss() {
        edit.value = null
    }

    fun onSave() {
        val e = edit.value ?: return
        viewModelScope.launch {
            val existing = typeRepository.observeAll().first()
            val v = ActivityValidator.validateType(e.name, e.metText, existing, e.type?.id)
            val input = v.input
            if (input == null) {
                update { it.copy(errors = v.errors) }
                return@launch
            }
            val now = clock.now()
            val type = e.type?.copy(name = input.name, met = input.met, updatedAt = now)
                ?: ActivityType(newId(), now, input.name, input.met, null)
            typeRepository.upsert(type)
            edit.value = null
        }
    }

    /** „Löschen“ im Editor: nur, wenn kein Eintrag den Typ verwendet, sonst erscheint der Hinweis. */
    fun onDelete() {
        val type = edit.value?.type ?: return
        viewModelScope.launch {
            when (deleteActivityType(type.id)) {
                DeleteActivityTypeResult.DELETED -> edit.value = null
                DeleteActivityTypeResult.BLOCKED_HAS_ENTRIES -> update { it.copy(deleteBlocked = true) }
            }
        }
    }

    companion object {
        fun factory(deps: ActivityDependencies, editTypeId: String?): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ActivityTypeViewModel(deps.activityTypeRepository, deps.deleteActivityType, deps.clock, editTypeId)
            }
        }
    }
}
