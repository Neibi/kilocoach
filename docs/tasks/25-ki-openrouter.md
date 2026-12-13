# 25 – KI-Abstraktion und OpenRouter-Provider
## Klärung (2026-12-07, D-86)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Standardmodell ist ein **kostenloses** Vision-Modell (`:free`), wie geplant. Kandidat Stand 2026-12-07: `google/gemma-4-31b-it:free` (weitere: `google/gemma-4-26b-a4b-it:free`, `nvidia/nemotron-3.5-super-vl:free`). Beim Umsetzen mit `curl -s https://openrouter.ai/api/v1/models` (Filter: Suffix `:free`, `architecture.input_modalities` enthält `image`) erneut prüfen und Wahl in D-86 nachtragen. Kein Datenschutz-Filter im Request.
- Nutzer: Hat ein OpenRouter-Konto mit Key; Prüfschritte ohne Kontoanlage.
- Opus: Gerät für den Test nur Pixel 11 Pro (kein Emulator). Request-Body: `{"model", "messages":[{"role":"user","content":[{"type":"text","text":…},{"type":"image_url","image_url":{"url":"data:image/jpeg;base64,…"}}]}]}`, Antwort `choices[0].message.content` (String). Keine weiteren Parameter außer `temperature = 0.2` (wie Spike 24).
- D-87: Das Modellfeld mit „Zurücksetzen“ entfällt; Modellliste, Gemini und Auswahl kommen in **25c**. In 25 bekommt `OpenRouterEstimator` die Modell-ID als Konstruktorparameter (nicht aus `AppSettings`), Key unter `openrouter_api_key`. Der Einstellungsabschnitt hat nur den Block „OpenRouter-Key“. Akzeptanzkriterium 5 und Prüfschritt 3 gelten nur für den Key; der Test von 25 wandert in den von 25c.

## Ziel
Das Interface `CalorieEstimator` und ein OpenRouter-Provider schätzen aus einem Foto die Bestandteile mit Gramm und kcal/100 g (D-56), mit freundlicher Fehlerbehandlung ([I5]). Key und Modellname werden im Einstellungsscreen gepflegt. Das Standardmodell wird beim Umsetzen festgelegt (Q-3).

