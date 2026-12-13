# Kilocoach – Arbeitsregeln für Claude

Private Android-App für die Kalorienbilanz: Kotlin, Compose, Material 3, minSdk 31, targetSdk 37, Package `de.apps.kilocoach`.
Anforderungen stehen in `docs/PROJECT.md` (Kennungen wie [E3]), die Architektur in `docs/ARCHITECTURE.md`, Entscheidungen in `docs/DECISIONS.md` (D-n), die Reihenfolge in `docs/ROADMAP.md`.

## Kontext sparsam laden
- Pro Session **ein Block** (siehe `docs/ROADMAP.md`, Abschnitt „Blöcke“). Zu Beginn nur lesen: diese Datei, die `docs/tasks/NN-*.md` des Blocks und die `README.md` der betroffenen Module.
- PROJECT, ARCHITECTURE und DECISIONS nur abschnittsweise lesen, wenn die Aufgabe auf eine Kennung verweist (grep nach `[E3]` bzw. `D-9`).
- Kein Durchsuchen des ganzen Repos. Fremde Module nur über ihre README nutzen.
- Diese Datei während einer Session nicht ändern (sie ist Teil des gecachten Prompts). Nötige Anpassungen kommen am Aufgabenende in den Commit.

## Ablauf (Modellaufteilung D-31, Blöcke D-74)
**Klärungssession (vorab, für die nächsten 2–3 Blöcke):** Opus liest deren Aufgabendateien und fragt den Nutzer gesammelt, aber nur nach Dingen, die er in der App merkt: sichtbares Verhalten, neue Screens oder Einstellungen, Daten, Kosten. Alles andere entscheidet Opus selbst, mit der einfachsten Lösung und möglichst wenig Code. Die Antworten kommen als Abschnitt „Klärung“ in die Aufgabendateien, neue Entscheidungen als D-n. Dann folgt ein Commit auf `master`.
Bei Android-APIs (Health Connect, Gemini Nano, Benachrichtigungen, Alarme, Berechtigungen) prüft Opus hier die aktuelle Doku.

**Block-Session (ohne Rückfragen, außer bei echten Blockern):**
1. **Opus:** Branch `block/Bn-name` anlegen. Die Aufgaben des Blocks laufen nacheinander in der ROADMAP-Reihenfolge.
2. **Sonnet, je Aufgabe ein frischer Agent:** Er bekommt den Pfad der Aufgabendatei, die relevanten READMEs, eine präzise Liste der Dateien und Interfaces und die Akzeptanzkriterien. Code und Tests schreibt er nur in den genannten Modulen. Am Ende führt er `scripts/check.sh` aus und behebt Fehler selbst.
3. **Opus, je Aufgabe:** `git diff --stat` ansehen, gezielte Diffs lesen und jedes Akzeptanzkriterium prüfen. Fehler gehen per SendMessage an denselben Agenten zurück. Danach Docs und READMEs aktualisieren, `check.sh` ausführen und den Commit `NN: <was>` machen.
4. **Opus, Blockende:** ROADMAP-Status ◐, dann ein kurzer Bericht: nur Abweichungen, eigene Entscheidungen und eine gemeinsame Prüfliste für den ganzen Block.
   Nach dem OK des Nutzers: Status ☑ und Merge nach `master`. Korrekturen aus dem Test landen auf demselben Branch.

