# 30a – Domain: Gamification-Regeln (`AchievementRules`)

## Ziel
Die Regeln aus `docs/gamification.md` (Abschnitt 2) als reine Funktionen in `core-domain`: Serie, Plaketten, Tagesziel, Kategorien. Alles wird aus `DaySummary` abgeleitet, nichts gespeichert, die Statistik bleibt unverändert (D-100, [U5]).

## Umfang
### Enthalten
- Paket `de.apps.kilocoach.domain.gamification`, Datei `AchievementRules.kt` (Objekt mit reinen Funktionen; Namen sind ein Vorschlag):
  - `isEntered(summary): Boolean` = Status `CLOSED` oder `INVALID`.
  - `category(summary): DayCategory?` mit `DayCategory { GOAL, SLIGHT_DEFICIT, BALANCED, SMALL_SURPLUS, SURPLUS, VERY_LARGE_DEFICIT, INVALID }`, `null` bei `OPEN`. Prüfreihenfolge: INVALID, balance < −500, Zielfenster, balance < 0, = 0, ≤ 200 (SMALL_SURPLUS), > 200.
  - `isGoalReached(summary)`: Status `CLOSED` und `−500 ≤ balance ≤ −0,8 · targetDeficit`, ganzzahlig gerechnet (`5 · balance ≤ −4 · targetDeficit`). Konstanten benannt: `GOAL_MIN_BALANCE = −500`, `GOAL_FACTOR_PERCENT = 80`, `SMALL_SURPLUS_MAX_BALANCE = 200`, `STREAK_BADGE_DAYS (seit D-107 entfernt, ersetzt durch Streak-Marken) = 3`, `TENDED_WEEK_DAYS = 5`, mit KDoc-Verweis auf [U5] und D-100.
  - `streak(summaries, today, startDate): StreakState` mit `StreakState { None (kein vergangener Tag seit Start), Fresh, Waiting(days), Running(days) }`. Regeln wie Abschnitt 2.2: endet gestern, nie vor `startDate`, heute zählt nicht, UNGÜLTIG setzt fort, „Serie wartet“ nur wenn `gestern − 1 ≥ startDate`.
  - `showsStreakBadge(state)`: `Running` mit `days ≥ 3`.
  - `isWeekTended(summaries, week, startDate, today)`: eingetragene Tage der Woche bis gestern ≥ `min(5, n)`, `n = LogicalWeek.daysInWeek(week, startDate).size`.
  - `weekBadges(summaries, weekSummary, startDate, today): WeekBadges(tended: Boolean, slightlyNegative: Boolean, goalDays: Int)`: `tended` = `isWeekTended` für die Woche (abgelaufene Wochen komplett, laufende bis gestern); `slightlyNegative` = `enoughData` und `−500 ≤ avgBalance < 0` (⌀ aus `WeekSummary`, keine zweite Formel); `goalDays` = Anzahl `GOAL`-Tage der Woche (nur Tage mit Datum in der Woche).
- Eingaben dürfen unsortiert sein, Lücken enthalten (fehlendes Datum = nicht eingetragen) und Tage nach `today` enthalten (werden ignoriert). Intern ein `Map<LogicalDate, DaySummary>`.
### Ausdrücklich nicht enthalten
- Texte, UI, Textauswahl (30b), Tagesleiste (30c), Persistenz, Flows (Aufrufer übergeben Listen), Punkte oder Level.

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/gamification/AchievementRules.kt (neu)
- core-domain/src/test/kotlin/de/apps/kilocoach/domain/gamification/AchievementRulesTest.kt (neu)
- core-domain/README.md (API und Tests ergänzen)

## Abhängigkeiten
- 04a/04b: `DaySummary`, `DayStatus`, `WeekAggregator`, `WeekSummary`; 01: `LogicalDate`, `LogicalWeek`. READMEs: core-domain.

## Akzeptanzkriterien
1. [ ] `streak` liefert für die Beispiele S1–S12 aus `docs/gamification.md` das dort genannte Ergebnis.
2. [ ] Heute zählt nicht mit und bricht nicht; um 02:30 gilt der Vortag noch als heute (`LogicalDay.of`), ab 03:00 zählt er.
3. [ ] `category` und `isGoalReached` stimmen an allen Grenzen (−501/−500, −241/−240/−239, −1/0/+1; Ziel 100: −80/−79; Ziel 500: −400/−399); UNGÜLTIG ist nie ZIEL.
4. [ ] `isWeekTended` und `weekBadges` stimmen für W1–W7 und P1–P9; Teilwoche rechnet mit `n` ab Starttag.
5. [ ] Keine Zahl und keine Formel doppelt: ⌀ kommt aus `WeekSummary`, Konstanten stehen genau einmal.
6. [ ] Jede neue Datei hat einen Kopfkommentar (D-53), README aktualisiert, `scripts/check.sh` grün.

## Testfälle
Automatisiert (`AchievementRulesTest`, Fake-`DaySummary`-Listen, Zeitzone Europe/Berlin, Woche Mo 07.12. bis So 13.12.2026):
- Serie: S1 (Läuft 3, Plakette), S2 (Wartet 3), S3 (Fresh), S4 (UNGÜLTIG mittendrin, Läuft 3), S5 (Starttag Mi, Läuft 1), S6 (Fresh), S7 (None), S8, S11, S12.
- 03:00: S9 und S10 mit `LogicalDay.of(Instant, zone)` bei Do 02:30 und Do 03:00; zusätzlich Zeitumstellung (Nacht 24.→25.10. bzw. 28.→29.03.): `today` aus dem logischen Tag, Serie unverändert.
- Plakette „3 Tage am Stück“: Running 3 ja, Running 2 nein, Waiting 3 nein, Fresh nein.
- Kategorien mit Ziel 300: −501, −500, −241, −240, −239, −1, 0, +1 und +200 (KLEINES_PLUS), +201 (UEBERSCHUSS); UNGÜLTIG mit −300 und −650; OFFEN = `null`; Ziel 100 und Ziel 500 an den Grenzen; Ziel 125 (−100 ZIEL, −99 LEICHT_MINUS).
- Woche gepflegt: W1–W7 (W5/W6 über `weekBadges` einer abgelaufenen Woche: `tended` ja); Teilwoche ab Do mit 4 von 4 bis gestern, aber Sonntag fehlt (nein); Woche vor dem Starttag (n = 0) ergibt nein.
- Wochenplaketten: P1–P9 inkl. [T9] und P8 (Rundung −292,75 → −293); UNGÜLTIG zählt nicht in `goalDays`.
- Robustheit: unsortierte Liste, doppelte Datumseinträge nicht erwartet (letzter gewinnt, kein Absturz), Tage nach `today` werden ignoriert, leere Liste.

Kein Nutzertest (reine Domain-Logik).

## Risiken
- Die Teilwochen-Regel macht „Woche gepflegt“ in der ersten Woche bei n ≤ 5 im Dashboard unsichtbar; auf der Wochenkarte der abgelaufenen Woche erscheint sie (siehe `docs/gamification.md` 2.4); gewollt.
- `DaySummary.balance` ist ganzzahlig vorausgesetzt; falls nicht, vor dem Vergleich auf Int runden und das im KDoc festhalten (D-15).

## Kontextbedarf
Klein: `docs/gamification.md` Abschnitt 2, README core-domain (DaySummary, DayStatus, WeekAggregator, LogicalWeek).

## Agent-Zuschnitt
- Sonnet: `AchievementRules`, Tests, README.
- Opus-Review: jede Grenze getestet, Serie endet gestern, keine zweite Aggregation, nichts gespeichert, kein Android-Import.
