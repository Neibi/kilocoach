# 25c – Gemini-API-Provider und Modellliste
## Klärung (2026-12-07, D-87)
Nutzerwunsch nach der Klärung von B8/B9. Wechsel nur in den Einstellungen, neue Modelle per eingetippter ID, kein automatischer Wechsel, keine Modellliste aus dem Netz.

## Ziel
Neben OpenRouter gibt es die Gemini API (Google AI Studio, Free Tier) als zweiten Anbieter mit eigenem Key. Der Nutzer pflegt in Einstellungen → KI eine Liste von Modellen (Anbieter + Modell-ID) und wählt genau eins als aktiv. Die Foto-Schätzung (26) nutzt immer das aktive Modell.

## Umfang
### Enthalten
- core-domain `domain/settings/`: `AiProvider { OPENROUTER, GEMINI }`, `AiModelConfig(provider, modelId)`, Startliste `DEFAULT_AI_MODELS` = [OpenRouter-Standard aus D-86, Gemini-Standard], aktiv ist der erste Eintrag. `DEFAULT_AI_MODEL` aus 25 geht in dieser Liste auf (Konstanten nur hier, einmal).
  Gemini-Standard: Kandidat am 2026-12-07 `gemini-3.8-flash` (Free Tier, Bildeingabe). Beim Umsetzen in der Gemini-Doku (aistudio.google.com/docs/models, …/pricing) prüfen, Wahl in D-87 nachtragen.
- core-data: `AiModelRepository` (Interface in core-domain) mit `observe(): Flow<AiModelsState(models, active)>`, `add(config)`, `remove(config)`, `setActive(config)`. Gespeichert im Einstellungs-DataStore als JSON-String (`ai_models`, `ai_active_model`); ohne Werte gilt die Startliste. Doppelte Einträge werden ignoriert. Der letzte Eintrag lässt sich nicht löschen; wird der aktive gelöscht, wird der erste aktiv.
  `AppSettings.aiModelName` entfällt. Export: Modellliste wird **nicht** exportiert; das Feld `aiModelName` wird nicht mehr geschrieben, alte Dateien mit dem Feld importieren weiter (ignoreUnknownKeys), Schema-Version bleibt 1. README-Tabelle anpassen.
- SecretStore: zwei Schlüssel `openrouter_api_key`, `gemini_api_key` (Namen als Konstanten an einer Stelle). Kein Key im Export, Log, UI-State.
- ai-estimation:
  - `GeminiEstimator : CalorieEstimator` (OkHttp, kotlinx.serialization, 30 s, keine Wiederholung): POST `https://generativelanguage.googleapis.com/v1beta/models/{modelId}:generateContent`, Header `x-goog-api-key: <Key>`, Body `{"contents":[{"parts":[{"text": MealPrompt},{"inline_data":{"mime_type":"image/jpeg","data":"<base64>"}}]}],"generationConfig":{"temperature":0.2,"responseMimeType":"application/json"}}`. Antworttext = `candidates[0].content.parts[*].text` zusammengefügt, dann `EstimateJsonParser` (25).
  - Fehler: kein Key → `NoKey` ohne Netzaufruf; 400 mit `API_KEY_INVALID` oder 401/403 → `NoKey`; 429 → `RateLimited`; 404/5xx → `Unavailable`; IOException → `Network`; fehlende Kandidaten oder `finishReason` ≠ `STOP` ohne Text → `InvalidResponse`.
  - `ActiveModelEstimator : CalorieEstimator`: liest beim Aufruf das aktive Modell und den passenden Key und delegiert an `OpenRouterEstimator(modelId)` bzw. `GeminiEstimator(modelId)`. `capability()` = NOT_CONFIGURED ohne Key des aktiven Anbieters. Zusätzlich `activeProviderName(): String` („OpenRouter“/„Google Gemini“) für den Hinweis in 26.
- Einstellungen, Abschnitt „KI“ (feature-profile), ersetzt das Modellfeld aus 25:
  - Zwei Key-Blöcke „OpenRouter-Key“ und „Gemini-Key“, je wie in 25 (maskiert, Anzeigen, Speichern, Löschen, Status „Key hinterlegt“).
  - Liste „Modelle“: je Zeile Anbieter und Modell-ID, Radio-Button für aktiv, Löschen (nicht beim letzten). „Modell hinzufügen“: Dialog mit Anbieter-Auswahl (2 Optionen) und Feld „Modell-ID“ (getrimmt, nicht leer), Hilfetext „ID von openrouter.ai/models bzw. aus Google AI Studio kopieren, z. B. qwen/…:free“.
  - Hinweiszeile: „Kostenlose Modelle sind begrenzt und können deine Fotos zur Verbesserung ihrer Dienste nutzen.“
