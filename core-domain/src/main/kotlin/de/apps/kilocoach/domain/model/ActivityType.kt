// Diese Datei definiert einen Aktivitätstyp: Name, MET-Wert und Health-Connect-Übungstyp (D-113: alle Typen rechnen MET × Profil × Dauer).
// Typen verwaltet das ActivityTypeRepository, sie werden aus Seeds und der Verwaltung angelegt.
// Genutzt werden sie von ObserveDaySummaries, um aus ActivityEntry die Aktivitäts-kcal zu berechnen.
package de.apps.kilocoach.domain.model

import java.time.Instant

/**
 * Aktivitätstyp [E4]. [met] `null` sperrt die Erfassung (siehe `ActivityEnergy.isEntryBlocked`).
 * [hcExerciseType] ist der Health-Connect-Übungstyp für die Zuordnung (Aufgabe 29).
 */
data class ActivityType(
    val id: String,
    val updatedAt: Instant,
    val name: String,
    val met: Double?,
    val hcExerciseType: Int?,
)
