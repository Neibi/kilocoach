package de.apps.kilocoach.healthconnect

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import de.apps.kilocoach.domain.time.LogicalDate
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

/** Liest ausschließlich Garmin Connect; die gemeldeten Kalorien werden nicht der Bilanz hinzuaddiert. */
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

    companion object {
        val STEPS = HealthPermission.getReadPermission(StepsRecord::class)
        val ACTIVE = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
        val TOTAL = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
        val DISTANCE = HealthPermission.getReadPermission(DistanceRecord::class)
        val WEIGHT = HealthPermission.getReadPermission(WeightRecord::class)
        val PERMISSIONS = setOf(STEPS, ACTIVE, TOTAL, DISTANCE, WEIGHT)
    }
}
