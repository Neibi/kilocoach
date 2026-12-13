// Diese Datei ändert Basisfaktor und Zieldefizit als neue Einstellungsperiode ab heute (D-8). Die aktuellen Werte kommen aus
// dem SettingsRepository, aufgerufen wird sie von SettingsViewModel und TargetViewModel (feature-profile).
// Vergangene Tage bleiben unverändert, weil nur eine Periode ab dem heutigen Tag geschrieben wird.
package de.apps.kilocoach.domain.settings

import de.apps.kilocoach.domain.balance.SettingsHistory
import de.apps.kilocoach.domain.energy.BaseFactor
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.first
import java.util.UUID

/**
 * Schreibt eine [SettingsPeriod] mit `validFrom = today` (D-8, D-55). Nicht übergebene Werte bleiben wie in der
 * heute gültigen Periode, der Faktor wird über [BaseFactor.snap] aufs Raster gebracht. Ändert sich nichts, wird nicht
 * geschrieben; mehrere Änderungen am selben Tag ersetzen die Periode (D-69). Ohne vorhandene Periode: [IllegalStateException].
 */
class UpdateSettingsPeriod(
    private val settingsRepo: SettingsRepository,
    private val clock: Clock,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    suspend operator fun invoke(today: LogicalDate, baseFactor: Double? = null, targetDeficitKcal: Int? = null) {
        val current = checkNotNull(SettingsHistory.settingsAt(today, settingsRepo.observePeriods().first())) {
            "Keine Einstellungsperiode vorhanden"
        }
        val factor = BaseFactor.snap(baseFactor ?: current.baseFactor)
        val deficit = targetDeficitKcal ?: current.targetDeficitKcal
        if (factor == current.baseFactor && deficit == current.targetDeficitKcal) return
        settingsRepo.upsertPeriod(SettingsPeriod(newId(), clock.now(), today, factor, deficit))
    }
}
