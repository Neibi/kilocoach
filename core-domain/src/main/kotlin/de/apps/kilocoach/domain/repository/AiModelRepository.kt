// Diese Datei definiert das Interface für die Modellliste der KI-Schätzung (25c). Implementiert wird es in core-data
// (DataStoreAiModelRepository), in Tests durch FakeAiModelRepository. Gelesen wird es von ActiveModelEstimator (ai-estimation),
// geändert von den KI-Einstellungen (feature-profile); die Listenregeln stehen in AiModelsState.
package de.apps.kilocoach.domain.repository

import de.apps.kilocoach.domain.settings.AiModelConfig
import de.apps.kilocoach.domain.settings.AiModelsState
import kotlinx.coroutines.flow.Flow

/** Zugriff auf Modellliste und aktives Modell. Ohne gespeicherte Werte gilt [AiModelsState.DEFAULT]. */
interface AiModelRepository {

    fun observe(): Flow<AiModelsState>

    /** Fügt ein Modell hinzu (ID getrimmt); `false` bei leerer ID oder Duplikat. */
    suspend fun add(config: AiModelConfig): Boolean

    /** Entfernt ein Modell; `false` beim letzten Eintrag oder unbekanntem Modell. Wird das aktive entfernt, wird der erste aktiv. */
    suspend fun remove(config: AiModelConfig): Boolean

    /** Macht ein Modell aktiv; unbekannte Einträge werden ignoriert. */
    suspend fun setActive(config: AiModelConfig)
}
