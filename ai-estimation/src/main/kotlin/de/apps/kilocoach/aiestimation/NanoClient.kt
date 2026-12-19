// Diese Datei enthält die kleine Schnittstelle NanoClient um den ML-Kit-Client von Gemini Nano und ihre echte Umsetzung MlKitNanoClient (genai-prompt, D-94).
// GeminiNanoEstimator (dieselbe Datei-Gruppe) nutzt sie, damit er mit einem Fake testbar bleibt; AppContainer (:app) erzeugt MlKitNanoClient.
// Das Modell läuft on-device über AICore, das Foto verlässt das Gerät nicht; ML-Kit-Fehler (GenAiException) und Fehler beim Erzeugen des Clients werden bei Download und Erzeugung abgefangen, status() meldet sie dem GeminiNanoEstimator.
package de.apps.kilocoach.aiestimation

import android.graphics.BitmapFactory
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Candidate
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.ImagePart
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import de.apps.kilocoach.domain.settings.OnDeviceStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first

internal class NanoInferenceException(message: String, cause: Throwable? = null) : Exception(message, cause)

enum class NanoFinishReason { STOP, MAX_TOKENS, OTHER, UNKNOWN }

data class NanoResponse(val text: String?, val finishReason: NanoFinishReason)

internal const val NANO_MAX_OUTPUT_TOKENS = 1024

interface NanoClient {
    /** Zustand des Modells auf dem Gerät. */
    suspend fun status(): OnDeviceStatus

    /** Lädt das Modell und wartet bis zum Ende; `true` bei Erfolg. */
    suspend fun download(): Boolean

    /** Schickt [image] (JPEG) mit [prompt] an das Modell; enthält Antworttext und Abbruchgrund; Inferenzfehler werden für die Diagnose weitergereicht. */
    suspend fun generate(image: ByteArray, prompt: String): NanoResponse
}

/** Der öffentliche Konstruktor nutzt `Generation.getClient()` (ML Kit bleibt so in ai-estimation); der Aufruf passiert erst beim ersten Zugriff (er kann auf nicht unterstützten Geräten scheitern). */
class MlKitNanoClient internal constructor(modelFactory: () -> GenerativeModel) : NanoClient {
    constructor() : this({ Generation.getClient() })

    private val model: GenerativeModel by lazy(modelFactory)


    override suspend fun status(): OnDeviceStatus = when (model.checkStatus()) {
        FeatureStatus.AVAILABLE -> OnDeviceStatus.AVAILABLE
        FeatureStatus.DOWNLOADABLE -> OnDeviceStatus.DOWNLOADABLE
        FeatureStatus.DOWNLOADING -> OnDeviceStatus.DOWNLOADING
        else -> OnDeviceStatus.UNAVAILABLE
    }

    override suspend fun download(): Boolean = try {
        model.download().first { it is DownloadStatus.DownloadCompleted || it is DownloadStatus.DownloadFailed } is DownloadStatus.DownloadCompleted
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    override suspend fun generate(image: ByteArray, prompt: String): NanoResponse = withContext(Dispatchers.Default) {
        val bitmap = BitmapFactory.decodeByteArray(image, 0, image.size)
            ?: throw NanoInferenceException("JPEG konnte nicht dekodiert werden (${image.size} Bytes)")
        try {
            val response = model.generateContent(generateContentRequest(ImagePart(bitmap), TextPart(prompt)) {
                temperature = 0.2f
                maxOutputTokens = NANO_MAX_OUTPUT_TOKENS
            })
            val candidate = response.candidates.firstOrNull()
            val reason = when (candidate?.finishReason) {
                Candidate.FinishReason.STOP -> NanoFinishReason.STOP
                Candidate.FinishReason.MAX_TOKENS -> NanoFinishReason.MAX_TOKENS
                Candidate.FinishReason.OTHER -> NanoFinishReason.OTHER
                else -> NanoFinishReason.UNKNOWN
            }
            NanoResponse(candidate?.text, reason)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val code = if (e is GenAiException) " | AICore-Fehlercode: ${e.errorCode}" else ""
            throw NanoInferenceException("${e.javaClass.simpleName}$code: ${e.message.orEmpty()}", e)
        } finally {
            bitmap.recycle()
        }
    }
}
