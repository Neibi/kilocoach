// Diese Datei enthält die JSON-Datenklassen für Anfrage und Antwort der OpenRouter-Chat-Completions (kotlinx.serialization).
// Nur OpenRouterEstimator nutzt sie; es gibt bewusst keine weiteren Request-Parameter außer temperature.
// Die Klassen enthalten nie den API-Key (der steht nur im Header).
package de.apps.kilocoach.aiestimation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ChatRequest(val model: String, val temperature: Double, val messages: List<ChatMessage>)

@Serializable
internal data class ChatMessage(val role: String, val content: List<ContentPart>)

@Serializable
internal data class ContentPart(
    val type: String,
    val text: String? = null,
    @SerialName("image_url") val imageUrl: ImageUrl? = null,
)

@Serializable
internal data class ImageUrl(val url: String)

@Serializable
internal data class ChatResponse(val choices: List<Choice> = emptyList())

@Serializable
internal data class Choice(val message: ResponseMessage? = null)

@Serializable
internal data class ResponseMessage(val content: String? = null)
