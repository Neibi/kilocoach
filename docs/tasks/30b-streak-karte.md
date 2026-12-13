# 30b – Dashboard-Karte „Dranbleiben“

## Klärung (2026-12-09, D-100)
- Nutzer: Ton locker und etwas feierlich, abwechslungsreich; nur aktueller Stand; UNGÜLTIG setzt die Serie fort. Die Texte in `docs/gamification.md` Abschnitt 4 sind ein Vorschlag, der Nutzer bewertet sie beim Test.
- Opus: kein Modul `feature-gamification`; die Karte liegt in `feature-dashboard`, Paket `gamification`. Diese Aufgabe ersetzt die frühere Teilaufgabe 30d (Snackbar nach Tagesabschluss), die es seit D-81 nicht mehr geben kann.

## Ziel
Eine dezente Karte „Dranbleiben“ auf dem Dashboard zeigt die Serie, die Kategorie von gestern und die Plaketten „3 Tage am Stück“ und „Woche gepflegt“.

## Umfang
### Enthalten
- Karte unter der Karte „Diese Woche“. Sichtbar erst, wenn es mindestens einen vergangenen Tag seit dem Start gibt (`today > startDate`, `StreakState.None` blendet sie aus).
- Serien-Zeile nach Zustand (Läuft n ≥ 2, Läuft 1, Wartet, Fresh), Gestern-Zeile nach `DayCategory` nur wenn gestern eingetragen ist, Chips „3 Tage am Stück“ und „Woche gepflegt“ (laufende Woche); ohne erfüllte Plakette keine Chip-Zeile.
- Tipp auf die Gestern-Zeile ruft `onOpenDay(gestern)` (vorhandener Callback). Bei „Serie wartet“ ist die Serien-Zeile der Tipp-Bereich (Nachtrag von gestern), sonst nicht antippbar.
- Texte: je Situation eine `string-array` mit 3–5 Varianten (11 Situationen, Varianten laut `docs/gamification.md` Abschnitt 4), Plurale „1 Tag/n Tage“ und im Dativ „1 Tag/n Tagen“ als `plurals`. Keine Zahlen in den Arrays außer den Platzhaltern `%1$s`.
- Auswahlregel (reine Funktion `pickVariant(today, situationIndex, count)`): `Math.floorMod(today.toEpochDay() + situationIndex, count)`. `today` ist der logische Tag, die Variante bleibt also bis 03:00 stabil. Situations-Indizes: Serie 0, Serie 1 Tag 1, Wartet 2, Fresh 3, ZIEL 4, LEICHT_MINUS 5, AUSGEGLICHEN 6, UEBERSCHUSS 7, SEHR_GROSSES_DEFIZIT 8, UNGUELTIG 9, KLEINES_PLUS 10.
- kcal in Texten über `formatKcal(value, signed = true)` (U+2212, Tausenderpunkt).
- Datenquelle: `DashboardViewModel` beobachtet die Summaries ab dem Starttag statt nur `heute − 7` (Starttag aus `settingsRepository`; `ObserveDaySummaries` beginnt ohnehin bei `max(from, startDate)`). `buildDashboardState` bleibt eine reine Funktion und ruft `AchievementRules` (30a), keine eigene Formel.
### Ausdrücklich nicht enthalten
- Eigenes Modul, Einstellungen oder Schalter, Snackbar, Push, Punkte, Verlauf, Speichern von Erfolgen.
- Wochenleiste und Wochenplaketten (30c).

## Betroffene Module und Dateien
- feature-dashboard/src/main/kotlin/de/apps/kilocoach/dashboard/gamification/StreakCardState.kt (neu: `StreakCardState`, `buildStreakCardState`, `pickVariant`), StreakCard.kt (neu)
- feature-dashboard/src/main/kotlin/de/apps/kilocoach/dashboard/DashboardUiState.kt (`Content` um `streak: StreakCardState?` erweitern), DashboardViewModel.kt (Zeitfenster ab Starttag), DashboardScreen.kt (Karte einsetzen)
- feature-dashboard/src/main/res/values/strings.xml (arrays, plurals, Chips)
- feature-dashboard/README.md
- Keine Änderung in `:app`: `onOpenDay` existiert und führt zum Tagescheck.

