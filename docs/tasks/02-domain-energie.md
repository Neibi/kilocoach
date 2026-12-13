# 02 – Domain: Energie (BMR, BMI, TDEE, Aktivität netto, Mindestzufuhr, Slider-Max, Zielgewicht-Spanne, 6-Monats-Schätzung)

## Ziel
Alle Energieformeln aus PROJECT Abschnitt 1 und 4 liegen als benannte, getestete Funktionen in `core-domain`, jede genau einmal. Rundung folgt D-15.

## Umfang
### Enthalten
- `Sex` (`MALE`, `FEMALE`), Konstanten benannt: Mifflin-Faktoren 10/6,25/5, Konstanten +5/−161, `MIN_INTAKE_OFFSET_KCAL = 200`, `KCAL_PER_KG = 7700`, `SIX_MONTH_DAYS = 182`, `BMI_TARGET_MIN = 18.5`, `BMI_TARGET_MAX = 24.9`, `DEFICIT_MIN = 100`, `DEFICIT_MAX = 500`, `DEFICIT_STEP = 25`, `DEFICIT_HISTORY_DAYS = 14`, `BASE_FACTOR_MIN = 1.0`, `BASE_FACTOR_MAX = 1.6`, `BASE_FACTOR_STEP = 0.05`, `DEFAULT_BASE_FACTOR = 1.2` (D-55).
- `BaseFactor`: `snap(x): Double` (nächster Wert im 0,05er-Raster, begrenzt auf 1,00–1,60), `values(): List<Double>` (13 Werte), `isValid(x)`.
- `EnergyCalculator`: `bmr(sex, kg, heightCm, age): Double` [E1]; `age(birthYear, date: LogicalDate)` (Jahr des logischen Tages − Geburtsjahr); `bmi(kg, heightCm): Double` [E2] (Anzeige rundet die UI); `tdee(bmr, baseFactor, activityKcal): Int` [E3]; `minIntake(bmr): Int` [E5]/D-16; `sixMonthLossKg(deficit): Double` [E7]; `targetWeightRange(heightCm): ClosedFloatingPointRange<Double>` [E8].
- `ActivityCalculator`: `netKcal(met, bmr, durationMin): Double` [E4]/D-54 = (MET − 1) · BMR/24 · h; `cyclingDurationMin(km, avgSpeedKmh): Double` [A2]; `hallSportNetKcal(grossPerHour, bmr, durationMin): Double` [A3]/D-20.
- `DeficitLimits`: `maxDeficit(avgTdee: Double?, bmr, baseFactor): DeficitMax(valueKcal, locked)` [E6]/D-26: `min(500, avgTdee − minIntake)`, abgerundet auf 25; ohne Historie `bmr × baseFactor`; `locked`, wenn Maximum < 100 (Hinweis-Text-Key, kein UI-Text); `steps(max): List<Int>`.

