# 24 – Spike: Gemini Nano mit Bild-Eingabe

## Klärung (2026-12-07, D-83)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Der Spike ist nur ein Test (Wegwerfcode, nie in master). **Nur Gemini Nano, 5 Fotos, ein Prompt** (Bestandteil-Form D-56). OpenRouter-Vergleich und einfacher `{name, kcal}`-Prompt entfallen; Cloud testet der Nutzer später in B8/B9.
- Doku-Stand (geprüft 2026-12-07, developers.google.com/ml-kit/genai/prompt/android/get-started): `com.google.mlkit:genai-prompt:1.0.0-beta5` (Beta, keine SLA), minSdk 26, läuft über die AICore-App, nicht bei entsperrtem Bootloader. Kotlin: `Generation.getClient()`, `checkStatus()` → `FeatureStatus.AVAILABLE/DOWNLOADABLE/DOWNLOADING/UNAVAILABLE`, `download()` als Flow (`DownloadStarted/DownloadProgress/DownloadCompleted/DownloadFailed`), optional `warmup()`. Bild: `generateContentRequest(ImagePart(bitmap), TextPart(prompt))`, bis 10 Bilder. Kontext etwa 4000 Token (`getTokenLimit()`), AICore hat eine Quote pro App. Structured Output (KSP) gibt es, wird im Spike nicht genutzt.
- Opus: Code auf Branch `block/B7-spikes` als Debug-Activity in `:app` (`app/src/debug`) mit eigenem Launcher-Symbol „KC Spike Nano“, damit kein adb nötig ist. Photo Picker (ohne Berechtigung), Bild auf längste Seite 1024 px verkleinern, `temperature = 0.2`. Anzeige je Foto: Status, Zeit bis erste Antwort und gesamt, Rohtext, JSON parsebar ja/nein, Bestandteile mit Gramm, Summe kcal; Knopf „Ergebnis kopieren“ (eine Textzeile in die Zwischenablage), damit der Nutzer die Werte einfügen kann.
- Prompt (wird in Aufgabe 25 als `MealPrompt` übernommen, falls er sich bewährt):

```
Du siehst ein Foto einer Mahlzeit oder eines Getränks. Bestimme die Mahlzeit und zerlege sie in ihre Bestandteile. Schätze für jeden Bestandteil das Gewicht in Gramm und den Brennwert in kcal pro 100 g.
Regeln:
- Verwende einfache deutsche Bezeichnungen wie in einer Nährwerttabelle, mit Zubereitungszustand, z. B. "Spaghetti, gekocht" oder "Hähnchenbrust, gebraten".
- Führe versteckte Fette und Soßen als eigene Bestandteile auf, wenn sie wahrscheinlich enthalten sind, z. B. Öl, Butter, Dressing, Mayonnaise.
- Schätze die Menge anhand von Teller, Besteck, Glas oder Verpackung im Bild.
- Bei Getränken ist das Gewicht die Menge in ml (1 ml = 1 g).
- Ist keine Mahlzeit zu erkennen, gib "components" als leere Liste zurück.
Antworte ausschließlich mit JSON, ohne Erklärung und ohne Markdown, genau in dieser Form:
{"name": "Spaghetti Bolognese", "components": [{"name": "Spaghetti, gekocht", "grams": 250, "kcalPer100g": 150}]}
```
- Prüfung durch Nutzer: 5 Fotos (Vorschlag: Fertiggericht mit Packungsangabe, Teller mit Beilagen, Müsli/Brot, Getränk, ein Foto bei schlechtem Licht), je Referenz-kcal (Packung oder Waage) notieren; einmal im Flugmodus.

## Ziel
Klären, ob Gemini Nano auf dem Pixel 11 Pro Bild plus Text über die ML Kit GenAI Prompt API verarbeitet und wie brauchbar die kcal-Schätzung ist (Q-1). Verglichen werden die einfache Form `{name, kcal}` und die Bestandteil-Form nach D-56, jeweils gegen ein OpenRouter-Vision-Modell auf denselben Fotos. Das Ergebnis steht in DECISIONS, der Spike-Code bleibt Wegwerfcode.

