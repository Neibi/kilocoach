// Diese Testdatei prüft RepeatIntake (Nachschlag, D-113, Aufgabe 43) mit FakeIntakeRepository und FixedClock.
// Getestet werden neue Id und Zeit, die erhaltenen Felder, geänderter Name/kcal/Komposition und die Ablehnung ungültiger Eingaben.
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
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class RepeatIntakeTest {
    private val day = LogicalDate.parse("2026-06-08")
    private val repo = FakeIntakeRepository()
    private val first = Instant.parse("2026-06-08T10:00:00Z")
    private val later = Instant.parse("2026-06-09T01:30:00Z")
    private val comp = MealComposition.fromEstimate(MealEstimate("Pasta", listOf(EstimatedComponent("Spaghetti", 250, 150.0))))
    private val fallback = MealComposition.fromEstimate(MealEstimate("Etwas", emptyList(), fallbackKcal = 400))
    private var ids = 0
    private val repeat = RepeatIntake(repo, FixedClock(later), newId = { "n${ids++}" })

    private suspend fun original(source: IntakeSource = IntakeSource.DISH, composition: MealComposition? = null) =
        AddManualIntake(repo, FixedClock(first), newId = { "o" })(day, "Pasta", 375, source, composition)
            .copy(dishId = "d1")
            .also { repo.upsert(it) }

    @Test fun copiesWithNewIdAndTimeAndKeepsSourceDishAndDay() = runTest {
        val o = original()
        val copy = repeat(o)!!
        assertEquals(o.copy(id = "n0", updatedAt = later, timestamp = later), copy)
        assertEquals(setOf("o", "n0"), repo.observeDay(day).first().map { it.id }.toSet())
        assertEquals(o, repo.observeDay(day).first().first { it.id == "o" })
    }

    @Test fun repeatedCopiesGetDistinctIds() = runTest {
        val o = original()
        assertNotEquals(repeat(o)!!.id, repeat(o)!!.id)
    }

    @Test fun changedNameAndKcalAreTrimmedAndApplied() = runTest {
        val copy = repeat(original(), " Nudeln ", 300)!!
        assertEquals("Nudeln", copy.name)
        assertEquals(300, copy.kcal)
    }

    @Test fun compositionIsCopiedOrReplacedOnlyWhenEditable() = runTest {
        val o = original(IntakeSource.PHOTO_AI, comp)
        assertEquals(comp, repeat(o)!!.composition)
        val edited = comp.setComponentGrams("c0", 200).composition
        assertEquals(edited, repeat(o, composition = edited)!!.composition)
        assertNull(repeat(o, composition = fallback)!!.composition)
        assertNull(repeat(o, composition = null)!!.composition)
    }

    @Test fun invalidInputWritesNothing() = runTest {
        val o = original()
        assertNull(repeat(o, "Pasta", 0))
        assertNull(repeat(o, "Pasta", 5001))
        assertNull(repeat(o, " ", 100))
        assertEquals(listOf(o), repo.observeDay(day).first())
    }
}
