# Gamification – Konzept (Aufgabe 30, D-100)

Stand 2026-12-09. Klärung mit dem Nutzer am selben Tag; Nutzerentscheidungen sind mit „Nutzer“ markiert, der Rest ist von Opus festgelegt. Anforderung: [U5]. Es entsteht kein Code in dieser Aufgabe; die Umsetzung steht in 30a–30c.

## 1. Leitplanken
- Alles wird aus `DaySummary` abgeleitet. Es wird **nichts gespeichert**, es gibt keine neuen Datenfelder, Berechtigungen oder Einstellungen (D-52, [U2]).
- Die Statistik (⌀, Summe, Prognose, kumulierte Bilanz) bleibt unverändert. Gamification liest nur und schreibt nirgends hin.
- Nur der **aktuelle Stand** wird angezeigt, keine Verlaufsseite, keine „einmal erreicht, immer sichtbar“-Plaketten (Nutzer).
- Nie Belohnung oder Lob für sehr große Defizite oder ungültige Tage, kein Text lobt Verzicht. Keine Verluststrafen: „Streak verloren“ erscheint nirgends.
- Ton locker und etwas feierlich, abwechslungsreich (Nutzer), aber ohne Druck.
- Schreibweise: Statusnamen der Doku (ABGESCHLOSSEN, UNGÜLTIG, OFFEN) entsprechen im Code `DayStatus.CLOSED`, `INVALID`, `OPEN`.

## 2. Begriffe und Regeln

### 2.1 „Eingetragen“
Ein Tag ist **eingetragen**, wenn sein Status ABGESCHLOSSEN oder UNGÜLTIG ist, also ein vergangener Tag mit mindestens einer Mahlzeit (D-81). OFFEN (heute, Zukunft, vergangen ohne Mahlzeit) ist nicht eingetragen. Fehlt ein Datum in der Liste, gilt es als nicht eingetragen. Ein Nachtrag ([T4]) ändert den Status und damit sofort alle Anzeigen.

### 2.2 Serie (Streak)
Anzahl aufeinanderfolgender eingetragener Tage, die **gestern** enden, nie vor dem Starttag. Heute zählt nicht mit und bricht nicht ab: Der heutige Tag ist bis 03:00 des Folgetags OFFEN ([T1]). UNGÜLTIG setzt die Serie fort (Nutzer, weil es um Datenpflege geht, nicht um das Ziel).

Zustände (`today` = logischer Tag [T1], `y` = today − 1):

| Lage | Zustand | Länge |
|---|---|---|
| `y` eingetragen | **Läuft** | Länge des Laufs bis `y`, rückwärts bis zum ersten nicht eingetragenen Tag oder bis zum Starttag |
| `y` OFFEN, `y − 1` ≥ Starttag und eingetragen | **Serie wartet** | Länge des Laufs bis `y − 1` |
| sonst (`y` OFFEN, `y − 1` OFFEN oder vor dem Starttag) | **Neue Serie** | 0 |

Gibt es keinen vergangenen Tag seit dem Start (`today` = Starttag), existiert keine Serie und die Karte erscheint nicht (siehe 3.1). „Serie wartet“ repariert sich durch den Nachtrag von gestern ([T4]); es gibt keine Frist und keinen Zähler für Lücken.

Beispiele (Woche Mo 07.12. bis So 13.12.2026, Starttag weit davor, alle Tage davor OFFEN, sofern nicht genannt):

