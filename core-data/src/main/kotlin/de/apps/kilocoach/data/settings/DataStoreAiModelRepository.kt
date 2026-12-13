// Diese Datei implementiert das AiModelRepository im Einstellungs-DataStore: die Liste liegt als JSON-Array unter ai_models, das aktive Modell als JSON-Objekt unter ai_active_model.
// Fehlende, leere oder unlesbare Werte ergeben die Startliste (AiModelsState.DEFAULT); die Listenregeln stecken in AiModelsState.
// Eingabe ist der von :app übergebene DataStore, Leser sind ActiveModelEstimator (ai-estimation) und die KI-Einstellungen (feature-profile).
package de.apps.kilocoach.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import de.apps.kilocoach.domain.repository.AiModelRepository
import de.apps.kilocoach.domain.settings.AiModelConfig
import de.apps.kilocoach.domain.settings.AiModelsState
import de.apps.kilocoach.domain.settings.AiProvider
import de.apps.kilocoach.domain.settings.NANO_MODEL
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class DataStoreAiModelRepository(private val dataStore: DataStore<Preferences>) : AiModelRepository {

    @Serializable
    private data class StoredModel(val provider: String, val modelId: String)

    override fun observe(): Flow<AiModelsState> = dataStore.data.map(::read)

    override suspend fun add(config: AiModelConfig): Boolean = change { it.withAdded(config) }

    override suspend fun remove(config: AiModelConfig): Boolean = change { it.withRemoved(config) }

    override suspend fun setActive(config: AiModelConfig) {
        change { it.withActive(config) }
    }

    /** Liest, ändert und schreibt in einer DataStore-Transaktion; `false`, wenn die Regel die Änderung ablehnt. */
    private suspend fun change(f: (AiModelsState) -> AiModelsState?): Boolean {
        var changed = false
        dataStore.edit { prefs ->
            val next = f(read(prefs)) ?: return@edit
            prefs[SettingsKeys.AI_MODELS] = JSON.encodeToString(LIST, next.models.map { it.toStored() })
            prefs[SettingsKeys.AI_ACTIVE_MODEL] = JSON.encodeToString(StoredModel.serializer(), next.active.toStored())
            changed = true
        }
        return changed
    }

    private fun read(prefs: Preferences): AiModelsState {
        val models = runCatching {
            prefs[SettingsKeys.AI_MODELS]?.let { JSON.decodeFromString(LIST, it) }?.map { it.toDomain() }
        }.getOrNull()?.takeIf { it.isNotEmpty() && it.none { m -> m == null } }?.filterNotNull()?.distinct()
            ?: return AiModelsState.DEFAULT
        val active = runCatching {
            prefs[SettingsKeys.AI_ACTIVE_MODEL]?.let { JSON.decodeFromString(StoredModel.serializer(), it) }?.toDomain()
        }.getOrNull()
        return AiModelsState(models, active?.takeIf { it in models || it == NANO_MODEL } ?: models.first())
    }

    private fun AiModelConfig.toStored() = StoredModel(provider.name, modelId)

    private fun StoredModel.toDomain(): AiModelConfig? {
        val p = AiProvider.entries.firstOrNull { it.name == provider } ?: return null
        val id = modelId.trim()
        return if (id.isEmpty()) null else AiModelConfig(p, id)
    }

    private companion object {
        val JSON = Json { ignoreUnknownKeys = true }
        val LIST = ListSerializer(StoredModel.serializer())
    }
}
