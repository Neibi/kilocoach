// Diese Datei enthält die Grundformeln: Grundumsatz, Alter, BMI, TDEE, Mindestzufuhr, 6-Monats-Schätzung und Zielgewicht-Spanne.
// Eingaben (Gewicht, Größe, Geburtsjahr, Basisfaktor, Aktivitäts-kcal) liefern Profil, Trendgewicht (03) und ActivityCalculator.
// Genutzt wird sie von DeficitLimits, der Tageszusammenfassung (04a/04b), der Zielmarke (10) und dem Onboarding (09).
package de.apps.kilocoach.domain.energy

import de.apps.kilocoach.domain.time.LogicalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** Reine Energieformeln aus PROJECT Abschnitt 1 und 4. Tageswerte werden einmalig gerundet (D-15). */
object EnergyCalculator {
    private const val CM_PER_M = 100.0
    private const val TENTH = 10.0
    private const val NOISE = 1e-9

    /**
     * Grundumsatz nach Mifflin-St-Jeor in kcal/Tag, [E1]:
     * 10·[kg] + 6,25·[heightCm] − 5·[age] + (+5 bzw. −161). Nicht gerundet.
     * Vorbedingung: [kg] > 0, [heightCm] > 0, [age] ≥ 0.
     */
    fun bmr(sex: Sex, kg: Double, heightCm: Double, age: Int): Double {
        require(kg > 0.0) { "kg muss > 0 sein" }
        require(heightCm > 0.0) { "heightCm muss > 0 sein" }
        require(age >= 0) { "age muss >= 0 sein" }
        val constant = when (sex) {
            Sex.MALE -> EnergyConstants.MIFFLIN_MALE_CONSTANT
            Sex.FEMALE -> EnergyConstants.MIFFLIN_FEMALE_CONSTANT
        }
        return EnergyConstants.MIFFLIN_WEIGHT_FACTOR * kg +
            EnergyConstants.MIFFLIN_HEIGHT_FACTOR * heightCm -
            EnergyConstants.MIFFLIN_AGE_FACTOR * age + constant
    }

    /** Alter in Jahren nach [E1]: Jahr des logischen Tages [date] minus [birthYear] (Kalenderjahr-Differenz). */
    fun age(birthYear: Int, date: LogicalDate): Int = date.value.year - birthYear

    /** Body-Mass-Index kg/m², [E2]; nicht gerundet (die UI rundet für die Anzeige). Vorbedingung: [kg] > 0, [heightCm] > 0. */
    fun bmi(kg: Double, heightCm: Double): Double {
        require(kg > 0.0) { "kg muss > 0 sein" }
        require(heightCm > 0.0) { "heightCm muss > 0 sein" }
        val m = heightCm / CM_PER_M
        return kg / (m * m)
    }

    /**
     * Gesamtumsatz (TDEE) in kcal/Tag, [E3]/D-15: [bmr]·[baseFactor] + [activityKcal],
     * einmalig mit `roundToInt` gerundet (x,5 wird bei positiven Werten aufgerundet).
     */
    fun tdee(bmr: Double, baseFactor: Double, activityKcal: Double): Int =
        (bmr * baseFactor + activityKcal).roundToInt()

    /** Mindestzufuhr in kcal/Tag, [E5]/D-16: [bmr] − 200, mit `roundToInt` gerundet (D-15). */
    fun minIntake(bmr: Double): Int = (bmr - EnergyConstants.MIN_INTAKE_OFFSET_KCAL).roundToInt()

    /**
     * Geschätzter Gewichtsverlust in kg über 182 Tage bei [deficit] kcal/Tag, [E7]:
     * deficit·182/7700. Vorbedingung: [deficit] ≥ 0.
     */
    fun sixMonthLossKg(deficit: Int): Double {
        require(deficit >= 0) { "deficit muss >= 0 sein" }
        return deficit.toDouble() * EnergyConstants.SIX_MONTH_DAYS / EnergyConstants.KCAL_PER_KG
    }

    /**
     * Zielgewicht-Spanne in kg für BMI 18,5 bis 24,9 bei [heightCm], [E8]/D-35.
     * Auf 0,1 kg „nach innen“ gerundet (untere Grenze auf, obere ab), damit beide Grenzen im BMI-Bereich liegen.
     * Vorbedingung: [heightCm] > 0.
     */
    fun targetWeightRange(heightCm: Double): ClosedFloatingPointRange<Double> {
        require(heightCm > 0.0) { "heightCm muss > 0 sein" }
        val m = heightCm / CM_PER_M
        val squared = m * m
        val lower = ceil(EnergyConstants.BMI_TARGET_MIN * squared * TENTH - NOISE) / TENTH
        val upper = floor(EnergyConstants.BMI_TARGET_MAX * squared * TENTH + NOISE) / TENTH
        return lower..upper
    }
}
