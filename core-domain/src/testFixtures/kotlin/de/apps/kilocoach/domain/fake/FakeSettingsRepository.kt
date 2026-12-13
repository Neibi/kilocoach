// Diese Datei ist ein In-Memory-Fake des SettingsRepository auf MutableStateFlow-Basis.
// Tests setzen Einstellungen und Perioden über save, upsertPeriod oder setPeriods; es gibt keine Persistenz.
// upsertPeriod verhält sich wie Room-REPLACE: gleiche id oder gleiches validFrom wird ersetzt (D-8).
// Genutzt wird er in den Tests von core-domain (04a, 04b) und anderer Module über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Fake für [SettingsRepository]; [initial] ist Pflicht, da [AppSettings] keine Defaults hat. */
class FakeSettingsRepository(
    initial: AppSettings,
    periods: List<SettingsPeriod> = emptyList(),
) : SettingsRepository {
    private val settings = MutableStateFlow(initial)
    private val periods = MutableStateFlow(periods)

    fun setPeriods(items: List<SettingsPeriod>) {
        periods.value = items
    }

    override fun observe(): Flow<AppSettings> = settings

    override fun observePeriods(): Flow<List<SettingsPeriod>> = periods

    override suspend fun save(settings: AppSettings) {
        this.settings.value = settings
    }

    override suspend fun upsertPeriod(period: SettingsPeriod) {
        periods.update { list -> list.filterNot { it.id == period.id || it.validFrom == period.validFrom } + period }
    }
}
