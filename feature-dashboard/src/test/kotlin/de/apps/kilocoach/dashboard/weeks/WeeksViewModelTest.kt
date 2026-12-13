// Diese Testdatei prüft WeeksViewModel mit Fakes aus core-domain (testFixtures) und der echten ObserveDaySummaries, ObserveWeekSummaries und ObserveCumulative.
// Geprüft werden Kontrollbeispiel [T9] (⌀ −80, Summe −240, 3 von 3), „zu wenig Daten“ bei 2 Tagen, das Nachtragen des dritten Tags ohne Neuladen,
// die Reihenfolge (neueste Woche oben), die Werte von „Seit Start“ sowie (30c) die Tagesleiste und Plaketten, die sich bei einem Nachtrag ohne Neuladen ändern. Die Uhr steht fest auf Freitag, 12. Juni 2026.
package de.apps.kilocoach.dashboard.weeks

import de.apps.kilocoach.domain.balance.ObserveCumulative
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.balance.ObserveWeekSummaries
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
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WeeksViewModelTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val start = LogicalDate.parse("2026-06-01")
    private val today = LogicalDate.parse("2026-06-12")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun entry(id: String, date: LogicalDate, kcal: Int) =
        IntakeEntry(id, t0, date, t0, id, kcal, IntakeSource.MANUAL, null, null, null)

    private fun d(text: String) = LogicalDate.parse(text)

    private class Env(val intake: FakeIntakeRepository, val vm: WeeksViewModel)

    private fun env(): Env {
        val clock = FixedClock(Instant.parse("2026-06-12T10:00:00Z"))
        val intake = FakeIntakeRepository()
        val settings = FakeSettingsRepository(
            AppSettings(t0, start, null, 1.0, 0.75, 1.25),
            listOf(SettingsPeriod("p", t0, start, 1.2, 300)),
        )
        val summaries = ObserveDaySummaries(
            FakeProfileRepository(Profile("profile", t0, 180, 1986, Sex.MALE, start)),
            FakeWeightRepository(listOf(WeightMeasurement("w1", t0, start, t0, 80.0))),
            intake, FakeActivityRepository(), FakeActivityTypeRepository(), FakeDayRepository(clock), settings,
            clock, FixedZoneProvider(ZoneId.of("Europe/Berlin")),
        )
        return Env(intake, WeeksViewModel(ObserveWeekSummaries(summaries), ObserveCumulative(summaries), summaries, settings, flowOf(today)))
    }

    private fun TestScope.collect(vm: WeeksViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
    }

    private fun content(vm: WeeksViewModel) = assertIs<WeeksUiState.Content>(vm.state.value)

    @Test fun `zwei Tage ergeben zu wenig Daten, der dritte Nachtrag zeigt die Zahlen ohne Neuladen`() = runTest {
        val e = env()
        collect(e.vm)
        e.intake.upsert(entry("a", d("2026-06-08"), 1926)) // Bilanz −150 bei TDEE 2076
        e.intake.upsert(entry("b", d("2026-06-09"), 1956)) // −120
        val before = content(e.vm).weeks.first().summary
        assertFalse(before.enoughData)
        assertEquals(2, before.closedDays)
        assertNull(before.avgBalance)

        e.intake.upsert(entry("c", d("2026-06-10"), 2106)) // +30
        val state = content(e.vm)
        val current = state.weeks.first()
        assertEquals(2, state.weeks.size)
        assertEquals(d("2026-06-08"), current.from)
        assertEquals(d("2026-06-12"), current.to)
        assertTrue(current.summary.enoughData)
        assertEquals(-80, current.summary.avgBalance)
        assertEquals(-240, current.summary.sumBalance)
        assertEquals(3, current.summary.closedDays)
        assertEquals(5, current.summary.daysInWeek)
        assertEquals(7, state.weeks.last().summary.daysInWeek)
        assertEquals(0, state.weeks.last().summary.closedDays)
        assertEquals(d("2026-06-01"), state.weeks.last().from)

        assertEquals(3, state.cumulative.closedDays)
        assertEquals(-900, state.cumulative.soll)
        assertEquals(-240, state.cumulative.ist)
        assertEquals(660, state.cumulative.differenz)
    }

    @Test fun `ohne Eintraege gibt es Wochen und keine abgeschlossenen Tage`() = runTest {
        val e = env()
        collect(e.vm)
        val state = content(e.vm)
        assertEquals(0, state.cumulative.closedDays)
        assertEquals(2, state.weeks.size)
        assertEquals(0, state.weeks.first().summary.closedDays)
    }

    @Test fun `Nachtrag aendert die Tagesleiste ohne Neuladen und die Zelle liefert das Datum`() = runTest {
        val e = env()
        collect(e.vm)
        val before = content(e.vm).weeks.first().days // Mo 08.06. … So 14.06., heute Fr 12.06.
        assertEquals(DayCellKind.OPEN_PAST, before[0].kind)
        assertEquals(DayCellKind.EMPTY, before[4].kind)
        assertFalse(before[4].tappable)

        e.intake.upsert(entry("a", d("2026-06-08"), 1926)) // −150
        val after = content(e.vm).weeks.first().days
        assertEquals(DayCellKind.DEFICIT, after[0].kind)
        assertEquals(-150, after[0].kcal)
        assertTrue(after[0].tappable)
        assertEquals(d("2026-06-08"), after[0].date)
    }

    @Test fun `Wochenplakette Leicht im Minus erscheint mit dem dritten Tag`() = runTest {
        val e = env()
        collect(e.vm)
        e.intake.upsert(entry("a", d("2026-06-08"), 1926))
        e.intake.upsert(entry("b", d("2026-06-09"), 1956))
        assertFalse(content(e.vm).weeks.first().badges.slightlyNegative)
        e.intake.upsert(entry("c", d("2026-06-10"), 2106))
        assertTrue(content(e.vm).weeks.first().badges.slightlyNegative)
    }
}
