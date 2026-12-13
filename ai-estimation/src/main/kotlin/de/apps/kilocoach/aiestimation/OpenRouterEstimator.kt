// Diese Datei ist der OpenRouter-Provider der KI-Schätzung (Aufgabe 25): sie sendet Foto und MealPrompt als Chat-Completion
// an OpenRouter und wertet die Antwort mit EstimateJsonParser aus. Der Key kommt aus dem SecretStore (nie in Logs oder Fehlern),
// Fehler werden auf EstimateError abgebildet und nie geworfen. AppContainer (:app) erzeugt sie mit Standardmodell und OkHttpClient (30 s).
package de.apps.kilocoach.aiestimation

import de.apps.kilocoach.domain.repository.SecretStore
import de.apps.kilocoach.domain.settings.OPENROUTER_API_KEY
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

class OpenRouterEstimator(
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
            val request = Request.Builder()
                .url(baseUrl.resolve("chat/completions") ?: return@withContext EstimateResult.Failure(EstimateError.Unavailable))
                .header("Authorization", "Bearer $key")
                .post(buildBody(image).toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    200 -> parseResponse(response.body.string())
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
        secretStore.get(OPENROUTER_API_KEY)?.trim()?.takeIf { it.isNotEmpty() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun buildBody(image: ByteArray): String {
        val dataUrl = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(image)
        return Json.encodeToString(
            ChatRequest.serializer(),
            ChatRequest(
                model = modelId,
                temperature = TEMPERATURE,
                messages = listOf(
                    ChatMessage(
                        role = "user",
                        content = listOf(
                            ContentPart(type = "text", text = MealPrompt.TEXT),
                            ContentPart(type = "image_url", imageUrl = ImageUrl(dataUrl)),
                        ),
                    ),
                ),
            ),
        )
    }

    private fun parseResponse(body: String): EstimateResult {
        val content = try {
            LENIENT.decodeFromString(ChatResponse.serializer(), body).choices.firstOrNull()?.message?.content
        } catch (e: Exception) {
            null
        }
        val estimate = content?.let(EstimateJsonParser::parse)
        return if (estimate != null) EstimateResult.Success(estimate) else EstimateResult.Failure(EstimateError.InvalidResponse)
    }

    private companion object {
        const val DEFAULT_BASE_URL = "https://openrouter.ai/api/v1/"
        const val TEMPERATURE = 0.2
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val LENIENT = Json { ignoreUnknownKeys = true }
    }
}
