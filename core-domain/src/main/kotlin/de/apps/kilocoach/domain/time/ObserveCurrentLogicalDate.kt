// Diese Datei liefert den aktuellen logischen Tag als Flow, der bei jedem 03:00-Wechsel neu emittiert.
// Eingaben kommen von Clock und ZoneProvider (in :app verdrahtet), Berechnung über LogicalDay.
// Genutzt wird der Flow von den ViewModels der Features, damit "heute" nach 03:00 automatisch wechselt.
package de.apps.kilocoach.domain.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Duration

/**
 * Emittiert sofort den aktuellen logischen Tag und danach bei jedem Wechsel um 03:00 ([T1]).
 * Es gibt kein Polling: gewartet wird per `delay` bis [LogicalDay.nextBoundary]. Nach jedem
 * `delay` wird der Tag neu aus der Uhr berechnet (nicht `plusDays(1)`), das ist robust gegen
 * zu frühes oder spätes Aufwachen.
 *
 * Hinweis Android: `delay` zählt Tiefschlaf des Geräts nicht mit. Die App-Schicht startet den
 * Flow beim Fortsetzen der App neu (Aufgabe 08).
 */
class ObserveCurrentLogicalDate(
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
) {
    operator fun invoke(): Flow<LogicalDate> = flow {
        while (true) {
            val now = clock.now()
            val zone = zoneProvider.zone()
            emit(LogicalDay.of(now, zone))
            val wait = Duration.between(now, LogicalDay.nextBoundary(now, zone)).toMillis()
            delay(maxOf(wait, 1L))
        }
    }.distinctUntilChanged()
}
