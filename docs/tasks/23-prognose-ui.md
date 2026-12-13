# 23 – Prognose-UI

## Klärung (2026-12-07, D-83)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Nur `ForecastCard` mit **Plan** und **Ist mit Band**. Es entfallen: gestrichelte Linie „erwartet“ samt Legende, `CalibrationCard` mit „Übernehmen“ und Dialog, jedes Schreiben von `SettingsPeriod`. Akzeptanzkriterien 1, 5, 6 und Testfälle/Prüfschritte dazu entfallen.
- Opus: Die Karte steht im Gewicht-Tab unter dem Diagramm, über der Messliste. `ObserveForecast` liefert einen `ForecastState` (NoTarget, NoMeasurement, Ergebnis mit Plan und Ist). Ohne Zielgewicht nur der Hinweistext „Zielgewicht in den Einstellungen setzen“, ohne Link. Ziel erreicht: „Zielgewicht laut Trend erreicht“. Ohne Plan (Defizit 0): Planzeile entfällt.
- Opus: `WeightDependencies` bekommt nur, was `ObserveForecast` braucht; keine Änderung an core-ui (Diagramm bleibt wie in 20). Gerät für den Test: nur Pixel 11 Pro.

## Ziel
Die Prognose aus Aufgabe 22 wird sichtbar: Linie "erwartet" im Gewichtsdiagramm, Prognosekarten (Plan und Ist mit Datum und Band), neutraler Abweichungshinweis und ein Kalibrierungsvorschlag, der nur manuell übernommen wird.

## Umfang
### Enthalten
- Dritte Serie "erwartet laut Bilanz" (`LINE_DASHED`) im Diagramm von Aufgabe 20, Daten aus `ExpectedSeries`. Legende unter dem Diagramm (Punkte = Messungen, Linie = Trend, gestrichelt = erwartet).
- `ForecastCard` in feature-weight: "Plan: Zielgewicht voraussichtlich am 18.02.2027 (Schätzung)" und "Aktueller Verlauf: 03.01.2027, möglich zwischen 01.01.2027 und 06.01.2027 (Schätzung)". Zustände: kein Zielgewicht (Hinweis "Zielgewicht in den Einstellungen setzen"), `TooLittleData` ("zu wenig Daten, mindestens 7 abgeschlossene Tage"), `NotReachable` ("Zielgewicht bei aktuellem Verlauf nicht erreichbar", D-21), `latest = null` ("frühestens am …"), Ziel erreicht. Das Wort "Schätzung" steht immer an der Zahl ([G5]).
- *Entfällt (D-73), nicht umsetzen:* `DivergenceHint`: neutrale Karte "Trend und Bilanz weichen seit 21 Tagen um mehr als 1,0 kg ab. Mögliche Ursachen: Wassereinlagerungen, ungenaue Kalorienangaben, vergessene Einträge, geänderter Alltag." Keine Wertung, keine Schaltfläche (nicht gefordert, [U2]).
- `CalibrationCard`: zeigt nur bei Ergebnis von `Calibration.suggest`: "Dein Alltagsumsatz scheint höher/niedriger zu sein. Vorschlag Basisfaktor: 1,35 (aktuell 1,20)." Faktoren immer mit zwei Nachkommastellen. Bei `clamped` zusätzlich: "Die Abweichung ist größer als der einstellbare Bereich. Prüfe auch, ob Einträge fehlen oder zu niedrig sind." Button "Übernehmen" ruft `SettingsRepository` und erzeugt eine neue `SettingsPeriod(validFrom = heute, baseFactor = Vorschlag, targetDeficitKcal = bisher)` nach D-8. Vorher Bestätigungsdialog mit Satz "Gilt ab heute, vergangene Tage bleiben unverändert." Kein Auto-Übernehmen.
- Use Case `ObserveForecast` in core-domain (kombiniert Repositories, Trend, Summaries zu einem `ForecastState`), damit die UI nur ein Flow-Objekt hat.
### Ausdrücklich nicht enthalten
- Neue Formeln (alles aus 22), Push bei Abweichung, automatische Kalibrierung.

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/forecast/ObserveForecast.kt (+ Test)
- feature-weight/src/main/kotlin/de/apps/kilocoach/weight/ForecastCard.kt, DivergenceHint.kt, CalibrationCard.kt, WeightViewModel.kt, WeightChartSection.kt, WeightDependencies.kt
- feature-weight/src/main/res/values/strings.xml, README von feature-weight
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt

