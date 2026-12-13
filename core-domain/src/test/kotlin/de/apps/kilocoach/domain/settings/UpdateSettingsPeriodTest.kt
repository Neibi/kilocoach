// Diese Testdatei prüft UpdateSettingsPeriod mit Fake-Repositories (D-8, D-69): neue Periode ab heute, Ersetzen am selben Tag,
// keine Schreibung ohne Änderung und stabile DaySummary vergangener Tage. Start ist 2026-06-01 mit Faktor 1,2 und Defizit 300.
package de.apps.kilocoach.domain.settings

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
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class UpdateSettingsPeriodTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val d1 = LogicalDate.parse("2026-06-01")
    private val d5 = LogicalDate.parse("2026-06-05")
    private val d10 = LogicalDate.parse("2026-06-10")
    private val first = SettingsPeriod("p1", t0, d1, 1.2, 300)
    private val settings = FakeSettingsRepository(AppSettings(t0, d1, null, 1.0, 0.75, 1.25), listOf(first))
    private var ids = 0
    private val useCase = UpdateSettingsPeriod(settings, FixedClock(t0), newId = { "new${ids++}" })

    private suspend fun periods() = settings.observePeriods().first().sortedBy { it.validFrom }

    private fun values(p: List<SettingsPeriod>) = p.map { Triple(it.validFrom.toString(), it.baseFactor, it.targetDeficitKcal) }

    @Test fun `Faktorwechsel legt Periode ab heute an und behaelt das Defizit`() = runTest {
        useCase(d10, baseFactor = 1.3)
        assertEquals(listOf(Triple("2026-06-01", 1.2, 300), Triple("2026-06-10", 1.3, 300)), values(periods()))
    }

    @Test fun `zweite Aenderung am selben Tag ersetzt die Periode`() = runTest {
        useCase(d10, baseFactor = 1.3)
        useCase(d10, targetDeficitKcal = 250)
        assertEquals(listOf(Triple("2026-06-01", 1.2, 300), Triple("2026-06-10", 1.3, 250)), values(periods()))
    }

    @Test fun `ohne Aenderung wird nicht geschrieben`() = runTest {
        useCase(d10, baseFactor = 1.2, targetDeficitKcal = 300)
        useCase(d10)
        assertEquals(listOf(first), periods())
    }

    @Test fun `Faktor wird aufs Raster gebracht`() = runTest {
        useCase(d10, baseFactor = 1.3000000001)
        assertEquals(1.3, periods().last().baseFactor)
    }

    @Test fun `ohne Periode wird eine IllegalStateException geworfen`() = runTest {
        settings.setPeriods(emptyList())
        assertFailsWith<IllegalStateException> { useCase(d10, baseFactor = 1.3) }
    }

    @Test fun `DaySummary vergangener Tage bleibt nach dem Faktorwechsel gleich`() = runTest {
        val observe = ObserveDaySummaries(
            FakeProfileRepository(Profile("pr", t0, 180, 1986, Sex.MALE, d1)),
            FakeWeightRepository(listOf(WeightMeasurement("w", t0, d1, t0, 80.0))),
            FakeIntakeRepository(),
            FakeActivityRepository(),
            FakeActivityTypeRepository(),
            FakeDayRepository(FixedClock(t0)),
            settings,
            FixedClock(t0), de.apps.kilocoach.domain.time.FixedZoneProvider(java.time.ZoneId.of("UTC")),
        )
        val before = observe(d5, d5).first()
        useCase(d10, baseFactor = 1.3)
        assertEquals(before, observe(d5, d5).first())
        assertEquals(2076, before.single().tdee)
        assertEquals(2249, observe(d10, d10).first().single().tdee)
    }
}
