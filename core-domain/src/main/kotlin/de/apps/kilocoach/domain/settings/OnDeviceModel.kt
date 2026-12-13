// Diese Datei beschreibt das Gerätemodell Gemini Nano (D-94) für die UI: Verfügbarkeit abfragen und den Download anstoßen.
// Implementiert wird sie von GeminiNanoEstimator (ai-estimation); AppContainer (:app) reicht sie als ProfileDependencies.onDeviceModel
// an die KI-Einstellungen (feature-profile) weiter, ohne dass dieses Feature von ai-estimation abhängt.
package de.apps.kilocoach.domain.settings

/** Zustand des Gerätemodells. */
enum class OnDeviceStatus { AVAILABLE, DOWNLOADABLE, DOWNLOADING, UNAVAILABLE }

interface OnDeviceModel {
    /** Aktueller Zustand; wirft nie (außer bei Abbruch), Fehler ergeben [OnDeviceStatus.UNAVAILABLE]. */
    suspend fun status(): OnDeviceStatus

    /** Startet den Modell-Download ohne zu warten; läuft schon einer, passiert nichts. Wirft nie. */
    fun startDownload()
}
