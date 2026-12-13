# 42 – Einheitlicher Kopf: Titel, Datumsleiste, Link zum Tagescheck

## Klärung (2026-12-13, D-113)
- Nutzer: Mahlzeiten bekommt wie Aktivitäten oben den Titel „Mahlzeiten“, darunter die Datumsleiste.
- Nutzer: Unter dem Datum steht bei Mahlzeiten und Aktivitäten ein Link zum Tagescheck des gewählten Tages (der Tagescheck hat keinen eigenen Reiter).
- Nutzer: Der Tagescheck nutzt dieselbe Datumsleiste mit ‹ und › wie Mahlzeiten und Aktivitäten (bisher Textknöpfe „Vorheriger/Nächster Tag“ und ein langes Datum).
- Opus (nicht gefragt): Datumsleiste und Datumsauswahl ziehen als gemeinsame Composables nach `core-ui` (`DayNavigator`, `DayPickerDialog`, mit `java.time.LocalDate`, weil core-ui nicht von core-domain abhängt). Damit öffnet ein Tipp auf das Datum auch im Tagescheck die Datumsauswahl. Die Grenzen sind die vorhandenen `canGoBack`/`canGoForward` und dazu min/max aus dem jeweiligen Zustand; fehlt min/max im DayCheckUiState, ergänzt Sonnet das (gleiche Regel wie bei den Pfeilen). Der Link ist ein `TextButton` „Zum Tagescheck ›“, linksbündig oder mittig unter der Leiste (Sonnet wählt, was ruhiger aussieht). Wurde Mahlzeiten/Aktivitäten aus dem Tagescheck desselben Tages geöffnet (vorheriger Back-Stack-Eintrag ist `DayCheckRoute` mit gleichem Datum), führt der Link per `popBackStack()` zurück statt eine Schleife zu bauen. Sonst `navigate(DayCheckRoute(date))` im aktuellen Back-Stack (wie D-78). Titelstil wie Aktivitäten (`headlineSmall`); der Tagescheck behält seinen Titel, nur in `headlineSmall` statt `headlineMedium`, damit die drei Seiten gleich wirken.

## Umfang
### Enthalten
- core-ui neu `components/DayNavigator.kt`: `DayNavigator(date: LocalDate, isToday: Boolean, canGoBack, canGoForward, onPrevious, onNext, onPick)` (Aussehen wie bisheriges `DateBar` in IntakeScreen, „Heute, …“-Präfix, contentDescriptions) und `DayPickerDialog(current, min, max, onSelect, onDismiss)`. Strings (Heute-Präfix, Vor/Zurück, OK/Abbrechen) in core-ui `strings.xml`, gleicher Text wie bisher.
- feature-intake `IntakeScreen.kt`: Titel „Mahlzeiten“, `DayNavigator`, Link; eigenes `DateBar`/`DayPickerDialog` und dadurch ungenutzte Strings entfernen. Neuer Parameter `onOpenDayCheck: (LogicalDate) -> Unit` über `IntakeGraph`.
- feature-activity `ActivityScreen.kt`: dasselbe (Titel vorhanden), Parameter `onOpenDayCheck` über `ActivityGraph`.
- feature-dashboard `daycheck/DayCheckScreen.kt`: Zeile mit Textknöpfen durch `DayNavigator` + `DayPickerDialog` ersetzen; ViewModel bekommt ein Ereignis für ein gewähltes Datum (`DayCheckEvent.SelectDate` o. ä.), falls es keins gibt.
- app `KilocoachNavHost.kt`: `onOpenDayCheck` verdrahten (Pop-Regel oben).
- Tests: DayCheckViewModel (Datum wählen, Grenzen); bestehende Tests anpassen.
### Ausdrücklich nicht enthalten
- Eigener Reiter für den Tagescheck, Wischgesten, Änderungen am Tagescheck-Inhalt.

## Akzeptanzkriterien
1. [x] Mahlzeiten zeigt oben „Mahlzeiten“, darunter die Datumsleiste ‹ Datum ›, Aktivitäten unverändert im Aufbau.
2. [x] Tagescheck, Mahlzeiten und Aktivitäten haben dieselbe Datumsleiste (gleiche Pfeile, Schrift, „Heute, …“), Tipp aufs Datum öffnet überall die Datumsauswahl mit denselben Grenzen wie die Pfeile.
3. [x] Unter dem Datum öffnet „Zum Tagescheck“ den Tagescheck des gewählten Tages; aus dem Tagescheck kommend führt er zurück, ohne Schleife im Back-Stack.
4. [x] Kein doppelter DateBar/DayPicker-Code mehr in den Features.
5. [x] Kopfkommentare (D-53), READMEs (core-ui, feature-intake, feature-activity, feature-dashboard), `scripts/check.sh` grün.
