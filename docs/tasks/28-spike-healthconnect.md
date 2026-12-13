# 28 – Spike: Health Connect

## Klärung (2026-12-07, D-83)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Aufzeichnung nur über **Google Fit auf dem Handy, automatisch** (keine Uhr, kein manuelles Starten). Es geht also vor allem um Q-5: Schreibt Google Fit automatisch erkannte Gehen/Rad-Einheiten nach Health Connect, mit welchem `recordingMethod` und welcher Dauer? Schritt 3 (aktiv aufzeichnen) entfällt; stattdessen 1–2 Tage normal unterwegs sein und Wege mit Uhrzeit notieren.
- Vorab beim Nutzer: In Google Fit die Synchronisierung mit Health Connect einschalten (Fit → Profil/Einstellungen → Health Connect bzw. „Mit Health Connect synchronisieren“). Ohne das bleibt die Liste leer.
- Doku-Stand (geprüft 2026-12-07, developer.android.com/health-and-fitness/guides/health-connect/develop/get-started): Ab Android 14 ist Health Connect Teil des Systems (Pixel 11 Pro: keine Installation). `connect-client` ab 1.1.0 braucht compileSdk 36 und AGP 8.9.1 (Doku-Beispiel 1.2.0-alpha06; die neueste stabile Version nehmen und festhalten). `getSdkStatus` → `SDK_AVAILABLE`, `SDK_UNAVAILABLE`, `SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED`. Berechtigung über `PermissionController.createRequestPermissionResultContract()`. Manifest: `<queries>` für `com.google.android.apps.healthdata`, Rationale-Activity mit `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE` **und** für Android 14+ ein `activity-alias` mit `android.intent.action.VIEW_PERMISSION_USAGE`, Kategorie `android.intent.category.HEALTH_PERMISSIONS`, Permission `android.permission.START_VIEW_PERMISSION_USAGE`. Lesbar sind Daten bis 30 Tage vor der Erteilung (passt zum 30-Tage-Fenster).
- Opus: Gleicher Branch `block/B7-spikes` wie 24, Debug-Activity mit eigenem Launcher-Symbol „KC Spike HC“ (kein adb), nie in master; nur das Ergebnis (D-n, Q-2/Q-5, Vermerk in 29) kommt nach master. Emulator-Schritt 5 (API 31, nicht installiert) entfällt; der Status wird nur als Text angezeigt. Knopf „Liste kopieren“ für die Rückmeldung.

## Ziel
Klären, welche `ExerciseSessionRecord`s das Handy des Nutzers (ohne Uhr) liefert und von welchen Apps (Q-2). Daraus wird der Umfang von Aufgabe 29 festgelegt.

## Umfang
### Enthalten
- Doku vorab prüfen: aktueller Health-Connect-Client (`androidx.health.connect:connect-client`, Version festhalten), Verfügbarkeit (`getSdkStatus`), Berechtigungsflow, Manifest-Anforderungen.
- Debug-only-Screen in `:app` (Source Set `debug`, Release enthält nichts): zeigt `getSdkStatus` (verfügbar, Update nötig, nicht installiert) mit Klartext, Button "Berechtigung anfordern" (`READ_EXERCISE`), danach Liste aller `ExerciseSessionRecord`s der letzten 30 Tage: Typ (Konstante und Klartext), Start/Ende (Ortszeit), Dauer, `metadata.dataOrigin.packageName`, Titel, `recordingMethod`. Nur lesen, nichts schreiben, keine Persistenz.
- Zusatzliste: installierte Apps mit Schreibrechten, soweit über HC erkennbar (Hinweis an Nutzer: Health Connect → Apps und Daten).
- Anleitung für den Nutzer: einen Spaziergang von 15–20 Minuten aufzeichnen (mit der Fitbit-App des Pixel bzw. der Fitness-App, die der Nutzer hat; Alternativen wie Strava prüfen) und danach den Screen öffnen. Optional zum Testen der Pipeline: Google "Health Connect Toolbox" zum Einfügen von Testsessions; das beantwortet Q-2 nicht.
- Ergebnis als D-n in DECISIONS (Q-2 geschlossen): Welche Apps liefern Sessions, welche Typen, wie zuverlässig, Aufzeichnungsmethode. Daraus Festlegung von Aufgabe 29: (A) Sessions kommen → Aufgabe 29 voll; (B) nur manuell/auto "Walking" → reduziert; (C) nichts → Aufgabe 29 entfällt, ROADMAP angepasst. Zusätzlich Q-5 beantworten: Tauchen kurze Alltagswege automatisch als Walking-Einheit auf (Quelle, typische Dauer)?
### Ausdrücklich nicht enthalten
- Import nach `ActivityEntry`, Produktiv-Modul, UI-Politur, Hintergrund-Sync.

