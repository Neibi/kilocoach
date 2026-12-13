# 27 – Gemini-Nano-Provider und Provider-Auswahl
## Klärung (2026-12-08, D-94)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Nano bleibt, aber nur als weiteres wählbares Modell in der Radio-Liste unter Einstellungen → KI. Es gibt keine automatische Provider-Wahl: `ProviderSelector`, `SelectingEstimator` und die Kombinationstabelle entfallen. Das aktive Modell gilt wie bei OpenRouter/Gemini (D-87), ohne automatischen Wechsel bei Fehlern.
- Opus: Nano ist ein fester Listeneintrag ohne „Löschen“, kein Wiederherstellen nötig. `AiProvider.NANO` kommt dazu; der Eintrag steht immer in der Liste (nicht in `DEFAULT_AI_MODELS` speicherbar/löschbar, `withRemoved` lehnt ihn ab). Ohne Unterstützung auf dem Gerät ist er ausgegraut mit „Auf diesem Gerät nicht verfügbar“. Muss das Modell erst geladen werden, steht dort „Wird geladen …“, und der Download startet bei der Auswahl. Es gibt keinen Key. Die Hinweiszeile zur Übertragung im Foto-Screen entfällt bei Nano.
- Opus: Schritt 1 des Blocks ist das Kotlin-Upgrade auf 2.4 (mit KSP, Compose-Compiler, Serialization-Plugin, ggf. AGP), als eigener Commit mit vollem `check.sh`. minSdk bleibt 31. Dazu kommt das Update auf die Spike-Option `-Xskip-metadata-version-check`, die danach entfällt.
- Opus: Vor dem Umsetzen die aktuelle Doku von ML Kit GenAI Prompt API (Version, Capability/Download-API) prüfen.

## Ergebnis Spike 24 (D-84)
Bild-Eingabe geht, die Bestandteil-Form ist zuverlässig (6/6 JSON), die Aufgabe bleibt. Vorher Kotlin 2.4 (genai-prompt beta5). kcal/100 g der KI nur ohne BLS-Treffer. Ob Nano bei vorhandenem Key Vorrang hat, wird nach dem Cloud-Test in B8/B9 mit dem Nutzer neu entschieden.

## Ziel
Ein `GeminiNanoEstimator` liefert kcal-Schätzungen on-device, und die App wählt den Provider automatisch per Capability ([I5]). Der aktive Provider ist in der Foto-Erfassung erkennbar.

## Umfang
**Bedingung (Entscheidung vor Beginn, Opus mit Nutzer):** Das Ergebnis des Spikes 24 (D-n zu Q-1) entscheidet.
- Bild-Eingabe unterstützt und Qualität brauchbar → Aufgabe wie unten.
- Nur Text unterstützt → Nano wäre für Foto nutzlos. Dann entfällt diese Aufgabe, der Provider-Teil bleibt reiner OpenRouter-Betrieb. Eine Text-Schätzung ("Beschreibe das Gericht") ist nicht in PROJECT und würde eine neue Anforderung brauchen.
- Bild nicht oder unbrauchbar → Aufgabe streichen, ROADMAP und Q-1 aktualisieren.
### Enthalten
- `GeminiNanoEstimator` (ai-estimation) nach den Erkenntnissen des Spikes (Bibliotheksversion, Prompt, JSON-Format); `capability()` bildet `checkStatus()` ab: AVAILABLE, DOWNLOADABLE (auch DOWNLOADING), UNAVAILABLE. Nutzt denselben `EstimateJsonParser` und `MealPrompt` wie 25. Liefert Nano laut Spike die Bestandteil-Form nicht zuverlässig, nutzt der Provider den einfachen Prompt `{name, kcal}`. Dann gilt der Fallback nach D-56: Der Regler skaliert die kcal, und die Bearbeiten-Seite ist gesperrt. Fehler wie dort: `Unavailable`, `InvalidResponse`.
- `ProviderSelector.select(nano: EstimatorCapability, openRouter: EstimatorCapability): ProviderChoice` (rein, testbar):
  - Nano AVAILABLE → NANO (auch wenn Key vorhanden, keine Übertragung).
  - Nano DOWNLOADABLE und OpenRouter AVAILABLE → OPENROUTER, zusätzlich `startNanoDownload = true`.
  - Nano DOWNLOADABLE und OpenRouter nicht verfügbar → NONE mit Hinweis "Modell wird geladen" (Download starten).
  - Nano UNAVAILABLE und OpenRouter AVAILABLE → OPENROUTER; beides nicht → NONE.
