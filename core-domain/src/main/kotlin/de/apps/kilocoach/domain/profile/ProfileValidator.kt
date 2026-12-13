// Diese Datei prüft die vier Profilangaben gegen ProfileLimits und liefert je Feld einen Fehlerschlüssel.
// Die Eingaben (bereits geparste Zahlen, null = fehlt) kommen aus den ViewModels in feature-profile, die
// Fehlerschlüssel werden dort auf Texte abgebildet. CompleteOnboarding und UpdateProfile prüfen damit erneut.
package de.apps.kilocoach.domain.profile

import de.apps.kilocoach.domain.energy.EnergyCalculator
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.time.LogicalDate

/** Felder des Profils [P1]. */
enum class ProfileField { HEIGHT, BIRTH_YEAR, SEX, WEIGHT }

/** Fehlerschlüssel: fehlt, nicht als Zahl lesbar (bzw. nicht ganzzahlig) oder außerhalb der [ProfileLimits]. */
enum class ProfileError { REQUIRED, INVALID, OUT_OF_RANGE }

/** Validierung der Profilangaben, D-72. */
object ProfileValidator {

    /**
     * Prüft alle Felder; die Map enthält nur Felder mit Fehler (leer = gültig). `null` bedeutet „fehlt“.
     * Größe und Geburtsjahr müssen ganzzahlig sein ([ProfileError.INVALID]). Das Alter ergibt sich nach [E1]
     * aus dem Jahr von [today] (logischer Tag).
     */
    fun validate(
        heightCm: Double?,
        birthYear: Double?,
        sex: Sex?,
        weightKg: Double?,
        today: LogicalDate,
    ): Map<ProfileField, ProfileError> {
        val errors = mutableMapOf<ProfileField, ProfileError>()
        wholeNumberError(heightCm) { it in ProfileLimits.HEIGHT_MIN_CM.toDouble()..ProfileLimits.HEIGHT_MAX_CM.toDouble() }
            ?.let { errors[ProfileField.HEIGHT] = it }
        wholeNumberError(birthYear) { year ->
            EnergyCalculator.age(year.toInt(), today) in ProfileLimits.AGE_MIN..ProfileLimits.AGE_MAX
        }?.let { errors[ProfileField.BIRTH_YEAR] = it }
        if (sex == null) errors[ProfileField.SEX] = ProfileError.REQUIRED
        when {
            weightKg == null -> errors[ProfileField.WEIGHT] = ProfileError.REQUIRED
            !weightKg.isFinite() -> errors[ProfileField.WEIGHT] = ProfileError.INVALID
            weightKg !in ProfileLimits.WEIGHT_MIN_KG..ProfileLimits.WEIGHT_MAX_KG ->
                errors[ProfileField.WEIGHT] = ProfileError.OUT_OF_RANGE
        }
        return errors
    }

    /** Prüft ein bereits typisiertes [input]; gleiche Regeln wie [validate]. */
    fun validate(input: ProfileInput, today: LogicalDate): Map<ProfileField, ProfileError> =
        validate(input.heightCm.toDouble(), input.birthYear.toDouble(), input.sex, input.weightKg, today)

    private fun wholeNumberError(value: Double?, inRange: (Double) -> Boolean): ProfileError? = when {
        value == null -> ProfileError.REQUIRED
        !value.isFinite() || value != Math.rint(value) -> ProfileError.INVALID
        !inRange(value) -> ProfileError.OUT_OF_RANGE
        else -> null
    }
}
