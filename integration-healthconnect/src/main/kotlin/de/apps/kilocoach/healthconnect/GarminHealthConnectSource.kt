package de.apps.kilocoach.healthconnect

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import de.apps.kilocoach.domain.activity.GarminWeight
import de.apps.kilocoach.domain.activity.GarminTraining
import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant
import java.time.Duration
import kotlin.reflect.KClass
import kotlin.math.roundToInt
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import kotlinx.coroutines.CancellationException

/** Nur Anzeige: null bedeutet keine Daten oder keine Berechtigung, nie künstlich 0. */
data class GarminDayData(
    val available: Boolean = false,
    val grantedPermissions: Set<String> = emptySet(),
    val steps: Long? = null,
    val activeKcal: Double? = null,
    val totalKcal: Double? = null,
    val distanceKm: Double? = null,
    val weightKg: Double? = null,
    val readErrors: Int = 0,
) {
    val hasData: Boolean get() = listOf(steps, activeKcal, totalKcal, distanceKm, weightKg).any { it != null }
    val allPermissions: Boolean get() = grantedPermissions.containsAll(GarminHealthConnectSource.PERMISSIONS)
}

data class GarminImportData(
    val weights: List<GarminWeight> = emptyList(),
    val trainings: List<GarminTraining> = emptyList(),
    val diagnostic: String,
)

/** Liest Garmin Connect. Tageskalorien bleiben Vergleichswerte. */
class GarminHealthConnectSource(private val context: Context, private val zoneProvider: ZoneProvider) {
    private val client by lazy { HealthConnectClient.getOrCreate(context) }
    private val origin = setOf(DataOrigin(HealthConnectStepsSource.GARMIN_ORIGIN_PACKAGE))

