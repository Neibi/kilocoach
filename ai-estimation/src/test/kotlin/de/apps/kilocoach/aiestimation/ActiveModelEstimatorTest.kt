// Diese Testdatei prüft ActiveModelEstimator mit FakeAiModelRepository und Fake-Schätzern: Delegation an den Anbieter und die Modell-ID
// des aktiven Eintrags, Wechsel ohne Neustart, capability() ohne Key des aktiven Anbieters activeProviderName() und die Nano-Auswahl (kein Key nötig, activeIsOnDevice).
package de.apps.kilocoach.aiestimation

import de.apps.kilocoach.domain.fake.FakeAiModelRepository
import de.apps.kilocoach.domain.repository.SecretStore
import de.apps.kilocoach.domain.settings.AiModelConfig
import de.apps.kilocoach.domain.settings.AiProvider
import de.apps.kilocoach.domain.settings.DEFAULT_AI_MODELS
import de.apps.kilocoach.domain.settings.GEMINI_API_KEY
import de.apps.kilocoach.domain.settings.NANO_MODEL
import de.apps.kilocoach.domain.settings.OPENROUTER_API_KEY
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals

private class ActiveMapSecretStore(initial: Map<String, String>) : SecretStore {
    private val map = initial.toMutableMap()
    override suspend fun get(key: String): String? = map[key]
    override suspend fun put(key: String, value: String) { map[key] = value }
    override suspend fun clear(key: String) { map.remove(key) }
}

private class TaggedEstimator(val tag: String, val calls: MutableList<String>) : CalorieEstimator {
    override suspend fun capability() = EstimatorCapability.AVAILABLE
    override suspend fun estimate(image: ByteArray): EstimateResult {
        calls += tag
        return EstimateResult.Failure(EstimateError.Unavailable)
    }
}

class ActiveModelEstimatorTest {
    private val or = DEFAULT_AI_MODELS[0]
    private val gem = DEFAULT_AI_MODELS[1]
    private val calls = mutableListOf<String>()
    private val repo = FakeAiModelRepository()

    private fun estimator(vararg keys: String) = ActiveModelEstimator(
        repo,
        ActiveMapSecretStore(keys.associateWith { "k" }),
        { TaggedEstimator("or:$it", calls) },
        { TaggedEstimator("gem:$it", calls) },
        TaggedEstimator("nano", calls),
    )

    @Test fun delegatesToActiveProviderAndSwitchesWithoutRestart() = runTest {
        val e = estimator(OPENROUTER_API_KEY, GEMINI_API_KEY)
        e.estimate(byteArrayOf(1))
        repo.setActive(gem)
        e.estimate(byteArrayOf(1))
        assertEquals(listOf("or:${or.modelId}", "gem:${gem.modelId}"), calls)
    }

    @Test fun usesModelIdOfActiveEntry() = runTest {
        val x = AiModelConfig(AiProvider.GEMINI, "gemini-x")
        repo.add(x)
        repo.setActive(x)
        estimator(GEMINI_API_KEY).estimate(byteArrayOf(1))
        assertEquals(listOf("gem:gemini-x"), calls)
    }

    @Test fun capabilityNotConfiguredWithoutKeyOfActiveProvider() = runTest {
        val e = estimator(OPENROUTER_API_KEY)
        assertEquals(EstimatorCapability.AVAILABLE, e.capability())
        repo.setActive(gem)
        assertEquals(EstimatorCapability.NOT_CONFIGURED, e.capability())
    }

    @Test fun activeProviderName() = runTest {
        val e = estimator()
        assertEquals("OpenRouter", e.activeProviderName())
        repo.setActive(gem)
        assertEquals("Google Gemini", e.activeProviderName())
    }

    @Test fun nanoNeedsNoKeyAndIsOnDevice() = runTest {
        val e = estimator()
        assertEquals(false, e.activeIsOnDevice())
        repo.setActive(NANO_MODEL)
        assertEquals(true, e.activeIsOnDevice())
        assertEquals(EstimatorCapability.AVAILABLE, e.capability())
        e.estimate(byteArrayOf(1))
        assertEquals(listOf("nano"), calls)
        assertEquals("Gemini Nano", e.activeProviderName())
    }
}
