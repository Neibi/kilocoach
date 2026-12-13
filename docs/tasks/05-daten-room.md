# 05 – Daten: Room-Schema, DAOs, Repositories

## Ziel
`core-data` speichert alle Modelle (außer `AppSettings`) in Room und implementiert die Repository-Interfaces aus 04. Schema wird exportiert und mit Robolectric auf der JVM getestet.

## Umfang
### Enthalten
- `KilocoachDatabase` (`exportSchema = true`, Schemas nach `core-data/schemas/`, KSP-Argument `room.schemaLocation`).
- Entities: `ProfileEntity`, `WeightEntity`, `IntakeEntryEntity`, `DishEntity`, `DrinkTypeEntity`, `ActivityTypeEntity`, `ActivityEntryEntity`, `DayRecordEntity` (eindeutiger Index auf `logicalDate`), `SettingsPeriodEntity` (eindeutiger Index auf `validFrom`; nur Tabelle und DAO, Repository folgt in 06, damit 05 und 06 die DB-Klasse nicht beide ändern).
- `Converters`: `LogicalDate` ↔ ISO-String (lexikografisch sortierbar), `Instant` ↔ Epoch-Millis, Enums ↔ Name. Indizes auf `logicalDate` (Gewichte, Einträge, Aktivitäten).
- DAOs mit `Flow`-Abfragen (`observeDay`, `observeRange`, `observeAll`), `upsert`, `delete`. Dish-Abfrage sortiert `lastUsedAt` absteigend (NULL zuletzt), dann Name.
- Mapper Entity ↔ Domain (`toDomain`/`toEntity`), Repository-Implementierungen (`Room*Repository`) für Profile, Weight, Intake, Dish, DrinkType, ActivityType, Activity, Day. `setClosed` legt bei Bedarf einen `DayRecord` mit neuer UUID an und setzt `closedAt` über `Clock`.
- Seed-Mechanismus: `DatabaseSeeder`-Interface und `RoomDatabase.Callback.onCreate`, der registrierte Seeder aufruft. Ohne fachliche Daten (Getränke D-18 kommen in 17, Aktivitätstypen D-19 in 14).
- `README.md` von `core-data`.

### Ausdrücklich nicht enthalten
- `AppSettings`, `SettingsRepository`, `SecretStore` (06); Export/Import (07).
- Seed-Inhalte, Fremdschlüssel-Constraints (Import-Reihenfolge und Merge, D-11, bleiben einfach), Datenbankmigrationen (noch kein veröffentlichter Stand, Version bleibt 1).

## Betroffene Module und Dateien
- `core-data/build.gradle.kts` (KSP, Room, Robolectric)
- `core-data/src/main/kotlin/de/apps/kilocoach/data/db/KilocoachDatabase.kt`, `Converters.kt`, `entity/*.kt`, `dao/*.kt`, `DatabaseSeeder.kt`
- `core-data/src/main/kotlin/de/apps/kilocoach/data/repository/Room*Repository.kt`, `…/data/mapper/*.kt`
- `core-data/src/test/kotlin/de/apps/kilocoach/data/db/*DaoTest.kt`, `…/repository/RoomRepositoriesTest.kt`, `MapperTest.kt`
- `core-data/schemas/de.apps.kilocoach.data.db.KilocoachDatabase/1.json`, `core-data/README.md`

## Abhängigkeiten
- 04 (Modelle, Repository-Interfaces, `Clock`). READMEs: `core-domain/README.md`.

## Akzeptanzkriterien
1. [ ] Alle acht Repository-Interfaces aus 04 (außer Settings/Secret) sind implementiert.
2. [ ] Schema-JSON wird erzeugt und ist im Repo (kein Build-Verzeichnis-Pfad).
3. [ ] Abgeleitete Werte (BMR, TDEE, Aktivitäts-kcal, Status) kommen in keiner Tabelle vor.
4. [ ] Jede Entity hat `id` (UUID-String, Primärschlüssel) und `updatedAt`.
5. [ ] Mapper-Test: jedes Modell überlebt `toEntity().toDomain()` mit allen nullbaren Feldern gesetzt und leer.
6. [ ] Alle DAO-Tests unten sind grün (Robolectric, In-Memory-DB).
7. [ ] `DatabaseSeeder` wird beim Anlegen genau einmal aufgerufen (Test mit Test-Seeder).
8. [ ] `core-data` importiert nichts aus `feature-*`.

## Testfälle (automatisiert)
| Eingabe | Erwartung |
|---|---|
| Intake-Einträge mit `logicalDate` 06-01 (2×) und 06-02; `observeDay(06-01)` | genau 2, nach `timestamp` aufsteigend |
| `observeRange(06-01, 06-02)` | alle 3 |
| `upsert` zweimal mit gleicher `id`, anderer kcal | 1 Zeile, neue kcal |
| `delete(id)` | Flow emittiert Liste ohne Eintrag |
| Eintrag 02:30 Berlin am 06-02 mit explizitem `logicalDate = 06-01` | bleibt bei 06-01 (Quelle der Wahrheit) |
| Dishes: A (lastUsedAt 10:00), B (null), C (lastUsedAt 12:00), D (null, Name vor B) | Reihenfolge C, A, D, B |
| `setClosed(06-01, true)` danach `(06-01, false)` | `closed` true/false, `closedAt` gesetzt/null, weiterhin 1 Zeile |
| zweites `ProfileRepository.save` | weiterhin genau ein Profil |
| Gewichte `observeAll` | aufsteigend nach `logicalDate`, dann `timestamp` |
| Zwei Perioden mit gleichem `validFrom` einfügen | zweite ersetzt die erste (eindeutiger Index, `REPLACE`) |
| `ActivityEntry` mit `externalId = null` und gesetzt | beide lesbar, `excluded` bleibt erhalten |

## Risiken
- Room/KSP mit AGP 9 (integriertes Kotlin): Plugin-Kombination früh in 00 geprüft; hier `kapt` nicht verwenden.
- Löschen eines `ActivityType`, auf den Einträge zeigen, ist in den Docs nicht geregelt. Hier kein Löschschutz; Aufgabe 14 legt das Verhalten fest (Vorschlag: Löschen blockieren, solange Einträge existieren).
- Schema ändert sich noch (06 ergänzt nichts an der DB): Version 1 bleibt bis zum ersten echten Gerätestand.

## Kontextbedarf
Mittel: ARCHITECTURE „Datenmodell“ und „Schnittstellen“, D-6, D-7, D-11 (nur wegen Index/Merge), `core-domain/README.md`. Keine UI-Module.

## Agent-Zuschnitt
- **Sonnet:** Entities, DAOs, Mapper, Repositories, Tests.
- **Haiku:** Entity-/Mapper-Boilerplate nach Modelltabelle, Schema-Datei einchecken, `:core-data:testDebugUnitTest` ausführen und kurz berichten.
- **Opus-Review:** Keine abgeleiteten Spalten; Indizes passen zu den Abfragen; Seeder läuft nicht doppelt; Flows nutzen `distinctUntilChanged`-freundliche Typen; READMEs aktuell.
