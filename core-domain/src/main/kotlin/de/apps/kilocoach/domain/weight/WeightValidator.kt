// Diese Datei rundet und prüft Gewichtseingaben (kg auf 0,1, Bereich 30,0–300,0) und das Datum (Starttag bis heute).
// Die Werte kommen aus WeightViewModel/WeightEditDialog (feature-weight) nach parseDecimalDe; SaveWeightMeasurement prüft damit erneut.
// Fehler sind nur Codes, die Texte stehen im Feature.
package de.apps.kilocoach.domain.weight

import de.apps.kilocoach.domain.profile.ProfileLimits
import de.apps.kilocoach.domain.time.LogicalDate
import java.math.BigDecimal
import java.math.RoundingMode

/** Fehlercodes der Gewichtserfassung. */
enum class WeightError { KG_INVALID, KG_OUT_OF_RANGE, DATE_BEFORE_START, DATE_IN_FUTURE }

/** Validierung der Gewichtserfassung [G1], D-25, D-72; Grenzen aus [ProfileLimits]. */
object WeightValidator {
    /** Rundet auf 0,1 kg (HALF_UP), z. B. 79,64 → 79,6; 80 → 80,0. */
    fun round(kg: Double): Double = BigDecimal.valueOf(kg).setScale(1, RoundingMode.HALF_UP).toDouble()

    /** Fehler für [kg], nach dem Runden geprüft; `null` bei gültigem Wert. Fehlend oder nicht endlich ergibt [WeightError.KG_INVALID]. */
    fun kgError(kg: Double?): WeightError? = when {
        kg == null || !kg.isFinite() -> WeightError.KG_INVALID
        round(kg) !in ProfileLimits.WEIGHT_MIN_KG..ProfileLimits.WEIGHT_MAX_KG -> WeightError.KG_OUT_OF_RANGE
        else -> null
    }

    /** Fehler für [date]: nicht vor [startDate] (ohne Starttag keine Untergrenze) und nicht nach [today]. */
    fun dateError(date: LogicalDate, startDate: LogicalDate?, today: LogicalDate): WeightError? = when {
        startDate != null && date < startDate -> WeightError.DATE_BEFORE_START
        date > today -> WeightError.DATE_IN_FUTURE
        else -> null
    }
}
