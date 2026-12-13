// Diese Datei ist der Use Case „Schritte aus Health Connect übernehmen“ (D-96): Sie liest Einstellungen, Typen und Schritte und schreibt die geplanten Einträge.
// Aufgerufen wird sie von :app (App-Resume, nach Berechtigung und nach Änderung des Sockels); die Planung macht StepsSyncPlan.
// Läuft nur bei verfügbarer, berechtigter Quelle, gestartetem Bilanzzeitraum und vorhandenem Gehen-Typ.
package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.seed.ActivityTypeSeeds
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import kotlinx.coroutines.flow.first
import java.util.UUID

/** Ergebnis von [SyncSteps]. */
enum class SyncStepsResult { SYNCED, NOT_AVAILABLE, NO_PERMISSION, NO_START_DATE, NO_WALKING_TYPE }

/** Der Aktivitätstyp für Schritte: `hcExerciseType == WALKING`, sonst (ältere Datenbank) der Start-Typ „Gehen“ über seine feste Id. */
fun List<ActivityType>.stepsWalkingType(): ActivityType? =
    firstOrNull { it.hcExerciseType == StepsLimits.HC_WALKING_TYPE } ?: firstOrNull { it.id == ActivityTypeSeeds.WALKING.id }

class SyncSteps(
    private val source: StepsSource,
    private val settingsRepo: SettingsRepository,
    private val typeRepo: ActivityTypeRepository,
    private val activityRepo: ActivityRepository,
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    /** Bereich: `max(startDate, today − 29)..today`. Ohne Quelle, Berechtigung, Startdatum oder Gehen-Typ wird nichts gelesen. */
    suspend operator fun invoke(): SyncStepsResult {
        if (source.availability() != StepsAvailability.AVAILABLE) return SyncStepsResult.NOT_AVAILABLE
        if (!source.hasPermission()) return SyncStepsResult.NO_PERMISSION
        val settings = settingsRepo.observe().first()
        val startDate = settings.startDate ?: return SyncStepsResult.NO_START_DATE
        val walking = typeRepo.observeAll().first().stepsWalkingType() ?: return SyncStepsResult.NO_WALKING_TYPE
        val today = LogicalDay.of(clock.now(), zoneProvider.zone())
        val from = maxOf(startDate, today.minusDays(StepsLimits.SYNC_WINDOW_DAYS - 1L))
        if (from > today) return SyncStepsResult.SYNCED
        val dates = generateSequence(from) { it.plusDays(1) }.takeWhile { it <= today }.toList()
        val daily = source.dailySteps(dates)
        val existing = activityRepo.observeRange(from, today).first()
        StepsSyncPlan.plan(daily, existing, walking.id, settings.stepBaseline, today, clock, newId)
            .forEach { activityRepo.upsert(it.entry) }
        return SyncStepsResult.SYNCED
    }
}
