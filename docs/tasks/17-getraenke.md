# 17 – Getränke im Tagescheck und Getränketabelle

## Klärung (2026-12-06, D-75)
Diese Punkte gehen dem Rest der Datei vor.
- **Nutzerentscheidung:** Getränke gibt es nur im Tagescheck, nicht im Tab „Erfassen“.
- Ein Chip **addiert** zum Feldwert. Es bleibt bei den vier festen Typen, editierbar sind nur die kcal/l.
- Vorab prüfen, ob 05 die Getränke schon anlegt, damit sie nicht doppelt entstehen.
## Ziel
Im Tagescheck werden Getränke in einem Schritt in Litern erfasst ([I7]), die kcal/l stehen in einer editierbaren Tabelle. Danach ist der MVP (Meilenstein M1) komplett und wird vom Nutzer Ende-zu-Ende geprüft.

## Umfang
### Enthalten
- Seeds nach D-18: Cola 420, Saft 450, Bier 430, Sonstiges 400 kcal/l. `DrinkTypeSeeds` (Konstanten, einmal) in core-domain; `DrinkTypeRepository.seedIfEmpty()` beim App-Start (nur wenn Tabelle leer). Vorab prüfen, ob Aufgabe 05 Seeds schon anlegt, dann nicht doppeln.
- Reine Funktion `DrinkKcal.of(liters, kcalPerLiter): Int` = `roundToInt(liters * kcalPerLiter)` (D-15).
- Use Case `SaveDrinks(date, litersByType: Map<drinkTypeId, Double>)` in core-domain: pro Typ und Tag höchstens ein `IntakeEntry` (source DRINK, `drinkTypeId`, `liters`, name = Typname). Liter > 0: Upsert (vorhandene id bleibt, `updatedAt` neu, `kcal` neu berechnet). Liter = 0 oder leer: vorhandenen Eintrag löschen. Alles in einem Schritt.
- `DrinksSection(date)` Composable in feature-intake: je Getränketyp ein Feld (Dezimalkomma, Komma und Punkt akzeptiert, 0 bis 10 l, max. 2 Nachkommastellen), Schnellwert-Chips 0,2 / 0,33 / 0,5. Vorgeschlagen: ein Chip **addiert** zum Feldwert. Felder sind mit bestehenden Einträgen des Tages vorbelegt. Button "Übernehmen" speichert alles, zeigt Summe in kcal.
- Getränketabelle (Screen in feature-intake): kcal/l je Typ editierbar (1–2000). Erreichbar über Textbutton "kcal/l anpassen" in der Sektion. Typen werden nicht angelegt oder gelöscht (nicht gefordert, [U2]). Änderung wirkt nur auf neu gespeicherte Einträge; bestehende behalten ihre kcal.
- Verdrahtung in `:app`: `DayCheck(drinksSection = { d -> DrinksSection(d) })`.
- Pflege der Milestone-Prüfliste M1 (siehe unten, in dieser Aufgabe als Teil der Abnahme).
### Ausdrücklich nicht enthalten
- Neue Getränketypen, Mahlzeitkategorie (D-28), Getränke außerhalb des Tagescheck.

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/intake/DrinkKcal.kt, SaveDrinks.kt, DrinkTypeSeeds.kt
- feature-intake/src/main/kotlin/de/apps/kilocoach/intake/drinks/DrinksSection.kt, DrinksViewModel.kt, DrinkTableScreen.kt, DrinkTableViewModel.kt
- feature-intake/src/main/kotlin/de/apps/kilocoach/intake/IntakeDependencies.kt (drinkTypes, saveDrinks), IntakeGraph.kt (Route Tabelle)
- feature-intake/src/main/res/values/strings.xml, feature-intake/README.md
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt, NavHost-Datei (Slot und Seeds)

## Abhängigkeiten
- 16: Slot `drinksSection`. 12: `IntakeRepository`-Nutzung und Zahlenfeld aus core-ui. 05: `DrinkTypeRepository`.
- READMEs: core-domain, feature-intake, feature-dashboard (nur Slot-Signatur), core-ui (Zahlenfeld).

## Akzeptanzkriterien
1. [ ] Nach frischer Installation enthält die Tabelle exakt die vier Typen mit D-18-Werten.
2. [ ] `DrinkKcal.of` rundet nach D-15 (siehe Tests).
3. [ ] "Übernehmen" legt je Typ mit Liter > 0 genau einen Eintrag mit source DRINK an.
4. [ ] Erneutes Übernehmen aktualisiert den vorhandenen Eintrag (gleiche id), erzeugt kein Duplikat.
5. [ ] Wert 0 oder leeres Feld löscht den vorhandenen Eintrag des Typs.
6. [ ] Eingaben "0,33" und "0.33" ergeben beide 0,33; "abc", "-1", "11" werden abgelehnt (Fehlertext, kein Speichern).
7. [ ] Kcal-Änderung in der Tabelle ändert bestehende Einträge nicht.
8. [ ] Zufuhr im Tagescheck enthält die Getränke sofort.
9. [ ] `scripts/check.sh` grün.