## Betroffene Module und Dateien
- app/src/debug/kotlin/de/apps/kilocoach/debug/HealthConnectSpikeActivity.kt
- app/src/debug/AndroidManifest.xml (Activity, `READ_EXERCISE`, `<queries>` für `com.google.android.apps.healthdata`, Rationale-Intent-Filter `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE`)
- app/build.gradle.kts (`debugImplementation` des Clients)
- docs/DECISIONS.md (D-n, Q-2), docs/tasks/29-healthconnect-sync.md (Umfangsvermerk)

## Abhängigkeiten
- 08 (App-Shell, damit `:app` steht). READMEs: keine fremden Module.

## Akzeptanzkriterien
1. [ ] Release-Build enthält weder Activity noch Health-Connect-Berechtigung (Manifest-Merge geprüft).
2. [ ] Der Screen zeigt `getSdkStatus` korrekt und öffnet bei "Update nötig/nicht installiert" den Installationsweg.
3. [ ] Berechtigungsdialog erscheint und das Ergebnis wird angezeigt.
4. [ ] Sessions der letzten 30 Tage werden mit Typ, Zeiten und `dataOrigin` gelistet (oder "keine Sessions").
5. [ ] Ergebnis (Apps, Typen, Zuverlässigkeit) steht in DECISIONS, Q-2 ist geschlossen, Umfang von 29 ist A, B oder C.

## Testfälle
Keine automatisierten Tests. Beispielhafte Ergebnisform: "1 Session, Typ Walking (79), 18:02–18:21, 19 min, Quelle com.fitbit.FitbitMobile".

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro; zusätzlich Emulator API 31 für "nicht installiert")
1. Debug-Build installieren, Spike-Activity per `adb shell am start -n <Paket>/.debug.HealthConnectSpikeActivity` öffnen → SDK-Status wird angezeigt.
2. "Berechtigung anfordern" → Systemdialog → erlauben → Liste erscheint (ggf. leer).
3. 15–20 Minuten gehen und in der gewohnten Fitness-App aufzeichnen; Screen erneut öffnen → neue Session mit Typ und Quelle?
4. Ohne App-Aufzeichnung 1–2 Tage normal tragen; prüfen, ob Sessions automatisch entstehen (Aktivitätserkennung). Dabei Alltagswege (Bus, Einkauf) mit Uhrzeit notieren, damit sie in der Liste wiedererkannt werden (Q-5).
5. Emulator API 31 ohne Health-Connect-App → Status "nicht installiert" mit erklärendem Text.
6. Ergebnisse (Apps, Typen, Anzahl) an Claude zurückmelden.

## Risiken
- Wahrscheinlich entstehen auf einem Handy ohne Uhr wenig oder keine Sessions (D-12). Das ist ein gültiges Ergebnis.
- Berechtigungsdialog erscheint nur mit korrekt deklariertem Rationale-Activity-Intent; sonst scheinbar "nichts passiert".

## Kontextbedarf
Klein: Q-2, D-12, Plattformmatrix und aktuelle Health-Connect-Doku (Web).

## Agent-Zuschnitt
- Sonnet: Debug-Activity mit einfachem Compose-UI.
- Haiku: Manifest-Zeilen nach Doku, Gradle-Läufe.
- Opus-Review: nur debug, nur lesend, Doku-Stand, ehrliche Auswertung der Nutzerergebnisse, saubere Festlegung A/B/C.
