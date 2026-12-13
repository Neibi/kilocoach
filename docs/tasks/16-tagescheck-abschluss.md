# 16 – Tagescheck und Tagesabschluss

## Klärung (2026-12-06, D-75)
Diese Punkte gehen dem Rest der Datei vor.
- Es gibt kein „Abschluss aufheben“. Wie vorgeschlagen bleibt ein Tag abgeschlossen und kann weiter ergänzt werden.
- Antippen eines Eintrags im Tagescheck öffnet „Erfassen“ bzw. „Aktivität“ für diesen Tag. Bearbeitet wird dort, eine eigene Route je Eintrags-`id` gibt es nicht.
## Ziel
Ein Tagescheck-Screen zeigt für einen wählbaren Tag Einträge, Aktivitäten und Bilanz und schließt den Tag ab. Bei zu geringer Zufuhr ist der Abschluss erlaubt, der Tag wird UNGÜLTIG ([T2]) und der Nutzer erhält einen sachlichen Hinweis.

## Umfang
### Enthalten
- Use Case `CloseDay` in core-domain: `invoke(date, confirmInvalid = false): CloseOutcome` mit `Closed`, `NeedsConfirmation(intake, minIntake)`, `AlreadyClosed`. Prüft Gültigkeit über `DayEvaluator` (Aufgabe 04) und ruft `DayRepository.setClosed(date, true)`. Wird in Aufgabe 18 vom Receiver wiederverwendet.
- `DayCheckScreen(state, onEvent)` und `DayCheckViewModel` in feature-dashboard: Datumsleiste (zurück/vor, nicht vor Starttag D-25, nicht nach heute), Liste der IntakeEntries und ActivityEntries (nur Anzeige, Tippen ruft Callbacks `onEditIntake(id)` / `onEditActivity(id)` / `onAddIntake(date)` / `onAddActivity(date)`), Bilanzkopf (Zufuhr, TDEE, Bilanz, Status aus `DaySummary`).
- Slot `drinksSection: @Composable (LogicalDate) -> Unit` mit Platzhalter (leerer Default), befüllt in Aufgabe 17.
- Button "Tag abschließen": bei `NeedsConfirmation` Dialog mit Text, Buttons "Ergänzen" (schließt Dialog) und "Trotzdem abschließen" (`confirmInvalid = true`).
- Hinweistext (Vorschlag, `strings.xml`): "Die Zufuhr (%1$d kcal) liegt unter der Mindestzufuhr von %2$d kcal. Der Tag wird abgeschlossen, zählt aber nicht in Auswertung und Prognose. Du kannst jederzeit etwas ergänzen." Nach dem Abschluss eines UNGÜLTIGEN Tags steht derselbe Hinweis als Karte im Screen.
- Abgeschlossener Tag: Button wird zur Statusanzeige "Abgeschlossen" bzw. "Ungültig (zählt nicht)". Nachträge bleiben möglich, Status wird neu abgeleitet ([T4], D-7).
- Route `DayCheckRoute(date: String)` (ISO-Datum) mit `navDeepLink` `kilocoach://daycheck/{date}`. `:app` löst Intents mit dieser Data-URI auf (für Aufgabe 18).
- Vorgeschlagene Entscheidung (neue D-Nummer beim Umsetzen): **Es gibt kein "Abschluss aufheben".** [T4] verlangt nur Ergänzen und Abschließen. Ein versehentlich abgeschlossener Tag bleibt abgeschlossen und ist weiter ergänzbar. `setClosed(d, false)` bleibt nur als Repository-Funktion (Import/Merge).
### Ausdrücklich nicht enthalten
- Inhalt der Getränke-Sektion (Aufgabe 17), Push-Aktionen (18), Wochenauswertung (21).
- Bearbeiten-Masken für Einträge und Aktivitäten (Aufgaben 12, 14); hier nur Navigation dorthin.

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/day/CloseDay.kt (+ Test unter src/test)
- feature-dashboard/src/main/kotlin/de/apps/kilocoach/dashboard/daycheck/DayCheckScreen.kt, DayCheckViewModel.kt, DayCheckRoute.kt
- feature-dashboard/src/main/kotlin/de/apps/kilocoach/dashboard/DashboardDependencies.kt (um `closeDay` ergänzen), DashboardGraph.kt
- feature-dashboard/src/main/res/values/strings.xml, feature-dashboard/README.md
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt (Dependencies verdrahten, Callback-Routen), app/src/main/AndroidManifest.xml (nur falls Intent-Filter nötig)

