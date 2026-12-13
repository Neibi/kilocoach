// Diese Testdatei prüft IntakeViewModel mit Fakes aus core-domain (testFixtures): Hinzufügen (Tag, Felder leeren, Fokus), Fehler,
// Datumsgrenzen (startDate, heute), Tagessumme, Bearbeiten (id/timestamp/logicalDate bleiben), Löschen + Rückgängig und der Nachtrag an
// einem abgeschlossenen Tag und der Klick (26c): PHOTO_AI mit Komposition öffnet den Foto-Graphen (Ereignis), ohne Komposition oder MANUAL den Dialog. Dazu 43 (D-113): Nachschlag (+ öffnet den Dialog „Noch einmal“ bzw. das Kopier-Ereignis, Getränke ohne +, Hinzufügen legt einen neuen Eintrag an), Herkunftssymbole je Quelle samt DISH-Auflösung und die Herkunft des Gerichts aus „Zur Gerichteliste“. Heute ist 2026-06-10 (Instant 2026-06-10 17:00 UTC), Start 2026-06-01.
package de.apps.kilocoach.intake

import de.apps.kilocoach.domain.fake.FakeDishRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.fake.FakeSettingsRepository
import de.apps.kilocoach.domain.intake.AddManualIntake
import de.apps.kilocoach.domain.intake.IntakeError
import de.apps.kilocoach.domain.intake.IntakeField
import de.apps.kilocoach.domain.intake.RepeatIntake
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.meal.MealEstimate
import de.apps.kilocoach.domain.meal.EstimatedComponent
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.DishOrigin
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.dishes.SaveDish
import de.apps.kilocoach.intake.photo.DishAddResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class IntakeViewModelTest {
    private val t0 = Instant.parse("2026-06-01T10:00:00Z")
    private val now = Instant.parse("2026-06-10T17:00:00Z")
    private val start = LogicalDate.parse("2026-06-01")
    private val today = LogicalDate.parse("2026-06-10")
    private val clock = FixedClock(now)

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private inner class Env(initial: LogicalDate? = null, entries: List<IntakeEntry> = emptyList()) {
        val intake = FakeIntakeRepository(entries)
        val dishes = FakeDishRepository()
        private var ids = 0
        val vm = IntakeViewModel(
            intake,
            FakeSettingsRepository(AppSettings(t0, start, null, 1.0, 0.75, 1.25), emptyList()),
            AddManualIntake(intake, clock, newId = { "n${ids++}" }),
            clock,
            flowOf(today),
            initial,
            SaveDish(dishes, clock, newId = { "d${ids++}" }),
            dishes,
            RepeatIntake(intake, clock, newId = { "r${ids++}" }),
        )
    }

    private val comp = MealComposition.fromEstimate(MealEstimate("Brot", listOf(EstimatedComponent("Brot", 100, 250.0))), null)

    private fun entry(id: String, date: String, kcal: Int, name: String = id) = IntakeEntry(
        id, t0, LogicalDate.parse(date), Instant.parse("2026-06-01T08:00:00Z"), name, kcal, IntakeSource.MANUAL, null, null, null,
    )


    private fun env(e: Env, block: suspend IntakeViewModel.() -> Unit) = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { e.vm.state.collect {} }
        e.vm.block()
    }

    @Test fun addCreatesEntryOnSelectedDayAndResetsForm() {
        val e = Env()
        env(e) {
            onNameChange("  Quesadilla ")
            onKcalChange("700")
            onAdd()
            val s = state.value
            assertEquals(today, s.date)
            assertEquals(1, s.entries.size)
            assertEquals("Quesadilla", s.entries[0].name)
            assertEquals(700, s.entries[0].kcal)
            assertEquals(today, s.entries[0].logicalDate)
            assertEquals("", s.name)
            assertEquals("", s.kcalText)
            assertEquals(1, s.focusNameTick)
        }
    }

    @Test fun invalidInputBlocksAdd() {
        val e = Env()
        env(e) {
            onNameChange("")
            onKcalChange("700,5")
            onAdd()
            assertEquals(emptyList(), state.value.entries)
            assertEquals(IntakeError.REQUIRED, state.value.errors[IntakeField.NAME])
            assertEquals(IntakeError.INVALID, state.value.errors[IntakeField.KCAL])
            assertEquals(0, state.value.focusNameTick)
            onKcalChange("5001")
            onNameChange("x")
            onAdd()
            assertEquals(emptyList(), state.value.entries)
            onKcalChange("0")
            onAdd()
            assertEquals(IntakeError.OUT_OF_RANGE, state.value.errors[IntakeField.KCAL])
        }
    }

    @Test fun pastDayGetsItsLogicalDateButCaptureTimestamp() {
        val e = Env()
        env(e) {
            onDateSelected(LogicalDate.parse("2026-06-08"))
            onNameChange("Apfel")
            onKcalChange("95")
            onAdd()
            val added = state.value.entries.single()
            assertEquals(LogicalDate.parse("2026-06-08"), added.logicalDate)
            assertEquals(now, added.timestamp)
            onDateSelected(today)
            assertEquals(emptyList(), state.value.entries)
        }
    }

    @Test fun dateBoundsStartAndToday() {
        val e = Env(initial = start)
        env(e) {
            assertEquals(start, state.value.date)
            assertFalse(state.value.canGoBack)
            assertTrue(state.value.canGoForward)
            onPreviousDay()
            assertEquals(start, state.value.date)
            onDateSelected(LogicalDate.parse("2026-05-20"))
            assertEquals(start, state.value.date)
            onDateSelected(today)
            assertTrue(state.value.canGoBack)
            assertFalse(state.value.canGoForward)
            assertTrue(state.value.isToday)
            onNextDay()
            assertEquals(today, state.value.date)
            onDateSelected(LogicalDate.parse("2026-06-20"))
            assertEquals(today, state.value.date)
            onPreviousDay()
            assertEquals(LogicalDate.parse("2026-06-09"), state.value.date)
        }
    }

    @Test fun sumOfDay() {
        val e = Env(entries = listOf(entry("a", "2026-06-10", 800), entry("b", "2026-06-10", 1100), entry("c", "2026-06-09", 500)))
        env(e) {
            assertEquals(1900, state.value.sumKcal)
            assertEquals(2, state.value.entries.size)
        }
    }

    @Test fun editKeepsIdTimestampAndDate() {
        val orig = entry("a", "2026-06-10", 800, "Pasta")
        val e = Env(entries = listOf(orig))
        env(e) {
            onEntryClick(orig)
            onEditNameChange("Nudeln")
            onEditKcalChange("900")
            onEditSave()
            val updated = state.value.entries.single()
            assertEquals(orig.copy(name = "Nudeln", kcal = 900, updatedAt = now), updated)
            assertNull(state.value.edit)
            assertEquals(900, state.value.sumKcal)
        }
    }

    @Test fun invalidEditStaysOpen() {
        val orig = entry("a", "2026-06-10", 800)
        val e = Env(entries = listOf(orig))
        env(e) {
            onEntryClick(orig)
            onEditKcalChange("-3")
            onEditSave()
            assertEquals(IntakeError.OUT_OF_RANGE, state.value.edit?.errors?.get(IntakeField.KCAL))
            assertEquals(orig, state.value.entries.single())
        }
    }

    @Test fun deleteAndUndoRestoreSameEntry() {
        val orig = entry("a", "2026-06-10", 800)
        val e = Env(entries = listOf(orig))
        env(e) {
            onEntryClick(orig)
            onEditDelete()
            assertEquals(emptyList(), state.value.entries)
            assertEquals(orig, state.value.deleted)
            onUndoDelete()
            assertEquals(listOf(orig), state.value.entries)
            assertNull(state.value.deleted)
        }
    }

    private fun photo(id: String, comp: MealComposition?) =
        entry(id, "2026-06-10", 500).copy(source = IntakeSource.PHOTO_AI, composition = comp)

    @Test fun `Klick auf Foto-Eintrag mit Komposition loest Ereignis aus und oeffnet keinen Dialog`() {
        val comp = MealComposition.fromEstimate(MealEstimate("Brot", listOf(EstimatedComponent("Brot", 100, 250.0))), null)
        val e = photo("p", comp)
        env(Env(entries = listOf(e))) {
            onEntryClick(e)
            assertNull(state.value.edit)
        }
        val vm = Env(entries = listOf(e)).vm
        vm.onEntryClick(e)
        assertEquals(e, runBlocking { vm.openPhotoEntry.first() })
    }

    @Test fun `Klick auf DISH-Eintrag mit Komposition loest Ereignis aus`() {
        val comp = MealComposition.fromEstimate(MealEstimate("Brot", listOf(EstimatedComponent("Brot", 100, 250.0))), null)
        val e = photo("d", comp).copy(source = IntakeSource.DISH)
        val vm = Env(entries = listOf(e)).vm
        vm.onEntryClick(e)
        assertNull(vm.state.value.edit)
        assertEquals(e, runBlocking { vm.openPhotoEntry.first() })
    }

    @Test fun `Klick auf Foto-Eintrag ohne Komposition und auf manuellen Eintrag oeffnet den Dialog`() {
        val old = photo("p", null)
        val manual = entry("m", "2026-06-10", 100)
        env(Env(entries = listOf(old, manual))) {
            onEntryClick(old)
            assertEquals("p", state.value.edit?.entry?.id)
            onEditDismiss()
            onEntryClick(manual)
            assertEquals("m", state.value.edit?.entry?.id)
        }
    }

    @Test fun `Zur Gerichteliste im Dialog legt Gericht an und meldet Dublette`() {
        val e = Env(entries = listOf(entry("a", "2026-06-10", 850, name = "Pizza Salami")))
        env(e) {
            onEntryClick(e.intake.observeDay(today).first().single())
            assertTrue(state.value.edit!!.canAddToDishes)
            onEditAddToDishes()
            assertEquals(DishAddResult.ADDED, state.value.edit?.dishResult)
            val dish = e.dishes.observeAll().first().single()
            assertEquals("Pizza Salami", dish.name)
            assertEquals(850, dish.kcal)
            onEditNameChange("Pizza Salami ")
            assertNull(state.value.edit?.dishResult)
            onEditAddToDishes()
            assertEquals(DishAddResult.DUPLICATE, state.value.edit?.dishResult)
            assertEquals(1, e.dishes.observeAll().first().size)
            assertNull(state.value.edit?.errors?.get(IntakeField.NAME))
        }
    }

    @Test fun `Zur Gerichteliste fehlt bei Eintraegen aus der Gerichteliste`() {
        val e = Env(entries = listOf(entry("a", "2026-06-10", 500).copy(source = IntakeSource.DISH)))
        env(e) {
            onEntryClick(e.intake.observeDay(today).first().single())
            assertFalse(state.value.edit!!.canAddToDishes)
            onEditAddToDishes()
            assertTrue(e.dishes.observeAll().first().isEmpty())
        }
    }

    @Test fun `Plus an Eintrag ohne Zutaten oeffnet den Dialog, Hinzufuegen legt neuen Eintrag an`() {
        val orig = entry("a", "2026-06-10", 800, "Pasta")
        val e = Env(entries = listOf(orig))
        env(e) {
            onRepeatClick(orig)
            assertEquals(RepeatState(orig, "Pasta", "800"), state.value.repeat)
            onRepeatNameChange(" Pasta extra ")
            onRepeatKcalChange("300")
            onRepeatConfirm()
            assertNull(state.value.repeat)
            val entries = state.value.entries
            assertEquals(2, entries.size)
            assertEquals(orig, entries.first { it.id == "a" })
            val copy = entries.first { it.id != "a" }
            assertEquals(orig.copy(id = copy.id, updatedAt = now, timestamp = now, name = "Pasta extra", kcal = 300), copy)
            assertEquals(1100, state.value.sumKcal)
        }
    }

    @Test fun `Nachschlag mit ungueltigen kcal bleibt offen und schreibt nichts`() {
        val orig = entry("a", "2026-06-10", 800)
        val e = Env(entries = listOf(orig))
        env(e) {
            onRepeatClick(orig)
            onRepeatKcalChange("0")
            onRepeatConfirm()
            assertEquals(IntakeError.OUT_OF_RANGE, state.value.repeat?.errors?.get(IntakeField.KCAL))
            assertEquals(listOf(orig), state.value.entries)
            onRepeatDismiss()
            assertNull(state.value.repeat)
        }
    }

    @Test fun `Plus an Eintrag mit Zutaten sendet Kopier-Ereignis ohne Dialog`() {
        val p = photo("p", comp)
        val vm = Env(entries = listOf(p)).vm
        vm.onRepeatClick(p)
        assertNull(vm.state.value.repeat)
        assertEquals(p, runBlocking { vm.openCopyEntry.first() })
    }

    @Test fun `Getraenke-Zeile hat kein Plus`() {
        val drink = entry("g", "2026-06-10", 200).copy(source = IntakeSource.DRINK, drinkTypeId = "t", liters = 0.5)
        assertFalse(drink.canRepeat)
        assertTrue(entry("a", "2026-06-10", 100).canRepeat)
        val vm = Env(entries = listOf(drink)).vm
        vm.onRepeatClick(drink)
        assertNull(vm.state.value.repeat)
    }

    @Test fun `Herkunftssymbol je Quelle und DISH ueber das Gericht`() {
        val dishes = mapOf("d1" to DishOrigin.PHOTO, "d2" to DishOrigin.BARCODE, "d3" to DishOrigin.MANUAL)
        fun icon(source: IntakeSource, dishId: String? = null) = entry("x", "2026-06-10", 1).copy(source = source, dishId = dishId).originIcon(dishes)
        assertEquals(OriginIconKind.CAMERA, icon(IntakeSource.PHOTO_AI))
        assertEquals(OriginIconKind.BARCODE, icon(IntakeSource.BARCODE))
        assertEquals(OriginIconKind.NOTE, icon(IntakeSource.MANUAL))
        assertEquals(OriginIconKind.DRINK, icon(IntakeSource.DRINK))
        assertEquals(OriginIconKind.CAMERA, icon(IntakeSource.DISH, "d1"))
        assertEquals(OriginIconKind.BARCODE, icon(IntakeSource.DISH, "d2"))
        assertEquals(OriginIconKind.NOTE, icon(IntakeSource.DISH, "d3"))
        assertEquals(OriginIconKind.NOTE, icon(IntakeSource.DISH, "gelöscht"))
    }

    @Test fun `Zustand liefert die Herkunft der Gerichte`() {
        val e = Env()
        e.dishes.setAll(listOf(Dish("d1", t0, "Pasta", 500, null, origin = DishOrigin.PHOTO)))
        env(e) { assertEquals(mapOf("d1" to DishOrigin.PHOTO), state.value.dishOrigins) }
    }

    @Test fun `Zur Gerichteliste im Dialog uebernimmt die Herkunft aus der Quelle`() {
        val cases = mapOf(
            IntakeSource.PHOTO_AI to DishOrigin.PHOTO,
            IntakeSource.BARCODE to DishOrigin.BARCODE,
            IntakeSource.MANUAL to DishOrigin.MANUAL,
        )
        for ((source, origin) in cases) {
            val e = Env(entries = listOf(entry("a", "2026-06-10", 400, "Essen").copy(source = source)))
            env(e) {
                onEntryClick(e.intake.observeDay(today).first().single())
                onEditAddToDishes()
                assertEquals(origin, e.dishes.observeAll().first().single().origin)
            }
        }
    }
}
