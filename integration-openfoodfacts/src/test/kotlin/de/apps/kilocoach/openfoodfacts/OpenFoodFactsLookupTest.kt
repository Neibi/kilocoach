// Diese Testdatei prüft OpenFoodFactsLookup gegen einen MockWebServer: Request (Pfad, Feldliste, User-Agent), Abbildung von Name, kcal (kcal oder kJ),
// Portion und Packung sowie alle Fehlerfälle (Status 0, 404, ohne Energie, Zeitüberschreitung, 503, ungültige Nummer ohne Request).
package de.apps.kilocoach.openfoodfacts

import de.apps.kilocoach.domain.food.Product
import de.apps.kilocoach.domain.food.ProductResult
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertIs

class OpenFoodFactsLookupTest {
    private lateinit var server: MockWebServer
    private val client = OkHttpClient.Builder().callTimeout(5, TimeUnit.SECONDS).build()

    @Before fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After fun tearDown() {
        runCatching { server.close() }
    }

    private fun lookup(c: OkHttpClient = client) = OpenFoodFactsLookup(c, "Kilocoach-Android/1.0", server.url("/"))

    private fun enqueue(code: Int, body: String = "") = server.enqueue(MockResponse.Builder().code(code).body(body).build())

    private fun productJson(fields: String) = """{"code":"4001234567890","status":1,"product":{$fields}}"""

    @Test fun foundWithServingAndRequestShape() = runTest {
        enqueue(200, productJson(""""product_name_de":"Haselnusscreme","product_name":"Hazelnut spread","nutriments":{"energy-kcal_100g":539},"serving_quantity":15"""))
        val result = lookup().lookup("4001234567890")
        assertEquals(ProductResult.Found(Product("Haselnusscreme", 539.0, 15, null)), result)
        val request = server.takeRequest()
        assertEquals("/api/v2/product/4001234567890", request.url.encodedPath)
        assertEquals("product_name,product_name_de,nutriments,serving_quantity,product_quantity", request.url.queryParameter("fields"))
        assertEquals(setOf("fields"), request.url.queryParameterNames)
        assertEquals("Kilocoach-Android/1.0", request.headers["User-Agent"])
        assertEquals(null, request.headers["Cookie"])
        assertEquals(null, request.headers["Authorization"])
        assertEquals("GET", request.method)
    }

    @Test fun kilojouleFallback() = runTest {
        enqueue(200, productJson(""""product_name":"Keks","nutriments":{"energy_100g":2252}"""))
        val found = assertIs<ProductResult.Found>(lookup().lookup("12345678"))
        assertEquals("Keks", found.product.name)
        assertEquals(538.2, found.product.kcalPer100g, 0.05)
    }

    @Test fun packageQuantityWithoutServing() = runTest {
        enqueue(200, productJson(""""product_name":"Joghurt","nutriments":{"energy-kcal_100g":"61,5"},"product_quantity":"400""""))
        val found = assertIs<ProductResult.Found>(lookup().lookup("12345678"))
        assertEquals(61.5, found.product.kcalPer100g, 0.001)
        assertEquals(null, found.product.servingGrams)
        assertEquals(400, found.product.packageGrams)
    }

    @Test fun nonPositiveQuantitiesAreIgnored() = runTest {
        enqueue(200, productJson(""""product_name":"X","nutriments":{"energy-kcal_100g":10},"serving_quantity":0,"product_quantity":"abc""""))
        val found = assertIs<ProductResult.Found>(lookup().lookup("12345678"))
        assertEquals(null, found.product.servingGrams)
        assertEquals(null, found.product.packageGrams)
    }

    @Test fun statusZeroIsNotFound() = runTest {
        enqueue(200, """{"code":"12345678","status":0,"status_verbose":"product not found"}""")
        assertEquals(ProductResult.NotFound, lookup().lookup("12345678"))
    }

    @Test fun http404IsNotFound() = runTest {
        enqueue(404, """{"status":0}""")
        assertEquals(ProductResult.NotFound, lookup().lookup("12345678"))
    }

    @Test fun withoutEnergyIsNoKcal() = runTest {
        enqueue(200, productJson(""""product_name":"Mysteriös","nutriments":{}"""))
        assertEquals(ProductResult.NoKcal("Mysteriös"), lookup().lookup("12345678"))
    }

    @Test fun timeoutIsNetwork() = runTest {
        server.enqueue(MockResponse.Builder().code(200).body("{}").headersDelay(3, TimeUnit.SECONDS).build())
        val fast = OkHttpClient.Builder().callTimeout(300, TimeUnit.MILLISECONDS).build()
        assertEquals(ProductResult.Network, lookup(fast).lookup("12345678"))
    }

    @Test fun connectionFailureIsNetwork() = runTest {
        val url = server.url("/")
        server.close()
        assertEquals(ProductResult.Network, OpenFoodFactsLookup(client, "UA", url).lookup("12345678"))
    }

    @Test fun serverErrorIsUnavailable() = runTest {
        enqueue(503)
        assertEquals(ProductResult.Unavailable, lookup().lookup("12345678"))
    }

    @Test fun garbageBodyIsUnavailable() = runTest {
        enqueue(200, "<html>")
        assertEquals(ProductResult.Unavailable, lookup().lookup("12345678"))
    }

    @Test fun invalidBarcodeSendsNoRequest() = runTest {
        for (code in listOf("12AB", "", "1234567", "123456789012345", "1234 5678")) {
            assertEquals(ProductResult.NotFound, lookup().lookup(code))
        }
        assertEquals(0, server.requestCount)
    }
}