## Umfang
### Enthalten
- Eigener Branch `spike/24-nano` mit Modul `:spike-nano` (Wegwerf-App oder Debug-Activity). Nicht nach master mergen; nur die Ergebnisdoku (D-n in DECISIONS, Q-1 geschlossen, kurze Notiz in der Aufgabe 27) wird übernommen.
- Abhängigkeit `com.google.mlkit:genai-prompt` (aktuelle Version in der Doku/Maven prüfen, Version im Ergebnis festhalten; Beta-Status beachten).
- Ablauf: `checkStatus()` anzeigen (AVAILABLE / DOWNLOADABLE / DOWNLOADING / UNAVAILABLE), Download anstoßen und Fortschritt anzeigen, dann Bild (Photo Picker) plus Prompt in zwei Varianten: (a) "Schätze die Kalorien dieser Mahlzeit. Antworte nur als JSON {\"name\": string, \"kcal\": integer}"; (b) der Bestandteil-Prompt aus D-56 (Text wird im Spike entworfen und in Aufgabe 25 als `MealPrompt` übernommen).
- Dieselben Fotos und beide Prompts zusätzlich per einfachem HTTP-Aufruf an OpenRouter (ein kostenloses Vision-Modell, Key vom Nutzer, nur im Spike-Build). So sind Nano und Cloud direkt vergleichbar.
- Messen je Foto, Provider und Prompt: Zeit bis zur ersten Antwort und Gesamtdauer, Antworttext roh, JSON parsebar ja/nein, kcal-Wert, bei (b) zusätzlich Bestandteile und Gramm, Abweichung zur Referenz (Packungsangabe oder Küchenwaage, möglichst abgewogen).
- 5–10 Testfotos (Quesadilla, Pizza-Stück, Salat, Müsli, Getränk, Teller mit mehreren Beilagen, schlechtes Licht, Unschärfe).
### Ausdrücklich nicht enthalten
- Produktiver Code, Anbindung an `CalorieEstimator` (Aufgabe 27), UI-Politur.

## Betroffene Module und Dateien
- spike-nano/ (Branch `spike/24-nano`, nicht in master): `SpikeActivity.kt`, `build.gradle.kts`
- docs/DECISIONS.md (nur Ergebnis: neue D-n, Q-1 geschlossen), docs/tasks/27-ki-gemini-nano.md (Hinweis auf Ergebnis)

## Abhängigkeiten
- 00 (Projektgerüst). Vor dem Coden aktuelle Doku zu ML Kit GenAI Prompt API lesen (Bild-Eingabe, unterstützte Geräte, Quoten, Bildgrößen).

## Akzeptanzkriterien
1. [ ] Doku-Recherche zusammengefasst (Version, Voraussetzungen, bekannte Grenzen).
2. [ ] `checkStatus()`-Ergebnis des Pixel 11 Pro dokumentiert (inkl. Download-Größe/-Dauer, falls nötig).
3. [ ] Mindestens 5 Fotos mit Messwerten in einer Tabelle im Ergebnis.
4. [ ] Aussage zu: Bild-Eingabe ja/nein, JSON-Zuverlässigkeit (x von n parsebar) je Prompt-Form, Dauer, Streuung der kcal gegen Referenz, jeweils Nano und OpenRouter nebeneinander.
5. [ ] Empfehlung in DECISIONS: Nano für Bild nutzen (mit Bestandteil- oder einfachem Prompt) / nur als Zweitprovider / streichen. Q-1 als beantwortet markiert.
6. [ ] Kein Spike-Code in master.

## Testfälle
Keine automatisierten Tests (Wegwerfcode). Erwartete Ergebnisform, Beispiel: Foto 3 (Quesadilla, Referenz 700) → Nano "Quesadilla", 650 kcal, 4,2 s, JSON ok → Abweichung −7 %.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro)
1. Spike-Build installieren, App öffnen → Status wird angezeigt; bei DOWNLOADABLE Download starten und abwarten.
2. Fünf bis zehn Fotos nacheinander auswählen → Rohantwort, Dauer, geparstes JSON werden angezeigt.
3. Pro Foto eigene Referenzschätzung notieren und mitteilen.
4. Gerät einmal in Flugmodus testen → Nano funktioniert ohne Netz (erwartet ja).

## Risiken
- Bild-Eingabe kann in der Prompt API fehlen oder geräteabhängig sein; negatives Ergebnis ist ein gültiges Ergebnis.
- Die Prompt API ist ggf. Beta; Versionen ändern sich, daher Version im Ergebnis nennen.

## Kontextbedarf
Klein: nur Doku (Web), Q-1 und D-56; kein Kontakt zum App-Code nötig.

## Agent-Zuschnitt
- Sonnet: Wegwerf-App nach Doku-Beispiel.
- Haiku: Messtabelle formatieren.
- Opus-Review: Doku vorab gelesen, Ergebnisbewertung ehrlich (Streuung nennen), Branch nicht gemergt, DECISIONS-Eintrag korrekt formuliert.
