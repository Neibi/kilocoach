# 25b – Domain: Mahlzeit-Zusammensetzung
## Klärung (2026-12-07, D-86)
Diese Punkte gehen dem Rest der Datei vor.
- Opus: Keine Rückfragen nötig, reine Domain. Zahlen wie unten.

## Ziel
Portionsregler und Bearbeitungsregeln für Bestandteile (D-57, D-58) liegen als reine, vollständig getestete Funktionen in core-domain. Foto-UI (26), Bearbeiten-Seite (26a) und Barcode (26b) rechnen nur über diese Funktionen.

## Umfang
### Enthalten
- `MealComponent(id, name, grams: Int, kcalPer100g: Double, locked: Boolean, source: KcalSource { BLS, AI, USER }, blsCode: String?)`.
- `MealComposition` (unveränderlich, jede Operation liefert einen neuen Stand): `name`, `components`, `totalGrams`, `portion: PortionChoice { SMALL, MEDIUM, LARGE, ADJUSTED }`, `baseline` (Stand der KI-Schätzung nach BLS-Abgleich, für Reset und Regler), `editable` (false im Fallback).
  - `fromEstimate(estimate, resolved)`, `kcal(): Int` (Σ `Nutrition.kcalFor`, gerundet erst am Ende, D-15), `canSave` (1–5000 kcal, D-41).
  - R1/R2: `setComponentGrams(id, g)` sperrt, kappt auf `maxGramsFor(id)` und verteilt den Rest auf die freien Bestandteile. Ergebnis enthält `clampedTo: Int?` für den Hinweis.
  - R3: Ist der Bestandteil der letzte freie, ändert sich `totalGrams`.
  - R4: `setTotalGrams(g)` kappt auf `minTotalGrams()` = Σ gesperrt und skaliert die freien. Nicht erlaubt, wenn alle gesperrt sind (`totalEditable = false`). Setzt `portion = ADJUSTED`.
  - R5: `toggleLock(id)` ändert nur das Sperrkennzeichen.
  - R6: `addComponent(name, grams, kcalPer100g, source, blsCode?)` gesperrt, `totalGrams` += grams. `removeComponent(id)` mit `totalGrams` −= grams, nicht für den letzten Bestandteil.
  - R7: `setKcalPer100g(id, value, source, blsCode?)` ändert keine Gewichte.
  - D-57: `applyPortion(choice, factors)`: G = round(Faktor × baseline.totalGrams), mindestens Σ gesperrt, Rest auf die freien.
  - R9: `reset()` → baseline, keine Sperren, MEDIUM.
  - Fallback (nur `fallbackKcal`): `editable = false`, `kcal()` = round(Faktor × fallbackKcal).
- `PortionFactors(small = 0.75, large = 1.25)` mit Bereichen klein 0,50–0,95 und groß 1,05–2,00, `snap` auf 0,05, mittel fest 1,00.
- `Distribution.largestRemainder(total: Int, weights: List<Int>): List<Int>` (R8: Summe exakt `total`, bei Gleichstand gewinnt die Listenreihenfolge, alle Gewichte 0 → gleichmäßig).
### Ausdrücklich nicht enthalten
- UI, Persistenz (Bestandteile werden nie gespeichert), BLS-Suche (25a), KI-Aufruf (25).

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/meal/MealComponent.kt, MealComposition.kt, PortionFactors.kt, Distribution.kt
- core-domain/src/test/kotlin/de/apps/kilocoach/domain/meal/MealCompositionTest.kt, PortionFactorsTest.kt, DistributionTest.kt
- core-domain/README.md

## Abhängigkeiten
- 25: `MealEstimate`, `EstimatedComponent`, `Nutrition.kcalFor`. README core-domain.

## Akzeptanzkriterien
1. [ ] Alle Fälle unten sind Tests und grün; nach jeder Operation gilt Σ Gramm = `totalGrams`.
2. [ ] Keine Operation verändert gesperrte Bestandteile außer dem direkt bearbeiteten.
3. [ ] Die kcal-Formel gibt es nur in `Nutrition.kcalFor`, gerundet wird nur in `kcal()`.
4. [ ] Keine Android-Abhängigkeit, kein `Clock`.
5. [ ] `scripts/check.sh` grün.

