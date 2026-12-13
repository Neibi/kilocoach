// Diese Datei wählt aus den Einstellungsperioden die für einen Tag gültige aus.
// Die Perioden liefert das SettingsRepository; ObserveDaySummaries ruft settingsAt je Tag auf.
// So bleiben vergangene Tage nach einem Periodenwechsel unverändert (D-8).
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.time.LogicalDate

/** Zugriff auf die Einstellungshistorie (D-8). */
object SettingsHistory {
    /**
     * Periode mit dem größten `validFrom ≤ date`. Liegt [date] vor allen Perioden, gilt die früheste;
     * ohne Perioden `null`. Unabhängig von der Reihenfolge von [periods].
     */
    fun settingsAt(date: LogicalDate, periods: List<SettingsPeriod>): SettingsPeriod? =
        periods.filter { it.validFrom <= date }.maxByOrNull { it.validFrom }
            ?: periods.minByOrNull { it.validFrom }
}
