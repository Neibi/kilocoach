// Diese Datei hält den Formularzustand der vier Profilfelder (Texte, Geschlecht, berührte Felder) und wertet ihn aus.
// Die Texte kommen aus den Screens (OnboardingScreen, ProfileScreen) über OnboardingViewModel und ProfileViewModel;
// geparst wird mit parseDecimalDe aus core-ui, geprüft mit ProfileValidator aus core-domain. Hier steht keine Fachregel.
package de.apps.kilocoach.profile

import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.profile.ProfileError
import de.apps.kilocoach.domain.profile.ProfileField
import de.apps.kilocoach.domain.profile.ProfileInput
import de.apps.kilocoach.domain.profile.ProfileLimits
import de.apps.kilocoach.domain.profile.ProfileValidator
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.ui.format.parseDecimalDe

/** Rohtexte der Eingabefelder und das gewählte Geschlecht. */
data class ProfileFormState(
    val heightText: String = "",
    val birthYearText: String = "",
    val sex: Sex? = null,
    val weightText: String = "",
)

/**
 * Ausgewerteter Formularzustand. [errors] enthält alle Fehler (auch Pflichtfelder), [input] ist nur bei gültigem Formular gesetzt.
 * Ohne [includeWeight] (Bearbeiten-Dialog, D-79) wird das Gewicht weder geprüft noch gelesen; [ProfileInput.weightKg] ist dann 0,0 und ungenutzt.
 * Sichtbar sind Fehler erst für berührte Felder ([touched]), damit ein leeres Formular nicht sofort rot ist.
 */
data class ProfileFormUi(
    val form: ProfileFormState,
    val touched: Set<ProfileField>,
    val errors: Map<ProfileField, ProfileError>,
    val input: ProfileInput?,
    val todayYear: Int,
    val includeWeight: Boolean = true,
) {
    val canSubmit: Boolean get() = input != null

    /** Zulässige Geburtsjahre am Tag der Auswertung (für den Fehlertext). */
    val birthYearRange: IntRange get() = ProfileLimits.birthYearRange(todayYear)

    /** Fehler des Feldes, nur wenn es berührt wurde. */
    fun visibleError(field: ProfileField): ProfileError? = if (field in touched) errors[field] else null

    /** Übernimmt eine Änderung an [field] und wertet am logischen Tag [today] neu aus. */
    fun edit(field: ProfileField, today: LogicalDate, change: (ProfileFormState) -> ProfileFormState): ProfileFormUi =
        evaluate(change(form), touched + field, today, includeWeight)

    companion object {
        /** Wertet [form] am logischen Tag [today] aus. */
        fun evaluate(form: ProfileFormState, touched: Set<ProfileField>, today: LogicalDate, includeWeight: Boolean = true): ProfileFormUi {
            val height = parseField(form.heightText)
            val year = parseField(form.birthYearText)
            val weight = parseField(form.weightText)
            val errors = ProfileValidator.validate(height.value, year.value, form.sex, weight.value, today).toMutableMap()
            // Nicht lesbarer Text ist kein „fehlt“, sondern ein Formatfehler.
            if (height.unreadable) errors[ProfileField.HEIGHT] = ProfileError.INVALID
            if (year.unreadable) errors[ProfileField.BIRTH_YEAR] = ProfileError.INVALID
            if (weight.unreadable) errors[ProfileField.WEIGHT] = ProfileError.INVALID
            if (!includeWeight) errors.remove(ProfileField.WEIGHT)
            val input = if (errors.isEmpty()) {
                ProfileInput(height.value!!.toInt(), year.value!!.toInt(), form.sex!!, if (includeWeight) weight.value!! else 0.0)
            } else {
                null
            }
            return ProfileFormUi(form, touched, errors, input, today.value.year, includeWeight)
        }

        /** Leeres Formular. */
        fun empty(today: LogicalDate): ProfileFormUi = evaluate(ProfileFormState(), emptySet(), today)
    }
}

private class ParsedField(val value: Double?, val unreadable: Boolean)

private fun parseField(text: String): ParsedField {
    if (text.isBlank()) return ParsedField(null, unreadable = false)
    val parsed = parseDecimalDe(text)
    return ParsedField(parsed, unreadable = parsed == null)
}
