# 34 – Getränke-Reiter, Barcode in Foto, Getränk ergänzen, Dashboard-Schnellzugriff

## Klärung (2026-12-09, D-101/D-102)
- Nutzer (C): Getränke im Tagescheck haben dieselbe Struktur wie Mahlzeiten und Aktivitäten: Überschrift mit Summe, darunter die Getränke-Karten des Tages mit ihren Mengen-Knöpfen (wie bisher), darunter der Knopf „Getränk ergänzen“. Der öffnet den Mahlzeiten-Tab im Reiter „Getränke“ für diesen Tag (gleicher Back-Stack wie D-78). Der Typauswahl-Knopf „Getränk hinzufügen“ und der Link „Getränke verwalten“ wandern in den Reiter.
- Nutzer (D): Reiter im Mahlzeiten-Tab: Manuell, Liste, Foto, Getränke. BARCODE entfällt als Reiter; im Foto-Modus kommt neben „Foto aufnehmen“ und „Aus Galerie“ ein Knopf „Barcode scannen“ (gleicher Ablauf wie bisher). Reiter Getränke: alle Getränkesorten als Karten mit Mengen-Knöpfen (wie im Tagescheck, Tippen addiert sofort zum gewählten Tag), Summe, „Getränke verwalten“ (bestehende `DrinkTypesRoute`). Tagesauswahl wie bei den anderen Reitern.
- Nutzer (E): Dashboard-Schnellzugriff „Getränk erfassen“ neben „Mahlzeit erfassen“ und „Aktivität erfassen“ → Mahlzeiten-Tab, Reiter Getränke, heute.
- Nutzer (F): Jeder Mengen-Knopf zeigt den Tageszähler („+0,5 l ×2“, bei 0 ohne Zähler). Daten und Logik: Aufgabe 33.
- Opus: Eine gemeinsame Karten-Composable für Tagescheck und Reiter. „Rückgängig“ nimmt auch den Zähler zurück, „Zurücksetzen“ und „Löschen“ leeren ihn.

## Ziel
Getränke lassen sich im Mahlzeiten-Tab erfassen, der Tagescheck verweist dorthin, der Barcode steckt im Foto-Reiter, und die Mengen-Knöpfe zeigen ihren Zähler.

## Umfang
### Enthalten
- `InputMode`: `MANUAL, LIST, PHOTO, DRINKS` (BARCODE entfällt). `availableInputModes` in `IntakeScreen.kt` und `InputModeSwitch` entsprechend; neuer String `intake_mode_drinks` = „Getränke“. Vier Chips: ggf. kurze Beschriftung prüfen.
- `IntakeRoute(dateIso: String? = null, mode: InputMode? = null)` (Routes.kt); `IntakeGraph` übergibt `route.mode` an `IntakeScreen`; `rememberSaveable { mutableStateOf(initialMode ?: MANUAL) }`. Der `IntakeViewModel` bleibt unverändert.
- Foto-Reiter: unter „Foto aufnehmen“ und „Aus Galerie“ ein dritter Knopf „Barcode scannen“. Er schaltet im Reiter auf die vorhandene `BarcodeEntry`-Ansicht (`barcode/BarcodeEntryScreen.kt`, Zustand `rememberSaveable showBarcode`); `onManual` und `onSaved` führen wie bisher nach „Manuell“. Zurück aus dem Scanner führt zum Foto-Reiter (Zustand zurücksetzen).
- Reiter Getränke (`DrinksTab`, neu in `intake/drinks/`): nutzt `DrinksViewModel` für den gewählten Tag (Schlüssel `drinks-$date`, wechselt mit der Tagesauswahl), `showAllTypes = true`: alle Typen (alphabetisch) als Karten, auch mit 0 l. Darüber/darunter die Summe `drinks_sum`, ganz unten „Getränke verwalten“ (`onOpenDrinkTypes` → `DrinkTypesRoute`, neuer Callback von `IntakeGraph`). Keine Typauswahl nötig. Leere Typenliste: Hinweis mit Link zum Verwalten. Die Tagesliste und Summe der Mahlzeiten erscheinen nur im Reiter Manuell (D-91, unverändert).
- Gemeinsame Karte `DrinkCard(row: DrinkRow, onAmount, onReset, onUndo, onDelete)` (aus `DrinksSection.kt` herausgelöst): Name und Liter/kcal, Mengen-Knöpfe (`AssistChip`) mit Zähler `+ 0,5 l ×2` (Zähler nur bei ≥ 1), „Zurücksetzen“, „Rückgängig“, Papierkorb. `contentDescription` der Knöpfe: „0,5 Liter, zweimal getippt“.
- `DrinkRow` bekommt `taps: Map<Int, Int>` (aus `IntakeEntry.drinkTaps` summiert über die Einträge des Typs). `DrinksViewModel`: `onAmount` zählt `DrinkTapCounts.add` und übergibt `tapsByType` an `SaveDrinks`, aber nur wenn die Liter wegen des 10-l-Deckels tatsächlich steigen; der Undo-Verlauf speichert je Schritt (Liter, Zähler) statt nur Liter; `onReset`/`onDelete` leeren den Zähler (Liter 0 löscht den Eintrag).
- `DrinksSection` (Tagescheck-Slot, `:app` bleibt Verdrahtung): Überschrift „Getränke“ links, Summe rechts (`drinks_sum` als Zahl mit Einheit, gleiche Optik wie die anderen Abschnittsköpfe aus 32), Karten nur der Getränke des Tages (wie bisher, auch zurückgesetzte mit 0 l bis zum Verlassen), darunter Knopf „Getränk ergänzen“ → neuer Parameter `onAddDrink: () -> Unit`. Der Typauswahl-Knopf „Getränk hinzufügen“ (`drinks_add`, `pickable`, `onPick`) und „Getränke verwalten“ entfallen hier. Leerer Zustand: „Keine Einträge“.
- `:app` (`KilocoachNavHost.kt`): `onAddDrink = { navController.navigate(IntakeRoute(it.toString(), InputMode.DRINKS)) }` im Tagescheck (wie `onOpenIntake`, D-78); Dashboard `onAddDrink = { navigateToTab(...) }` auf den Mahlzeiten-Tab im Reiter Getränke, heute (siehe Risiken).
- Dashboard (`DashboardScreen.kt`, `DashboardGraph.kt`): dritter Schnellzugriff „Getränk erfassen“ (`OutlinedButton`, `dashboard_add_drink`) mit Callback `onAddDrink`.
- Getränke im Tagescheck bleiben aus der Mahlzeiten-Liste raus (32); die Summe im Abschnittskopf kommt aus `DrinksViewModel.sumKcal`.
### Ausdrücklich nicht enthalten
- Neue Getränke-Funktionen (Zähler bearbeiten, Verlauf), Änderungen an Getränketypen oder der Typenverwaltung, Änderungen am Barcode-Ablauf selbst.

