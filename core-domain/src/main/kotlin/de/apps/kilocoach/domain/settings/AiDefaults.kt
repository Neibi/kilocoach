// Diese Datei hält die Standard-Modelle der KI-Schätzung, einmal (D-86, D-87). Beide sind kostenlose Vision-Modelle (Bildeingabe)
// laut Modelllisten von OpenRouter und der Gemini API (Free Tier) vom 2026-12-07. AiModels.kt baut daraus die Startliste,
// die AiModelRepository (core-data) liefert, solange der Nutzer nichts geändert hat.
package de.apps.kilocoach.domain.settings

/** Standard-Modell-ID bei OpenRouter (kostenlos, Bildeingabe; Stand 2026-12-07). */
const val DEFAULT_OPENROUTER_MODEL = "google/gemma-4-31b-it:free"

/** Standard-Modell-ID bei der Gemini API (Free Tier, Bildeingabe; Nutzerwunsch 2026-12-11, D-111). */
const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