| Nr | Lage | Ergebnis |
|---|---|---|
| S1 | Mo, Di, Mi eingetragen, heute Do | Läuft, 3 |
| S2 | Mo, Di, Mi eingetragen, Do OFFEN, heute Fr | Serie wartet, 3 |
| S3 | Mo eingetragen, Mi OFFEN, Do OFFEN, heute Fr | Neue Serie, 0 (Mo liegt hinter der Lücke) |
| S4 | Mo ABGESCHLOSSEN, Di UNGÜLTIG, Mi ABGESCHLOSSEN, heute Do | Läuft, 3 (UNGÜLTIG setzt fort) |
| S5 | Starttag Mi, Mi eingetragen, heute Do | Läuft, 1 (nie vor dem Starttag; Di davor zählt nicht) |
| S6 | Starttag Mi, Mi OFFEN, heute Do | Neue Serie, 0 (`y − 1` liegt vor dem Starttag) |
| S7 | Starttag Do, heute Do | keine Karte |
| S8 | Mo, Di eingetragen, Mi (heute) hat schon Einträge, heute Mi | Läuft, 2: heute zählt nicht |
| S9 | wie S8, aber Do 02:30 | `today` = Mi, Läuft, 2 (Mi ist logisch noch heute) |
| S10 | wie S9 um Do 03:00 | `today` = Do, Läuft, 3 (Mi ist jetzt vergangen und eingetragen) |
| S11 | Mo, Di eingetragen, Mi OFFEN (leer), Do eingetragen, heute Fr | Läuft, 1 (die Lücke Mi trennt) |
| S12 | Mo–Mi eingetragen, nach Nachtrag von Do, heute Fr | Läuft, 4 (Nachtrag repariert S2) |

### 2.3 Plakette „3 Tage am Stück“ (ersetzt: Streak-Marken, D-107)

_Seit D-107 entfällt die Plakette; die Marke 3 ist Teil der Streak-Marken (`AchievementRules.nextMilestone`, Zielflagge in der Streak-Karte)._

Erscheint, wenn der Zustand **Läuft** ist und die Länge ≥ 3. In „Serie wartet“ und „Neue Serie“ erscheint sie nicht, auch nicht für die wartende Länge. Beispiele: S1 ja, S2 nein, S4 ja, Läuft mit 2 nein.

### 2.4 Plakette „Woche gepflegt“ (Datenpflege)
Gilt für jede Woche und wird an zwei Stellen angezeigt: im Dashboard für die **laufende Woche** (Woche von `today`) und als Wochenplakette auf allen Wochenkarten der Wochenauswertung (2.7). Erfüllt, wenn die Anzahl eingetragener Tage der Woche ≥ `min(5, n)` ist. `n` = Tage der Woche ab dem Starttag (Mo–So, bzw. ab Starttag, [T6] Teilwoche, `LogicalWeek.daysInWeek`), **nicht** nur bis heute. Gezählt werden Tage bis gestern, UNGÜLTIG zählt mit. Bei abgelaufenen Wochen (auch der ersten Teilwoche) zählt die Woche komplett; für die laufende Woche gilt auf der Wochenkarte dieselbe Zählung bis gestern wie im Dashboard.

| Nr | Lage | Ergebnis |
|---|---|---|
| W1 | volle Woche (n = 7), Mo–Fr eingetragen, heute Sa | 5 ≥ min(5, 7) = 5: gepflegt |
| W2 | volle Woche, Mo–Do eingetragen, Fr OFFEN, heute Sa | 4 < 5: nein |
| W3 | volle Woche, 3 ABGESCHLOSSEN + 2 UNGÜLTIG | 5: gepflegt |
| W4 | Teilwoche ab Do (n = 4), Do, Fr, Sa eingetragen, heute So | 3 < 4: nein (heute So zählt noch nicht) |
| W5 | Teilwoche ab Do (n = 4), Do–So eingetragen | 4 ≥ 4 wäre erfüllt, aber nur mit dem Sonntag; der zählt erst ab Mo 03:00, dann ist es eine andere Woche: im Dashboard nicht sichtbar, aber auf der Wochenkarte der abgelaufenen Woche (siehe Hinweis) |
| W6 | Teilwoche ab Sa (n = 2), Sa, So eingetragen | wie W5: nicht im Dashboard, aber auf der Wochenkarte |
| W7 | heute Mo | 0 eingetragene Tage der neuen Woche: nein |

Hinweis (Folge der festen Regel „n = Tage ab Starttag“): Bei einer ersten Teilwoche mit n ≤ 5 wird die Plakette im Dashboard nicht sichtbar, weil dafür auch der Sonntag eingetragen sein muss, der erst ab Montag 03:00 zählt. Auf der Wochenkarte der abgelaufenen Woche erscheint sie dann (Opus-Entscheidung, Review). Das Dashboard wird nicht gesondert behandelt. Ab n = 6 (Start Di) und in vollen Wochen ist sie bis Samstag erreichbar.

