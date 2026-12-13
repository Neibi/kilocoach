# 04a – Domain: Modelle, Repository-Interfaces, Tagesstatus, DaySummary

## Ziel
`core-domain` bekommt alle übrigen Modelle, die Repository-Interfaces, den Tagesstatus, `settingsAt` und den Use Case `ObserveDaySummaries`.
Damit ist jeder einzelne Tag vollständig ohne Android berechenbar. Die Aggregation über Wochen folgt in 04b.

## Umfang
### Enthalten
- Modelle laut ARCHITECTURE: `Profile`, `IntakeEntry` (+`IntakeSource`), `Dish`, `DrinkType`, `ActivityType` (+`ActivityKind`), `ActivityEntry` (+`ActivitySource`, `sourceApp: String?` D-45), `DayRecord`, `SettingsPeriod`, `AppSettings` (`startDate: LogicalDate?`, D-34).
- Repository-Interfaces (ARCHITECTURE) inkl. `SecretStore` und `BackupService` (nur Interface, D-44).
- `DayEvaluator.status(closed, intakeKcal, minIntake): DayStatus` (`OPEN`, `CLOSED`, `INVALID`; [T2]/D-7).
- `DaySummary(date, trendKg, bmr, baseFactor, targetDeficit, activityKcal, tdee, intakeKcal, minIntake, balance, status)`. Bilanz = Zufuhr − TDEE [T5]; Rundung nach D-15/D-35.
- `settingsAt(date, periods): SettingsPeriod?` liefert die Periode mit dem größten `validFrom ≤ date`. Liegt `date` vor der ersten Periode, gilt die früheste; ohne Perioden `null`.
- `ObserveDaySummaries(from, to): Flow<List<DaySummary>>` kombiniert Profil, Gewichte, Einträge, Aktivitäten, Aktivitätstypen, `DayRecord`, Perioden und `startDate`.
  Tage vor `startDate` gibt es nicht (D-25), `excluded`-Aktivitäten zählen nicht, ohne Profil oder Perioden kommt eine leere Liste.
- Fake-Repositories (MutableStateFlow) für Tests, wiederverwendbar in 04b und den Features (`testFixtures` oder `src/testFixtures`, je nach Plugin-Support; sonst in `src/test`).

### Ausdrücklich nicht enthalten
- Wochen- und kumulierte Auswertung (04b), Prognose (22), Slider-Maximum (10), Restbudget (15), Room/DataStore (05, 06).

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/model/*.kt`, `…/domain/repository/*.kt`
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/balance/DayEvaluator.kt`, `DaySummary.kt`, `SettingsHistory.kt`, `ObserveDaySummaries.kt`
- `core-domain/src/test/kotlin/de/apps/kilocoach/domain/balance/*Test.kt`, `…/fake/Fake*Repository.kt`
- `core-domain/README.md`, `core-domain/build.gradle.kts` (coroutines-test)

## Abhängigkeiten
- 01 (Zeit), 02 (`EnergyCalculator`, `ActivityCalculator`, `Sex`), 03 (`WeightTrend`, `WeightMeasurement`). README: `core-domain/README.md`.

## Akzeptanzkriterien
1. [ ] Alle Repository-Interfaces aus ARCHITECTURE liegen in `domain/repository`, mit KDoc und in der README aufgeführt.
2. [ ] Der Status wird nie gespeichert. `DayRecord` hat nur `closed`/`closedAt` (D-7).
3. [ ] `settingsAt` liefert je Tag die damals gültige Periode. Ein späterer Periodenwechsel verändert vergangene `DaySummary` nicht (D-8, Test).
4. [ ] Ein Nachtrag an einem abgeschlossenen Tag bleibt `CLOSED` und ändert die Bilanz im Flow ([T4], Test mit Fake).
5. [ ] Eine Änderung in jeder einzelnen Quelle (Gewicht, Eintrag, Aktivität, Periode, DayRecord) löst eine neue Emission aus (Test).
6. [ ] Alle Tests sind grün, `core-domain` hat keinen Android-Import.

## Testfälle
Profil Mann, Geburtsjahr 1986, 180 cm; Start 2026-06-01, Periode (1.2 / 300).
| Eingabe | Erwartung |
|---|---|
| `status(closed=false, 0, 1530)` | OPEN |
| `status(true, 1530, 1530)` / `(true, 1529, 1530)` / `(true, 0, 1530)` | CLOSED / INVALID / INVALID |
| 06-01: 80,0 kg, Zufuhr 800 + 1100, Aktivität MET 8 · 30 min, closed | trendKg 80, bmr 1730, Aktivität 7 · 1730/24 · 0,5 = 252,29 (D-54), tdee round(2328,29) = 2328, Zufuhr 1900, Bilanz −428, CLOSED |
| 06-02: keine Einträge, offen | tdee 2076, Zufuhr 0, Bilanz −2076, OPEN |
| 06-03: zusätzlich Messung 79,0 an 06-03 | Trend 79,81; bmr = 798,1 + 930 = 1728,1; tdee = round(2073,72) = 2074 |
| Aktivität mit `excluded = true` | zählt nicht in `activityKcal` |
| Range 05-30…06-02, Start 06-01 | nur 06-01 und 06-02 |
| Perioden: ab 06-01 (1.2 / 300), ab 06-03 (1.3 / 400); `settingsAt(06-02)` / `(06-03)` / `(05-30)` | erste / zweite / erste |
| Fake: Eintrag 06-01 (CLOSED) +300 kcal nachtragen | zweite Emission: Zufuhr 2200, Status CLOSED, Bilanz −128 |

## Risiken
- `combine` über viele Flows: auf Lesbarkeit achten (Zwischenobjekt `DayInputs`) und keine N+1-Abfragen je Tag (Range-Abfragen nutzen).
- `DayRecord` hat eine `id`, ist fachlich aber pro Datum eindeutig (Merge, D-11).

## Kontextbedarf
Klein: [T2], [T4], [T5], D-7, D-8, D-15, D-25, D-34, D-35, D-44, D-45, ARCHITECTURE „Datenmodell“ und „Schnittstellen“, `core-domain/README.md`.

## Agent-Zuschnitt
- **Sonnet:** Evaluator, `settingsAt`, Use Case, Fakes, Tests.
- **Haiku:** Modell- und Interface-Boilerplate nach der ARCHITECTURE-Tabelle, README-Abschnitt.
- **Opus-Review:** keine Formel-Duplikate gegenüber 02/03, Rundung vor Summation, der D-8-Test ist wirklich vergangenheitsstabil.
