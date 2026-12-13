# notifications

**Zweck:** Kanal, Abend-Alarm, Boot-/Zeit-Receiver ([N1]–[N3], D-9, D-10, D-79).

**Typ:** Android-Lib, Convention-Plugin `kilocoach.android.library` (Package `de.apps.kilocoach.notifications`)

**Abhängigkeiten:** `:core-domain`, kotlinx-coroutines-core. Tests: Robolectric, `testFixtures` von core-domain.

**API:**
- `NotificationDependencies` (Einstellungen, `Clock`, `ZoneProvider`) und `NotificationDependenciesProvider`: `:app` implementiert das erste im `AppContainer` und das zweite in `KilocoachApp`; die Receiver holen sich die Abhängigkeiten über `applicationContext`.
- `EveningAlarmScheduler(context, clock, zoneProvider)`: `reschedule(settings)` (Aus: `cancel()`, An: `setAndAllowWhileIdle(RTC_WAKEUP)` zum Zeitpunkt aus `EveningSchedule.nextTrigger` mit der eingestellten Uhrzeit), `scheduleAt(Instant)`, `cancel()`. Ein PendingIntent (`FLAG_IMMUTABLE`), neue Planung ersetzt die alte. Keine Exact-Alarm-Berechtigung.
- `NotificationController(context)`: `show(date)`, `cancel()`, `areNotificationsEnabled()`; legt den Kanal `evening_reminder` (Importance default) an.
- `NotificationBuilder` (intern, D-81): Titel „Kilocoach“, Text „Hast du heute alles eingetragen?“, eine Aktion „Ergänzen“; Aktion und Tippen öffnen per `PendingIntent.getActivity` den Deep Link `kilocoach://daycheck/{date}`. Es gibt keinen Broadcast mehr.
- `ReminderHandler(deps, scheduler, controller)`: `onAlarm()` (neu planen, dann bei An immer die Erinnerung für den logischen Heute-Tag zeigen, ohne Statusprüfung; nichts bei Aus), `reschedule()`.
- Receiver (alle mit `goAsync()`, 8-s-Limit, `finish()` im `finally`, kein `startActivity`): `EveningAlarmReceiver` (nicht exportiert), `SystemEventReceiver` (`BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`; plant nur neu).
- Manifest: `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, die zwei Receiver. Neuplanung zusätzlich in `:app`: bei jedem Start und bei jeder Änderung von Schalter oder Uhrzeit (Einstellungen beobachten).

**Verhalten laut Android-Doku (geprüft 2026-12-06):** `setAndAllowWhileIdle` braucht keine Berechtigung, ist inexakt und kann ab Android 12 bis zu einer Stunde nach der Zeit auslösen (typisch wenige Minuten, in Doze später). Alarme gehen beim Neustart verloren, daher `BOOT_COMPLETED`. `TIME_SET` und `TIMEZONE_CHANGED` sind von den Implicit-Broadcast-Beschränkungen ausgenommen, `MY_PACKAGE_REPLACED` geht ausdrücklich an die App. Akku-Optimierung: keine Ausnahme angefordert; bei „Eingeschränkt“ oder erzwungenem Stoppen durch den Nutzer fällt die Push bis zum nächsten App-Start aus.

**Tests:** `ReminderHandlerTest` (Robolectric, Fakes aus core-domain: Anzeige und Neuplanung, Aus, eingestellte Uhrzeit, Text und genau eine Aktion, Deep-Link-Ziele, 02:30 gehört zum Vortag); ausgeführt über `scripts/check.sh` (bzw. `scripts/gradle.sh :notifications:testDebugUnitTest`). Die Berechnung von `nextTrigger` testet `EveningScheduleTest` in core-domain.
