# 11 – Export/Import-UI und CSV-Export

## Klärung (2026-12-06, D-79)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Eine vierte Datei `aktivitaeten.csv` kommt dazu: `Datum;Aktivität;Dauer_min;kcal` (kcal netto über `ActivityEnergy.netKcal`, ganze Zahl). `tage.csv` bekommt nach `Zufuhr_kcal` die Spalte `Aktivität_kcal`. Das ZIP enthält genau vier Dateien. Tests und Akzeptanzkriterium 3 gelten entsprechend.
- Getränke stehen als normale Einträge in `mahlzeiten.csv` (Quelle „Getränk“).
- Die neuen Einstellungen aus Aufgabe 18 (Push an/aus, Uhrzeit) gehören zum JSON-Export. Dateien ohne diese Felder nutzen den Standard (an, 22:00), die Schema-Version bleibt 1 (wie `amountsMl`, D-78).

## Ziel
Der Daten-Abschnitt der Einstellungen bietet JSON-Export, JSON-Import mit Vorschau und Moduswahl sowie CSV-Export. Der `BackupService` aus 07 wird um `exportCsv` erweitert (in 07 auskommentiert vorbereitet). Fehler und Warnungen kommen als Codes (`BackupErrorCode`, `BackupWarningCode`) und werden hier auf deutsche Texte in `strings.xml` abgebildet (D-70).

## Umfang
### Enthalten
- `BackupService.exportCsv(out)` im Interface (`core-domain`) und `CsvExporter` in `core-data` (D-27): ZIP mit `tage.csv`, `mahlzeiten.csv`, `gewichte.csv`; UTF-8 mit BOM je Datei, Trennzeichen `;`, Dezimalkomma, Datum `dd.MM.yyyy`, Zeit `HH:mm` (Gerätezone), Felder mit `;`, `"` oder Zeilenumbruch in Anführungszeichen (verdoppelte `"`).
- Spalten: `tage.csv`: `Datum;Status;Zufuhr_kcal;TDEE_kcal;Bilanz_kcal;Trendgewicht_kg` (aus `ObserveDaySummaries`, Statustext OFFEN/ABGESCHLOSSEN/UNGÜLTIG, ab Starttag bis heute); `mahlzeiten.csv`: `Datum;Uhrzeit;Name;kcal;Quelle`; `gewichte.csv`: `Datum;Uhrzeit;Gewicht_kg`.
- UI im Daten-Abschnitt (`feature-profile`, Slot aus 10): Buttons „Daten exportieren (JSON)“, „Daten importieren“, „Tabellen exportieren (CSV)“; SAF `CreateDocument` (Vorschlagsname `kilocoach-backup-2026-12-03.json` bzw. `kilocoach-export-2026-12-03.zip`) und `OpenDocument`; Vorschau-Dialog (Version, Zeitraum, Anzahl je Typ, Warnungen), Moduswahl „Ersetzen“ (mit deutlicher Warnung, „Sicherheits-Backup wird angelegt“) oder „Zusammenführen“, Ergebnisdialog (hinzugefügt/aktualisiert/unverändert), verständliche Fehlertexte.
- `ProfileDependencies` erhält `BackupService`; `:app` verdrahtet.