    suspend fun readDay(date: LogicalDate): GarminDayData {
        if (runCatching { HealthConnectClient.getSdkStatus(context) }.getOrNull() != HealthConnectClient.SDK_AVAILABLE)
            return GarminDayData()
        val grants = try {
            client.permissionController.getGrantedPermissions()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return GarminDayData(available = true, readErrors = 1)
        }
        val zone = zoneProvider.zone()
        val range = TimeRangeFilter.between(LogicalDay.startOf(date, zone), LogicalDay.startOf(date.plusDays(1), zone))
        var errors = 0
        suspend fun <T> read(permission: String, block: suspend () -> T?): T? {
            if (permission !in grants) return null
            return try { block() } catch (e: CancellationException) { throw e } catch (_: Exception) {
                errors++
                null
            }
        }
        suspend fun <T : Any> aggregate(metric: AggregateMetric<T>): T? =
            client.aggregate(AggregateRequest(setOf(metric), range, dataOriginFilter = origin))[metric]
        val steps = read(STEPS) { aggregate(StepsRecord.COUNT_TOTAL) }
        val active = read(ACTIVE) { aggregate(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories }
        val total = read(TOTAL) { aggregate(TotalCaloriesBurnedRecord.ENERGY_TOTAL)?.inKilocalories }
        val distance = read(DISTANCE) { aggregate(DistanceRecord.DISTANCE_TOTAL)?.inKilometers }
        val weight = read(WEIGHT) {
            client.readRecords(ReadRecordsRequest(WeightRecord::class, range, dataOriginFilter = origin, ascendingOrder = false, pageSize = 1))
                .records.firstOrNull()?.weight?.inKilograms
        }
        return GarminDayData(true, grants, steps, active, total, distance, weight, errors)
    }

    suspend fun readImport(from: LogicalDate, today: LogicalDate, now: Instant): GarminImportData {
        val lines = mutableListOf("Garmin-Import (nur lokal)", "Zeitraum: $from bis $today", "Quelle: Garmin Connect")
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE)
            return GarminImportData(diagnostic = (lines + "Health Connect nicht verfügbar").joinToString("\n"))
        val grants = client.permissionController.getGrantedPermissions()
        for ((label, permission) in listOf("Gewicht" to WEIGHT, "Training" to EXERCISE, "Aktivkalorien" to ACTIVE,
                "Distanz" to DISTANCE, "Schritte" to STEPS)) {
            lines.add("$label: " + if (permission in grants) "Leserecht erteilt" else "Leserecht fehlt")
        }
        val zone = zoneProvider.zone()
        val start = LogicalDay.startOf(from, zone)
        if (start >= now) return GarminImportData(diagnostic = (lines + "Zeitraum leer").joinToString("\n"))
        val range = TimeRangeFilter.between(start, now)
        suspend fun <T : Record> readAll(type: KClass<T>): List<T> {
            val result = mutableListOf<T>()
            var token: String? = null
            do {
                val response = client.readRecords(ReadRecordsRequest(type, range, dataOriginFilter = origin, pageSize = 500, pageToken = token))
                result.addAll(response.records)
                token = response.pageToken
            } while (token != null)
            return result
        }
        suspend fun <T> read(label: String, permission: String, block: suspend () -> List<T>): List<T> {
            if (permission !in grants) return emptyList()
            return try {
                block().also { lines.add("$label: ${it.size} Datensätze von Garmin") }
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                lines.add("$label: Lesefehler (${e.javaClass.simpleName})")
                emptyList()
            }
        }
        val weights = read("Gewicht", WEIGHT) {
            readAll(WeightRecord::class).map { GarminWeight(it.metadata.id, it.time, it.weight.inKilograms) }
        }
        val sessions = read("Training", EXERCISE) { readAll(ExerciseSessionRecord::class) }
            .distinctBy { Triple(it.startTime, it.endTime, it.exerciseType) }
        var metricErrors = 0
        suspend fun <T : Any> metric(permission: String, metric: AggregateMetric<T>, interval: TimeRangeFilter): T? {
            if (permission !in grants) return null
            return try { client.aggregate(AggregateRequest(setOf(metric), interval, dataOriginFilter = origin))[metric] }
            catch (e: CancellationException) { throw e } catch (_: Exception) { metricErrors++; null }
        }
        val training = mutableListOf<GarminTraining>()
        for (session in sessions) {
            // Split an exercise crossing the 03:00 day boundary so steps and energy remain on the same day.
            var begin = maxOf(start, session.startTime)
            val end = minOf(now, session.endTime)
            while (begin < end) {
                val date = LogicalDay.of(begin, zone)
                val until = minOf(end, LogicalDay.startOf(date.plusDays(1), zone))
                val minutes = (Duration.between(begin, until).seconds / 60.0).roundToInt().coerceAtLeast(1)
                val interval = TimeRangeFilter.between(begin, until)
                val (name, met) = sport(session.exerciseType)
                val active = metric(ACTIVE, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL, interval)?.inKilocalories
                    ?.takeIf { it.isFinite() && it >= 0.0 }
                val steps = metric(STEPS, StepsRecord.COUNT_TOTAL, interval)?.coerceIn(0L, Int.MAX_VALUE.toLong())?.toInt()
                val distance = metric(DISTANCE, DistanceRecord.DISTANCE_TOTAL, interval)?.inKilometers
                    ?.takeIf { it.isFinite() && it >= 0.0 }
                training.add(GarminTraining("${session.metadata.id}:$date", date, session.exerciseType, name, met, minutes, distance, active, steps))
                begin = until
            }
        }
        lines.add("Training: ${training.size} Tageseinträge, ${training.count { it.activeKcal != null }} mit Garmin-Aktivkalorien, ${training.count { it.steps != null }} mit Trainingsschritten")
        if (metricErrors > 0) lines.add("Zusatzdaten: $metricErrors Lesefehler")
        if (EXERCISE in grants && sessions.isEmpty()) lines.add("Keine Garmin-Trainingseinheiten gefunden. Garmin muss diese in Health Connect bereitstellen.")
        if (WEIGHT in grants && weights.isEmpty()) {
            lines.add("Keine Garmin-Gewichtsmessung im Zeitraum gefunden. Health Connect → Gewicht → Datenzugriff prüfen.")
            try {
                val other = client.readRecords(ReadRecordsRequest(WeightRecord::class, range, pageSize = 100))
                val sources = other.records.groupingBy { it.metadata.dataOrigin.packageName }.eachCount()
                if (sources.isNotEmpty()) lines.add("Gewichtsquellen (erste Seite, kein Fremdimport): $sources")
            } catch (e: CancellationException) { throw e } catch (_: Exception) { lines.add("Andere Gewichtsquellen nicht lesbar.") }
        }
        weights.maxByOrNull { it.timestamp }?.let {
            lines.add("Neuester Garmin-Gewichtswert: ${it.timestamp.atZone(zone).toLocalDateTime()} – ${it.kg} kg")
        }
        val unknownEnergy = training.count { it.activeKcal == null && it.met == null }
        if (unknownEnergy > 0) lines.add("$unknownEnergy Trainingseinträge ohne Aktivkalorien oder MET; zunächst nicht bilanziert.")
        return GarminImportData(weights, training, lines.joinToString("\n"))
    }

    private fun sport(code: Int): Pair<String, Double?> = when (code) {
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Gehen (Garmin)" to 3.8
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Laufen (Garmin)" to 7.5
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "Laufband (Garmin)" to 4.0
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Radfahren (Garmin)" to 6.0
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "Ergometer (Garmin)" to 5.0
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Wandern (Garmin)" to 5.0
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Krafttraining (Garmin)" to 3.5
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Schwimmen (Garmin)" to 5.8
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING,
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE -> "Rudern (Garmin)" to 4.8
        ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL -> "Crosstrainer (Garmin)" to 5.0
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga (Garmin)" to 2.5
        else -> "Training (Garmin, Typ $code)" to null
    }

    companion object {
        val STEPS = HealthPermission.getReadPermission(StepsRecord::class)
        val ACTIVE = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
        val TOTAL = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
        val DISTANCE = HealthPermission.getReadPermission(DistanceRecord::class)
        val WEIGHT = HealthPermission.getReadPermission(WeightRecord::class)
        val EXERCISE = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        val PERMISSIONS = setOf(STEPS, ACTIVE, TOTAL, DISTANCE, WEIGHT, EXERCISE)
    }
}
