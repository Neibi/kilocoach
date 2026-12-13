// Diese Testdatei prüft DishValidator (Fehler, Eindeutigkeit ohne Groß-/Kleinschreibung), AddDishToDay mit Fakes und FixedClock.
// Abgedeckt sind die Tabelle aus Aufgabe 13: Hinzufügen für einen gewählten Tag, Kopie statt Referenz, Löschen lässt Einträge stehen.
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.fake.FakeDishRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.meal.KcalSource
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class DishTest {
    private val t0 = Instant.parse("2026-06-01T00:00:00Z")
    private fun dish(id: String, name: String, kcal: Int = 100, used: String? = null) =
        Dish(id, t0, name, kcal, used?.let { Instant.parse(it) })

    private val a = dish("A", "A", used = "2026-06-10T10:00:00Z")
    private val b = dish("B", "birne")
    private val c = dish("C", "C", used = "2026-06-10T12:00:00Z")
    private val d = dish("D", "Apfel")

    @Test fun addSetsLastUsed() = runTest {
        val now = Instant.parse("2026-06-10T14:00:00Z")
        val dishes = FakeDishRepository(listOf(a, b, c, d))
        AddDishToDay(dishes, FakeIntakeRepository(), FixedClock(now)) ("B", LogicalDate.parse("2026-06-10"))
        assertEquals(now, dishes.observeAll().first().first { it.id == "B" }.lastUsedAt)
    }

    @Test fun addCreatesCopyForChosenDay() = runTest {
        val now = Instant.parse("2026-06-10T19:00:00Z")
        val intake = FakeIntakeRepository()
        val dishes = FakeDishRepository(listOf(dish("B", "Birne", 90)))
        val entry = AddDishToDay(dishes, intake, FixedClock(now), newId = { "e1" })("B", LogicalDate.parse("2026-06-08"))
        assertEquals(listOf(entry), intake.observeDay(LogicalDate.parse("2026-06-08")).first())
        assertEquals(LogicalDate.parse("2026-06-08"), entry.logicalDate)
        assertEquals(IntakeSource.DISH, entry.source)
        assertEquals("B", entry.dishId)
        assertEquals("Birne", entry.name)
        assertEquals(90, entry.kcal)
        assertEquals(now, entry.timestamp)
        val saved = dishes.observeAll().first().single()
        assertEquals(now, saved.lastUsedAt)
        assertEquals(now, saved.updatedAt)
    }

    @Test fun addCopiesCompositionAndLaterChangesDoNotAffectEntry() = runTest {
        val comp = MealComposition.empty("Pasta").addComponent("Nudeln", 200, 150.0, KcalSource.USER)
        val dishes = FakeDishRepository(listOf(dish("B", "Pasta", 300).copy(composition = comp)))
        val intake = FakeIntakeRepository()
        val entry = AddDishToDay(dishes, intake, FixedClock(t0), newId = { "e1" })("B", LogicalDate.parse("2026-06-08"))
        assertEquals(comp, entry.composition)
        assertEquals(IntakeSource.DISH, entry.source)
        dishes.upsert(dishes.observeAll().first().single().copy(kcal = 999, composition = comp.addComponent("Käse", 50, 400.0, KcalSource.USER)))
        val stored = intake.observeDay(LogicalDate.parse("2026-06-08")).first().single()
        assertEquals(300, stored.kcal)
        assertEquals(comp, stored.composition)
    }

    @Test fun addDishWithoutCompositionGivesNull() = runTest {
        val entry = AddDishToDay(FakeDishRepository(listOf(dish("B", "Birne"))), FakeIntakeRepository(), FixedClock(t0))("B", LogicalDate.parse("2026-06-08"))
        assertNull(entry.composition)
    }

    @Test fun unknownDishFails() = runTest {
        val add = AddDishToDay(FakeDishRepository(), FakeIntakeRepository(), FixedClock(t0))
        assertFailsWith<IllegalArgumentException> { add("x", LogicalDate.parse("2026-06-10")) }
    }

    @Test fun changeAndDeleteKeepExistingEntries() = runTest {
        val intake = FakeIntakeRepository()
        val dishes = FakeDishRepository(listOf(dish("P", "Pizza", 700)))
        val day = LogicalDate.parse("2026-06-10")
        val old = AddDishToDay(dishes, intake, FixedClock(t0), newId = { "old" })("P", day)
        dishes.upsert(dishes.observeAll().first().single().copy(kcal = 800))
        val new = AddDishToDay(dishes, intake, FixedClock(t0), newId = { "new" })("P", day)
        assertEquals(700, old.kcal)
        assertEquals(listOf(700, 800), intake.observeDay(day).first().sortedBy { it.id == "new" }.map { it.kcal })
        assertEquals(800, new.kcal)
        dishes.delete("P")
        assertEquals(2, intake.observeDay(day).first().size)
    }

    @Test fun duplicateNameIgnoresCase() {
        val existing = listOf(dish("1", "Pizza"))
        assertEquals(IntakeError.DUPLICATE, DishValidator.validate("PIZZA", "700", existing).errors[IntakeField.NAME])
        assertEquals(IntakeError.DUPLICATE, DishValidator.validate(" pizza ", "700", existing).errors[IntakeField.NAME])
        assertNull(DishValidator.validate("PIZZA", "700", existing).input)
    }

    @Test fun editMayKeepOwnName() {
        val existing = listOf(dish("1", "Pizza"), dish("2", "Salat"))
        assertEquals(DishValidator.validate("pizza", "800", existing, ownId = "1").input, IntakeInput("pizza", 800))
        assertEquals(IntakeError.DUPLICATE, DishValidator.validate("Salat", "800", existing, ownId = "1").errors[IntakeField.NAME])
    }

    @Test fun basicErrors() {
        assertEquals(IntakeError.REQUIRED, DishValidator.validate("", "10", emptyList()).errors[IntakeField.NAME])
        assertEquals(IntakeError.OUT_OF_RANGE, DishValidator.validate("X", "0", emptyList()).errors[IntakeField.KCAL])
        assertEquals(IntakeError.OUT_OF_RANGE, DishValidator.validate("X", "5001", emptyList()).errors[IntakeField.KCAL])
        assertEquals(IntakeInput("X", 5000), DishValidator.validate("X", "5000", emptyList()).input)
    }
}