### 2.5 Tagesziel erreicht
Ein Tag mit Status **ABGESCHLOSSEN** (nicht UNGÜLTIG) und

`−500 ≤ balance ≤ −0,8 · targetDeficit`

(`targetDeficit` des Tages, D-8). Die Schwellen wurden vom Nutzer bestätigt. Das Zieldefizit ist ein Vielfaches von 25 ([E6]), also ist `0,8 · targetDeficit` ganzzahlig (Vielfache von 20). Implementierung rechnet ganzzahlig (`5 · balance ≤ −4 · targetDeficit`).

| Zieldefizit | Fenster Tagesziel |
|---|---|
| 100 | −500 … −80 |
| 125 | −500 … −100 |
| 300 | −500 … −240 |
| 500 | −500 … −400 |

### 2.6 Kategorie eines eingetragenen Tages
Gilt für die Gestern-Zeile (3.1) und die Tagesleiste (3.2). Reihenfolge der Prüfung:

| Kategorie | Bedingung | Code (Vorschlag) |
|---|---|---|
| UNGUELTIG | Status UNGÜLTIG, unabhängig von `balance` | `INVALID` |
| SEHR_GROSSES_DEFIZIT | ABGESCHLOSSEN und `balance < −500` | `VERY_LARGE_DEFICIT` |
| ZIEL | ABGESCHLOSSEN und `−500 ≤ balance ≤ −0,8 · Ziel` | `GOAL` |
| LEICHT_MINUS | ABGESCHLOSSEN und `−0,8 · Ziel < balance < 0` | `SLIGHT_DEFICIT` |
| AUSGEGLICHEN | ABGESCHLOSSEN und `balance = 0` | `BALANCED` |
| KLEINES_PLUS | ABGESCHLOSSEN und `0 < balance ≤ 200` | `SMALL_SURPLUS` |
| UEBERSCHUSS | ABGESCHLOSSEN und `balance > 200` | `SURPLUS` |

OFFEN hat keine Kategorie. Grenzen am Beispiel Ziel 300 (Fenster −500 … −240):

| balance | Status | Kategorie |
|---|---|---|
| −501 | ABGESCHLOSSEN | SEHR_GROSSES_DEFIZIT |
| −500 | ABGESCHLOSSEN | ZIEL |
| −241 | ABGESCHLOSSEN | ZIEL |
| −240 | ABGESCHLOSSEN | ZIEL |
| −239 | ABGESCHLOSSEN | LEICHT_MINUS |
| −1 | ABGESCHLOSSEN | LEICHT_MINUS |
| 0 | ABGESCHLOSSEN | AUSGEGLICHEN |
| +1 | ABGESCHLOSSEN | KLEINES_PLUS |
| +200 | ABGESCHLOSSEN | KLEINES_PLUS |
| +201 | ABGESCHLOSSEN | UEBERSCHUSS |
| −300 | UNGÜLTIG | UNGUELTIG (kein Ziel) |
| −650 | UNGÜLTIG | UNGUELTIG |

Die Obergrenze 200 (`SMALL_SURPLUS_MAX_BALANCE`) ist eine benannte Konstante in `core-domain` und unabhängig vom Ziel. Mit Ziel 100: −80 ZIEL, −79 LEICHT_MINUS. Mit Ziel 500: −400 ZIEL, −399 LEICHT_MINUS.

### 2.7 Wochenplaketten (Karte der Wochenauswertung)
- **„Leicht im Minus“:** [T7] erfüllt (`WeekSummary.enoughData`, ≥ 3 ABGESCHLOSSENE Tage) **und** `−500 ≤ avgBalance < 0`. Verwendet wird das angezeigte, ganzzahlig gerundete ⌀ aus `WeekAggregator` (D-15); es gibt keine zweite Formel.
- **„Woche gepflegt“** (2.4), ebenfalls auf der Wochenkarte (Opus, Review).
- **„n× Tagesziel“:** Anzahl der ZIEL-Tage der Woche, nur wenn n ≥ 1.

