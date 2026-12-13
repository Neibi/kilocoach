# 22 – Domain: Prognose

## Klärung (2026-12-07, D-83)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Nur **Plan- und Ist-Prognose**. `ExpectedSeries` und `Calibration` entfallen (zusätzlich zu `Divergence`, D-73), samt Tests und Konstanten `DIVERGENCE_MIN_DAYS`, `CALIBRATION_MIN_DAYS`, `CALIBRATION_MIN_SHARE`.
- Opus: `KCAL_PER_KG` aus `EnergyConstants` (Aufgabe 02) wiederverwenden, keine zweite 7700. Neu nur `FORECAST_WINDOW_DAYS = 28`, `FORECAST_MIN_DAYS = 7` (Dateiname frei, z. B. `ForecastConstants.kt`).
- Opus: Plan mit Zieldefizit ≤ 0 → `null` (kein Plan). Trend ≤ Ziel → `Reached` (gilt für Plan und Ist). Kein Trend (keine Messung) → kein Ergebnis. „Gültiger abgeschlossener Tag“ = Status ABGESCHLOSSEN nach D-81 (nicht UNGÜLTIG, nicht OFFEN); das 28-Tage-Fenster endet gestern.

## Ziel
Alle Prognoseregeln als reine, getestete Funktionen in core-domain: Planprognose, Ist-Prognose mit Band, "erwartet laut Bilanz", Abweichungserkennung und Kalibrierungsvorschlag ([G5]–[G7], D-21 bis D-23). Konstanten wie 7700 gibt es genau einmal.

## Umfang
### Enthalten
- `Forecast.plan(trendKg, targetKg, targetDeficitKcal, today): PlanForecast?`. Tage = `(trendKg − targetKg) · 7700 / targetDeficitKcal`, aufgerundet auf ganze Tage, Datum = today + Tage. Kein Zielgewicht oder Trend ≤ Ziel → `null` bzw. `Reached`.
- `Forecast.actual(summaries28, trendKg, targetKg, today): ActualForecast` (D-21): nur gültige abgeschlossene Tage der letzten 28 Tage; < 7 → `TooLittleData`; ⌀ ≥ 0 → `NotReachable`; sonst früh/spät mit ⌀ ± Standardfehler (Stichproben-SD mit n−1, SE = SD/√n; Rundung wie oben, aufgerundet). Ist ⌀ + SE ≥ 0, entfällt das späte Datum (`latest = null`, UI zeigt "frühestens …").
- `ExpectedSeries.build(startTrendKg, startDate, summaries): List<ExpectedPoint>` (D-22): erwartet(t) = Start + Σ Bilanz abgeschlossener gültiger Tage bis t / 7700 (kumuliert pro Tag, offene Tage ändern nichts).
- *Entfällt (D-73), nicht umsetzen:* `Divergence.detect(expected, trend, thresholdKg, minDays = 21): DivergenceResult` (D-22, [G6]): pro Kalendertag |erwartet − Trend| > Schwelle (strikt), mindestens 21 aufeinanderfolgende Kalendertage bis zum letzten Tag.
- `Calibration.suggest(...)` (D-23, [G7]): Voraussetzung ≥ 28 Tage Daten mit ≥ 70 % gültigen abgeschlossenen Tagen. Vorschlag = Faktor + (erwartete Änderung − Trendänderung) · 7700 / Σ BMR abgeschlossener Tage, mit `BaseFactor.snap` (Aufgabe 02) auf 0,05 gerundet und auf 1,00–1,60 begrenzt (D-55). Das Ergebnis trägt `clamped = true`, wenn der rechnerische Wert außerhalb lag. Nur Ergebnis, wenn ≠ aktuellem Faktor.
- Konstanten `KCAL_PER_KG = 7700`, `FORECAST_WINDOW_DAYS = 28`, `FORECAST_MIN_DAYS = 7`, `DIVERGENCE_MIN_DAYS = 21`, `CALIBRATION_MIN_DAYS = 28`, `CALIBRATION_MIN_SHARE = 0.7` mit KDoc-Verweis auf die Kennungen (prüfen, ob 7700 schon in Aufgabe 02 existiert; dann wiederverwenden).
### Ausdrücklich nicht enthalten
- UI, Persistenz, automatische Übernahme (nie, [G7]).

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/forecast/Forecast.kt, ExpectedSeries.kt, Divergence.kt, Calibration.kt, ForecastConstants.kt
- core-domain/src/test/kotlin/de/apps/kilocoach/domain/forecast/ForecastTest.kt, ExpectedSeriesTest.kt, DivergenceTest.kt, CalibrationTest.kt
- core-domain/README.md

