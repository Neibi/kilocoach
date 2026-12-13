// Diese Datei berechnet den nächsten Auslösezeitpunkt der Abend-Erinnerung [N1] als Wanduhrzeit der Zone.
// Eingaben sind Instant, ZoneId und die eingestellte Uhrzeit (aus AppSettings, geliefert von Clock und ZoneProvider).
// Genutzt wird sie vom EveningAlarmScheduler im Modul notifications; die Uhrzeit-Auswahl der Einstellungen prüft gegen MIN_TIME/MAX_TIME.
package de.apps.kilocoach.domain.time

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Regeln der Abend-Erinnerung (D-10, D-79). */
object EveningSchedule {
    /** Standard-Uhrzeit der Erinnerung [N1]; die Einstellung `eveningReminderTime` darf davon abweichen. */
    val EVENING_TIME: LocalTime = LocalTime.of(22, 0)

    /** Früheste wählbare Uhrzeit (D-79): so gehört die Erinnerung immer zum laufenden logischen Tag [T1]. */
    val MIN_TIME: LocalTime = LocalTime.of(12, 0)

    /** Späteste wählbare Uhrzeit (D-79). */
    val MAX_TIME: LocalTime = LocalTime.of(23, 59)

    /** Ob [time] im erlaubten Bereich [MIN_TIME]..[MAX_TIME] liegt. */
    fun isAllowed(time: LocalTime): Boolean = time >= MIN_TIME && time <= MAX_TIME

    /** Begrenzt [time] auf den erlaubten Bereich (Sekunden und Bruchteile entfallen). */
    fun coerce(time: LocalTime): LocalTime = time.withSecond(0).withNano(0).coerceIn(MIN_TIME, MAX_TIME)

    /**
     * Nächster Zeitpunkt strikt nach [now], an dem die Wanduhr der [zone] [time] zeigt. Zeitumstellung: die Wanduhrzeit
     * bleibt gleich (22:00 MEZ wie MESZ); fällt sie in eine Lücke, rückt `atZone` sie nach vorn.
     */
    fun nextTrigger(now: Instant, zone: ZoneId, time: LocalTime = EVENING_TIME): Instant {
        val today = now.atZone(zone).toLocalDate()
        val candidate = today.atTime(time).atZone(zone).toInstant()
        return if (candidate > now) candidate else today.plusDays(1).atTime(time).atZone(zone).toInstant()
    }
}
