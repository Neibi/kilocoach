# 40 – Heute: Streak-Grafik und Erfassen-Gruppe

## Klärung (2026-12-10, D-107)
Siehe D-107. Kurz: „Dranbleiben“ → „Streak“ mit Zahl, Balken bis zur nächsten Marke mit Zielflagge, Kette der letzten 7 Tage, eine Textzeile; Erfassen-Knöpfe + abgesetzter Tagescheck in einer Karte.

## Umfang
### Enthalten
- core-domain `gamification/AchievementRules`: `nextMilestone(days)` (3, 7, 14, 30, 50, 100, danach +100) und `previousMilestone(days)` für den Balken; Tests an den Grenzen (0, 2, 3, 13, 14, 100, 101, 250).
- feature-dashboard `gamification/StreakCardState`: Kette der letzten 7 Tage (gestern zuletzt vor heute; je Tag Kategorie bzw. offen, heute = Umriss), Balkenwerte; `streak`-Text und `yesterday`-Text zu genau einer Zeile zusammenführen (Waiting → Nachtrag-Text, sonst Gestern-Text, sonst Serien-Text). `showStreakBadge` entfällt (Flagge), `showWeekTendedBadge` bleibt als Chip.
- `StreakCard`: Titel „Streak“, große Zahl mit Flammen-Symbol (eigenes Vector-Drawable), Balken mit Flagge und Zielzahl, Punktkette (Farben wie Tagesleiste, offener Gestern-Punkt gestrichelt und antippbar → `onOpenDay(gestern)`), eine Textzeile.
- `DashboardScreen`: Erfassen-Gruppe als eine Karte: drei gleich breite Symbol-Knöpfe mit kurzer Beschriftung (Mahlzeit, Aktivität, Getränk), `HorizontalDivider`, darunter „Tagescheck“ als flacher Knopf über die volle Breite. Die bisherigen drei Vollbreite-Knöpfe und der Tagescheck-Knopf oben entfallen.
- Ungenutzte Strings (`dashboard_streak_chip_three_days`, Titel „Dranbleiben“) entfernen, die Text-Arrays `dashboard_streak_*` bleiben unverändert (vom Nutzer bearbeitet).
- Tests: Mapper (Kette, Zeilenwahl, Balken), Marken.
### Ausdrücklich nicht enthalten
- Neue Texte, gespeicherte Erfolge, Animationen/Konfetti.

## Akzeptanzkriterien
1. [x] Die Karte heißt „Streak“ und zeigt Zahl, Balken mit Flagge zur nächsten Marke und 7 Punkte; genau eine Textzeile.
2. [x] Bei 12 Tagen steht die Flagge bei 14, der Balken ist zwischen 7 und 14 zu ca. 70 % gefüllt.
3. [x] Ist gestern offen, ist der Punkt gestrichelt; Tipp darauf öffnet den Tagescheck von gestern.
4. [x] Mahlzeit/Aktivität/Getränk stehen nebeneinander in einer Karte, „Tagescheck“ darunter abgesetzt; alle vier Ziele öffnen wie bisher.
5. [x] Kopfkommentare (D-53), READMEs, `scripts/check.sh` grün.
