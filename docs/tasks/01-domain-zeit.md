# 01 – Domain: Zeit (logischer Tag 03:00, Wochen, Teilwoche, DST)

## Ziel
`core-domain` bekommt die gesamte Zeitlogik: logischer Tag nach [T1], Wochen nach [T6] samt Teilwoche, dazu `Clock`/`ZoneProvider`. Alles ist ohne Android testbar, inklusive der Zeitumstellung.

## Umfang
### Enthalten
- `LogicalDate` (`@JvmInline value class` um `java.time.LocalDate`, `Comparable`, `plusDays`, `minusDays`, `toString` = ISO, `parse`).
- Interfaces `Clock { fun now(): Instant }`, `ZoneProvider { fun zone(): ZoneId }`; Implementierungen `SystemClock`, `SystemZoneProvider` sowie `FixedClock`/`FixedZoneProvider` (öffentlich, auch für Tests anderer Module).
- `LogicalDay`: `const val DAY_START_HOUR = 3`; `of(instant, zone): LogicalDate` über die Wanduhrzeit (`LocalTime < 03:00` → Vortag); `nextBoundary(instant, zone): Instant` (nächster 03:00-Wechsel).
- `LogicalWeek`/`WeekId(weekBasedYear, week)`: `weekOf(date)` (ISO, Mo–So), `firstDay(week)`, `lastDay(week)`, `daysInWeek(week, startDate): List<LogicalDate>` (Teilwoche ab `startDate`, leer vor dem Start; D-24 kürzt auf „heute“ erst in Aufgabe 04).
- Use Case `ObserveCurrentLogicalDate(clock, zoneProvider): Flow<LogicalDate>`: emittiert sofort, danach bei jedem 03:00-Wechsel (`delay` bis `nextBoundary`).

### Ausdrücklich nicht enthalten
- Zeitzonenwechsel zur Laufzeit beobachten (Aufgabe 18 betrachtet Alarme gesondert).
- Gespeicherte `logicalDate`-Werte nachrechnen (Quelle der Wahrheit ist der Eintrag).
- Statuslogik oder Aggregation (Aufgabe 04).

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/time/LogicalDate.kt`, `Clock.kt`, `LogicalDay.kt`, `LogicalWeek.kt`, `ObserveCurrentLogicalDate.kt`
- `core-domain/src/test/kotlin/de/apps/kilocoach/domain/time/LogicalDayTest.kt`, `LogicalWeekTest.kt`, `ObserveCurrentLogicalDateTest.kt`
- `core-domain/README.md` (Abschnitt Zeit), `core-domain/build.gradle.kts` (`kotlinx-coroutines-test` als Testabhängigkeit)

## Abhängigkeiten
- 00 (Modulgerüst `core-domain`, Convention-Plugin `kilocoach.jvm.library`, Katalog). Genutzte READMEs: `core-domain/README.md`.

## Akzeptanzkriterien
1. [ ] `LogicalDay.of` verwendet ausschließlich `ZoneId` und Wanduhrzeit, kein festes UTC-Offset-Rechnen.
2. [ ] `DAY_START_HOUR` und die Wochenregel stehen als benannte Konstante bzw. einmal definiert, KDoc verweist auf [T1]/[T6].
3. [ ] Alle Fälle der Tabelle unten sind als Tests vorhanden und grün.
4. [ ] `daysInWeek` liefert für eine Woche vor dem Starttag eine leere Liste.
5. [ ] `ObserveCurrentLogicalDate` emittiert den Wechsel exakt nach der berechneten virtuellen Verzögerung (kein Polling).
6. [ ] `core-domain` hat weiterhin keinen Android-Import und nur `coroutines-core` als Abhängigkeit (Test: `kotlinx-coroutines-test`).
7. [ ] `core-domain/README.md` listet die öffentliche API der Zeit-Klassen.

## Testfälle
Zeitzone `Europe/Berlin`, soweit nicht anders genannt.

| Instant (lokal) | Erwartung |
|---|---|
| 2026-06-10 02:59:59 | logischer Tag 2026-06-09 |
| 2026-06-10 03:00:00 | 2026-06-10 |
| 2026-06-10 00:00:00 | 2026-06-09 |
| 2026-01-01 01:00 | 2025-12-31 (Jahreswechsel) |
| Sommerzeit 2026-03-29: `2026-03-29T00:59:59Z` (01:59:59 MEZ) | 2026-03-28 |
| `2026-03-29T01:00:00Z` (= 03:00 MESZ, 02:xx entfällt) | 2026-03-29 |
| Winterzeit 2026-10-25: `2026-10-24T23:30Z` (01:30 MESZ), `…25T00:30Z` (02:30 MESZ), `…25T01:30Z` (02:30 MEZ, zweites Mal) | alle 2026-10-24 |
| `2026-10-25T02:00:00Z` (= 03:00 MEZ) | 2026-10-25 |
| `nextBoundary` ab `2026-03-28T12:00Z` | `2026-03-29T01:00Z` (Tag 28.03. dauert 23 h) |
| `nextBoundary` ab `2026-10-24T12:00Z` | `2026-10-25T02:00Z` (Tag 24.10. dauert 25 h) |

Wochen:
| Eingabe | Erwartung |
|---|---|
| Montag 2026-06-01 02:59 | logisch So 2026-05-31, Woche (2026, 22) |
| Montag 2026-06-01 03:00 | Woche (2026, 23) |
| Samstag/Sonntag 02:30 (Sonntag 2026-05-31 02:30) | logisch Samstag, Woche (2026, 22); Hinweis: Sonntag-Nacht gehört ohnehin zur selben Woche, entscheidend ist Montag 02:30 |
| `weekOf(2026-12-31)`, `weekOf(2027-01-03)` | (2026, 53) (2026 hat KW 53) |
| `weekOf(2027-01-04)` | (2027, 1) |
| `weekOf(2026-01-01)` | (2026, 1) |
| `daysInWeek((2026,23), start = 2026-06-03 Mi)` | 5 Tage (Mi–So) |
| Start Montag 2026-06-01 / Sonntag 2026-06-07 | 7 bzw. 1 Tag |
| `daysInWeek((2026,22), start = 2026-06-03)` | leer |
Flow-Test (virtuelle Zeit, Clock = Basis + `testScheduler.currentTime`): Start `2026-06-10T00:59:30Z` (02:59:30 MESZ) → erst 2026-06-09, nach 30 s virtuell 2026-06-10, danach nächster Wert erst nach 24 h.

## Risiken
- Wanduhr-Vergleich in der doppelten Stunde (Winterzeit): beide 02:xx liegen vor 03:00, also korrekt Vortag; nicht über Offsets „abkürzen“.
- `LocalDate`/`Instant` aus `java.time` ist ohne Desugaring ab minSdk 26 sicher; keine kotlinx-datetime einführen (D-3).

## Kontextbedarf
Klein: [T1], [T6], D-24, D-25, ARCHITECTURE-Abschnitt „Datenmodell“ (LogicalDate). Kein Repo-Durchsuchen.

## Agent-Zuschnitt
- **Sonnet:** Klassen und alle Tests der Tabellen.
- **Haiku:** README-Abschnitt und Formatierung der Testdaten; `scripts/gradle.sh :core-domain:test`.
- **Opus-Review:** Jede Testzeile der DST-Tabelle selbst nachrechnen (UTC-Werte!), keine Doppelkonstante für 03:00, Flow ohne Polling, `value class` korrekt in Collections verwendbar.
