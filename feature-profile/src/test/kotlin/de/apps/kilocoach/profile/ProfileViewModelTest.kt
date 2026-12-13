// Diese Testdatei prüft ProfileViewModel mit Fake-Repositories (core-domain testFixtures) und dem echten UpdateProfile:
// Anzeigewerte (Mann, Frau, Trend-Fall 06-01/06-03) und den Bearbeiten-Dialog ohne Gewicht (D-79). Sie sichert die Akzeptanzkriterien 4 und 5.
package de.apps.kilocoach.profile

import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.fake.FakeProfileRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeWeightRepository
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.profile.UpdateProfile
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val zone = FixedZoneProvider(ZoneId.of("Europe/Berlin"))
    private val d1 = LogicalDate.parse("2026-06-01")
    private val d3 = LogicalDate.parse("2026-06-03")
    private val startInstant = Instant.parse("2026-06-01T08:00:00Z")

    private val man = Profile("p", Instant.EPOCH, 180, 1986, Sex.MALE, d1)
    private val profiles = FakeProfileRepository(man)
    private val weights = FakeWeightRepository()
    private val settings = FakeSettingsRepository(AppSettings(Instant.EPOCH, d1, null, 1.0, 0.75, 1.25))

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun m(id: String, date: LogicalDate, kg: Double) =
        WeightMeasurement(id, Instant.EPOCH, date, Instant.parse("${date}T08:00:00Z"), kg)

    private fun TestScope.viewModel(today: LogicalDate, at: String): ProfileViewModel {
        val clock = FixedClock(Instant.parse(at))
        val vm = ProfileViewModel(
            profiles, weights, settings, flowOf(today),
            UpdateProfile(profiles, clock, zone), clock, zone,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        return vm
    }

    @Test fun `Mann zeigt BMR 1730 und BMI 24,7`() = runTest {
        weights.setAll(listOf(m("m0", d1, 80.0)))
        val o = viewModel(d1, "2026-06-01T10:00:00Z").state.value.overview!!
        assertEquals(1730, o.bmrKcal)
        assertEquals("24,7", formatOneDecimal(o.istBmi))
        assertEquals(40, o.age)
    }

    @Test fun `Frau zeigt BMR 1370 und BMI 23,9`() = runTest {
        profiles.set(Profile("p", Instant.EPOCH, 165, 1996, Sex.FEMALE, d1))
        weights.setAll(listOf(m("m0", d1, 65.0)))
        val o = viewModel(d1, "2026-06-01T10:00:00Z").state.value.overview!!
        assertEquals(1370, o.bmrKcal)
        assertEquals("23,9", formatOneDecimal(o.istBmi))
    }

    @Test fun `Trend-Fall zeigt Ist Trend BMR und Startgewicht getrennt`() = runTest {
        weights.setAll(listOf(m("m0", d1, 80.0), m("m1", d3, 79.0)))
        val o = viewModel(d3, "2026-06-03T10:00:00Z").state.value.overview!!
        assertEquals(1728, o.bmrKcal)
        assertEquals("79,0 kg", formatKg(o.istKg))
        assertEquals("24,4", formatOneDecimal(o.istBmi))
        assertEquals("79,8 kg", formatKg(o.trendKg))
        assertEquals("80,0 kg", formatKg(o.startWeightKg!!))
        assertEquals("01.06.2026", formatDate(o.startDate!!))
    }

    @Test fun `Bearbeiten Dialog ist mit Profilwerten vorbelegt ohne Gewicht`() = runTest {
        weights.setAll(listOf(m("m0", d1, 80.0)))
        val vm = viewModel(d1, "2026-06-01T10:00:00Z")
        vm.onEditClick()
        val ui = vm.state.value.edit!!.formUi
        assertEquals(ProfileFormState("180", "1986", Sex.MALE, ""), ui.form)
        assertTrue(ui.canSubmit)
        vm.onEditDismiss()
        assertNull(vm.state.value.edit)
    }

    @Test fun `Speichern aendert das Profil und erzeugt nie eine Messung`() = runTest {
        weights.setAll(listOf(m("m0", d1, 80.0)))
        val vm = viewModel(d3, "2026-06-03T10:00:00Z")
        vm.onEditClick()
        vm.onHeightChange("175")
        vm.onSexChange(Sex.FEMALE)
        vm.onEditSave()
        assertNull(vm.state.value.edit)
        val p = vm.state.value.profile!!
        assertEquals(175, p.heightCm)
        assertEquals(Sex.FEMALE, p.sex)
        assertEquals(listOf("m0"), weights.observeAll().first().map { it.id })
    }

    @Test fun `ungueltige Groesse sperrt Speichern`() = runTest {
        weights.setAll(listOf(m("m0", d1, 80.0)))
        val vm = viewModel(d1, "2026-06-01T10:00:00Z")
        vm.onEditClick()
        vm.onHeightChange("100")
        vm.onEditSave()
        assertNotNull(vm.state.value.edit)
        assertEquals(180, profiles.observe().first()!!.heightCm)
    }
}
