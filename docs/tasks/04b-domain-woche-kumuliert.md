# 04b – Domain: Woche und kumulierte Bilanz

## Ziel
Reine Aggregationsfunktionen über `DaySummary`: Wochenauswertung und kumulierte Bilanz seit Start. Danach ist die gesamte Fachlogik des MVP getestet.

## Umfang
### Enthalten
- `WeekAggregator.summarize(week, days, startDate, today)` liefert `WeekSummary(week, daysInWeek n, closedDays x, enoughData, avgBalance?, sumBalance?)` ([T6]/[T7]/D-24).
  Nur `CLOSED` zählt [T3], es braucht mindestens 3 Tage.
- `CumulativeBalance.of(days)` liefert `CumulativeSummary(closedDays, soll, ist, differenz, avgBalance)` [T8] mit den Vorzeichen nach D-36.
- `ObserveWeekSummaries(startDate, today)` und `ObserveCumulative(startDate, today)` (D-67) als dünne Use Cases über `ObserveDaySummaries` (aus 04a).

### Ausdrücklich nicht enthalten
- UI (21), Prognose (22).

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/balance/WeekAggregator.kt`, `CumulativeBalance.kt`, `ObserveWeekSummaries.kt`
- `core-domain/src/test/kotlin/de/apps/kilocoach/domain/balance/WeekAggregatorTest.kt`, `CumulativeBalanceTest.kt`
- `core-domain/README.md`

## Abhängigkeiten
- 01 (Wochenberechnung, Teilwoche), 04a (`DaySummary`, Fakes). README: `core-domain/README.md`.

## Akzeptanzkriterien
1. [x] Das Kontrollbeispiel [T9] ist ein Test (⌀ −80, Summe −240).
2. [x] Eine Teilwoche ab dem Starttag liefert das richtige `n`. Die laufende Woche zählt nur Tage bis heute (D-24).
3. [x] `OPEN` und `INVALID` fehlen in der Wochen- und der kumulierten Auswertung [T3].
4. [x] Bei weniger als 3 abgeschlossenen Tagen gilt `enoughData = false`, ⌀ und Summe sind `null`.
5. [x] Die Vorzeichen von Soll und Differenz folgen D-36 und stehen im KDoc.
6. [x] Alle Tests sind grün.

## Testfälle
| Eingabe | Erwartung |
|---|---|
| [T9]: Mo −150, Di −120, Mi +30 (alle CLOSED), Do OPEN +500, Fr INVALID −900 | ⌀ −80, Summe −240, „3 von 7“ |
| nur 2 CLOSED Tage | `enoughData = false`, ⌀/Summe `null` |
| Summe −402 über 4 Tage | ⌀ = roundToInt(−100,5) = −100 (Kotlin-Semantik) |
| Start Mittwoch 06-03, Woche 06-01…06-07, heute Sonntag | n = 5; heute Donnerstag 06-04 mit Start Montag: n = 4 |
| Kumuliert: CLOSED-Bilanzen −150, −120, +30, Defizite 300, 300, 400 | soll −1000, ist −240, differenz +760, ⌀ −80 |

## Risiken
- ⌀ mit negativer Halbzahl: Die Kotlin-Semantik von `roundToInt` (−100,5 → −100) ist bewusst so (D-15) und wird per Test fixiert.

## Kontextbedarf
Klein: [T3], [T6]–[T9], D-15, D-24, D-36, `core-domain/README.md`.

## Agent-Zuschnitt
- **Sonnet:** Aggregation, Use Cases, Tests.
- **Opus-Review:** Zählweise von n und x, Vorzeichen, kein Zugriff auf Repositories außer über `ObserveDaySummaries`.
