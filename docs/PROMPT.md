# Der initiale Prompt

Mit diesem Prompt begann die Entwicklung von Kilocoach in Claude Code (Modell Opus 5.5). Punkt 4 ist gegenüber dem Original leicht angepasst: Damals wurde die Build-Umgebung (Android-SDK, JDK) über ein eigenes Dockerfile bereitgestellt. Der Agent kann das aber auch selbst einrichten.

Danach ging es in vielen Sessions weiter. Wie die Arbeit aufgeteilt wurde, steht in [CLAUDE.md](../CLAUDE.md), die Entscheidungen stehen in [DECISIONS.md](DECISIONS.md) und die Reihenfolge der Blöcke in [ROADMAP.md](ROADMAP.md).

---

> Wir wollen zusammen eine Android-App entwickeln. Die Details zur App hänge ich an. Lege für das Projekt Kilocoach einen Ordner im Arbeitsverzeichnis an. Ein paar Dinge sind mir bei der Entwicklung wichtig.
>
> 1. Tokenverbrauch: Plane Aufgaben so, dass Opus 5.5 vor allem plant, managed und kontrolliert. Die kleineren Modelle wie Sonnet und Haiku sollen Aufgaben übernehmen, für die sie gut geeignet sind, etwa die reine Programmierung.
> 2. Cache Nutzung: Ich will möglichst viel cached Tokens verwenden können, um die Kosten zu senken. Das heißt möglichst am Stück Aufgaben abschließen und bei neuen Anfragen zum Projekt nur relevante Teile in den Kontext laden. Denn das Projekt könnte recht groß werden.
> 3. Überlege dir, wie du einzelne Projektteile sinnvoll unterteilen kannst, auch für eine spätere Revision und Änderungen am Code. Lass uns mögliche Unklarheiten und eventuelle Problemstellungen immer zunächst besprechen, bevor du die Agenten zum Coden schickst.
> 4. Richte alles ein, damit du die Android-App Kilocoach bauen und testen kannst, ohne .env oder compose.yaml zu ändern. Ich bin der menschliche Tester. Sag mir, wie ich die Funktionen auf dem Smartphone testen soll, um zu validieren, dass sie sauber funktionieren.
>
> [Anhang: Planungsinhalt, siehe unten]

---

## Anhang: Planungsinhalt

Das ist der Originaltext des Anhangs. Viele Details wurden im Lauf der Entwicklung geändert, zum Beispiel der Tagesabschluss, Radfahren und Hallensport, die Health-Connect-Übernahme und die Mindestzufuhr. Den aktuellen Stand beschreiben [PROJECT.md](PROJECT.md) und [DECISIONS.md](DECISIONS.md), im Zweifel gilt der Code.

### Planungs-Prompt: Kalorien-App (Android)

Du bist Software-Architekt und Projektplaner für eine private Android-App (Kotlin, Jetpack Compose, Material 3). Die App wird nicht im Play Store veröffentlicht. Android Studio ist vorhanden.

**AUFGABE IN DIESER SESSION: NUR PLANUNG.** Schreibe noch keinen App-Code. Lege das Projekt planerisch an und definiere die Unterprojekte als einzeln abarbeitbare Aufgaben.

#### Vorgehen

1. Lies diese Anforderungen vollständig. Stelle mir vorab höchstens 5 gebündelte Rückfragen, nur zu Punkten, die du nicht sinnvoll selbst entscheiden kannst. Für alles andere triff Annahmen und halte sie in `docs/DECISIONS.md` fest.
2. Lege folgende Dateien an:
   - `CLAUDE.md` (kurz, max. ca. 80 Zeilen): Projektziel, Architekturregeln, Befehle für Build/Test/Lint, Definition of Done, Arbeitsregeln.
   - `docs/PROJECT.md`: Anforderungen, strukturiert und ohne Redundanz.
   - `docs/ARCHITECTURE.md`: Modulaufteilung, Datenmodell, Schnittstellen zwischen Modulen.
   - `docs/DECISIONS.md`: getroffene Entscheidungen mit Begründung, offene Fragen.
   - `docs/tasks/NN-name.md`: eine Datei pro Aufgabe (Format siehe unten).
   - `docs/ROADMAP.md`: Reihenfolge, Abhängigkeiten, Meilensteine (MVP zuerst).
