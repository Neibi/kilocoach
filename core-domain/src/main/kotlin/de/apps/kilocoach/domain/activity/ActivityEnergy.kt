// Diese Datei bündelt die Ableitung der Netto-kcal eines Aktivitäts-Eintrags aus Typ, Dauer und BMR sowie die Sperre von Typen ohne MET.
// Eingaben sind ActivityEntry, ActivityType und der BMR des Tages (DaySummary.bmr); die Formel selbst steht in ActivityCalculator.
// Genutzt wird sie von ObserveDaySummaries (Tagesbilanz), CsvExporter und vom Feature activity (Anzeige je Eintrag); kcal werden nie gespeichert.
package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.energy.ActivityCalculator
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivityType

object ActivityEnergy {
    /** Netto-kcal eines Eintrags aus seiner gespeicherten Dauer, siehe [netKcal] mit [type] und [durationMin]. */
    fun netKcal(entry: ActivityEntry, type: ActivityType?, bmr: Double, dayEntries: List<ActivityEntry> = emptyList()): Double {
        if (GarminImportPlan.isTraining(entry)) {
            entry.garminActiveKcal?.takeIf { it.isFinite() && it >= 0.0 }?.let { return it }
        }
        var minutes = entry.durationMin
        if (StepsSyncPlan.isStepsEntry(entry)) {
            val trainings = dayEntries.filter { !it.excluded && GarminImportPlan.isTraining(it) }
            // Without reliable overlap information, conservatively do not also count step-derived energy.
            if (trainings.any { it.garminSessionSteps == null }) return 0.0
            val overlap = trainings.sumOf { (it.garminSessionSteps ?: 0).toLong() }
            minutes = (minutes - StepsSyncPlan.minutes(overlap, 0)).coerceAtLeast(0)
        }
        return netKcal(type, minutes, bmr)
    }

    /** Netto-kcal für [durationMin] Minuten, ungerundet (D-35), [E4]/D-113. Fehlender Typ oder fehlendes `met` ergibt 0.0. */
    fun netKcal(type: ActivityType?, durationMin: Int, bmr: Double): Double =
        type?.met?.let { ActivityCalculator.netKcal(it, bmr, durationMin.toDouble()) } ?: 0.0

    /** `true`, wenn mit [type] noch nicht erfasst werden kann: MET fehlt (D-19, D-113). */
    fun isEntryBlocked(type: ActivityType): Boolean = type.met == null
}
