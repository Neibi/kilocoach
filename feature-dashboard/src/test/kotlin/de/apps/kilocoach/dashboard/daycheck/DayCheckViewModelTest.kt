// Diese Testdatei prüft DayCheckViewModel mit Fakes aus core-domain (testFixtures) und der echten ObserveDaySummaries (Uhr: 10. Juni mittags):
// Mahlzeiten ohne Getränke samt Summen und Aktivitätensumme (Aufgabe 32),
// Grenzen der Datumsleiste (Starttag, heute, 02:30 gilt als Vortag [T1]), abgeleiteter Status (heute, Vortag mit Eintrag, zu wenig Zufuhr) und Nachtrag.
// Profil Mann, 1986, 180 cm, 77 kg (BMR 1700, Mindestzufuhr 1500); es gibt kein echtes Warten, die Zeit ist virtuell.
package de.apps.kilocoach.dashboard.daycheck

import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.fake.FakeActivityRepository
import de.apps.kilocoach.domain.fake.FakeActivityTypeRepository
import de.apps.kilocoach.domain.fake.FakeDayRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.fake.FakeProfileRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeWeightRepository
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.ObserveCurrentLogicalDate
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
import kotlin.math.roundToInt
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DayCheckViewModelTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val start = LogicalDate.parse("2026-06-01")
    private val today = LogicalDate.parse("2026-06-10")

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun d(text: String) = LogicalDate.parse(text)

    private fun drink(id: String, date: LogicalDate, kcal: Int) =
        IntakeEntry(id, t0, date, t0, id, kcal, IntakeSource.DRINK, null, "cola", 0.33)

    private fun entry(id: String, date: LogicalDate, kcal: Int) =
        IntakeEntry(id, t0, date, t0, id, kcal, IntakeSource.MANUAL, null, null, null)

    private class Env(
        val vm: DayCheckViewModel,
        val intake: FakeIntakeRepository,
        val activities: FakeActivityRepository,
        val types: FakeActivityTypeRepository,
    )

    private fun TestScope.env(today: kotlinx.coroutines.flow.Flow<LogicalDate>, initial: LogicalDate?): Env {
        val clock = FixedClock(Instant.parse("2026-06-10T10:00:00Z"))
        val days = FakeDayRepository(clock)
        val intake = FakeIntakeRepository()
        val settings = FakeSettingsRepository(
            AppSettings(t0, start, null, 1.0, 0.75, 1.25),
            listOf(SettingsPeriod("p", t0, start, 1.2, 300)),
        )
        val types = FakeActivityTypeRepository()
        val activities = FakeActivityRepository()
        val summaries = ObserveDaySummaries(
            FakeProfileRepository(Profile("profile", t0, 180, 1986, Sex.MALE, start)),
            FakeWeightRepository(listOf(WeightMeasurement("w1", t0, start, t0, 77.0))),
            intake, activities, types, days, settings,
            clock, FixedZoneProvider(ZoneId.of("UTC")),
        )
        val vm = DayCheckViewModel(summaries, intake, activities, types, settings, today, initial)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        return Env(vm, intake, activities, types)
    }

    private fun DayCheckViewModel.content() = assertIs<DayCheckUiState.Content>(state.value)

    @Test fun `Starttag sperrt zurueck, heute sperrt vor`() = runTest {
        val e = env(flowOf(today), start)
        assertFalse(e.vm.content().canGoBack)
        assertTrue(e.vm.content().canGoForward)

        e.vm.onEvent(DayCheckEvent.PreviousDay) // am Starttag wirkungslos
        assertEquals(start, e.vm.content().date)

        val atToday = env(flowOf(today), null)
        assertEquals(today, atToday.vm.content().date)
        assertTrue(atToday.vm.content().canGoBack)
        assertFalse(atToday.vm.content().canGoForward)
        atToday.vm.onEvent(DayCheckEvent.NextDay)
        assertEquals(today, atToday.vm.content().date)
        atToday.vm.onEvent(DayCheckEvent.PreviousDay)
        assertEquals(d("2026-06-09"), atToday.vm.content().date)
    }

    @Test fun `Datum ausserhalb der Grenzen wird begrenzt`() = runTest {
        assertEquals(start, env(flowOf(today), d("2026-05-01")).vm.content().date)
        assertEquals(today, env(flowOf(today), d("2026-07-01")).vm.content().date)
    }

    @Test fun `Datum waehlen setzt den Tag und begrenzt auf Starttag und heute`() = runTest {
        val e = env(flowOf(today), null)
        assertEquals(today, e.vm.content().maxDate)
        e.vm.onEvent(DayCheckEvent.SelectDate(d("2026-06-05")))
        assertEquals(d("2026-06-05"), e.vm.content().date)
        e.vm.onEvent(DayCheckEvent.SelectDate(d("2026-07-01")))
        assertEquals(today, e.vm.content().date)

        assertEquals(start, e.vm.content().minDate)
        e.vm.onEvent(DayCheckEvent.SelectDate(d("2026-05-01")))
        assertEquals(start, e.vm.content().date)
    }

    @Test fun `um 02 30 ist heute der Vortag-Kalendertag`() = runTest {
        val clock = FixedClock(Instant.parse("2026-06-10T00:30:00Z")) // 02:30 in Berlin
        val logicalToday = ObserveCurrentLogicalDate(clock, FixedZoneProvider(ZoneId.of("Europe/Berlin")))()
        val e = env(logicalToday, null)
        assertEquals(d("2026-06-09"), e.vm.content().date)
        assertFalse(e.vm.content().canGoForward)
    }

    @Test fun `heute ist OPEN mit isToday, Vortag mit Eintrag ist CLOSED, wenig Zufuhr INVALID`() = runTest {
        val e = env(flowOf(today), today)
        e.intake.upsert(entry("m0", today, 1800))
        assertTrue(e.vm.content().isToday)
        assertEquals(DayStatus.OPEN, e.vm.content().summary.status)

        e.vm.onEvent(DayCheckEvent.PreviousDay)
        assertFalse(e.vm.content().isToday)
        assertEquals(d("2026-06-09"), e.vm.content().date)
        assertEquals(DayStatus.OPEN, e.vm.content().summary.status) // vergangen ohne Einträge

        e.intake.upsert(entry("m1", d("2026-06-09"), 1000))
        assertEquals(DayStatus.INVALID, e.vm.content().summary.status)

        // Nachtrag: 1000 + 600 >= 1500, der Tag wird gueltig.
        e.intake.upsert(entry("m2", d("2026-06-09"), 600))
        assertEquals(DayStatus.CLOSED, e.vm.content().summary.status)
        assertEquals(2, e.vm.content().meals.size)
    }

    @Test fun `Getraenke stehen nicht in den Mahlzeiten, Summen ergeben die Zufuhr`() = runTest {
        val e = env(flowOf(today), today)
        e.intake.upsert(entry("frueh", today, 400))
        e.intake.upsert(entry("mittag", today, 700))
        e.intake.upsert(drink("cola", today, 140))
        val c = e.vm.content()
        assertEquals(2, c.meals.size)
        assertTrue(c.meals.none { it.source == IntakeSource.DRINK })
        assertEquals(1100, c.mealsKcal)
        assertEquals(1240, c.summary.intakeKcal)
        assertEquals(c.summary.intakeKcal, c.mealsKcal + 140)
    }

    @Test fun `Tag nur mit Getraenken hat keine Mahlzeiten und Summe 0`() = runTest {
        val e = env(flowOf(today), today)
        e.intake.upsert(drink("cola", today, 140))
        val c = e.vm.content()
        assertTrue(c.meals.isEmpty())
        assertEquals(0, c.mealsKcal)
        assertEquals(140, c.summary.intakeKcal)
    }

    @Test fun `Aktivitaetensumme ist die gerundete Aktivitaets-kcal`() = runTest {
        val e = env(flowOf(today), today)
        assertEquals(0, e.vm.content().activitiesKcal)
        e.types.upsert(ActivityType("run", t0, "Laufen", 9.0, null))
        e.activities.upsert(ActivityEntry("a1", t0, today, "run", 19, null, ActivitySource.MANUAL, null, null, false))
        val c = e.vm.content()
        assertEquals(c.summary.activityKcal.roundToInt(), c.activitiesKcal)
        assertTrue(c.activitiesKcal > 0)
        assertTrue(c.summary.activityKcal % 1.0 != 0.0) // ungerundeter Wert, die Summe ist gerundet
    }
}
