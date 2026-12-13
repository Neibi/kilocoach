# 29 – Health-Connect-Sync
## Klärung (2026-12-09, D-96)
Diese Punkte gehen dem Rest der Datei vor. Alles zu Sessions, `READ_EXERCISE`, `ExerciseTypeMapper` und Session-Dedupe entfällt.
- Nutzer: Es werden **nur Schritte** übernommen (`StepsRecord`, Berechtigung nur `READ_STEPS`). Rad-Sessions aus Google Fit sind unbrauchbar (6 km Weg → 1,2 km und 27 statt 18 min erkannt). Rad und alles andere bleiben manuell. Der Nutzer hat geprüft, dass in HC Schrittwerte vorhanden sind.
- Nutzer: Ein Sockel von **3000 Schritten/Tag** steckt im Basisfaktor und wird abgezogen. Er ist in den Einstellungen änderbar (`AppSettings.stepBaseline`, Default 3000, Stepper 0–10000 in 500er-Schritten, im JSON-Export, alte Exporte ohne Feld → 3000). Eine Änderung wirkt **nicht rückwirkend**.
- Nutzer: Übernommen wird **rückwirkend ab Starttag**, höchstens 30 logische Tage.
- Opus, Rechnung: Pro logischem Tag [T1] (03:00–03:00, Gerätezone) liefert `HealthConnectClient.aggregate(StepsRecord.COUNT_TOTAL)` die Summe; HC dedupliziert über Quellen selbst. `durationMin = round((Schritte − Sockel) / 100)` (Konstante `STEPS_PER_MINUTE = 100`). Unter 1 min wird kein Eintrag angelegt, ein bestehender bleibt. Die kcal rechnet wie gewohnt `ActivityEnergy.netKcal` über den Typ.
- Opus, Typ: Der Eintrag gehört zum Aktivitätstyp mit `hcExerciseType = WALKING` (Standardtyp „Gehen“). Fehlt dieser Typ, läuft kein Sync, und der HC-Abschnitt zeigt einen Hinweis. `source = HEALTH_CONNECT`, `externalId = "steps-<yyyy-MM-dd>"`, `sourceApp = null`. In der Liste steht „Gehen (Schritte)“ mit dem Nebentext „Health Connect“. Die Schrittzahl wird nicht gespeichert (weniger Code).
- Opus, nicht rückwirkend: `StepsSyncPlan.plan(daily: Map<LogicalDate, Long>, existing, baseline, today)` (rein, core-domain) ergibt `Insert`, `Update` oder `Skip`. Fehlende Tage werden angelegt. Bestehende Einträge werden nur für heute und gestern aktualisiert (Dauer, `excluded` bleibt), ältere nie. So greift eine Sockeländerung ab heute.
- Opus, Doppelzählung: Gibt es beim Anlegen am selben Tag einen manuellen Eintrag des Gehen-Typs, wird der Eintrag mit `excluded = true` angelegt und als „möglicherweise doppelt“ markiert (abgeleitet, nicht gespeichert). Manuelles Joggen wird nicht verrechnet. Die Einstellungen sagen in einem Satz, dass Gehen nicht zusätzlich manuell eingetragen werden soll und der Basisfaktor einen Tag mit etwa 3000 Schritten abbilden soll.
- Opus, Ort: Der Abschnitt „Health Connect“ in Einstellungen enthält Status, „Mit Health Connect verbinden“, den Sockel-Stepper und einen Datenschutzsatz. In der Aktivitätenliste stehen Quelle und Schalter „Zählt mit“. Sync bei App-Start/Resume und beim Öffnen des Tagescheck, wie unten beschrieben.
- Opus: Vor dem Umsetzen die aktuelle Doku von Health Connect prüfen (connect-client-Version, `aggregate`, Manifest-Einträge, Android 12/13 vs. 14+).

## Ergebnis Spike 28 (D-85)
Umfang A. Einzige Quelle ist Google Fit (`AUTOMATICALLY_RECORDED`), Typen Walking und Biking, 14–136 min, bis 7 Sessions pro Tag. Alltagswege kommen als Walking, deshalb in der B11-Klärung mit dem Nutzer festlegen, wie Walking übernommen wird. Der Filter nach `recordingMethod` hilft nicht. Sessions zwischen 00:00 und 03:00 gehören zum Vortag. Manifest-Vorlage: `app/src/debug/AndroidManifest.xml` auf Branch `block/B7-spikes`.
Vorschlag des Nutzers (2026-12-07) für die B11-Klärung: Ein Grundsockel an Gehen pro Tag (etwa 3000 Schritte) steckt im Basisfaktor und wird abgezogen, nur der Rest zählt als zusätzliche Aktivität. Anmerkung Opus: Der Spike liest nur Sessions (Minuten), keine Schritte. Schritte bräuchten `READ_STEPS`, also eine neue Berechtigung (D-52). Ohne sie entspricht der Vorschlag einem Abzug von Minuten, z. B. 3000 Schritte ≈ 30 min Gehen pro logischem Tag, gezogen von der Summe der Walking-Sessions.

