// Diese Datei definiert das Interface für den Profilzugriff.
// Implementiert wird es in core-data (Aufgabe 05), in Tests durch FakeProfileRepository.
// Genutzt wird es von ObserveDaySummaries und dem Onboarding.
package de.apps.kilocoach.domain.repository

import kotlinx.coroutines.flow.Flow
import de.apps.kilocoach.domain.model.Profile

/**
 * Zugriff auf das Profil (Singleton).
 */
interface ProfileRepository {

    /** Beobachtet das Profil, `null` solange keins angelegt ist. */
    fun observe(): Flow<Profile?>

    /** Legt das Profil an oder ersetzt es. */
    suspend fun save(profile: Profile)
}