| Nr | Lage | Ergebnis |
|---|---|---|
| P1 | ⌀ −80 bei 3 gültigen Tagen | Leicht im Minus |
| P2 | ⌀ +20 bei 3 gültigen Tagen | nein |
| P3 | ⌀ −600 bei 3 gültigen Tagen | nein (< −500) |
| P4 | ⌀ −80 bei 2 gültigen Tagen | nein ([T7], „zu wenig Daten“) |
| P5 | ⌀ −500 bei 3 gültigen Tagen | ja (Grenze) |
| P6 | ⌀ 0 (z. B. −150, −120, +270) | nein (nicht < 0) |
| P7 | Kontrollbeispiel [T9]: Mo −150, Di −120, Mi +30, Ziel 300 | ⌀ −80: Leicht im Minus; Tagesziel: −150 und −120 liegen über −240, also LEICHT_MINUS, +30 KLEINES_PLUS: 0 ZIEL-Tage, keine Plakette „Tagesziel“ |
| P8 | Ziel 300, Tage −261, −300, −100, −510 (alle ABGESCHLOSSEN) | ZIEL-Tage: −261, −300 → „2× Tagesziel“ (−100 LEICHT_MINUS, −510 SEHR_GROSSES_DEFIZIT zählen nicht); ⌀ = −1171 / 4 = −292,75 → −293 (D-15), Leicht im Minus ja |
| P9 | UNGÜLTIGE Tage in der Woche | zählen für keine Wochenplakette |

## 3. Anzeige

### 3.1 Dashboard-Karte „Dranbleiben“ (seit D-107: Karte „Streak“)

_Ersetzt durch die Streak-Karte (Zahl, Balken mit Flagge, Kette der letzten 7 Tage, genau eine Textzeile, Chip „Woche gepflegt“), siehe D-107 und Aufgabe 40; der Plaketten-Chip „3 Tage am Stück“ entfällt._

Unter der Karte „Diese Woche“. Sichtbar erst, wenn es mindestens einen vergangenen Tag seit dem Start gibt (`today` > Starttag). Inhalt von oben nach unten:
1. **Serien-Zeile** nach Zustand (2.2): Läuft (n ≥ 2), Läuft mit 1, Serie wartet, Neue Serie.
2. **Gestern-Zeile** nach Kategorie (2.6), nur wenn gestern eingetragen ist. Tipp darauf öffnet den Tagescheck von gestern (vorhandenes `onOpenDay`). Bei „Serie wartet“ ist stattdessen die Serien-Zeile antippbar (Opus, damit der Nachtrag einen Tipp entfernt ist); bei „Neue Serie“ ohne Gestern-Zeile ist nichts antippbar.
3. **Plaketten-Chips:** „3 Tage am Stück“ (2.3) und „Woche gepflegt“ (2.4, laufende Woche). Ohne erfüllte Plakette gibt es keine Chip-Zeile.

Die Karte ersetzt die frühere Teilaufgabe 30d (Snackbar nach Tagesabschluss), die es seit D-81 nicht mehr geben kann, weil nichts mehr „abgeschlossen“ wird.

### 3.2 Tagesleiste in den Wochenkarten (WeeksScreen)
Nach dem Test von B12 (Nutzer): keine Pfeile, nur die farbige Zahl (−xx grün, +xx rot, grau bei sehr großem Defizit und ungültig, dort mit „!“); der Kartenkopf nennt die Kalenderwoche („KW 49 · Mo 01.12. – So 07.12.“). Die Tabelle unten gilt sinngemäß ohne Pfeile.

Jede Wochenkarte bekommt eine Leiste Mo–So. Je Zelle: Wochentag (Mo … So), Pfeil, kcal. Darunter stehen die Wochenplaketten (2.7). Blättern geschieht durch Scrollen der vorhandenen Liste (Nutzer: kein neuer Bildschirm). Tipp auf eine Zelle öffnet den Tagescheck dieses Tages (nur Tage vom Starttag bis gestern).

