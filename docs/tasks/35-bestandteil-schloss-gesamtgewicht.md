# 35 – Bestandteil-Editor: Schloss am Gesamtgewicht

## Klärung (2026-12-09, D-101/D-102)
- Nutzeridee, von Opus übernommen statt „Alle sperren“: Das Gesamtgewicht G bekommt ein eigenes Schloss. Es ist bei jedem Öffnen geschlossen (nicht gespeichert). Geschlossen gilt D-58 unverändert (R1–R6). Offen ändert eine Zutat nur sich selbst und G um die Differenz (G = Σ), andere Zutaten bleiben unverändert, keine Kappung R2; die Zutat wird wie bisher gesperrt (R1). Direkteingabe von G bei offenem Schloss: wie R4 (freie skalieren). Gilt auch für die Nachbearbeitung gespeicherter Foto-Einträge (26c), da dieselbe Seite. Siehe D-102 (ändert D-58).

## Ziel
Auf der Bearbeiten-Seite der Bestandteile lässt sich das Gesamtgewicht freigeben, damit eine einzelne Zutat geändert werden kann, ohne dass die anderen mitrechnen.

## Umfang
### Enthalten
- Die Rechenregeln liegen in `core-domain` (`domain/meal/MealComposition.kt`, D-58). Neues Feld `val totalOpen: Boolean = false` in `MealComposition` (nicht persistiert; beim Laden aus `CompositionCodec` bleibt es `false`, beim Reset `false`).
- `fun toggleTotalLock(): MealComposition` kehrt `totalOpen` um (wie R5: Werte springen nicht).
- `setComponentGrams(id, grams)`:
  - `totalOpen = false`: unverändert (R1–R3).
  - `totalOpen = true`: nur der Bestandteil `id` wird auf `grams` (≥ 0, keine Kappung, `clampedTo = null`) gesetzt und gesperrt (R1); alle anderen Gewichte und Sperren bleiben; `totalGrams = Σ Gramm` (Invariante), `portion` = ADJUSTED.
- `setTotalGrams(grams)` bei `totalOpen = true`: wie R4, aber ohne Sperre: gesperrte Zutaten bleiben, freie werden proportional (Verfahren der größten Reste, R8) skaliert, Untergrenze Σ gesperrt; sind alle gesperrt, bleibt G nicht editierbar (`totalEditable` wie bisher). Die Direkteingabe von G verhält sich also in beiden Schloss-Zuständen gleich (R4); das Schloss ändert nur die Zutat-Eingabe.
- `addComponent`/`removeComponent` (R6): unverändert; sie ändern G um das Gewicht in beiden Zuständen.
- `maxGramsFor(id)`: bei `totalOpen = true` `Int.MAX_VALUE`.
- UI `ComponentEditScreen.kt` (Eingabefeld G, Zeile 83): Schloss-Symbol am Gesamtgewichts-Feld (`ComponentRow`-Icons wiederverwenden), geschlossen als Standard. Tipp ruft `PhotoViewModel.onToggleTotalLock()` (neu, neben `onToggleLock`). Beschriftung/Hilfetext: geschlossen „Gesamtgewicht fest: Änderungen verteilen sich auf die freien Zutaten“, offen „Gesamtgewicht frei: nur diese Zutat ändert sich, das Gesamtgewicht passt sich an“. `contentDescription` für beide Zustände. Der Kappungshinweis (`ClampHint`) entfällt bei offenem Schloss.
- `PhotoViewModel` hält `composition` im Zustand; `totalOpen` lebt in `MealComposition` und wird deshalb bei „Reset“ (R9) und beim Öffnen eines gespeicherten Eintrags (`entryId`, 26c) auf `false` gesetzt. Beim Speichern fließt es nicht in `CompositionCodec`/`IntakeEntry.composition`.
- Dokumentation: D-58 R1–R4 bekommen den Verweis auf D-102; README core-domain und feature-intake.
### Ausdrücklich nicht enthalten
- „Alle sperren“, Speichern des Schloss-Zustands, Änderungen am BLS-Abgleich oder an Portionsreglern. Der Portionsregler (klein/mittel/groß) arbeitet unverändert über `applyPortion`.

## Betroffene Module und Dateien
- core-domain: `domain/meal/MealComposition.kt`; Test `MealCompositionTest.kt`
- feature-intake: `photo/edit/ComponentEditScreen.kt`, `photo/PhotoViewModel.kt` (`onToggleTotalLock`, Zustand/Reset), `res/values/strings.xml`; README.md; Test `PhotoViewModelTest`
- core-data: nur prüfen, dass `CompositionCodec` das neue Feld nicht schreibt (Test `CompositionCodecTest`)

## Abhängigkeiten
- 25b (`MealComposition`), 26a (Bearbeiten-Seite), 26c (gespeicherte Einträge). READMEs: core-domain, feature-intake.

