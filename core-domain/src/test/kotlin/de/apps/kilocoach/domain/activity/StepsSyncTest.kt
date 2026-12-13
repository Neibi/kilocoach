// Diese Testdatei prüft StepsSyncPlan (Rundung, Sockel, nicht rückwirkend, excluded, doppelt) und SyncSteps (Bereich, Vorbedingungen) mit Fakes.
// Eingaben sind feste Uhr und Zone (Europe/Berlin, heute = 2026-12-09), Schritte je Tag und Beispiel-Einträge.
// Sie sichert die Regeln aus D-96 für Aufgabe 29.
package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.fake.FakeActivityRepository
import de.apps.kilocoach.domain.fake.FakeActivityTypeRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.fake.FakeStepsSource
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.seed.ActivityTypeSeeds
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StepsSyncTest {
    private val now = Instant.parse("2026-12-09T10:00:00Z")
    private val clock = FixedClock(now)
    private val today = LogicalDate.parse("2026-12-09")
    private val walk = "walk"

    private fun d(text: String) = LogicalDate.parse(text)

    private fun entry(
        date: String,
        source: ActivitySource = ActivitySource.MANUAL,
        type: String = walk,
        min: Int = 30,
        id: String = "e-$date-$source-$type",
        excluded: Boolean = false,
        steps: Int? = null,
    ) = ActivityEntry(
        id, Instant.EPOCH, d(date), type, min, null, source, null,
        if (source == ActivitySource.HEALTH_CONNECT) "steps-$date" else null, excluded, steps,
    )

    private fun plan(daily: Map<LogicalDate, Long>, existing: List<ActivityEntry> = emptyList(), baseline: Int = 3000) =
        StepsSyncPlan.plan(daily, existing, walk, baseline, today, clock) { "new" }

    // --- Rundung und Sockel ---

    @Test fun `Minuten runden kaufmaennisch`() {
        assertEquals(0, StepsSyncPlan.minutes(3049, 3000))
        assertEquals(1, StepsSyncPlan.minutes(3050, 3000))
        assertEquals(1, StepsSyncPlan.minutes(3149, 3000))
        assertEquals(2, StepsSyncPlan.minutes(3150, 3000))
        assertEquals(70, StepsSyncPlan.minutes(10_000, 3000))
    }

    @Test fun `unter Sockel und Sockel genau ergeben 0`() {
        assertEquals(0, StepsSyncPlan.minutes(0, 3000))
        assertEquals(0, StepsSyncPlan.minutes(3000, 3000))
        assertEquals(0, StepsSyncPlan.minutes(2000, 3000))
    }

    @Test fun `Sockel 0 zaehlt alle Schritte`() = assertEquals(30, StepsSyncPlan.minutes(3000, 0))

    @Test fun `extrem grosse Schrittzahl laeuft nicht ueber`() =
        assertEquals(Int.MAX_VALUE, StepsSyncPlan.minutes(Long.MAX_VALUE / 2, 0))

    @Test fun `Sockel wird auf Raster und Grenzen gebracht`() {
        assertEquals(0, StepsLimits.snapBaseline(-300))
        assertEquals(10_000, StepsLimits.snapBaseline(20_000))
        assertEquals(3000, StepsLimits.snapBaseline(3100))
        assertEquals(3500, StepsLimits.snapBaseline(3250))
    }

    // --- Planung ---

    @Test fun `fehlender Tag wird angelegt`() {
        val a = plan(mapOf(d("2026-12-05") to 6000L)).single() as StepsAction.Insert
        assertEquals(walk, a.entry.typeId)
        assertEquals(30, a.entry.durationMin)
        assertEquals(6000, a.entry.steps)
        assertEquals("steps-2026-12-05", a.entry.externalId)
        assertEquals(ActivitySource.HEALTH_CONNECT, a.entry.source)
        assertNull(a.entry.sourceApp)
        assertNull(a.entry.distanceKm)
        assertFalse(a.entry.excluded)
        assertEquals(d("2026-12-05"), a.entry.logicalDate)
        assertEquals(now, a.entry.updatedAt)
    }

    @Test fun `unter einer Minute ergibt keine Aktion`() {
        assertTrue(plan(mapOf(d("2026-12-05") to 3040L)).isEmpty())
        assertTrue(plan(emptyMap()).isEmpty())
    }

    @Test fun `unter einer Minute laesst bestehenden Eintrag unberuehrt`() {
        val existing = listOf(hc("2026-12-09", 20, 5000))
        assertTrue(plan(mapOf(today to 2000L), existing).isEmpty())
    }

    @Test fun `manueller Gehen-Eintrag am Tag legt ausgeschlossen an`() {
        val a = plan(mapOf(d("2026-12-05") to 6000L), listOf(entry("2026-12-05"))).single() as StepsAction.Insert
        assertTrue(a.entry.excluded)
    }

    @Test fun `manueller Eintrag anderen Typs oder anderen Tags schliesst nicht aus`() {
        val existing = listOf(entry("2026-12-05", type = "jog"), entry("2026-12-04"))
        assertFalse((plan(mapOf(d("2026-12-05") to 6000L), existing).single() as StepsAction.Insert).entry.excluded)
    }

    private fun hc(date: String, min: Int, steps: Int?, id: String = "x", excluded: Boolean = false) =
        entry(date, ActivitySource.HEALTH_CONNECT, min = min, id = id, excluded = excluded, steps = steps)

    @Test fun `heute wird mit aktuellem Sockel neu gerechnet, Id und excluded bleiben`() {
        val a = plan(mapOf(today to 6000L), listOf(hc("2026-12-09", 10, 4000, excluded = true))).single() as StepsAction.Update
        assertEquals("x", a.entry.id)
        assertEquals(30, a.entry.durationMin)
        assertEquals(6000, a.entry.steps)
        assertTrue(a.entry.excluded)
    }

    @Test fun `Sockelaenderung rechnet heute neu, gestern behaelt alte Minuten`() {
        val existing = listOf(hc("2026-12-09", 30, 6000, "t"), hc("2026-12-08", 30, 6000, "y"))
        val same = mapOf(today to 6000L, d("2026-12-08") to 6000L)
        val actions = plan(same, existing, baseline = 4000)
        assertEquals(listOf("t"), actions.map { it.entry.id })
        assertEquals(20, actions.single().entry.durationMin)
    }

    @Test fun `gestern waechst nur um die zusaetzlichen Schritte mit altem Sockel`() {
        val existing = listOf(hc("2026-12-08", 30, 6000))
        val a = plan(mapOf(d("2026-12-08") to 7050L), existing, baseline = 8000).single() as StepsAction.Update
        assertEquals(41, a.entry.durationMin) // 30 + round(1050 / 100) = 30 + 11 (kaufmaennisch)
        assertEquals(7050, a.entry.steps)
    }

    @Test fun `gestern ohne mehr Schritte oder ohne gespeicherte Schritte keine Aktion`() {
        val day = d("2026-12-08")
        assertTrue(plan(mapOf(day to 6000L), listOf(hc("2026-12-08", 30, 6000))).isEmpty())
        assertTrue(plan(mapOf(day to 5000L), listOf(hc("2026-12-08", 30, 6000))).isEmpty())
        assertTrue(plan(mapOf(day to 9000L), listOf(hc("2026-12-08", 30, null))).isEmpty())
    }

    @Test fun `gestern kleine Zuwaechse uebernehmen die Schritte und gehen ueber mehrere Laeufe nicht verloren`() {
        val day = d("2026-12-08")
        val e = hc("2026-12-08", 30, 6000)
        val first = (plan(mapOf(day to 6040L), listOf(e)).single() as StepsAction.Update).entry
        assertEquals(6040, first.steps)
        assertEquals(30, first.durationMin)
        val second = (plan(mapOf(day to 6080L), listOf(first)).single() as StepsAction.Update).entry
        assertEquals(6080, second.steps)
        assertEquals(31, second.durationMin)
    }

    @Test fun `heute unter einer Minute oder unveraendert ergibt keine Aktion`() {
        assertTrue(plan(mapOf(today to 3040L), listOf(hc("2026-12-09", 30, 6000))).isEmpty())
        assertTrue(plan(mapOf(today to 6000L), listOf(hc("2026-12-09", 30, 6000))).isEmpty())
    }

    @Test fun `heute ohne gespeicherte Schritte wird gefuellt`() {
        val a = plan(mapOf(today to 6000L), listOf(hc("2026-12-09", 30, null))).single() as StepsAction.Update
        assertEquals(6000, a.entry.steps)
    }

    @Test fun `vorgestern und aelter nie`() {
        val existing = listOf(hc("2026-12-07", 10, 4000), hc("2026-12-05", 30, 6000))
        assertTrue(plan(mapOf(d("2026-12-07") to 9000L, d("2026-12-05") to 9000L), existing, baseline = 4000).isEmpty())
    }

    @Test fun `zweiter Lauf erzeugt keine Duplikate`() {
        val first = plan(mapOf(d("2026-12-05") to 6000L)).map { it.entry }
        assertTrue(plan(mapOf(d("2026-12-05") to 6000L), first).isEmpty())
    }

    // --- Doppelt ---

    @Test fun `moeglicherweise doppelt nur mit manuellem Eintrag gleichen Typs am Tag`() {
        val hc = entry("2026-12-05", ActivitySource.HEALTH_CONNECT)
        assertTrue(StepsSyncPlan.isPossiblyDouble(hc, listOf(hc, entry("2026-12-05"))))
        assertFalse(StepsSyncPlan.isPossiblyDouble(hc, listOf(hc)))
        assertFalse(StepsSyncPlan.isPossiblyDouble(hc, listOf(hc, entry("2026-12-05", type = "jog"))))
        assertFalse(StepsSyncPlan.isPossiblyDouble(hc, listOf(hc, entry("2026-12-04"))))
        val manual = entry("2026-12-05")
        assertFalse(StepsSyncPlan.isPossiblyDouble(manual, listOf(manual, entry("2026-12-05", id = "m2"))))
    }

    // --- SyncSteps ---

    private fun type(id: String, hc: Int?) = ActivityType(id, Instant.EPOCH, id, 3.5, hc)

    private class Env(
        val source: FakeStepsSource,
        val activities: FakeActivityRepository,
        val useCase: SyncSteps,
    )

    private fun env(
        start: String? = "2026-11-01",
        types: List<ActivityType> = listOf(type(walk, StepsLimits.HC_WALKING_TYPE)),
        source: FakeStepsSource = FakeStepsSource(),
        existing: List<ActivityEntry> = emptyList(),
    ): Env {
        val settings = AppSettings(Instant.EPOCH, start?.let(::d), null, 1.0, 0.75, 1.25)
        val activities = FakeActivityRepository(existing)
        return Env(
            source, activities,
            SyncSteps(
                source, FakeSettingsRepository(settings), FakeActivityTypeRepository(types), activities, clock,
                FixedZoneProvider(ZoneId.of("Europe/Berlin")),
            ) { "id-${System.nanoTime()}" },
        )
    }

    @Test fun `Bereich ist auf 30 Tage begrenzt`() = runTest {
        val e = env(start = "2026-01-01")
        assertEquals(SyncStepsResult.SYNCED, e.useCase())
        val r = e.source.requested!!
        assertEquals(30, r.size)
        assertEquals(d("2026-11-10"), r.first())
        assertEquals(today, r.last())
    }

    @Test fun `Bereich beginnt am Starttag, wenn dieser juenger ist`() = runTest {
        val e = env(start = "2026-12-07")
        e.useCase()
        assertEquals(listOf(d("2026-12-07"), d("2026-12-08"), d("2026-12-09")), e.source.requested)
    }

    @Test fun `Schritte werden geschrieben`() = runTest {
        val e = env(start = "2026-12-08", source = FakeStepsSource(steps = mapOf(d("2026-12-08") to 6000L, today to 3040L)))
        e.useCase()
        val all = e.activities.observeRange(d("2026-12-01"), today).first()
        assertEquals(1, all.size)
        assertEquals(30, all.single().durationMin)
    }

    @Test fun `03_00 Grenze bestimmt heute`() = runTest {
        clock.instant = Instant.parse("2026-12-09T01:30:00Z") // 02:30 Berlin = noch 08.12.
        val e = env(start = "2026-12-01")
        e.useCase()
        assertEquals(d("2026-12-08"), e.source.requested!!.last())
        clock.instant = now
    }

    @Test fun `ohne Quelle, Berechtigung, Startdatum oder Typ wird nichts gelesen`() = runTest {
        val unavailable = env(source = FakeStepsSource(availability = StepsAvailability.NEEDS_INSTALL))
        assertEquals(SyncStepsResult.NOT_AVAILABLE, unavailable.useCase())
        assertNull(unavailable.source.requested)
        val denied = env(source = FakeStepsSource(permitted = false))
        assertEquals(SyncStepsResult.NO_PERMISSION, denied.useCase())
        assertNull(denied.source.requested)
        val noStart = env(start = null)
        assertEquals(SyncStepsResult.NO_START_DATE, noStart.useCase())
        assertNull(noStart.source.requested)
        val noType = env(types = listOf(type("other", null)))
        assertEquals(SyncStepsResult.NO_WALKING_TYPE, noType.useCase())
        assertNull(noType.source.requested)
    }

    @Test fun `Starttag in der Zukunft liest nichts`() = runTest {
        val e = env(start = "2026-12-20")
        assertEquals(SyncStepsResult.SYNCED, e.useCase())
        assertNull(e.source.requested)
    }

    @Test fun `Typ ohne hcExerciseType faellt auf Start-Typ Gehen zurueck`() {
        val seed = ActivityTypeSeeds.WALKING.copy(hcExerciseType = null)
        assertEquals(seed.id, listOf(type("x", null), seed).stepsWalkingType()?.id)
        assertEquals("hc", listOf(seed, type("hc", 79)).stepsWalkingType()?.id)
        assertNull(listOf(type("x", null)).stepsWalkingType())
    }
}
