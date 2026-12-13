// Diese Datei leitet den Tagesstatus (offen, abgeschlossen, ungültig) aus Vergangenheit, Einträgen und Zufuhr ab.
// Eingaben liefert ObserveDaySummaries aus dem logischen Heute, den Zufuhreinträgen und EnergyCalculator.minIntake.
// Der Status wird nie gespeichert (D-7, D-81) und von der Dashboard- und Wochenauswertung genutzt.
package de.apps.kilocoach.domain.balance

/** Status eines Tages ([T2], D-7, D-81). */
enum class DayStatus { OPEN, CLOSED, INVALID }

/** Reine Statusregel für einen Tag. */
object DayEvaluator {
    /**
     * Heute, Zukunft und vergangene Tage ohne Zufuhreintrag ([isPast] oder [hasIntake] ist false): [DayStatus.OPEN].
     * Vergangener Tag mit Einträgen und [intakeKcal] < [minIntake]: [DayStatus.INVALID] (Zufuhr genau am Minimum ist gültig).
     * Sonst [DayStatus.CLOSED] ([T2], D-81). Ein Tag zählt automatisch ab 03:00 des Folgetags, ein Abschluss per Hand gibt es nicht.
     */
    fun status(isPast: Boolean, hasIntake: Boolean, intakeKcal: Int, minIntake: Int): DayStatus = when {
        !isPast || !hasIntake -> DayStatus.OPEN
        intakeKcal < minIntake -> DayStatus.INVALID
        else -> DayStatus.CLOSED
    }
}