| Tag | Darstellung |
|---|---|
| ABGESCHLOSSEN, `−500 ≤ balance < 0` (ZIEL, LEICHT_MINUS) | grüner Pfeil ↓, Wert (z. B. −150) |
| ABGESCHLOSSEN, `balance > 0` (KLEINES_PLUS und UEBERSCHUSS) | roter Pfeil ↑, Wert (z. B. +30) |
| ABGESCHLOSSEN, `balance = 0` | „±0“ neutral, ohne Pfeil |
| SEHR_GROSSES_DEFIZIT | grauer Pfeil ↓, Wert |
| UNGÜLTIG | grauer Pfeil ↓ mit „!“ (Pfeil und Ausrufezeichen), Wert |
| OFFEN, vergangen (ab Starttag) | „·“ ohne Zahl |
| heute, Zukunft, Tage vor dem Starttag | leer |

Kompakt: kcal ohne Einheit, Vorzeichen mit U+2212 (`formatKcal`-Konvention), Tausenderpunkt. Farben sind Theme-Tokens in `core-ui` (hell und dunkel, Kontrast ≥ 4,5:1 gegen die Kartenfläche). Farbe trägt nie allein: Pfeilrichtung, „±0“, „·“, „!“ und eine `contentDescription` je Zelle („Montag, Defizit 150 kcal“, „Dienstag, Überschuss 30 kcal“, „Mittwoch, ausgeglichen“, „Donnerstag, sehr großes Defizit 650 kcal“, „Freitag, ungültig“, „Samstag, nichts eingetragen“) tragen die Information mit. Die Farbe Rot heißt „mehr gegessen als verbraucht“, nicht „schlecht“.

Beispiel Woche mit Ziel 300: Mo −150 (grün ↓ −150), Di +320 (rot ↑ +320), Mi 0 (±0), Do −650 (grau ↓ −650), Fr UNGÜLTIG −900 (grau ↓! −900), Sa vergangen ohne Eintrag (·), So leer (heute).

## 4. Texte
Die Texte stehen in `feature-dashboard/src/main/res/values/strings.xml` (`dashboard_streak_*`); die Zahl der Varianten je Situation ist frei (StreakCard wählt über die Array-Länge).

Je Situation eine `string-array` in `feature-dashboard/res/values/strings.xml` mit 3–5 Varianten. Die Auswahl ist deterministisch und stabil über den logischen Tag:

`Index = floorMod(today.toEpochDay() + situationIndex, Anzahl der Varianten)`

`today` ist der logische Tag [T1], also wechselt die Variante um 03:00. Platzhalter: `%1$s` ist eine Zahl mit Einheit aus einer Plural-Ressource („1 Tag“, „5 Tage“; im Dativ „1 Tag“, „4 Tagen“) bzw. eine vorzeichenbehaftete kcal-Angabe über `formatKcal(value, signed = true)` („+320 kcal“, „−650 kcal“). Die Texte sind ein Vorschlag, der Nutzer bewertet sie beim Test und darf sie ändern.

`situationIndex`: Serie 0, Serie mit 1 Tag 1, Serie wartet 2, Neue Serie 3, ZIEL 4, LEICHT_MINUS 5, AUSGEGLICHEN 6, UEBERSCHUSS 7, SEHR_GROSSES_DEFIZIT 8, UNGUELTIG 9, KLEINES_PLUS 10.

### Serien-Zeile
**Serie läuft, n ≥ 2** (`%1$s` = „5 Tage“)
1. „Stark: Du hast %1$s in Folge eingetragen.“
2. „Läuft: %1$s am Stück eingetragen. Weiter so!“
3. „Dranbleiben zahlt sich aus: %1$s in Folge.“
4. „Schön konstant: %1$s hintereinander eingetragen.“
5. „%1$s in Folge – das ist Routine.“

**Serie mit 1 Tag**
1. „Gestern eingetragen – das ist der Anfang einer Serie.“
2. „Eine Serie beginnt: Gestern ist drin. Heute geht es weiter!“
3. „Guter Start: Gestern ist eingetragen.“
4. „Der erste Tag der Serie steht. Bleib dran!“

