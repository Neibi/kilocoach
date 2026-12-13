// Diese Datei definiert DaySummary, die vollständig berechnete Bilanz eines einzelnen Tages.
// Erzeugt wird sie von ObserveDaySummaries aus Profil, Gewicht, Einträgen, Aktivitäten und Einstellungsperiode.
// Genutzt wird sie von der Wochenauswertung (04b), dem Dashboard und den Diagrammen; sie wird nie gespeichert.
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.time.LogicalDate

/**
 * Berechneter Tag. [activityKcal] ist ungerundet (D-35), [tdee] und [minIntake] sind gerundet (D-15).
 * [balance] = [intakeKcal] − [tdee] ([T5]); negativ bedeutet Defizit.
 */
data class DaySummary(
    val date: LogicalDate,
    val trendKg: Double,
    val bmr: Double,
    val baseFactor: Double,
    val targetDeficit: Int,
    val activityKcal: Double,
    val tdee: Int,
    val intakeKcal: Int,
    val minIntake: Int,
    val balance: Int,
    val status: DayStatus,
)
