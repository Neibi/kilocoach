# 14 – Aktivitäten (Typenliste, MET-Seeds, Rad km/Tempo, Hallensport, erfassen)

## Klärung (2026-12-06, D-75)
Diese Punkte gehen dem Rest der Datei vor.
- **Nutzerentscheidung:** Die Startliste enthält nur Gehen, Joggen, Radfahren und Hallensport, keine Alltagsaktivitäten. Weitere Sportarten legt der Nutzer selbst an (Name und MET).
- **Nutzerentscheidung:** Auch die Start-Typen sind bearbeitbar (Name, MET bzw. km und Tempo bzw. kcal/h) und löschbar. Löschen ist blockiert, solange Einträge des Typs existieren, mit Hinweistext (die kcal werden aus dem Typ abgeleitet). Der Seeder läuft nur beim Anlegen der Datenbank, gelöschte Start-Typen kommen also nicht zurück.
- Eigene Typen sind immer MET-Typen. Rad- und kcal/h-Typen gibt es nur als Start-Typ.
- Einträge: Antippen öffnet einen Dialog mit Dauer bzw. km und dem Knopf „Löschen“, danach eine Snackbar mit „Rückgängig“ (wie in 12).
- MET-Werte werden nur für Gehen, Joggen und Radfahren gegen pacompendium.com geprüft. Ist die Seite nicht erreichbar, bleiben sie als „ungeprüft“ markiert.

## Ziel
Der Nutzer pflegt Aktivitätstypen [A1] und erfasst Aktivitäten: Rad mit km und Tempo [A2], Hallensport mit kcal/h [A3], übrige per MET und Dauer. Die kcal werden stets abgeleitet [E4].

## Umfang
### Enthalten
- Seeds nach D-19 als Konstanten in `core-domain/…/seed/ActivityTypeSeeds.kt` (feste UUIDs): Gehen, Joggen, Radfahren (`CYCLING`, `defaultKm = DEFAULT_CYCLING_KM` (12), `avgSpeedKmh = DEFAULT_CYCLING_SPEED_KMH` (20), D-63), Hallensport (`KCAL_PER_HOUR`, `kcalPerHour = null`: Nutzer legt den Wert fest, bis dahin ist die Erfassung gesperrt mit Hinweis) und einige Alltagsaktivitäten (z. B. Gartenarbeit, Treppensteigen). **MET-Werte und Compendium-2024-Codes werden beim Umsetzen gegen pacompendium.com geprüft** und mit Code, Beschreibung und Prüfdatum in `feature-activity/README.md` dokumentiert; ist die Quelle in der Sandbox nicht erreichbar, bleiben die Werte als „ungeprüft“ markiert und der Nutzer prüft sie.
- `ActivitySeeder : DatabaseSeeder` in `core-data` (nutzt den Seed-Mechanismus aus 05), Registrierung im `AppContainer`.
- `feature-activity`: Typenliste (anlegen, bearbeiten, löschen; Löschen blockiert, solange Einträge existieren), Erfassen-Screen (Typ wählen, Datum wie in 12, mehrere Einträge pro Tag [A4]), Tagesliste der Aktivitäten mit Dauer, kcal (Ableitung über `ActivityCalculator` mit Trendgewicht/BMR des Tages aus `DaySummary`) und **Quelle** („Manuell“; später „Health Connect“).
- Rad: km editierbar (Standard `defaultKm`), Dauer = `cyclingDurationMin(km, avgSpeed)` auf ganze Minuten gerundet (`ActivityEntry.durationMin: Int`); Hallensport: Dauer editierbar, kcal-Anzeige netto nach [A3]; MET-Typen: Dauer in Minuten, vorbelegt mit der Dauer des letzten Eintrags dieses Typs (D-62); eigene Typen legt der Nutzer mit Name und MET an.
- Route `ActivityRoute`, erreichbar über Dashboard-Schnellzugriff (15) und „Mehr“.

