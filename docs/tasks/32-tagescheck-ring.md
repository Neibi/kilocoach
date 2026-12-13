# 32 – Tagescheck: Ring-Kopf und Abschnittssummen

## Klärung (2026-12-09, D-101/D-102)
- Nutzer: Der Kopf des Tagescheck zeigt einen Ring statt der Zeilen Zufuhr/Verbrauch/Bilanz. Ring-Füllung = Zufuhr/Verbrauch. In der Mitte die Bilanz, groß und fett, mit Einheit, gefärbt nach der Kalenderlogik. Daneben Zufuhr und Verbrauch. Schriften größer als bisher, Zahlen mit Einheit leicht fett. Die Statuszeile bleibt.
- Nutzer: Mahlzeiten, Aktivitäten und Getränke haben je eine Überschrift links und die kcal-Summe der Kategorie rechts.
- Opus: Über 100 % wird der Überschuss als zweiter Bogen in `surplus`-Farbe gezeichnet. Farbe der Bilanz wie in `docs/gamification.md` 3.2 (grün −500…<0, rot >0, neutral 0, grau < −500 oder UNGÜLTIG); heute zählt die Live-Bilanz und bekommt kein Grau für OFFEN. Getränke-Einträge (`IntakeSource.DRINK`) stehen nicht mehr in der Mahlzeiten-Liste. Summen aus vorhandenen Werten, keine neue Formel. Das Composable heißt `BalanceRing` und liegt in `core-ui`, Zeichnung per Canvas, keine Bibliothek.

## Ziel
Der Tagescheck zeigt Zufuhr, Verbrauch und Bilanz als Ring und trennt die Abschnitte mit Summen. Die Berechnung der Bilanz bleibt unverändert.

## Umfang
### Enthalten
- `BalanceRing(intakeKcal: Int, tdeeKcal: Int, balanceKcal: Int, balanceColor: Color, modifier)` in `core-ui/.../ui/components/BalanceRing.kt` (Canvas, `Stroke` mit runden Enden):
  - Hintergrundring in `surfaceVariant`. Erster Bogen: Anteil `min(intake/tdee, 1)` in `primary` (oder `deficit`, wenn Bilanz < 0; Vorschlag: immer `primary`, die Aussage trägt die Mitte). Zweiter Bogen ab 12 Uhr: `(intake/tdee − 1)` (höchstens 1 = voller Ring) in `surplus`, dünner und innen versetzt, damit beide Bögen sichtbar bleiben.
  - `tdee <= 0`: nur Hintergrundring, keine Division.
  - Mitte: Bilanz als `formatKcal(balance, signed = true)` plus „ kcal“, `headlineMedium`, `FontWeight.Bold`, Farbe `balanceColor`. Darunter klein „Bilanz“.
  - `contentDescription` (semantics): „Bilanz −320 kcal, Zufuhr 1.980 von 2.300 kcal“.
- Farblogik als reine Funktion `balanceTone(balance: Int, invalid: Boolean): BalanceTone` (DEFICIT, SURPLUS, NEUTRAL, MUTED) in `feature-dashboard` (Paket `daycheck`), abgebildet auf die Tokens aus 30c (`deficit`, `surplus`, `muted`, `onSurface`). Die Grenzen sind dieselben wie in 30c (−500 grün, −501 grau); nach Möglichkeit die Funktion aus 30c wiederverwenden (siehe Risiken).
- `DayCheckContent`: Kopf = `Row` aus `BalanceRing` (ca. 160 dp) und rechts `Column` mit „Zufuhr“ und „Verbrauch“ (Label `bodyMedium`, Zahl samt Einheit `titleLarge`, `FontWeight.Medium`). Die drei Zeilen `daycheck_intake/tdee/balance` entfallen. Auf schmalen Breiten (< 360 dp) stehen die Zahlen unter dem Ring (`BoxWithConstraints` oder `FlowRow`).
- Abschnittskopf `SectionHeader(title, sumKcal)`: Überschrift links (`titleMedium`), Summe rechts mit Einheit (`formatKcal` + „ kcal“, `FontWeight.Medium`). Gilt für Mahlzeiten, Aktivitäten und (über den Slot, Aufgabe 34) Getränke.
  - Mahlzeiten: Summe der Einträge ohne `DRINK`.
  - Aktivitäten: `round(summary.activityKcal)` (nicht ausgeblendete Einträge sind bereits darin enthalten, D-35).
  - Getränke: kommt aus 34 (Summe der `DRINK`-Einträge).
  - Es gilt Mahlzeiten + Getränke = Zufuhr (`summary.intakeKcal`); die Aktivitäten-Summe ist nicht der Verbrauch (der enthält BMR und Basisfaktor).
