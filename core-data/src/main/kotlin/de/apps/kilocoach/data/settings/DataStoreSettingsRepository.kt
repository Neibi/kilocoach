// Diese Datei implementiert das SettingsRepository: AppSettings liegen in einem Preferences-DataStore, Perioden in Room.
// Eingaben sind der injizierte DataStore (von :app, Aufgabe 08) und das SettingsPeriodDao der KilocoachDatabase.
// Ausgaben als Flow nutzen ObserveDaySummaries und die Einstellungsansichten; Schlüssel und Startwerte stehen in SettingsKeys.kt.
package de.apps.kilocoach.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import de.apps.kilocoach.data.db.dao.SettingsPeriodDao
import de.apps.kilocoach.data.mapper.toDomain
import de.apps.kilocoach.data.mapper.toEntity
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalTime

/**
 * [SettingsRepository] mit Preferences-DataStore für [AppSettings] und Room für [SettingsPeriod].
 * Fehlende Werte ergeben die Startwerte aus [SettingsDefaults]; `null` entfernt den jeweiligen Schlüssel.
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val periodDao: SettingsPeriodDao,
) : SettingsRepository {

    override fun observe(): Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            updatedAt = prefs[SettingsKeys.UPDATED_AT]?.let(Instant::ofEpochMilli) ?: SettingsDefaults.UPDATED_AT,
            startDate = prefs[SettingsKeys.START_DATE]?.let(LogicalDate::parse) ?: SettingsDefaults.START_DATE,
            targetWeightKg = prefs[SettingsKeys.TARGET_WEIGHT_KG] ?: SettingsDefaults.TARGET_WEIGHT_KG,
            divergenceThresholdKg = prefs[SettingsKeys.DIVERGENCE_THRESHOLD_KG] ?: SettingsDefaults.DIVERGENCE_THRESHOLD_KG,
            portionFactorSmall = prefs[SettingsKeys.PORTION_FACTOR_SMALL] ?: SettingsDefaults.PORTION_FACTOR_SMALL,
            portionFactorLarge = prefs[SettingsKeys.PORTION_FACTOR_LARGE] ?: SettingsDefaults.PORTION_FACTOR_LARGE,
            eveningReminderEnabled = prefs[SettingsKeys.EVENING_REMINDER_ENABLED] ?: SettingsDefaults.EVENING_REMINDER_ENABLED,
            eveningReminderTime = prefs[SettingsKeys.EVENING_REMINDER_TIME]
                ?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: SettingsDefaults.EVENING_REMINDER_TIME,
            stepBaseline = prefs[SettingsKeys.STEP_BASELINE] ?: SettingsDefaults.STEP_BASELINE,
        )
    }

    override fun observePeriods(): Flow<List<SettingsPeriod>> =
        periodDao.observeAll().map { list -> list.map { it.toDomain() } }

    /** Schreibt alle Felder in einer DataStore-Transaktion; `updatedAt` bleibt wie übergeben (D-68). */
    override suspend fun save(settings: AppSettings) {
        dataStore.edit { prefs ->
            prefs[SettingsKeys.UPDATED_AT] = settings.updatedAt.toEpochMilli()
            prefs.putOrRemove(SettingsKeys.START_DATE, settings.startDate?.toString())
            prefs.putOrRemove(SettingsKeys.TARGET_WEIGHT_KG, settings.targetWeightKg)
            prefs[SettingsKeys.DIVERGENCE_THRESHOLD_KG] = settings.divergenceThresholdKg
            prefs[SettingsKeys.PORTION_FACTOR_SMALL] = settings.portionFactorSmall
            prefs[SettingsKeys.PORTION_FACTOR_LARGE] = settings.portionFactorLarge
            prefs[SettingsKeys.EVENING_REMINDER_ENABLED] = settings.eveningReminderEnabled
            prefs[SettingsKeys.EVENING_REMINDER_TIME] = settings.eveningReminderTime.toString()
            prefs[SettingsKeys.STEP_BASELINE] = settings.stepBaseline
        }
    }

    /** Room-`REPLACE` über den eindeutigen Index `validFrom`: die neue Zeile ersetzt die alte samt `id` (D-8). */
    override suspend fun upsertPeriod(period: SettingsPeriod) {
        periodDao.upsert(period.toEntity())
    }

    private fun <T> androidx.datastore.preferences.core.MutablePreferences.putOrRemove(
        key: Preferences.Key<T>,
        value: T?,
    ) {
        if (value == null) remove(key) else this[key] = value
    }
}