### Ausdrücklich nicht enthalten
- Automatische Backups, Cloud, Teilen-Intent, Import von CSV.
- Neue Export-Felder oder Schemaänderung (v1 bleibt).

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/repository/BackupService.kt` (auskommentiertes `exportCsv` aktivieren, D-70)
- `core-data/src/main/kotlin/de/apps/kilocoach/data/backup/CsvExporter.kt`, `CsvFormat.kt`; Test `core-data/src/test/…/backup/CsvExporterTest.kt`
- `feature-profile/src/main/kotlin/de/apps/kilocoach/profile/settings/DataSection.kt`, `DataViewModel.kt`, `ImportPreviewDialog.kt`; `strings.xml`; Test `DataViewModelTest.kt`
- `app/…/AppContainer.kt`, READMEs `core-data`, `core-domain`, `feature-profile`

## Abhängigkeiten
- 07 (BackupService), 10 (Einstellungsscreen mit Daten-Slot). READMEs: `core-data/README.md`, `feature-profile/README.md`.

## Akzeptanzkriterien
1. [ ] Alle drei CSV-Dateien beginnen mit den Bytes `EF BB BF`.
2. [ ] Dezimalwerte nutzen Komma (`80,5`), Ganzzahlen kein Tausenderpunkt.
3. [ ] Das ZIP enthält genau die drei Dateien mit diesen Namen.
4. [ ] Import startet nie ohne Vorschau und Bestätigung; Abbruch ändert nichts.
5. [ ] „Ersetzen“ zeigt eine Warnung, die den Datenverlust und das Sicherheits-Backup nennt.
6. [ ] Fehler (ungültige Datei, neuere Version) erscheinen als lesbarer Dialog ohne Absturz.
7. [ ] Kein Speicher-Recht im Manifest (SAF).
8. [ ] Der API-Key ist in keiner Ausgabedatei enthalten.

## Testfälle
Automatisiert (`CsvExporterTest`):
| Eingabe | Erwartung |
|---|---|
| Gewicht 80,5 kg, 2026-06-01 07:30 (Berlin) | Zeile `01.06.2026;07:30;80,5` in `gewichte.csv` |
| Mahlzeit „Pizza; groß“ 700 kcal | Zeile `01.06.2026;12:15;"Pizza; groß";700;Manuell` |
| Name mit `"`: `Das "Beste"` | `"Das ""Beste"""` |
| Tag 06-01 CLOSED, Zufuhr 1900, TDEE 2328 | `01.06.2026;ABGESCHLOSSEN;1900;2328;-428;80,0` (Bilanz mit ASCII-Minus) |
| Leere Datenbank | drei Dateien mit nur Kopfzeile |
| ZIP-Einträge | exakt `tage.csv`, `mahlzeiten.csv`, `gewichte.csv` |
`DataViewModelTest` (Fake-Service): Vorschau → Moduswahl → Ergebnis; Fehlerpfad zeigt Fehlertext; Abbruch ruft `import` nicht auf.

### Manuelle Prüfung durch Nutzer
Gerät: Pixel 11 Pro (Android 17), Emulator API 31; Windows-PC mit Excel.
1. Einstellungen → Daten exportieren → Dateiauswahl erscheint, Ziel „Downloads“ → Datei existiert, Größe > 0.
2. Profil bearbeiten (Größe 181 statt 180), dann „Daten importieren“ → Datei wählen → Vorschau zeigt Version 1 und Anzahlen → „Ersetzen“ → Bestätigen → Ergebnisdialog; Profil zeigt wieder 180 cm.
3. Gleiche Datei mit „Zusammenführen“ → Ergebnis „0 hinzugefügt“, keine Duplikate.
4. Eine beliebige Textdatei als Import wählen → Fehlerdialog, Daten unverändert.
5. CSV exportieren, ZIP auf dem PC öffnen, `gewichte.csv` in Excel (de-DE) per Doppelklick → Spalten getrennt, „80,5“ als Zahl, Umlaute korrekt.

## Risiken
- Excel erkennt BOM-UTF-8 nur bei Doppelklick, nicht über „Daten importieren“-Assistent; für das Ziel [D3] ausreichend.
- Zellen mit führendem `=`/`+`/`@` können in Excel als Formel interpretiert werden; bewusst nicht behandelt (eigene Daten), in README erwähnt.
- SAF-Verhalten ist geräte- und Providerabhängig, deshalb Nutzerprüfung.

## Kontextbedarf
Klein: [D2]–[D4], D-11, D-27, `core-data/README.md`, `feature-profile/README.md`.

## Agent-Zuschnitt
- **Sonnet:** `CsvExporter`, ViewModel, Dialoge, Tests.
- **Haiku:** Strings, README, Testdaten-Boilerplate.
- **Opus-Review:** BOM wirklich je Datei; Statuswerte nicht doppelt definiert (Mapping nutzt `DayStatus`); Warntext Ersetzen; kein Feature importiert `core-data`.
