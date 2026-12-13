# 15 – Dashboard (heutige Bilanz, Hinweis offene Vortage, Schnellzugriffe)

## Klärung (2026-12-06, D-75)
Diese Punkte gehen dem Rest der Datei vor.
- **Nutzerentscheidung:** Die Zeile „Noch X kcal bis zur Mindestzufuhr“ entfällt. Die Mindestzufuhr kommt nur beim Tagesabschluss (16) und bei UNGÜLTIG ins Spiel. Der Testfall „OPEN, Zufuhr 1000 …“ ist damit überholt.
- Die Hauptzahl ist das Restbudget („Noch X kcal bis zum Ziel“ bzw. „X kcal über dem Budget“). Darunter stehen klein Zufuhr, Verbrauch und Bilanz.
- Das Fenster für offene Vortage umfasst die 7 logischen Tage vor heute.

## Ziel
Der Startscreen „Heute“ zeigt Zufuhr, TDEE, Bilanz und das Restbudget bis zum Zieldefizit, weist sachlich auf offene Vortage hin und bietet Schnellzugriffe zum Erfassen. Er liest nur über `ObserveDaySummaries`.

## Umfang
### Enthalten
- `core-domain`: `DayBudget.remaining(summary): Int` = TDEE − Zieldefizit − Zufuhr (negativ = über Budget); `OpenDaysNotice.openPastDays(summaries, today, startDate): List<LogicalDate>`: `OPEN`-Tage der letzten 7 logischen Tage vor heute, nicht vor dem Starttag [N4] (Fenster 7 Tage als Vorschlag).
- `feature-dashboard`: `DashboardScreen`/`DashboardViewModel` (Flow: `ObserveCurrentLogicalDate` → `ObserveDaySummaries(heute − 7, heute)`), `DashboardUiState` aus reiner Mapper-Funktion.
- Anzeige: Zufuhr, TDEE (Hinweis, dass Aktivität den TDEE erhöht), Bilanz vorzeichenbehaftet, Restbudget („Noch 156 kcal bis zum Ziel“ bzw. „44 kcal über dem Budget“), Mindestzufuhr: bei offenem Tag und Zufuhr < Mindestzufuhr eine neutrale Zeile „Noch X kcal bis zur Mindestzufuhr“, bei `INVALID` eine `HintCard` mit sachlichem Text (Meldung nach [T2]).
- Hinweis offene Vortage: dezente `HintCard`, z. B. „2 Vortage sind noch offen“; Tippen ruft `onOpenDay(ältester offener Tag)` auf (bis 16 führt das zu „Erfassen“ mit diesem Datum, danach zum Tagescheck). Keine Push [N4].
- Platzhalter-Slot `WeightHintSlot` für den Gewichtshinweis [G1] (rendert vorerst nichts, Aufgabe 19).
- Schnellzugriffe „Mahlzeit erfassen“ und „Aktivität erfassen“ (Callbacks `onAddMeal`, `onAddActivity`).
- Leerzustand ohne Daten: Zufuhr 0, freundlicher Satz „Noch nichts erfasst“.