### Ausdrücklich nicht enthalten
- Modellliste aus dem Netz laden, automatischer Wechsel bei Fehlern, Wechsel im Foto-Screen, Prüfen der Modell-ID beim Hinzufügen, Gemini Nano (27), Streaming.

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/settings/AiModels.kt (AiProvider, AiModelConfig, Startliste, AiModelRepository), AiDefaults.kt aus 25 aufgehen lassen (+ Test)
- core-data: Einstellungs-DataStore-Implementierung von `AiModelRepository`, SettingsRepository/AppSettings ohne `aiModelName`, Backup-DTO/Mapper, README
- ai-estimation/src/main/kotlin/de/apps/kilocoach/aiestimation/GeminiEstimator.kt, GeminiDtos.kt, ActiveModelEstimator.kt, README (+ `GeminiEstimatorTest` mit MockWebServer, `ActiveModelEstimatorTest`)
- feature-profile/…/settings/AiSettingsSection.kt, AiSettingsViewModel.kt, AiModelDialog.kt, strings.xml, README
- app/…/AppContainer.kt (`ActiveModelEstimator` als `CalorieEstimator`)

## Abhängigkeiten
- 25 (Interface, OpenRouter, Parser, Prompt, Key-UI). 06 (DataStore, SecretStore). READMEs: core-domain, core-data, ai-estimation, feature-profile.

## Akzeptanzkriterien
1. [ ] Gemini-Fehler werden wie bei OpenRouter auf genau eine `EstimateError` abgebildet, nie eine Exception nach außen.
2. [ ] Request enthält Modell-ID in der URL, Key nur im Header (nie in der URL), Bild als `inline_data`.
3. [ ] `ActiveModelEstimator` nutzt Anbieter, Modell und Key des aktiven Eintrags; Wechsel wirkt beim nächsten Aufruf ohne Neustart.
4. [ ] Modellliste: Hinzufügen, Löschen, Aktiv-Wahl funktionieren und überleben einen Neustart; letzter Eintrag nicht löschbar.
5. [ ] Keine Keys, keine Modellliste und kein `aiModelName` im neuen Export; alte Exporte mit `aiModelName` importieren fehlerfrei.
6. [ ] Standardmodelle beider Anbieter festgelegt, Datum und Grund in D-86/D-87.
7. [ ] `scripts/check.sh` grün.

## Testfälle
- Gemini (MockWebServer): 200 mit `candidates[0].content.parts[0].text` = Bestandteil-JSON aus 25 → `Success`, 3 Bestandteile; Header `x-goog-api-key: test-key`, Pfad `/v1beta/models/gemini-x:generateContent`, Body enthält `inline_data`. 429 → `RateLimited`; 400 `API_KEY_INVALID` → `NoKey`; 503 → `Unavailable`; Abbruch → `Network`; leerer Key → `NoKey`, 0 Requests; 200 ohne Kandidaten → `InvalidResponse`.
- `ActiveModelEstimator`: aktiv OpenRouter → OpenRouter-Fake aufgerufen; nach `setActive(Gemini)` → Gemini-Fake; Gemini aktiv ohne Gemini-Key → `capability()` NOT_CONFIGURED.
- Repository: leer → Startliste, erster aktiv; Doppelt hinzufügen → ein Eintrag; aktiven löschen → erster aktiv; letzten löschen → abgelehnt.
- Backup: Export ohne `aiModelName`; Import einer Datei mit `"aiModelName":"modell-x"` → kein Fehler.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro)
1. Einstellungen → KI: zwei Key-Blöcke und Liste mit zwei Modellen (OpenRouter aktiv).
2. OpenRouter-Key und Gemini-Key (aistudio.google.com → API-Key) speichern → beide „Key hinterlegt“.
3. „Modell hinzufügen“ → OpenRouter, eine kostenlose Qwen-ID mit Bildeingabe von openrouter.ai/models → erscheint in der Liste; aktiv setzen.
4. App neu starten → Liste und aktives Modell unverändert, Keys nicht sichtbar.
5. Ein Modell löschen; beim letzten Modell ist Löschen nicht möglich.
6. Ende-zu-Ende mit beiden Anbietern erst in 26.

## Risiken
- Free-Tier-Modelle und -Limits ändern sich häufig; deshalb frei eintippbare IDs. Eine falsche ID zeigt sich erst beim Schätzen (`Unavailable`, Text in 26 nennt „Modell nicht gefunden oder nicht erreichbar“).
- Gemini Free Tier nutzt Eingaben zur Produktverbesserung (wie OpenRouter `:free`); Hinweiszeile in den Einstellungen.

## Kontextbedarf
Mittel: READMEs core-domain, core-data, ai-estimation, feature-profile; D-14, D-86, D-87; Aufgabe 25.

## Agent-Zuschnitt
- Sonnet: Domain-Typen, Repository, Gemini-Provider, ActiveModelEstimator, Einstellungs-UI, Tests.
- Opus-Review: Key nie in URL/Log/UI-State, Export ohne Keys und Liste, Fehlerabbildung, Wechsel ohne Neustart.
