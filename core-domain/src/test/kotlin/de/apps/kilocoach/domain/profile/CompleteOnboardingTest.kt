// Diese Testdatei prüft CompleteOnboarding mit den Fake-Repositories aus testFixtures (Mann 180 cm, 80 kg, 1986, 2026-06-02 02:30 Berlin).
// Geprüft werden Ergebnis (Messung, Starttag, Periode, Profil), die Schreibreihenfolge mit Profil zuletzt, das Standarddefizit
// und die Wiederholung nach Abbruch. Sie sichert Akzeptanzkriterium 3 und die Risiko-Abnahme „Profil zuletzt“.
package de.apps.kilocoach.domain.profile

import de.apps.kilocoach.domain.energy.DeficitMax
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.fake.FakeProfileRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeWeightRepository
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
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
import kotlin.test.assertFailsWith

class CompleteOnboardingTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val now = Instant.parse("2026-06-02T00:30:00Z") // 02:30 Berlin, logischer Tag 2026-06-01
    private val day = LogicalDate.parse("2026-06-01")
    private val log = mutableListOf<String>()

    private val profiles = FakeProfileRepository()
    private val weights = FakeWeightRepository()
    private val settings = FakeSettingsRepository(AppSettings(Instant.EPOCH, null, null, 1.0, 0.75, 1.25))
    private var ids = 0

    private val profileRepo = object : ProfileRepository by profiles {
        override suspend fun save(profile: Profile) { log += "profile"; profiles.save(profile) }
    }
    private val weightRepo = object : WeightRepository by weights {
        override suspend fun upsert(m: WeightMeasurement) { log += "weight"; weights.upsert(m) }
    }
    private val settingsRepo = object : SettingsRepository by settings {
        override suspend fun save(settings: AppSettings) { log += "startDate"; this@CompleteOnboardingTest.settings.save(settings) }
        override suspend fun upsertPeriod(period: SettingsPeriod) { log += "period"; this@CompleteOnboardingTest.settings.upsertPeriod(period) }
    }

    private val useCase = CompleteOnboarding(
        profileRepo, weightRepo, settingsRepo, FixedClock(now), FixedZoneProvider(zone), newId = { "id${ids++}" },
    )
    private val input = ProfileInput(180, 1986, Sex.MALE, 80.0)

    @Test fun `legt Messung Starttag Periode und Profil an`() = runTest {
        useCase(input)

        val ms = weights.observeAll().first()
        assertEquals(1, ms.size)
        assertEquals(80.0, ms[0].kg)
        assertEquals(day, ms[0].logicalDate)
        assertEquals(now, ms[0].timestamp)

        assertEquals(day, settings.observe().first().startDate)
        assertEquals(now, settings.observe().first().updatedAt)

        val periods = settings.observePeriods().first()
        assertEquals(1, periods.size)
        assertEquals(day, periods[0].validFrom)
        assertEquals(1.2, periods[0].baseFactor)
        assertEquals(300, periods[0].targetDeficitKcal)

        val p = profiles.observe().first()!!
        assertEquals(day, p.createdDate)
        assertEquals(180, p.heightCm)
        assertEquals(1986, p.birthYear)
        assertEquals(Sex.MALE, p.sex)
    }

    @Test fun `Reihenfolge Messung Starttag Periode Profil zuletzt`() = runTest {
        useCase(input)
        assertEquals(listOf("weight", "startDate", "period", "profile"), log)
    }

    @Test fun `Wiederholung erzeugt keine zweite Messung`() = runTest {
        useCase(input)
        useCase(input.copy(weightKg = 79.0))
        val ms = weights.observeAll().first()
        assertEquals(1, ms.size)
        assertEquals(79.0, ms[0].kg)
        assertEquals(1, settings.observePeriods().first().size)
    }

    @Test fun `ungueltige Eingabe schreibt nichts`() = runTest {
        assertFailsWith<IllegalArgumentException> { useCase(input.copy(heightCm = 250)) }
        assertEquals(emptyList(), log)
    }

    @Test fun `gesperrter Regler ergibt Defizit 0`() {
        assertEquals(0, CompleteOnboarding.initialDeficit(DeficitMax(75, true)))
        assertEquals(0, CompleteOnboarding.initialDeficit(DeficitMax(0, true)))
    }

    @Test fun `Standarddefizit wird durch das Maximum begrenzt`() {
        assertEquals(300, CompleteOnboarding.initialDeficit(DeficitMax(500, false)))
        assertEquals(125, CompleteOnboarding.initialDeficit(DeficitMax(125, false)))
        assertEquals(100, CompleteOnboarding.initialDeficit(DeficitMax(100, false)))
    }
}
