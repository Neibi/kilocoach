// Diese Testdatei prüft OpenRouterEstimator gegen einen MockWebServer: Request (Header, Modell, Base64-Bild), Erfolg mit drei Bestandteilen
// und die vollständige Fehlerabbildung (kein Key, 401, 429, 503, Verbindungsfehler, unbrauchbarer Inhalt). Der SecretStore ist ein kleiner Fake.
package de.apps.kilocoach.aiestimation

import de.apps.kilocoach.domain.repository.SecretStore
import de.apps.kilocoach.domain.settings.OPENROUTER_API_KEY
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Before
import java.util.concurrent.TimeUnit
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private class MapSecretStore(initial: Map<String, String> = emptyMap()) : SecretStore {
    private val map = initial.toMutableMap()
    override suspend fun get(key: String): String? = map[key]
    override suspend fun put(key: String, value: String) { map[key] = value }
    override suspend fun clear(key: String) { map.remove(key) }
}

class OpenRouterEstimatorTest {
    private lateinit var server: MockWebServer
    private val client = OkHttpClient.Builder().callTimeout(5, TimeUnit.SECONDS).build()
    private val bolognese = """{"name":"Spaghetti Bolognese","components":[{"name":"Spaghetti, gekocht","grams":250,"kcalPer100g":150},{"name":"Bolognese-Soße","grams":150,"kcalPer100g":110},{"name":"Parmesan","grams":10,"kcalPer100g":390}]}"""

    @Before fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After fun tearDown() {
        runCatching { server.close() }
    }

    private fun estimator(key: String? = "test-key") = OpenRouterEstimator(
        client,
        MapSecretStore(if (key == null) emptyMap() else mapOf(OPENROUTER_API_KEY to key)),
        "vendor/model:free",
        server.url("/api/v1/"),
    )

    private fun completion(content: String) = buildJsonObject {
        put("choices", buildJsonArray { add(buildJsonObject { put("message", buildJsonObject { put("content", content) }) }) })
    }.toString()

    private fun enqueue(code: Int, body: String = "") = server.enqueue(MockResponse.Builder().code(code).body(body).build())

    private suspend fun failure(e: OpenRouterEstimator): EstimateError =
        assertIs<EstimateResult.Failure>(e.estimate(byteArrayOf(1, 2, 3))).error

    @Test fun successSendsExpectedRequest() = runTest {
        enqueue(200, completion(bolognese))
        val result = estimator().estimate(byteArrayOf(1, 2, 3))
        val success = assertIs<EstimateResult.Success>(result)
        assertEquals(3, success.estimate.components.size)
        val request = server.takeRequest()
        assertEquals("/api/v1/chat/completions", request.url.encodedPath)
        assertEquals("Bearer test-key", request.headers["Authorization"])
        val body = request.body!!.utf8()
        assertTrue(body.contains("\"model\":\"vendor/model:free\""))
        assertTrue(body.contains("data:image/jpeg;base64,AQID"))
        assertTrue(body.contains("\"temperature\":0.2"))
        val parts = (Json.parseToJsonElement(body) as kotlinx.serialization.json.JsonObject)["messages"] as JsonArray
        assertEquals(1, parts.size)
        assertTrue(!body.contains("test-key"))
    }

    @Test fun httpErrors() = runTest {
        enqueue(429)
        assertEquals(EstimateError.RateLimited, failure(estimator()))
        enqueue(401)
        assertEquals(EstimateError.NoKey, failure(estimator()))
        enqueue(403)
        assertEquals(EstimateError.NoKey, failure(estimator()))
        enqueue(503)
        assertEquals(EstimateError.Unavailable, failure(estimator()))
        enqueue(404)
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
        enqueue(200, completion("kein JSON"))
        assertEquals(EstimateError.InvalidResponse, failure(estimator()))
        enqueue(200, completion("""{"name":"X","kcal":-5}"""))
        assertEquals(EstimateError.InvalidResponse, failure(estimator()))
        enqueue(200, "das ist kein JSON")
        assertEquals(EstimateError.InvalidResponse, failure(estimator()))
        enqueue(200, """{"choices":[]}""")
        assertEquals(EstimateError.InvalidResponse, failure(estimator()))
    }

    @Test fun capability() = runTest {
        assertEquals(EstimatorCapability.NOT_CONFIGURED, estimator(key = null).capability())
        assertEquals(EstimatorCapability.AVAILABLE, estimator().capability())
    }
}
