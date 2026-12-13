// Diese Datei bündelt die Konstanten des Schritte-Syncs aus Health Connect (D-96): Schritte pro Minute, Sockel und Zeitfenster.
// Sie werden von StepsSyncPlan, SyncSteps, AppSettings, der Datenschicht und dem Einstellungsscreen (feature-profile) genutzt.
// Jede dieser Zahlen steht nur hier.
package de.apps.kilocoach.domain.activity

/** Konstanten und Raster des Schritte-Syncs (D-96, Aufgabe 29). */
object StepsLimits {
    /** 100 Schritte entsprechen einer Minute Gehen; `durationMin = round((Schritte − Sockel) / STEPS_PER_MINUTE)`. */
    const val STEPS_PER_MINUTE = 100

    /** Standard-Sockel: 3000 Schritte pro Tag stecken im Basisfaktor und zählen nicht als Aktivität. */
    const val DEFAULT_STEP_BASELINE = 3000

    const val STEP_BASELINE_MIN = 0
    const val STEP_BASELINE_MAX = 10_000
    const val STEP_BASELINE_STEP = 500

    /** Höchstens so viele logische Tage (heute eingeschlossen) werden gelesen; Health Connect liefert nicht mehr als 30 Tage vor der Freigabe. */
    const val SYNC_WINDOW_DAYS = 30

    /** Health-Connect-Übungstyp WALKING (`ExerciseSessionRecord.EXERCISE_TYPE_WALKING`); markiert den Aktivitätstyp für Schritte. */
    const val HC_WALKING_TYPE = 79

    /** Präfix der `externalId` eines Schritte-Eintrags: `steps-<yyyy-MM-dd>`. */
    const val EXTERNAL_ID_PREFIX = "steps-"

    /** Begrenzt [value] auf 0..10000 und das 500er-Raster. */
    fun snapBaseline(value: Int): Int {
        val clamped = value.coerceIn(STEP_BASELINE_MIN, STEP_BASELINE_MAX)
        return Math.floorDiv(clamped + STEP_BASELINE_STEP / 2, STEP_BASELINE_STEP) * STEP_BASELINE_STEP
    }
}
