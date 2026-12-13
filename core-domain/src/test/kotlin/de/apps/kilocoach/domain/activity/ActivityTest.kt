// Diese Testdatei prüft ActivityEnergy (Testtabelle aus Aufgabe 14), ActivityValidator, AddActivityEntry und DeleteActivityType mit Fakes aus testFixtures.
// BMR 1730 entspricht dem Profil aus ObserveDaySummariesTest (Mann, 1986, 180 cm, 80 kg); die Typen sind Beispieltypen, unabhängig von den Seeds.
// Zusätzlich wird die Tagessumme zweier Einträge über ObserveDaySummaries gegen das erwartete TDEE 2665 geprüft.
package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.fake.FakeActivityRepository
import de.apps.kilocoach.domain.fake.FakeActivityTypeRepository
import de.apps.kilocoach.domain.fake.FakeDayRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.fake.FakeProfileRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeWeightRepository
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.model.ActivityType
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActivityTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val now = Instant.parse("2026-06-10T17:00:00Z")
    private val day = LogicalDate.parse("2026-06-01")
    private val bmr = 1730.0
    private val delta = 0.01

    private fun type(met: Double? = null, id: String = "t", name: String = "T") = ActivityType(id, t0, name, met, null)

    private fun entry(typeId: String, min: Int, id: String = "e", at: Instant = t0, km: Double? = null) =
        ActivityEntry(id, at, day, typeId, min, km, ActivitySource.MANUAL, null, null, false)

    private fun kcal(type: ActivityType, min: Int) = ActivityEnergy.netKcal(entry(type.id, min), type, bmr)

    // --- Tabelle Aufgabe 14 ---

    @Test fun `MET 3,5 60 min`() = assertEquals(180.21, kcal(type(3.5), 60), delta)

    @Test fun `MET 8 30 min`() = assertEquals(252.29, kcal(type(8.0), 30), delta)

    @Test fun `fehlender Typ und unvollstaendige Typen zaehlen 0`() {
        assertEquals(0.0, ActivityEnergy.netKcal(entry("x", 30), null, bmr))
        assertEquals(0.0, kcal(type(), 30))
    }

    @Test fun `gesperrte Typen`() {
        assertTrue(ActivityEnergy.isEntryBlocked(type()))
        assertTrue(!ActivityEnergy.isEntryBlocked(type(3.5)))
    }

    @Test fun `zwei Eintraege am Tag summieren sich, TDEE 2665`() = runTest {
        val profile = Profile("profile", t0, 180, 1986, Sex.MALE, day)
        val met8 = type(8.0, id = "m")
        val bike = type(8.0, id = "b")
        val clock = FixedClock(t0)
        val useCase = ObserveDaySummaries(
            FakeProfileRepository(profile),
            FakeWeightRepository(listOf(WeightMeasurement("w", t0, day, t0, 80.0))),
            FakeIntakeRepository(),
            FakeActivityRepository(listOf(entry("m", 30, "a1"), entry("b", 40, "a2"))),
            FakeActivityTypeRepository(listOf(met8, bike)),
            FakeDayRepository(clock),
            FakeSettingsRepository(AppSettings(t0, day, null, 1.0, 0.75, 1.25), listOf(SettingsPeriod("p", t0, day, 1.2, 300))),
            clock, de.apps.kilocoach.domain.time.FixedZoneProvider(java.time.ZoneId.of("UTC")),
        )
        val s = useCase(day, day).first().single()
        assertEquals(588.68, s.activityKcal, delta)
        assertEquals(2665, s.tdee)
    }

    // --- Validator ---

    private fun typeErrors(
        name: String = "Tanzen",
        met: String = "5",
        existing: List<ActivityType> = emptyList(),
        ownId: String? = null,
    ) = ActivityValidator.validateType(name, met, existing, ownId)

    @Test fun `Typ gueltig mit Komma und getrimmtem Namen`() {
        val v = typeErrors(name = "  Tanzen ", met = "5,5")
        assertEquals(ActivityTypeInput("Tanzen", 5.5), v.input)
    }

    @Test fun `Name Fehler`() {
        assertEquals(ActivityError.REQUIRED, typeErrors(name = "  ").errors[ActivityField.NAME])
        assertEquals(ActivityError.TOO_LONG, typeErrors(name = "x".repeat(61)).errors[ActivityField.NAME])
        assertNull(typeErrors(name = "x".repeat(60)).errors[ActivityField.NAME])
    }

    @Test fun `Name eindeutig ohne Gross-Kleinschreibung, eigene id ausgenommen`() {
        val existing = listOf(type(5.0, id = "a", name = "Tanzen"))
        assertEquals(ActivityError.DUPLICATE, typeErrors(name = " TANZEN", existing = existing).errors[ActivityField.NAME])
        assertNull(typeErrors(name = "TANZEN", existing = existing, ownId = "a").errors[ActivityField.NAME])
    }

    @Test fun `MET Grenzen`() {
        fun e(t: String) = typeErrors(met = t).errors[ActivityField.MET]
        assertEquals(ActivityError.OUT_OF_RANGE, e("0,9"))
        assertNull(e("1"))
        assertNull(e("23.0"))
        assertEquals(ActivityError.OUT_OF_RANGE, e("23,1"))
        assertEquals(ActivityError.REQUIRED, e(""))
        assertEquals(ActivityError.INVALID, e("abc"))
        assertEquals(ActivityError.INVALID, e("-3"))
    }

    @Test fun `Eintrag Dauer Grenzen`() {
        fun d(t: String) = ActivityValidator.validateEntry(t).errors[ActivityField.DURATION]
        assertEquals(ActivityError.OUT_OF_RANGE, d("0"))
        assertNull(d("1"))
        assertNull(d("600"))
        assertEquals(ActivityError.OUT_OF_RANGE, d("601"))
        assertEquals(ActivityError.INVALID, d("30,5"))
        assertEquals(30, ActivityValidator.validateEntry(" 30 ").durationMin)
    }

    // --- Use Cases ---

    @Test fun `AddActivityEntry`() = runTest {
        val repo = FakeActivityRepository()
        val e = AddActivityEntry(repo, FixedClock(now), { "id1" })(day, type(5.0), 45)
        assertEquals(ActivityEntry("id1", now, day, "t", 45, null, ActivitySource.MANUAL, null, null, false), e)
        assertEquals(listOf(e), repo.observeDay(day).first())
    }

    @Test fun `AddActivityEntry lehnt gesperrten Typ ab`() = runTest {
        val repo = FakeActivityRepository()
        assertFailsWith<IllegalArgumentException> {
            AddActivityEntry(repo, FixedClock(now))(day, type(), 30)
        }
        assertEquals(emptyList(), repo.observeDay(day).first())
    }

    @Test fun `lastEntryOfType liefert den juengsten Eintrag`() = runTest {
        val repo = FakeActivityRepository(listOf(entry("t", 20, "a", t0), entry("t", 50, "b", now), entry("u", 99, "c", now)))
        assertEquals(50, repo.lastEntryOfType("t")?.durationMin)
        assertNull(repo.lastEntryOfType("none"))
        assertNotNull(repo.lastEntryOfType("u"))
    }

    @Test fun `DeleteActivityType blockiert mit Eintraegen, loescht ohne`() = runTest {
        val types = FakeActivityTypeRepository(listOf(type(5.0, id = "a"), type(5.0, id = "b", name = "B")))
        val delete = DeleteActivityType(types, FakeActivityRepository(listOf(entry("a", 30))))
        assertEquals(DeleteActivityTypeResult.BLOCKED_HAS_ENTRIES, delete("a"))
        assertEquals(2, types.observeAll().first().size)
        assertEquals(DeleteActivityTypeResult.DELETED, delete("b"))
        assertEquals(listOf("a"), types.observeAll().first().map { it.id })
    }
}