3. Gib am Ende eine Zusammenfassung und nenne die erste Aufgabe, mit der ich starten soll.

#### Zielgeräte

- Primäres Gerät: Pixel 11 Pro. Die App wird dafür ausgelegt und dort getestet.
- Vorschlag minSdk 31 (Android 12). Mindestens Android 14 muss funktionieren. Prüfe, ob Android 12 mit vertretbarem Aufwand machbar ist, und begründe die Entscheidung in `DECISIONS.md`. targetSdk: aktuelle Version (selbst ermitteln).
- Funktionen, die auf älteren Geräten nicht verfügbar sind, werden zur Laufzeit per Capability-Check erkannt (nicht pauschal per Versionsnummer), deaktiviert und mit einem verständlichen Hinweis in der App erklärt. Betroffen sind voraussichtlich: Health Connect (ab Android 14 im System, davor nur mit installierter Health-Connect-App), Gemini Nano (geräteabhängig, Fallback OpenRouter), Benachrichtigungsberechtigung (ab Android 13).
- Dokumentiere pro Funktion, was auf welcher Android-Version gilt.

#### Format jeder Aufgabendatei

Ziel; Umfang (enthalten / ausdrücklich nicht enthalten); betroffene Module und Dateien; Abhängigkeiten; Akzeptanzkriterien (prüfbar); konkrete Testfälle; Risiken; geschätzter Kontextbedarf (klein/mittel; mittel oder größer unbedingt in kleinere Aufgaben teilen). Jede Aufgabe muss in einer einzigen Session mit begrenztem Kontext lösbar sein.

#### Architekturregeln

- Gradle-Multi-Modul, ein Modul pro Funktionsbereich. Mindestens: `core-domain` (reines Kotlin ohne Android-Abhängigkeit: alle Berechnungen und Regeln), `core-data` (Room, DataStore, Export/Import), `feature-profile`, `feature-intake` (Mahlzeiten und Getränke), `feature-activity`, `feature-dashboard` (Tagesbilanz, Tagescheck, Wochenauswertung), `feature-weight`, `ai-estimation` (austauschbare Schnittstelle), `integration-healthconnect`, `notifications`.
- Module sprechen nur über kleine, dokumentierte Interfaces. Jedes Modul bekommt eine kurze README mit Zweck und Schnittstelle, damit spätere Änderungen ohne Kenntnis des Gesamtprojekts möglich sind.
- Stack-Vorschlag, den du prüfen und begründet anpassen darfst: Kotlin, Compose, Room, DataStore, WorkManager bzw. AlarmManager (siehe Push), Navigation (single-activity), Health Connect Client, Coroutines/Flow. Lokale Daten, kein eigener Server.
- Der API-Key für externe KI wird in den App-Einstellungen eingegeben und verschlüsselt gespeichert. Niemals im Code, in Git oder im Export.

#### Qualitäts- und Prüfroutine (in CLAUDE.md verankern)

- Definition of Done pro Aufgabe: Build grün (`assembleDebug`), alle Unit-Tests grün, Lint ohne neue Fehler, Akzeptanzkriterien einzeln abgehakt, betroffene Docs aktualisiert, ein Git-Commit mit klarer Nachricht.
- `core-domain` wird mit ausführlichen Unit-Tests abgedeckt. Pflichtfälle: leere Tage, Tageswechsel um 03:00, Zeitumstellung, Gewichtsänderungen, Rundung, Teilwochen, ungültige und offene Tage.
- Export/Import bekommt einen Roundtrip-Test (Export, Import, identischer Datenbestand).
- Wenn möglich zusätzlich Prüfung auf Emulator-Images (Android 12 und 14). Dokumentiere, was ohne Emulator nicht prüfbar ist.
- Was du nicht prüfen kannst: Bitte den Nutzer um Prüfung erstellter Funktionalitäten. Beschreibe dazu wie er prüfen soll und was das zu erwartende Ergebnis ist.
- Pro Session nur eine Aufgabe. Vor Beginn lies nur `CLAUDE.md`, die Aufgabendatei und die READMEs der betroffenen Module, nicht das ganze Projekt.
- Bei Unsicherheit über Android-APIs (Health Connect, Gemini Nano, Benachrichtigungen, Alarme) zuerst die aktuelle Dokumentation prüfen statt aus dem Gedächtnis zu arbeiten.

