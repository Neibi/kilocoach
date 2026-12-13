// Diese Testdatei prüft DashboardViewModel mit Fakes aus core-domain (testFixtures) und der echten ObserveDaySummaries: Zahlen für Mann, 1986, 180 cm, 80 kg (TDEE 2076),
// Aktualisierung bei einem neuen Eintrag, Vortage ohne Einträge und den Wechsel von „heute“ um 03:00 (02:59:30 → 03:00) mit virtueller Zeit.
// Die Uhr folgt dem TestScheduler wie in ObserveCurrentLogicalDateTest; es gibt kein echtes Warten.
package de.apps.kilocoach.dashboard

import de.apps.kilocoach.dashboard.gamification.StreakSituation
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.fake.FakeActivityRepository
import de.apps.kilocoach.domain.fake.FakeActivityTypeRepository
import de.apps.kilocoach.domain.fake.FakeDayRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.fake.FakeProfileRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeWeightRepository
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.ObserveCurrentLogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val start = LogicalDate.parse("2026-06-01")
    private val today = LogicalDate.parse("2026-06-10")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.clockFrom(base: Instant) = object : Clock {
        override fun now(): Instant = base.plusMillis(currentTime)
    }

    private fun entry(id: String, date: LogicalDate, kcal: Int) =
        IntakeEntry(id, t0, date, t0, id, kcal, IntakeSource.MANUAL, null, null, null)

    private class Env(val intake: FakeIntakeRepository, val days: FakeDayRepository, val summaries: ObserveDaySummaries)

    private val berlin = FixedZoneProvider(ZoneId.of("Europe/Berlin"))

    /** [clock] bestimmt das logische Heute für den Status der Tage (D-81); Standard: 10. Juni mittags. */
    private fun env(clock: Clock = FixedClock(Instant.parse("2026-06-10T10:00:00Z"))): Env {
        val days = FakeDayRepository(clock)
        val intake = FakeIntakeRepository()
        val summaries = ObserveDaySummaries(
            FakeProfileRepository(Profile("profile", t0, 180, 1986, Sex.MALE, start)),
            FakeWeightRepository(listOf(WeightMeasurement("w1", t0, start, t0, 80.0))),
            intake, FakeActivityRepository(), FakeActivityTypeRepository(), days,
            FakeSettingsRepository(
                AppSettings(t0, start, null, 1.0, 0.75, 1.25),
                listOf(SettingsPeriod("p", t0, start, 1.2, 300)),
            ),
            clock, berlin,
        )
        return Env(intake, days, summaries)
    }

    private fun content(vm: DashboardViewModel) = assertIs<DashboardUiState.Content>(vm.state.value)

    private fun TestScope.collect(vm: DashboardViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
    }

    private fun d(text: String) = LogicalDate.parse(text)

    @Test fun `leerer Tag zeigt Restbudget 1776 und die sieben Vortage ohne Eintraege`() = runTest {
        val vm = DashboardViewModel(env().summaries, flowOf(today))
        collect(vm)
        val state = content(vm)
        assertEquals(-2076, state.balanceKcal)
        assertEquals(7, state.weekCells.size)
        assertEquals(-2076, state.balanceKcal)
        assertTrue(state.nothingLogged)
        assertEquals((3..9).map { d("2026-06-0$it") }, state.openDays)
    }

    @Test fun `neuer Eintrag aendern den Zustand ohne Neuladen`() = runTest {
        val e = env()
        val vm = DashboardViewModel(e.summaries, flowOf(today))
        collect(vm)

        e.intake.upsert(entry("m1", today, 700))
        assertEquals(-1376, content(vm).balanceKcal)
        assertEquals(700, content(vm).intakeKcal)
        assertFalse(content(vm).nothingLogged)

        e.intake.upsert(entry("m0", d("2026-06-05"), 1800))
        assertEquals(listOf(3, 4, 6, 7, 8, 9).map { d("2026-06-0$it") }, content(vm).openDays)
    }

    @Test fun `Gewichtshinweis folgt dem Fluss und verschwindet`() = runTest {
        val days = MutableStateFlow<Int?>(3)
        val vm = DashboardViewModel(env().summaries, flowOf(today), days)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.weightHintDays.collect {} }
        assertEquals(3, vm.weightHintDays.value)
        days.value = null
        assertNull(vm.weightHintDays.value)
    }

    @Test fun `Karte Dranbleiben liest ab dem Starttag und folgt neuen Eintraegen`() = runTest {
        val e = env()
        val vm = DashboardViewModel(e.summaries, flowOf(today), startDate = flowOf(start))
        collect(vm)
        assertEquals(StreakSituation.FRESH, content(vm).streak?.line?.situation)

        // Eintraege vom 1. bis 8. Juni liegen ausserhalb des alten Fensters (heute - 7); die Serie bis gestern hat 9 Tage.
        (1..9).forEach { e.intake.upsert(entry("m$it", d("2026-06-0$it"), 1800)) }
        val card = content(vm).streak
        assertEquals(9, card?.days)
        assertEquals(emptyList(), content(vm).openDays)
    }

    @Test fun `Karte Dranbleiben ist am Starttag ausgeblendet`() = runTest {
        val vm = DashboardViewModel(env().summaries, flowOf(start), startDate = flowOf(start))
        collect(vm)
        assertNull(content(vm).streak)
    }

    @Test fun `Wechsel um 03 Uhr setzt heute weiter`() = runTest {
        val clock = clockFrom(Instant.parse("2026-06-10T00:59:30Z")) // 02:59:30 in Berlin, logisch noch 06-09
        val e = env(clock)
        val vm = DashboardViewModel(e.summaries, ObserveCurrentLogicalDate(clock, berlin)())
        collect(vm)
        runCurrent()
        e.intake.upsert(entry("m1", d("2026-06-09"), 500))
        runCurrent()
        assertEquals(-1576, content(vm).balanceKcal)
        assertEquals((2..8).map { d("2026-06-0$it") }, content(vm).openDays)

        advanceTimeBy(29_999)
        runCurrent()
        assertEquals(-1576, content(vm).balanceKcal)
        advanceTimeBy(1)
        runCurrent()
        val after = content(vm)
        assertEquals(-2076, after.balanceKcal)
        assertTrue(after.nothingLogged)
        assertEquals((3..8).map { d("2026-06-0$it") }, after.openDays) // 06-09 hat einen Eintrag und ist nun vergangen
    }
}
