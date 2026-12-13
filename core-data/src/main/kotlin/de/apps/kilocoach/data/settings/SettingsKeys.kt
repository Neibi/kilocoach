// Diese Datei benennt die DataStore-Schlüssel der App-Einstellungen und deren Startwerte für den frischen Zustand.
// Die Konstanten werden nur von DataStoreSettingsRepository gelesen und geschrieben; die Werte stammen aus [G6] und D-57.
// Tests (SettingsRepositoryTest) vergleichen gegen dieselben Konstanten.
package de.apps.kilocoach.data.settings

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import de.apps.kilocoach.domain.activity.StepsLimits
import de.apps.kilocoach.domain.time.EveningSchedule
import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant
import java.time.LocalTime

/** Preferences-Schlüssel der [de.apps.kilocoach.domain.model.AppSettings]. Nullbare Werte werden bei `null` entfernt. */
object SettingsKeys {
    /** Epoch-Millis des Zeitstempels, wie vom Aufrufer übergeben (D-68). */
    val UPDATED_AT = longPreferencesKey("updated_at")

    /** ISO-Datum des ersten Bilanztags. */
    val START_DATE = stringPreferencesKey("start_date")
    val TARGET_WEIGHT_KG = doublePreferencesKey("target_weight_kg")
    val DIVERGENCE_THRESHOLD_KG = doublePreferencesKey("divergence_threshold_kg")

    /** Modellliste der KI-Schätzung als JSON-Array von `{provider, modelId}` (25c). */
    val AI_MODELS = stringPreferencesKey("ai_models")

    /** Aktives Modell als JSON-Objekt `{provider, modelId}` (25c). */
    val AI_ACTIVE_MODEL = stringPreferencesKey("ai_active_model")
    val PORTION_FACTOR_SMALL = doublePreferencesKey("portion_factor_small")
    val PORTION_FACTOR_LARGE = doublePreferencesKey("portion_factor_large")
    val EVENING_REMINDER_ENABLED = booleanPreferencesKey("evening_reminder_enabled")

    /** Uhrzeit der Abend-Erinnerung als `HH:mm` (ISO). */
    val EVENING_REMINDER_TIME = stringPreferencesKey("evening_reminder_time")

    /** Schritte-Sockel pro Tag (D-96). */
    val STEP_BASELINE = intPreferencesKey("step_baseline")
}

/** Startwerte, wenn noch nichts gespeichert ist. Jeder Wert steht genau hier. */
object SettingsDefaults {
    /** Kein Speicherzeitpunkt bekannt. */
    val UPDATED_AT: Instant = Instant.EPOCH

    /** Erster Bilanztag ist vor dem Onboarding nicht gesetzt. */
    val START_DATE: LogicalDate? = null

    /** Kein Zielgewicht gesetzt. */
    val TARGET_WEIGHT_KG: Double? = null

    /** Abweichungsschwelle in kg [G6]. */
    const val DIVERGENCE_THRESHOLD_KG = 1.0

    /** Faktor für kleine Portionen (D-57). */
    const val PORTION_FACTOR_SMALL = 0.75

    /** Faktor für große Portionen (D-57). */
    const val PORTION_FACTOR_LARGE = 1.25

    /** Abend-Erinnerung ist standardmäßig an (D-79). */
    const val EVENING_REMINDER_ENABLED = true

    /** Standard-Uhrzeit der Abend-Erinnerung [N1]. */
    val EVENING_REMINDER_TIME: LocalTime = EveningSchedule.EVENING_TIME

    /** Schritte-Sockel (D-96). */
    const val STEP_BASELINE = StepsLimits.DEFAULT_STEP_BASELINE
}