#### Fachliche Anforderungen

##### Profil und Kennzahlen

- Profil: Größe, Geburtsjahr (kein genaues Datum nötig), Geschlecht, aktuelles Gewicht. Das sind die einzigen Angaben, die die App abfragt. Keine weiteren Detaildaten erheben, die nicht wirklich relevant sind.
- Grundumsatz nach Mifflin-St Jeor, plus BMI.
- **Gesamtumsatz = Grundumsatz × Basisfaktor + geloggte Aktivitäten.**
  - Der Basisfaktor deckt nur den Alltag ohne gezielte Bewegung ab. Standardwert 1,2 für alle. Das Geschlecht wirkt bereits über die Grundumsatzformel, einen eigenen Faktor je Geschlecht gibt es nicht. Der Faktor wird nicht im Onboarding abgefragt, sondern ist nur in den Einstellungen änderbar (1,2 / 1,3 / 1,4).
  - Der Basisfaktor enthält ausdrücklich keinen Sport.
  - Aktivitäten werden netto gerechnet: kcal = (MET − 1) × Körpergewicht (kg) × Dauer (h). Sonst würde die Ruhezeit doppelt zählen.
  - Als Körpergewicht dient der aktuelle Trendwert (siehe Gewicht), nicht der Rohwert.
  - Aus Health Connect werden nur klassifizierte Einheiten (Gehen, Laufen, Radfahren) übernommen, keine Gesamtschritte, keine Grundumsatz- oder Gesamtkalorienwerte.
- Zielmarke: Schieberegler für das tägliche Defizit gegenüber dem Gesamtumsatz, 100 bis 500 kcal in 25er-Schritten.
  - Die App zeigt daraus den rechnerisch erwartbaren Gewichtsverlust in 6 Monaten (Näherung 7.700 kcal ≈ 1 kg), deutlich als Schätzung gekennzeichnet.
  - Sicherheitsgrenze: Das Slider-Maximum ist dynamisch = min(500, durchschnittlicher Gesamtumsatz der letzten 14 Tage − Mindestzufuhr), abgerundet auf 25. Ohne Historie wird nur der Basisumsatz angesetzt. Wenn das Maximum unter 100 fällt, erscheint ein erklärender Hinweis.
  - Zielgewicht: nur im Bereich eines normalgewichtigen BMI einstellbar (18,5 bis 24,9).
- Mindestzufuhr pro Tag: Standard = Grundumsatz. Sie ist nicht abschaltbar.

##### Tag, Woche, Bilanz

- **Logischer Tag:** von 03:00 bis 03:00 des Folgetags (Gerätezeitzone, `java.time`, Zeitumstellung beachten). Einträge zwischen 00:00 und 03:00 gehören zum Vortag.
- **Tagesstatus:**
  - `OFFEN`: Standard, solange der Tag nicht abgeschlossen wurde.
  - `ABGESCHLOSSEN`: vom Nutzer abgeschlossen, zählt in der Statistik.
  - `UNGÜLTIG`: abgeschlossen, aber Zufuhr unter Mindestzufuhr. Zählt nicht in der Statistik, der Nutzer erhält einen sachlichen Hinweis.
- Offene und ungültige Tage fliegen konsequent aus Schnitt, Summe und Prognose. Es gibt bewusst keinen Schalter, der offene Tage als ±0 wertet.
- Jeder vergangene Tag lässt sich nachträglich bearbeiten und abschließen. Wird ein abgeschlossener Tag später ergänzt, bleibt er abgeschlossen und die Bilanz wird neu berechnet.
- **Tagescheck-Screen:** zeigt Tagesübersicht, die Getränkeerfassung des Tages und den Button "Tag abschließen".
- **Wochen:** Kalenderwochen (Montag bis Sonntag, Wochenende = Montag 03:00).
  - Rollierender Start: Beginnt der Nutzer mittwochs, ist die erste Woche eine Teilwoche ab Starttag.
  - Wochenauswertung erst ab mindestens 3 abgeschlossenen Tagen, sonst Hinweis "zu wenig Daten".
  - Anzeige: durchschnittliche Tagesbilanz, kumulierte Bilanz (Summe) der Woche, Anzahl erfasster Tage ("4 von 7").
