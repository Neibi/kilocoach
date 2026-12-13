# Roadmap

Jede Aufgabe ist klein und endet mit einem eigenen Commit. Ab Aufgabe 11 werden Aufgaben in Blöcken erledigt (D-74): ein Block pro Session, ein Nutzertest pro Block. Details stehen in `docs/tasks/NN-*.md`. „04“ als Abhängigkeit bedeutet 04a und 04b.
Status: ☐ offen · ◐ in Arbeit · ☑ erledigt (vom Nutzer geprüft)

## Blöcke (ab Aufgabe 11, D-74)

Ein Block wird in einer Session erledigt und am Ende gemeinsam vom Nutzer getestet. Die Klärung läuft vorab gesammelt für 2–3 Blöcke.

| Block | Aufgaben | Inhalt | Nutzertest | Klärung | Status |
|---|---|---|---|---|---|
| B1 | 12, 13 | Erfassen-Tab: Mahlzeiten manuell, Gerichteliste | Pixel | ☑ | ☑ |
| B2 | 14, 15 | Aktivitäten, Dashboard | Pixel | ☑ | ☑ |
| B3 | 16, 17 | Tagescheck und Abschluss, Getränke | Pixel | ☑ | ☑ |
| B4 | 11, 18 | Export/Import-UI und CSV, Abend-Push → **M1** | Pixel + API 31 (Dateiauswahl, Benachrichtigung, Berechtigung) | ☑ | ☑ |
| B5 | 19, 20 | Gewicht erfassen, Gewichtsdiagramm | Pixel | ☑ | ☑ |
| B6 | 21, 22, 23 | Wochenauswertung, Prognose (Domain und UI) → **M2** | Pixel (22 ohne eigenen Test) | ☑ | ☑ |
| B7 | 24, 28 | Geräte-Spikes: Gemini Nano, Health Connect (Wegwerf-Code, Ergebnis in DECISIONS) | Pixel | ☑ | ☑ |
| B8 | 25, 25c, 25a, 25b | KI-Abstraktion, OpenRouter und Gemini, Modellliste, BLS-Katalog, Mahlzeit-Domain | Keys und Modellliste in den Einstellungen | ☑ | ☑ |
| B9 | 26, 26a | Foto-Erfassung, Bestandteile bearbeiten | Pixel (Kamera) | ☑ | ☑ |
| B9b | 26c, 26d | Foto-Einträge nachträglich im Detail bearbeiten | Pixel | ☑ | ☑ |
| B10 | 26b, 27 | Barcode, Gemini-Nano-Provider → **M3** | Pixel | ☑ | ☑ |
| B11 | 29 | Health-Connect-Sync (Schritte) → **M4** | Pixel | ☑ | ☑ |
| B12 | 30a, 30b, 30c | Gamification: Regeln, Dranbleiben-Karte, Wochenkalender | Pixel (30a ohne eigenen Test) | ☑ | ☑ |
| B13 | 32, 33, 34 | Tagescheck und Getränke überarbeiten | Pixel (33 ohne eigenen Test) | ☑ | ☑ |
| B14 | 35, 36a, 36b | Bestandteil-Editor: Gesamtgewicht-Schloss, Gerichte mit Bestandteilen | Pixel (36a ohne eigenen Test) | ☑ | ☑ |
| B15 | 37, 38 | Getränke: kcal-Grenze 9000, 20 ml, BLS-Katalogsuche (N/P); Katalogsuche mit mehr Treffern | Pixel | ☑ | ☑ |
| B16 | 39, 40 | Heute-Seite: Wochenfächer + Tagesregenbogen, Streak-Grafik, Erfassen-Gruppe (D-107) | Pixel (hell + dunkel) | ☑ | ☑ |
| B17 | 41 | Getränke: Favoriten, „Getränk hinzufügen“, Knopfoptik (D-110) | Pixel | ☑ | ☑ |
| B19 | 42, 43, 44 | Einheitlicher Kopf + Tagescheck-Link, Tagessumme mit Nachschlag und Symbolen, Gerichte-Favoriten (D-113, Room v9) | Pixel | ☑ | ☑ |
| B20 | 45 | Aktivitäten nur MET, Hallensport entfällt, Erklärtext (D-113, Room v10) | Pixel | ☑ | ☑ |
| – | 31 | Planungsaufgabe, eigene Session (nach M3); 30 ist erledigt (D-100) | – | – | ☐ |