## Abhängigkeiten
- 04: `DaySummary`, `SettingsPeriod`-Zugriff, Status. 03: Trendwerte. 02: BMR.
- README core-domain.

## Akzeptanzkriterien
1. [ ] Jede Funktion ist rein (kein `Clock`-Zugriff; `today` wird übergeben).
2. [ ] Alle Fälle unten sind als Tests vorhanden und grün; zusätzlich Leerlauf-Fälle (keine Daten, kein Ziel).
3. [ ] 7700 kommt nur einmal als Konstante vor (grep im Review).
4. [ ] OFFENE und UNGÜLTIGE Tage fließen in keine Prognose ein ([T3]).
5. [ ] Kalibrierung liefert nur Werte im 0,05er-Raster zwischen 1,00 und 1,60 und nie bei gleichem Faktor.
6. [ ] `scripts/check.sh` grün.

## Testfälle
- Plan: Trend 80,0, Ziel 75,0, Defizit 500 → 5·7700/500 = 77 Tage; heute 2026-12-03 → 2027-02-18. Defizit 300, Trend 80,0, Ziel 79,0 → 25,67 → 26 Tage.
- Ist, 8 gültige Tage Bilanz −400/−600 im Wechsel (⌀ −500, SD 106,9, SE 37,8), Trend 80,0, Ziel 78,0: Mitte 15400/500 = 30,8 → 31 Tage; früh 15400/537,8 = 28,6 → 29 Tage; spät 15400/462,2 = 33,3 → 34 Tage. Heute 2026-12-03 → mittig 2027-01-03.
- Ist: ⌀ −500 gleichbleibend (SE 0) → früh = spät; 15,4 Tage/kg, Ziel −1,0 kg → 16 Tage.
- Ist: 6 Tage → `TooLittleData`; 7 Tage → Ergebnis; ⌀ +50 → `NotReachable`; ⌀ −20 mit SE 30 → früh ok, spät `null`.
- Erwartet: Start 80,0; 14 gültige Tage à −500 → Σ −7000 → 80 − 0,909 = 79,09; Tag 7: 80 − 3500/7700 = 79,545. Offene Tage dazwischen ändern die Linie nicht.
- Divergenz, Schwelle 1,0: 21 Tage mit Abstand 1,2 → Hinweis; 20 Tage → kein Hinweis; 21 Tage mit Abstand genau 1,0 → kein Hinweis; Serie mit einer Lücke von 1 Tag unter Schwelle nach 15 Tagen → Zähler startet neu.
- Kalibrierung (28 gültige Tage, ΣBMR = 28·1700 = 47600, 1 kg Abweichung = 7700/47600 = 0,1618): Erwartet −1,0, Trend −2,0, Faktor 1,2 → 1,362 → 1,35. Erwartet −1,0, Trend −1,1 → 1,216 → 1,20 = aktuell → kein Vorschlag. Trend weniger Abnahme als erwartet (−1,0 vs −0,2), Faktor 1,3 → 1,3 − 0,129 = 1,171 → 1,15. Faktor 1,2, erwartet −1,0, Trend 0,0 → 1,038 → 1,05. Erwartet −1,0, Trend +2,0 → 0,715 → 1,00 mit `clamped`. Erwartet −1,0, Trend −5,0 → 1,847 → 1,60 mit `clamped`.
- Kalibrierung: 19 von 28 Tagen gültig (67,9 %) → kein Vorschlag; 20 von 28 (71,4 %) → Vorschlag möglich; 27 Tage Daten → kein Vorschlag.

### Manuelle Prüfung durch Nutzer
Keine (reine Domain). Der Nutzer prüft die Anzeige in Aufgabe 23.

## Risiken
- D-21 lässt n−1 versus n und das Aufrunden offen; hier festgelegt und im KDoc dokumentiert.
- Zeitumstellung: Tagesabstände nur über `LocalDate`, nie über Stunden.
- Zielgewicht ändert sich im Verlauf: Prognose nutzt immer das aktuelle.

## Kontextbedarf
Klein: core-domain-README, [G5]–[G7], D-21 bis D-23, D-55 (nur diese Abschnitte lesen).

## Agent-Zuschnitt
- Sonnet: Funktionen und Tests, die Zahlen oben nachrechnen.
- Haiku: Konstantendatei, README, Gradle-Läufe.
- Opus-Review: Formeln nur einmal, Vorzeichen (Abnahme negativ), Grenzfälle (21/20 Tage, 7/6 Tage, 70 %), Unabhängigkeit von Clock.
