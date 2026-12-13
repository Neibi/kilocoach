# 26a – Bearbeiten-Seite für Bestandteile
## Klärung (2026-12-07, D-86)
Diese Punkte gehen dem Rest der Datei vor.
- Opus: Keine Rückfragen nötig, Regeln aus D-57/D-58. Test nur auf dem Pixel 11 Pro.

## Ziel
Über „Bearbeiten“ im Foto-Vorschlag passt der Nutzer Gesamtgewicht und Bestandteile an, sperrt und entsperrt Werte, ergänzt oder löscht Bestandteile, wählt BLS-Einträge und setzt alles zurück (D-58). Gerechnet wird nur über `MealComposition` (25b).

## Umfang
### Enthalten
- Unterseite im verschachtelten Foto-Graphen (feature-intake), gleiches `PhotoViewModel` wie in 26. „Fertig“ und Zurück übernehmen den Stand in den Vorschlag.
- Kopf: Feld Gesamtgewicht (g) und kcal gesamt. Ist G nicht editierbar (alle gesperrt), erscheint „Tippe auf ein Schloss, um einen Bestandteil freizugeben“.
- Liste: je Bestandteil Name, Herkunft-Chip („BLS“, „KI-Schätzung“, „eigener Wert“), Gramm-Feld, kcal/100 g, kcal des Bestandteils, Schloss-Button (R5), Löschen (nicht beim letzten).
  Wird ein Wert gekappt (R2), steht darunter „Höchstens 220 g, solange das Gesamtgewicht 420 g ist“.
  Eingaben gelten erst bei Fokusverlust oder „Fertig“ auf der Tastatur, damit nicht jede Ziffer neu verteilt.
- Tipp auf Name oder Chip: Sheet mit BLS-Suche (`FoodCatalog.search`, 300 ms Entprellung, Ergebnis mit Name und kcal/100 g) und dem Feld „Eigener Wert kcal/100 g“ (R7).
- „Bestandteil hinzufügen“: dasselbe Sheet plus Gramm-Feld; der neue Bestandteil ist gesperrt, G wächst (R6).
- „Zurücksetzen“ (R9) mit Snackbar „Zurückgesetzt“ und „Rückgängig“.
- Aktivierung des Buttons „Bearbeiten“ aus 26. Im Fallback (keine Bestandteile) bleibt er gesperrt.
### Ausdrücklich nicht enthalten
- Neue Rechenregeln (alles aus 25b), Speichern von Bestandteilen oder eigenen Lebensmitteln, Barcode als Bestandteil.

## Betroffene Module und Dateien
- feature-intake/src/main/kotlin/de/apps/kilocoach/intake/photo/edit/ComponentEditScreen.kt, ComponentRow.kt, FoodSearchSheet.kt
- feature-intake/src/main/kotlin/de/apps/kilocoach/intake/photo/PhotoViewModel.kt (Edit-Events), IntakeGraph.kt, strings.xml, README.md

## Abhängigkeiten
- 26 (Foto-Fluss, ViewModel), 25b (`MealComposition`), 25a (`FoodCatalog`). READMEs: feature-intake, core-domain, core-data (FoodCatalog).

## Akzeptanzkriterien
1. [ ] Jede Regel R1 bis R9 ist über die UI erreichbar und verhält sich wie in den 25b-Tests.
2. [ ] Gekappte Eingaben zeigen die Grenze an, der Hinweis bei „alles gesperrt“ erscheint.
3. [ ] Die BLS-Wahl setzt Herkunft „BLS“, ein eigener Wert setzt „eigener Wert“.
4. [ ] Zurücksetzen lässt sich per Snackbar rückgängig machen.
5. [ ] Nach Rückkehr zeigt der Vorschlag die neuen Werte, der Regler steht auf „angepasst“, wenn G geändert wurde.
6. [ ] Rotation behält alle Eingaben und Sperren.
7. [ ] `scripts/check.sh` grün.

## Testfälle
Automatisiert (ViewModel mit Fakes, Ausgangslage A aus 25b):
- Event Spaghetti 200 → Zustand wie 25b-T1; Event Soße 250 → 220 und Kappungshinweis.
- Event Gesamtgewicht 520 → wie T3, `portion = ADJUSTED`.
- Suche „spag“ (Fake-Katalog) → Ergebnisse; Auswahl „Spaghetti, gekocht“ (158) → Herkunft BLS, kcal neu.
- Hinzufügen Butter 10 g → G 430; Zurücksetzen → A; Rückgängig → wieder G 430 mit Butter.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro)
1. Foto schätzen → „Bearbeiten“ → Liste mit Gewichten, Herkunft, kcal.
2. Hauptbestandteil verringern → Schloss erscheint, die anderen wachsen, Gesamtgewicht bleibt.
3. Einen zweiten Bestandteil über das Maximum setzen → Wert wird gekappt, Hinweis nennt die Grenze.
4. Gesamtgewicht erhöhen → gesperrte bleiben, freie wachsen. Zurück → Regler steht auf „angepasst“.
5. Schloss antippen → Sperre weg, Wert unverändert; nächste Änderung verteilt wieder.
6. „Öl“ über die Suche hinzufügen (10 g) → Gesamtgewicht +10 g, kcal steigen.
7. Bestandteil mit „KI-Schätzung“ antippen → BLS-Eintrag wählen → Chip „BLS“.
8. Zurücksetzen → KI-Stand; „Rückgängig“ → vorheriger Stand.
9. Alles sperren → Gesamtgewicht nicht editierbar, Hinweis sichtbar.

## Risiken
- Viele Felder auf kleinem Bildschirm: Liste scrollbar, Tastatur verdeckt nicht das aktive Feld (`imePadding`).
- Neuverteilung bei jeder Ziffer wäre verwirrend; deshalb erst bei Fokusverlust oder „Fertig“.

## Kontextbedarf
Mittel: READMEs feature-intake, core-domain; D-57, D-58, D-59; Aufgabe 26 (Struktur des Foto-Graphen).

## Agent-Zuschnitt
- Sonnet: Screen, Sheet, Events im ViewModel, Tests.
- Haiku: strings, README.
- Opus-Review: keine Rechenlogik im UI, Hinweise vollständig, Zustand übersteht Rotation, wenige Taps.
