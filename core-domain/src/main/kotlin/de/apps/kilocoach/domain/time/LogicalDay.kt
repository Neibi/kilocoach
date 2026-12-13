// Diese Datei berechnet den logischen Tag (Wechsel um 03:00 Wanduhrzeit) und den nächsten Wechselzeitpunkt.
// Eingaben sind ein Instant und eine ZoneId, geliefert von Clock und ZoneProvider.
// Genutzt wird sie von ObserveCurrentLogicalDate, LogicalWeek-Aufrufern und später allen Use Cases.
package de.apps.kilocoach.domain.time

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Logischer Tag nach [T1]: Der Tag wechselt um 03:00 Wanduhrzeit, nicht um Mitternacht. */
object LogicalDay {

    /** Stunde des Tageswechsels (03:00 Wanduhrzeit), [T1]. Einzige Definition dieser Konstante. */
    const val DAY_START_HOUR = 3

    private val dayStart: LocalTime = LocalTime.of(DAY_START_HOUR, 0)

    /**
     * Logischer Tag von [instant] in [zone]. Verglichen wird die Wanduhrzeit: vor 03:00 gilt der Vortag.
     * Kein UTC-Offset-Rechnen, daher auch bei Zeitumstellung korrekt.
     */
    fun of(instant: Instant, zone: ZoneId): LogicalDate {
        val local = instant.atZone(zone)
        val date = if (local.toLocalTime() < dayStart) local.toLocalDate().minusDays(1) else local.toLocalDate()
        return LogicalDate(date)
    }

    /**
     * Beginn des logischen Tages [date] in [zone]: 03:00 Wanduhrzeit. Das Ende des Tages ist `startOf(date.plusDays(1), zone)`,
     * der Tag der Zeitumstellung dauert dadurch 23 bzw. 25 Stunden.
     */
    fun startOf(date: LogicalDate, zone: ZoneId): Instant = ZonedDateTime.of(date.value, dayStart, zone).toInstant()

    /**
     * Der erste Zeitpunkt strikt nach [instant], an dem die Wanduhr in [zone] 03:00 zeigt.
     * Der Tag der Zeitumstellung dauert dadurch 23 bzw. 25 Stunden.
     */
    fun nextBoundary(instant: Instant, zone: ZoneId): Instant {
        var date = of(instant, zone).value
        while (true) {
            date = date.plusDays(1)
            val candidate = ZonedDateTime.of(date, dayStart, zone).toInstant()
            if (candidate > instant) return candidate
        }
    }
}
