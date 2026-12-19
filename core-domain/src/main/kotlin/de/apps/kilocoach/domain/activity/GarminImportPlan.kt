package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.weight.WeightMeasurement
import de.apps.kilocoach.domain.weight.WeightValidator
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

data class GarminWeight(val externalId: String, val timestamp: Instant, val kg: Double)
data class GarminTraining(
    val externalId: String,
    val date: LogicalDate,
    val code: Int,
    val name: String,
    val met: Double?,
    val minutes: Int,
    val distanceKm: Double?,
    val activeKcal: Double?,
    val steps: Int?,
)

object GarminImportPlan {
    const val ORIGIN = "com.garmin.android.apps.connectmobile"
    private const val WEIGHT_PREFIX = "garmin-weight-"
    private const val TRAINING_PREFIX = "garmin-training-"
    private const val TYPE_PREFIX = "garmin-type-"
    private fun stable(value: String) = UUID.nameUUIDFromBytes(value.toByteArray()).toString()
    fun isWeight(id: String) = id.startsWith(WEIGHT_PREFIX)
    fun isTraining(entry: ActivityEntry) = entry.source == ActivitySource.HEALTH_CONNECT &&
        entry.sourceApp == ORIGIN && entry.externalId?.startsWith(TRAINING_PREFIX) == true
    fun isType(id: String) = id.startsWith(TYPE_PREFIX)

    fun newWeights(records: List<GarminWeight>, existing: List<WeightMeasurement>, start: LogicalDate,
        today: LogicalDate, zone: ZoneId, now: Instant): List<WeightMeasurement> {
        val known = existing.toMutableList()
        val result = mutableListOf<WeightMeasurement>()
        for (r in records.sortedBy { it.timestamp }) {
            val date = LogicalDay.of(r.timestamp, zone)
            if (r.timestamp > now || WeightValidator.dateError(date, start, today) != null || WeightValidator.kgError(r.kg) != null) continue
            val id = WEIGHT_PREFIX + stable(r.externalId)
            val kg = WeightValidator.round(r.kg)
            if (known.any { it.id == id || (it.logicalDate == date && (date == start || it.kg == kg)) }) continue
            val m = WeightMeasurement(id, now, date, r.timestamp, kg)
            known.add(m)
            result.add(m)
        }
        return result
    }

    fun type(r: GarminTraining, now: Instant) = ActivityType(TYPE_PREFIX + r.code, now, r.name, r.met, null)

    fun training(r: GarminTraining, existing: ActivityEntry?, now: Instant): ActivityEntry {
        val external = TRAINING_PREFIX + stable(r.externalId)
        return ActivityEntry(existing?.id ?: external, now, r.date, TYPE_PREFIX + r.code, r.minutes, r.distanceKm ?: existing?.distanceKm,
            ActivitySource.HEALTH_CONNECT, ORIGIN, external, existing?.excluded ?: (r.activeKcal == null && r.met == null), null,
            r.activeKcal ?: existing?.garminActiveKcal, r.steps ?: existing?.garminSessionSteps)
    }
}
