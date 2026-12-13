// Diese Datei definiert Anbieter, Modelleintrag und Modellliste der KI-Schätzung (25c, D-87) samt den Listenregeln. Gemini Nano (D-94) ist ein fester, nie gespeicherter
// Eintrag (NANO_MODEL, über selectable sichtbar). Die Regeln (keine Duplikate, letzter Eintrag bleibt, aktiv wird nach Löschen der erste) stehen nur hier; DataStoreAiModelRepository (core-data)
// und FakeAiModelRepository (testFixtures) wenden sie an, ActiveModelEstimator (ai-estimation) und die Einstellungen (feature-profile) lesen den Zustand.
package de.apps.kilocoach.domain.settings

/** KI-Anbieter für die Foto-Schätzung. */
enum class AiProvider { OPENROUTER, GEMINI, NANO }

/** Ein Eintrag der Modellliste: Anbieter und frei eingetippte Modell-ID. */
data class AiModelConfig(val provider: AiProvider, val modelId: String)

/** Startliste, solange nichts gespeichert ist; der erste Eintrag ist aktiv. */
val DEFAULT_AI_MODELS: List<AiModelConfig> = listOf(
    AiModelConfig(AiProvider.OPENROUTER, DEFAULT_OPENROUTER_MODEL),
    AiModelConfig(AiProvider.GEMINI, DEFAULT_GEMINI_MODEL),
)

/** Gemini Nano auf dem Gerät: fester Eintrag, nie Teil der gespeicherten Liste, ohne Key und nicht löschbar. */
val NANO_MODEL: AiModelConfig = AiModelConfig(AiProvider.NANO, "gemini-nano")

/** Modellliste mit aktivem Eintrag; [active] ist in [models] enthalten oder [NANO_MODEL], [models] nie leer und ohne Nano. */
data class AiModelsState(val models: List<AiModelConfig>, val active: AiModelConfig) {

    /** Alle wählbaren Modelle: die gespeicherte Liste, Nano fest als letzte Zeile. */
    val selectable: List<AiModelConfig> get() = models + NANO_MODEL

    /** Hängt [config] (Modell-ID getrimmt) an; leere ID, Duplikat oder Anbieter NANO ergibt `null`. */
    fun withAdded(config: AiModelConfig): AiModelsState? {
        if (config.provider == AiProvider.NANO) return null
        val clean = config.copy(modelId = config.modelId.trim())
        if (clean.modelId.isEmpty() || clean in models) return null
        return copy(models = models + clean)
    }

    /** Entfernt [config]; der letzte Eintrag oder ein unbekannter ergibt `null`. Nano ist nicht löschbar. Der aktive Eintrag wird durch den ersten ersetzt. */
    fun withRemoved(config: AiModelConfig): AiModelsState? {
        if (models.size <= 1 || config !in models) return null
        val rest = models - config
        return AiModelsState(rest, if (active == config) rest.first() else active)
    }

    /** Macht [config] aktiv; ein unbekannter Eintrag ergibt `null`; Nano ist immer erlaubt. */
    fun withActive(config: AiModelConfig): AiModelsState? = if (config in models || config == NANO_MODEL) copy(active = config) else null

    companion object {
        val DEFAULT = AiModelsState(DEFAULT_AI_MODELS, DEFAULT_AI_MODELS.first())
    }
}
