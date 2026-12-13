// Diese Datei beobachtet das aktuelle Maximum des Defizit-Sliders. Sie liest die DaySummary der letzten 14 logischen Tage
// aus ObserveDaySummaries und reicht das ⌀-TDEE der abgeschlossenen Tage an DeficitLimits weiter.
// Genutzt wird sie von TargetViewModel (feature-profile); eigene Formeln enthält sie nicht.
package de.apps.kilocoach.domain.energy

import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Maximales Defizit [E6]/D-26: ⌀ TDEE der `CLOSED`-Tage von `today − 13` bis [invoke]-`today` (14 Tage inkl. heute,
 * [EnergyConstants.DEFICIT_HISTORY_DAYS]); ohne solche Tage gilt `null` (Fallback in [DeficitLimits.maxDeficit] mit BMR und
 * Basisfaktor des heutigen Tages). Emittiert `null`, wenn es für heute keine [de.apps.kilocoach.domain.balance.DaySummary] gibt.
 */
class ObserveDeficitLimits(private val observeDaySummaries: ObserveDaySummaries) {
    operator fun invoke(today: LogicalDate): Flow<DeficitMax?> =
        observeDaySummaries(today.minusDays(EnergyConstants.DEFICIT_HISTORY_DAYS - 1L), today).map { days ->
            val current = days.lastOrNull { it.date == today } ?: return@map null
            val avgTdee = days.filter { it.status == DayStatus.CLOSED }.map { it.tdee }.takeIf { it.isNotEmpty() }?.average()
            DeficitLimits.maxDeficit(avgTdee, current.bmr, current.baseFactor)
        }
}
