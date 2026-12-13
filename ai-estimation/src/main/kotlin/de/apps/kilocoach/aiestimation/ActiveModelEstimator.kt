// Diese Datei ist der CalorieEstimator der App (25c): bei jedem Aufruf liest er das aktive Modell aus dem AiModelRepository (core-domain)
// und delegiert an den Schätzer des Anbieters (OpenRouter, Gemini oder Gemini Nano auf dem Gerät, D-94), sodass ein Wechsel ohne Neustart wirkt. Die Schätzer entstehen über
// Fabriken (Modell-ID -> Schätzer), AppContainer (:app) übergibt sie samt dem Nano-Schätzer; die Foto-UI (26) nutzt auch activeProviderName() für Hinweise.
package de.apps.kilocoach.aiestimation

import de.apps.kilocoach.domain.repository.AiModelRepository
import de.apps.kilocoach.domain.repository.SecretStore
import de.apps.kilocoach.domain.settings.AiModelConfig
import de.apps.kilocoach.domain.settings.AiProvider
import de.apps.kilocoach.domain.settings.GEMINI_API_KEY
import de.apps.kilocoach.domain.settings.OPENROUTER_API_KEY
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

class ActiveModelEstimator(
    private val aiModels: AiModelRepository,
    private val secretStore: SecretStore,
    private val openRouter: (modelId: String) -> CalorieEstimator,
    private val gemini: (modelId: String) -> CalorieEstimator,
    private val nano: CalorieEstimator,
) : CalorieEstimator {

    /** `NOT_CONFIGURED` ohne Key des aktiven Anbieters, sonst der Zustand des Anbieter-Schätzers. */
    override suspend fun capability(): EstimatorCapability {
        val active = aiModels.observe().first().active
        if (active.provider == AiProvider.NANO) return nano.capability()
        return if (hasKey(active.provider)) delegate(active).capability() else EstimatorCapability.NOT_CONFIGURED
    }

    override suspend fun estimate(image: ByteArray): EstimateResult = delegate(aiModels.observe().first().active).estimate(image)

    /** Anzeigename des aktiven Anbieters (Markenname, kein UI-Text). */
    suspend fun activeProviderName(): String = when (aiModels.observe().first().active.provider) {
        AiProvider.OPENROUTER -> PROVIDER_NAME_OPENROUTER
        AiProvider.GEMINI -> PROVIDER_NAME_GEMINI
        AiProvider.NANO -> PROVIDER_NAME_NANO
    }

    /** `true`, wenn das aktive Modell auf dem Gerät läuft (das Foto wird dann nicht übertragen). */
    suspend fun activeIsOnDevice(): Boolean = aiModels.observe().first().active.provider == AiProvider.NANO

    private fun delegate(config: AiModelConfig): CalorieEstimator = when (config.provider) {
        AiProvider.OPENROUTER -> openRouter(config.modelId)
        AiProvider.GEMINI -> gemini(config.modelId)
        AiProvider.NANO -> nano
    }

    private suspend fun hasKey(provider: AiProvider): Boolean = try {
        val name = if (provider == AiProvider.GEMINI) GEMINI_API_KEY else OPENROUTER_API_KEY // NANO wird vorher abgefangen
        !secretStore.get(name).isNullOrBlank()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    companion object {
        const val PROVIDER_NAME_OPENROUTER = "OpenRouter"
        const val PROVIDER_NAME_GEMINI = "Google Gemini"
        const val PROVIDER_NAME_NANO = "Gemini Nano"
    }
}
