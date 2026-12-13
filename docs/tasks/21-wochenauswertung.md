# 21 – Wochenauswertung und kumulierte Bilanz

## Klärung (2026-12-07, D-83)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Zugang über eine **Dashboard-Karte „Diese Woche“** auf „Heute“: „⌀ −80 kcal/Tag · Summe −240 kcal · 3 von 3 Tagen“ (⌀ und Summe immer zusammen, [T8]); bei x < 3 „zu wenig Daten · 2 von 3 Tagen“. Ein Tipp öffnet `WeeksRoute` im Back-Stack von „Heute“ (Zurück → Dashboard). Kein zusätzlicher Link.
- Abgeschlossen heißt nach D-81: vergangener Tag mit mindestens einer Mahlzeit; UNGÜLTIG (unter Mindestzufuhr) zählt nicht. Kein manuelles Abschließen mehr; die Prüfschritte unten sind entsprechend zu lesen („Mahlzeit an einem Vortag eintragen“ statt „abschließen“).
- Opus: Kopfkarte „Seit Start“ zeigt Soll, Ist und „Differenz zum Plan +660 kcal“ mit Zusatz „(weniger Defizit als geplant)“ bzw. bei negativ „(mehr Defizit als geplant)“, bei 0 kein Zusatz. Konvention Differenz = Ist − Soll.
- Opus: Keine Zeile „1 ungültig“. Wochen ohne gültige Tage erscheinen trotzdem (mit „zu wenig Daten · 0 von 7 Tagen“). Gerät für den Test: nur Pixel 11 Pro.

## Ziel
Ein Screen zeigt die aktuelle und vergangene Wochen mit ⌀ Tagesbilanz, Summe und "x von n Tagen" ([T6]–[T8], D-24) sowie die kumulierte Bilanz seit Start (Soll, Ist, Differenz).

## Umfang
### Enthalten
- `WeeksScreen(state, onEvent)` und `WeeksViewModel` in feature-dashboard: Liste der Wochen (neueste oben, ab Woche des Starttags D-25), je Woche Karte mit Zeitraum "Mo 24.11. – So 30.11.", ⌀ (ganze kcal/Tag, D-15), Summe, "x von n Tagen".
- Weniger als 3 gültige abgeschlossene Tage ([T7]) → statt Zahlen "zu wenig Daten" und "x von n Tagen".
- Teilwochen: erste Woche ab Starttag, laufende Woche nur bis heute (D-24). Das Ergebnis kommt unverändert aus `WeekAggregator` (Aufgabe 04). Es gibt hier keine eigene Formel.
- Kopfkarte "Seit Start" aus `CumulativeBalance` (Aufgabe 04): Soll (Σ Zieldefizit gültiger Tage, negativ dargestellt), Ist (Σ Tagesbilanz), Differenz. Vorgeschlagene Konvention (in README festhalten): **Differenz = Ist − Soll**; positiv heißt weniger Defizit als geplant.
- ⌀ und Summe stehen immer nebeneinander ([T8]). OFFENE und UNGÜLTIGE Tage fehlen ([T3]); optional dezent "1 ungültig" als Zeile.
- Zugang: Karte/Link "Wochen" im Dashboard (kleine Ergänzung in feature-dashboard) und Route `WeeksRoute`.
- Daten über `ObserveDaySummaries` (Zeitraum Starttag..heute).
### Ausdrücklich nicht enthalten
- Prognose und Abweichungshinweis (22/23), Diagramme, Gamification (30).

## Betroffene Module und Dateien
- feature-dashboard/src/main/kotlin/de/apps/kilocoach/dashboard/weeks/WeeksScreen.kt, WeeksViewModel.kt, WeekCard.kt, CumulativeCard.kt, WeeksRoute.kt
- feature-dashboard/src/main/kotlin/de/apps/kilocoach/dashboard/DashboardScreen.kt (Link), DashboardGraph.kt, DashboardDependencies.kt (falls Aggregatoren nicht schon enthalten)
- feature-dashboard/src/main/res/values/strings.xml, feature-dashboard/README.md
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt (Verdrahtung)

