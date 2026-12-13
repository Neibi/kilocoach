// Diese Datei berechnet Netto-Aktivitäts-kcal nach der MET-Formel (D-113: einzige Art).
// Eingaben sind MET-Wert, Dauer und Grundumsatz (aus EnergyCalculator.bmr).
// Genutzt wird sie von der Tageszusammenfassung (04a/04b) und den Aktivitäten (14); gerundet wird erst in EnergyCalculator.tdee.
package de.apps.kilocoach.domain.energy

/** Aktivitäts-kcal ohne Rundung (D-15): Werte bleiben `Double`, erst `tdee` rundet. */
object ActivityCalculator {
    private const val HOURS_PER_DAY = 24.0
    private const val MINUTES_PER_HOUR = 60.0

    /**
     * Netto-kcal einer Aktivität, [E4]/D-54: ([met] − 1)·[bmr]/24·[durationMin]/60. MET 1 ergibt 0.0.
     * Vorbedingung: [met] ≥ 1,0 und [durationMin] ≥ 0 (sonst `IllegalArgumentException`).
     */
    fun netKcal(met: Double, bmr: Double, durationMin: Double): Double {
        require(met >= 1.0) { "met muss >= 1.0 sein" }
        require(durationMin >= 0.0) { "durationMin muss >= 0 sein" }
        return (met - 1.0) * bmr / HOURS_PER_DAY * durationMin / MINUTES_PER_HOUR
    }
}
