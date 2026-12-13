// Diese Datei definiert die allgemeinen App-Einstellungen als Singleton.
// Sie liegen im SettingsRepository; der API-Key gehört nicht hierher, sondern in den SecretStore.
// Genutzt werden sie von ObserveDaySummaries (startDate) und den Einstellungs- und Zielansichten.
package de.apps.kilocoach.domain.model

import de.apps.kilocoach.domain.activity.StepsLimits
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.EveningSchedule
import java.time.Instant
import java.time.LocalTime

/**
 * Allgemeine Einstellungen (Singleton, D-34, D-57). [startDate] ist der erste Bilanztag (D-25), `null` vor dem Onboarding.
 * Startwerte setzt die Datenschicht; nur die Abend-Erinnerung hat Standardwerte (an, 22:00), damit alte Exporte ohne diese Felder lesbar bleiben.
 */
data class AppSettings(
    val updatedAt: Instant,
    val startDate: LogicalDate?,
    val targetWeightKg: Double?,
    val divergenceThresholdKg: Double,
    val portionFactorSmall: Double,
    val portionFactorLarge: Double,
    /** Abend-Erinnerung [N1] an/aus (D-79). */
    val eveningReminderEnabled: Boolean = true,
    /** Uhrzeit der Abend-Erinnerung, erlaubt 12:00 bis 23:59 (D-79). */
    val eveningReminderTime: LocalTime = EveningSchedule.EVENING_TIME,
    /** Schritte pro Tag, die schon im Basisfaktor stecken und vom Schritte-Sync abgezogen werden (D-96); alte Exporte ohne Feld: 3000. */
    val stepBaseline: Int = StepsLimits.DEFAULT_STEP_BASELINE,
)
