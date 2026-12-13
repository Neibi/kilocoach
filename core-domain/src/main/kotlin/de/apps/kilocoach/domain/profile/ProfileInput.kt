// Diese Datei definiert die geprüften Profilangaben (vier Felder aus [P1]), die Onboarding und Profil bearbeiten übergeben.
// Die Eingaben kommen aus den ViewModels in feature-profile nach ProfileValidator; die Daten gehen an
// CompleteOnboarding und UpdateProfile.
package de.apps.kilocoach.domain.profile

import de.apps.kilocoach.domain.energy.Sex

/** Die vier Angaben des Profils [P1]; [weightKg] ist das aktuelle Gewicht (erste bzw. neue Messung, [P2]). */
data class ProfileInput(
    val heightCm: Int,
    val birthYear: Int,
    val sex: Sex,
    val weightKg: Double,
)
