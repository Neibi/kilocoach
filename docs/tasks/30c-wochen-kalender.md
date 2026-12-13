# 30c – Wochenkalender: Tagesleiste und Wochenplaketten

## Klärung (2026-12-09, D-100)
- Nutzer: Tagesleiste Mo–So in jeder Wochenkarte (Wochentag, Pfeil, kcal), darunter die Wochenplaketten. Blättern heißt Scrollen der vorhandenen Liste, kein neuer Bildschirm. Tipp auf einen Tag öffnet den Tagescheck.
- Opus: Farben als Theme-Tokens in `core-ui`, Pfeil und `contentDescription` tragen die Information zusätzlich zur Farbe. Zellen kompakt (kcal ohne Einheit). Die Wochenplaketten sind „Woche gepflegt“, „Leicht im Minus“ und „n× Tagesziel“ (Review: „Woche gepflegt“ auch auf der Wochenkarte).

## Ziel
Die Wochenkarten der Wochenauswertung zeigen je Tag, wie er verlief, und die Wochenplaketten. Die Leiste ändert keine Statistik.

## Umfang
### Enthalten
- Tagesleiste (7 Zellen Mo–So) in `WeekCard`, je Zelle Wochentag, Pfeil, kcal. Darstellung laut `docs/gamification.md` 3.2:
  - ABGESCHLOSSEN, `−500 ≤ balance < 0`: grüner Pfeil ↓ mit Wert.
  - `balance > 0` (KLEINES_PLUS und UEBERSCHUSS): roter Pfeil ↑ mit Wert (Vorzeichen +).
  - `balance = 0`: „±0“ neutral, ohne Pfeil.
  - SEHR_GROSSES_DEFIZIT: grauer Pfeil ↓ mit Wert.
  - UNGÜLTIG: grauer Pfeil ↓ mit „!“ direkt dahinter, mit Wert.
  - OFFEN vergangen (ab Starttag): „·“, keine Zahl.
  - heute, Zukunft, Tage vor dem Starttag: leer.
- Tipp auf eine Zelle (nur Tage vom Starttag bis gestern) ruft den neuen Callback `onOpenDay: (LogicalDate) -> Unit` von `WeeksScreen`. `dashboardGraph` reicht dafür seinen vorhandenen `onOpenDay` (führt in `:app` zu `DayCheckRoute`) an `WeeksScreen` weiter; Zurück führt in die Wochenliste.
- Wochenplaketten unter der Leiste als Chips: „Woche gepflegt“, „Leicht im Minus“ und „n× Tagesziel“ (nur n ≥ 1) über `AchievementRules.weekBadges` (30a).
- Farb-Tokens in `core-ui` (`theme/StatusColors.kt`, über `KilocoachTheme` per CompositionLocal bereitgestellt): `deficit` (grün), `surplus` (rot), `muted` (grau), jeweils hell und dunkel, Kontrast ≥ 4,5:1 gegen die Kartenfläche. Vorschlagswerte: hell 0xFF1B6E3A / 0xFFB3261E / 0xFF5F6368, dunkel 0xFF7FD99A / 0xFFF2B8B5 / 0xFFC4C7C5. „±0“ nutzt `onSurface`.
- `contentDescription` je Zelle, z. B. „Montag, Defizit 150 kcal“, „Dienstag, Überschuss 320 kcal“, „Mittwoch, ausgeglichen“, „Donnerstag, sehr großes Defizit 650 kcal“, „Freitag, ungültig“, „Samstag, nichts eingetragen“; für heute/Zukunft/vor Start „Sonntag“ (ohne Zustand). Einzeltext je Zustand in `strings.xml`.
- Mapper: `WeekCardState` bekommt `days: List<DayCell>` (7 Einträge Mo–So) und `badges: WeekBadges`; `buildWeeksState` bekommt dafür die `DaySummary`-Liste. `WeeksViewModel` kombiniert zusätzlich `deps.observeDaySummaries` (Starttag..heute) mit den bisherigen Flows.
- Zellwert: `formatKcal` ohne Einheit (U+2212, Tausenderpunkt; positiv mit „+“). Falls `formatKcal` keine einheitenlose Form hat, eine kleine Erweiterung in core-ui (`includeUnit = false`) statt einer zweiten Formatierung.
### Ausdrücklich nicht enthalten
- Neuer Bildschirm, Monatsansicht, Verlauf, eigene Aggregation, Änderung von ⌀/Summe/„x von n Tagen“.

## Betroffene Module und Dateien
- core-ui/src/main/kotlin/de/apps/kilocoach/ui/theme/StatusColors.kt (neu), Theme.kt (bereitstellen), README.md
- feature-dashboard/src/main/kotlin/de/apps/kilocoach/dashboard/weeks/WeekCard.kt, WeeksScreen.kt, WeeksUiState.kt, WeeksViewModel.kt, neu: DayStrip.kt (Leiste und Zelle)
- feature-dashboard/src/main/kotlin/de/apps/kilocoach/dashboard/DashboardGraph.kt (`onOpenDay` an `WeeksScreen`)
- feature-dashboard/src/main/res/values/strings.xml, feature-dashboard/README.md
- app/src/main/kotlin/de/apps/kilocoach/app/ nur prüfen: `onOpenDay` führt zu `DayCheckRoute`; keine neue Verdrahtung erwartet.

## Abhängigkeiten
- 30a (`AchievementRules`, `DayCategory`, `WeekBadges`), 21 (Wochenauswertung). READMEs: feature-dashboard, core-ui, core-domain.

