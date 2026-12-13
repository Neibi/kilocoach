// Diese Datei ist ein reiner Debug-Receiver: Er plant den Abend-Alarm für in 60 Sekunden, um die Benachrichtigung ohne Warten bis zur eingestellten Uhrzeit zu prüfen.
// Aufruf per `adb shell am broadcast -a de.apps.kilocoach.DEBUG_NOTIFY_IN_1_MIN`; er nutzt denselben Weg wie produktiv (EveningAlarmScheduler.scheduleAt).
// Die Datei liegt nur in app/src/debug und fehlt im Release-Build; der Alarm zeigt nichts, wenn die Erinnerung in den Einstellungen aus ist.
package de.apps.kilocoach.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import de.apps.kilocoach.KilocoachApp
import java.time.Duration

class DebugNotifyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val container = (context.applicationContext as KilocoachApp).container
        container.eveningScheduler.scheduleAt(container.clock.now().plus(Duration.ofSeconds(60)))
    }

    private companion object {
        const val ACTION = "de.apps.kilocoach.DEBUG_NOTIFY_IN_1_MIN"
    }
}
