// Diese Datei enthält alle benannten Konstanten der Energieformeln und das Raster des Basisfaktors.
// Die Werte stammen aus PROJECT (Abschnitte 1 und 4) und den Entscheidungen D-15/16/20/26/55.
// Genutzt werden sie von EnergyCalculator, ActivityCalculator, DeficitLimits sowie später Zielmarke (10), Aktivitäten (14) und Onboarding (09).
package de.apps.kilocoach.domain.energy

import kotlin.math.abs
import kotlin.math.roundToInt

/** Alle Konstanten der Energieberechnung. Jede Konstante ist nur hier definiert. */
object EnergyConstants {
    /** Mifflin-St-Jeor: Faktor je kg Körpergewicht, [E1]. */
    const val MIFFLIN_WEIGHT_FACTOR = 10.0

    /** Mifflin-St-Jeor: Faktor je cm Körpergröße, [E1]. */
    const val MIFFLIN_HEIGHT_FACTOR = 6.25

    /** Mifflin-St-Jeor: Abzug je Lebensjahr, [E1]. */
    const val MIFFLIN_AGE_FACTOR = 5.0

    /** Mifflin-St-Jeor: Konstante für Männer (+5), [E1]. */
    const val MIFFLIN_MALE_CONSTANT = 5.0

    /** Mifflin-St-Jeor: Konstante für Frauen (−161), [E1]. */
    const val MIFFLIN_FEMALE_CONSTANT = -161.0

    /** Abstand der Mindestzufuhr unter dem Grundumsatz (BMR − 200) in kcal, [E5]/D-16. */
    const val MIN_INTAKE_OFFSET_KCAL = 200

    /** Energiegehalt von 1 kg Körpergewicht in kcal, [E7]. */
    const val KCAL_PER_KG = 7700

    /** Länge der 6-Monats-Schätzung in Tagen, [E7]. */
    const val SIX_MONTH_DAYS = 182

    /** Untere Grenze des Ziel-BMI, [E8]. */
    const val BMI_TARGET_MIN = 18.5

    /** Obere Grenze des Ziel-BMI, [E8]. */
    const val BMI_TARGET_MAX = 24.9

    /** Kleinstes wählbares Tagesdefizit in kcal; darunter ist der Slider gesperrt, [E6]/D-26. */
    const val DEFICIT_MIN = 100

    /** Größtes wählbares Tagesdefizit in kcal, [E6]/D-26. */
    const val DEFICIT_MAX = 500

    /** Schrittweite des Defizit-Sliders in kcal, [E6]/D-26. */
    const val DEFICIT_STEP = 25

    /** Anzahl Tage Historie für das ⌀-TDEE der Slider-Obergrenze, [E6]/D-26. */
    const val DEFICIT_HISTORY_DAYS = 14

    /** Kleinster Basisfaktor (PAL), D-55. */
    const val BASE_FACTOR_MIN = 1.0

    /** Größter Basisfaktor (PAL), D-55. */
    const val BASE_FACTOR_MAX = 1.6

    /** Rasterweite des Basisfaktors, D-55. */
    const val BASE_FACTOR_STEP = 0.05

    /** Standard-Basisfaktor, D-55. */
    const val DEFAULT_BASE_FACTOR = 1.2
}

/**
 * Raster des Basisfaktors (PAL) von [EnergyConstants.BASE_FACTOR_MIN] bis [EnergyConstants.BASE_FACTOR_MAX]
 * in Schritten von [EnergyConstants.BASE_FACTOR_STEP], D-55. Werte werden aus einem ganzzahligen Index
 * (in Hundertsteln) gebildet, damit sie exakt den Literalen (z. B. 1.35) entsprechen.
 */
object BaseFactor {
    private const val HUNDREDTHS = 100.0
    private const val TOLERANCE = 1e-9

    private val minHundredths = (EnergyConstants.BASE_FACTOR_MIN * HUNDREDTHS).roundToInt()
    private val stepHundredths = (EnergyConstants.BASE_FACTOR_STEP * HUNDREDTHS).roundToInt()
    private val maxIndex =
        ((EnergyConstants.BASE_FACTOR_MAX - EnergyConstants.BASE_FACTOR_MIN) / EnergyConstants.BASE_FACTOR_STEP).roundToInt()

    private fun at(index: Int): Double = (minHundredths + index * stepHundredths) / HUNDREDTHS

    /** Nächster Rasterwert zu [x], begrenzt auf 1,00 bis 1,60, D-55. */
    fun snap(x: Double): Double {
        val index = ((x - EnergyConstants.BASE_FACTOR_MIN) / EnergyConstants.BASE_FACTOR_STEP).roundToInt()
        return at(index.coerceIn(0, maxIndex))
    }

    /** Alle 13 Rasterwerte von 1,00 bis 1,60 aufsteigend, D-55. */
    fun values(): List<Double> = (0..maxIndex).map(::at)

    /** `true`, wenn [x] im Bereich liegt und (bis auf 1e-9) ein Rasterwert ist, D-55. */
    fun isValid(x: Double): Boolean =
        x in EnergyConstants.BASE_FACTOR_MIN - TOLERANCE..EnergyConstants.BASE_FACTOR_MAX + TOLERANCE &&
            abs(x - snap(x)) <= TOLERANCE
}
