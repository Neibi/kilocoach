// Diese Datei definiert eine Einstellungsperiode mit Basisfaktor und Zieldefizit ab einem Datum.
// Perioden liegen im SettingsRepository und werden in den Einstellungen angelegt.
// Genutzt werden sie über settingsAt von ObserveDaySummaries, damit vergangene Tage stabil bleiben.
package de.apps.kilocoach.domain.model

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant

/** Ab [validFrom] gültiger [baseFactor] (D-55, Raster 0,05) und [targetDeficitKcal] pro Tag (D-8). */
data class SettingsPeriod(
    val id: String,
    val updatedAt: Instant,
    val validFrom: LogicalDate,
    val baseFactor: Double,
    val targetDeficitKcal: Int,
)
