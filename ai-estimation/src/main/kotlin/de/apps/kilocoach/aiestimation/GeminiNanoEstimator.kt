// Diese Datei ist der On-Device-Schätzer Gemini Nano (Aufgabe 27, D-94): sie schickt das Foto mit MealPrompt über den NanoClient an das Gerätemodell
// und wertet die Antwort mit EstimateJsonParser aus. Zugleich ist sie das OnDeviceModel (core-domain) für die KI-Einstellungen (feature-profile) und startet den Modell-Download einmalig.
// ActiveModelEstimator nutzt sie bei aktivem NANO, AppContainer (:app) erzeugt sie; es wird nie eine Exception geworfen (außer Abbruch).
package de.apps.kilocoach.aiestimation

import de.apps.kilocoach.domain.settings.OnDeviceModel
import de.apps.kilocoach.domain.settings.OnDeviceStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class GeminiNanoEstimator(
    private val client: NanoClient,
    private val scope: CoroutineScope,
) : CalorieEstimator, OnDeviceModel {

    /** Gesetzt, solange ein Download läuft oder schon erfolgreich war; nach einem Fehlschlag wieder frei. */
    private val downloadStarted = AtomicBoolean(false)
    private val downloadRunning = AtomicBoolean(false)

    override suspend fun status(): OnDeviceStatus {
        if (downloadRunning.get()) return OnDeviceStatus.DOWNLOADING
        return try {
            client.status()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            OnDeviceStatus.UNAVAILABLE
        }
    }

    override suspend fun capability(): EstimatorCapability = when (status()) {
        OnDeviceStatus.AVAILABLE -> EstimatorCapability.AVAILABLE
        OnDeviceStatus.DOWNLOADABLE, OnDeviceStatus.DOWNLOADING -> EstimatorCapability.DOWNLOADABLE
        OnDeviceStatus.UNAVAILABLE -> EstimatorCapability.UNAVAILABLE
    }

    override suspend fun estimate(image: ByteArray): EstimateResult {
        val started = System.nanoTime()
        var modelStatus = "unbekannt"
        val attempts = mutableListOf<NanoResponse>()
        fun diagnostic(stage: String, error: String? = null): String = buildString {
            appendLine("Gemini Nano – lokale Diagnose")
            appendLine("Modellstatus: $modelStatus")
            appendLine("Dauer: ${(System.nanoTime() - started) / 1_000_000} ms")
            appendLine("JPEG: ${image.size} Bytes")
            appendLine("Ergebnis: $stage")
            if (error != null) appendLine("Fehler: ${error.take(4000)}")
            appendLine("Maximale Ausgabetokens: $NANO_MAX_OUTPUT_TOKENS")
            appendLine("Versuche: ${attempts.size}")
            attempts.forEachIndexed { index, attempt ->
                appendLine("Versuch ${index + 1} – FinishReason: ${attempt.finishReason}")
                appendLine("KI-Rohantwort:")
                val answer = attempt.text
                appendLine(answer?.take(8000) ?: "(keine Antwort)")
                if (answer != null && answer.length > 8000) appendLine("[gekürzt]")
            }
        }

        try {
            val current = if (downloadRunning.get()) OnDeviceStatus.DOWNLOADING else client.status()
            modelStatus = current.name
            if (current != OnDeviceStatus.AVAILABLE) {
                return EstimateResult.Failure(EstimateError.Unavailable, diagnostic("Modell nicht bereit"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return EstimateResult.Failure(EstimateError.Unavailable, diagnostic("Statusabfrage fehlgeschlagen", "${e.javaClass.simpleName}: ${e.message}"))
        }

        return try {
            for (prompt in listOf(MealPrompt.NANO, MealPrompt.NANO_RETRY)) {
                val response = client.generate(image, prompt)
                attempts.add(response)
                val estimate = response.text?.let(EstimateJsonParser::parseComplete)
                if (estimate != null && response.finishReason != NanoFinishReason.MAX_TOKENS) {
                    return EstimateResult.Success(estimate, diagnostic("JSON erfolgreich verarbeitet"))
                }
            }
            val stage = if (attempts.last().text.isNullOrBlank()) "Leere KI-Antwort"
                else "JSON ungültig, unvollständig oder Werte nicht verwendbar"
            EstimateResult.Failure(EstimateError.InvalidResponse, diagnostic(stage))
        } catch (e: CancellationException) {
            throw e
        } catch (e: NanoInferenceException) {
            EstimateResult.Failure(EstimateError.InvalidResponse, diagnostic("Lokale Inferenz fehlgeschlagen", e.message))
        } catch (e: Exception) {
            EstimateResult.Failure(EstimateError.Unavailable, diagnostic("Verarbeitung fehlgeschlagen", "${e.javaClass.simpleName}: ${e.message}"))
        }
    }

    override fun startDownload() {
        if (!downloadStarted.compareAndSet(false, true)) return
        downloadRunning.set(true)
        scope.launch {
            var ok = false
            try {
                ok = client.download()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ok = false
            } finally {
                if (!ok) downloadStarted.set(false)
                downloadRunning.set(false)
            }
        }
    }
}
