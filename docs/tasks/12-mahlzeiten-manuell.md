# 12 – Mahlzeiten manuell erfassen, Tagesliste, korrigieren/löschen

## Klärung (2026-12-06, D-75)
Diese Punkte gehen dem Rest der Datei vor.
- Löschen geht über den Knopf „Löschen“ im Bearbeiten-Dialog, danach kommt eine Snackbar mit „Rückgängig“. Wischen zum Löschen gibt es nicht.
- Der Umschalter zeigt nur Wege, die es schon gibt. In 12 gibt es also keinen Umschalter, ab 13 zeigt er „Manuell“ und „Liste“. Foto und Barcode erscheinen erst mit 26 bzw. 26b. Kriterium 7 und Prüfschritt 6 sind damit überholt.
- Die Tagesliste zeigt Name und kcal, aber keine Uhrzeit. Bei Nachträgen wäre die Erfassungszeit irreführend.
- Grenzen: höchstens 5000 kcal pro Eintrag, Name höchstens 60 Zeichen.

## Ziel
Der Nutzer erfasst eine Mahlzeit mit Name und kcal in wenigen Eingaben [I1], sieht die Einträge des gewählten logischen Tages und kann sie korrigieren oder löschen [I6]. Vergangene Tage sind wählbar [T4].

## Umfang
### Enthalten
- `core-domain`: `IntakeLimits` (`MAX_KCAL_PER_ENTRY = 5000`, `MAX_NAME_LENGTH = 60`), `IntakeValidator` (Fehlerschlüssel je Feld), Use Case `AddManualIntake(date, name, kcal)` (erzeugt `IntakeEntry` mit UUID, `source = MANUAL`, `timestamp = Clock.now()`, `logicalDate` = gewählter Tag, `updatedAt`).
- `feature-intake`: `IntakeScreen` mit Datumsleiste (Vor/Zurück, Antippen öffnet Datumsauswahl; kein Datum vor `startDate`, D-25; kein Datum nach heute), Eingabefelder Name + kcal (Ganzzahl), Primär-Button „Hinzufügen“ (nach Erfolg Felder leeren, Fokus auf Name), darunter Tagesliste (Name, kcal, Uhrzeit) und Tagessumme; Hinweis „Tag ist abgeschlossen, die Bilanz wird neu berechnet“ bei bereits abgeschlossenen Tagen [T4].
- Bearbeiten (Tippen auf Eintrag → Dialog Name/kcal) und Löschen (mit „Rückgängig“-Snackbar, stellt denselben Eintrag mit gleicher `id` wieder her).
- `InputMode` (`MANUAL`, `LIST`, `PHOTO`, `BARCODE`) als Umschalter vorbereiten: nur `MANUAL` aktiv, die anderen deaktiviert mit einem erklärenden Satz („Gerichteliste folgt“, „Foto folgt“, „Barcode folgt“); Aktivierung in 13, 26 bzw. 26b.
- Route `IntakeRoute(dateIso: String? = null)`; Heute = `ObserveCurrentLogicalDate`.