### Ausdrücklich nicht enthalten
- Health Connect (29), Duplikat-Logik (D-12), Wochen-/Statistikansichten.
- Änderung der Formeln in `core-domain` (nur Aufruf).

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/seed/ActivityTypeSeeds.kt`, `…/activity/ActivityValidator.kt`, `AddActivityEntry.kt`; Tests
- `core-data/src/main/kotlin/de/apps/kilocoach/data/seed/ActivitySeeder.kt`; Test `…/ActivitySeederTest.kt`
- `feature-activity/src/main/kotlin/de/apps/kilocoach/activity/ActivityScreen.kt`, `ActivityViewModel.kt`, `types/ActivityTypeList.kt`, `ActivityTypeEditor.kt`, `ActivityGraph.kt`, `ActivityDependencies.kt`; `strings.xml`
- `feature-activity/README.md` (MET-Tabelle mit Quelle), `core-data/README.md`, `app/…/AppContainer.kt`

## Abhängigkeiten
- 08 (Shell), 05 (Seed-Callback, Repositories), 04 (`ObserveDaySummaries` für Gewicht/BMR), 02 (`ActivityCalculator`). READMEs: `core-domain/README.md`, `core-data/README.md`, `core-ui/README.md`.

## Akzeptanzkriterien
1. [ ] Nach Neuinstallation existieren die Seed-Typen genau einmal.
2. [ ] Jede MET-Seed hat `met ≥ 1`, Code und Quelle in der README (oder ausdrücklich „ungeprüft“).
3. [ ] kcal werden nie gespeichert; die Anzeige ruft `ActivityCalculator` auf und ändert sich bei neuem Trendgewicht.
4. [ ] Rad: 12 km bei 18 km/h ergibt 40 min; bei 15 km 50 min; Seed-Standard 12 km bei 20 km/h ergibt 36 min, 3 km ergeben 9 min; km pro Eintrag änderbar.
5. [ ] Hallensport: Dauer editierbar, Anzeige zeigt Netto-kcal; ohne `kcalPerHour` ist die Erfassung gesperrt und erklärt.
6. [ ] Mehrere Einträge am selben Tag werden alle in `activityKcal` aufsummiert.
7. [ ] Jeder Eintrag zeigt seine Quelle.
8. [ ] Typ mit vorhandenen Einträgen lässt sich nicht löschen (Hinweistext).

## Testfälle
Automatisiert (Beispiel-Typ MET 3,5 bzw. 8,0, unabhängig von den Seed-Werten):
| Eingabe | Erwartung |
|---|---|
| MET 3,5, BMR 1730, 60 min | 2,5 · 72,083 = 180,21 → Anzeige 180 kcal |
| MET 8, BMR 1730, 30 min | 7 · 72,083 · 0,5 = 252,29 → Anzeige 252 kcal |
| Rad, 12 km, 18 km/h, MET 8, BMR 1730 | 40 min, 336,39 → Anzeige 336 kcal |
| Rad 13 km, 18 km/h, BMR 1730 | 43,33 → `durationMin` 43; kcal aus 43 min: 7 · 72,083 · 43/60 = 361,62 → Anzeige 362 |
| Hallensport 500 kcal/h, 45 min, BMR 1730 | 0,75 · (500 − 72,083) = 320,94 → 321 |
| Zwei Einträge am Tag: 252,29 + 336,39 | `activityKcal` 588,68 (ungerundet, D-35); TDEE = 1730 · 1,2 + 588,68 = 2664,68 → 2665 |
| `ActivitySeeder` zweimal ausführen | keine Dubletten (nur beim Create) |
| Seeds: Namen eindeutig, Rad `defaultKm` 12 / 20 km/h, Hallensport `kcalPerHour` null | Test grün |
| Typ mit Einträgen löschen | abgelehnt |

### Manuelle Prüfung durch Nutzer
Gerät: Pixel 11 Pro (Android 17), Emulator API 31.
1. Mehr → Aktivitäten → Liste enthält Gehen, Joggen, Radfahren, Hallensport usw.
2. Radfahren erfassen, Standard 12 km → Anzeige „40 min“ und kcal; auf 15 km ändern → „50 min“.
3. Hallensport erfassen ohne kcal/h → Hinweis „bitte zuerst kcal pro Stunde festlegen“; Wert 500 setzen, 45 min → kcal ≈ BMR-abhängig (bei BMR 1730: 321).
4. Zwei Aktivitäten am selben Tag → Dashboard-TDEE (nach 15) enthält beide.
5. In der README stehende MET-Werte gegen pacompendium.com stichprobenartig vergleichen.

## Risiken
- MET-Werte aus dem Gedächtnis sind fehleranfällig: Pflicht zur Quellenprüfung; ungeprüfte Werte offen kennzeichnen.
- `ActivityType`-Löschregel und der Hallensport-Standard (`kcalPerHour = null`) sind in D-19 offen; beides als D-n festhalten.
- `durationMin` als Ganzzahl rundet Radzeiten; kcal werden aus der gespeicherten Dauer berechnet, damit Anzeige und Bilanz übereinstimmen.

## Kontextbedarf
Mittel: [A1]–[A4], [E4], D-19, D-20, D-15, D-54, `core-domain/README.md`; nur zur Prüfung: pacompendium.com.

## Agent-Zuschnitt
- **Sonnet:** Validator/Use Case, ViewModel, Screens, Seeder, Tests.
- **Haiku:** Seed-Konstanten und UUIDs nach Liste, MET-Recherche-Tabelle in der README, Strings.
- **Opus-Review:** Keine kcal-Formeln außerhalb `ActivityCalculator`; Quellenangaben plausibel; Löschschutz; Hallensport-Sperre; Seeds nur einmal.