- `DayCheckUiState.Content` bekommt `meals: List<IntakeEntry>` (ohne DRINK) und `mealsKcal: Int`; `DayCheckViewModel` filtert `intakes` (heute enthält die Mahlzeiten-Liste die Getränke mit, `intakes = intakes.sortedBy { it.timestamp }`). Die Getränke bleiben im Slot `drinksSection`.
- Statuszeile (`daycheck_status_*`) und Hinweiskarte bei UNGÜLTIG bleiben.
### Ausdrücklich nicht enthalten
- Änderungen an der Bilanzformel, am Dashboard-Kopf oder an der Wochenansicht. Die Getränke-Überschrift im Slot kommt mit Aufgabe 34.

## Betroffene Module und Dateien
- core-ui: `components/BalanceRing.kt` (neu), `theme/StatusColors.kt` (aus 30c, nur nutzen), README.md
- feature-dashboard: `daycheck/DayCheckScreen.kt`, `DayCheckUiState.kt`, `DayCheckViewModel.kt`, neu `BalanceTone.kt`; `res/values/strings.xml` (`daycheck_balance_label`, Einheit, Beschreibung; Zeilen `daycheck_intake/tdee/balance` ersetzen); README.md

## Abhängigkeiten
- 30c (Tokens `deficit`, `surplus`, `muted`), 16/17 (Tagescheck). READMEs: feature-dashboard, core-ui.

## Akzeptanzkriterien
1. [ ] Der Kopf zeigt den Ring mit der Bilanz in der Mitte (groß, fett, mit „kcal“) und daneben Zufuhr und Verbrauch mit Einheit, Schrift größer als vorher.
2. [ ] Ring-Füllung = Zufuhr/Verbrauch bis 100 %; darüber ein zweiter Bogen in `surplus`-Farbe; bei Verbrauch 0 kein Absturz.
3. [ ] Farbe der Bilanz: −500…−1 grün, 0 neutral, > 0 rot, < −500 grau, UNGÜLTIG grau; heute wie vergangene Tage nach Bilanz. Zusätzlich trägt das Vorzeichen die Aussage.
4. [ ] Mahlzeiten, Aktivitäten und Getränke haben Überschrift links und kcal-Summe rechts; Mahlzeiten + Getränke = Zufuhr.
5. [ ] Getränke-Einträge erscheinen nicht mehr in der Mahlzeiten-Liste.
6. [ ] Statuszeile und UNGÜLTIG-Hinweis unverändert; hell und dunkel lesbar; `contentDescription` am Ring.
7. [ ] Kopfkommentare (D-53), READMEs, `scripts/check.sh` grün.

## Testfälle
Automatisiert (`DayCheckViewModelTest`, neu `BalanceToneTest`, Ring-Geometrie als reine Funktion `ringSweeps(intake, tdee)` mit Test in core-ui):
- `ringSweeps(1.150, 2.300)` → erster Bogen 50 %, zweiter 0. `(2.300, 2.300)` → 100 % / 0. `(2.760, 2.300)` → 100 % / 20 %. `(5.000, 2.300)` → zweiter Bogen auf 100 % begrenzt. `(500, 0)` → 0 / 0.
- Farbe: −500 DEFICIT, −501 MUTED, −1 DEFICIT, 0 NEUTRAL, +1 SURPLUS, UNGÜLTIG mit −900 MUTED; heute (OPEN) mit −300 DEFICIT.
- ViewModel: Tag mit Frühstück 400, Mittag 700, Cola 140 (DRINK): `meals` = 2 Einträge, `mealsKcal` 1.100, Zufuhr 1.240 = 1.100 + 140.
- Tag nur mit Getränken: Mahlzeiten leer („Keine Einträge“), Summe 0 kcal.
- Aktivitätensumme = `round(activityKcal)`, z. B. 312,4 → 312.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro, gemeinsam für 32, 33 und 34)
Siehe Aufgabe 34 (eine Liste für Block B13); Punkte zu 32: Ring und Mitte, Farben, Überschuss-Bogen, Abschnittssummen, Getränke nicht mehr unter Mahlzeiten.

## Risiken
- Die Farbregel steht schon in 30c (Wochenleiste). Doppelte Logik vermeiden: Falls 30c sie als Funktion in `core-ui` oder `core-domain` anlegt, diese nutzen; sonst `balanceTone` hier anlegen und 30c nicht nachträglich ändern.
- Ring und Zahlen auf schmalen Geräten und bei großer Systemschrift: `maxLines = 1`, Layout bricht um.
- Aktivitäten-Summe und Verbrauch sind verschiedene Größen; Beschriftung „Aktivitäten“ nicht als „Verbrauch“ missverständlich machen.

## Kontextbedarf
Klein: `docs/gamification.md` 3.2, README feature-dashboard (Paket `daycheck`) und core-ui, 30c.

## Agent-Zuschnitt
- Sonnet: `BalanceRing`, `ringSweeps`, `balanceTone`, Kopf und Abschnittsköpfe, ViewModel-Filter, Tests.
- Haiku: strings, READMEs.
- Opus-Review: keine neue Formel, Farbe nicht allein, Summen stimmen mit `intakeKcal` überein.
