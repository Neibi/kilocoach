// Diese Datei ist ein In-Memory-Fake des AiModelRepository auf MutableStateFlow-Basis, mit denselben Regeln wie die DataStore-Variante (AiModelsState).
// Tests setzen die Startliste über den Konstruktor; es gibt keine Persistenz.
// Genutzt wird er in den Tests von ai-estimation und feature-profile über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.repository.AiModelRepository
import de.apps.kilocoach.domain.settings.AiModelConfig
import de.apps.kilocoach.domain.settings.AiModelsState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Fake für [AiModelRepository]. */
class FakeAiModelRepository(initial: AiModelsState = AiModelsState.DEFAULT) : AiModelRepository {
    private val state = MutableStateFlow(initial)

    override fun observe(): Flow<AiModelsState> = state

    override suspend fun add(config: AiModelConfig): Boolean = change { it.withAdded(config) }

    override suspend fun remove(config: AiModelConfig): Boolean = change { it.withRemoved(config) }

    override suspend fun setActive(config: AiModelConfig) {
        change { it.withActive(config) }
    }

    private fun change(f: (AiModelsState) -> AiModelsState?): Boolean {
        val next = f(state.value) ?: return false
        state.value = next
        return true
    }
}
