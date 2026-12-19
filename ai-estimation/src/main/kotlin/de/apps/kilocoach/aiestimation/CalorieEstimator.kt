// Diese Datei definiert die Schnittstelle der KI-Schätzung aus einem Foto samt Ergebnis- und Fehlertypen ([I4], [I5]).
// Implementiert wird sie von OpenRouterEstimator (später Gemini/Nano); AppContainer (:app) stellt sie bereit, feature-intake (Aufgabe 26) sieht nur dieses Interface.
// Fehler werden nie als Exception geworfen, sondern als EstimateResult.Failure geliefert.
package de.apps.kilocoach.aiestimation

import de.apps.kilocoach.domain.meal.MealEstimate

/** Ob ein Schätzer jetzt benutzbar ist. */
enum class EstimatorCapability { AVAILABLE, DOWNLOADABLE, NOT_CONFIGURED, UNAVAILABLE }

/** Fehlerarten einer Schätzung; die UI ordnet ihnen deutsche Texte zu. */
enum class EstimateError { NoKey, Network, RateLimited, InvalidResponse, Unavailable }

/** Ergebnis einer Schätzung. */
sealed interface EstimateResult {
    data class Success(val estimate: MealEstimate, val diagnostic: String? = null) : EstimateResult
    data class Failure(val error: EstimateError, val diagnostic: String? = null) : EstimateResult
}

interface CalorieEstimator {
    /** Aktueller Zustand des Schätzers (z. B. [EstimatorCapability.NOT_CONFIGURED] ohne Key). */
    suspend fun capability(): EstimatorCapability

    /** Schätzt die Mahlzeit auf dem bereits verkleinerten JPEG [image] (siehe [ImagePreparer]); wirft nie. */
    suspend fun estimate(image: ByteArray): EstimateResult
}
