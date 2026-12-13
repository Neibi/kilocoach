# 03 – Domain: Gewichtstrend (EWMA, kg/Woche, Trendgewicht am Tag)

## Ziel
`WeightTrend` berechnet den zeitabhängigen EWMA-Trend nach [G2] und die Wochenveränderung nach [G3] als reine Funktion über eine Messliste. Das Trendgewicht eines Tages ist die Grundlage für BMR und Aktivität.

## Umfang
### Enthalten
- `WeightMeasurement` (Modell laut ARCHITECTURE: `id`, `updatedAt`, `logicalDate`, `timestamp`, `kg`) in `core-domain`.
- `WeightTrend` mit `const val ALPHA_DAY = 0.1` (benannt, KDoc [G2]).
- `WeightTrend.series(measurements): List<TrendPoint(date, trendKg)>`: Messungen desselben logischen Tages werden vorher gemittelt (arithmetisch), `T₀ = w₀`, danach `α = 1 − (1 − ALPHA_DAY)^Δ` mit Δ in Kalendertagen.
- `trendAt(date, measurements): Double?`: letzter Trendwert ≤ `date`; **vor der ersten Messung** der Wert der ersten Messung (= Profilgewicht [P2]); ohne Messungen `null`.
- `weeklyChangeKg(today, measurements): Double?` [G3]: `(Trend(today) − Trend(today − 14)) / 2`; `null`, wenn die erste Messung jünger als 14 Tage vor `today` ist.
- Eine Hilfsfunktion `isStale(lastMeasurementDate, today, days = 2)` ist **nicht** Teil dieser Aufgabe (Aufgabe 19).

### Ausdrücklich nicht enthalten
- Persistenz (05), Diagramm (20), Prognose/„erwartet laut Bilanz“ (22).
- Anzeigerundung (Gewicht 1, kg/Woche 2 Nachkommastellen: UI, D-15).

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/weight/WeightMeasurement.kt`, `WeightTrend.kt`
- `core-domain/src/test/kotlin/de/apps/kilocoach/domain/weight/WeightTrendTest.kt`
- `core-domain/README.md`

## Abhängigkeiten
- 01 (`LogicalDate`, Datumsarithmetik). README: `core-domain/README.md`.

## Akzeptanzkriterien
1. [ ] `ALPHA_DAY = 0.1` existiert genau einmal; kein anderes Modul definiert α.
2. [ ] `series` ist unabhängig von der Eingabereihenfolge (Sortierung nach Datum, dann Zeitstempel).
3. [ ] Messungen desselben Tages ergeben genau einen Trendschritt (Δ = 0 führt nie zu α = 0-Fehlern).
4. [ ] `trendAt` und `weeklyChangeKg` liefern bei fehlender Historie `null` bzw. den Wert der ersten Messung wie beschrieben.
5. [ ] Alle Zahlenfälle der Tabelle sind Tests (Toleranz 1e-6).
6. [ ] Keine Android-Abhängigkeit, README aktualisiert.

## Testfälle
| Messungen (Tag: kg) | Erwartung |
|---|---|
| keine | `trendAt` = `null`, `series` leer |
| 0: 80,0 (Einzelmessung) | `trendAt(0)` = 80,0; `trendAt(5)` = 80,0 (letzter Wert ≤ Tag) |
| 0: 80,0 / 1: 80,0 / 2: 80,0 | Trend bleibt 80,0 |
| 0: 80,0 / 2: 79,0 | Δ = 2: α = 1 − 0,9² = 0,19; T = 80 + 0,19·(79 − 80) = **79,81** |
| zusätzlich 3: 79,5 | α = 0,1; T = 79,81 + 0,1·(79,5 − 79,81) = 79,779 |
| 0: 80,0 / 1: 90,0 (Sprung) | α = 0,1; T = 81,0 (Trend dämpft den Sprung) |
| 0: 80,0 / 7: 78,0 (unregelmäßig) | 0,9⁷ = 0,4782969; α = 0,5217031; T = 80 − 2·0,5217031 = 78,956594 |
| 0: 80,0 / 2: 79,0 und 79,4 (zwei am selben Tag) | Tagesmittel 79,2; α = 0,19; T = 80 + 0,19·(−0,8) = 79,848 |
| zwei Messungen am ersten Tag (80,0 und 81,0) | `T₀` = 80,5 |
| Messungen ab Tag 5, `trendAt(2)` | Wert der ersten Messung (Vor-Messung-Regel) |
| 0: 80,0 / 14: 79,0, `weeklyChangeKg(today = 14)` | Trend(14) = 80 − (1 − 0,9¹⁴) = 79,228768 (0,9¹⁴ ≈ 0,228768); Trend(0) = 80; Δ/2 = **−0,385616** |
| nur Messung an Tag 5, `weeklyChangeKg(today = 10)` | `null` (weniger als 14 Tage Historie) |
| erste Messung Tag 0, `weeklyChangeKg(today = 13)` / `(14)` | `null` / Wert |
| unsortierte Eingabe der Reihe 0/2/3 | gleiches Ergebnis wie sortiert |

## Risiken
- „Profilgewicht“ aus [G2] ist laut [P2] die erste Messung; es gibt kein eigenes Profilfeld. Die Aufgabe setzt das so um (siehe Hinweis im Abschlussbericht).
- Messungen aus einem Import vor dem Starttag liegen vor der ersten App-Messung und werden normal einbezogen.
- Gleitkomma-Drift: Potenz über `Math.pow`, Tests mit Toleranz.

## Kontextbedarf
Sehr klein: [G2], [G3], [P2], D-15. Modell aus ARCHITECTURE-Tabelle.

## Agent-Zuschnitt
- **Sonnet:** Modell, `WeightTrend`, Tests.
- **Haiku:** README und Testfall-Boilerplate.
- **Opus-Review:** Beispiel 79,81 und 78,956594 selbst nachrechnen; Gruppierung nach `logicalDate` (nicht nach Zeitstempel-Datum); keine Rundung innerhalb der Reihe.
