// Diese Testdatei prüft AddManualIntake mit Komposition und UpdatePhotoIntake (Aufgabe 26c, D-90, AK 3) mit FakeIntakeRepository und FixedClock.
// Getestet werden die Speicherregel (nur PHOTO_AI und editable), die erhaltenen Felder und die Ablehnung ungültiger kcal.
package de.apps.kilocoach.domain.intake

import de.apps.kilocoach.domain.fake.FakeIntakeRepository
import de.apps.kilocoach.domain.meal.EstimatedComponent
import de.apps.kilocoach.domain.meal.MealComposition
import de.apps.kilocoach.domain.meal.MealEstimate
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UpdatePhotoIntakeTest {
    private val day = LogicalDate.parse("2026-06-08")
    private val repo = FakeIntakeRepository()
    private val add = AddManualIntake(repo, FixedClock(Instant.parse("2026-06-08T10:00:00Z")), newId = { "id0" })
    private val comp = MealComposition.fromEstimate(MealEstimate("Pasta", listOf(EstimatedComponent("Spaghetti", 250, 150.0))))
    private val fallback = MealComposition.fromEstimate(MealEstimate("Etwas", emptyList(), fallbackKcal = 400))

    @Test fun addStoresCompositionOnlyForEditablePhoto() = runTest {
        assertEquals(comp, add(day, "Pasta", 375, IntakeSource.PHOTO_AI, comp).composition)
        assertNull(add(day, "Pasta", 375, IntakeSource.PHOTO_AI, fallback).composition)
        assertEquals(comp, add(day, "Pasta", 375, IntakeSource.MANUAL, comp).composition)
        assertNull(add(day, "Getränk", 375, IntakeSource.DRINK, comp).composition)
        assertNull(add(day, "Pasta", 375, IntakeSource.PHOTO_AI).composition)
    }

    @Test fun updateKeepsIdentityAndChangesContent() = runTest {
        val entry = add(day, "Pasta", 375, IntakeSource.PHOTO_AI, comp)
        val edited = comp.setComponentGrams("c0", 200).composition
        val later = Instant.parse("2026-06-09T08:00:00Z")
        val updated = UpdatePhotoIntake(repo, FixedClock(later))(entry, " Nudeln ", 300, edited)!!
        assertEquals(entry.copy(updatedAt = later, name = "Nudeln", kcal = 300, composition = edited), updated)
        assertEquals(listOf(updated), repo.observeDay(day).first())
    }

    @Test fun invalidKcalIsRejectedWithoutWriting() = runTest {
        val entry = add(day, "Pasta", 375, IntakeSource.PHOTO_AI, comp)
        val useCase = UpdatePhotoIntake(repo, FixedClock(Instant.parse("2026-06-09T08:00:00Z")))
        assertNull(useCase(entry, "Pasta", 0, comp))
        assertNull(useCase(entry, "Pasta", 5001, comp))
        assertNull(useCase(entry, " ", 100, comp))
        assertEquals(listOf(entry), repo.observeDay(day).first())
    }

    @Test fun dishAndManualEntryKeepCompositionButDrinkDoesNot() = runTest {
        val useCase = UpdatePhotoIntake(repo, FixedClock(Instant.parse("2026-06-09T08:00:00Z")))
        val dishEntry = add(day, "Pasta", 375, IntakeSource.MANUAL).copy(source = IntakeSource.DISH)
        assertEquals(comp, useCase(dishEntry, "Pasta", 375, comp)!!.composition)
        val manual = add(day, "Pasta", 375, IntakeSource.MANUAL)
        assertEquals(comp, useCase(manual, "Pasta", 375, comp)!!.composition)
        val drink = manual.copy(source = IntakeSource.DRINK)
        assertNull(useCase(drink, "Pasta", 375, comp)!!.composition)
    }
}
