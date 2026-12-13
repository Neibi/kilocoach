// Diese Datei speichert das bearbeitete Profil (Größe, Geburtsjahr, Geschlecht); das Gewicht wird dort nicht mehr bearbeitet.
// Die Eingabe kommt aus ProfileViewModel (feature-profile); gelesen und geschrieben wird über das Profil-Repository.
// Gewichtsmessungen entstehen nur noch über SaveWeightMeasurement (Aufgabe 19, D-79).
package de.apps.kilocoach.domain.profile

import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import kotlinx.coroutines.flow.first

/**
 * Profil bearbeiten, [P2]. Geprüft werden Größe, Geburtsjahr und Geschlecht über [ProfileValidator] (das Gewichtsfeld
 * bleibt außen vor). `createdDate` bleibt unverändert; ohne Änderung wird nicht geschrieben.
 */
class UpdateProfile(
    private val profileRepo: ProfileRepository,
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
) {
    /** Wirft [IllegalArgumentException] bei ungültigen Angaben und [IllegalStateException] ohne vorhandenes Profil. */
    suspend operator fun invoke(heightCm: Int, birthYear: Int, sex: Sex) {
        val now = clock.now()
        val today = LogicalDay.of(now, zoneProvider.zone())
        val errors = ProfileValidator.validate(heightCm.toDouble(), birthYear.toDouble(), sex, null, today) - ProfileField.WEIGHT
        require(errors.isEmpty()) { "Ungültige Profilangaben" }
        val profile = checkNotNull(profileRepo.observe().first()) { "Kein Profil vorhanden" }
        if (profile.heightCm != heightCm || profile.birthYear != birthYear || profile.sex != sex) {
            profileRepo.save(profile.copy(updatedAt = now, heightCm = heightCm, birthYear = birthYear, sex = sex))
        }
    }
}