- **Kumulierte Bilanz** zusätzlich seit Start: Soll (Zieldefizit × Anzahl abgeschlossener Tage) gegen Ist (tatsächliche Summe) mit Differenz. Durchschnitt und kumulierte Bilanz werden immer parallel angezeigt.
- Beispiel zur Kontrolle: Mo −150, Di −120, Mi +30 ergibt Schnitt −80 kcal/Tag und Summe −240 kcal.

##### Kalorieneinnahme

- Erfasst werden Hauptmahlzeiten, Snacks und kalorienhaltige Getränke.
- Drei bequem umschaltbare Eingabewege: Foto, Auswahlliste, manuell (z. B. "Quesadilla, 700 kcal").
- Gerichteliste mit festen kcal-Werten, jederzeit ergänz- und editierbar. Zuletzt genutzte Gerichte stehen oben.
- Foto: KI schätzt die kcal. Das Ergebnis ist immer ein editierbarer Vorschlag, mit schnellem Portionsregler (klein/mittel/groß).
- KI-Anbindung über ein Interface mit austauschbaren Providern:
  1. Gemini Nano on-device. Zuerst als kleiner Prototyp (Spike-Aufgabe) auf dem Pixel 11 Pro prüfen, ob Bildeingabe funktioniert, und das Ergebnis in `DECISIONS.md` dokumentieren.
  2. OpenRouter mit einem kostenlosen Vision-Modell als Fallback. Modellname konfigurierbar. Fehler und Rate-Limits freundlich abfangen. Hinweis in der App, dass bei externen Anbietern Fotos übertragen werden.
- Einträge sind nachträglich korrigierbar.
- Getränke werden in einem Schritt im Tagescheck erfasst: Cola, Saft, Bier, Sonstiges mit Mengen in Litern (z. B. 0,2 / 1,5). kcal pro Liter je Getränk in einer editierbaren Tabelle.
- **Abend-Push** fest um 22:00 Uhr (nicht vom Tagesende abhängig).
  - Aktionsbuttons direkt in der Benachrichtigung: "Tag abschließen" (schließt direkt ab, öffnet die App stattdessen, wenn der Tag ungültig würde) und "Ergänzen" (öffnet den Tagescheck-Screen). Tippen auf die Benachrichtigung öffnet ebenfalls den Tagescheck-Screen.
  - Exakte Minute ist unwichtig (±10 Minuten genügen). Wähle die einfachste zuverlässige Lösung und berücksichtige Benachrichtigungsberechtigung (ab Android 13), Akku-Optimierung und Neustart des Geräts.
  - Offene Vortage werden im Dashboard als dezenter Hinweis angezeigt, es gibt keine zweite Push.

##### Aktivitäten

- Editierbare Liste fester Aktivitäten. Kalorien über (MET − 1) × Gewicht × Dauer, MET-Werte aus dem Compendium of Physical Activities (Quelle dokumentieren).
- Radfahren: Standard 12 km. Dauer ergibt sich aus einer einstellbaren Durchschnittsgeschwindigkeit. Der Wert ist tagesweise anpassbar.
- Hallensport: kcal pro Stunde festlegbar. Beim Auswählen ist die Dauer editierbar, die kcal werden daraus berechnet.
- Mehrere Aktivitäten pro Tag möglich.
- Health Connect: Spazieren, Joggen, Radfahren möglichst unterscheiden und automatisch übernehmen. Doppelzählung mit manuellen Einträgen vermeiden, Quelle pro Eintrag kennzeichnen. Manuell ergänzt werden nur Aktivitäten, die das Handy nicht erfasst hat. Zuordnung zum logischen Tag über die 03:00-Regel.

##### Gewicht, Trend, Prognose

