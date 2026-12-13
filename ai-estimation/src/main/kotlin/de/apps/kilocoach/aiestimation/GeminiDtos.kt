// Diese Datei enthält die JSON-Datenklassen für Anfrage und Antwort der Gemini-API generateContent (kotlinx.serialization).
// Nur GeminiEstimator nutzt sie; die Klassen enthalten nie den API-Key (der steht nur im Header x-goog-api-key).
// Die Antwort wird lenient gelesen, unbekannte Felder werden ignoriert.
package de.apps.kilocoach.aiestimation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class GeminiRequest(val contents: List<GeminiContent>, val generationConfig: GeminiGenerationConfig)

@Serializable
internal data class GeminiContent(val parts: List<GeminiPart>)

@Serializable
internal data class GeminiPart(
    val text: String? = null,
    @SerialName("inline_data") val inlineData: GeminiInlineData? = null,
)

@Serializable
internal data class GeminiInlineData(@SerialName("mime_type") val mimeType: String, val data: String)

@Serializable
internal data class GeminiGenerationConfig(val temperature: Double, val responseMimeType: String)

@Serializable
internal data class GeminiResponse(val candidates: List<GeminiCandidate> = emptyList())

@Serializable
internal data class GeminiCandidate(val content: GeminiResponseContent? = null, val finishReason: String? = null)

@Serializable
internal data class GeminiResponseContent(val parts: List<GeminiPart> = emptyList())