## Testfälle
Automatisiert:
- `DrinkKcal.of(0.5, 420)` = 210; `of(0.33, 430)` = 142 (141,9); `of(0.2, 450)` = 90; `of(1.5, 400)` = 600; `of(0.0, 420)` = 0.
- `SaveDrinks` leerer Tag, Cola 0,5 + Bier 0,33 → 2 Einträge (210 und 142 kcal), Summe 352.
- Danach Cola 0,3, Bier 0 → Cola-Eintrag aktualisiert (126 kcal, gleiche id), Bier-Eintrag gelöscht; Summe 126.
- Tabelle Cola 420 → 400, Eintrag von zuvor (210 kcal) bleibt 210.
- Chip-Logik: Feld 0,2 + Chip 0,33 → 0,53; Feld "" + Chip 0,5 → 0,5.
- Seeds: zweiter Aufruf von `seedIfEmpty` ändert nichts.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro; Emulator API 31 und 34)
1. Tagescheck heute → Getränke: Cola 0,5, Bier 0,33 → "Übernehmen" → Zufuhr steigt um 352 kcal.
2. Cola auf 0,3 ändern, Bier leeren, "Übernehmen" → Zufuhr 126 kcal aus Getränken, Bier verschwunden.
3. "kcal/l anpassen": Cola auf 400 → vorherige Einträge unverändert.
4. App neu starten → Werte der Felder sind vorbelegt.

### Meilenstein M1: MVP-Gesamtprüfliste (Nutzer, Pixel 11 Pro, danach Emulator API 31)
1. Neuinstallation → Onboarding mit 4 Feldern → BMR/BMI sichtbar, Dashboard erscheint.
2. Einstellungen: Defizit-Regler (100–500, 25er-Schritte), 6-Monats-Schätzung als "Schätzung", Basisfaktor ändern.
3. Mahlzeit manuell ("Quesadilla", 700), Gericht aus Liste (oben das zuletzt genutzte), Aktivität (Gehen 45 min), Rad mit 12 km.
4. Tagescheck: Getränke eintragen, Bilanz = Zufuhr − TDEE stimmt mit Dashboard überein.
5. Tag mit wenig Zufuhr abschließen → UNGÜLTIG mit Hinweis; nach Ergänzen gültig.
6. Gestern öffnen, ergänzen, abschließen; Dashboard-Hinweis auf offene Vortage verschwindet.
7. Eintrag bearbeiten und löschen; Gericht ändern.
8. Export JSON, App-Daten löschen oder neu installieren, Import "Ersetzen" → alle Daten wieder da (Getränketabelle inklusive). CSV-Export in Excel öffnen (Umlaute und Dezimalkomma korrekt).
9. App beenden, 03:00-Wechsel: Eintrag um 02:30 landet auf dem Vortag (Systemuhr stellen oder Eintrag nachts prüfen).

## Risiken
- Doppelte Seeds durch Zusammenspiel mit Aufgabe 05 oder Import. Gegenmaßnahme: Abgleich per Name (D-11).
- Dezimalparsing in deutscher Locale: Tests mit fester Locale `de-DE`.

## Kontextbedarf
Klein: READMEs core-domain und feature-intake, [I7], D-15, D-18.

## Agent-Zuschnitt
- Sonnet: Domain-Funktionen und Tests, Section, Tabelle, Verdrahtung.
- Haiku: Seed-Konstanten, strings, README, Gradle-Läufe.
- Opus-Review: genau ein Eintrag je Typ und Tag, Löschen bei 0, Rundung vor Summierung, keine Feature-Abhängigkeit (Slot in `:app`), M1-Liste vollständig an den Nutzer übergeben.

## Nachtrag nach Nutzertest (2026-12-06, D-78)
Das Design der festen vier Typen mit Literfeldern und „Übernehmen“ ist ersetzt (Details in D-78): Getränketypen sind nutzerverwaltet (Name, kcal/l, Mengen-Buttons aus 0,1 bis 1 l), Seeds sind Cola, Saft, Bier, der Tagescheck hat keine Textfelder mehr, sondern Mengen-Buttons mit Sofort-Speichern, „Zurücksetzen“ und „Rückgängig“. Dazu Room-Version 2 mit Migration und `amountsMl` im JSON-Export. Die Akzeptanzkriterien 1, 3, 5 und 6 gelten in dieser Form nicht mehr; 2, 4, 7, 8 und 9 gelten sinngemäß weiter.
Späterer Nutzertest: „Rückgängig“ ist je Getränk statt für die ganze Sektion; eine zurückgesetzte Zeile bleibt mit 0 l sichtbar, solange ihr Verlauf nicht leer ist.
Zusätzlich: Je Getränk gibt es „Löschen“ (Papierkorb): entfernt Eintrag, Zeile und Verlauf des Tages ohne Rückfrage.