## Abhängigkeiten
- 30a (`AchievementRules`), 15 (Dashboard), 16 (Tagescheck), 21 (Karte „Diese Woche“). READMEs: feature-dashboard, core-ui (`formatKcal`), core-domain.

## Akzeptanzkriterien
1. [ ] Die Karte erscheint erst ab dem Tag nach dem Starttag und sitzt unter „Diese Woche“.
2. [ ] Serien-Zeile und Gestern-Zeile zeigen je Situation eine der Varianten; die Wahl folgt `floorMod(epochDay + Index, Anzahl)` und ändert sich innerhalb eines logischen Tages nicht.
3. [ ] Plurale stimmen („1 Tag“, „3 Tage“, im Dativ „1 Tag“, „4 Tagen“).
4. [ ] Tipp auf die Gestern-Zeile öffnet den Tagescheck von gestern; bei „Serie wartet“ öffnet die Serien-Zeile ihn.
5. [ ] SEHR_GROSSES_DEFIZIT und UNGUELTIG zeigen nie Lob und nie Tagesziel-Wortwahl; „Serie verloren“ kommt nirgends vor.
6. [ ] Eine Mahlzeit nachtragen aktualisiert die Karte ohne Neustart (Flow).
7. [ ] Kopfkommentare (D-53), README, `scripts/check.sh` grün.

## Testfälle
Automatisiert (`StreakCardStateTest` als reine Mapper-Tests mit Fake-`DaySummary`-Listen; `DashboardViewModelTest` ergänzen):
- Zustände S1, S2, S3, S5, S7 aus `docs/gamification.md`: Zeilenart, Zahl, Sichtbarkeit (S7: `null`).
- Chips: Running 3 → „3 Tage am Stück“; Running 2 und Waiting 3 → keine Chip-Zeile; „Woche gepflegt“ W1 ja, W2 nein.
- Gestern-Zeile je Kategorie: Textquelle gehört zur Kategorie (ZIEL, LEICHT_MINUS, AUSGEGLICHEN, KLEINES_PLUS +80, UEBERSCHUSS +320, SEHR_GROSSES_DEFIZIT −650, UNGUELTIG); bei OFFEN gestern keine Gestern-Zeile.
- `pickVariant`: Beispielwerte (epochDay 20.000, Index 0, Anzahl 5 → 0; Index 4 → 4; Index 7, Anzahl 4 → 3; Tag +1 ergibt die nächste Variante, nach `count` Tagen wieder dieselbe); gleicher Tag und Index ergibt immer dieselbe Variante; negative epochDay-Werte bleiben im Bereich.
- Jedes Array hat 3–5 Einträge (Test über die Ressourcen oder Konstantenliste der Anzahlen); jede Variante enthält die Platzhalter, die ihre Situation liefert.
- Zeit: 02:30 und 03:00 am Folgetag (`today` wechselt, Serie wächst).
- Formatierung: „+320 kcal“, „−650 kcal“ mit U+2212.

### Manuelle Prüfung durch Nutzer
Gemeinsam mit 30c (siehe dort, Schritte 1–5).

## Risiken
- Lange Historie: Das Dashboard rechnet ab dem Starttag bei jeder Emission neu (D-67, kein Cache). Für einige hundert Tage unkritisch; bei spürbarem Ruckeln nur das Fenster einkürzen, nicht cachen.
- Texte können unpassend wirken (Ton): Nutzer bewertet sie; Änderungen betreffen nur `strings.xml`.

## Kontextbedarf
Klein: `docs/gamification.md` Abschnitt 3 und 4, README feature-dashboard.

## Agent-Zuschnitt
- Sonnet: Mapper, Auswahl, Karte, ViewModel-Fenster, Tests.
- Haiku: strings (arrays, plurals), README.
- Opus-Review: keine Formel im UI, Texte ohne Verzichtslob, Plurale, deterministische Wahl, Tipp-Ziele, Zeitfenster ab Starttag.