**Serie wartet** (`%1$s` im Dativ, „4 Tagen“)
1. „Gestern fehlt noch – trag nach, dann läuft deine Serie mit %1$s weiter.“
2. „Kleine Lücke bei gestern: Trag nach, und deine Serie von %1$s geht weiter.“
3. „Deine Serie von %1$s wartet auf gestern. Ein Nachtrag, und sie läuft weiter.“
4. „Gestern ist noch offen. Trag es nach, dann bleibt deine Serie von %1$s erhalten.“

**Neue Serie**
1. „Eine neue Serie startet: Bleib dran!“
2. „Frischer Start: Mit dem nächsten Eintrag beginnt eine neue Serie.“
3. „Los geht es: Trag ein, und eine neue Serie beginnt.“
4. „Eine neue Serie wartet auf ihren ersten Tag.“

### Gestern-Zeile
**ZIEL**
1. „Gestern: Tagesziel erreicht.“
2. „Gestern hat es gepasst: Tagesziel erreicht!“
3. „Tagesziel von gestern: erreicht. Schön!“
4. „Gestern genau im Zielbereich – stark.“

**LEICHT_MINUS** (`%1$s` = „−120 kcal“, Variante 1 ohne Zahl)
1. „Gestern leicht im Minus – weiter so!“
2. „Gestern ein kleines Minus (%1$s). Das passt.“
3. „Gestern etwas unter dem Verbrauch: ruhig und stetig.“
4. „Gestern leicht im Minus. So geht es Schritt für Schritt.“

**AUSGEGLICHEN**
1. „Gestern exakt ausgeglichen: ±0 kcal.“
2. „Gestern punktgenau ±0: Zufuhr und Verbrauch waren gleich.“
3. „Gestern genau auf Verbrauch gegessen (±0 kcal). Heute wieder Richtung Ziel.“

**KLEINES_PLUS** (`%1$s` = „+80 kcal“)
1. „Gestern knapp drüber (%1$s) – kein Ding, heute geht es weiter.“
2. „Ein kleines Plus von gestern (%1$s). Das gleicht sich wieder aus.“
3. „Gestern ein bisschen mehr als verbraucht (%1$s). Halb so wild.“
4. „Gestern leicht im Plus (%1$s). Heute einfach weitermachen.“

**UEBERSCHUSS** (über +200 kcal, `%1$s` = „+320 kcal“; „Cheatday“ nur hier)
1. „Okay, du hattest einen Cheatday: %1$s. Heute Kurs halten!“
2. „Gestern ging es über den Verbrauch: %1$s. Heute ist ein neuer Tag.“
3. „Gestern etwas mehr gegessen als verbraucht (%1$s). Kein Drama, heute wieder Kurs halten.“
4. „Ein Tag im Plus (%1$s) gehört dazu. Heute geht es weiter.“

**SEHR_GROSSES_DEFIZIT** (`%1$s` = „−650 kcal“; fürsorglich, kein Lob)
1. „Gestern war das Defizit sehr groß (%1$s). Gönn dir heute ruhig etwas mehr.“
2. „Gestern lag die Bilanz bei %1$s, das ist viel. Iss heute ausreichend.“
3. „Gestern war es ein sehr großes Defizit (%1$s). Heute darf es ruhig etwas mehr sein.“
4. „Sehr großes Defizit gestern (%1$s). Sorg heute gut für dich und iss genug.“

**UNGUELTIG** (fürsorglich, ohne Zahl)
1. „Gestern lag die Zufuhr unter der Mindestzufuhr, der Tag zählt nicht. Iss heute bitte ausreichend.“
2. „Gestern war es zu wenig gegessen, deshalb zählt der Tag nicht. Heute gönn dir genug.“
3. „Gestern war die Zufuhr sehr niedrig. Fehlt vielleicht noch ein Eintrag? Sonst: heute ausreichend essen.“

