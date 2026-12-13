// Diese Datei definiert das Nutzerprofil mit den Körperdaten für den Grundumsatz.
// Es wird im Onboarding (Aufgabe 09) angelegt und über das ProfileRepository gespeichert.
// Genutzt wird es von ObserveDaySummaries für BMR und Alter.
package de.apps.kilocoach.domain.model

import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.energy.Sex
import java.time.Instant

/**
 * Profil des Nutzers (Singleton, PROJECT [E1]). Das Startgewicht ist keine Profilangabe, sondern die erste Gewichtsmessung (D-65).
 * [createdDate] ist der logische Tag der Anlage.
 */
data class Profile(
    val id: String,
    val updatedAt: Instant,
    val heightCm: Int,
    val birthYear: Int,
    val sex: Sex,
    val createdDate: LogicalDate,
)
