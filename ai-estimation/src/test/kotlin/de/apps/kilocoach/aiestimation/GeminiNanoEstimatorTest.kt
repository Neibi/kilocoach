// Diese Testdatei prüft GeminiNanoEstimator mit einem Fake-NanoClient: Bestandteil-JSON, einfache Form (fallbackKcal), Text ohne JSON,
// nicht verfügbares Modell (kein generate-Aufruf), Ausnahmen, Statusabbildung und dass startDownload nur einmal lädt (erneut nur nach Fehlschlag).
package de.apps.kilocoach.aiestimation

import de.apps.kilocoach.domain.settings.OnDeviceStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private class FakeNano(var status: OnDeviceStatus = OnDeviceStatus.AVAILABLE) : NanoClient {
    var reply: String? = null
    val replies = mutableListOf<NanoResponse>()
    val prompts = mutableListOf<String>()
    var statusError = false
    var generateError = false
    var inferenceError: NanoInferenceException? = null
    var generateCalls = 0
    var downloadCalls = 0
    var downloadGate: CompletableDeferred<Boolean>? = null
    override suspend fun status(): OnDeviceStatus = if (statusError) error("boom") else status
    override suspend fun download(): Boolean {
        downloadCalls++
        return downloadGate?.await() ?: true
    }
    override suspend fun generate(image: ByteArray, prompt: String): NanoResponse {
        generateCalls++
        prompts.add(prompt)
        inferenceError?.let { throw it }
        if (generateError) error("boom")
        return if (replies.isNotEmpty()) replies.removeAt(0) else NanoResponse(reply, NanoFinishReason.STOP)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GeminiNanoEstimatorTest {
    private val img = byteArrayOf(1)

    @Test fun componentJsonGivesSuccessWithComponents() = runTest {
        val fake = FakeNano().apply {
            reply = """{"name":"Pasta","components":[{"name":"Nudeln, gekocht","grams":250,"kcalPer100g":150}]}"""
        }
        val r = GeminiNanoEstimator(fake, backgroundScope).estimate(img)
        val success = assertIs<EstimateResult.Success>(r)
        assertTrue(success.diagnostic.orEmpty().contains("JSON erfolgreich"))
        assertTrue(success.diagnostic.orEmpty().contains("Dauer:"))
        val est = success.estimate
        assertEquals("Pasta", est.name)
        assertEquals(1, est.components.size)
        assertEquals(1, fake.generateCalls)
        assertEquals(listOf(MealPrompt.NANO), fake.prompts)
    }

    @Test fun simpleJsonGivesFallbackKcal() = runTest {
        val fake = FakeNano().apply { reply = """{"name":"Pasta","kcal":720}""" }
        val est = assertIs<EstimateResult.Success>(GeminiNanoEstimator(fake, backgroundScope).estimate(img)).estimate
        assertEquals(720, est.fallbackKcal)
    }

    @Test fun textWithoutJsonOrNullIsInvalidResponse() = runTest {
        val fake = FakeNano().apply { reply = "Das sieht lecker aus." }
        val e = GeminiNanoEstimator(fake, backgroundScope)
        val invalid = assertIs<EstimateResult.Failure>(e.estimate(img))
        assertEquals(EstimateError.InvalidResponse, invalid.error)
        assertTrue(invalid.diagnostic.orEmpty().contains("Das sieht lecker aus."))
        fake.reply = null
        val empty = assertIs<EstimateResult.Failure>(e.estimate(img))
        assertEquals(EstimateError.InvalidResponse, empty.error)
        assertTrue(empty.diagnostic.orEmpty().contains("Leere KI-Antwort"))
    }

    @Test fun truncatedReplyIsRetriedWithCompactPrompt() = runTest {
        val fake = FakeNano().apply {
            replies.add(NanoResponse("""{"name":"Schnitzel","components":[{"name":"Schnitzel""", NanoFinishReason.MAX_TOKENS))
            replies.add(NanoResponse("""{"name":"Schnitzel","components":[{"name":"Schnitzel","grams":170,"kcalPer100g":220}]}""", NanoFinishReason.STOP))
        }
        val success = assertIs<EstimateResult.Success>(GeminiNanoEstimator(fake, backgroundScope).estimate(img))
        assertEquals("Schnitzel", success.estimate.name)
        assertEquals(listOf(MealPrompt.NANO, MealPrompt.NANO_RETRY), fake.prompts)
        assertTrue(success.diagnostic.orEmpty().contains("MAX_TOKENS"))
        assertTrue(success.diagnostic.orEmpty().contains("STOP"))
    }

    @Test fun incompleteOuterObjectIsNotAccepted() = runTest {
        val fake = FakeNano().apply {
            reply = """{"name":"Essen","components":[{"name":"x","kcal":720}"""
        }
        val failure = assertIs<EstimateResult.Failure>(GeminiNanoEstimator(fake, backgroundScope).estimate(img))
        assertEquals(EstimateError.InvalidResponse, failure.error)
        assertEquals(2, fake.generateCalls)
    }

    @Test fun notAvailableIsUnavailableWithoutGenerate() = runTest {
        for (s in listOf(OnDeviceStatus.DOWNLOADABLE, OnDeviceStatus.DOWNLOADING, OnDeviceStatus.UNAVAILABLE)) {
            val fake = FakeNano(s).apply { reply = """{"name":"x","kcal":5}""" }
            val failure = assertIs<EstimateResult.Failure>(GeminiNanoEstimator(fake, backgroundScope).estimate(img))
            assertEquals(EstimateError.Unavailable, failure.error)
            assertTrue(failure.diagnostic.orEmpty().contains(s.name))
            assertEquals(0, fake.generateCalls)
        }
    }

    @Test fun exceptionsGiveUnavailable() = runTest {
        val fake = FakeNano().apply { generateError = true }
        val e = GeminiNanoEstimator(fake, backgroundScope)
        val generationFailure = assertIs<EstimateResult.Failure>(e.estimate(img))
        assertEquals(EstimateError.Unavailable, generationFailure.error)
        assertTrue(generationFailure.diagnostic.orEmpty().contains("boom"))
        fake.statusError = true
        assertEquals(EstimatorCapability.UNAVAILABLE, e.capability())
        val statusFailure = assertIs<EstimateResult.Failure>(e.estimate(img))
        assertEquals(EstimateError.Unavailable, statusFailure.error)
        assertTrue(statusFailure.diagnostic.orEmpty().contains("Statusabfrage"))
    }

    @Test fun inferenceFailurePreservesTechnicalDetails() = runTest {
        val fake = FakeNano().apply { inferenceError = NanoInferenceException("AICore-Fehlercode: 607") }
        val failure = assertIs<EstimateResult.Failure>(GeminiNanoEstimator(fake, backgroundScope).estimate(img))
        assertEquals(EstimateError.InvalidResponse, failure.error)
        assertTrue(failure.diagnostic.orEmpty().contains("AICore-Fehlercode: 607"))
    }

    @Test fun capabilityMapping() = runTest {
        val fake = FakeNano()
        val e = GeminiNanoEstimator(fake, backgroundScope)
        assertEquals(EstimatorCapability.AVAILABLE, e.capability())
        fake.status = OnDeviceStatus.DOWNLOADABLE
        assertEquals(EstimatorCapability.DOWNLOADABLE, e.capability())
        fake.status = OnDeviceStatus.DOWNLOADING
        assertEquals(EstimatorCapability.DOWNLOADABLE, e.capability())
        fake.status = OnDeviceStatus.UNAVAILABLE
        assertEquals(EstimatorCapability.UNAVAILABLE, e.capability())
    }

    @Test fun startDownloadTwiceLoadsOnceAndReportsDownloading() = runTest {
        val fake = FakeNano(OnDeviceStatus.DOWNLOADABLE).apply { downloadGate = CompletableDeferred() }
        val e = GeminiNanoEstimator(fake, kotlinx.coroutines.CoroutineScope(UnconfinedTestDispatcher(testScheduler)))
        e.startDownload()
        e.startDownload()
        assertEquals(1, fake.downloadCalls)
        assertEquals(OnDeviceStatus.DOWNLOADING, e.status())
        fake.downloadGate!!.complete(true)
        fake.status = OnDeviceStatus.AVAILABLE
        assertEquals(OnDeviceStatus.AVAILABLE, e.status())
        e.startDownload()
        assertEquals(1, fake.downloadCalls)
    }

    @Test fun failedDownloadMayBeRetried() = runTest {
        val fake = FakeNano(OnDeviceStatus.DOWNLOADABLE).apply { downloadGate = CompletableDeferred(false) }
        val e = GeminiNanoEstimator(fake, kotlinx.coroutines.CoroutineScope(UnconfinedTestDispatcher(testScheduler)))
        e.startDownload()
        assertEquals(OnDeviceStatus.DOWNLOADABLE, e.status())
        e.startDownload()
        assertEquals(2, fake.downloadCalls)
    }
}
