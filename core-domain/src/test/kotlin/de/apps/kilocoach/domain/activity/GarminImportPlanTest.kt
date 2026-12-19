package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.seed.ActivityTypeSeeds
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GarminImportPlanTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val today = LogicalDate(LocalDate.of(2026, 12, 19))
    private val now = Instant.parse("2026-12-19T12:00:00Z")
    private val start = today.minusDays(4)
    private fun training(steps: Int?) = GarminImportPlan.training(
        GarminTraining("session-1:$today", today, 57, "Laufband", 4.0, 30, 2.0, 150.0, steps), null, now)
    private val walking = ActivityTypeSeeds.WALKING
    private val daySteps = ActivityEntry("steps", now, today, walking.id, 60, null,
        ActivitySource.HEALTH_CONNECT, null, StepsSyncPlan.externalId(today), false, 9000)

    @Test fun trainingUsesActiveCaloriesAndSubtractsOverlap() {
        val workout = training(2000)
        val day = listOf(daySteps, workout)
        assertEquals(150.0, ActivityEnergy.netKcal(workout, null, 1800.0, day), 0.001)
        val expected = ActivityEnergy.netKcal(walking, (60 - StepsSyncPlan.minutes(2000, 0)).coerceAtLeast(0), 1800.0)
        assertEquals(expected, ActivityEnergy.netKcal(daySteps, walking, 1800.0, day), 0.001)
    }

    @Test fun unknownOverlapDoesNotDoubleCountAndExclusionRestoresSteps() {
        val workout = training(null)
        assertEquals(0.0, ActivityEnergy.netKcal(daySteps, walking, 1800.0, listOf(daySteps, workout)), 0.001)
        assertEquals(ActivityEnergy.netKcal(daySteps, walking, 1800.0),
            ActivityEnergy.netKcal(daySteps, walking, 1800.0, listOf(daySteps, workout.copy(excluded = true))), 0.001)
    }

    @Test fun weightsAreIdempotentAndDoNotDuplicateManualValue() {
        val record = GarminWeight("weight-1", now.minusSeconds(60), 95.34)
        val imported = GarminImportPlan.newWeights(listOf(record), emptyList(), start, today, zone, now)
        assertEquals(1, imported.size)
        assertEquals(95.3, imported.single().kg, 0.001)
        assertTrue(GarminImportPlan.isWeight(imported.single().id))
        assertTrue(GarminImportPlan.newWeights(listOf(record), imported, start, today, zone, now).isEmpty())
        val manual = WeightMeasurement("manual", now, today, now, 95.3)
        assertTrue(GarminImportPlan.newWeights(listOf(record), listOf(manual), start, today, zone, now).isEmpty())
    }

    @Test fun trainingIdentityAndExclusionSurviveSync() {
        val first = training(1000).copy(excluded = true)
        val updated = GarminImportPlan.training(GarminTraining("session-1:$today", today, 57, "Laufband", 4.0, 31, 2.0, 160.0, 1200), first, now)
        assertEquals(first.id, updated.id)
        assertTrue(updated.excluded)
        assertEquals(160.0, updated.garminActiveKcal!!, 0.001)
    }
}
