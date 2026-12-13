// Diese Testdatei prüft ActivityViewModel und ActivityTypeViewModel mit Fakes aus core-domain (testFixtures): Hinzufügen (nur Typ und Minuten, D-113), Vorbelegung aus dem letzten Eintrag,
// Sperre eines Typs ohne MET, kcal-Anzeige mit BMR 1730 (ändert sich mit dem Trendgewicht), Löschen mit Rückgängig sowie Typen anlegen, ändern und
// Löschschutz sowie Schritte-Einträge aus Health Connect (Schalter „Zählt mit“, Hinweis „möglicherweise doppelt“, kein Dialog). Heute ist 2026-06-10, Start 2026-06-01; das Profil entspricht ObserveDaySummariesTest (Mann, 1986, 180 cm, 80 kg).
package de.apps.kilocoach.activity

import de.apps.kilocoach.activity.types.ActivityTypeViewModel
import de.apps.kilocoach.domain.activity.ActivityError
import de.apps.kilocoach.domain.activity.ActivityField
import de.apps.kilocoach.domain.activity.AddActivityEntry
import de.apps.kilocoach.domain.activity.DeleteActivityType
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
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.seed.ActivityTypeSeeds
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ActivityViewModelTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val now = Instant.parse("2026-06-10T17:00:00Z")
    private val start = LogicalDate.parse("2026-06-01")
    private val today = LogicalDate.parse("2026-06-10")
    private val clock = FixedClock(now)

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val walking = ActivityTypeSeeds.WALKING
    private val cycling = ActivityTypeSeeds.CYCLING
    /** Typ ohne MET: Erfassung gesperrt. */
    private val gym = ActivityType("blocked", t0, "Gesperrt", null, null)

    private inner class Env(entries: List<ActivityEntry> = emptyList(), types: List<ActivityType> = listOf(walking, cycling, gym)) {
        val activities = FakeActivityRepository(entries)
        val typeRepo = FakeActivityTypeRepository(types)
        val weights = FakeWeightRepository(listOf(WeightMeasurement("w1", t0, start, t0, 80.0)))
        private val settings = FakeSettingsRepository(
            AppSettings(t0, start, null, 1.0, 0.75, 1.25),
            listOf(SettingsPeriod("p", t0, start, 1.2, 300)),
        )
        private var ids = 0
        private val summaries = ObserveDaySummaries(
            FakeProfileRepository(Profile("profile", t0, 180, 1986, Sex.MALE, start)),
            weights, FakeIntakeRepository(), activities, typeRepo, FakeDayRepository(clock), settings,
            clock, de.apps.kilocoach.domain.time.FixedZoneProvider(java.time.ZoneId.of("UTC")),
        )
        val vm = ActivityViewModel(
            activities, typeRepo, settings, summaries,
            AddActivityEntry(activities, clock) { "n${ids++}" }, clock, flowOf(today), null,
        )
    }

    private fun entry(id: String, typeId: String, min: Int, at: Instant = t0, km: Double? = null) =
        ActivityEntry(id, at, today, typeId, min, km, ActivitySource.MANUAL, null, null, false)

    private fun env(e: Env, block: suspend ActivityViewModel.() -> Unit) = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { e.vm.state.collect {} }
        e.vm.block()
    }

    private fun stepsEntry(id: String, typeId: String, min: Int, excluded: Boolean = false) =
        ActivityEntry(id, t0, today, typeId, min, null, ActivitySource.HEALTH_CONNECT, null, "steps-$today", excluded)

    @Test fun stepsEntryHasSwitchNoDialogAndSwitchChangesKcal() {
        val e = Env(listOf(stepsEntry("s", walking.id, 60)))
        env(e) {
            val row = state.value.rows.single()
            assertTrue(row.isSteps)
            assertEquals(false, row.possiblyDouble)
            assertEquals(202, state.value.sumKcal)
            onEntryClick(row)
            assertNull(state.value.dialog)
            onCountsChange(row, false)
            assertTrue(e.activities.observeDay(today).first().single().excluded)
            assertNull(state.value.rows.single().kcal)
            assertEquals(0, state.value.sumKcal)
            onCountsChange(state.value.rows.single(), true)
            assertEquals(202, state.value.sumKcal)
        }
    }

    @Test fun possiblyDoubleOnlyWithManualEntryOfSameType() {
        val e = Env(listOf(stepsEntry("s", walking.id, 60, excluded = true), entry("m", walking.id, 30), entry("c", cycling.id, 20, km = 5.0)))
        env(e) {
            val rows = state.value.rows.associateBy { it.entry.id }
            assertTrue(rows.getValue("s").possiblyDouble)
            assertEquals(false, rows.getValue("m").possiblyDouble)
            assertEquals(false, rows.getValue("m").isSteps)
        }
    }

    @Test fun addMetEntryWithPreviewAndKcal() {
        val e = Env()
        env(e) {
            onTypePicked(walking)
            assertEquals("30", state.value.dialog?.durationText)
            onDurationChange("60")
            assertEquals(202, state.value.previewKcal) // 2,8 * 72,083 = 201,83
            onDialogConfirm()
            val s = state.value
            assertNull(s.dialog)
            val row = s.rows.single()
            assertEquals(60, row.entry.durationMin)
            assertEquals(today, row.entry.logicalDate)
            assertEquals(ActivitySource.MANUAL, row.entry.source)
            assertEquals(202, row.kcal)
            assertEquals(202, s.sumKcal)
        }
    }

    @Test fun prefillFromLastEntryOfType() {
        val e = Env(listOf(entry("a", walking.id, 20, t0), entry("b", walking.id, 45, now)))
        env(e) {
            onTypePicked(walking)
            assertEquals("45", state.value.dialog?.durationText)
        }
    }

    @Test fun cyclingIsPlainMetEntryWithoutKm() {
        val e = Env()
        env(e) {
            onTypePicked(cycling)
            assertEquals("30", state.value.dialog?.durationText)
            assertEquals(252, state.value.previewKcal) // 7 * 72,083 * 0,5 = 252,29 (MET 8, BMR 1730)
            onDialogConfirm()
            val saved = state.value.rows.single()
            assertEquals(30, saved.entry.durationMin)
            assertNull(saved.entry.distanceKm)
        }
    }

    @Test fun invalidInputKeepsDialogAndShowsError() {
        val e = Env()
        env(e) {
            onTypePicked(walking)
            onDurationChange("0")
            onDialogConfirm()
            assertNotNull(state.value.dialog)
            assertEquals(ActivityError.OUT_OF_RANGE, state.value.dialog?.errors?.get(ActivityField.DURATION))
            assertTrue(state.value.rows.isEmpty())
        }
    }

    @Test fun typeWithoutMetIsBlocked() {
        val e = Env()
        env(e) {
            onTypePicked(gym)
            assertTrue(state.value.dialogBlocked)
            assertNull(state.value.previewKcal)
            onDialogConfirm()
            assertTrue(state.value.rows.isEmpty())
            e.typeRepo.upsert(gym.copy(met = 5.0))
            onTypePicked(state.value.types.single { it.id == gym.id })
            onDurationChange("45")
            assertEquals(false, state.value.dialogBlocked)
            assertEquals(216, state.value.previewKcal)
            onDialogConfirm()
            assertEquals(216, state.value.rows.single().kcal)
        }
    }

    @Test fun editChangesDurationAndKeepsType() {
        val e = Env(listOf(entry("a", walking.id, 20)))
        env(e) {
            onEntryClick(state.value.rows.single())
            onDurationChange("50")
            onDialogConfirm()
            val saved = state.value.rows.single().entry
            assertEquals(50, saved.durationMin)
            assertEquals(walking.id, saved.typeId)
            assertEquals(now, saved.updatedAt)
        }
    }

    @Test fun editOldCyclingEntryKeepsDistanceKm() {
        val e = Env(listOf(entry("a", cycling.id, 40, km = 12.0)))
        env(e) {
            onEntryClick(state.value.rows.single())
            assertEquals("40", state.value.dialog?.durationText)
            onDurationChange("50")
            onDialogConfirm()
            assertEquals(50, state.value.rows.single().entry.durationMin)
            assertEquals(12.0, state.value.rows.single().entry.distanceKm)
        }
    }

    @Test fun deleteAndUndo() {
        val e = Env(listOf(entry("a", walking.id, 20)))
        env(e) {
            onEntryClick(state.value.rows.single())
            onDialogDelete()
            assertTrue(state.value.rows.isEmpty())
            assertEquals("a", state.value.deleted?.id)
            onUndoDelete()
            assertEquals("a", state.value.rows.single().entry.id)
            assertNull(state.value.deleted)
        }
    }

    @Test fun kcalFollowsTrendWeight() {
        val e = Env(listOf(entry("a", walking.id, 60)))
        env(e) {
            val before = state.value.rows.single().kcal
            e.weights.upsert(WeightMeasurement("w2", t0, today, t0, 70.0))
            val after = state.value.rows.single().kcal
            assertTrue(after!! < before!!)
        }
    }

    @Test fun twoEntriesSummedUnrounded() {
        val e = Env(listOf(entry("a", walking.id, 30), entry("b", walking.id, 30)))
        env(e) {
            val single = (3.8 - 1) * 1730.0 / 24 * 0.5
            assertEquals(Math.round(single * 2).toInt(), state.value.sumKcal)
        }
    }

    // --- Typenverwaltung ---

    private class TypeEnv(entries: List<ActivityEntry>, types: List<ActivityType>, editId: String? = null, clock: FixedClock) {
        val types = FakeActivityTypeRepository(types)
        val vm = ActivityTypeViewModel(
            this.types, DeleteActivityType(this.types, FakeActivityRepository(entries)), clock, editId, newId = { "new" },
        )
    }

    private fun typeEnv(block: suspend ActivityTypeViewModel.(TypeEnv) -> Unit, entries: List<ActivityEntry> = emptyList(), editId: String? = null) = runTest {
        val e = TypeEnv(entries, listOf(walking, cycling, gym), editId, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { e.vm.state.collect {} }
        e.vm.block(e)
    }

    @Test fun newTypeNameMustBeUnique() = typeEnv({ e ->
        onNew()
        onNameChange("gehen")
        onMetChange("5,5")
        onSave()
        assertEquals(ActivityError.DUPLICATE, state.value.edit?.errors?.get(ActivityField.NAME))
        onNameChange("Tanzen")
        onSave()
        assertNull(state.value.edit)
        val created = e.types.observeAll().first().single { it.id == "new" }
        assertEquals(5.5, created.met)
    })

    @Test fun editBlockedTypeSetsMetAndOpensByRouteId() = typeEnv({ e ->
        assertEquals(gym.id, state.value.edit?.type?.id)
        onMetChange("5")
        onSave()
        assertEquals(5.0, e.types.observeAll().first().single { it.id == gym.id }.met)
    }, editId = gym.id)

    @Test fun deleteBlockedWithEntriesAllowedWithout() = typeEnv({ e ->
        onEdit(walking)
        onDelete()
        assertTrue(state.value.edit?.deleteBlocked == true)
        assertEquals(3, e.types.observeAll().first().size)
        onEdit(cycling)
        onDelete()
        assertNull(state.value.edit)
        assertEquals(listOf(walking.id, gym.id).toSet(), e.types.observeAll().first().map { it.id }.toSet())
    }, entries = listOf(entry("a", walking.id, 20)))
}
