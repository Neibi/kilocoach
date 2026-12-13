// Diese Testdatei prüft ObserveDeficitLimits mit Fake-Repositories: Maximum aus dem ⌀ TDEE abgeschlossener Tage, Fallback ohne
// Historie, Ignorieren von OFFEN/UNGÜLTIG und das 14-Tage-Fenster. Heute ist 2026-06-20, Start 2026-06-01 (Mann 180 cm, 80 kg, BMR 1730).
// Ein gesperrter Regler (Differenz < 100) ist über diese Kette nicht erreichbar (Differenz >= 200); er steht in DeficitLimitsTest.
package de.apps.kilocoach.domain.energy

import de.apps.kilocoach.domain.balance.ObserveDaySummaries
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
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObserveDeficitLimitsTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val start = d("2026-06-01")
    private val today = d("2026-06-20")

    private fun d(text: String) = LogicalDate.parse(text)

    private val met8 = ActivityType("met8", t0, "Joggen", 8.0, null)

    private inner class Env(sex: Sex = Sex.MALE, kg: Double = 80.0, heightCm: Int = 180, withProfile: Boolean = true) {
        /** Heute ist [today] (20. Juni), die Testtage davor sind vergangen (D-81). */
        private val clock = FixedClock(Instant.parse("2026-06-20T12:00:00Z"))
        val dayRepo = FakeDayRepository(clock)
        val intakeRepo = FakeIntakeRepository()
        val activityRepo = FakeActivityRepository()
        private val settings = AppSettings(t0, start, null, 1.0, 0.75, 1.25)
        private val periods = listOf(SettingsPeriod("p", t0, start, 1.2, 300))
        private val useCase = ObserveDeficitLimits(
            ObserveDaySummaries(
                FakeProfileRepository(if (withProfile) Profile("pr", t0, heightCm, 1986, sex, start) else null),
                FakeWeightRepository(listOf(WeightMeasurement("w", t0, start, t0, kg))),
                intakeRepo,
                activityRepo,
                FakeActivityTypeRepository(listOf(met8)),
                dayRepo,
                FakeSettingsRepository(settings, periods),
                clock,
                FixedZoneProvider(ZoneId.of("UTC")),
            ),
        )

        suspend fun close(date: String, intakeKcal: Int = 2000) {
            intakeRepo.upsert(IntakeEntry("i$date", t0, d(date), t0, "x", intakeKcal, IntakeSource.MANUAL, null, null, null))
        }

        suspend fun jog(date: String) =
            activityRepo.upsert(ActivityEntry("a$date", t0, d(date), "met8", 60, null, ActivitySource.MANUAL, null, null, false))

        suspend fun limits() = useCase(today).first()
    }

    @Test fun `drei abgeschlossene Tage TDEE 2076 und Mindestzufuhr 1530 ergeben 500`() = runTest {
        val env = Env()
        listOf("2026-06-15", "2026-06-16", "2026-06-17").forEach { env.close(it) }
        assertEquals(DeficitMax(500, locked = false), env.limits())
    }

    @Test fun `ohne Historie Fallback BMR mal Faktor ergibt 450 bei der Frau`() = runTest {
        // Frau 165 cm, 70 kg, 40 Jahre: BMR 1370,25, TDEE 1644,3, Mindestzufuhr 1170, Differenz 474,3.
        assertEquals(DeficitMax(450, locked = false), Env(Sex.FEMALE, 70.0, 165).limits())
    }

    // Frau: ohne Aktivität TDEE 1644 (Differenz 474 -> 450); mit Joggen am Tag steigt das Mittel über 500.
    @Test fun `offene und ungueltige Tage werden ignoriert`() = runTest {
        val env = Env(Sex.FEMALE, 70.0, 165)
        env.close("2026-06-15")
        env.jog("2026-06-16") // offen
        env.close("2026-06-17", intakeKcal = 100) // UNGÜLTIG
        env.jog("2026-06-17")
        assertEquals(DeficitMax(450, locked = false), env.limits())
    }

    @Test fun `Tag 14 Tage zurueck liegt ausserhalb des Fensters, Tag 13 Tage zurueck innerhalb`() = runTest {
        val outside = Env(Sex.FEMALE, 70.0, 165).apply { close("2026-06-06"); jog("2026-06-06") } // heute − 14
        assertEquals(DeficitMax(450, locked = false), outside.limits()) // Fallback statt hohem Aktivitäts-TDEE
        val inside = Env(Sex.FEMALE, 70.0, 165).apply { close("2026-06-07"); jog("2026-06-07") } // heute − 13
        assertEquals(DeficitMax(500, locked = false), inside.limits())
    }

    @Test fun `ohne Profil kein Wert`() = runTest {
        assertNull(Env(withProfile = false).limits())
    }
}
