// Diese Testdatei prüft IntakeValidator (Tabelle aus Aufgabe 12) und AddManualIntake mit FakeIntakeRepository und FixedClock:
// Trimmen, Grenzen 1..5000, Namenslänge, logischer Tag explizit und Erfassungszeitstempel getrennt, Quelle MANUAL.
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.fake.FakeIntakeRepository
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

class IntakeTest {
    private fun kcalError(text: String) = IntakeValidator.validate("Apfel", text).errors[IntakeField.KCAL]

    @Test fun validEntry() {
        val v = IntakeValidator.validate("Quesadilla", "700")
        assertEquals(IntakeInput("Quesadilla", 700), v.input)
        assertEquals(emptyMap(), v.errors)
    }

    @Test fun nameIsTrimmed() = assertEquals("Apfel", IntakeValidator.validate("  Apfel  ", "95").input?.name)

    @Test fun emptyName() {
        assertEquals(IntakeError.REQUIRED, IntakeValidator.validate("", "10").errors[IntakeField.NAME])
        assertEquals(IntakeError.REQUIRED, IntakeValidator.validate("   ", "10").errors[IntakeField.NAME])
        assertNull(IntakeValidator.validate("   ", "10").input)
    }

    @Test fun nameLength() {
        assertNull(IntakeValidator.validate("a".repeat(60), "10").errors[IntakeField.NAME])
        assertEquals(IntakeError.TOO_LONG, IntakeValidator.validate("a".repeat(61), "10").errors[IntakeField.NAME])
    }

    @Test fun kcalTable() {
        assertEquals(IntakeError.OUT_OF_RANGE, kcalError("0"))
        assertEquals(IntakeError.OUT_OF_RANGE, kcalError("-5"))
        assertNull(kcalError("5000"))
        assertNull(kcalError("1"))
        assertEquals(IntakeError.OUT_OF_RANGE, kcalError("5001"))
        assertEquals(IntakeError.INVALID, kcalError("700,5"))
        assertEquals(IntakeError.INVALID, kcalError("700.5"))
        assertEquals(IntakeError.INVALID, kcalError("abc"))
        assertEquals(IntakeError.INVALID, kcalError("99999999999"))
        assertEquals(IntakeError.REQUIRED, kcalError(" "))
    }

    @Test fun errorsPerField() {
        assertEquals(setOf(IntakeField.NAME, IntakeField.KCAL), IntakeValidator.validate("", "x").errors.keys)
    }

    private val repo = FakeIntakeRepository()
    private var ids = 0
    private fun useCase(at: String) = AddManualIntake(repo, FixedClock(Instant.parse(at)), newId = { "id${ids++}" })

    @Test fun lateNightBelongsToChosenDay() = runTest {
        val at = Instant.parse("2026-06-10T17:00:00Z")
        val day = LogicalDate.parse("2026-06-08")
        val e = useCase("2026-06-10T17:00:00Z")(day, "  Apfel ", 95)
        assertEquals(day, e.logicalDate)
        assertEquals(at, e.timestamp)
        assertEquals(at, e.updatedAt)
        assertEquals(IntakeSource.MANUAL, e.source)
        assertEquals("Apfel", e.name)
        assertEquals("id0", e.id)
        assertEquals(listOf(e), repo.observeDay(day).first())
    }

    @Test fun sourceParameterIsStored() = runTest {
        val day = LogicalDate.parse("2026-06-08")
        val e = useCase("2026-06-10T17:00:00Z")(day, "Pasta", 667, IntakeSource.PHOTO_AI)
        assertEquals(IntakeSource.PHOTO_AI, e.source)
        assertEquals(667, e.kcal)
    }

    @Test fun invalidInputThrowsAndWritesNothing() = runTest {
        val day = LogicalDate.parse("2026-06-08")
        assertFailsWith<IllegalArgumentException> { useCase("2026-06-10T17:00:00Z")(day, "", 100) }
        assertFailsWith<IllegalArgumentException> { useCase("2026-06-10T17:00:00Z")(day, "x", 5001) }
        assertEquals(emptyList(), repo.observeDay(day).first())
    }
}
