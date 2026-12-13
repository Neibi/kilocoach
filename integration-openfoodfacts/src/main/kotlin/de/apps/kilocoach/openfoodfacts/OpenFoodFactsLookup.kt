// Diese Datei holt Name, Brennwert und Portions-/Packungsgröße eines Produkts von Open Food Facts (API v2, D-60) und bildet die Antwort auf ProductResult ab.
// Gesendet werden nur die Barcode-Nummer (im Pfad), die Feldliste und der User-Agent, keine Cookies, kein Key. Das BarcodeViewModel (feature-intake) ruft sie über das Interface
// ProductLookup auf; AppContainer (:app) erzeugt sie mit einem OkHttpClient (15 s) und dem User-Agent „Kilocoach-Android/<Version>“. Fehler werden abgebildet, nie geworfen.
package de.apps.kilocoach.openfoodfacts

import de.apps.kilocoach.domain.food.Product
import de.apps.kilocoach.domain.food.ProductLookup
import de.apps.kilocoach.domain.food.ProductResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.math.roundToInt

class OpenFoodFactsLookup(
    private val client: OkHttpClient,
    private val userAgent: String,
    private val baseUrl: HttpUrl = DEFAULT_BASE_URL.toHttpUrl(),
) : ProductLookup {

    override suspend fun lookup(barcode: String): ProductResult {
        if (!BARCODE.matches(barcode)) return ProductResult.NotFound
        return withContext(Dispatchers.IO) {
            try {
                val url = baseUrl.newBuilder()
                    .addPathSegments("api/v2/product")
                    .addPathSegment(barcode)
                    .addQueryParameter("fields", FIELDS)
                    .build()
                val request = Request.Builder().url(url).header("User-Agent", userAgent).get().build()
                client.newCall(request).execute().use { response ->
                    when (response.code) {
                        200 -> parse(response.body.string())
                        404 -> ProductResult.NotFound
                        else -> ProductResult.Unavailable
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                ProductResult.Network
            } catch (e: Exception) {
                ProductResult.Unavailable
            }
        }
    }

    private fun parse(body: String): ProductResult {
        val response = try {
            LENIENT.decodeFromString(OffResponse.serializer(), body)
        } catch (e: Exception) {
            return ProductResult.Unavailable
        }
        if ((response.status as? JsonPrimitive)?.content?.trim() == "0") return ProductResult.NotFound
        val product = response.product ?: return ProductResult.NotFound
        val name = product.productNameDe.textOrNull() ?: product.productName.textOrNull() ?: ""
        val nutriments = product.nutriments
        val kcal = nutriments?.get("energy-kcal_100g").lenientNumber()?.takeIf { it >= 0 }
            ?: nutriments?.get("energy_100g").lenientNumber()?.takeIf { it >= 0 }?.let { it / KJ_PER_KCAL }
            ?: return ProductResult.NoKcal(name)
        return ProductResult.Found(
            Product(name, kcal, positiveGrams(product.servingQuantity.lenientNumber()), positiveGrams(product.productQuantity.lenientNumber())),
        )
    }

    private fun positiveGrams(value: Double?): Int? = value?.roundToInt()?.takeIf { it > 0 }

    private companion object {
        const val DEFAULT_BASE_URL = "https://world.openfoodfacts.org/"
        const val FIELDS = "product_name,product_name_de,nutriments,serving_quantity,product_quantity"
        const val KJ_PER_KCAL = 4.184
        val BARCODE = Regex("^\\d{8,14}$")
        val LENIENT = Json { ignoreUnknownKeys = true }
    }
}