### Ausdrücklich nicht enthalten
- Tagescheck und Abschluss (16), Getränke (17), Gewichtshinweis (19), Wochen-/Kumuliert-Ansichten (21), Diagramme.

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/balance/DayBudget.kt`, `OpenDaysNotice.kt`; Tests
- `feature-dashboard/src/main/kotlin/de/apps/kilocoach/dashboard/DashboardScreen.kt`, `DashboardViewModel.kt`, `DashboardUiState.kt`, `DashboardGraph.kt`, `DashboardDependencies.kt`; `strings.xml`
- `feature-dashboard/src/test/…/DashboardUiStateTest.kt`, `DashboardViewModelTest.kt`; `app/…/AppContainer.kt`, `KilocoachNavHost.kt`; READMEs `feature-dashboard`, `core-domain`

## Abhängigkeiten
- 12 (Route Erfassen mit Datum), 14 (Route Aktivität), 04 (`ObserveDaySummaries`, `DaySummary`), 08 (Shell, `HintCard`, `KcalText`). READMEs: `core-domain/README.md`, `core-ui/README.md`.

## Akzeptanzkriterien
1. [ ] Alle Werte kommen aus `DaySummary`; das Dashboard rechnet keine BMR-/TDEE-Formel.
2. [ ] Restbudget nutzt `DayBudget.remaining` (einmal in `core-domain`).
3. [ ] Hinweis offene Vortage erscheint nur bei ≥ 1 offenem Tag im Fenster, nie für Tage vor `startDate`, nie für heute.
4. [ ] Beim Übergang um 03:00 wechselt „heute“ ohne Neustart (Flow-Test).
5. [ ] Eine neue Mahlzeit oder Aktivität verändert die Anzeige ohne manuelles Neuladen.
6. [ ] `INVALID` zeigt einen sachlichen, nicht wertenden Hinweis.
7. [ ] Der Gewichtshinweis-Slot existiert und rendert nichts.
8. [ ] Schnellzugriffe öffnen Erfassen bzw. Aktivität.

## Testfälle
Automatisiert (Mann, 80 kg, Faktor 1,2, Zieldefizit 300, Mindestzufuhr 1530):
| Eingabe | Erwartung |
|---|---|
| TDEE 2328 (Aktivität 252,29 nach D-54), Zufuhr 1900 | Bilanz −428; Restbudget 2328 − 300 − 1900 = **128** |
| Zufuhr 2100 | Restbudget −72 → „72 kcal über dem Budget“ |
| Tag ohne Einträge (TDEE 2076) | Zufuhr 0, Bilanz −2076, Restbudget 1776, „Noch nichts erfasst“ |
| `OPEN`, Zufuhr 1000, Mindestzufuhr 1530 | Zeile „Noch 530 kcal bis zur Mindestzufuhr“ |
| `INVALID` (abgeschlossen, Zufuhr 1200) | Hinweiskarte sichtbar |
| `openPastDays`: heute 06-10, Start 06-01, OPEN an 06-03, 06-05, übrige CLOSED | Fenster 06-03…06-09: [06-03, 06-05] |
| Start 06-08, heute 06-10, 06-08 OPEN | [06-08]; 06-07 wird nicht beachtet |
| Heute 06-10, einziger OPEN-Tag ist 06-02 (außerhalb des 7-Tage-Fensters) | leer |
| Flow bei 06-10 02:59:30 → 03:00 | `today` wechselt von 06-09 auf 06-10, Zahlen setzen sich zurück |

### Manuelle Prüfung durch Nutzer
Gerät: Pixel 11 Pro (Android 17), Emulator API 31.
1. Frisch nach Onboarding: Dashboard zeigt TDEE = BMR · 1,2 (Mann 80 kg: 2.076 kcal), Zufuhr 0, Restbudget = 2.076 − Zieldefizit.
2. „Mahlzeit erfassen“ → Quesadilla 700 → zurück: Zufuhr 700, Bilanz und Restbudget angepasst.
3. „Aktivität erfassen“ → 30 min Aktivität → TDEE erhöht sich um die Aktivitäts-kcal.
4. Am Folgetag (Gerätedatum +1, vor 03:00 bleibt der Vortag) ohne Abschluss starten → Hinweis „1 Vortag ist noch offen“, Tippen öffnet das Erfassen für diesen Tag.
5. Gerätezeit 02:59 → 03:00 stellen → Dashboard springt auf den neuen Tag.

## Risiken
- Das Restbudget und der Mindestzufuhr-Hinweis (Auslöser: unter Mindestzufuhr bei offenem Tag) sind in PROJECT nicht definiert; als D-n festhalten.
- Frühmorgens ist die Bilanz wegen des vollen Tages-TDEE stark negativ; das Restbudget soll die Hauptzahl sein, damit der Nutzer nicht erschrickt.
- Fenster „7 Tage“ für offene Vortage ist ein Vorschlag (N4 nennt keins).

## Kontextbedarf
Mittel: [T2], [T5], [N4], [E3], [E5], D-7, D-24, `feature-dashboard/README.md`, `core-domain/README.md`.

## Agent-Zuschnitt
- **Sonnet:** `DayBudget`, `OpenDaysNotice`, ViewModel, Mapper, Screen, Tests.
- **Haiku:** Strings, README, Navigationsverdrahtung nach Muster.
- **Opus-Review:** Keine Formeldoubletten; Tonalität der Hinweise; Slot für 19; Fenster-/Starttag-Logik; Flow wechselt um 03:00 ohne Polling.
