// Diese Datei enthält die Zeitquellen Clock und ZoneProvider samt System- und Fest-Implementierungen.
// Die System-Varianten lesen die Geräteuhr, die festen Varianten werden von Tests gesetzt.
// Genutzt werden sie von LogicalDay-Aufrufern, ObserveCurrentLogicalDate und der Verdrahtung in :app.
package de.apps.kilocoach.domain.time

import java.time.Instant
import java.time.ZoneId

/**
 * Aktuelle Zeit als [Instant]. Zeit wird in der App immer über diese Schnittstelle gelesen.
 *
 * Hinweis: Der Name kollidiert mit `java.time.Clock` und `kotlin.time.Clock`. Diese Schnittstelle
 * muss explizit importiert werden (`de.apps.kilocoach.domain.time.Clock`), keine Wildcard-Imports.
 */
interface Clock {
    fun now(): Instant
}

/** Aktuelle Zeitzone des Geräts bzw. des Nutzers. */
interface ZoneProvider {
    fun zone(): ZoneId
}

/** Systemuhr. */
class SystemClock : Clock {
    override fun now(): Instant = Instant.now()
}

/** Systemzeitzone zum Zeitpunkt des Aufrufs. */
class SystemZoneProvider : ZoneProvider {
    override fun zone(): ZoneId = ZoneId.systemDefault()
}

/** Feste Uhr für Tests; [instant] darf verändert werden. */
class FixedClock(var instant: Instant) : Clock {
    override fun now(): Instant = instant
}

/** Feste Zeitzone für Tests; [zone] darf verändert werden. */
class FixedZoneProvider(var zone: ZoneId) : ZoneProvider {
    override fun zone(): ZoneId = zone
}