- `SelectingEstimator : CalorieEstimator` wählt pro Aufruf und delegiert; `:app` stellt ihn in `IntakeDependencies` bereit.
- Anzeige in der Foto-Erfassung: kleine Zeile "Schätzung: auf dem Gerät (Gemini Nano)" bzw. "über OpenRouter (<Modell>)"; Hinweis zur Übertragung nur bei OpenRouter (Aufgabe 26). Bei NONE ein Satz mit Grund (z. B. "Kein KI-Key hinterlegt und Gemini Nano auf diesem Gerät nicht verfügbar"), nach Plattformmatrix in ARCHITECTURE.
- Einstellungsabschnitt KI: Zeile mit Nano-Status und Button "Modell laden" bei DOWNLOADABLE.
### Ausdrücklich nicht enthalten
- Neue Eingabewege, Prompt-Tuning über den Spike hinaus, Cloud-Fallback bei Nano-Fehlern (der Nutzer wählt "erneut" oder manuell).

## Betroffene Module und Dateien
- ai-estimation/src/main/kotlin/de/apps/kilocoach/aiestimation/GeminiNanoEstimator.kt, ProviderSelector.kt, SelectingEstimator.kt (+ Tests), ai-estimation/build.gradle.kts, README.md
- feature-intake/src/main/kotlin/de/apps/kilocoach/intake/photo/PhotoEntryScreen.kt (Providerzeile), strings.xml
- feature-profile/src/main/kotlin/de/apps/kilocoach/profile/settings/AiSettingsSection.kt (Statuszeile)
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt

## Abhängigkeiten
- 24 (Ergebnis), 26 (Foto-UI), 25 (Interface, Parser, OpenRouter). READMEs: ai-estimation, feature-intake.

## Akzeptanzkriterien
1. [ ] Vor Beginn ist die Bedingung aus Spike 24 dokumentiert und mit dem Nutzer bestätigt.
2. [ ] `ProviderSelector` besteht alle Kombinationen (Tabelle unten).
3. [ ] Auf Geräten ohne Nano (Emulator) läuft die Foto-Erfassung unverändert über OpenRouter.
4. [ ] Aktiver Provider steht in der Foto-Erfassung; die Übertragungszeile erscheint nur bei OpenRouter.
5. [ ] DOWNLOADABLE löst den Download genau einmal pro Appstart aus und blockiert die UI nicht.
6. [ ] `scripts/check.sh` grün.

## Testfälle
Automatisiert (`ProviderSelector`):
- (AVAILABLE, AVAILABLE) → NANO; (AVAILABLE, NOT_CONFIGURED) → NANO; (DOWNLOADABLE, AVAILABLE) → OPENROUTER + Download; (DOWNLOADABLE, NOT_CONFIGURED) → NONE + Download; (UNAVAILABLE, AVAILABLE) → OPENROUTER; (UNAVAILABLE, NOT_CONFIGURED) → NONE.
- `SelectingEstimator` mit Fakes: Nano AVAILABLE → nur der Nano-Fake wird aufgerufen; OpenRouter-Fake 0 Aufrufe.
- `GeminiNanoEstimator` mit Fake-Client: Bestandteil-JSON → Success mit Bestandteilen; `{"name":"Pasta","kcal":720}` → Success mit `fallbackKcal` 720; Text ohne JSON → `InvalidResponse`.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro; Emulator API 34 als Kontrolle ohne Nano)
1. Einstellungen → KI: Nano-Status wird angezeigt; bei DOWNLOADABLE "Modell laden" → Fortschritt, danach AVAILABLE.
2. Foto-Erfassung mit Nano AVAILABLE, Flugmodus an → Schätzung klappt, Zeile "auf dem Gerät", keine Übertragungszeile.
3. Mit 5 bekannten Mahlzeiten schätzen; Werte mit Spike-Ergebnissen vergleichen.
4. Emulator ohne Nano und mit Key → Zeile "über OpenRouter", Übertragungszeile sichtbar. Ohne Key → Hinweis statt Button.

## Risiken
- Nano-Verfügbarkeit ist geräte- und regionsabhängig; die Auswahl muss zur Laufzeit erfolgen und darf nie zum Absturz führen.
- Spike-Erkenntnisse können sich mit Bibliotheksupdates ändern (Version festhalten).

## Kontextbedarf
Klein bis mittel: Ergebnis von 24, READMEs ai-estimation und feature-intake, Plattformmatrix.

## Agent-Zuschnitt
- Sonnet: Estimator, Selector, Anzeige, Tests.
- Haiku: strings, README, Gradle-Läufe.
- Opus-Review: Bedingung geprüft (nicht gegen das Spike-Ergebnis implementiert), kein Foto an OpenRouter bei Nano AVAILABLE, Fehlerpfade ohne Exception, Download nicht doppelt.
