# 18 – Abend-Push 22:00

## Klärung (2026-12-06, D-79)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Die Uhrzeit ist einstellbar und die Push lässt sich abschalten. `AppSettings` bekommt `eveningReminderEnabled: Boolean = true` und `eveningReminderTime: LocalTime = 22:00` (Konstante `EVENING_TIME` ist nur noch der Standard). Gespeichert wird im Settings-Speicher aus 06, exportiert per JSON (siehe 11).
- Einstellungen: Abschnitt „Abend-Erinnerung“ mit Schalter und Zeile „Uhrzeit 22:00“, die den Material3-TimePicker öffnet (24 h). Erlaubt sind 12:00–23:59, damit die Push immer zum laufenden logischen Tag [T1] gehört. Jede Änderung plant sofort neu, Aus ruft `cancel()`. Die Uhrzeit-Zeile ist ausgegraut, solange der Schalter aus ist.
- Scheduler, Receiver und Neuplanung lesen Schalter und Uhrzeit aus den Einstellungen. Bei Aus wird nichts geplant und nichts angezeigt (auch nach Boot oder Zeitänderung).
- Die Berechtigungsabfrage bleibt einmalig nach dem Onboarding. Ist der Schalter aus, entfällt der Dashboard-Hinweis zur fehlenden Berechtigung.
- Prüfliste ergänzen: Uhrzeit auf in 2 Minuten stellen → Push kommt; Schalter aus → `dumpsys alarm` zeigt keinen kilocoach-Alarm.
## Ziel
Täglich gegen 22:00 erscheint eine Benachrichtigung mit den Aktionen "Tag abschließen" und "Ergänzen" ([N1]–[N3]). Der Alarm übersteht Neustart, Zeitumstellung und Akku-Optimierung.

## Umfang
### Enthalten
- Vorab die aktuelle Android-Doku prüfen: `AlarmManager.setAndAllowWhileIdle`, Notification-Trampolines (Android 12), `POST_NOTIFICATIONS`, Boot- und Zeit-Broadcasts im Manifest.
- Reine Funktion `EveningSchedule.nextTrigger(now: Instant, zone: ZoneId, time: LocalTime = 22:00): Instant` in core-domain (strikt nach `now`, Wanduhr-22:00 der Zone, DST-fest). Konstante `EVENING_TIME` einmal dort.
- `EveningAlarmScheduler` (notifications): plant `setAndAllowWhileIdle(RTC_WAKEUP, …)` (D-10), `cancel()`. Keine Exact-Alarm-Berechtigung.
- `EveningAlarmReceiver`: zeigt Benachrichtigung, plant sofort neu. Nicht anzeigen, wenn der Tag (logischer Tag [T1]) schon abgeschlossen ist.
- `SystemEventReceiver` für `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`: plant neu. Zusätzlich plant `:app` bei jedem Start.
- Kanal `evening_reminder` (Importance default), `NotificationBuilder` nach D-9: Prüfung beim Erzeugen mit `CloseDay`-Logik (Aufgabe 16): gültig → Aktion "Tag abschließen" ist `PendingIntent.getBroadcast` an `CloseDayActionReceiver`; ungültig → `getActivity` auf Deep Link `kilocoach://daycheck/{date}`. "Ergänzen" und Tippen öffnen ebenfalls den Deep Link. Alle `FLAG_IMMUTABLE`.
- `CloseDayActionReceiver` mit `goAsync()`: ruft `CloseDay(date, confirmInvalid = false)`. `Closed` → Benachrichtigung entfernen. `NeedsConfirmation` → Benachrichtigung aktualisieren mit "Zufuhr unter Mindestzufuhr – bitte ergänzen" (Tippen öffnet Tagescheck, D-9).
- Benachrichtigung entfernen, sobald der Tag in der App abgeschlossen wird: `:app` beobachtet `DayRepository` und ruft `NotificationController.cancel()`.
- Berechtigung: ab API 33 Laufzeitabfrage `POST_NOTIFICATIONS` (kurze Erklärung vorab, einmal beim ersten Start nach Onboarding); `areNotificationsEnabled()` false → dezenter Hinweis im Dashboard-Slot, keine Wiederholung als Dialog.
- Akku-Optimierung: keine Ausnahme anfordern. Verhalten nur dokumentieren und manuell prüfen.
- Debug-only (`app/src/debug`): exportierter Receiver für `adb shell am broadcast -a de.apps.kilocoach.DEBUG_NOTIFY_IN_1_MIN`, plant einen Alarm in 60 s über `scheduleAt(Instant)` (Pfad wie Produktiv). Nicht im Release-Manifest.
### Ausdrücklich nicht enthalten
- Zweite Push, Wiederholungen, Offene-Vortage-Hinweis im Dashboard (Aufgabe 15), Exact Alarms, WorkManager.

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/time/EveningSchedule.kt (+ Test)
- notifications/src/main/kotlin/de/apps/kilocoach/notifications/EveningAlarmScheduler.kt, EveningAlarmReceiver.kt, SystemEventReceiver.kt, CloseDayActionReceiver.kt, NotificationBuilder.kt, NotificationController.kt
- notifications/src/main/AndroidManifest.xml, notifications/src/main/res/values/strings.xml, notifications/README.md
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt, MainActivity.kt (Berechtigung, Start-Planung, Deep-Link-Intent)
- app/src/debug/kotlin/de/apps/kilocoach/debug/DebugNotifyReceiver.kt, app/src/debug/AndroidManifest.xml

