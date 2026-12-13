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
        if (capability() != EstimatorCapability.AVAILABLE) return EstimateResult.Failure(EstimateError.Unavailable)
        return try {
            val text = client.generate(image, MealPrompt.TEXT) ?: return EstimateResult.Failure(EstimateError.InvalidResponse)
            EstimateJsonParser.parse(text)?.let { EstimateResult.Success(it) } ?: EstimateResult.Failure(EstimateError.InvalidResponse)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            EstimateResult.Failure(EstimateError.Unavailable)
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
