// Diese Datei enthält den Helfer runAsync für die Receiver dieses Moduls: goAsync(), Arbeit im Hintergrund mit Zeitlimit, finish() im finally.
// Eingabe ist der Block aus dem jeweiligen Receiver; Fehler werden verschluckt (kein Log, keine Nutzerdaten), damit der Receiver nie abstürzt.
// Genutzt wird er von EveningAlarmReceiver und SystemEventReceiver.
package de.apps.kilocoach.notifications

import android.content.BroadcastReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Receiver-Limit ist etwa 10 s; wir brechen nach 8 s ab. */
private const val RECEIVER_TIMEOUT_MS = 8_000L

internal fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.Default).launch {
        try {
            withTimeoutOrNull(RECEIVER_TIMEOUT_MS) { block() }
        } catch (_: Exception) {
            // bewusst ignoriert: der nächste Alarm wird bei jedem App-Start neu geplant
        } finally {
            pending.finish()
        }
    }
}