- Etwa 3 Messungen pro Woche (Erinnerung).
- **Trendlinie:** exponentiell gewichteter gleitender Mittelwert mit zeitabhängigem Glättungsfaktor (funktioniert bei unregelmäßigen Abständen). Im Diagramm: Rohmessungen als Punkte, Trend als ruhige Linie. Als Hauptzahl dient das Trendgewicht. Zusätzlich Veränderung in kg pro Woche.
  - Formel: Der erste Trendwert ist die erste Messung (T₀ = w₀). Für jede weitere Messung wᵢ mit Abstand Δ Tagen zur vorherigen: α = 1 − (1 − αₜ)^Δ und Tᵢ = Tᵢ₋₁ + α · (wᵢ − Tᵢ₋₁). Tageskonstante αₜ = 0,1 als benannte Konstante in `core-domain`. Mehrere Messungen am selben Tag werden vorher gemittelt (sonst wäre Δ = 0).
  - Veränderung pro Woche = (Trend heute − Trend vor 14 Tagen) / 2.
  - Pflicht-Unit-Tests: Einzelmessung, gleichbleibendes Gewicht, Sprung, unregelmäßige Abstände, Δ = 0.
- **Prognose in zwei Ebenen**, beide als Schätzung gekennzeichnet:
  1. Planprognose aus dem eingestellten Zieldefizit.
  2. Ist-Prognose aus der durchschnittlichen Bilanz der abgeschlossenen Tage der letzten 28 Tage, inklusive voraussichtlichem Datum für das Zielgewicht mit Bandbreite.
- **Vergleich mit dem echten Verlauf:** Im Diagramm zusätzlich "erwartet laut Bilanz" gegen gemessenen Trend. Weicht beides über mindestens 21 Tage um mehr als einen konfigurierbaren Schwellenwert ab (Vorschlag 1 kg), erscheint ein neutraler Hinweis auf mögliche Ursachen (untererfasste Einträge, Basisfaktor). Optional ein Kalibrierungsvorschlag für den Basisfaktor. Er wird nur angezeigt, wenn mindestens 4 Wochen Daten mit mindestens 70 % erfassten Tagen vorliegen, und wird nie automatisch übernommen.

##### Daten, Export, Import

- Lokale Speicherung (Room).
- **Export:** vollständiges JSON-Backup mit Schema-Version (Profil, Einträge, Gerichte, Aktivitäten, Getränketabelle, Gewichte, Tagesstatus, Einstellungen, ohne API-Key). Zusätzlich CSV-Export für Auswertungen (Tage, Mahlzeiten, Gewichte).
- **Import:** JSON-Import mit Validierung und Vorschau (was wird importiert), Modus "Ersetzen" oder "Zusammenführen" inklusive definierter Konfliktregel, automatisches Sicherheits-Backup vor dem Import. Ältere Schema-Versionen werden migriert.
- Export/Import früh in der Roadmap (nach der Datenebene).

##### Gamification (letzte Phase, erst nach MVP planen)

- Belohnung für Streaks, regelmäßige Datenpflege, Erreichen des Tagesziels, Dreitage-Streak, und auch für Wochen, die leicht unter dem Gesamtumsatz liegen. Keine Belohnung für extreme Defizite. Dezent, ohne Druck.

##### Bedienung

- Wenige Eingaben, wenig Bildschirmzeit, flache Navigation, geringe Detailtiefe bei Eingaben.
- Code schlank halten: keine zusätzlichen Einstellungen oder Schalter, die nicht ausdrücklich verlangt sind.
- Zur Prüfung für die Roadmap: Homescreen-Widget bzw. Schnellkachel (Kamera direkt, letztes Gericht erneut eintragen).

#### Vorgeschlagene Aufgabenreihenfolge (anpassen und begründen)

00 Projekt-Setup und Qualitätspipeline; 01 Domain-Kern mit Tests (Berechnungen, Tageslogik, Wochenlogik); 02 Datenebene; 03 Export/Import; 04 Profil und Zielmarke; 05 Manuelle Mahlzeiten, Gerichteliste, Korrektur; 06 Aktivitäten; 07 Dashboard, Tagescheck, Tagesabschluss; 08 Getränke im Tagescheck; 09 Gewicht, Trend und Verlauf; 10 Wochenauswertung und Prognose; 11 Abend-Push; 12 KI-Abstraktion plus OpenRouter-Foto; 13 Spike und Anbindung Gemini Nano (der Spike kann früh und parallel laufen); 14 Health Connect; 15 Gamification; 16 Widget und Feinschliff.

Ziel: Nach Aufgabe 08 ist eine nutzbare MVP-Version vorhanden.