## Ziel
Klassifizierte Sessions (Gehen, Laufen, Radfahren) aus Health Connect werden als `ActivityEntry` übernommen, ohne Doppelzählung ([A5], D-12). **Der Umfang richtet sich nach dem Ergebnis des Spikes 28 (A voll, B reduziert, C Aufgabe entfällt).**

## Umfang
Bedingung: Ist laut Spike 28 Szenario C eingetreten (keine Sessions auf dem Gerät), wird diese Aufgabe nicht umgesetzt und in ROADMAP gestrichen. Bei B beschränkt sich die Typ-Zuordnung auf die tatsächlich gelieferten Typen.
### Enthalten
- `HealthConnectAvailability` (integration-healthconnect): `getSdkStatus` → `Available`, `NeedsInstall`, `NeedsUpdate`, `Unsupported`; Hinweistext nach Plattformmatrix ("Health Connect ist nicht installiert – im Play Store installieren", relevant auf Android 12/13; ab 14 im System). Nicht verfügbar → Funktion deaktiviert und mit einem Satz erklärt.
- Berechtigung `READ_EXERCISE`; Anforderung über `PermissionController.createRequestPermissionResultContract()`, ausgelöst von einem Button "Mit Health Connect verbinden" (Einstellungs-/Aktivitätsbereich). Kein Hintergrundlesen, keine `READ_HEALTH_DATA_IN_BACKGROUND`.
- Manifest nach aktueller Doku (vorab prüfen): `<queries>` für das Health-Connect-Paket, Activity mit `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE` und ab Android 14 das Activity-Alias für `android.intent.action.VIEW_PERMISSION_USAGE` mit Kategorie `HEALTH_PERMISSIONS`; kurzer Datenschutztext (nur lesen, nur lokal, keine Weitergabe).
- `ExerciseTypeMapper` (rein): HC-Typen WALKING, RUNNING, RUNNING_TREADMILL, BIKING, BIKING_STATIONARY → `ActivityType` mit passendem `hcExerciseType`; Varianten werden dem Basistyp zugeordnet; andere Typen ignoriert (D-12).
- `HealthConnectDedupe.plan(incoming: List<HcSession>, existing: List<ActivityEntry>, zone, clock): List<SyncAction>` in core-domain (rein): `Insert`, `UpdateKeepExcluded`, `Skip`. Regeln:
  - logischer Tag aus der Startzeit nach [T1] (Gerätezone via `ZoneProvider`);
  - `externalId` (HC-Metadata-ID) schon vorhanden → keine Neuanlage; Dauer/Tag werden aktualisiert, `excluded` des Nutzers bleibt;
  - neu und am selben logischen Tag existiert ein manueller Eintrag desselben Aktivitätstyps → `Insert(excluded = true)`;
  - sonst `Insert(excluded = false)`.
  - Dauer in ganzen Minuten (gerundet), keine kcal aus HC (D-12); kcal berechnet `ActivityCalculator` per [E4].
- `HealthConnectSync.syncRecent(days = 30)`: liest Sessions, ruft Mapper und Dedupe, schreibt via `ActivityRepository`. Aufgerufen von `:app` bei App-Start/Resume und beim Öffnen des Tagescheck (`DashboardDependencies.syncExternalActivities`). Kein WorkManager (D-10).
- Anzeige in feature-activity: Quelle "Health Connect" je Eintrag, Hinweis "möglicherweise doppelt" abgeleitet aus Regel (HC-Eintrag und manueller Eintrag desselben Typs am Tag, keine zusätzliche Speicherung). Schalter "Zählt mit / ausgeschlossen" setzt `excluded` über `ActivityRepository`; Bilanz rechnet automatisch neu ([T4]).
### Ausdrücklich nicht enthalten
- Schritte, Grundumsatz, Gesamtkalorien, Herzfrequenz, Schreiben nach HC, HC-Gewicht, Löschen lokaler Einträge, die in HC verschwunden sind (vorgeschlagen: bleiben bestehen und sind manuell löschbar).

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/activity/HealthConnectDedupe.kt (+ Test)
- integration-healthconnect/src/main/kotlin/de/apps/kilocoach/healthconnect/HealthConnectAvailability.kt, ExerciseTypeMapper.kt, HealthConnectSync.kt, HcSessionReader.kt, PermissionRationaleActivity.kt
- integration-healthconnect/src/main/AndroidManifest.xml, README.md, src/test/kotlin/… (Mapper, Fake-Reader)
- feature-activity/src/main/kotlin/de/apps/kilocoach/activity/ActivityListScreen.kt (Quelle, Schalter), strings.xml, README.md
- feature-dashboard/…/DashboardDependencies.kt (Sync-Hook); app/…/AppContainer.kt

