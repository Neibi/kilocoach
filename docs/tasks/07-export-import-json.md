# 07 – Daten: JSON-Export/Import (Schema v1, Vorschau, Ersetzen/Zusammenführen, Sicherheits-Backup, Migration, Roundtrip-Test)

## Ziel
Ein `BackupService` in `core-data` exportiert alle Daten (ohne API-Key) als JSON Schema v1, validiert und zeigt eine Vorschau, importiert per „Ersetzen“ oder „Zusammenführen“ (D-11) und sichert vorher automatisch. Kein UI.

## Umfang
### Enthalten
- Interface `BackupService` in `core-domain` (`exportJson(out)`, `preview(input): ImportPreview`, `import(input, mode): ImportResult`) mit `ImportMode` (`REPLACE`, `MERGE`); Implementierung `JsonBackupService` in `core-data`. (`exportCsv` ergänzt Aufgabe 11.)
- DTOs getrennt von Entities (kotlinx.serialization): Wurzel `{ schemaVersion, exportedAt, data { profile, weights, intake, dishes, drinkTypes, activityTypes, activities, dayRecords, settings, settingsPeriods } }`; deterministische Sortierung (nach Datum, dann `id`), Zeitstempel ISO-8601, `encodeDefaults = true`.
- `CURRENT_SCHEMA_VERSION = 1`. `BackupMigrator { fromVersion; migrate(JsonObject): JsonObject }` und `MigrationChain` (Produktivliste leer; ältere Version → Kette bis 1; neuere Version → Fehler „aus neuerer App-Version“).
- Validierung: gültiges JSON, bekannte Version, Pflichtfelder, eindeutige `id`s, kcal ≥ 0, kg > 0, bekannte Enum-Werte; `dishId`/`typeId`, die ins Leere zeigen, werden toleriert (`dishId` → null) und als Warnung gemeldet.
- `ImportPreview(schemaVersion, exportedAt, counts je Typ, dateFrom, dateTo, warnings, needsMigration)`.
- Sicherheits-Backup vor jedem Import nach `files/backups/kilocoach-backup-<yyyyMMdd-HHmmssSSS>.json`, die letzten 5 bleiben.
- „Ersetzen“: alle Tabellen leeren (Room-Transaktion), Import, AppSettings schreiben. „Zusammenführen“: D-11 vollständig (Namensabgleich ohne Groß-/Kleinschreibung für Gerichte, Aktivitätstypen, Getränke; `id`-Umschreibung auf die lokale `id`, damit `dishId`/`typeId` von Einträgen mitgezogen werden; `startDate` = früheres der beiden, D-25).
- `README.md`-Abschnitt „JSON-Schema v1“ (Felder, Beispiel).

