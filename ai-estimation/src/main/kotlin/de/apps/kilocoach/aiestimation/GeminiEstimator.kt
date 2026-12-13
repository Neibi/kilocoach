// Diese Datei ist der Gemini-Provider der KI-Schätzung (Aufgabe 25c): sie sendet Foto und MealPrompt an generateContent der Gemini API
// und wertet den Antworttext mit EstimateJsonParser aus. Der Key kommt aus dem SecretStore und geht nur im Header x-goog-api-key mit
// (nie in URL, Logs oder Fehlern); Fehler werden auf EstimateError abgebildet. ActiveModelEstimator (und darüber AppContainer in :app) erzeugt sie.
package de.apps.kilocoach.aiestimation

import de.apps.kilocoach.domain.repository.SecretStore
import de.apps.kilocoach.domain.settings.GEMINI_API_KEY
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Base64

class GeminiEstimator(
    private val client: OkHttpClient,
    private val secretStore: SecretStore,
    private val modelId: String,
    private val baseUrl: HttpUrl = DEFAULT_BASE_URL.toHttpUrl(),
) : CalorieEstimator {

    override suspend fun capability(): EstimatorCapability =
        if (readKey() == null) EstimatorCapability.NOT_CONFIGURED else EstimatorCapability.AVAILABLE

    override suspend fun estimate(image: ByteArray): EstimateResult = withContext(Dispatchers.IO) {
        try {
            val key = readKey() ?: return@withContext EstimateResult.Failure(EstimateError.NoKey)
            // Die Modell-ID ist ein einzelnes Pfadsegment (Sonderzeichen werden kodiert), das ":" bleibt wörtlich.
            val url = baseUrl.newBuilder().addPathSegment("models").addPathSegment("$modelId:generateContent").build()
            val request = Request.Builder()
                .url(url)
                .header("x-goog-api-key", key)
                .post(buildBody(image).toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    200 -> parseResponse(response.body.string())
                    400 -> if (response.body.string().contains("API_KEY_INVALID")) {
                        EstimateResult.Failure(EstimateError.NoKey)
                    } else {
                        EstimateResult.Failure(EstimateError.Unavailable)
                    }
                    401, 403 -> EstimateResult.Failure(EstimateError.NoKey)
                    429 -> EstimateResult.Failure(EstimateError.RateLimited)
                    else -> EstimateResult.Failure(EstimateError.Unavailable)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            EstimateResult.Failure(EstimateError.Network)
        } catch (e: Exception) {
            EstimateResult.Failure(EstimateError.InvalidResponse)
        }
    }

    private suspend fun readKey(): String? = try {
        secretStore.get(GEMINI_API_KEY)?.trim()?.takeIf { it.isNotEmpty() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun buildBody(image: ByteArray): String = Json.encodeToString(
        GeminiRequest.serializer(),
        GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = MealPrompt.TEXT),
                        GeminiPart(inlineData = GeminiInlineData("image/jpeg", Base64.getEncoder().encodeToString(image))),
                    ),
                ),
            ),
            generationConfig = GeminiGenerationConfig(TEMPERATURE, "application/json"),
        ),
    )

    private fun parseResponse(body: String): EstimateResult {
        val text = try {
            LENIENT.decodeFromString(GeminiResponse.serializer(), body).candidates.firstOrNull()
                ?.content?.parts?.mapNotNull { it.text }?.joinToString("")
        } catch (e: Exception) {
            null
        }
        val estimate = text?.takeIf { it.isNotBlank() }?.let(EstimateJsonParser::parse)
        return if (estimate != null) EstimateResult.Success(estimate) else EstimateResult.Failure(EstimateError.InvalidResponse)
    }

    private companion object {
        const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/"
        const val TEMPERATURE = 0.2
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val LENIENT = Json { ignoreUnknownKeys = true }
    }
}