## Abhängigkeiten
- 16: `CloseDay`, Deep-Link-Route. 04: `DayEvaluator`/`ObserveDaySummaries`. 01: `LogicalDay`, `Clock`, `ZoneProvider`.
- READMEs: core-domain, notifications, feature-dashboard (Route).

## Akzeptanzkriterien
1. [ ] `nextTrigger` besteht alle Testfälle unten, inkl. beider Zeitumstellungen 2026.
2. [ ] Alarm wird nach jedem Auslösen, Boot, Zeit-/Zonenänderung, App-Update und App-Start neu geplant.
3. [ ] Manifest enthält keine `SCHEDULE_EXACT_ALARM`/`USE_EXACT_ALARM`; Debug-Receiver liegt nur im debug-Manifest.
4. [ ] Kein `startActivity` aus einem Receiver; Aktions-Receiver nutzt `goAsync()` und beendet mit `finish()`.
5. [ ] Gültiger Tag: Aktion schließt ab und entfernt die Benachrichtigung. Ungültiger Tag: Aktion öffnet den Tagescheck.
6. [ ] Benachrichtigung erscheint nicht, wenn der Tag bereits abgeschlossen ist; sie verschwindet nach Abschluss in der App.
7. [ ] Auf API 33+ wird `POST_NOTIFICATIONS` abgefragt; bei Ablehnung stürzt nichts ab, Hinweis im Dashboard.
8. [ ] Kein API-Key, keine Nutzerdaten im Log. `scripts/check.sh` grün.

## Testfälle
Automatisiert (`nextTrigger`, Zone Europe/Berlin):
- now 2026-12-03T20:59:59Z (21:59:59 MEZ) → 2026-12-03T21:00:00Z.
- now 2026-12-03T21:00:00Z (genau 22:00) → 2026-12-04T21:00:00Z.
- now 2026-03-28T21:30:00Z (22:30 MEZ, Sommerzeit beginnt in der Nacht) → 2026-03-29T20:00:00Z (22:00 MESZ).
- now 2026-10-24T21:00:00Z (23:00 MESZ) → 2026-10-25T21:00:00Z (22:00 MEZ nach Rückstellung).
- Zone America/New_York, now 2026-12-03T12:00:00Z → 2026-12-04T03:00:00Z.
- Zonenwechsel Berlin → New_York mit gleichem `now` ergibt neue Zeit (Scheduler plant neu).
Robolectric: `CloseDayActionReceiver` mit Fake-`CloseDay` (Closed → cancel; NeedsConfirmation → Update-Text). Builder: ungültiger Tag liefert `getActivity`-Intent mit Daten-URI `kilocoach://daycheck/2026-12-03`.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro; Emulator API 31 und 34)
1. Debug-Build: `adb shell am broadcast -a de.apps.kilocoach.DEBUG_NOTIFY_IN_1_MIN` → nach ca. 1 Minute erscheint die Benachrichtigung.
2. Bei gültigem Tag "Tag abschließen" → Benachrichtigung weg, Tag in der App abgeschlossen.
3. Bei zu wenig Zufuhr "Tag abschließen" → Tagescheck öffnet sich; Hinweis erscheint.
4. "Ergänzen" und Tippen auf die Benachrichtigung → Tagescheck des heutigen Tags.
5. Tag in der App abschließen, solange die Benachrichtigung steht → sie verschwindet.
6. Gerät neu starten, 1-Minuten-Aktion nicht wiederholen: `adb shell dumpsys alarm | grep kilocoach` zeigt einen geplanten Alarm um etwa 22:00.
7. Android 13+: erster Start → Berechtigungsdialog; ablehnen → Dashboard-Hinweis, kein Absturz. API 31: kein Dialog, Benachrichtigung kommt.
8. Zeitzone in den Systemeinstellungen ändern → `dumpsys alarm` zeigt neue Auslösezeit.
9. Akku-Optimierung auf "Optimiert" belassen; Gerät über Nacht liegen lassen → Push kommt innerhalb weniger Minuten nach 22:00.

## Risiken
- Doze/Hersteller-Restriktionen können Verzögerungen verursachen; deshalb inexakter Alarm und Neuplanung bei jedem App-Start.
- Receiver-Zeitlimit (ca. 10 s) bei `goAsync()`: Room-Zugriff kurz halten.
- Notification-Berechtigung dauerhaft abgelehnt: Funktion fällt still aus, daher der Dashboard-Hinweis.

## Kontextbedarf
Mittel: notifications-README, core-domain-README, D-9, D-10, [N1]–[N4], aktuelle Android-Doku (Web).

## Agent-Zuschnitt
- Sonnet: `EveningSchedule` mit Tests, Scheduler, Receiver, Builder, Debug-Receiver, Verdrahtung.
- Haiku: Manifest-Einträge nach Vorgabe, strings, Gradle-Läufe.
- Opus-Review: Trampolin-Verbot eingehalten, `FLAG_IMMUTABLE`, Debug-Code nicht im Release, Zeit nur über `Clock`/`ZoneProvider`, Neuplanung an allen fünf Auslösern, Doku vorab geprüft.
