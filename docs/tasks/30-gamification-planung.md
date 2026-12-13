# 30 – Gamification (Planungsaufgabe)

## Klärung (2026-12-09, D-100)
Diese Punkte gehen dem Rest der Datei vor.
- Die Rückfragen sind beantwortet (Nutzer): UNGÜLTIGE Tage setzen die Serie fort. Nur der aktuelle Stand wird angezeigt, keine Verlaufsseite. Ton locker, etwas feierlich, abwechslungsreich (Beispielsätze in `docs/gamification.md`). Schwellen −500 und 0,8 passen. Es gibt keine Punkte oder Level, die Zahlen stehen nur als kcal-Werte und Tageszahlen.
- Teilaufgabe 30d (Snackbar nach Tagesabschluss) entfällt, weil es seit D-81 keinen Abschluss mehr gibt; die Anzeige geht in 30b (Dashboard-Karte „Dranbleiben“) auf.
- Kein Modul `feature-gamification` (Abweichung von D-4): Regeln in `core-domain` (`domain/gamification`, `AchievementRules`), Oberfläche in `feature-dashboard` (Pakete `gamification` und `weeks`). Die Zeilen unter „Später“ in „Betroffene Module und Dateien“ sind entsprechend zu lesen.
- Ergebnis-Dateien: `docs/gamification.md`, `docs/tasks/30a-domain-achievements.md`, `30b-streak-karte.md`, `30c-wochen-kalender.md`. Die Umsetzung läuft als Block B12 (30a, 30b, 30c).
- Die Plakettenregeln und Beispiele (Serie, Woche gepflegt, Tagesziel, Kategorien, Wochenplaketten) stehen in `docs/gamification.md`; die Sicht der Wochenauswertung (Tagesleiste) kommt in 30c.

## Ziel
Aus [U5] ein schlankes Regelkonzept und Teilaufgaben 30a… ableiten. Das Ergebnis ist ein Dokument, kein Code. Die Umsetzung beginnt erst nach Freigabe durch den Nutzer (nach M2).

## Umfang
### Enthalten
- Konzept `docs/gamification.md` (Regeln, Schwellen, Texte, Nicht-Ziele) und Abgleich mit [U1], [U2] (keine neuen Schalter) und [T3].
- Vorschlag Regeln (alles aus `DaySummary` abgeleitet, nichts gespeichert, passt zu "abgeleitet nie speichern"):
  - Streak = Anzahl aufeinanderfolgender **abgeschlossener** Tage (auch UNGÜLTIG zählt für Datenpflege, nicht für Ziel), endend gestern oder heute; ein noch offener heutiger Tag bricht nicht.
  - Dreitage-Streak = Streak ≥ 3 (Plakette einmal je Serie).
  - Datenpflege = Woche mit ≥ 5 von 7 Tagen abgeschlossen (Vorschlag).
  - Tagesziel erreicht = Tag gültig abgeschlossen **und** −500 ≤ Bilanz ≤ −Zieldefizit·0,8 (Schwellen als Vorschlag, Rückfrage).
  - Leicht negative Woche = [T7] erfüllt und −500 ≤ Wochen-⌀ < 0.
  - Keine Belohnung für extreme Defizite: Tage mit Bilanz < −500 oder UNGÜLTIG lösen keine Zielplakette aus; kein Text, der Verzicht lobt.
  - Ton: dezent, ohne Druck, keine Verluststrafen ("Streak verloren" erscheint nicht, nur Neustart "Neue Serie").
- Modulvorschlag `feature-gamification` (D-4), Regeln in core-domain (`AchievementRules`), Anzeige als Slot im Dashboard über Dependencies.
- Teilaufgaben, jede im Format der Aufgabendateien:
  - 30a Domain-Regeln `AchievementRules` + Tests (Streak, Wochenziele, Grenzfälle 03:00, Teilwoche, UNGÜLTIG). Klein.
  - 30b Modul `feature-gamification` und Streak-Karte im Dashboard-Slot. Klein.
  - 30c Wochenplaketten in der Wochenauswertung (Anbindung an Aufgabe 21). Klein.
  - 30d Dezentes Feedback nach Tagesabschluss (Snackbar-Text, kein Konfetti). Klein.
- Rückfragen an den Nutzer: Zählen UNGÜLTIGE Tage zum Streak? Sollen Plaketten dauerhaft sichtbar sein (Verlauf) oder nur der aktuelle Stand? Gewünschter Ton und Beispielsätze? Schwellen −500/0,8 passend? Soll es gar keine Zahlen/Punkte geben?
### Ausdrücklich nicht enthalten
- Implementierung, Punkte-/Level-Systeme, Ranglisten, Push-Nachrichten, Persistenz von Erfolgen.

## Betroffene Module und Dateien
- docs/gamification.md (neu), docs/ROADMAP.md (Teilaufgaben eintragen, nur im Abschluss-Commit), docs/tasks/30a-….md bis 30d-….md (neu)
- Später: core-domain/…/domain/gamification/AchievementRules.kt, feature-gamification/ (neues Modul, README, build.gradle.kts, `settings.gradle.kts`)

## Abhängigkeiten
- M2 (Aufgaben 16, 21 abgeschlossen). READMEs: core-domain (DaySummary, WeekAggregator), feature-dashboard.

## Akzeptanzkriterien
1. [x] `docs/gamification.md` enthält jede Regel mit Zahlenbeispiel und Nicht-Ziele.
2. [x] Kein Widerspruch zu [T3], [E5], [U1], [U2] (im Dokument begründet).
3. [x] Teilaufgaben 30a–30c (30d entfällt) liegen als Dateien im Standardformat vor, je klein.
4. [x] Rückfragen sind beantwortet und die Antworten eingearbeitet, vom Nutzer freigegeben.
5. [x] ROADMAP um die Teilaufgaben ergänzt.

## Testfälle
Für die Planung selbst: Beispielrechnungen im Konzept. Für 30a später: Mo, Di, Mi abgeschlossen, heute Do offen → Streak 3 (offener heutiger Tag bricht nicht), Dreitage-Plakette. Mo–Mi abgeschlossen, Do (vergangen) offen, heute Fr offen → Streak 0. Wochen-⌀ −80 bei 3 gültigen Tagen → leicht negative Woche; ⌀ +20 → nein; ⌀ −600 → nein; 2 gültige Tage → nein ([T7]).

### Manuelle Prüfung durch Nutzer
1. Konzept lesen, Rückfragen beantworten.
2. Beispieltexte für Streak und Plaketten bewerten (Ton: dezent?).
3. Teilaufgaben freigeben oder streichen.

## Risiken
- Gamification kann zu ungesundem Verhalten motivieren (extreme Defizite, Zwang zu täglichen Einträgen); daher keine Strafen und keine Belohnung für extreme Werte.
- Regeln dürfen die Statistik nicht beeinflussen.

## Kontextbedarf
Klein: [U5], [T3], [T7], D-4, READMEs core-domain/feature-dashboard.

## Agent-Zuschnitt
- Sonnet: Konzept und Teilaufgabendateien entwerfen.
- Haiku: Formatierung der Teilaufgaben.
- Opus-Review: Regeln stehen zu [U5], keine Belohnung extremer Defizite, Schwellen als Vorschlag gekennzeichnet, Beispielrechnungen stimmen, Rückfragen vollständig.
