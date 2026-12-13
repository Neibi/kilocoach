# 45 – Aktivitäten: nur noch MET, Hallensport entfällt, Erklärtext (Room v10)

## Klärung (2026-12-13, D-113)
- Nutzer: Alle Aktivitätstypen rechnen mit MET, Eingabe ist die Dauer in Minuten. Unterschiedliche Intensitäten legt der Nutzer als eigene Typen an (z. B. „Radfahren 20 km/h“ MET 8, „Radfahren 30 km/h“ MET 12).
- Nutzer: „Hallensport“ (kcal pro Stunde) fliegt raus. Nutzer hat keine Einträge damit.
- Nutzer: Im Dialog „Neuer Typ“ (und „Typ bearbeiten“) steht ein kurzer Erklärtext, sinngemäß: „Ermittle für deine Sportart in der passenden Intensität das metabolische Äquivalent (MET) und trage es hier ein. Die App berechnet daraus mit deinem Profil und der Dauer den Kalorienverbrauch.“ (Opus: in Du-Form wie alle App-Texte, Sonnet darf glätten.)
- Opus (nicht gefragt): `ActivityKind` und die Felder `defaultKm`, `avgSpeedKmh`, `kcalPerHour` entfallen im Domain-Modell, ebenso die km-Eingabe im Eintrag-Dialog und `ActivityCalculator.cyclingDurationMin`/`hallSportNetKcal` samt Konstanten (`DEFAULT_CYCLING_*`), soweit nichts anderes sie nutzt. Das Seed „Radfahren“ wird ein MET-Typ „Radfahren 20 km/h“ mit MET 8.0 (Compendium 01030 entspricht ca. 19–22 km/h); vorhandene Radeinträge rechnen weiter über ihre gespeicherte Dauer, ihr gespeichertes `distanceKm` bleibt und wird in der Liste weiter angezeigt (das Eintragsfeld wird nur nicht mehr neu gefüllt). Migration 9→10: Typ Hallensport (Seed-UUID `…0004`) löschen, falls keine Einträge ihn nutzen; sonst `kind` auf MET mit `met = NULL` (Erfassung gesperrt, bis der Nutzer einen MET einträgt, `isEntryBlocked`). Alle übrigen Typen mit `kind != 'MET'` werden MET. Radfahren-Seed wird nur umbenannt, wenn der Name noch „Radfahren“ ist. Die Spalten dürfen in der Tabelle bleiben (kein Tabellenumbau), sie werden nur nicht mehr gelesen. Wenn das Entfernen aus der Entity zu viel Migrationscode kostet, bleiben sie in der Entity und fallen nur im Domain-Mapping weg (Sonnet entscheidet nach Aufwand). JSON-Import älterer Backups: `kind` CYCLING → MET, KCAL_PER_HOUR → MET mit `met = null`, Zusatzfelder ignorieren. CSV `aktivitaeten.csv`: Spalte km für alte Einträge bleibt, typbezogene Spalten nur, wenn es sie gibt (prüfen).

## Umfang
### Enthalten
- core-domain: `ActivityType` (Name, MET, hcExerciseType), `ActivityEnergy`, `ActivityValidator`, `AddActivityEntry`, `ActivityCalculator`, `EnergyConstants`, `ActivityTypeSeeds` (Gehen, Joggen, Radfahren 20 km/h); Tests anpassen, nicht mehr gültige Tests löschen.
- core-data: Entity/Converter/Mapper, Room **v10** mit Migration 9→10 und Migrationstest (Hallensport ohne/mit Einträgen, Radfahren umbenannt/schon umbenannt), `ActivitySeeder`, DtoMapper (Import alter Arten), CsvExporter.
- feature-activity: `ActivityTypeEditor` (nur Name + MET + Erklärtext), `ActivityTypeList` (Zeile „MET x“), `ActivityTypeViewModel`, `ActivityFields`/`ActivityEntryDialog` (nur Typ + Minuten), `ActivityViewModel`; ungenutzte Strings entfernen.
- feature-dashboard: nur Tests anpassen, falls sie Arten nutzen.
- Docs: PROJECT [A2]/[A3] als durch D-113 ersetzt markieren (nur kurzer Vermerk).
### Ausdrücklich nicht enthalten
- MET-Katalog in der App, Vorschläge für MET-Werte, Änderungen am Schritte-Import (Gehen bleibt MET 3.8, D-96).

## Akzeptanzkriterien
1. [ ] „Neuer Typ“ zeigt Name, MET und den Erklärtext; gespeicherte Typen zeigen „MET x“.
2. [ ] Ein Eintrag fragt nur Typ und Minuten ab, kcal = Profil × MET × Dauer wie bisher.
3. [ ] Nach dem Update ist Hallensport weg (ohne Einträge), Radfahren heißt „Radfahren 20 km/h“ mit MET 8, alte Radeinträge haben unveränderte kcal.
4. [ ] Neuinstallation: Gehen, Joggen, Radfahren 20 km/h.
5. [ ] Import eines alten Backups mit Rad/Hallensport funktioniert.
6. [ ] Kopfkommentare (D-53), READMEs (core-domain, core-data, feature-activity), `scripts/check.sh` grün.
