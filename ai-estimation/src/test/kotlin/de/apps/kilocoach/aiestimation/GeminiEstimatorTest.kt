// Diese Testdatei prüft GeminiEstimator gegen einen MockWebServer: Request (Pfad mit ":generateContent", Header statt Key in der URL, inline_data),
// Erfolg mit drei Bestandteilen und die Fehlerabbildung (kein Key, 400 API_KEY_INVALID, anderes 400, 401, 429, 404, 503, Verbindungsfehler,
// fehlende Kandidaten, Antwort ohne Text). Der SecretStore ist ein kleiner Fake.
package de.apps.kilocoach.aiestimation

import de.apps.kilocoach.domain.repository.SecretStore
import de.apps.kilocoach.domain.settings.GEMINI_API_KEY
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private class GeminiMapSecretStore(initial: Map<String, String> = emptyMap()) : SecretStore {
    private val map = initial.toMutableMap()
    override suspend fun get(key: String): String? = map[key]
    override suspend fun put(key: String, value: String) { map[key] = value }
    override suspend fun clear(key: String) { map.remove(key) }
}

class GeminiEstimatorTest {
    private lateinit var server: MockWebServer
    private val client = OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS).build()
    private val bolognese = """{\"name\":\"Spaghetti Bolognese\",\"components\":[{\"name\":\"Spaghetti, gekocht\",\"grams\":250,\"kcalPer100g\":150},{\"name\":\"Bolognese-Soße\",\"grams\":150,\"kcalPer100g\":110},{\"name\":\"Parmesan\",\"grams\":10,\"kcalPer100g\":390}]}"""

    @Before fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After fun tearDown() {
        runCatching { server.close() }
    }

    private fun estimator(key: String? = "test-key", model: String = "gemini-x") = GeminiEstimator(
        client,
        GeminiMapSecretStore(if (key == null) emptyMap() else mapOf(GEMINI_API_KEY to key)),
        model,
        server.url("/v1beta/"),
    )

    private fun candidates(text: String, finish: String = "STOP") =
        """{"candidates":[{"content":{"parts":[{"text":"$text"}]},"finishReason":"$finish"}]}"""

    private fun enqueue(code: Int, body: String = "") = server.enqueue(MockResponse.Builder().code(code).body(body).build())

    private suspend fun failure(e: GeminiEstimator): EstimateError =
        assertIs<EstimateResult.Failure>(e.estimate(byteArrayOf(1, 2, 3))).error

    @Test fun successSendsExpectedRequest() = runTest {
        enqueue(200, candidates(bolognese))
        val success = assertIs<EstimateResult.Success>(estimator().estimate(byteArrayOf(1, 2, 3)))
        assertEquals(3, success.estimate.components.size)
        val request = server.takeRequest()
        assertEquals("/v1beta/models/gemini-x:generateContent", request.url.encodedPath)
        assertEquals("test-key", request.headers["x-goog-api-key"])
        assertFalse(request.url.toString().contains("test-key"))
        assertEquals(null, request.url.encodedQuery)
        val body = request.body!!.utf8()
        assertTrue(body.contains("\"inline_data\""))
        assertTrue(body.contains("\"mime_type\":\"image/jpeg\""))
        assertTrue(body.contains("\"data\":\"AQID\""))
        assertTrue(body.contains("\"temperature\":0.2"))
        assertTrue(body.contains("\"responseMimeType\":\"application/json\""))
        assertFalse(body.contains("test-key"))
    }

    @Test fun textFromSeveralPartsIsJoined() = runTest {
        val half = bolognese.indexOf(",") + 1
        enqueue(
            200,
            """{"candidates":[{"content":{"parts":[{"text":"${bolognese.take(half)}"},{"text":"${bolognese.drop(half)}"}]},"finishReason":"STOP"}]}""",
        )
        assertIs<EstimateResult.Success>(estimator().estimate(byteArrayOf(1)))
    }

    @Test fun modelIdIsEncodedAsOnePathSegment() = runTest {
        enqueue(200, candidates(bolognese))
        estimator(model = "tunedModels/my model").estimate(byteArrayOf(1))
        assertEquals("/v1beta/models/tunedModels%2Fmy%20model:generateContent", server.takeRequest().url.encodedPath)
    }

    @Test fun httpErrors() = runTest {
        enqueue(429)
        assertEquals(EstimateError.RateLimited, failure(estimator()))
        enqueue(400, """{"error":{"code":400,"message":"API key not valid.","details":[{"reason":"API_KEY_INVALID"}]}}""")
        assertEquals(EstimateError.NoKey, failure(estimator()))
        enqueue(400, """{"error":{"code":400,"message":"Bad request","status":"INVALID_ARGUMENT"}}""")
        assertEquals(EstimateError.Unavailable, failure(estimator()))
        enqueue(401)
        assertEquals(EstimateError.NoKey, failure(estimator()))
        enqueue(403)
        assertEquals(EstimateError.NoKey, failure(estimator()))
        enqueue(404)
        assertEquals(EstimateError.Unavailable, failure(estimator()))
        enqueue(503)
        assertEquals(EstimateError.Unavailable, failure(estimator()))
    }

    @Test fun networkFailure() = runTest {
        val e = estimator()
        server.close()
        assertEquals(EstimateError.Network, failure(e))
    }

    @Test fun missingOrBlankKeyMakesNoRequest() = runTest {
        assertEquals(EstimateError.NoKey, failure(estimator(key = null)))
        assertEquals(EstimateError.NoKey, failure(estimator(key = "  ")))
        assertEquals(0, server.requestCount)
    }

    @Test fun invalidContent() = runTest {
        enqueue(200, """{"candidates":[]}""")
        assertEquals(EstimateError.InvalidResponse, failure(estimator()))
        enqueue(200, """{"promptFeedback":{"blockReason":"SAFETY"}}""")
        assertEquals(EstimateError.InvalidResponse, failure(estimator()))
        enqueue(200, """{"candidates":[{"finishReason":"SAFETY"}]}""")
        assertEquals(EstimateError.InvalidResponse, failure(estimator()))
        enqueue(200, candidates("kein JSON"))
        assertEquals(EstimateError.InvalidResponse, failure(estimator()))
        enqueue(200, "das ist kein JSON")
        assertEquals(EstimateError.InvalidResponse, failure(estimator()))
    }

    @Test fun capability() = runTest {
        assertEquals(EstimatorCapability.NOT_CONFIGURED, estimator(key = null).capability())
        assertEquals(EstimatorCapability.AVAILABLE, estimator().capability())
    }
}
