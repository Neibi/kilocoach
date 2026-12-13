// Diese Datei definiert WeightMeasurement, eine einzelne Gewichtsmessung mit logischem Tag und Zeitstempel.
// Instanzen entstehen später aus Eingaben und Importen (Repository in Aufgabe 05, Gewichtseingabe in Aufgabe 19).
// Genutzt wird sie von WeightTrend für Trendreihe, Trendgewicht am Tag und Wochenveränderung.
package de.apps.kilocoach.domain.weight

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant

/**
 * Eine Gewichtsmessung in kg. [logicalDate] ist der explizit gespeicherte logische Tag ([T1]).
 * Reiner Datenhalter ohne Validierung (Import-Robustheit); die Plausibilitätsprüfung folgt in Aufgabe 19.
 */
data class WeightMeasurement(
    val id: String,
    val updatedAt: Instant,
    val logicalDate: LogicalDate,
    val timestamp: Instant,
    val kg: Double,
)