## Betroffene Module und Dateien
- feature-intake: `InputMode.kt`, `InputModeSwitch.kt`, `IntakeScreen.kt`, `Routes.kt`, `IntakeGraph.kt`, `drinks/DrinksSection.kt`, `drinks/DrinksViewModel.kt`, neu `drinks/DrinkCard.kt`, `drinks/DrinksTab.kt`; `res/values/strings.xml`; README.md
- feature-dashboard: `DashboardScreen.kt`, `DashboardGraph.kt`, `res/values/strings.xml`; README.md
- app: `navigation/KilocoachNavHost.kt`
- Tests: `DrinksViewModelTest.kt` (erweitern), Test für den Reiter/`InputMode`-Liste, `DashboardViewModel`/Screen-Tests nur soweit vorhanden

## Abhängigkeiten
- 32 (Abschnittskopf-Optik), 33 (`drinkTaps`, `SaveDrinks`), 13/17/26b. READMEs: feature-intake, feature-dashboard.

## Akzeptanzkriterien
1. [ ] Der Mahlzeiten-Tab hat die Reiter Manuell, Liste, Foto, Getränke; es gibt keinen Reiter Barcode.
2. [ ] Im Reiter Foto öffnet „Barcode scannen“ den bisherigen Scan-Ablauf (Scan, Produktkarte, Gramm, Speichern, „Zur Gerichteliste“); Zurück führt in den Foto-Reiter.
3. [ ] Der Reiter Getränke zeigt alle Getränkesorten mit Mengen-Knöpfen; ein Tipp addiert sofort zum gewählten Tag; Summe, Tageswechsel und „Getränke verwalten“ funktionieren.
4. [ ] Jeder Mengen-Knopf zeigt „×n“ ab dem ersten Tipp, bei 0 keinen Zähler; der Zähler bleibt nach Neustart und Tageswechsel je Tag erhalten.
5. [ ] „Rückgängig“ nimmt Liter und Zähler zurück; „Zurücksetzen“ und „Löschen“ leeren den Zähler; ein Tipp am 10-l-Deckel erhöht den Zähler nicht.
6. [ ] Der Tagescheck hat im Getränke-Abschnitt Überschrift mit Summe, die Getränke-Karten des Tages (wie bisher) und „Getränk ergänzen“; „Getränk hinzufügen“ und „Getränke verwalten“ sind dort weg.
7. [ ] „Getränk ergänzen“ öffnet den Reiter Getränke für den Tag des Tagescheck; Zurück führt zum Tagescheck (D-78). Das Dashboard hat „Getränk erfassen“ (Reiter Getränke, heute).
8. [ ] Kopfkommentare (D-53), READMEs, `scripts/check.sh` grün.