## Abhängigkeiten
- 20: Diagramm. 22: Forecast, ExpectedSeries, Divergence, Calibration. 10: Einstellungen. 06: SettingsRepository/Perioden.
- READMEs: core-domain, core-ui (Diagramm), feature-weight, feature-profile.

## Akzeptanzkriterien
1. [ ] Gestrichelte "erwartet"-Linie erscheint im Diagramm und folgt `ExpectedSeries` (Stichprobe: 3 Punkte stimmen mit dem Domain-Test überein).
2. [ ] Jede Prognosezahl trägt "Schätzung"; alle Sonderzustände haben einen Text.
3. [ ] Datumsformat deutsch (TT.MM.JJJJ), Band als "zwischen … und …".
4. [ ] *Entfällt (D-73).* Abweichungshinweis erscheint nur bei erfüllter 21-Tage-Regel und ist wertfrei formuliert.
5. [ ] "Übernehmen" erzeugt genau eine neue `SettingsPeriod` ab heute; frühere Perioden bleiben unverändert; ohne Bestätigung passiert nichts.
6. [ ] Nach Übernahme verschwindet der Vorschlag (Faktor = Vorschlag).
7. [ ] *Entfällt (D-73).* Der Schwellenwert aus `AppSettings.divergenceThresholdKg` (Einstellung existiert seit Aufgabe 10) wirkt auf `Divergence.detect`.
8. [ ] Keine Rechenlogik im UI. `scripts/check.sh` grün.

## Testfälle
Automatisiert:
- ViewModel mit Fake-Forecast: Plan 77 Tage ab 2026-12-03 → Text "18.02.2027"; Ist früh 2027-01-01 / spät 2027-01-06 → "zwischen 01.01.2027 und 06.01.2027".
- `NotReachable` → exakt der D-21-Text. `TooLittleData` → "zu wenig Daten".
- Kalibrierung 1,20 → 1,35: Klick "Übernehmen" + Bestätigung → `SettingsRepository.upsertPeriod(validFrom = heute, baseFactor = 1.35, targetDeficitKcal = unverändert)` genau einmal. Abbrechen → keine Schreibung.
- Vorschlag 1,00 mit `clamped` → Karte zeigt den Zusatzsatz; ohne `clamped` fehlt er.
- `ObserveForecast`: ohne Zielgewicht → `NoTarget`; mit Ziel und 6 Tagen → Plan vorhanden, Ist `TooLittleData`.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro, Emulator API 34)
1. Gewicht-Tab mit Zielgewicht und ≥ 7 abgeschlossenen Tagen: Prognosekarte zeigt Plan und Ist mit "Schätzung".
2. Zielgewicht entfernen → Hinweis statt Karte.
3. Gestrichelte Linie sichtbar, Legende verständlich, hell und dunkel.
4. *Entfällt (D-73).* Testdaten (Import-Datei) mit 21+ Tagen Abweichung → Hinweis erscheint, Wortlaut neutral.
5. Kalibrierungsvorschlag → "Übernehmen" → Einstellungen zeigen neuen Faktor; ein Tag vor heute behält alte Bilanz (Tagescheck vergleichen).
6. Schwellenwert in den Einstellungen auf 3,0 setzen (Aufgabe 10) → Hinweis verschwindet.

## Risiken
- Prognosezahlen können als Versprechen gelesen werden; "Schätzung" und Band sind Pflicht.
- Kalibrierungsvorschlag ändert Bilanzen künftiger Tage; Wortlaut klar halten.

## Kontextbedarf
Mittel: READMEs core-domain (22), core-ui, feature-weight, feature-profile; [G4]–[G7], D-8, D-21 bis D-23, D-55.

## Agent-Zuschnitt
- Sonnet: Karten, Chart-Serie, `ObserveForecast`, Einstellungsfeld, Tests.
- Haiku: strings, Legende, README.
- Opus-Review: kein Auto-Übernehmen, neue Periode statt Überschreiben (D-8), "Schätzung" überall, neutrale Texte, Features nicht untereinander abhängig.
