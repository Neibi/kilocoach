// Diese Datei beschreibt, was das Modul notifications von außen braucht: Einstellungen (Schalter, Uhrzeit) und Uhr.
// :app implementiert NotificationDependencies im AppContainer und stellt es über NotificationDependenciesProvider (KilocoachApp) bereit.
// Die Receiver holen sich die Abhängigkeiten daraus, weil Android sie ohne Konstruktorparameter erzeugt (manuelle DI, D-5).
package de.apps.kilocoach.notifications

import android.content.Context
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.ZoneProvider

/** Abhängigkeiten des Moduls notifications. */
interface NotificationDependencies {
    val settingsRepository: SettingsRepository
    val clock: Clock
    val zoneProvider: ZoneProvider
}

/** Wird von der Application-Klasse implementiert; die Receiver lesen die Abhängigkeiten über `applicationContext`. */
interface NotificationDependenciesProvider {
    val notificationDependencies: NotificationDependencies
}

internal fun Context.notificationDependencies(): NotificationDependencies =
    (applicationContext as NotificationDependenciesProvider).notificationDependencies
