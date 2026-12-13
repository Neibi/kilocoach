// Diese Testdatei prüft TargetViewModel mit Fake-Repositories (core-domain testFixtures) und den echten Use Cases: Schritte, begrenzte
// Anzeige ohne Speichern, Speichern erst beim Loslassen, 6-Monats-Schätzung (300/500/100) und Zielgewicht bei 180 cm (nur Untergrenze 60,0).
// Heute ist 2026-06-10, Start 2026-06-01, Periode 1,2 / 300; ohne abgeschlossene Tage gilt der BMR-Fallback.
package de.apps.kilocoach.profile.target

import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.energy.ObserveDeficitLimits
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.fake.FakeActivityRepository
import de.apps.kilocoach.domain.fake.FakeActivityTypeRepository
import de.apps.kilocoach.domain.fake.FakeDayRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.fake.FakeProfileRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeWeightRepository
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.settings.UpdateSettingsPeriod
import de.apps.kilocoach.domain.time.FixedClock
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
import org.junit.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TargetViewModelTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val d1 = LogicalDate.parse("2026-06-01")
    private val today = LogicalDate.parse("2026-06-10")
    private val clock = FixedClock(Instant.parse("2026-06-10T10:00:00Z"))

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private inner class Env(sex: Sex = Sex.MALE, heightCm: Int = 180, kg: Double = 80.0, deficit: Int = 300) {
        val settings = FakeSettingsRepository(
            AppSettings(t0, d1, null, 1.0, 0.75, 1.25),
            listOf(SettingsPeriod("p1", t0, d1, 1.2, deficit)),
        )
        private val summaries = ObserveDaySummaries(
            FakeProfileRepository(Profile("pr", t0, heightCm, 1986, sex, d1)),
            FakeWeightRepository(listOf(WeightMeasurement("w", t0, d1, t0, kg))),
            FakeIntakeRepository(),
            FakeActivityRepository(),
            FakeActivityTypeRepository(),
            FakeDayRepository(clock),
            settings,
            clock, de.apps.kilocoach.domain.time.FixedZoneProvider(java.time.ZoneId.of("UTC")),
        )
        val vm = TargetViewModel(
            settings,
            FakeProfileRepository(Profile("pr", t0, heightCm, 1986, sex, d1)),
            ObserveDeficitLimits(summaries),
            UpdateSettingsPeriod(settings, clock),
            flowOf(today),
            clock,
        )

        suspend fun periods() = settings.observePeriods().first()
    }

    private fun TestScope.active(env: Env) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { env.vm.state.collect {} }
    }

    @Test fun `Schritte reichen von 100 bis zum Maximum in 25er-Schritten`() = runTest {
        val env = Env().also { active(it) }
        val steps = env.vm.state.value.steps
        assertEquals((100..500 step 25).toList(), steps)
        assertEquals(false, env.vm.state.value.max?.locked)
    }

    @Test fun `gespeichertes Defizit ueber dem Maximum wird begrenzt angezeigt aber nicht gespeichert`() = runTest {
        val env = Env(Sex.FEMALE, 165, 70.0, deficit = 500).also { active(it) } // Maximum 450
        assertEquals(450, env.vm.state.value.deficit)
        assertEquals(500, env.periods().single().targetDeficitKcal)
    }

    @Test fun `Ziehen aendert die Anzeige, gespeichert wird erst beim Loslassen`() = runTest {
        val env = Env().also { active(it) }
        env.vm.onSliderChange(350)
        env.vm.onSliderChange(400)
        assertEquals(400, env.vm.state.value.deficit)
        assertEquals(listOf(300), env.periods().map { it.targetDeficitKcal })
        env.vm.onSliderFinished()
        val periods = env.periods().sortedBy { it.validFrom }
        assertEquals(listOf(300, 400), periods.map { it.targetDeficitKcal })
        assertEquals(today, periods.last().validFrom)
        assertEquals(1.2, periods.last().baseFactor)
        assertEquals(400, env.vm.state.value.deficit)
    }

    @Test fun `Loslassen ohne Aenderung schreibt nichts`() = runTest {
        val env = Env().also { active(it) }
        env.vm.onSliderFinished()
        assertEquals(1, env.periods().size)
    }

    @Test fun `sechs Monate Schaetzung`() = runTest {
        val env = Env().also { active(it) }
        assertEquals("7,1", fmt(env.vm.state.value.sixMonthLossKg))
        env.vm.onSliderChange(500)
        assertEquals("11,8", fmt(env.vm.state.value.sixMonthLossKg))
        env.vm.onSliderChange(100)
        assertEquals("2,4", fmt(env.vm.state.value.sixMonthLossKg))
    }

    private fun fmt(value: Double) = de.apps.kilocoach.profile.formatOneDecimal(value)

    private suspend fun Env.apply(text: String) {
        vm.onTargetWeightChange(text)
        vm.onTargetWeightApply()
    }

    private suspend fun Env.savedTarget() = settings.observe().first().targetWeightKg

    @Test fun `Zielgewicht bei 180 cm`() = runTest {
        val env = Env().also { active(it) }
        assertEquals(60.0, env.vm.state.value.minTargetKg)
        env.apply("75,0")
        assertEquals(75.0, env.savedTarget())
        assertEquals(false, env.vm.state.value.targetWeightError)
        env.apply("81")
        assertEquals(81.0, env.savedTarget())
        env.apply("150")
        assertEquals(150.0, env.savedTarget())
    }

    @Test fun `zu niedriges oder unlesbares Zielgewicht wird abgewiesen`() = runTest {
        val env = Env().also { active(it) }
        env.apply("75")
        env.apply("59,9")
        assertTrue(env.vm.state.value.targetWeightError)
        assertEquals(75.0, env.savedTarget())
        env.apply("abc")
        assertTrue(env.vm.state.value.targetWeightError)
        assertEquals(75.0, env.savedTarget())
        env.vm.onTargetWeightChange("60")
        assertEquals(false, env.vm.state.value.targetWeightError)
    }

    @Test fun `leeres Zielgewicht loescht den Wert`() = runTest {
        val env = Env().also { active(it) }
        env.apply("75")
        env.apply("")
        assertNull(env.savedTarget())
        assertEquals(false, env.vm.state.value.targetWeightError)
    }
}
