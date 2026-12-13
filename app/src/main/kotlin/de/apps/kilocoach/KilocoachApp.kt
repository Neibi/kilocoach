// Diese Datei ist die Application-Klasse der App. Sie hält den AppContainer (manuelle DI, D-5) als
// einzige Instanz für den ganzen Prozess. Das Android-System erzeugt sie über das Manifest; MainActivity
// liest den Container von hier, die Receiver des Moduls notifications über NotificationDependenciesProvider.
// Beim Start legt sie die Getränketypen an (Aufgabe 17), befüllt den BLS-Katalog im Hintergrund (Aufgabe 25a), plant den Abend-Alarm bei jeder Einstellungsänderung neu (Aufgabe 18) leert den Foto-Cache cache/capture/ (Aufgabe 26) und synchronisiert die Schritte bei jeder Änderung des Sockels (Aufgabe 29).
package de.apps.kilocoach

import android.app.Application
import de.apps.kilocoach.intake.photo.TempPhotoStore
import de.apps.kilocoach.notifications.NotificationDependencies
import de.apps.kilocoach.notifications.NotificationDependenciesProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class KilocoachApp : Application(), NotificationDependenciesProvider {
    /** Lazy, damit Datenbank und DataStores erst beim ersten Zugriff angelegt werden. */
    val container: AppContainer by lazy { AppContainer(this) }

    override val notificationDependencies: NotificationDependencies get() = container

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch { container.seedDrinkTypes() }
        appScope.launch { container.foodCatalogSeeder.seedIfNeeded() }
        // Reste abgebrochener Foto-Aufnahmen entfernen (Aufgabe 26); sehr junge Dateien bleiben, falls die Kamera-App den Prozess verdrängt hat.
        appScope.launch { TempPhotoStore.forCacheDir(cacheDir).clear(TempPhotoStore.STALE_AFTER_MS) }
        // Der erste Wert kommt beim Start (Neuplanung bei jedem Start, D-10); danach plant jede Änderung von Schalter oder Uhrzeit sofort neu (D-79).
        appScope.launch {
            container.settingsRepository.observe()
                .distinctUntilChangedBy { it.eveningReminderEnabled to it.eveningReminderTime }
                .collect { container.eveningScheduler.reschedule(it) }
        }
        // Sockeländerung (und erster Wert beim Start): Schritte neu übernehmen; wirkt nur auf heute und gestern (D-96).
        appScope.launch {
            container.settingsRepository.observe().map { it.stepBaseline }.distinctUntilChanged().collect { container.syncStepsNow() }
        }
    }
}