Begründung der Zuschnitte: B1, B3, B5 und B9 betreffen jeweils denselben Screen bzw. dasselbe Modul. B2 und B6 bündeln die Grundlage mit ihrer ersten Anzeige. In B4 und B7 liegen die Geräte- und Systemthemen, die auf demselben Gerät getestet werden. B8 ist fast nur Logik ohne Oberfläche.

## Phase A – Fundament (keine sichtbare App-Funktion)

| Nr | Aufgabe | Abhängig von | Status |
|---|---|---|---|
| 00 | Projekt-Setup: Module, build-logic, Sandbox-Build, `scripts/check.sh` | – | ☑ |
| 01 | Domain: Zeit (logischer Tag 03:00, Wochen, Teilwoche, DST) | 00 | ☑ |
| 02 | Domain: Energie (BMR, BMI, TDEE, Aktivität netto, Mindestzufuhr, Slider-Max, Zielgewicht-Spanne, 6-Monats-Schätzung) | 01 | ☑ |
| 03 | Domain: Gewichtstrend (EWMA, kg/Woche, Trendgewicht am Tag) | 01 | ☑ |
| 04a | Domain: Modelle, Repository-Interfaces, Tagesstatus, DaySummary, Einstellungshistorie | 02, 03 | ☑ |
| 04b | Domain: Woche und kumulierte Bilanz Soll/Ist | 04a | ☑ |
| 05 | Daten: Room-Schema, DAOs, Repositories | 04 | ☑ |
| 06 | Daten: DataStore-Einstellungen, SettingsPeriods, SecretStore (Keystore) | 04 | ☑ |
| 07 | Daten: JSON-Export/Import (Schema v1, Vorschau, Ersetzen/Zusammenführen, Sicherheits-Backup, Migration, Roundtrip-Test) | 05, 06 | ☑ |

## Phase B – MVP (Meilenstein M1 nach Aufgabe 17)

| Nr | Aufgabe | Abhängig von | Status |
|---|---|---|---|
| 08 | App-Shell: AppContainer, Navigation, core-ui-Theme und Bausteine, Startscreen-Logik | 05, 06 | ☑ |
| 09 | Profil und Onboarding (4 Felder, BMR/BMI-Anzeige, Profil bearbeiten) | 08 | ☑ |
| 10 | Zielmarke und Einstellungen (Defizit-Slider, 6-Monats-Schätzung, Zielgewicht, Basisfaktor) | 09 | ☑ |
| 11 | Export/Import-UI und CSV-Export | 07, 10 | ☑ |
| 12 | Mahlzeiten manuell erfassen, Tagesliste, korrigieren/löschen | 08 | ☑ |
| 13 | Gerichteliste (CRUD, zuletzt genutzt oben, Umschalter der Eingabewege) | 12 | ☑ |
| 14 | Aktivitäten (Typenliste, MET-Seeds, Rad km/Tempo, Hallensport, erfassen) | 08 | ☑ |
| 15 | Dashboard (heutige Bilanz, Hinweis offene Vortage, Schnellzugriffe) | 12, 14 | ☑ |
| 16 | Tagescheck und Tagesabschluss (inkl. vergangene Tage, Hinweis bei UNGÜLTIG) | 15 | ☑ |
| 17 | Getränke im Tagescheck und Getränketabelle | 16 | ☑ |

**M1 – MVP:** Profil, Ziel, Mahlzeiten, Gerichte, Aktivitäten, Getränke, Tagesabschluss, Backup. Ab hier täglich nutzbar.

## Phase C – Auswertung und Erinnerung

