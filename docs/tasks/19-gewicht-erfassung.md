# 19 – Gewicht erfassen, Liste, Trendzahl

## Klärung (2026-12-06, D-79)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Gewicht wird nur noch im Gewicht-Tab eingetragen. Im Profil fällt das Eingabefeld weg. Das Profil zeigt weiter Startgewicht, Ist (mit BMI) und Trend (D-72), nur als Anzeige. Das Onboarding fragt das Startgewicht wie bisher ab.
- Die Startmessung steht in der Liste und kann wie jede andere bearbeitet werden (Korrektur nach D-72). Löschen ist für sie gesperrt (kein Papierkorb), denn sie ist das Startgewicht.
- Bedienung wie bei den Gerichten (D-75): Bearbeiten über das Stift-Symbol, Löschen über einen Dialog plus „Rückgängig“-Snackbar.
- Den Dashboard-Hinweis gibt es ab 2 Tagen wie geplant. Der Tab „Gewicht“ existiert schon (D-77), hier wird nur sein Inhalt gebaut.
## Ziel
Gewichtsmessungen erfassen, bearbeiten und löschen. Die Hauptzahl ist das Trendgewicht mit kg/Woche ([G2], [G3], [G4]); das Dashboard erinnert dezent, wenn die letzte Messung ≥ 2 Tage alt ist ([G1], D-29).

## Umfang
### Enthalten
- Screen `WeightScreen(state, onEvent)` und `WeightViewModel` in feature-weight: Hauptzahl "Trend x,x kg" (1 Nachkommastelle, D-15), darunter "±0,xx kg/Woche" (2 Nachkommastellen), Liste der Messungen (neueste oben) mit Bearbeiten und Löschen (Bestätigung).
- Erfassungsdialog: Datum (Standard: heutiger logischer Tag [T1], nicht vor Starttag D-25, nicht in der Zukunft), kg mit 1 Nachkommastelle (Dezimalkomma, 30,0–300,0). Eingabe wird auf 0,1 gerundet.
- Zeitstempel (Vorschlag): heute = `Clock.now()`, anderer Tag = 12:00 Ortszeit dieses Tages; `logicalDate` explizit gespeichert.
- Trendberechnung nur über `WeightTrend` (Aufgabe 03), keine eigene Formel. Mehrere Messungen am Tag werden dort gemittelt.
- Use Case `WeightReminder.isDue(lastMeasurementDate: LogicalDate?, today: LogicalDate, profileCreated: LogicalDate): Boolean` in core-domain: fällig, wenn `today − letzte ≥ 2` Tage. Ohne Messung zählt `profileCreated` als letzte (P2).
- `WeightReminderHint` Composable-Daten: `DashboardDependencies.weightReminderDue: Flow<Boolean>` (feature-dashboard zeigt dezente Hinweiskarte "Letzte Wägung vor n Tagen" mit Button "Gewicht eintragen" per Callback). `:app` verdrahtet aus `WeightRepository` und `WeightReminder`.
- Navigation: Route `WeightRoute`, Eintrag in der flachen Navigation (Aufgabe 08).
### Ausdrücklich nicht enthalten
- Diagramm (Aufgabe 20), Prognose (22/23), Push-Erinnerung (D-29), Health-Connect-Gewicht.

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/weight/WeightReminder.kt (+ Test)
- feature-weight/src/main/kotlin/de/apps/kilocoach/weight/WeightScreen.kt, WeightViewModel.kt, WeightEditDialog.kt, WeightDependencies.kt, WeightGraph.kt
- feature-weight/src/main/res/values/strings.xml, feature-weight/README.md
- feature-dashboard/src/main/kotlin/de/apps/kilocoach/dashboard/DashboardDependencies.kt, DashboardScreen.kt (Hinweiskarte)
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt, NavHost-Datei