## Abhängigkeiten
- 16: Tagescheck-/Dashboard-Navigation. 04: `WeekAggregator`, `CumulativeBalance`, `ObserveDaySummaries`, `DaySummary`.
- READMEs: core-domain (04), feature-dashboard, core-ui.

## Akzeptanzkriterien
1. [ ] Jede Woche zeigt ⌀, Summe und "x von n Tagen" aus `WeekAggregator`.
2. [ ] Bei x < 3 steht "zu wenig Daten", keine Zahlen für ⌀ und Summe.
3. [ ] Erste Woche beginnt am Starttag (n = Tage ab Starttag), laufende Woche zählt nur Tage bis heute.
4. [ ] UNGÜLTIGE und OFFENE Tage zählen weder in x noch in ⌀/Summe.
5. [ ] "Seit Start" zeigt Soll, Ist, Differenz mit Vorzeichen; Soll nutzt das am jeweiligen Tag gültige Zieldefizit (D-8).
6. [ ] Wochenwechsel am Montag 03:00 ([T1]/[T6]): ein Tag vor 03:00 gehört zur alten Woche.
7. [ ] Nachträgliches Abschließen eines Tags aktualisiert die Anzeige ohne Neustart (Flow).
8. [ ] `scripts/check.sh` grün.

## Testfälle
Automatisiert (ViewModel/Mapper mit Fake-`DaySummary`-Listen; Rechnung selbst liegt in 04):
- Kontrollbeispiel [T9]: Mo −150, Di −120, Mi +30, alle gültig abgeschlossen → Anzeige "⌀ −80 kcal/Tag", "Summe −240 kcal", "3 von 3 Tagen" (laufende Woche, heute = Mittwoch).
- Vergangene volle Woche mit denselben 3 gültigen Tagen, 4 offen → "3 von 7 Tagen", ⌀ −80.
- 2 gültige + 1 UNGÜLTIG → x = 2 → "zu wenig Daten", "2 von 7 Tagen".
- Start am Donnerstag, erste Woche vollständig → "x von 4 Tagen" (Do–So).
- Kumuliert: 3 abgeschlossene Tage, Zieldefizit je 300, Bilanzen −150/−120/+30 → Soll −900, Ist −240, Differenz +660.
- Mit Periodenwechsel (Tag 1–2 Defizit 300, Tag 3 Defizit 400) → Soll −1000.
- Leere Historie (nur Starttag, offen) → "Noch keine abgeschlossenen Tage", keine Division durch 0.
- Formatierung: −80 → "−80 kcal/Tag" mit Minuszeichen U+2212 und Tausenderpunkt ("−1.250").

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro, Emulator API 34)
1. Dashboard → "Wochen": aktuelle Woche und Vorwochen erscheinen.
2. Nur 2 Tage abgeschlossen → "zu wenig Daten"; dritten abschließen → ⌀ und Summe erscheinen und stimmen mit den Tagescheck-Bilanzen überein (Taschenrechner).
3. Ungültigen Tag abschließen → zählt nicht, "x von n" bleibt unverändert.
4. Eintrag in abgeschlossenem Vortag ergänzen → Wochenwerte ändern sich.
5. Kopfkarte "Seit Start": Soll/Ist/Differenz plausibel nachrechnen.

## Risiken
- Vorzeichenkonvention der Differenz ist in [T8] nicht festgelegt (siehe Vorschlag oben); Entscheidung als D-n festhalten.
- Lange Listen bei vielen Wochen: `LazyColumn`, keine Vorberechnung im Composable.

## Kontextbedarf
Klein: README core-domain (04) und feature-dashboard, [T6]–[T9], D-24.

## Agent-Zuschnitt
- Sonnet: ViewModel, Screen, Karten, Verdrahtung, Tests.
- Haiku: strings, README, Formatierungstests.
- Opus-Review: keine zweite Aggregationsformel im UI, Teilwochen und "x von n" korrekt, ⌀ und Summe immer gemeinsam, Konvention dokumentiert.