### Chips
„3 Tage am Stück“, „Woche gepflegt“; Wochenkarte: „Woche gepflegt“, „Leicht im Minus“, „%d× Tagesziel“ (z. B. „2× Tagesziel“).

Hinweis: Die Serie zählt auch UNGÜLTIGE Tage (Datenpflege). Der UNGUELTIG-Text der Gestern-Zeile lobt nichts, die Serien-Zeile zählt den Tag aber mit; beides verträgt sich, weil „eingetragen“ nicht „Ziel“ heißt.

## 5. Nicht-Ziele
- Keine Punkte, Level, Ranglisten, Abzeichen-Sammlung oder Verlaufsseite (Nutzer: aktueller Stand reicht).
- Keine Push-Nachrichten, kein Konfetti, keine Snackbars (30d entfällt).
- Keine Persistenz von Erfolgen, keine neuen Datenfelder, keine Einstellungen oder Schalter.
- Keine Verluststrafen und kein Text „Serie verloren“.
- Kein Einfluss auf Statistik, Prognose, Zielmarke oder Mindestzufuhr.
- Kein Lob und keine Belohnung für SEHR_GROSSES_DEFIZIT und UNGÜLTIG.

## 6. Abgleich mit den Anforderungen
- **[T3]** OFFENE und UNGÜLTIGE Tage fehlen in Schnitt, Summe und Prognose: unverändert. Die Wochenplaketten lesen ⌀ und x aus `WeekAggregator`. „Eingetragen“ ist eine reine Anzeigeableitung (Serie, Pflege) und fließt in keine Statistik. Es gibt keinen ±0-Schalter; „±0“ in der Leiste ist nur die Darstellung der Bilanz 0.
- **[E5]** Die Mindestzufuhr bleibt fest. UNGÜLTIG (unter Mindestzufuhr) erhält nie Ziel- oder Lobtexte und keine Zielplakette; der Text fordert zum ausreichenden Essen auf. Bilanzen unter −500 sind neutral bis fürsorglich (grau, kein Lob), damit kein Anreiz zu extremen Defiziten entsteht. Die Serie belohnt das Eintragen, nicht die Menge.
- **[E6]** Die Schwelle `0,8 · Zieldefizit` nutzt das tagesgültige Zieldefizit (D-8) und bleibt wegen der 25er-Schritte ganzzahlig.
- **[U1]** Keine neue Eingabe, kein neuer Bildschirm, keine neue Route: eine Karte im Dashboard, eine Leiste in der vorhandenen Wochenliste, Tipps nutzen den vorhandenen Tagescheck.
- **[U2]** Keine Einstellungen oder Schalter für Gamification.
- **[U5]** Streaks (Serie), Datenpflege (Woche gepflegt), Tagesziel erreicht, Dreitage-Streak, leicht negative Wochen sind abgedeckt; extreme Defizite werden nicht belohnt, Ton dezent und ohne Druck.
- **[T1]** Der Tageswechsel um 03:00 gilt über `LogicalDate` (S9, S10). **[T4]** Nachträge reparieren die Serie (S12). **[T6]/[T7]** Teilwochen und die Mindestanzahl von 3 Tagen sind berücksichtigt (W4–W6, P4).

## 7. Umsetzung
Kein Modul `feature-gamification` (Abweichung von D-4 und Aufgabe 30, siehe D-100): Die Tagesleiste gehört in die `WeekCard` von `feature-dashboard`, Features dürfen sich nicht gegenseitig nutzen, und ein eigenes Modul brächte nur Gradle- und Slot-Verdrahtung.
- `core-domain`, Paket `domain/gamification`: `AchievementRules`, reine Funktionen über `List<DaySummary>`, `today`, `startDate` (30a).
- `feature-dashboard`, Paket `gamification`: Dranbleiben-Karte, Textauswahl (30b).
- `feature-dashboard`, Paket `weeks`: Tagesleiste und Wochenplaketten in `WeekCard`; `core-ui`: Farb-Tokens (30c).

Teilaufgaben: [30a](tasks/30a-domain-achievements.md), [30b](tasks/30b-streak-karte.md), [30c](tasks/30c-wochen-kalender.md).
