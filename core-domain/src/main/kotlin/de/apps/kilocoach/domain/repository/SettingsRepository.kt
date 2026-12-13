// Diese Datei definiert das Interface für Einstellungen und Einstellungsperioden.
// Implementiert wird es in core-data (Aufgabe 06), in Tests durch FakeSettingsRepository.
// Genutzt wird es von ObserveDaySummaries und den Einstellungsansichten.
package de.apps.kilocoach.domain.repository

import kotlinx.coroutines.flow.Flow
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.SettingsPeriod

/**
 * Zugriff auf App-Einstellungen und Einstellungsperioden.
 */
interface SettingsRepository {

    /** Beobachtet die allgemeinen Einstellungen. */
    fun observe(): Flow<AppSettings>

    /** Beobachtet alle Perioden (Reihenfolge nicht festgelegt, siehe settingsAt). */
    fun observePeriods(): Flow<List<SettingsPeriod>>

    /** Speichert die allgemeinen Einstellungen. */
    suspend fun save(settings: AppSettings)

    /**
     * Legt eine Periode an oder ersetzt die bestehende mit gleichem `validFrom` (D-8: höchstens eine Periode pro Tag).
     * Die neue Zeile ersetzt die alte vollständig, auch deren `id`.
     */
    suspend fun upsertPeriod(period: SettingsPeriod)
}
