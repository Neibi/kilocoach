// Diese Datei definiert einen Aktivitäts-Eintrag, manuell erfasst oder aus Health Connect übernommen.
// Einträge liegen im ActivityRepository.
// Genutzt werden sie von ObserveDaySummaries; excluded-Einträge zählen nicht.
package de.apps.kilocoach.domain.model

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant

/** Herkunft eines [ActivityEntry]. */
enum class ActivitySource { MANUAL, HEALTH_CONNECT }

/**
 * Aktivitäts-Eintrag. [durationMin] ist die gespeicherte Dauer, auch bei Radfahrten (D-66).
 * [sourceApp] ist die Health-Connect-dataOrigin (D-45), [externalId] die Kennung dort. [excluded] blendet den Eintrag aus der Rechnung aus.
 */
data class ActivityEntry(
    val id: String,
    val updatedAt: Instant,
    val logicalDate: LogicalDate,
    val typeId: String,
    val durationMin: Int,
    val distanceKm: Double?,
    val source: ActivitySource,
    val sourceApp: String?,
    val externalId: String?,
    val excluded: Boolean,
    /** Rohe Tagesschritte eines Schritte-Eintrags aus Health Connect (D-96); `null` bei allen anderen Einträgen. */
    val steps: Int? = null,
    val garminActiveKcal: Double? = null,
    val garminSessionSteps: Int? = null,
)
