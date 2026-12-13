// Diese Datei prüft die Texteingaben für Aktivitätstypen (Name, MET) und Einträge (Minuten) und liefert je Feld einen Fehlerschlüssel (D-113).
// Eingaben kommen als Text aus den Formularen (Komma oder Punkt als Dezimaltrenner); Grenzen stehen in ActivityLimits.
// Genutzt wird sie vom ActivityViewModel und ActivityTypeViewModel (feature-activity); Texte gehören der Oberfläche.
package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.model.ActivityType

/** Grenzen der Eingaben (D-75). */
object ActivityLimits {
    const val MAX_NAME_LENGTH = 60
    const val MET_MIN = 1.0
    const val MET_MAX = 23.0
    const val DURATION_MIN = 1
    const val DURATION_MAX = 600
}

enum class ActivityField { NAME, MET, DURATION }

/** Fehlerschlüssel: leer, zu lang, keine Zahl bzw. keine Ganzzahl, außerhalb der Grenzen, Name schon vergeben. */
enum class ActivityError { REQUIRED, TOO_LONG, INVALID, OUT_OF_RANGE, DUPLICATE }

/** Geprüfte Typ-Eingabe. */
data class ActivityTypeInput(val name: String, val met: Double)

data class ActivityTypeValidation(val input: ActivityTypeInput?, val errors: Map<ActivityField, ActivityError>)

/** Geprüfte Eintrags-Eingabe: [durationMin] in Minuten. */
data class ActivityEntryValidation(val durationMin: Int?, val errors: Map<ActivityField, ActivityError>)

object ActivityValidator {
    private val decimal = Regex("\\d{1,9}([.]\\d{1,6})?")
    private val whole = Regex("\\d{1,9}")

    /** Prüft einen Typ; [existing] dient der Eindeutigkeit des Namens (ohne Groß-/Kleinschreibung), [ownId] wird ausgenommen. */
    fun validateType(
        name: String,
        metText: String,
        existing: List<ActivityType>,
        ownId: String? = null,
    ): ActivityTypeValidation {
        val errors = mutableMapOf<ActivityField, ActivityError>()
        val trimmed = name.trim()
        when {
            trimmed.isEmpty() -> errors[ActivityField.NAME] = ActivityError.REQUIRED
            trimmed.length > ActivityLimits.MAX_NAME_LENGTH -> errors[ActivityField.NAME] = ActivityError.TOO_LONG
            existing.any { it.id != ownId && it.name.trim().equals(trimmed, ignoreCase = true) } ->
                errors[ActivityField.NAME] = ActivityError.DUPLICATE
        }
        val met = decimal(ActivityField.MET, metText, ActivityLimits.MET_MIN, ActivityLimits.MET_MAX, errors)
        return if (errors.isEmpty() && met != null) ActivityTypeValidation(ActivityTypeInput(trimmed, met), errors)
        else ActivityTypeValidation(null, errors)
    }

    /** Prüft einen Eintrag: die Minuten (Ganzzahl). */
    fun validateEntry(durationText: String): ActivityEntryValidation {
        val errors = mutableMapOf<ActivityField, ActivityError>()
        val duration = whole(ActivityField.DURATION, durationText, ActivityLimits.DURATION_MIN, ActivityLimits.DURATION_MAX, errors)
        return ActivityEntryValidation(duration, errors)
    }

    private fun decimal(
        field: ActivityField,
        text: String,
        min: Double,
        max: Double,
        errors: MutableMap<ActivityField, ActivityError>,
    ): Double? {
        val t = text.trim().replace(',', '.')
        if (t.isEmpty()) return fail(field, ActivityError.REQUIRED, errors)
        if (!decimal.matches(t)) return fail(field, ActivityError.INVALID, errors)
        val v = t.toDouble()
        return if (v < min || v > max) fail(field, ActivityError.OUT_OF_RANGE, errors) else v
    }

    private fun whole(
        field: ActivityField,
        text: String,
        min: Int,
        max: Int,
        errors: MutableMap<ActivityField, ActivityError>,
    ): Int? {
        val t = text.trim()
        if (t.isEmpty()) return fail(field, ActivityError.REQUIRED, errors)
        if (!whole.matches(t)) return fail(field, ActivityError.INVALID, errors)
        val v = t.toInt()
        return if (v < min || v > max) fail(field, ActivityError.OUT_OF_RANGE, errors) else v
    }

    private fun <T> fail(field: ActivityField, error: ActivityError, errors: MutableMap<ActivityField, ActivityError>): T? {
        errors[field] = error
        return null
    }
}
