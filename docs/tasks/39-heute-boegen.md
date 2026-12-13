# 39 – Heute: Tagesregenbogen und Wochenfächer

## Klärung (2026-12-10, D-107)
Siehe D-107. Kurz: Restbudget-Text weg, Karte mit Wochenfächer (groß, links) und Tagesregenbogen (klein, rechts), Hauptzahl Bilanz.

## Umfang
### Enthalten
- core-ui `components/`: `DayRainbow` (Vollkreis, Außenband Verbrauch = Grund + Aktivität zweifarbig, Innenband Zufuhr, Skala `max(tdee, intake)`, Bilanz in der Mitte unten) und `WeekFan` (7 Segmente Mo–So, Farbe je Tag aus den Status-Tokens, radiale Füllung laut D-107, offen/künftig = Umriss, heute mit Rand). Bogenanteile/Füllgrade als reine Funktionen (wie `ringSweeps`) mit Unit-Tests. Farben als Theme-Tokens (hell/dunkel), Texte und `contentDescription` in core-ui.
- feature-dashboard `DashboardUiState`/`buildDashboardState`: `remainingKcal` entfernen, `activityKcal` und die DayCell-Liste der laufenden Woche ergänzen (vorhandene Logik aus `weeks/WeeksUiState.kt` wiederverwenden, nicht neu rechnen). `DashboardScreen`: neue Karte statt Restbudget-Text, Zufuhr/Verbrauch/Bilanz-Zeilen, Hinweissatz und Karte „Diese Woche“; Tipp Tag → `onOpenDay(today)`, Tipp Woche → `onOpenWeeks`. Reihenfolge laut D-107 (Hinweise zuerst).
- Strings `dashboard_remaining`, `dashboard_over_budget`, `dashboard_tdee_note` und nicht mehr genutzte entfernen; `DayBudget.remaining` nur entfernen, wenn sonst ungenutzt.
- Tests: Mapper (activityKcal, Wochenzellen), reine Bogen-/Füllfunktionen (Überschuss, 0 kcal, nichts erfasst, Zieldefizit 0).
### Ausdrücklich nicht enthalten
- Zielmarke auf dem Tagesbogen, Animationen, Änderungen am Tagescheck-Ring oder an der Wochenseite.

## Akzeptanzkriterien
1. [x] Kein „bis zum Ziel“/„über dem Budget“ mehr auf Heute.
2. [x] Woche (ca. 60 %) und Tag (ca. 40 %) stehen nebeneinander in einer Karte, auf dem Pixel ohne abgeschnittene Zahlen.
3. [x] Der Tagesbogen zeigt den Aktivitätsanteil sichtbar getrennt; Zufuhr über dem Verbrauch reicht über das Verbrauchsband hinaus.
4. [x] Die Fächerfarben entsprechen den Farben der Tagesleiste auf der Wochenseite für dieselben Tage.
5. [x] Hell und dunkel lesbar, TalkBack liest Bilanz, Zufuhr, Verbrauch bzw. ⌀ und Tage vor.
6. [x] Kopfkommentare (D-53), READMEs (core-ui, feature-dashboard), `scripts/check.sh` grün.
