// Diese Testdatei prüft UpdateProfile mit dem Fake-Profil-Repository: Profilfelder speichern, createdDate bleibt,
// unverändert schreibt nichts, ungültige Eingabe und fehlendes Profil. Das Gewicht gehört nicht mehr dazu (D-79).
package de.apps.kilocoach.domain.profile

import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.fake.FakeProfileRepository
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UpdateProfileTest {
    private val start = LogicalDate.parse("2026-06-01")
    private val startInstant = Instant.parse("2026-06-01T08:00:00Z")
    private val profile = Profile("p0", startInstant, 180, 1986, Sex.MALE, start)
    private val profiles = FakeProfileRepository(profile)

    private fun useCase() =
        UpdateProfile(profiles, FixedClock(Instant.parse("2026-06-03T08:00:00Z")), FixedZoneProvider(ZoneId.of("Europe/Berlin")))

    @Test fun `Profilfelder werden gespeichert createdDate bleibt`() = runTest {
        useCase()(175, 1985, Sex.FEMALE)
        val p = profiles.observe().first()!!
        assertEquals(175, p.heightCm)
        assertEquals(1985, p.birthYear)
        assertEquals(Sex.FEMALE, p.sex)
        assertEquals(start, p.createdDate)
        assertEquals("p0", p.id)
    }

    @Test fun `unveraendertes Profil wird nicht neu gespeichert`() = runTest {
        useCase()(180, 1986, Sex.MALE)
        assertEquals(profile, profiles.observe().first())
    }

    @Test fun `ungueltige Eingabe wirft`() = runTest {
        assertFailsWith<IllegalArgumentException> { useCase()(100, 1986, Sex.MALE) }
        assertFailsWith<IllegalArgumentException> { useCase()(180, 2020, Sex.MALE) }
    }

    @Test fun `ohne Profil wirft`() = runTest {
        profiles.set(null)
        assertFailsWith<IllegalStateException> { useCase()(180, 1986, Sex.MALE) }
    }
}
