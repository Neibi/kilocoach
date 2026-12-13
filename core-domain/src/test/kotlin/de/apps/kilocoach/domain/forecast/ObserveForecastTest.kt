// Diese Testdatei prüft ObserveForecast mit Fake-Repositories: ohne Ziel NoTarget, ohne Messung NoMeasurement, mit Ziel und 6 abgeschlossenen Tagen
// ein Plan und TooLittleData, mit 7 Tagen ein Band (Range). Heute ist 2026-06-20, Start 2026-06-01 (Mann 180 cm, 80 kg, TDEE 2076, Zieldefizit 300).
package de.apps.kilocoach.domain.forecast

import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.fake.FakeActivityRepository
import de.apps.kilocoach.domain.fake.FakeActivityTypeRepository
import de.apps.kilocoach.domain.fake.FakeDayRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.fake.FakeProfileRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeWeightRepository
import de.apps.kilocoach.domain.energy.Sex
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ObserveForecastTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val start = d("2026-06-01")
    private val today = d("2026-06-20")

    private fun d(text: String) = LogicalDate.parse(text)

    private inner class Env(target: Double?, withWeight: Boolean = true) {
        private val clock = FixedClock(Instant.parse("2026-06-20T12:00:00Z"))
        private val intakeRepo = FakeIntakeRepository()
        private val settings = FakeSettingsRepository(
            AppSettings(t0, start, target, 1.0, 0.75, 1.25),
            listOf(SettingsPeriod("p", t0, start, 1.2, 300)),
        )
        private val weights = FakeWeightRepository(if (withWeight) listOf(WeightMeasurement("w", t0, start, t0, 80.0)) else emptyList())
        private val useCase = ObserveForecast(
            settings,
            weights,
            ObserveDaySummaries(
                FakeProfileRepository(Profile("pr", t0, 180, 1986, Sex.MALE, start)),
                weights,
                intakeRepo,
                FakeActivityRepository(),
                FakeActivityTypeRepository(emptyList()),
                FakeDayRepository(clock),
                settings,
                clock,
                FixedZoneProvider(ZoneId.of("UTC")),
            ),
        )

        suspend fun close(date: String, kcal: Int) =
            intakeRepo.upsert(IntakeEntry("i$date", t0, d(date), t0, "x", kcal, IntakeSource.MANUAL, null, null, null))

        suspend fun state() = useCase(today).first()
    }

    @Test fun `ohne Zielgewicht NoTarget`() = runTest {
        assertEquals(ForecastState.NoTarget, Env(target = null).state())
    }

    @Test fun `ohne Messung NoMeasurement`() = runTest {
        assertEquals(ForecastState.NoMeasurement, Env(target = 75.0, withWeight = false).state())
    }

    @Test fun `Ziel und sechs abgeschlossene Tage ergeben Plan und zu wenig Daten`() = runTest {
        val env = Env(target = 75.0)
        (14..19).forEach { env.close("2026-06-$it", 1900) }
        val state = assertIs<ForecastState.Result>(env.state())
        // ceil(5 kg * 7700 / 300) = 129 Tage
        assertEquals(PlanForecast.OnDate(today.plusDays(129), 129), state.plan)
        assertEquals(ActualForecast.TooLittleData, state.actual)
    }

    @Test fun `sieben abgeschlossene Tage ergeben ein Band`() = runTest {
        val env = Env(target = 75.0)
        (13..19).forEach { env.close("2026-06-$it", if (it % 2 == 0) 1700 else 1900) }
        val state = assertIs<ForecastState.Result>(env.state())
        val range = assertIs<ActualForecast.Range>(state.actual)
        assertTrue(range.earliest <= range.mid)
        range.latest?.let { assertTrue(range.mid <= it) }
    }
}