## Architekturregeln
- `core-domain` ist reines Kotlin ohne Android-Import. Es enthält alle Formeln und Regeln und ist vollständig getestet.
- Features hängen nur von `core-domain` und `core-ui` ab, nie von anderen Features und nie von `core-data`. Verdrahtet wird in `:app` (`AppContainer`, manuelle DI, D-5).
- Zeit kommt immer über `Clock`/`ZoneProvider`. Ein Eintrag speichert seinen `logicalDate` explizit.
- Abgeleitete Werte (BMR, TDEE, Aktivitäts-kcal, Status UNGÜLTIG) werden nie gespeichert.
- Jede Formel und jede Konstante gibt es genau einmal, in `core-domain`, benannt und mit Verweis auf die PROJECT-Kennung im KDoc.
- Jedes Modul hat eine `README.md` (Zweck, öffentliche API, Abhängigkeiten, Tests). Bei API-Änderungen wird sie im selben Commit angepasst.
- Keine zusätzlichen Einstellungen, Schalter oder Bibliotheken ohne Anforderung bzw. Entscheidung in DECISIONS.
- UI-Texte stehen auf Deutsch in `strings.xml` des Moduls. Bezeichner im Code sind englisch, Doku ist deutsch.
- Der API-Key liegt nur im `SecretStore`, nie in Code, Logs, Git oder im Export.
- Datensparsamkeit [D5]/D-52: keine neuen Datenfelder, Berechtigungen, Netzwerkaufrufe oder Bibliotheken mit Telemetrie ohne Entscheidung.
- Jede Kotlin-Datei beginnt mit einem Kopfkommentar von 2–4 Sätzen auf Deutsch (D-53): was die Datei grob tut, woher die Eingaben kommen und wer die Ausgaben nutzt (Dateien bzw. Klassen nennen).

## Befehle (Sandbox, siehe D-2)
- Gesamtprüfung: `scripts/check.sh` (= `assembleDebug`, `testDebugUnitTest`, `:core-domain:test`, `lintDebug`)
- Nur Domain-Tests: `scripts/gradle.sh :core-domain:test`
- Einzelnes Modul: `scripts/gradle.sh :core-data:testDebugUnitTest`
- `scripts/gradle.sh` setzt SDK-Pfad, ein eigenes Build-Verzeichnis und den Cache der Sandbox. Nie `./gradlew` direkt in der Sandbox aufrufen, nie `local.properties` ändern.
- Gradle-Ausgaben nicht vollständig in den Kontext holen: `scripts/check.sh` gibt nur eine Zusammenfassung und die Fehler aus.
- Ein Emulator ist in der Sandbox nicht verfügbar (kein KVM). Gerätetests macht der Nutzer.

## Definition of Done
- [ ] `scripts/check.sh` grün: Build, alle Unit-Tests, Lint ohne neue Fehler (Baseline `lint-baseline.xml`)
- [ ] Jedes Akzeptanzkriterium einzeln geprüft (im Bericht nur Abweichungen nennen)
- [ ] Jede neue oder geänderte Kotlin-Datei hat einen aktuellen Kopfkommentar (D-53)
- [ ] Neue Logik getestet. Für `core-domain` sind Grenzfälle Pflicht: leere Tage, 03:00-Wechsel, Zeitumstellung, Gewichtsänderung, Rundung, Teilwochen, OFFEN/UNGÜLTIG
- [ ] Betroffene READMEs und Docs aktualisiert, neue Entscheidungen als D-n in DECISIONS
- [ ] Ein Commit je Aufgabe auf `block/Bn-name`, Nachricht `NN: <was>` plus kurzer Body
- [ ] Prüfliste für den Nutzer, nur bei sichtbaren Änderungen

## Nutzer als Tester
Was in der Sandbox nicht prüfbar ist (UI-Bedienung, Benachrichtigungen, Health Connect, Gemini Nano, Kamera, Android 12/14), kommt als **eine** nummerierte Prüfliste pro Block: „Schritt → erwartetes Ergebnis“, höchstens etwa 10 Schritte.
- Standardgerät ist das Pixel 11 Pro. Der Emulator mit API 31 kommt nur bei Berechtigungen, Benachrichtigungen, Alarmen oder Systemdialogen dazu.
- Aufgaben ohne sichtbare Änderung (reine Domain- oder Datenlogik) bekommen keinen Nutzertest. Die Absicherung übernehmen `check.sh` und die Kontrolle durch Opus.
Die Ergebnisse meldet der Nutzer zurück.
