// Diese Datei ist der Receiver für BOOT_COMPLETED, TIME_SET, TIMEZONE_CHANGED und MY_PACKAGE_REPLACED: Er plant den Abend-Alarm neu (D-10).
// Das Android-System sendet die Broadcasts (Manifest dieses Moduls); die Aktion wird geprüft, fremde Aktionen werden ignoriert.
// Die Neuplanung übernimmt ReminderHandler.reschedule; bei ausgeschalteter Erinnerung wird nichts geplant.
package de.apps.kilocoach.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        runAsync { createHandler(context).reschedule() }
    }

    companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