## Umfang
### Enthalten
- `CalorieEstimator` (ai-estimation, laut Modultabelle; siehe Risiken): `capability(): EstimatorCapability`, `estimate(image: ByteArray): EstimateResult`. `EstimatorCapability { AVAILABLE, DOWNLOADABLE, NOT_CONFIGURED, UNAVAILABLE }`. `EstimateResult = Success(MealEstimate) | Failure(EstimateError)`. `MealEstimate(name, components: List<EstimatedComponent>, fallbackKcal: Int?)` und `EstimatedComponent(name, grams: Int, kcalPer100g: Double)` liegen in core-domain (`domain/meal/`), weil Aufgabe 25b darauf rechnet. Genau eins von beidem ist gefüllt: Bestandteile oder `fallbackKcal`.
- `Nutrition.kcalFor(grams, kcalPer100g): Double` = g · kcal/100 g / 100 einmal in core-domain; `MealEstimate.totalKcal(): Int` summiert und rundet erst am Ende (D-15). `EstimateError { NoKey, Network, RateLimited, InvalidResponse, Unavailable }`.
- `OpenRouterEstimator` (OkHttp, kotlinx.serialization): POST `https://openrouter.ai/api/v1/chat/completions`, Header `Authorization: Bearer <Key>` (Key aus `SecretStore`, nie loggen), Body mit `model` (aus `AppSettings.aiModelName`) und `messages` (Text aus `MealPrompt` plus `image_url` als `data:image/jpeg;base64,…`).
- `MealPrompt` (ai-estimation, einmal, von Nano in 27 mitbenutzt): Bestandteile erkennen, Gramm je Bestandteil und kcal/100 g schätzen; versteckte Fette und Soßen (Öl, Butter, Dressing) als eigene Bestandteile; einfache deutsche Bezeichnungen wie in einer Nährwerttabelle mit Zubereitungszustand („Spaghetti, gekocht“, nicht „Pasta“); höchstens 15 Bestandteile; nur JSON `{"name": string, "components": [{"name": string, "grams": integer, "kcalPer100g": number}]}`. Ausgangspunkt ist der Prompt aus Spike 24.
- Fehlerzuordnung: kein Key → `NoKey` ohne Netzaufruf; 401/403 → `NoKey` (Text "Key ungültig"); 429 → `RateLimited`; IOException/Timeout → `Network`; 404/5xx → `Unavailable`; 200 mit unbrauchbarem Inhalt → `InvalidResponse`. Timeouts: 30 s. Keine automatischen Wiederholungen.
- `EstimateJsonParser.parse(text): MealEstimate?`: findet das erste JSON-Objekt im Text (auch in ```json-Zäunen oder mit Vor-/Nachtext) und verlangt einen nicht leeren Namen. Zahlen dürfen Zahl oder Zahl-String sein ("250", "250 g", "150 kcal").
  - Bestandteil-Form: je Bestandteil Name nicht leer (≤ 60 Zeichen), 1 ≤ grams ≤ 2000 (auf Int gerundet), 0 ≤ kcalPer100g ≤ 900. Ungültige Bestandteile werden verworfen, höchstens 15 werden übernommen. Danach gilt Σ Gramm ≤ 3000 und 1 ≤ `totalKcal` ≤ 5000, sonst `null`.
  - Einfache Form `{name, kcal}` (Fallback, D-56): kcal auf Int gerundet, 1 ≤ kcal ≤ 5000 → `fallbackKcal`, keine Bestandteile.
  - Bleibt kein gültiger Bestandteil und gibt es kein `kcal`, ist das Ergebnis `null`.
- Bildverkleinerung `ImagePreparer.prepare(bytes): ByteArray` (ai-estimation, Android-Bitmap, EXIF-Rotation beachten): längste Kante max. 1024 px, JPEG-Qualität 80. Pure Hilfsfunktion `scaledSize(w, h, max = 1024)` separat testbar.
- Standardmodell: Konstante `DEFAULT_AI_MODEL` einmal in core-domain; zum Umsetzungszeitpunkt anhand der aktuellen OpenRouter-Modellliste ein kostenloses Vision-Modell (Eingabe Bild, Suffix `:free`) wählen, Wahl samt Datum als D-n in DECISIONS (Q-3 schließen). Modellliste vorher per Web prüfen.
- Einstellungen, Abschnitt "KI" (feature-profile): Key-Feld maskiert mit Anzeigen-Toggle, "Speichern" schreibt in `SecretStore`, "Key löschen", Statuszeile "Key hinterlegt" ohne Anzeige des Werts, Modellname-Feld (Standard vorbelegt, "Zurücksetzen"). Kein Key im Export (D-14, [D1]).
### Ausdrücklich nicht enthalten
- Foto-Aufnahme und Vorschlag-UI (26), Gemini Nano (24/27), Streaming, mehrere Provider gleichzeitig.

## Betroffene Module und Dateien
- ai-estimation/src/main/kotlin/de/apps/kilocoach/aiestimation/CalorieEstimator.kt, EstimateModels.kt, OpenRouterEstimator.kt, OpenRouterDtos.kt, EstimateJsonParser.kt, ImagePreparer.kt
- ai-estimation/src/test/kotlin/…/OpenRouterEstimatorTest.kt (MockWebServer), EstimateJsonParserTest.kt, ImagePreparerTest.kt; ai-estimation/README.md
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/settings/AiDefaults.kt
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/meal/MealEstimate.kt, Nutrition.kt (+ Tests)
- ai-estimation/src/main/kotlin/de/apps/kilocoach/aiestimation/MealPrompt.kt
- feature-profile/src/main/kotlin/de/apps/kilocoach/profile/settings/AiSettingsSection.kt, AiSettingsViewModel.kt, strings.xml, README.md
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt (Estimator bereitstellen)

## Abhängigkeiten
- 06: `SecretStore`, `SettingsRepository.aiModelName`. 10: Einstellungsscreen. READMEs: core-domain, ai-estimation, feature-profile.

## Akzeptanzkriterien
1. [ ] Alle Fehlerfälle werden auf genau eine `EstimateError` abgebildet (Tests unten), nie auf eine Exception nach außen.
2. [ ] Der Request enthält Modellname aus den Einstellungen und das Bild als Base64-`image_url`.
3. [ ] Der Key erscheint in keinem Log, keiner Fehlermeldung und keinem Export; OkHttp-Logging ist aus.
4. [ ] Parser verarbeitet alle Fälle unten; Bild-Skalierung hält die Kante ≤ 1024.
5. [ ] Modell- und Key-Eingabe im Einstellungsscreen funktionieren, Feld ist maskiert, Löschen entfernt den Key.
6. [ ] Standardmodell festgelegt, Auswahlgrund und Datum in DECISIONS, Q-3 geschlossen.
7. [ ] `scripts/check.sh` grün.

## Testfälle
Automatisiert (MockWebServer):
- 200 mit `choices[0].message.content` = Bestandteil-JSON aus dem Parser-Fall unten → `Success` mit 3 Bestandteilen; Request-Header `Authorization: Bearer test-key`, Body enthält `"model":"vendor/model:free"` und `data:image/jpeg;base64,`.
- 429 → `RateLimited`. 401 → `NoKey`. 503 → `Unavailable`. Verbindungsabbruch → `Network`. Leerer Key → `NoKey`, `server.requestCount == 0`.
- 200 mit Text "kein JSON" → `InvalidResponse`; 200 mit `{"name":"X","kcal":-5}` → `InvalidResponse`.
Parser:
- `{"name":"Spaghetti Bolognese","components":[{"name":"Spaghetti, gekocht","grams":250,"kcalPer100g":150},{"name":"Bolognese-Soße","grams":150,"kcalPer100g":110},{"name":"Parmesan","grams":10,"kcalPer100g":390}]}` → 3 Bestandteile, Σ 410 g, `totalKcal` 375 + 165 + 39 = 579.
- `"grams":"250 g"`, `"kcalPer100g":"150 kcal"` → 250 / 150,0. Ein Bestandteil mit `grams` 0 → verworfen, die übrigen bleiben. 16 gültige Bestandteile → die ersten 15.
- Σ Gramm 3200 → null; `totalKcal` 6000 → null; alle Bestandteile ungültig und kein `kcal` → null.
- Fallback: "Hier: ```json\n{\"name\":\"Salat\",\"kcal\":\"320 kcal\"}\n```" → ("Salat", fallbackKcal 320); `{"name":"Brot","kcal":249.6}` → 250; zwei Objekte → erstes; `{"kcal":300}` → null; `{"name":"Sehr groß","kcal":6000}` → null.
`scaledSize`: 4000×3000 → 1024×768; 3000×4000 → 768×1024; 800×600 → 800×600; 1025×1025 → 1024×1024.
Einstellungs-ViewModel: Key "sk-abc" speichern → `SecretStore.put` einmal; UI-State enthält den Key nicht im Klartext nach dem Speichern.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro; Emulator API 31)
1. Einstellungen → KI: Key eingeben (OpenRouter-Konto nötig), speichern → "Key hinterlegt", Feld maskiert.
2. App neu starten → Status bleibt; Key nicht sichtbar. Export JSON öffnen: kein Key enthalten.
3. Modellname ändern, "Zurücksetzen" → Standardmodell erscheint.
4. Test erst in Aufgabe 26 mit echtem Foto (Ende-zu-Ende).

## Risiken
- Kostenlose Modelle ändern sich und sind stark rate-limitiert; das Modell ist deshalb konfigurierbar.
- `CalorieEstimator` steht in ARCHITECTURE.md unter "core-domain-Schnittstellen", laut Modultabelle aber in ai-estimation. Hier gilt die Modultabelle (feature-intake darf nur das Interface sehen).
- Fotos verlassen das Gerät; Hinweis steht in 26.

## Kontextbedarf
Mittel: README ai-estimation, core-domain, feature-profile; [I4], [I5], D-14, D-56, Q-3, Ergebnis von Spike 24 (Prompt); aktuelle OpenRouter-Doku/Modellliste (Web).

## Agent-Zuschnitt
- Sonnet: Interface, Provider, Parser, Preparer, Einstellungsabschnitt, Tests.
- Haiku: DTOs nach Doku, strings, README.
- Opus-Review: Key-Leckage (Logs, Exceptions, UI-State), Fehlerabbildung vollständig, kein Netzaufruf ohne Key, Modellwahl begründet, DEFAULT nur einmal.
