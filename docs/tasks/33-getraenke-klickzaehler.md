# 33 – Getränke: Klickzähler je Menge (Domain + Daten)

## Klärung (2026-12-09, D-101/D-102)
- Nutzer: Jeder Mengen-Knopf zeigt dauerhaft je Tag, wie oft er für dieses Getränk getippt wurde („+0,5 l ×2“; bei 0 ohne Zähler). Datenfeld vom Nutzer freigegeben (D-52).
- Opus: Neues Feld am Getränke-`IntakeEntry`, Map ml → Anzahl. Liter bleiben die Wahrheit für kcal. Die Zähler-Logik ist eine reine Funktion in `core-domain` (`DrinkTapCounts`). Anzeige und Verdrahtung kommen in Aufgabe 34; diese Aufgabe hat keine sichtbare Änderung und keinen Nutzertest.

## Ziel
Daten und Logik für den Klickzähler: Feld, Speicherung, Migration, Export/Import, Rückgängig/Zurücksetzen/Löschen.

## Umfang
### Enthalten
- core-domain, neu `domain/intake/DrinkTapCounts.kt` (Kopfkommentar D-53):
  - `typealias`/Wrapper für `Map<Int, Int>` (ml → Anzahl, nur Anzahl ≥ 1).
  - `add(counts, ml): Map<Int, Int>` erhöht um 1.
  - `normalize(raw): Map<Int, Int>` entfernt Einträge mit Anzahl ≤ 0 und ml ≤ 0, Anzahl höchstens 999.
  - `count(counts, ml): Int`.
- `IntakeEntry` bekommt `val drinkTaps: Map<Int, Int> = emptyMap()` (nur für `DRINK`, sonst leer). KDoc: „Zähler je Menge in ml, Liter bleiben maßgeblich für kcal“.
- `SaveDrinks.invoke(date, litersByType, tapsByType: Map<String, Map<Int, Int>> = emptyMap())`: Typen mit Eintrag in `tapsByType` bekommen genau diese Zähler (normalisiert); Typen ohne Eintrag dort behalten die vorhandenen Zähler des bestehenden Eintrags. Liter ≤ 0 oder `null` löscht den Eintrag samt Zähler (Zurücksetzen und Löschen leeren ihn).
- core-data:
  - `KilocoachDatabase` Version 5 → 6, `MIGRATION_5_6`: `ALTER TABLE intake_entry ADD COLUMN drinkTaps TEXT` (NULL = leer, bestehende Zeilen bleiben ohne Zähler); in `build(...)` registrieren; Schema-JSON unter `core-data/schemas/.../6.json` wird vom Build erzeugt und mit eingecheckt.
  - `IntakeEntryEntity.drinkTaps: String?` mit Codec im Stil der Composition-Spalte (`CompositionCodec`): Text `"330:2,500:1"`, leere Map = `null`. Mapper in `Mappers.kt` in beide Richtungen.
  - Export/Import: `BackupDto` (IntakeEntry-DTO, Zeile um `liters`) bekommt `drinkTaps: Map<String, Int>? = null` (JSON-Schlüssel sind Strings); `DtoMapper` wandelt und validiert (ml > 0, Anzahl 1..999, sonst bereinigen statt abbrechen, wie bei `amountsMl`). Dateien ohne Feld ergeben leer; die Schema-Version der Datei bleibt 1.
  - Nicht im CSV (`CsvExporter` unverändert).
  - `MergeEngine`: Zähler gehen mit dem Eintrag (neuere Version gewinnt, kein Summieren).
- README core-domain und core-data, `docs/ARCHITECTURE.md` nur falls dort das Schema aufgelistet ist.
### Ausdrücklich nicht enthalten
- UI, Anzeige der Zähler, ViewModel-Änderungen (Aufgabe 34).

## Betroffene Module und Dateien
- core-domain: `domain/intake/DrinkTapCounts.kt` (neu), `SaveDrinks.kt`, `model/IntakeEntry.kt`; Tests `DrinkTapCountsTest.kt` (neu), `DrinksTest.kt`
- core-data: `db/KilocoachDatabase.kt`, `db/entity/Entities.kt`, `mapper/Mappers.kt`, `backup/dto/BackupDto.kt`, `backup/DtoMapper.kt`, `backup/MergeEngine.kt` (prüfen), neu `codec/DrinkTapsCodec.kt`; Tests `MigrationTest`, `RoundtripTest`, `ValidationTest`, `MapperTest`, `RoomRepositoriesTest`, neu `DrinkTapsCodecTest`

## Abhängigkeiten
- 17 (Getränke), 07 (Export). READMEs: core-domain, core-data.

## Akzeptanzkriterien
1. [ ] `IntakeEntry.drinkTaps` existiert, Standard leer; Room-Version 6 mit Migration, bestehende Einträge bleiben erhalten und zeigen keinen Zähler.
2. [ ] `SaveDrinks` speichert Zähler mit; Liter ≤ 0 löscht Eintrag und Zähler; nicht genannte Typen behalten ihre Zähler.
3. [ ] JSON-Export enthält `drinkTaps`; Import alter Dateien ohne das Feld funktioniert; unzulässige Werte werden bereinigt; CSV unverändert.
4. [ ] Roundtrip Export → Import erhält die Zähler.
5. [ ] Kopfkommentare (D-53), READMEs, `scripts/check.sh` grün.

## Testfälle
Automatisiert:
- `DrinkTapCounts.add(leer, 500)` → {500:1}; erneut → {500:2}; `add({500:2}, 330)` → {330:1, 500:2}.
- `normalize({500:0, 330:-1, 0:3, 200:1000})` → {200:999}.
- `SaveDrinks`: Cola 0,5 l mit {500:1}, dann 1,0 l mit {500:2} (kcal 420: 210 → 420); Liter 0 → Eintrag weg; Eintrag mit Liter 0,5 ohne `tapsByType` behält {500:1}.
- Altbestand: Eintrag aus Version 5 migriert, `drinkTaps` leer; DAO schreibt und liest {330:2, 500:1} zurück.
- Codec: `{330:2, 500:1}` ↔ `"330:2,500:1"`; `null`/leer/Müll („abc“, „330:x“) → leer.
- Export/Import: Roundtrip mit {500:2}; Datei ohne Feld → leer; `{"500": 0, "-1": 3, "x": 1}` → leer (bereinigt).
- Merge: gleicher Eintrag lokal {500:1}, Datei neuer {500:3} → {500:3}.

Manuelle Prüfung: keine (kein sichtbarer Effekt; Prüfung mit Aufgabe 34).

## Risiken
- Das Kürzel `"ml:Anzahl"` in einer Text-Spalte ist ohne Index nicht abfragbar; das wird auch nicht gebraucht.
- Kappung bei 10 l (D-78): ein Tipp, der wegen des Deckels keine Liter ändert, soll den Zähler nicht erhöhen (Entscheidung in 34: ViewModel prüft `neu > alt`).
- Room exportiert das Schema-JSON; die Datei muss eingecheckt werden, sonst schlägt der Migrationstest fehl.

## Kontextbedarf
Klein: README core-data (Backup, Migrationen), `DrinksTest`, `CompositionBackupTest` als Vorlage.

## Agent-Zuschnitt
- Sonnet: Domain, Entity, Migration, Codec, DTO, Tests.
- Haiku: READMEs.
- Opus-Review: Altbestand und Altdateien bleiben lesbar, kein Zähler im CSV, keine Änderung an kcal-Berechnung.