### Ausdrücklich nicht enthalten
- Trendgewicht-Beschaffung (03), Tagesaggregation und ⌀-TDEE-Berechnung aus Tagen (04, 10).
- UI-Formatierung (Dezimalkomma, Einheiten).

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/energy/Sex.kt`, `EnergyConstants.kt`, `EnergyCalculator.kt`, `ActivityCalculator.kt`, `DeficitLimits.kt`
- `core-domain/src/test/kotlin/de/apps/kilocoach/domain/energy/EnergyCalculatorTest.kt`, `ActivityCalculatorTest.kt`, `DeficitLimitsTest.kt`
- `core-domain/README.md`

## Abhängigkeiten
- 01 (`LogicalDate` für `age`). READMEs: `core-domain/README.md`.

## Akzeptanzkriterien
1. [ ] Jede Konstante und Formel kommt in `core-domain` genau einmal vor, KDoc nennt die Kennung ([E1]…[E8], [A2], [A3], D-15/16/20/26).
2. [ ] Alle Rechenwerte unten sind als Tests vorhanden und grün.
3. [ ] Ergebniswerte für Tageswerte (`tdee`, `minIntake`) sind `Int` über `roundToInt`; ein Test dokumentiert das Verhalten bei x,5 (positiv: aufrunden).
4. [ ] MET = 1 ergibt 0 kcal; MET < 1 oder negative Dauer wird abgelehnt (`require`) bzw. in der Doku als Vorbedingung festgehalten.
5. [ ] `DeficitLimits.locked` ist bei Maximum < 100 `true`, bei genau 100 `false`.
6. [ ] Keine Abhängigkeit zu Android.

## Testfälle
| Aufruf | Erwartung |
|---|---|
| `bmr(MALE, 80, 180, 40)` = 800 + 1125 − 200 + 5 | 1730,0 |
| `bmr(FEMALE, 65, 165, 30)` = 650 + 1031,25 − 150 − 161 | 1370,25 |
| `age(1986, 2026-12-31)` / `age(1986, 2027-01-01)` | 40 / 41; mit `LogicalDay`: Instant 2027-01-01 02:00 Berlin → 40, 03:00 → 41 |
| `bmr(MALE, 80, 180, 41)` | 1725,0 |
| `bmi(80, 180)` / `bmi(65, 165)` | 24,691… (Anzeige 24,7) / 23,875… (Anzeige 23,9) |
| `tdee(1730, 1.2, 0)`, `(1730, 1.3, 0)`, `(1730, 1.4, 0)` | 2076, 2249, 2422 |
| `tdee(1730, 1.2, 280.0)` | 2356 |
| `tdee(1370.25, 1.2, 0)` / `1.3` / `1.4` | 1644 (1644,3) / 1781 (1781,325) / 1918 (1918,35) |
| `tdee(1730, 1.05, 0)` / `tdee(1730, 1.6, 0)` | 1817 (1816,5) / 2768 |
| `BaseFactor.snap(1.362)` / `(1.216)` / `(1.171)` / `(0.715)` / `(1.847)` | 1,35 / 1,20 / 1,15 / 1,00 / 1,60 |
| `BaseFactor.values()` | 1,00; 1,05; … 1,60 (13 Werte); `isValid(1.25)` true, `isValid(1.23)` false |
| `minIntake(1730.0)` / `minIntake(1370.25)` | 1530 / 1170 (1170,25 gerundet) |
| `netKcal(MET 8, bmr 1730, 30 min)` | 7 · 72,0833 · 0,5 = 252,2917 |
| `netKcal(MET 3,5, bmr 1730, 60 min)` | 2,5 · 72,0833 = 180,2083 |
| `netKcal(MET 8, bmr 2030, 60 min)` (110 kg, 180 cm, 40 J., m) | 7 · 84,5833 = 592,08 (die alte kg-Formel ergäbe 770, D-54) |
| `netKcal(MET 1, …)` | 0,0 |
| `cyclingDurationMin(12, 18)` | 40,0; `netKcal(8, 1730, 40)` = 336,3889 |
| `hallSportNetKcal(500, bmr 1730, 60 min)` | 500 − 72,083 = 427,917 → 428 |
| `hallSportNetKcal(500, 1730, 45 min)` | 320,9375 → 321 |
| `hallSportNetKcal(60, 1730, 60)` | −12,08: Vorbedingung/Clamp auf 0 klären (siehe Risiken) |
| `maxDeficit(avgTdee 2076, bmr 1730, f 1.2)` | 2076 − 1530 = 546 → min(500, 546) = 500, nicht gesperrt |
| `maxDeficit(1644, 1370,25, 1.2)` | 1644 − 1170 = 474 → abgerundet 450 |
| `maxDeficit(null, 1730, 1.2)` | Historie fehlt → 2076 − 1530 → 500 |
| `maxDeficit` mit Differenz 124 / 100 / 99 | 100 / 100 / 75 und `locked` = false / false / true |
| `steps(450)` | 100, 125, …, 450 (15 Werte) |
| `sixMonthLossKg(300)` / `(500)` / `(100)` | 54 600 / 7700 = 7,0909 / 11,8182 / 2,3636 |
| `targetWeightRange(180)` | 18,5 · 3,24 = 59,94 bis 24,9 · 3,24 = 80,676; nach innen auf 0,1 gerundet: 60,0 bis 80,6 |
| `targetWeightRange(165)` | 50,366 bis 67,790 → 50,4 bis 67,7 |

## Risiken
- D-15 nennt die Rundung von Aktivität einzeln und von `minIntake` nicht: Vorschlag Aktivität bleibt `Double`, gerundet wird erst `tdee`; `minIntake` wird `Int`. Opus bestätigt vor Umsetzung.
- Hallensport mit brutto < BMR/24 ergibt negative Netto-kcal; Vorschlag: auf 0 begrenzen (in KDoc und Test festhalten).
- Rundungsrichtung der Zielgewicht-Spanne ist in [E8] offen; „nach innen“ stellt sicher, dass die Grenzen im BMI-Bereich liegen.

## Kontextbedarf
Klein: [E1]–[E8], [A2], [A3], D-15, D-16, D-20, D-26, D-54, D-55 (grep). Aus 01 nur `LogicalDate`-API.

## Agent-Zuschnitt
- **Sonnet:** Konstanten, Calculator, Tests mit exakt den Werten oben (`assertEquals` mit Delta 1e-9).
- **Haiku:** README-Abschnitt, Testtabellen-Boilerplate.
- **Opus-Review:** Zahlen selbst nachrechnen; keine Formel doppelt (z. B. nicht in späteren Aufgaben kopieren); Rundungsstellen einmalig; Konstantennamen sprechend.
