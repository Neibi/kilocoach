// Diese Testdatei prüft ObserveDaySummaries mit den Fake-Repositories (testFixtures) und der Testtabelle aus Aufgabe 04a.
// Profil Mann, 1986, 180 cm; Start 2026-06-01; Periode 1.2/300; Erwartungswerte nach D-54 mit Toleranz für Doubles.
// Sie sichert D-8 (vergangene Tage stabil), D-25, D-66, [T4] (Nachtrag), den abgeleiteten Status (D-81) und die Emission je Quelle.
package de.apps.kilocoach.domain.balance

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
import de.apps.kilocoach.domain.model.DayRecord
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveDaySummariesTest {
    private val delta = 1e-6
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val d1 = d("2026-06-01")
    private val d2 = d("2026-06-02")
    private val d3 = d("2026-06-03")

    private fun d(text: String) = LogicalDate.parse(text)

    private val profile = Profile("profile", t0, 180, 1986, Sex.MALE, d1)
    private val period1 = SettingsPeriod("p1", t0, d1, 1.2, 300)
    private val met8 = ActivityType("met8", t0, "Joggen", 8.0, null)

    private fun settings(start: LogicalDate?) = AppSettings(t0, start, null, 1.0, 0.75, 1.25)

    private fun weight(id: String, date: LogicalDate, kg: Double) = WeightMeasurement(id, t0, date, t0, kg)

    private fun intake(id: String, date: LogicalDate, kcal: Int) =
        IntakeEntry(id, t0, date, t0, id, kcal, IntakeSource.MANUAL, null, null, null)

    private fun activity(
        id: String,
        date: LogicalDate,
        typeId: String,
        min: Int,
        excluded: Boolean = false,
        km: Double? = null,
    ) = ActivityEntry(id, t0, date, typeId, min, km, ActivitySource.MANUAL, null, null, excluded)

    /** [now] ist standardmäßig Juni 10, also nach d1..d3; so sind die Testtage vergangen. */
    private inner class Env(start: LogicalDate? = d1, now: Instant = Instant.parse("2026-06-10T10:00:00Z")) {
        val clock = FixedClock(now)
        val profileRepo = FakeProfileRepository(profile)
        val weightRepo = FakeWeightRepository(listOf(weight("w1", d1, 80.0)))
        val intakeRepo = FakeIntakeRepository(
            listOf(intake("i1", d1, 800), intake("i2", d1, 1100)),
        )
        val activityRepo = FakeActivityRepository(listOf(activity("a1", d1, "met8", 30)))
        val typeRepo = FakeActivityTypeRepository(listOf(met8))
        val dayRepo = FakeDayRepository(clock)
        val settingsRepo = FakeSettingsRepository(settings(start), listOf(period1))
        val useCase = ObserveDaySummaries(profileRepo, weightRepo, intakeRepo, activityRepo, typeRepo, dayRepo, settingsRepo, clock, FixedZoneProvider(ZoneId.of("UTC")))
    }

    private fun TestScope.collect(env: Env, from: LogicalDate, to: LogicalDate): List<List<DaySummary>> {
        val emissions = mutableListOf<List<DaySummary>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { env.useCase(from, to).toList(emissions) }
        return emissions
    }

    @Test fun `Tag mit Aktivitaet und Zufuhr, abgeschlossen`() = runTest {
        val env = Env()
        val s = collect(env, d1, d1).last().single()
        assertEquals(d1, s.date)
        assertEquals(80.0, s.trendKg, delta)
        assertEquals(1730.0, s.bmr, delta)
        assertEquals(1.2, s.baseFactor, delta)
        assertEquals(300, s.targetDeficit)
        assertEquals(7 * 1730.0 / 24 * 0.5, s.activityKcal, delta)
        assertEquals(252.29, s.activityKcal, 0.01)
        assertEquals(2328, s.tdee)
        assertEquals(1900, s.intakeKcal)
        assertEquals(1530, s.minIntake)
        assertEquals(-428, s.balance)
        assertEquals(DayStatus.CLOSED, s.status)
    }

    @Test fun `leerer offener Tag`() = runTest {
        val s = collect(Env(), d1, d2).last()[1]
        assertEquals(d2, s.date)
        assertEquals(2076, s.tdee)
        assertEquals(0.0, s.activityKcal, delta)
        assertEquals(0, s.intakeKcal)
        assertEquals(-2076, s.balance)
        assertEquals(DayStatus.OPEN, s.status)
    }

    @Test fun `weitere Messung veraendert Trend, BMR und TDEE`() = runTest {
        val env = Env()
        env.weightRepo.upsert(weight("w2", d3, 79.0))
        val s = collect(env, d1, d3).last()[2]
        assertEquals(79.81, s.trendKg, delta)
        assertEquals(1728.1, s.bmr, delta)
        assertEquals(2074, s.tdee)
    }

    @Test fun `excluded Aktivitaet zaehlt nicht`() = runTest {
        val env = Env()
        env.activityRepo.upsert(activity("a2", d1, "met8", 60, excluded = true))
        val s = collect(env, d1, d1).last().single()
        assertEquals(7 * 1730.0 / 24 * 0.5, s.activityKcal, delta)
    }

    @Test fun `Tage vor startDate werden weggelassen`() = runTest {
        val days = collect(Env(), d("2026-05-30"), d2).last()
        assertEquals(listOf(d1, d2), days.map { it.date })
    }

    @Test fun `from groesser to ergibt leere Liste`() = runTest {
        assertEquals(emptyList(), collect(Env(), d2, d1).last())
    }

    @Test fun `Bereich komplett vor startDate ergibt leere Liste`() = runTest {
        assertEquals(emptyList(), collect(Env(), d("2026-05-28"), d("2026-05-31")).last())
    }

    @Test fun `leere Liste ohne Profil`() = runTest {
        val env = Env().also { it.profileRepo.set(null) }
        assertEquals(emptyList(), collect(env, d1, d2).last())
    }

    @Test fun `leere Liste ohne Perioden`() = runTest {
        val env = Env().also { it.settingsRepo.setPeriods(emptyList()) }
        assertEquals(emptyList(), collect(env, d1, d2).last())
    }

    @Test fun `leere Liste ohne startDate`() = runTest {
        assertEquals(emptyList(), collect(Env(start = null), d1, d2).last())
    }

    @Test fun `leere Liste ohne Gewichtsmessung`() = runTest {
        val env = Env().also { it.weightRepo.setAll(emptyList()) }
        assertEquals(emptyList(), collect(env, d1, d2).last())
    }

    @Test fun `Tag vor der ersten Messung nutzt den Wert der ersten Messung`() = runTest {
        val env = Env()
        env.weightRepo.setAll(listOf(weight("w1", d2, 80.0)))
        assertEquals(80.0, collect(env, d1, d1).last().single().trendKg, delta)
    }

    @Test fun `abgeschlossen unter Minimum ist INVALID`() = runTest {
        val env = Env()
        env.intakeRepo.setAll(listOf(intake("i1", d1, 1000)))
        assertEquals(DayStatus.INVALID, collect(env, d1, d1).last().single().status)
    }

    @Test fun `MET-Typ ohne met und fehlender Typ zaehlen 0`() = runTest {
        val env = Env()
        env.typeRepo.setAll(listOf(ActivityType("m0", t0, "x", null, null)))
        env.activityRepo.setAll(listOf(activity("a1", d1, "m0", 30), activity("a2", d1, "unbekannt", 30)))
        assertEquals(0.0, collect(env, d1, d1).last().single().activityKcal, delta)
    }

    @Test fun `Alter Radeintrag rechnet mit gespeicherter durationMin`() = runTest {
        val env = Env()
        env.typeRepo.setAll(
            listOf(ActivityType("bike", t0, "Rad", 6.0, null)),
        )
        // Der gespeicherte Wert distanceKm (alter Eintrag) zählt nicht; gerechnet wird mit den gespeicherten 45 min.
        env.activityRepo.setAll(listOf(activity("a1", d1, "bike", 45, km = 20.0)))
        assertEquals(5 * 1730.0 / 24 * 0.75, collect(env, d1, d1).last().single().activityKcal, delta)
    }

    @Test fun `D-8 spaetere Periode aendert vergangene Tage nicht`() = runTest {
        val env = Env()
        env.weightRepo.upsert(weight("w2", d3, 79.0))
        val emissions = collect(env, d1, d3)
        val before = emissions.last()
        env.settingsRepo.upsertPeriod(SettingsPeriod("p2", t0, d3, 1.3, 400))
        val after = emissions.last()
        assertNotEquals(before, after)
        assertEquals(before[0], after[0])
        assertEquals(before[1], after[1])
        assertEquals(1.2, after[1].baseFactor, delta)
        assertEquals(1.3, after[2].baseFactor, delta)
        assertEquals(400, after[2].targetDeficit)
        assertEquals(Math.round(1728.1 * 1.3).toInt(), after[2].tdee)
    }

    @Test fun `Periode ab spaeterem Datum gilt auch davor als fruehste`() = runTest {
        val env = Env()
        env.settingsRepo.setPeriods(listOf(SettingsPeriod("p2", t0, d3, 1.3, 400)))
        assertEquals(1.3, collect(env, d1, d1).last().single().baseFactor, delta)
    }

    @Test fun `AK4 Nachtrag an abgeschlossenem Tag bleibt CLOSED und aendert die Bilanz`() = runTest {
        val env = Env()
        val emissions = collect(env, d1, d1)
        val sizeBefore = emissions.size
        assertEquals(-428, emissions.last().single().balance)
        env.intakeRepo.upsert(intake("i3", d1, 300))
        assertEquals(sizeBefore + 1, emissions.size)
        val s = emissions.last().single()
        assertEquals(2200, s.intakeKcal)
        assertEquals(DayStatus.CLOSED, s.status)
        assertEquals(-128, s.balance)
    }

    // AK5: je Quelle eine neue Emission mit geändertem Wert.

    @Test fun `AK5 Gewicht loest neue Emission aus`() = runTest {
        val env = Env()
        val e = collect(env, d1, d2)
        val n = e.size
        env.weightRepo.upsert(weight("w2", d2, 79.0))
        assertTrue(e.size > n)
        assertEquals(79.9, e.last()[1].trendKg, delta)
    }

    @Test fun `AK5 Zufuhr-Eintrag loest neue Emission aus`() = runTest {
        val env = Env()
        val e = collect(env, d1, d1)
        val n = e.size
        env.intakeRepo.upsert(intake("i3", d1, 100))
        assertTrue(e.size > n)
        assertEquals(2000, e.last().single().intakeKcal)
        env.intakeRepo.delete("i3")
        assertEquals(1900, e.last().single().intakeKcal)
    }

    @Test fun `AK5 Aktivitaet loest neue Emission aus`() = runTest {
        val env = Env()
        val e = collect(env, d1, d1)
        val n = e.size
        env.activityRepo.upsert(activity("a1", d1, "met8", 60))
        assertTrue(e.size > n)
        assertEquals(7 * 1730.0 / 24, e.last().single().activityKcal, delta)
    }

    @Test fun `AK5 Periode loest neue Emission aus`() = runTest {
        val env = Env()
        val e = collect(env, d1, d1)
        val n = e.size
        env.settingsRepo.upsertPeriod(period1.copy(baseFactor = 1.4, targetDeficitKcal = 500))
        assertTrue(e.size > n)
        assertEquals(1.4, e.last().single().baseFactor, delta)
        assertEquals(500, e.last().single().targetDeficit)
    }

    @Test fun `Status ignoriert DayRecord closed`() = runTest {
        val env = Env(now = Instant.parse("2026-06-01T12:00:00Z"))
        env.dayRepo.setAll(listOf(DayRecord("day-$d1", t0, d1, true, t0), DayRecord("day-$d2", t0, d2, true, t0)))
        val days = collect(env, d1, d2).last()
        assertEquals(DayStatus.OPEN, days[0].status) // heute mit Einträgen
        assertEquals(DayStatus.OPEN, days[1].status) // Zukunft ohne Einträge
    }

    @Test fun `Heute mit Zufuhr ist OPEN`() = runTest {
        val env = Env(now = Instant.parse("2026-06-01T12:00:00Z"))
        assertEquals(DayStatus.OPEN, collect(env, d1, d1).last().single().status)
    }

    @Test fun `Gestern mit Zufuhr ab Minimum ist CLOSED`() = runTest {
        val env = Env(now = Instant.parse("2026-06-02T12:00:00Z"))
        assertEquals(DayStatus.CLOSED, collect(env, d1, d1).last().single().status)
    }

    @Test fun `Gestern unter Minimum ist INVALID`() = runTest {
        val env = Env(now = Instant.parse("2026-06-02T12:00:00Z"))
        env.intakeRepo.setAll(listOf(intake("i1", d1, 1000)))
        assertEquals(DayStatus.INVALID, collect(env, d1, d1).last().single().status)
    }

    @Test fun `Gestern ohne Eintraege ist OPEN`() = runTest {
        val env = Env(now = Instant.parse("2026-06-03T12:00:00Z"))
        assertEquals(DayStatus.OPEN, collect(env, d2, d2).last().single().status)
    }

    @Test fun `02 30 gehoert noch zum Vortag, ab 03 00 ist der Vortag vergangen`() = runTest {
        val before = Env(now = Instant.parse("2026-06-02T02:30:00Z"))
        assertEquals(DayStatus.OPEN, collect(before, d1, d1).last().single().status)
        val after = Env(now = Instant.parse("2026-06-02T03:00:00Z"))
        assertEquals(DayStatus.CLOSED, collect(after, d1, d1).last().single().status)
    }

    @Test fun `Nachtrag zu einem vergangenen Tag ohne Eintraege macht ihn CLOSED`() = runTest {
        val env = Env(now = Instant.parse("2026-06-04T12:00:00Z"))
        val e = collect(env, d2, d2)
        assertEquals(DayStatus.OPEN, e.last().single().status)
        env.intakeRepo.upsert(intake("i9", d2, 1800))
        assertEquals(DayStatus.CLOSED, e.last().single().status)
    }

    @Test fun `AK5 Profil und Aktivitaetstyp loesen neue Emission aus`() = runTest {
        val env = Env()
        val e = collect(env, d1, d1)
        env.profileRepo.save(profile.copy(heightCm = 190))
        assertEquals(1730.0 + 62.5, e.last().single().bmr, delta)
        env.typeRepo.upsert(met8.copy(met = 1.0))
        assertEquals(0.0, e.last().single().activityKcal, delta)
    }

    @Test fun `startDate-Aenderung loest neue Emission aus`() = runTest {
        val env = Env()
        val e = collect(env, d1, d2)
        assertEquals(2, e.last().size)
        env.settingsRepo.save(settings(d2))
        assertEquals(listOf(d2), e.last().map { it.date })
    }
}