## Akzeptanzkriterien
1. [ ] Jede Wochenkarte zeigt eine Leiste mit 7 Zellen Mo–So (erste Woche: Tage vor dem Starttag leer).
2. [ ] Darstellung je Zustand wie oben; Pfeilrichtung und Zeichen tragen die Aussage auch ohne Farbe; jede Zelle hat eine `contentDescription`.
3. [ ] Tipp auf einen Tag vom Starttag bis gestern öffnet den Tagescheck dieses Tages; heute, Zukunft und Tage vor dem Start sind nicht antippbar.
4. [ ] „Woche gepflegt“, „Leicht im Minus“ und „n× Tagesziel“ erscheinen nach den Regeln aus `docs/gamification.md` 2.7; ohne erfüllte Plakette keine Chip-Zeile.
5. [ ] Farben kommen aus den Tokens in `core-ui` und sind im hellen und dunklen Theme lesbar.
6. [ ] ⌀, Summe und „x von n Tagen“ sind unverändert; UNGÜLTIG und OFFEN zählen weiterhin nicht ([T3]).
7. [ ] Eine nachgetragene Mahlzeit aktualisiert die Leiste ohne Neustart.
8. [ ] Kopfkommentare (D-53), READMEs, `scripts/check.sh` grün.

## Testfälle
Automatisiert (`WeeksUiStateTest` erweitern, `WeeksViewModelTest`):
- Woche mit Ziel 300: Mo −150, Di +320, Mi 0, Do −650, Fr UNGÜLTIG −900, Sa vergangen OFFEN, So heute → Zellen: grün ↓ −150, rot ↑ +320, ±0, grau ↓ −650, grau ↓! −900, „·“, leer.
- Zellgrenzen: −500 grün, −501 grau, −1 grün, +1 rot.
- Erste Woche ab Do: Mo–Mi leer, nicht antippbar; Do–So gefüllt bzw. leer (heute).
- Antippbarkeit: Starttag bis gestern ja, heute und Zukunft nein.
- Wochenplaketten: P1, P4, P7, P8, W5/W6 (erste Teilwoche, abgelaufen: „Woche gepflegt“ ja), laufende Woche zählt bis gestern, +80 und +320 beide roter Pfeil ↑ aus `docs/gamification.md` (Chips und Texte).
- `contentDescription` je Zustand, Pluralformen nicht nötig (kcal-Zahl).
- Formatierung: U+2212 und Tausenderpunkt („−1.250“) ohne Einheit.
- Regression: [T9] (⌀ −80, Summe −240, 3 von 3) bleibt unverändert.
- ViewModel: Nachtrag verändert die Leiste ohne Neuladen; Tipp-Event liefert das Datum.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro, gemeinsam für 30b und 30c)
1. Dashboard öffnen, wenn der Starttag heute ist → keine Karte „Dranbleiben“. Ab dem Folgetag erscheint sie unter „Diese Woche“.
2. Zwei bis drei Tage nacheinander Mahlzeiten eintragen → die Serien-Zeile nennt die Anzahl, die Gestern-Zeile passt zur Bilanz von gestern; ab 3 Tagen Chip „3 Tage am Stück“.
3. Einen Tag auslassen → „Serie wartet“ mit Einladung zum Nachtragen; Tipp darauf öffnet den Tagescheck von gestern; Mahlzeit nachtragen, Zurück → die Serie läuft weiter.
4. Gestern mit sehr wenig und mit sehr viel Zufuhr testen (Nachtrag am Vortag) → fürsorgliche bzw. gelassene Texte, kein Lob; die Texte gefallen oder Änderungswünsche notieren.
5. Dashboard an zwei aufeinanderfolgenden Tagen ansehen → die Textvarianten wechseln, bleiben aber am selben Tag gleich.
6. Dashboard → „Diese Woche“ → Wochenliste: jede Wochenkarte hat die Leiste Mo–So mit Pfeil und kcal; Farben und Zeichen stimmen mit den Tagescheck-Bilanzen überein (grün ↓, rot ↑, ±0, grau, „!“, „·“).
7. Auf einen Tag in der Leiste tippen → Tagescheck dieses Tages; Zurück → wieder die Wochenliste. Heute und zukünftige Tage sind leer.
8. Wochenplaketten „Woche gepflegt“, „Leicht im Minus“ und „n× Tagesziel“ prüfen (Bilanzen mit Taschenrechner).
9. Hell und dunkel umschalten → Farben und Pfeile bleiben gut lesbar.

## Risiken
- Sieben Zellen in schmaler Breite: kleine Schrift, kurze Zahlen; bei „−1.250“ ggf. Zeilenumbruch vermeiden (`maxLines = 1`, ausreichende Zellbreite).
- Rot/Grün ist nur ein Zusatz zu Pfeil und Beschriftung (Farbsehschwäche); Rot meint nicht „schlecht“.
- `WeeksViewModel` rechnet mit einem weiteren Flow neu bei jeder Emission (D-67); bei vielen Wochen reicht `LazyColumn` mit vorberechneten Zellen im Mapper.

## Kontextbedarf
Klein: `docs/gamification.md` Abschnitt 2.6, 2.7, 3.2; README feature-dashboard (Paket `weeks`) und core-ui (Theme, `formatKcal`).

## Agent-Zuschnitt
- Sonnet: Tokens, Zelle und Leiste, Mapper, ViewModel, Verdrahtung, Tests.
- Haiku: strings, READMEs.
- Opus-Review: Farben nur als Tokens, Farbe nie allein, Antippbarkeit, keine zweite Aggregation, Statistik unverändert, Textton.
