// Diese Testdatei prüft ObserveWeekSummaries und ObserveCumulative mit den Fake-Repositories (testFixtures).
// Profil Mann, 1986, 180 cm, 80 kg; Periode 1.2/300; vergangene Tage mit 1800 kcal Zufuhr (über Minimum, Bilanz −276).
// Sie sichert Wochenliste inkl. Teilwoche, Neuemission bei Nachtrag, today < start und die ISO-Woche über den Jahreswechsel.
package de.apps.kilocoach.domain.balance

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
import de.apps.kilocoach.domain.time.WeekId
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveWeekSummariesTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private fun d(text: String) = LogicalDate.parse(text)

    private inner class Env(start: LogicalDate, withProfile: Boolean = true) {
        val profileRepo = FakeProfileRepository(if (withProfile) Profile("profile", t0, 180, 1986, Sex.MALE, start) else null)
        val weightRepo = FakeWeightRepository(listOf(WeightMeasurement("w1", t0, start, t0, 80.0)))
        val intakeRepo = FakeIntakeRepository()
        /** Die Uhr steht weit nach allen Testtagen, damit Tage mit Eintrag vergangen (CLOSED) sind (D-81). */
        val clock = FixedClock(Instant.parse("2027-03-01T12:00:00Z"))
        val dayRepo = FakeDayRepository(clock)
        val settingsRepo = FakeSettingsRepository(
            AppSettings(t0, start, null, 1.0, 0.75, 1.25),
            listOf(SettingsPeriod("p1", t0, start, 1.2, 300)),
        )
        val observeDays = ObserveDaySummaries(
            profileRepo, weightRepo, intakeRepo, FakeActivityRepository(), FakeActivityTypeRepository(), dayRepo, settingsRepo,
            clock, FixedZoneProvider(ZoneId.of("UTC")),
        )

        suspend fun addIntakeDay(date: LogicalDate, kcal: Int = 1800) {
            intakeRepo.upsert(IntakeEntry("i-$date", t0, date, t0, "x", kcal, IntakeSource.MANUAL, null, null, null))
        }
    }

    private fun <T> TestScope.collect(flow: Flow<T>): List<T> {
        val emissions = mutableListOf<T>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.toList(emissions) }
        return emissions
    }

    @Test fun `Wochenliste von Startwoche bis heute aufsteigend mit Teilwoche`() = runTest {
        val env = Env(d("2026-06-03"))
        listOf("2026-06-03", "2026-06-04", "2026-06-05", "2026-06-08").forEach { env.addIntakeDay(d(it)) }
        val weeks = collect(ObserveWeekSummaries(env.observeDays)(d("2026-06-03"), d("2026-06-17"))).last()
        assertEquals(listOf(WeekId(2026, 23), WeekId(2026, 24), WeekId(2026, 25)), weeks.map { it.week })
        assertEquals(listOf(5, 7, 3), weeks.map { it.daysInWeek })
        assertEquals(listOf(3, 1, 0), weeks.map { it.closedDays })
        assertEquals(listOf(true, false, false), weeks.map { it.enoughData })
        assertTrue(weeks[0].avgBalance != null && weeks[0].sumBalance == 3 * weeks[0].avgBalance!!)
        assertNull(weeks[1].avgBalance)
    }

    @Test fun `Nachtrag fuehrt zu neuer Emission mit geaenderten Werten`() = runTest {
        val env = Env(d("2026-06-01"))
        listOf("2026-06-01", "2026-06-02", "2026-06-03").forEach { env.addIntakeDay(d(it)) }
        val emissions = collect(ObserveWeekSummaries(env.observeDays)(d("2026-06-01"), d("2026-06-07")))
        val before = emissions.last().single()
        val cumulative = collect(ObserveCumulative(env.observeDays)(d("2026-06-01"), d("2026-06-07")))
        val cumBefore = cumulative.last()
        val count = emissions.size
        env.intakeRepo.upsert(IntakeEntry("nachtrag", t0, d("2026-06-01"), t0, "x", 300, IntakeSource.MANUAL, null, null, null))
        assertTrue(emissions.size > count)
        val after = emissions.last().single()
        assertEquals(before.sumBalance!! + 300, after.sumBalance)
        assertEquals(cumBefore.ist + 300, cumulative.last().ist)
        assertEquals(3, after.closedDays)
    }

    @Test fun `ohne Tagesdaten bleiben Wochen mit x 0 gelistet`() = runTest {
        val env = Env(d("2026-06-03"), withProfile = false)
        val weeks = collect(ObserveWeekSummaries(env.observeDays)(d("2026-06-03"), d("2026-06-09"))).last()
        assertEquals(listOf(5, 2), weeks.map { it.daysInWeek })
        assertEquals(listOf(0, 0), weeks.map { it.closedDays })
    }

    @Test fun `heute vor Start ergibt leere Liste und Null-Zusammenfassung`() = runTest {
        val env = Env(d("2026-06-03"))
        assertEquals(emptyList(), collect(ObserveWeekSummaries(env.observeDays)(d("2026-06-03"), d("2026-06-02"))).last())
        assertEquals(
            CumulativeSummary(0, 0, 0, 0, null),
            collect(ObserveCumulative(env.observeDays)(d("2026-06-03"), d("2026-06-02"))).last(),
        )
    }

    @Test fun `Woche ueber den Jahreswechsel ist eine einzige WeekId`() = runTest {
        val env = Env(d("2026-12-28"))
        listOf("2026-12-28", "2026-12-30", "2027-01-02").forEach { env.addIntakeDay(d(it)) }
        val weeks = collect(ObserveWeekSummaries(env.observeDays)(d("2026-12-28"), d("2027-01-03"))).last()
        val w = weeks.single()
        assertEquals(WeekId(2026, 53), w.week)
        assertEquals(7, w.daysInWeek)
        assertEquals(3, w.closedDays)
    }

    @Test fun `ObserveCumulative summiert abgeschlossene Tage`() = runTest {
        val env = Env(d("2026-06-01"))
        env.addIntakeDay(d("2026-06-01"))
        env.addIntakeDay(d("2026-06-02"))
        val s = collect(ObserveCumulative(env.observeDays)(d("2026-06-01"), d("2026-06-05"))).last()
        assertEquals(2, s.closedDays)
        assertEquals(-600, s.soll)
        assertEquals(s.ist - s.soll, s.differenz)
    }
}
