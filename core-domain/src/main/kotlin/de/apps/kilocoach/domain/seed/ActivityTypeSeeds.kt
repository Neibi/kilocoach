// Diese Datei definiert die Start-Aktivitätstypen (D-19, D-75) als Konstanten mit festen UUIDs: Gehen, Joggen, Radfahren 20 km/h (alle MET, D-113).
// MET-Werte und Codes stammen aus dem Compendium of Physical Activities (Prüfung in feature-activity/README.md).
// Genutzt werden sie vom ActivitySeeder in core-data, der sie beim Anlegen der Datenbank einfügt; der Nutzer kann sie ändern und löschen.
package de.apps.kilocoach.domain.seed

import de.apps.kilocoach.domain.activity.StepsLimits
import de.apps.kilocoach.domain.model.ActivityType
import java.time.Instant

object ActivityTypeSeeds {
    /** Compendium 17190, MET 3.8. */
    val WALKING = ActivityType("6f1a0c1e-0001-4a14-9b00-000000000001", Instant.EPOCH, "Gehen", 3.8, StepsLimits.HC_WALKING_TYPE)

    /** Compendium 12020, MET 7.5. */
    val JOGGING = ActivityType("6f1a0c1e-0002-4a14-9b00-000000000002", Instant.EPOCH, "Joggen", 7.5, null)

    /** Compendium 01030 (ca. 19-22 km/h), MET 8.0; D-113. */
    val CYCLING = ActivityType("6f1a0c1e-0003-4a14-9b00-000000000003", Instant.EPOCH, "Radfahren 20 km/h", 8.0, null)

    val ALL: List<ActivityType> = listOf(WALKING, JOGGING, CYCLING)
}