| Nr | Aufgabe | Abhängig von | Status |
|---|---|---|---|
| 18 | Abend-Push 22:00 (Alarm, Boot/Zeit-Receiver, Aktionen, Berechtigung) | 16 | ☑ |
| 19 | Gewicht erfassen, Liste, Trendzahl, kg/Woche, Dashboard-Hinweis ≥ 2 Tage | 08 | ☑ |
| 20 | Gewichtsdiagramm (Punkte und Trendlinie, Canvas in core-ui) | 19 | ☑ |
| 21 | Wochenauswertung und kumulierte Bilanz (UI) | 16 | ☑ |
| 22 | Domain: Prognose (Plan, Ist mit Band; Rest entfällt, D-73/D-83) | 04 | ☑ |
| 23 | Prognose-UI (Prognosekarte Plan und Ist; Rest entfällt, D-73/D-83) | 20, 22 | ☑ |

**M2 – Auswertung komplett.**

## Phase D – KI-Foto

| Nr | Aufgabe | Abhängig von | Status |
|---|---|---|---|
| 24 | **Spike** Gemini Nano Bild-Eingabe auf dem Pixel 11 Pro, Vergleich mit OpenRouter, Gesamtwert und Bestandteile (Wegwerf-Code, Ergebnis in DECISIONS) | 00 (kann parallel laufen) | ☐ |
| 25 | KI-Abstraktion und OpenRouter-Provider (Bestandteil-JSON, Key-Eingabe, Modellname, Fehler, Rate-Limit) | 06, 10 | ☑ |
| 25c | Gemini-API-Provider und Modellliste (zwei Keys, aktives Modell, Wechsel in den Einstellungen) | 25 | ☑ |
| 25a | Nährwertkatalog BLS 4.0 (Import-Skript, eigene Room-Datenbank, Suche, Abgleich, Quellenangabe) | 05, 10 | ☑ |
| 25b | Domain: Mahlzeit-Zusammensetzung (Portionsregler in Gramm, Sperr- und Verteilregeln D-58) | 25 | ☑ |
| 26 | Foto-Erfassung (Aufnahme/Galerie, BLS-Abgleich, Vorschlag mit Bestandteilen, Portionsregler in Gramm, Portionsgrößen in den Einstellungen, Hinweis Datenübertragung) | 13, 25, 25a, 25b | ☑ |
| 26a | Bearbeiten-Seite für Bestandteile (Gesamtgewicht, Sperren, Hinzufügen/Löschen, BLS-Suche, Reset) | 26 | ☑ |
| 26c | Foto-Einträge nachträglich bearbeiten (Bestandteile speichern, DB v3, Backup-Feld, Bearbeiten-Seite für gespeicherte Einträge) | 26a | ☑ |
| 26d | Foto-Einträge kennzeichnen, Vorschlag als Gericht übernehmen, Tagesliste nur bei „Manuell“, „Zur Gerichteliste“ auch im Bearbeiten-Dialog (D-93) | 26c | ☑ |
| 26b | Barcode-Erfassung (Code-Scanner, Open Food Facts, Grammeingabe, Quelle BARCODE) | 13, 25b | ☑ |
| 27 | Gemini-Nano-Provider als wählbares Modell (D-94) | 24, 26 | ☑ |

**M3 – Foto- und Barcode-Erfassung.**

## Phase E – Health Connect

| Nr | Aufgabe | Abhängig von | Status |
|---|---|---|---|
| 28 | **Spike** Health Connect: welche Sessions liefert das Gerät? (Debug-Screen) | 08 (kann parallel laufen) | ☐ |
| 29 | Health-Connect-Sync: Tagesschritte mit Sockel (D-96) | 14, 28 | ☑ |

**M4 – Automatische Aktivitäten** (Umfang hängt vom Ergebnis des Spikes 28 ab).

## Phase F – Nach dem MVP planen

