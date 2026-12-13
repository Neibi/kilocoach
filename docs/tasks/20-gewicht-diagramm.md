# 20 – Gewichtsdiagramm

## Klärung (2026-12-06, D-79)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: `ChartRange { WEEKS_1, WEEKS_2, WEEKS_4, MONTHS_3, ALL }`, Standard ist **1 Woche**. Umschalter-Labels: „1 W“, „2 W“, „4 W“, „3 M“, „Alles“. Start = heute − 1/2/4 Wochen bzw. − 3 Monate.
- Die Wahl bleibt bei Rotation erhalten. Beim Neustart der App gilt wieder 1 Woche (nicht gespeichert).
- Testfall ergänzen: heute = 2026-12-03 → WEEKS_1 ab 2026-11-26, WEEKS_2 ab 2026-11-19. Bei 1 Woche zeigt die x-Achse Wochentage-Kurzform oder Datum, höchstens 4–5 Labels.
## Ziel
Ein generisches Compose-Canvas-Liniendiagramm in core-ui (D-13) und dessen Einsatz in feature-weight mit Rohpunkten und Trendlinie ([G4]) samt Zeitraum-Umschalter.

## Umfang
### Enthalten
- core-ui: `ChartSeries(points: List<ChartPoint>, style: SeriesStyle, colorRole)` mit `ChartPoint(x: Double, y: Double)` und `SeriesStyle { POINTS, LINE, LINE_DASHED }`. Fachlogikfrei: x ist ein Zahlenwert (Epoch-Tage), die Beschriftung kommt als Lambda `xLabel: (Double) -> String`.
- `LineChart(series, xRange, yRange, xLabel, yLabel, contentDescription, modifier)`: Achsen mit Gitterlinien und Beschriftung, Farben aus `MaterialTheme.colorScheme` (hell/dunkel), `contentDescription` für Barrierefreiheit. Keine Interaktion nötig.
- Reine, testbare Hilfen in core-ui: `ChartScale.niceTicks(min, max, maxTicks): NiceAxis(ticks, min, max)` (Schrittweite aus {1, 2, 5}·10^k, Achse umfasst die Daten) und `ChartScale.map(value, from, to, size)`.
- feature-weight: `ChartRange { WEEKS_4, MONTHS_3, ALL }`, Umschalter (SegmentedButton) "4 Wochen / 3 Monate / Alles". Start = heute − 4 Wochen bzw. − 3 Monate (`minusWeeks`, `minusMonths`), "Alles" ab der ersten Messung/Starttag. Y-Achse aus den sichtbaren Werten.
- Serien: Rohmessungen als Punkte (pro Messung, nicht gemittelt), Trend als Linie über `WeightTrend`-Tageswerte im Zeitraum. Eine dritte Serie "erwartet" ist in 23 vorgesehen (der API-Platz existiert, hier nicht befüllt).
- `@Preview`-Funktionen: wenig Daten (1 Punkt), 12 Wochen, hell/dunkel, großer Zeichensatz.
### Ausdrücklich nicht enthalten
- Prognose- und Erwartet-Linie (23), Touch-Tooltips, Zoom, Chart-Bibliothek.

## Betroffene Module und Dateien
- core-ui/src/main/kotlin/de/apps/kilocoach/ui/chart/LineChart.kt, ChartSeries.kt, ChartScale.kt, ChartPreviews.kt (+ Tests unter core-ui/src/test)
- feature-weight/src/main/kotlin/de/apps/kilocoach/weight/WeightChartSection.kt, ChartRange.kt, WeightViewModel.kt (Zeitraum und Serien), WeightScreen.kt
- feature-weight/src/main/res/values/strings.xml, core-ui/README.md, feature-weight/README.md

## Abhängigkeiten
- 19: `WeightScreen`, `WeightViewModel`. 03: `WeightTrend` (Trendwert pro Tag).
- READMEs: core-ui, feature-weight, core-domain (WeightTrend).

## Akzeptanzkriterien
1. [ ] `LineChart` zeichnet mehrere Serien beliebiger Stile ohne Abhängigkeit zu Gewichtsbegriffen.
2. [ ] `niceTicks` besteht die Tests unten; Achsenbereich umfasst immer alle Daten.
3. [ ] Zeitraum-Umschalter filtert Punkte und Linie; Wahl bleibt bei Rotation erhalten.
4. [ ] Keine Messung im Zeitraum: Platzhaltertext statt leerem Diagramm.
5. [ ] Ein einzelner Punkt wird dargestellt (keine Division durch 0 bei gleichen Achsengrenzen).
6. [ ] Hell und Dunkel sind lesbar (Kontrast), `contentDescription` nennt Zeitraum, letzte Trendzahl und Anzahl Messungen.
7. [ ] Keine neue Bibliothek. `scripts/check.sh` grün.

## Testfälle
Automatisiert:
- `niceTicks(78.2, 81.7, 5)` → Achse 78..82, Ticks [78, 79, 80, 81, 82].
- `niceTicks(70.0, 90.0, 5)` → Ticks [70, 75, 80, 85, 90].
- `niceTicks(80.0, 80.0, 5)` → Achse 79..81, Ticks [79, 80, 81] (Entartung ±1).
- `map(value = 80, from = 78, to = 82, size = 400)` → 200 (Y-Inversion erledigt das Composable).
- Zeitraum mit heute = 2026-12-03: WEEKS_4 → ab 2026-11-05; MONTHS_3 → ab 2026-09-03; ALL → ab erster Messung.
- Messungen 2026-10-01 und 2026-11-20 → WEEKS_4 zeigt nur die zweite.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro; Compose-Preview in Android Studio; Screenshot-Test nicht Pflicht)
1. Preview-Datei in Android Studio öffnen: 4 Varianten sichtbar, Achsenzahlen nicht überlagert.
2. In der App mit mindestens 8 Messungen über 3 Wochen: Punkte plus ruhige Trendlinie sichtbar.
3. Zeitraum umschalten → Diagramm passt sich an, Y-Achse skaliert.
4. Dunkelmodus und Schriftgröße "Groß": Beschriftung bleibt lesbar.
5. Querformat: Diagramm füllt die Breite ohne Verzerrung der Beschriftung.

## Risiken
- Ticklogik mit Gleitkommazahlen: Tests mit Toleranz bzw. Rundung auf Schrittweite.
- Lange x-Beschriftungen auf schmalen Geräten: höchstens 4–5 x-Labels.

## Kontextbedarf
Klein: core-ui-README, feature-weight-README, [G4], D-13.

## Agent-Zuschnitt
- Sonnet: Chart, Skalierung, Tests, Einbindung, Previews.
- Haiku: strings, README, Preview-Boilerplate.
- Opus-Review: core-ui ohne Fachbegriffe, Skalenlogik nur einmal, Datumsgrenzen über `Clock`, Darstellung in beiden Themes geprüft.
