// Diese Datei liest Tagesschritte aus Health Connect und setzt damit die StepsSource aus core-domain um (D-96).
// Eingaben sind der Application-Context und der ZoneProvider (:app, AppContainer); der HC-Client entsteht lazy und nur bei verfügbarem SDK.
// Garmin Connect wird pro Tag bevorzugt; Google Fit ist nur Ersatzquelle, keine Addition. Genutzt wird sie von SyncSteps und dem Einstellungsscreen; alle Fehler werden geschluckt (leer bzw. false), nie geworfen.
package de.apps.kilocoach.healthconnect

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import de.apps.kilocoach.domain.activity.StepsAvailability
import de.apps.kilocoach.domain.activity.StepsSource
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import kotlinx.coroutines.CancellationException

/**
 * [StepsSource] über `HealthConnectClient.aggregate(StepsRecord.COUNT_TOTAL)`: Health Connect dedupliziert die Quellen selbst.
 * Gelesen wird je logischem Tag [LogicalDay.startOf] bis zum Beginn des Folgetags. Schlägt ein Tag fehl (z. B. zu alt), fehlt er im Ergebnis.
 */
class HealthConnectStepsSource(
    private val context: Context,
    private val zoneProvider: ZoneProvider,
) : StepsSource {

    private val client: HealthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    override fun availability(): StepsAvailability = when (runCatching { HealthConnectClient.getSdkStatus(context) }.getOrNull()) {
        HealthConnectClient.SDK_AVAILABLE -> StepsAvailability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> StepsAvailability.NEEDS_INSTALL
        else -> StepsAvailability.UNAVAILABLE
    }

    override suspend fun hasPermission(): Boolean {
        if (availability() != StepsAvailability.AVAILABLE) return false
        return try {
            REQUIRED_PERMISSIONS.all { it in client.permissionController.getGrantedPermissions() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun dailySteps(dates: List<LogicalDate>): Map<LogicalDate, Long> {
        if (availability() != StepsAvailability.AVAILABLE) return emptyMap()
        val zone = zoneProvider.zone()
        val result = LinkedHashMap<LogicalDate, Long>()
        for (date in dates) {
            try {
                val steps = preferredStepCount { origin ->
                    val response = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(StepsRecord.COUNT_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(
                                LogicalDay.startOf(date, zone), LogicalDay.startOf(date.plusDays(1), zone),
                            ),
                            dataOriginFilter = setOf(DataOrigin(origin)),
                        ),
                    )
                    response[StepsRecord.COUNT_TOTAL]
                }
                if (steps != null) result[date] = steps
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Tag nicht lesbar: fehlt im Ergebnis, der nächste Sync versucht es erneut.
            }
        }
        return result
    }

    companion object {
        const val GARMIN_ORIGIN_PACKAGE = "com.garmin.android.apps.connectmobile"
        const val STEPS_ORIGIN_PACKAGE = "com.google.android.apps.fitness"

        /** Einzige angeforderte Berechtigung: Schritte lesen (kein Schreiben, kein Hintergrundlesen). */
        val REQUIRED_PERMISSIONS: Set<String> = setOf(HealthPermission.getReadPermission(StepsRecord::class))
    }
}


/** Nur eine Herkunft je Tag: auch eine echte Garmin-Null ist kein Grund für einen Fit-Ersatz. */
internal suspend fun preferredStepCount(read: suspend (String) -> Long?): Long? =
    read(HealthConnectStepsSource.GARMIN_ORIGIN_PACKAGE)
        ?: read(HealthConnectStepsSource.STEPS_ORIGIN_PACKAGE)