## Akzeptanzkriterien
1. [ ] Beim Öffnen der Bearbeiten-Seite (neu oder gespeicherter Foto-Eintrag) ist das Gesamtgewicht-Schloss geschlossen; das Verhalten ist dann identisch zu D-58.
2. [ ] Bei offenem Schloss ändert eine Zutat nur sich selbst und G (G = Σ), andere Zutaten bleiben, es gibt keine Kappung; die Zutat ist danach gesperrt.
3. [ ] Direkteingabe von G bei offenem Schloss skaliert nur die freien Zutaten (wie R4); sind alle gesperrt, ist G nicht editierbar.
4. [ ] Das Schloss springt nicht auf andere Werte (nur Umschalten, wie R5), und Reset sowie erneutes Öffnen schließen es.
5. [ ] Das Schloss-Flag wird nicht gespeichert und steht nicht im Export.
6. [ ] Hinzufügen und Löschen (R6) verhalten sich in beiden Zuständen gleich; kcal werden aus den Gramm berechnet (kein neuer Rechenweg).
7. [ ] Kopfkommentare (D-53), READMEs, `scripts/check.sh` grün.

## Testfälle
Ausgangslage (alle drei frei, kcal/100 g: Nudeln 150, Sauce 80, Käse 400): Nudeln 200 g, Sauce 100 g, Käse 50 g, G = 350.
Automatisiert (`MealCompositionTest`):
- Geschlossen (Regression D-58): Nudeln auf 250 → Nudeln gesperrt 250, G 350, freie Sauce/Käse teilen 100 im Verhältnis 100:50 → Sauce 67, Käse 33 (größte Reste: 66,67 / 33,33).
- Geschlossen, Kappung: Käse gesperrt (50), Nudeln auf 400 → Obergrenze G − 50 = 300 (R2), `clampedTo = 300`, Sauce frei erhält den Rest 0.
- Offen: Nudeln auf 250 → Nudeln 250 (gesperrt), Sauce 100, Käse 50 unverändert, G = 400. kcal: 250 × 1,5 + 100 × 0,8 + 50 × 4 = 375 + 80 + 200 = 655.
- Offen, große Eingabe: Nudeln auf 1.000 → G = 1.150, keine Kappung, `clampedTo = null`.
- Offen, Reduzieren: Käse auf 0 → G = 300, Käse gesperrt 0.
- Offen, dann Zutat zweimal ändern: Nudeln 250, danach Sauce 60 → Nudeln 250, Sauce 60 gesperrt, Käse 50, G = 360.
- Direkt-G offen (wie R4): Nudeln gesperrt 200, G von 350 auf 450 → Sauce und Käse (frei, Σ 150) skalieren im Verhältnis 100:50 auf Σ 250 → Sauce 167, Käse 83 (größte Reste: 166,67 / 83,33), G 450.
- Direkt-G, alle gesperrt: `totalEditable = false`, `setTotalGrams` ändert nichts.
- Schloss öffnen/schließen ändert keine Gewichte (`toggleTotalLock` zweimal = Ausgangslage).
- Reset: `totalOpen = false`, Zusammensetzung wie Schätzung. Codec-Roundtrip einer Composition mit `totalOpen = true` ergibt `false`.
- Nach dem Öffnen im offenen Zustand und Schließen: weitere Zutatänderung verhält sich wieder nach D-58 (Verteilung auf freie).

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro, Block B14)
1. Foto-Erfassung (oder gespeicherten Foto-Eintrag antippen → „Bearbeiten“) → Bearbeiten-Seite: das Gesamtgewicht-Schloss ist geschlossen.
2. Bei geschlossenem Schloss eine Zutat ändern → andere Zutaten rechnen mit, Gesamtgewicht bleibt (wie bisher), Kappungshinweis bei zu hohem Wert.
3. Schloss am Gesamtgewicht öffnen → Werte springen nicht.
4. Eine Zutat von 200 auf 250 g ändern → nur diese Zutat ändert sich, das Gesamtgewicht steigt um 50 g, die anderen Zutaten bleiben; kcal-Summe passt zu den Gramm.
5. Eine Zutat sehr hoch setzen (z. B. 1.000 g) → keine Kappung.
6. Bei offenem Schloss das Gesamtgewicht direkt ändern → nur freie (nicht gesperrte) Zutaten skalieren.
7. Schloss schließen und eine Zutat ändern → wieder die Verteilung auf die freien Zutaten.
8. Speichern, Eintrag erneut öffnen und „Bearbeiten“ → das Schloss ist wieder geschlossen; „Zurücksetzen“ schließt es ebenfalls.

## Risiken
- Zwei verschiedene Bedeutungen von „gesperrt“ (Zutat-Schloss vs. G-Schloss) verwirren; Hilfetexte und Icons klar unterscheiden.
- `MealComposition` ist eine `data class` mit privatem `nextId`; neues Feld mit Standard `false` und Aufrufe über `copy` prüfen (Codec, Reset, `fromEstimate`, `PhotoViewModel`).
- Gleichheit/Zustand: `totalOpen` darf `canSave` und kcal nicht beeinflussen. `applyPortion` (Regler) und `totalOpen = true` zusammen: Regler skaliert nach den bisherigen Regeln, Schloss bleibt offen.

## Kontextbedarf
Klein: D-58 und D-102, `MealComposition.kt`, `MealCompositionTest.kt`, `ComponentEditScreen.kt`, `PhotoViewModel.kt` (Abschnitt Bearbeiten).

## Agent-Zuschnitt
- Sonnet: Domain-Logik und Tests, UI-Schloss, ViewModel.
- Haiku: strings, READMEs, D-58-Verweis.
- Opus-Review: geschlossen = D-58 unverändert (Regressionstests), Invariante G = Σ, keine Persistenz des Flags, größte-Reste-Rundung.
