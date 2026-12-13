// Diese Datei ist ein In-Memory-Fake des ProfileRepository auf MutableStateFlow-Basis.
// Tests setzen das Profil direkt über set oder über save; es gibt keine Persistenz.
// Genutzt wird er in den Tests von core-domain (04a, 04b) und anderer Module über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Fake für [ProfileRepository]; [set] ersetzt das Profil (auch mit `null`). */
class FakeProfileRepository(initial: Profile? = null) : ProfileRepository {
    private val state = MutableStateFlow(initial)

    fun set(profile: Profile?) {
        state.value = profile
    }

    override fun observe(): Flow<Profile?> = state

    override suspend fun save(profile: Profile) {
        state.value = profile
    }
}