### Ausdrücklich nicht enthalten
- Gerichteliste (13), Getränke (17), Foto/KI (26), Tagesabschluss (16), Mahlzeitkategorien (D-28), Verschieben eines Eintrags auf einen anderen Tag.

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/intake/IntakeLimits.kt`, `IntakeValidator.kt`, `AddManualIntake.kt`; Tests unter `core-domain/src/test/…/intake/`
- `feature-intake/src/main/kotlin/de/apps/kilocoach/intake/IntakeScreen.kt`, `IntakeViewModel.kt`, `IntakeGraph.kt`, `IntakeDependencies.kt`, `InputModeSwitch.kt`, `EntryEditDialog.kt`; `res/values/strings.xml`
- `feature-intake/src/test/…/IntakeViewModelTest.kt`; `app/…/AppContainer.kt`; READMEs `feature-intake`, `core-domain`

## Abhängigkeiten
- 08 (Shell, `NumberField`, `KcalText`, Routen). 04 (`IntakeRepository`, `DayRepository`), 01 (`ObserveCurrentLogicalDate`). READMEs: `core-ui/README.md`, `core-domain/README.md`.

## Akzeptanzkriterien
1. [ ] Hinzufügen mit gültigem Namen und kcal legt genau einen Eintrag mit explizitem `logicalDate` an und erscheint sofort in der Liste.
2. [ ] Ungültige Eingaben (leerer Name, kcal ≤ 0 oder > 5000, Dezimalzahl) blockieren das Hinzufügen mit Feldmeldung.
3. [ ] Datum wählbar von `startDate` bis heute; ein Eintrag für einen vergangenen Tag bekommt dessen `logicalDate`, aber den Zeitstempel der Erfassung.
4. [ ] Bearbeiten ändert Name/kcal/`updatedAt`, nicht `id`, `timestamp`, `logicalDate`.
5. [ ] Löschen entfernt den Eintrag; „Rückgängig“ stellt ihn unverändert wieder her.
6. [ ] Ein Nachtrag an einem abgeschlossenen Tag lässt den Tag abgeschlossen ([T4], Test mit Fake-`DayRepository`).
7. [ ] Umschalter zeigt vier Wege, nur „Manuell“ ist aktiv, die anderen sind deaktiviert und erklärt.
8. [ ] Kein Feature-Import von anderen Features oder `core-data`.

## Testfälle
Automatisiert:
| Eingabe | Erwartung |
|---|---|
| Name „Quesadilla“, kcal „700“ | gültig; Eintrag (MANUAL, 700) |
| Name „  Apfel  “, kcal „95“ | gespeichert als „Apfel“ |
| Name leer / nur Leerzeichen | Fehler Name |
| kcal „0“ / „−5“ / „5000“ / „5001“ / „700,5“ / „abc“ | Fehler / Fehler / ok / Fehler / Fehler / Fehler |
| Name mit 61 Zeichen | Fehler |
| Heute = 06-10 (Instant 06-11 02:30 Berlin), Hinzufügen ohne Datumswechsel | `logicalDate` = 06-10 |
| Datum 06-08 gewählt, Instant 06-10 19:00 | `logicalDate` = 06-08, `timestamp` = 06-10 19:00 |
| `startDate` 06-01: Zurück ab 06-01 | deaktiviert |
| Zwei Einträge 800 und 1100 | Tagessumme 1900 |
| Löschen + Rückgängig | gleiche `id`, gleiche Werte |
| Tag 06-08 abgeschlossen, Eintrag +300 | `DayRecord.closed` bleibt `true` |

### Manuelle Prüfung durch Nutzer
Gerät: Pixel 11 Pro (Android 17), Emulator API 31.
1. Erfassen → „Quesadilla“, 700 → Hinzufügen → Eintrag erscheint, Felder leer, Tastatur bleibt bedienbar.
2. Dritter Eintrag: insgesamt maximal zwei Eingaben (Name + kcal) plus ein Tipp.
3. Datum auf gestern stellen, Eintrag hinzufügen → erscheint dort, nicht bei heute.
4. Eintrag antippen, kcal ändern → Liste und Summe aktualisieren sich.
5. Eintrag nach links wischen oder löschen → „Rückgängig“ stellt ihn wieder her.
6. „Liste“ und „Foto“ sind sichtbar, aber ausgegraut mit Erklärung.
7. Zwischen 00:00 und 02:59 erfassen (Uhrzeit des Geräts anpassen) → Eintrag landet beim Vortag.

## Risiken
- Wischen zum Löschen kann versehentlich passieren: Rückgängig ist Pflicht.
- Das Limit 5000 kcal ist eine Vorgabe dieser Aufgabe (nicht in PROJECT) und gehört in DECISIONS.
- Für vergangene Tage bildet der Erfassungszeitstempel nicht die Essenszeit ab; für Bilanz und Statistik irrelevant, in CSV sichtbar.
- Datums-Argument als String, weil `LogicalDate` kein Serializable ist.

## Kontextbedarf
Klein: [I1], [I2], [I6], [T1], [T4], D-28, `feature-intake/README.md`, `core-ui/README.md`.

## Agent-Zuschnitt
- **Sonnet:** Validator, Use Case, ViewModel, Screen, Tests.
- **Haiku:** Strings, README, Umschalter-Gerüst.
- **Opus-Review:** `logicalDate` nie aus `LocalDate.now()`; Undo erzeugt keine neue `id`; Modus-Umschalter erweiterbar ohne Umbau; wenig Taps.