## Testfälle
Automatisiert (`DrinksViewModelTest` erweitern):
- Cola (420 kcal/l, Knöpfe 0,33 und 0,5): Tipp 0,5 l, Tipp 0,5 l, Tipp 0,33 l → Liter 1,33, kcal 559 (D-15: round(1,33 × 420)), Zähler {500:2, 330:1}, Anzeige „+ 0,5 l ×2“ und „+ 0,33 l ×1“; ein Knopf ohne Tipp (z. B. „+ 0,2 l“) zeigt keinen Zähler.
- „Rückgängig“ nach dem dritten Tipp → 1,0 l, Zähler {500:2}; nach „Zurücksetzen“ → Zähler leer, Eintrag weg; „Rückgängig“ stellt Liter und Zähler wieder her.
- Deckel: 9,9 l + 0,5 l → Liter 10,0, Zähler +1; weiterer Tipp bei 10 l → Liter und Zähler unverändert.
- Altbestand-Eintrag 0,5 l ohne Zähler + Tipp 0,5 l → Liter 1,0, Zähler {500:1} (Zähler beginnt mit dem ersten Tipp).
- Tageswechsel im Reiter: andere Tageszähler, kein Übersprechen (`drinks-$date`).
- `InputMode` enthält genau MANUAL, LIST, PHOTO, DRINKS; `IntakeRoute` mit `mode = DRINKS` setzt den Anfangs-Reiter (Logikfunktion `initialMode(route.mode)` testbar halten).
- Tagescheck-Slot: nur Getränke des Tages als Karten; Summe = Σ DRINK-kcal.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro, gemeinsam für 32, 33 und 34, Block B13)
1. Tagescheck öffnen → oben ein Ring mit der Bilanz in der Mitte (groß, fett, „kcal“), daneben Zufuhr und Verbrauch; Farbe der Bilanz grün (Defizit bis 500), rot (Überschuss), grau (über 500 Defizit oder ungültig).
2. Mehr essen, als verbraucht wird (Nachtrag) → der Ring ist voll und ein roter Bogen zeigt den Überschuss.
3. Mahlzeiten, Aktivitäten, Getränke haben links die Überschrift und rechts die kcal-Summe; Mahlzeiten + Getränke ergeben die Zufuhr; Getränke tauchen nicht unter Mahlzeiten auf.
4. Im Getränke-Abschnitt „Getränk ergänzen“ → Mahlzeiten-Tab im Reiter Getränke für diesen Tag; Zurück führt zum Tagescheck.
5. Im Reiter Getränke mehrmals dieselbe Menge tippen → Knopf zeigt „×2“, Summe und kcal steigen; „Rückgängig“ nimmt Menge und Zähler zurück; „Zurücksetzen“ leert den Zähler.
6. Anderen Tag wählen → eigene Zähler; App neu starten → Zähler bleiben.
7. „Getränke verwalten“ im Reiter öffnet die Typenverwaltung; einen Typ anlegen → er erscheint als Karte im Reiter.
8. Reiter Foto → „Barcode scannen“ → Scan-Ablauf wie bisher; es gibt keinen eigenen Barcode-Reiter mehr.
9. Dashboard → „Getränk erfassen“ → Reiter Getränke für heute.
10. Export als JSON, danach Import (Ersetzen) → die Zähler sind noch da.

## Risiken
- Dashboard-Navigation: `navigateToTab(IntakeGraphRoute)` startet immer bei `IntakeRoute()` ohne Modus. Der Schnellzugriff muss einen Reiter mitgeben; einfachste Lösung: `navigateToTab` um ein optionales Ziel erweitern oder nach dem Tab-Wechsel `navigate(IntakeRoute(null, DRINKS))` (kein doppelter Eintrag im Back-Stack erlaubt: bestehendes „Tap auf Tab zeigt die Wurzel“, D-78, beachten und testen).
- `rememberSaveable`-Modus: Beim erneuten Öffnen derselben Route bleibt der gespeicherte Reiter; der Startmodus gilt nur beim ersten Anzeigen.
- Vier Reiter-Chips auf schmalen Geräten (`InputModeSwitch`), ggf. `SingleChoiceSegmentedButtonRow` mit kurzen Texten.
- Getränke des Tagescheck-Slots und Reiter teilen dieselbe Karte; ein Zähler-Fehler träfe beide.

## Kontextbedarf
Mittel: README feature-intake und feature-dashboard, `IntakeScreen.kt`, `DrinksSection.kt`, `DrinksViewModel.kt`, `KilocoachNavHost.kt`, 33.

## Agent-Zuschnitt
- Sonnet: `DrinkCard`, `DrinksTab`, ViewModel-Zähler, `InputMode`/Route/Screen, Barcode-Knopf, Tagescheck-Slot, Dashboard und Navigation, Tests.
- Haiku: strings, READMEs.
- Opus-Review: Back-Stack nach D-78, Barcode-Ablauf unverändert, Zähler nur bei echter Literänderung, eine gemeinsame Karte, keine neue Kcal-Formel.