| Nr | Aufgabe | Abhängig von | Status |
|---|---|---|---|
| 30 | Gamification – **Planungsaufgabe**, in Teilaufgaben 30a–30c zerlegt (D-100) | M2 | ☑ |
| 30a | Domain: Gamification-Regeln (`AchievementRules`: Serie, Plaketten, Tagesziel, Kategorien) | 04, 30 | ☑ |
| 30b | Dashboard-Karte „Dranbleiben“ (Serie, Gestern, Plaketten, Textvarianten; ersetzt 30d) | 30a | ☑ |
| 30c | Wochenkalender: Tagesleiste und Wochenplaketten in der Wochenauswertung | 21, 30a | ☑ |
| 31 | Widget/Schnellkachel prüfen und Feinschliff – **Planungsaufgabe** | M3 | ☐ |
| 32 | Tagescheck: Ring-Kopf (`BalanceRing`) und Abschnittssummen (D-101) | 16, 30c | ☑ |
| 33 | Getränke: Klickzähler je Menge (Domain, Room v6, Export; D-101) | 17 | ☑ |
| 34 | Getränke-Reiter, Barcode im Foto-Reiter, „Getränk ergänzen“, Dashboard-Schnellzugriff (D-101) | 32, 33 | ☑ |
| 35 | Bestandteil-Editor: Schloss am Gesamtgewicht (D-102, ändert D-58) | 26a, 26c | ☑ |
| 36a | Gerichte mit Bestandteilen: Domain, Room v7, Backup (D-104) | 35 | ☑ |
| 36b | Gerichte mit Bestandteilen: Gericht-Seite, „Ersetzen?“, Tageseintrag öffnen (D-104) | 36a | ☑ |
| 37 | Getränke: kcal-Grenze 9000, 20 ml, BLS-Katalogsuche N/P (D-106) | 17, 34 | ☑ |
| 38 | Katalogsuche bis 200 Treffer (D-106) | 25a | ☑ |
| 39 | Heute: Tagesregenbogen und Wochenfächer statt Restbudget (D-107) | 30c, 32 | ☑ |
| 40 | Heute: Streak-Grafik (Marken, Kette) und Erfassen-Gruppe (D-107) | 30b, 39 | ☑ |
| 41 | Getränke: Favoriten und „Getränk hinzufügen“ (D-110) | 34, 37 | ☑ |
| 42 | Einheitlicher Kopf: Titel, `DayNavigator`, Link zum Tagescheck (D-113) | 32, 41 | ☑ |
| 43 | Tagessumme: Nachschlag per +, Herkunftssymbole, Room v9 (D-113) | 36b | ☑ |
| 44 | Gerichte: Favoriten und „Gericht hinzufügen“ (D-113) | 43 | ☑ |
| 45 | Aktivitäten: nur MET, Hallensport entfällt, Erklärtext, Room v10 (D-113) | 44 | ☑ |

## Parallelisierbar

- Aufgabe 24 kann jederzeit nach 00 laufen, auch vor dem MVP.
- 02 und 03 sind unabhängig voneinander, ebenso 05 und 06.
- Nach 08 sind 12, 14 und 19 unabhängig voneinander.
- 25a ist unabhängig von 25 und 25b; 26b ist unabhängig von 26 und 26a.

Innerhalb eines Blocks laufen die Aufgaben trotzdem nacheinander (gemeinsame Dateien wie `AppContainer`, ein Build-Verzeichnis).

## Begründung der Änderungen gegenüber dem Vorschlag

- Domain (alt 01) ist in 01–04b geteilt und die Datenebene (alt 02) in 05–06. Jede alte Aufgabe wäre mindestens „mittel“ gewesen.
- Der Gewichtstrend (03) liegt im Domain-Block, weil TDEE und Aktivität das Trendgewicht brauchen.
- Die App-Shell (08) ist eigenständig, damit Features nicht jeweils Navigation und Theme anfassen.
- Der Export-Kern (07) kommt direkt nach der Datenebene, die UI dazu (11) erst, wenn ein Einstellungsscreen existiert.
- Der Abend-Push zieht direkt nach dem MVP nach vorn (D-32).
- Health Connect und Gemini Nano bekommen je einen Spike, weil beides gerätespezifisch und ungeklärt ist.
- 2026-12-04: Foto-Schätzung in Bestandteilen mit BLS-Werten (D-56 bis D-59) und Barcode (D-60) ergänzt, deshalb die neuen Aufgaben 25a, 25b, 26a und 26b.
