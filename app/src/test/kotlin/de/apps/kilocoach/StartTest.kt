// Diese Datei testet resolveStart aus Start.kt auf der JVM: Loading, kein Profil und vorhandenes Profil.
// Eingaben sind feste Testwerte; ausgeführt wird sie über scripts/check.sh.
package de.apps.kilocoach

import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.ui.state.Loadable
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import kotlin.test.assertEquals

class StartTest {
    private val profile = Profile(
        id = "p1",
        updatedAt = Instant.parse("2025-06-01T08:00:00Z"),
        heightCm = 180,
        birthYear = 1990,
        sex = Sex.MALE,
        createdDate = LogicalDate(LocalDate.of(2025, 6, 1)),
    )

    @Test
    fun loadingStaysLoading() {
        assertEquals(StartDestination.Loading, resolveStart(Loadable.Loading))
    }

    @Test
    fun noProfileGoesToOnboarding() {
        assertEquals(StartDestination.Onboarding, resolveStart(Loadable.Loaded(null)))
    }

    @Test
    fun profileGoesToHome() {
        assertEquals(StartDestination.Home, resolveStart(Loadable.Loaded(profile)))
    }
}