## Abhängigkeiten
- 14: `ActivityType`, `ActivityRepository`, Aktivitätsliste. 28: Ergebnis (Umfang A/B/C). 01: Zeit. READMEs: core-domain, feature-activity, integration-healthconnect.

## Akzeptanzkriterien
1. [ ] Nicht verfügbares Health Connect führt nie zum Absturz, sondern zu einem erklärten, deaktivierten Zustand.
2. [ ] Ohne Berechtigung werden keine Daten gelesen; Verweigerung zeigt Hinweis.
3. [ ] Nur Gehen, Laufen, Radfahren (inkl. Varianten) werden übernommen; HC-Kalorien werden nie verwendet.
4. [ ] Tageszuordnung folgt [T1] nach Startzeit (siehe Tests, inkl. 03:00-Grenze).
5. [ ] Mehrfaches Synchronisieren erzeugt keine Duplikate; `excluded` des Nutzers bleibt erhalten.
6. [ ] HC-Eintrag wird bei gleichem manuellem Typ am Tag mit `excluded = true` angelegt; Umschalten wirkt auf die Bilanz.
7. [ ] Quelle ist je Eintrag sichtbar. `scripts/check.sh` grün.

## Testfälle
Automatisiert (Zone Europe/Berlin, Fakes):
- Start 2026-12-04T01:30+01:00 → logischer Tag 2026-12-03; Start 03:00 → 2026-12-04; 02:59 → Vortag.
- Mapper: WALKING → Gehen; RUNNING_TREADMILL → Joggen; BIKING_STATIONARY → Radfahren; YOGA → ignoriert.
- Dedupe: leerer Bestand, Session Walking 45 min → `Insert(excluded=false)`. Gleiche Session erneut → `Skip`/`UpdateKeepExcluded`, kein zweiter Eintrag.
- Bestand: manueller Walking-Eintrag am selben Tag, neue HC-Walking-Session → `Insert(excluded=true)`. Manueller Radfahren-Eintrag + HC-Walking → `excluded=false`.
- Nutzer hat HC-Eintrag auf `excluded=true` gesetzt, Sync liefert dieselbe Session mit Dauer 50 statt 45 → Dauer 50, `excluded` bleibt true.
- Kcal-Beispiel mit Testwerten: MET 3,5, 80 kg (BMR 1730), 45 min → (3,5 − 1)·1730/24·0,75 = 135,16 kcal (D-54) (Rechnung über `ActivityCalculator`, hier nur Integrationskontrolle).
- Dauer 44 min 40 s → 45 min.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro = Android 17 mit System-HC; Emulator API 31 ohne HC; Emulator API 34 optional)
1. Emulator API 31: Aktivitätsbereich zeigt "Health Connect ist nicht installiert …", Button deaktiviert.
2. Pixel: "Mit Health Connect verbinden" → Systemdialog → erlauben → Hinweis "verbunden".
3. Spaziergang aufzeichnen (Fitness-App laut Spike 28), App öffnen → Eintrag "Gehen, Quelle Health Connect" am richtigen Tag mit plausibler kcal.
4. Manuell "Gehen 30 min" am selben Tag anlegen, danach erneut Sync → HC-Eintrag erscheint ausgeschlossen mit Hinweis "möglicherweise doppelt"; Schalter einschalten → Bilanz ändert sich.
5. Sync mehrfach auslösen (App wechseln) → keine Duplikate.
6. Berechtigung in den HC-Einstellungen entziehen → App zeigt Hinweis, kein Absturz.
7. Datenschutz-/Berechtigungsbildschirm in den HC-Einstellungen: App-Eintrag mit Erklärtext vorhanden.

## Risiken
- Automatisch erkannte Alltagswege stecken schon im Basisfaktor (Q-5). Je nach Ergebnis von Spike 28 eine Mindestdauer oder einen Filter nach `recordingMethod` festlegen, bevor umgesetzt wird.
- Sessions aus mehreren Apps können dieselbe Aktivität doppelt melden; hier nur Dedupe per `externalId` und manuellem Typ (D-12).
- `ActivityEntry` hat kein Feld für die Quell-App oder einen Vermerk; Anzeige nur "Health Connect". Soll der App-Name erscheinen, braucht es ein neues Feld (Entscheidung nach Spike 28).
- Radfahren (Kind CYCLING) rechnet sonst über km/Tempo; HC liefert Dauer. Klären, dass `ActivityCalculator` Einträge ohne `distanceKm` über die Dauer rechnet.

## Kontextbedarf
Mittel: READMEs core-domain, feature-activity, integration-healthconnect; [A5], D-12, [T1]; Health-Connect-Doku (Web).

## Agent-Zuschnitt
- Sonnet: Mapper, Dedupe, Sync, Verfügbarkeit, UI-Schalter, Tests.
- Haiku: Manifest nach Doku, strings, README.
- Opus-Review: nur READ_EXERCISE, keine HC-kcal, Dedupe idempotent, `excluded` nie überschrieben, Plattformmatrix (12/13) berücksichtigt, Umfang gemäß Spike.