## Abhängigkeiten
- 08: App-Shell, Navigation. 03: `WeightTrend` (Trendwert am Tag, kg/Woche). 05: `WeightRepository`. 15: Dashboard-Modul (die Hinweiskarte ergänzt es). Falls 15 noch fehlt: Hinweis-Teil zurückstellen und in der Abschlussnotiz nennen.
- READMEs: core-domain, core-ui, feature-weight, feature-dashboard.

## Akzeptanzkriterien
1. [ ] Messung erfassen, bearbeiten, löschen funktioniert; die Liste ist nach Datum absteigend.
2. [ ] Standarddatum ist der logische heutige Tag (02:30 → Vortag).
3. [ ] Eingaben außerhalb 30,0–300,0 oder Datum außerhalb Starttag..heute werden abgelehnt.
4. [ ] Hauptzahl und kg/Woche kommen ausschließlich aus `WeightTrend`; Format 1 bzw. 2 Nachkommastellen mit Dezimalkomma.
5. [ ] Ohne ausreichend Historie für [G3] zeigt der Screen "–" statt einer Zahl.
6. [ ] `WeightReminder` liefert die Werte unten; Hinweis erscheint im Dashboard und verschwindet nach Erfassung.
7. [ ] Kein Import von feature-dashboard in feature-weight oder umgekehrt.
8. [ ] `scripts/check.sh` grün.

## Testfälle
Automatisiert:
- `isDue(last = 2026-12-01, today = 2026-12-03)` → true (2 Tage). `last = 12-02` → false (1 Tag). `last = 12-03` → false. `last = null`, `profileCreated = 2026-11-30` → true.
- Eingabeparser: "79,64" → 79,6; "80" → 80,0; "29,9" → Fehler; "300,1" → Fehler; "abc" → Fehler.
- Formatter: Trend 79.6 → "79,6 kg"; Differenz −0,8 über 2 Wochen → −0,40 → "−0,40 kg/Woche"; +0,05 → "+0,05 kg/Woche".
- ViewModel mit Fake-Repository: Speichern bei Start 2026-11-20, Datum 2026-11-19 → abgelehnt. Löschen entfernt den Eintrag; Trend wird neu berechnet (Beispiel: Messungen 80,0 und 79,0 desselben Tages → Tageswert 79,5).
- Zeit: Clock = 2026-12-04T01:30 Berlin → Vorgabedatum 2026-12-03.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro, Emulator API 34)
1. Gewicht-Tab öffnen → Profilgewicht als erste Messung und Trend-Hauptzahl sichtbar.
2. "Gewicht erfassen": 79,6 eingeben → Eintrag in der Liste, Trend ändert sich plausibel.
3. Eintrag bearbeiten (79,2) und löschen (Bestätigung) → Liste und Trend aktualisieren sich.
4. Messung mit Datum vor zwei Tagen anlegen, keine neuere → Dashboard zeigt den Hinweis; eine heutige Messung entfernt ihn.
5. Dunkelmodus und große Schrift: Zahlen werden nicht abgeschnitten.

## Risiken
- Geklärt in 09 (D-72): Das Onboarding legt die Startmessung als `WeightMeasurement` an. Am Starttag ersetzt eine neue Eingabe diese Messung statt eine zweite anzulegen; das gilt auch für die Erfassung hier.
- Zeitstempel für nachgetragene Tage beeinflusst nur die Reihenfolge innerhalb eines Tages, nicht den Trend (Tagesmittel).

## Kontextbedarf
Klein: READMEs core-domain (WeightTrend) und feature-weight, [G1]–[G3], D-15, D-29.

## Agent-Zuschnitt
- Sonnet: Screen, ViewModel, Dialog, `WeightReminder`, Dashboard-Hinweis, Verdrahtung, Tests.
- Haiku: strings, README, Formatierungstests ergänzen.
- Opus-Review: keine duplizierte Trendformel, Rundung nur bei der Anzeige, Modulgrenzen, Tagesbezug [T1].
