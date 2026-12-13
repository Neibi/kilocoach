// Diese Testdatei prüft Getränke (Aufgabe 17, D-78): DrinkKcal-Rundung, erlaubte Schnellmengen und Addieren (Deckel 10 l), DrinkTypeValidator, SaveDrinks (ein Eintrag je Typ und Tag,
// Upsert mit gleicher id, Löschen bei 0, kcal zum Speicherzeitpunkt, Klickzähler D-101), die kcal/l-Grenzen und SeedDrinkTypes (zweiter Aufruf ändert nichts).
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.fake.FakeDrinkTypeRepository
import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.seed.DrinkTypeSeeds
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DrinksTest {
    private val day = LogicalDate.parse("2026-06-08")
    private val cola = DrinkTypeSeeds.COLA.id
    private val beer = DrinkTypeSeeds.BEER.id

    @Test fun kcalRounding() {
        assertEquals(210, DrinkKcal.of(0.5, 420))
        assertEquals(142, DrinkKcal.of(0.33, 430))
        assertEquals(90, DrinkKcal.of(0.2, 450))
        assertEquals(600, DrinkKcal.of(1.5, 400))
        assertEquals(0, DrinkKcal.of(0.0, 420))
    }

    @Test fun allowedAmountsAndValidation() {
        assertEquals(listOf(20, 100, 200, 330, 400, 500, 700, 750, 1000), DrinkAmounts.ALLOWED_ML)
        assertTrue(DrinkAmounts.isValid(listOf(20)))
        assertEquals(listOf(20, 330), DrinkAmounts.sanitize(listOf(330, 20)))
        assertTrue(DrinkAmounts.isValid(listOf(330)))
        assertTrue(DrinkAmounts.isValid(DrinkAmounts.DEFAULT_ML))
        assertFalse(DrinkAmounts.isValid(emptyList()))
        assertFalse(DrinkAmounts.isValid(listOf(250)))
        assertFalse(DrinkAmounts.isValid(listOf(330, 330)))
        assertEquals(listOf(330, 500), DrinkAmounts.sanitize(listOf(500, 999, 330)))
        assertEquals(DrinkAmounts.DEFAULT_ML, DrinkAmounts.sanitize(listOf(999)))
        assertEquals(DrinkAmounts.DEFAULT_ML, DrinkAmounts.sanitize(emptyList()))
        assertEquals("0,33", DrinkAmounts.formatMl(330))
        assertEquals("1", DrinkAmounts.formatMl(1000))
        assertEquals("0,1", DrinkAmounts.formatMl(100))
        assertEquals("0,02", DrinkAmounts.formatMl(20))
        assertEquals("1,25", DrinkAmounts.formatLiters(1.25))
    }

    @Test fun addingAmountsAvoidsFloatDriftAndCapsAtTenLiters() {
        assertEquals(0.33, DrinkAmounts.addLiters(0.0, 330))
        assertEquals(0.53, DrinkAmounts.addLiters(0.2, 330))
        assertEquals(0.99, DrinkAmounts.addLiters(DrinkAmounts.addLiters(0.33, 330), 330))
        assertEquals(10.0, DrinkAmounts.addLiters(9.9, 330))
        assertEquals(10.0, DrinkAmounts.addLiters(10.0, 100))
    }

    @Test fun drinkTypeValidation() {
        val existing = listOf(DrinkTypeSeeds.COLA)
        val badKcal = DrinkTypeValidator.validate(" Wasser ", "0", setOf(500, 200), existing)
        assertEquals(IntakeError.OUT_OF_RANGE, badKcal.kcalError)
        val good = DrinkTypeValidator.validate(" Spezi ", "400", setOf(500, 200), existing).input
        assertEquals(DrinkTypeInput("Spezi", 400, listOf(200, 500)), good)
        assertEquals(IntakeError.DUPLICATE, DrinkTypeValidator.validate("cola", "400", setOf(500), existing).nameError)
        assertNotNull(DrinkTypeValidator.validate("cola", "400", setOf(500), existing, ownId = DrinkTypeSeeds.COLA.id).input)
        assertEquals(IntakeError.REQUIRED, DrinkTypeValidator.validate(" ", "400", setOf(500), existing).nameError)
        assertEquals(IntakeError.TOO_LONG, DrinkTypeValidator.validate("x".repeat(61), "400", setOf(500), existing).nameError)
        assertNotNull(DrinkTypeValidator.validate("x".repeat(60), "400", setOf(500), existing).input)
        assertEquals(IntakeError.REQUIRED, DrinkTypeValidator.validate("A", "", setOf(500), existing).kcalError)
        assertEquals(IntakeError.INVALID, DrinkTypeValidator.validate("A", "4,5", setOf(500), existing).kcalError)
        assertEquals(IntakeError.OUT_OF_RANGE, DrinkTypeValidator.validate("A", "9001", setOf(500), existing).kcalError)
        assertNotNull(DrinkTypeValidator.validate("A", "9000", setOf(500), existing).input)
        assertTrue(DrinkTypeValidator.validate("A", "400", emptySet(), existing).amountsInvalid)
        assertTrue(DrinkTypeValidator.validate("A", "400", setOf(250), existing).amountsInvalid)
        assertNull(DrinkTypeValidator.validate("A", "400", emptySet(), existing).input)
    }

    @Test fun kcalPerLiterLimits() {
        assertEquals(400, DrinkKcal.parseKcalPerLiter(" 400 "))
        assertEquals(1, DrinkKcal.parseKcalPerLiter("1"))
        assertEquals(9000, DrinkKcal.parseKcalPerLiter("9000"))
        assertNull(DrinkKcal.parseKcalPerLiter("0"))
        assertNull(DrinkKcal.parseKcalPerLiter("9001"))
        assertNull(DrinkKcal.parseKcalPerLiter("4,5"))
        assertNull(DrinkKcal.parseKcalPerLiter(""))
    }

    private class Env {
        val intake = FakeIntakeRepository()
        val types = FakeDrinkTypeRepository(DrinkTypeSeeds.ALL)
        var now = Instant.parse("2026-06-08T10:00:00Z")
        private var ids = 0
        val save get() = SaveDrinks(intake, types, FixedClock(now), newId = { "e${ids++}" })
    }

    @Test fun saveCreatesUpdatesAndDeletes() = runTest {
        val env = Env()
        val day = day
        assertEquals(352, env.save(day, mapOf(cola to 0.5, beer to 0.33)))
        val first = env.intake.observeDay(day).first()
        assertEquals(setOf(210, 142), first.map { it.kcal }.toSet())
        assertEquals(setOf(IntakeSource.DRINK), first.map { it.source }.toSet())
        val colaId = first.single { it.drinkTypeId == cola }.id

        env.now = Instant.parse("2026-06-08T12:00:00Z")
        assertEquals(126, env.save(day, mapOf(cola to 0.3, beer to null)))
        val second = env.intake.observeDay(day).first()
        assertEquals(1, second.size)
        assertEquals(colaId, second.single().id)
        assertEquals(126, second.single().kcal)
        assertEquals(0.3, second.single().liters)
        assertEquals(env.now, second.single().updatedAt)
        assertEquals("Cola", second.single().name)

        assertEquals(0, env.save(day, mapOf(cola to 0.0)))
        assertEquals(0, env.intake.observeDay(day).first().size)
    }

    @Test fun rateChangeDoesNotTouchExistingEntries() = runTest {
        val env = Env()
        env.save(day, mapOf(cola to 0.5))
        env.types.upsert(DrinkTypeSeeds.COLA.copy(kcalPerLiter = 400))
        assertEquals(210, env.intake.observeDay(day).first().single().kcal)
        // Erneutes Speichern nutzt den neuen Satz.
        assertEquals(200, env.save(day, mapOf(cola to 0.5)))
    }

    @Test fun deletedTypeKeepsEntryAndCanOnlyBeReset() = runTest {
        val env = Env()
        env.save(day, mapOf(cola to 0.5))
        env.types.delete(cola)
        val entry = env.intake.observeDay(day).first().single()
        assertEquals(210, entry.kcal)
        assertEquals("Cola", entry.name)
        env.save(day, mapOf(cola to 1.0)) // gelöschter Typ: nichts passiert
        assertEquals(entry, env.intake.observeDay(day).first().single())
        assertEquals(0, env.save(day, mapOf(cola to 0.0)))
        assertEquals(0, env.intake.observeDay(day).first().size)
    }

    @Test fun amountTapsAccumulateAndRoundPerEntry() = runTest {
        val env = Env()
        var liters = 0.0
        repeat(3) {
            liters = DrinkAmounts.addLiters(liters, 330)
            env.save(day, mapOf(beer to liters))
        }
        val e = env.intake.observeDay(day).first().single()
        assertEquals(0.99, e.liters)
        assertEquals(DrinkKcal.of(0.99, 430), e.kcal) // 425,7 -> 426
        assertEquals(426, e.kcal)
        // Zurücksetzen entfernt den Eintrag, Rückgängig = alte Menge erneut speichern.
        env.save(day, mapOf(beer to 0.0))
        assertEquals(0, env.intake.observeDay(day).first().size)
        env.save(day, mapOf(beer to 0.99))
        assertEquals(426, env.intake.observeDay(day).first().single().kcal)
    }

    @Test fun otherEntriesAndOtherDaysUntouched() = runTest {
        val env = Env()
        env.save(day, mapOf(cola to 0.5))
        env.save(day.plusDays(1), mapOf(cola to 1.0))
        env.save(day, mapOf(beer to 0.33))
        assertEquals(2, env.intake.observeDay(day).first().size)
        assertEquals(420, env.intake.observeDay(day.plusDays(1)).first().single().kcal)
    }

    @Test fun seedOnlyWhenEmpty() = runTest {
        val repo = FakeDrinkTypeRepository()
        val seed = SeedDrinkTypes(repo)
        seed()
        assertEquals(DrinkTypeSeeds.ALL.toSet(), repo.observeAll().first().toSet())
        repo.upsert(DrinkTypeSeeds.COLA.copy(kcalPerLiter = 400))
        seed()
        assertEquals(3, repo.observeAll().first().size)
        assertEquals(400, repo.observeAll().first().single { it.id == DrinkTypeSeeds.COLA.id }.kcalPerLiter)
        assertEquals(listOf(420, 450, 430), DrinkTypeSeeds.ALL.map { it.kcalPerLiter })
        assertEquals(listOf("Cola", "Saft", "Bier"), DrinkTypeSeeds.ALL.map { it.name })
        assertEquals(listOf(listOf(330, 500, 1000), listOf(200, 330), listOf(330, 500)), DrinkTypeSeeds.ALL.map { it.amountsMl })
        assertTrue(DrinkTypeSeeds.ALL.all { DrinkAmounts.isValid(it.amountsMl) })
    }

    @Test fun tapCountsAreSavedKeptAndDeleted() = runTest {
        val env = Env()
        assertEquals(210, env.save(day, mapOf(cola to 0.5), mapOf(cola to mapOf(500 to 1))))
        assertEquals(mapOf(500 to 1), env.intake.observeDay(day).first().single().drinkTaps)
        assertEquals(420, env.save(day, mapOf(cola to 1.0), mapOf(cola to mapOf(500 to 2, 330 to 0))))
        assertEquals(mapOf(500 to 2), env.intake.observeDay(day).first().single().drinkTaps)
        // Ohne tapsByType bleiben die Zähler; ein anderer Typ in tapsByType berührt Cola nicht.
        env.save(day, mapOf(cola to 0.5))
        assertEquals(mapOf(500 to 2), env.intake.observeDay(day).first().single().drinkTaps)
        env.save(day, mapOf(cola to 0.5, beer to 0.33), mapOf(beer to mapOf(330 to 1)))
        val byType = env.intake.observeDay(day).first().associateBy { it.drinkTypeId }
        assertEquals(mapOf(500 to 2), byType.getValue(cola).drinkTaps)
        assertEquals(mapOf(330 to 1), byType.getValue(beer).drinkTaps)
        // Liter 0 löscht Eintrag samt Zähler, neuer Eintrag startet leer.
        env.save(day, mapOf(cola to 0.0))
        assertEquals(setOf(beer), env.intake.observeDay(day).first().map { it.drinkTypeId }.toSet())
        env.save(day, mapOf(cola to 0.2))
        assertEquals(emptyMap(), env.intake.observeDay(day).first().single { it.drinkTypeId == cola }.drinkTaps)
    }
}