## Testfälle
Ausgangslage A (KI, keine BLS-Treffer): Spaghetti 250 g (150), Soße 150 g (110), Parmesan 10 g (390), Öl 10 g (884). G 420, kcal 375 + 165 + 39 + 88,4 = 667,4 → 667.
- T1 `setComponentGrams(Spaghetti, 200)` → Spaghetti gesperrt; 220 g auf 150/10/10 → 194,1 / 12,9 / 12,9 → größte Reste: 194 / 13 / 13. G 420, kcal 300 + 213,4 + 50,7 + 114,92 = 679,02 → 679.
- T2 nach T1: `maxGramsFor(Soße)` = 220; `setComponentGrams(Soße, 250)` → 220, `clampedTo = 220`.
- T3 nach T1: `setTotalGrams(520)` → Spaghetti 200; 320 g auf 194/13/13 → 282 / 19 / 19; `portion = ADJUSTED`.
- T4 nach T1: `minTotalGrams()` = 200; `setTotalGrams(150)` → 200, alle freien 0 g.
- T5 aus A: Spaghetti 250, Soße 150, Parmesan 10 nacheinander setzen (alle gesperrt, Öl bleibt 10), dann `setComponentGrams(Öl, 30)` → letzter freier, G 440, kcal 375 + 165 + 39 + 265,2 = 844,2 → 844.
- T6 nach T1: `toggleLock(Spaghetti)` → 200 g bleiben; dann `setComponentGrams(Soße, 100)` → 320 g auf 200/13/13 → 283 / 19 / 18 (Gleichstand Parmesan/Öl, Parmesan steht vorn).
- T7 aus A: `addComponent("Butter", 10, 741)` → gesperrt, G 430, kcal +74,1; `removeComponent(Butter)` → G 420. Letzten Bestandteil löschen → abgelehnt.
- T8 aus A: `applyPortion(SMALL, 0,75)` → G 315; 187,5 / 112,5 / 7,5 / 7,5 → 188 / 113 / 7 / 7; kcal 282 + 124,3 + 27,3 + 61,88 = 495,48 → 495.
- T9 nach T1: `applyPortion(LARGE, 1,25)` → G 525, Spaghetti 200, 325 g auf 194/13/13 → 287 / 19 / 19.
- T10 nach T3 (ADJUSTED): `applyPortion(MEDIUM)` → G 420, Spaghetti bleibt 200.
- T11 nach beliebigen Schritten: `reset()` == Ausgangslage A, MEDIUM, keine Sperren.
- T12 `setKcalPer100g(Öl, 900, USER)` → Gewichte gleich, kcal 667,4 − 88,4 + 90 = 669.
- T13 alle gesperrt → `totalEditable = false`.
- T14 Fallback `{Pizza, 850}`: klein → 638 (637,5), mittel → 850, groß → 1063 (1062,5); `editable = false`.
- `PortionFactors`: snap(0,73) → 0,75; klein 1,00 oder 0,45 abgelehnt; groß 2,05 abgelehnt.
- `Distribution`: (10, [1, 1, 1]) → 4 / 3 / 3; (0, [5, 5]) → 0 / 0; (9, [0, 0, 0]) → 3 / 3 / 3.

### Manuelle Prüfung durch Nutzer
Keine (reine Domain). Der Nutzer prüft das Verhalten in 26 und 26a.

## Risiken
- Rundungsfehler beim Verteilen führen zu Summen ≠ G. Deshalb die Invariante in jedem Test.
- Das Verhalten in Grenzfällen (alles gesperrt, 0 g) ist für Nutzer schwer vorherzusehen. Die UI in 26a muss es mit Hinweisen erklären.

## Kontextbedarf
Klein: README core-domain, D-15, D-41, D-56 bis D-58.

## Agent-Zuschnitt
- Sonnet: Modelle, Operationen, Tests mit genau den Zahlen oben.
- Haiku: README-Abschnitt.
- Opus-Review: Zahlen nachrechnen, Invariante Σ = G, gesperrte Bestandteile unberührt, Formel nur einmal.
