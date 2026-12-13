// Diese Datei berechnet die Anzeigewerte des Profilscreens aus Profil, Messungen, Starttag und heutigem Tag.
// Die Eingaben liefert ProfileViewModel (feature-profile) aus den Repositories; BMR, BMI, Alter und Trend kommen
// aus EnergyCalculator und WeightTrend, hier steht keine eigene Formel.
package de.apps.kilocoach.domain.profile

import de.apps.kilocoach.domain.energy.EnergyCalculator
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import de.apps.kilocoach.domain.weight.WeightTrend
import kotlin.math.roundToInt

/**
 * Werte des Profilscreens, D-72. [istKg] = letzte Messung mit [istBmi] (nicht gerundet, die UI zeigt 1 Nachkommastelle [E2]);
 * [trendKg] = Trendgewicht von heute [G2] ohne BMI; [bmrKcal] ganzzahlig aus dem Trendgewicht [E1];
 * [startWeightKg]/[startDate] = Messung des Starttags (null, falls es sie nicht gibt).
 */
data class ProfileOverview(
    val age: Int,
    val bmrKcal: Int,
    val istKg: Double,
    val istBmi: Double,
    val trendKg: Double,
    val startWeightKg: Double?,
    val startDate: LogicalDate?,
)

/** Berechnet [ProfileOverview]. */
object ProfileOverviewCalculator {

    /** `null` ohne Messungen. */
    fun compute(
        profile: Profile,
        measurements: List<WeightMeasurement>,
        startDate: LogicalDate?,
        today: LogicalDate,
    ): ProfileOverview? {
        val ist = measurements.maxByOrNull { it.timestamp } ?: return null
        val trend = WeightTrend.trendAt(today, measurements) ?: return null
        val age = EnergyCalculator.age(profile.birthYear, today)
        val bmr = EnergyCalculator.bmr(profile.sex, trend, profile.heightCm.toDouble(), age)
        val start = startDate?.let { d -> measurements.filter { it.logicalDate == d }.maxByOrNull { it.timestamp } }
        return ProfileOverview(
            age = age,
            bmrKcal = bmr.roundToInt(),
            istKg = ist.kg,
            istBmi = EnergyCalculator.bmi(ist.kg, profile.heightCm.toDouble()),
            trendKg = trend,
            startWeightKg = start?.kg,
            startDate = start?.let { startDate },
        )
    }
}
