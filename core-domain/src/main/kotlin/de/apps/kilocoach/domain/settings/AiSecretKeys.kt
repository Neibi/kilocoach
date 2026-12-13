// Diese Datei nennt die Schlüsselnamen, unter denen API-Keys im SecretStore liegen, einmal an einer Stelle.
// OpenRouterEstimator, GeminiEstimator und ActiveModelEstimator (ai-estimation) sowie der KI-Abschnitt der Einstellungen (feature-profile)
// lesen und schreiben darüber. Die Werte selbst stehen nur im SecretStore.
package de.apps.kilocoach.domain.settings

/** Schlüssel des OpenRouter-API-Keys im SecretStore. */
const val OPENROUTER_API_KEY = "openrouter_api_key"

/** Schlüssel des Gemini-API-Keys im SecretStore (25c). */
const val GEMINI_API_KEY = "gemini_api_key"
