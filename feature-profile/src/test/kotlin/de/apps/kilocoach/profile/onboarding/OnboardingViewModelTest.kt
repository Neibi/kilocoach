// Diese Testdatei prüft OnboardingViewModel mit den Fake-Repositories aus core-domain (testFixtures): Eingaben, Sperre von „Weiter“,
// Speichern über CompleteOnboarding (Mann 180 cm, 1986, 80,5 kg, 2026-06-02 02:30 Berlin) und Fehlerfall.
// Sie sichert die Akzeptanzkriterien 1 bis 3 auf ViewModel-Ebene.
package de.apps.kilocoach.profile.onboarding

import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.fake.FakeProfileRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeWeightRepository
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.profile.CompleteOnboarding
import de.apps.kilocoach.domain.profile.ProfileError
import de.apps.kilocoach.domain.profile.ProfileField
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import java.time.Instant
import java.time.ZoneId
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private val now = Instant.parse("2026-06-02T00:30:00Z") // 02:30 Berlin, logischer Tag 2026-06-01
    private val clock = FixedClock(now)
    private val zone = FixedZoneProvider(ZoneId.of("Europe/Berlin"))
    private val profiles = FakeProfileRepository()
    private val weights = FakeWeightRepository()
    private val settings = FakeSettingsRepository(AppSettings(Instant.EPOCH, null, null, 1.0, 0.75, 1.25))

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(profileRepo: ProfileRepository = profiles) =
        OnboardingViewModel(CompleteOnboarding(profileRepo, weights, settings, clock, zone), clock, zone)

    private fun OnboardingViewModel.fill() {
        onHeightChange("180")
        onBirthYearChange("1986")
        onSexChange(Sex.MALE)
        onWeightChange("80,5")
    }

    @Test fun `leer ist nicht abschickbar und ohne sichtbare Fehler`() {
        val state = viewModel().state.value
        assertFalse(state.formUi.canSubmit)
        assertNull(state.formUi.visibleError(ProfileField.HEIGHT))
    }

    @Test fun `vier gueltige Felder aktivieren Weiter`() {
        val vm = viewModel().apply { fill() }
        assertTrue(vm.state.value.formUi.canSubmit)
    }

    @Test fun `Groesse 250 sperrt Weiter und zeigt Fehler am Feld`() {
        val vm = viewModel().apply { fill(); onHeightChange("250") }
        assertFalse(vm.state.value.formUi.canSubmit)
        assertEquals(ProfileError.OUT_OF_RANGE, vm.state.value.formUi.visibleError(ProfileField.HEIGHT))
    }

    @Test fun `Weiter bei ungueltigem Formular speichert nichts`() = runTest {
        val vm = viewModel().apply { fill(); onWeightChange("80,5kg"); onContinue() }
        assertNull(profiles.observe().first())
        assertFalse(vm.state.value.saving)
    }

    @Test fun `Weiter legt Profil Messung Starttag und Periode an`() = runTest {
        viewModel().apply { fill(); onContinue() }
        val p = profiles.observe().first()!!
        assertEquals(LogicalDate.parse("2026-06-01"), p.createdDate)
        assertEquals(180, p.heightCm)
        assertEquals(listOf(80.5), weights.observeAll().first().map { it.kg })
        assertEquals(LogicalDate.parse("2026-06-01"), settings.observe().first().startDate)
        assertEquals(1, settings.observePeriods().first().size)
    }

    @Test fun `Speicherfehler setzt saveFailed und erlaubt neuen Versuch`() = runTest {
        val failing = object : ProfileRepository by profiles {
            override suspend fun save(profile: Profile) = throw IllegalStateException("disk")
        }
        val vm = viewModel(failing).apply { fill(); onContinue() }
        assertTrue(vm.state.value.saveFailed)
        assertFalse(vm.state.value.saving)
    }
}
