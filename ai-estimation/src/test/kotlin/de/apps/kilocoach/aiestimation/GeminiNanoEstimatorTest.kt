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

private class FakeNano(var status: OnDeviceStatus = OnDeviceStatus.AVAILABLE) : NanoClient {
    var reply: String? = null
    var statusError = false
    var generateError = false
    var generateCalls = 0
    var downloadCalls = 0
    var downloadGate: CompletableDeferred<Boolean>? = null
    override suspend fun status(): OnDeviceStatus = if (statusError) error("boom") else status
    override suspend fun download(): Boolean {
        downloadCalls++
        return downloadGate?.await() ?: true
    }
    override suspend fun generate(image: ByteArray, prompt: String): String? {
        generateCalls++
        if (generateError) error("boom")
        return reply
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
        val est = assertIs<EstimateResult.Success>(r).estimate
        assertEquals("Pasta", est.name)
        assertEquals(1, est.components.size)
    }

    @Test fun simpleJsonGivesFallbackKcal() = runTest {
        val fake = FakeNano().apply { reply = """{"name":"Pasta","kcal":720}""" }
        val est = assertIs<EstimateResult.Success>(GeminiNanoEstimator(fake, backgroundScope).estimate(img)).estimate
        assertEquals(720, est.fallbackKcal)
    }

    @Test fun textWithoutJsonOrNullIsInvalidResponse() = runTest {
        val fake = FakeNano().apply { reply = "Das sieht lecker aus." }
        val e = GeminiNanoEstimator(fake, backgroundScope)
        assertEquals(EstimateResult.Failure(EstimateError.InvalidResponse), e.estimate(img))
        fake.reply = null
        assertEquals(EstimateResult.Failure(EstimateError.InvalidResponse), e.estimate(img))
    }

    @Test fun notAvailableIsUnavailableWithoutGenerate() = runTest {
        for (s in listOf(OnDeviceStatus.DOWNLOADABLE, OnDeviceStatus.DOWNLOADING, OnDeviceStatus.UNAVAILABLE)) {
            val fake = FakeNano(s).apply { reply = """{"name":"x","kcal":5}""" }
            assertEquals(EstimateResult.Failure(EstimateError.Unavailable), GeminiNanoEstimator(fake, backgroundScope).estimate(img))
            assertEquals(0, fake.generateCalls)
        }
    }

    @Test fun exceptionsGiveUnavailable() = runTest {
        val fake = FakeNano().apply { generateError = true }
        val e = GeminiNanoEstimator(fake, backgroundScope)
        assertEquals(EstimateResult.Failure(EstimateError.Unavailable), e.estimate(img))
        fake.statusError = true
        assertEquals(EstimatorCapability.UNAVAILABLE, e.capability())
        assertEquals(EstimateResult.Failure(EstimateError.Unavailable), e.estimate(img))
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