## Abhängigkeiten
- 15: Dashboard-Modul, `DashboardDependencies`, Link "Tagescheck" für heute und offene Vortage.
- 04: `DayEvaluator`, `DaySummary`, `ObserveDaySummaries`. 12/14: Routen zum Bearbeiten (nur als Lambdas).
- README von core-domain, feature-dashboard, core-ui (Hinweiskarte, kcal-Anzeige).

## Akzeptanzkriterien
1. [ ] `CloseDay` liefert `Closed` und ruft `setClosed(date, true)` genau einmal, wenn Zufuhr ≥ Mindestzufuhr.
2. [ ] Bei Zufuhr < Mindestzufuhr und `confirmInvalid = false` wird nichts gespeichert, Ergebnis `NeedsConfirmation`.
3. [ ] Mit `confirmInvalid = true` wird abgeschlossen, `DaySummary.status` ist danach UNGÜLTIG.
4. [ ] Datumsleiste lässt keinen Tag vor Starttag und keinen Tag nach heute (logischer Tag [T1]) zu.
5. [ ] Der Screen für einen vergangenen Tag zeigt dessen Einträge und Bilanz; Abschluss funktioniert dort ebenso.
6. [ ] Ein Nachtrag bei abgeschlossenem Tag lässt `closed = true` und ändert nur die abgeleitete Bilanz.
7. [ ] `drinksSection` wird mit dem angezeigten Datum aufgerufen.
8. [ ] Deep Link `kilocoach://daycheck/2026-12-03` öffnet den Tagescheck dieses Tages.
9. [ ] Alle Texte stehen in `strings.xml`; `scripts/check.sh` grün.

## Testfälle
Automatisiert (Fakes für Repositories, BMR 1700 → Mindestzufuhr 1500 laut [E5]):
- Zufuhr 1800, offen → `Closed`; `setClosed` 1× aufgerufen.
- Zufuhr 1500 (Grenze) → `Closed` (nicht kleiner).
- Zufuhr 1499 → `NeedsConfirmation(1499, 1500)`; mit Bestätigung `Closed`, Status UNGÜLTIG.
- Zufuhr 0 (leerer Tag) → `NeedsConfirmation(0, 1500)`.
- Bereits abgeschlossener Tag → `AlreadyClosed`, kein zweiter Schreibzugriff.
- ViewModel: Datum = Starttag → "zurück" deaktiviert; Datum = heute → "vor" deaktiviert. Um 02:30 Ortszeit ist "heute" der Vortag-Kalendertag [T1].
- Nachtrag 200 kcal auf UNGÜLTIGEN Tag mit Zufuhr 1400: Status wird ABGESCHLOSSEN (1600 ≥ 1500).

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro, Emulator API 34)
1. Dashboard → heutigen Tagescheck öffnen → Einträge und Bilanz des Tages sichtbar.
2. Mit wenig Zufuhr "Tag abschließen" → Dialog mit Hinweis, "Ergänzen" schließt nur den Dialog.
3. "Trotzdem abschließen" → Status "Ungültig (zählt nicht)", Hinweiskarte sichtbar.
4. Eintrag ergänzen, bis Zufuhr ≥ Mindestzufuhr → Status wechselt auf "Abgeschlossen".
5. Zurück zu gestern navigieren, Tag abschließen → klappt; Dashboard zeigt den Vortag nicht mehr als offen.
6. `adb shell am start -a android.intent.action.VIEW -d kilocoach://daycheck/2026-12-01 de.apps.kilocoach` → Tagescheck für diesen Tag.

## Risiken
- Das Deep-Link-Schema muss mit dem PendingIntent aus Aufgabe 18 übereinstimmen. Vorgabe hier ist maßgeblich.
- Fehlende Bearbeiten-Routen aus 12/14 zum Zeitpunkt der Umsetzung: Lambdas bleiben dann `TODO`-frei als No-op und werden dokumentiert.

## Kontextbedarf
Klein: READMEs von core-domain und feature-dashboard, [T2]/[T4]/[E5], D-7/D-9.

## Agent-Zuschnitt
- Sonnet: `CloseDay` mit Tests, Screen, ViewModel, Route, Verdrahtung.
- Haiku: `strings.xml`, README-Update, Gradle-Läufe.
- Opus-Review: Status nie gespeichert (D-7); Grenzfall 1500/1499; Zeit nur über `Clock`; keine Abhängigkeit zu feature-intake; Entscheidung "kein Aufheben" als D-n dokumentiert.