### Ausdrücklich nicht enthalten
- Jede UI, SAF, CSV (11). Der API-Key (`SecretStore`) wird nie gelesen.

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/repository/BackupService.kt (Package `repository`, D-70)`, `ImportPreview.kt`
- `core-data/src/main/kotlin/de/apps/kilocoach/data/backup/JsonBackupService.kt`, `dto/BackupDto.kt`, `DtoMapper.kt`, `BackupValidator.kt`, `MigrationChain.kt`, `SafetyBackup.kt`, `MergeEngine.kt`
- `core-data/src/test/kotlin/…/backup/RoundtripTest.kt`, `MergeTest.kt`, `ValidationTest.kt`, `MigrationChainTest.kt`, `SafetyBackupTest.kt`, `NoSecretTest.kt`
- `core-data/README.md`, `core-domain/README.md`

## Abhängigkeiten
- 05 (Room, Repositories), 06 (`SettingsRepository`, `SecretStore`), 04 (Modelle). READMEs: `core-data/README.md`, `core-domain/README.md`.

## Akzeptanzkriterien
1. [ ] Export enthält alle Typen aus [D2]; kein Feld und kein Wert aus dem `SecretStore`.
2. [ ] Roundtrip: Export → Import(REPLACE) in leere DB → erneuter Export ist Byte-identisch (feste Clock für `exportedAt`).
3. [ ] `preview` verändert keine Daten (Test: Datenbestand vorher/nachher gleich).
4. [ ] Ungültige Dateien werden mit verständlichem Fehler (deutscher Text-Key) abgewiesen, ohne Datenänderung und ohne Sicherheits-Backup.
5. [ ] Vor jedem erfolgreichen Import entsteht ein Sicherheits-Backup; nach dem 6. Import existieren genau 5 Dateien, die älteste fehlt.
6. [ ] Merge-Regeln laut Tabelle sind Tests.
7. [ ] Migration: ein Test-Migrator v0 → v1 wird über die Kette angewendet; Datei mit Version 2 wird abgelehnt.
8. [ ] DTOs sind von Entities getrennt (keine Room-Annotationen in DTOs).

## Testfälle (automatisiert, Robolectric + Fakes)
| Eingabe | Erwartung |
|---|---|
| Datenbestand: Profil, 3 Gewichte, 4 Einträge, 2 Gerichte, 2 Aktivitätstypen, 1 Aktivität, 2 DayRecords, 2 Perioden, Settings; Export → leere DB → REPLACE → Export | beide JSON-Strings identisch |
| `SecretStore.put("openrouter","sk-or-SECRET123")` dann Export | JSON enthält `SECRET123` nicht; `aiModelName` ist enthalten |
| Datei mit `schemaVersion: 2` / kein JSON / kcal = −5 / doppelte `id` | Fehler, DB unverändert |
| Vorschau der Roundtrip-Datei | Anzahlen 3/4/2/2/1/2/2, Zeitraum erstes bis letztes Datum, Version 1 |
| Merge: gleiche `id`, Import `updatedAt` neuer / älter / gleich | Import gewinnt / lokal bleibt / lokal bleibt |
| Merge: lokaler Eintrag fehlt im Import | bleibt erhalten; unbekannte Import-`id` kommt hinzu |
| Merge: Gericht „pizza“ lokal, „Pizza“ im Import, andere `id` | ein Gericht; Import-Einträge mit `dishId` zeigen auf lokale `id` |
| Merge: DayRecord gleiches Datum, Import neuer | Import gewinnt; Perioden pro `validFrom` zusammengeführt |
| Merge: `startDate` lokal 06-05, Import 06-01 | 06-01 (D-25) |
| REPLACE auf gefüllter DB | nur Importdaten vorhanden, Seeds sind weg (kommen aus der Datei) |
| 6 Importe nacheinander (Clock +1 s) | 5 Dateien in `backups/` |
| Migrator v0 → v1 (Testdatei mit Feld `meals` statt `intake`) | nach Kette gültig, Vorschau `needsMigration = true` |

## Risiken
- Room (atomar) und DataStore (AppSettings) lassen sich nicht in einer Transaktion schreiben: Reihenfolge Room zuerst, Settings zuletzt; bei Abbruch bleibt das Sicherheits-Backup.
- Große Dateien: Streaming statt kompletter String im Speicher ist möglich, aber nicht nötig (private Datenmenge).
- Merge-Gleichstand bei `updatedAt` ist in D-11 nicht geregelt: lokal gewinnt (Opus bestätigt).
- Aufgabe 05 hat keine Fremdschlüssel; Warnungen für Waisen sind daher Pflicht.

## Kontextbedarf
Mittel: [D2], [D4], D-11, D-14, D-25, ARCHITECTURE „Datenmodell“; `core-data/README.md`.

## Agent-Zuschnitt
- **Sonnet:** gesamte Implementierung und Tests.
- **Haiku:** DTO-Boilerplate nach Modelltabelle, README-Schemabeispiel, Testlauf mit Fehlerzusammenfassung.
- **Opus-Review:** Merge-Regeln gegen D-11 Zeile für Zeile; Roundtrip wirklich ohne Auslassungen (Test zählt Felder); kein Pfad liest den SecretStore; ID-Umschreibung bei Namensabgleich korrekt.
