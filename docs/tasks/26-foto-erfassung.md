# 26 – Foto-Erfassung
## Klärung (2026-12-07, D-86)
Diese Punkte gehen dem Rest der Datei vor.
- Opus: Test nur auf dem Pixel 11 Pro, kein Emulator. Prüfschritt 8 ohne `adb`: Die Löschung von `cache/capture/` sichert ein automatischer Test ab; der Nutzer prüft nur den Galerie-Weg.
- Opus: Nach dem Speichern zurück zur Mahlzeiten-Liste des Kontext-Tags (wie manuelle Eingabe aus 12). Der Hinweis zur Übertragung nennt den Anbieter des aktiven Modells (`ActiveModelEstimator.activeProviderName()`, 25c): „Das Foto wird zur Schätzung an OpenRouter/Google Gemini übertragen.“ Bei NoKey und `Unavailable` führt der Fehlertext zu Einstellungen → KI (dort Modell wechseln); kein Modellwechsel im Foto-Screen (D-87). Prüfschritt 3 einmal mit OpenRouter- und einmal mit Gemini-Modell.
- Opus: Die Provider-Rangfolge Nano/OpenRouter (D-84) wird erst in der Klärung von B10 entschieden; hier gibt es nur OpenRouter.

## Ziel
Der Nutzer fotografiert eine Mahlzeit oder wählt ein Foto. Er bekommt einen editierbaren Vorschlag aus Bestandteilen mit BLS-Werten und einen Portionsregler in Gramm und speichert das Ergebnis als Eintrag ([I2], [I4], [I5], D-56 bis D-59). Das Foto wird nicht dauerhaft gespeichert.

## Umfang
### Enthalten
- Eingabeweg „Foto“ im Umschalter aus Aufgabe 12/13 aktivieren (feature-intake).
- Aufnahme mit `ActivityResultContracts.TakePicture` in eine Temp-Datei über FileProvider (`cache/capture/`, keine Kamera-Berechtigung, `CAMERA` nicht im Manifest). Alternativ „Aus Galerie“ mit `PickVisualMedia` (Bild-Uri, keine Kopie).
- `PhotoViewModel`: Zustände `Idle`, `Preview(uri)`, `Loading`, `Suggestion(composition: MealComposition)`, `Error(kind)`.
  Ablauf: Bild lesen → `CalorieEstimator.estimate` (Interface aus 25) → `ResolveComponents` (Use Case in core-domain: je Bestandteil `FoodCatalog.bestMatch`, Treffer setzt kcal/100 g und Quelle BLS, sonst Quelle KI; D-59) → `MealComposition.fromEstimate` (25b).
  Das ViewModel ist an einen verschachtelten Navigationsgraphen gebunden, damit 26a denselben Zustand nutzt.
- Hinweis [I5]/D-46: Bei externem Provider steht dauerhaft die Zeile „Das Foto wird zur Schätzung an OpenRouter übertragen.“ über dem Button „Kalorien schätzen“. Der Tipp auf den Button ist die Bestätigung. Bei On-device-Provider (Aufgabe 27) entfällt die Zeile.
- Ladezustand mit Fortschrittsanzeige und „Abbrechen“. Fehlertexte freundlich je `EstimateError` (z. B. RateLimited: „Das kostenlose Modell ist gerade ausgelastet. Versuche es später oder trage die Kalorien manuell ein.“; NoKey: Hinweis mit Link zu Einstellungen/KI), jeweils mit Button „Manuell eintragen“.
- Vorschlag: Namensfeld (editierbar), Gesamtgewicht und kcal groß, darunter eine kompakte Liste der Bestandteile (Name, Gramm, Herkunft „BLS“/„KI-Schätzung“).
  Portionsregler klein/mittel/groß mit Gramm und kcal je Stufe („klein · ca. 315 g · 495 kcal“), Zustand „angepasst“ nach D-57. Button „Bearbeiten“ führt zu Aufgabe 26a (bis dahin deaktiviert mit „folgt“).
  Das kcal-Feld lässt sich überschreiben. Dann gilt der eingegebene Wert, bis der Regler oder die Bearbeiten-Seite wieder rechnet.
  Fallback-Schätzung ohne Bestandteile (D-56): Regler skaliert die kcal, keine Bestandteilliste, „Bearbeiten“ gesperrt mit Satz.
- Einstellungen, Abschnitt „KI“ (feature-profile): „Portionsgrößen“ mit Stepper für klein (0,50–0,95) und groß (1,05–2,00) in 0,05er-Schritten, angezeigt als Prozent („75 %“), Werte aus `PortionFactors` (25b), gespeichert in `AppSettings` (Felder aus 06).
- Speichern: `IntakeEntry(source = PHOTO_AI, name, kcal, logicalDate = Kontext-Tag, timestamp = jetzt)`. Gültig nur bei 1–5000 kcal (D-41). Danach Temp-Datei löschen, auch bei Abbruch und Fehler (`finally`) und beim Start (`cache/capture/` leeren).
### Ausdrücklich nicht enthalten
- Bearbeiten-Seite (26a), Barcode (26b), Provider-Wahl und Nano (27), Key-Eingabe (25), dauerhafte Foto-Speicherung, Speichern der Bestandteile, Foto im Export.

## Betroffene Module und Dateien
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/meal/ResolveComponents.kt (+ Test)
- feature-intake/src/main/kotlin/de/apps/kilocoach/intake/photo/PhotoEntryScreen.kt, PhotoViewModel.kt, PhotoCapture.kt, TempPhotoStore.kt, PortionSelector.kt
- feature-intake/src/main/AndroidManifest.xml (FileProvider), feature-intake/src/main/res/xml/file_paths.xml, strings.xml, README.md
- feature-intake/src/main/kotlin/de/apps/kilocoach/intake/IntakeDependencies.kt (Estimator, FoodCatalog, Portionsfaktoren), IntakeGraph.kt
- feature-profile/src/main/kotlin/de/apps/kilocoach/profile/settings/AiSettingsSection.kt (Portionsgrößen), strings.xml
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt

## Abhängigkeiten
- 13: Umschalter. 25: `CalorieEstimator`, `MealEstimate`, Fehlerarten. 25a: `FoodCatalog`. 25b: `MealComposition`, `PortionFactors`. 12: Eintrag speichern. 06: AppSettings-Felder.
- READMEs: feature-intake, ai-estimation, core-domain, core-data (FoodCatalog), feature-profile.

## Akzeptanzkriterien
1. [ ] Manifest enthält keine `CAMERA`-Berechtigung, die Aufnahme funktioniert trotzdem.
2. [ ] Nach Speichern, Abbruch und Fehler existiert keine Datei mehr in `cache/capture/`.
3. [ ] Die Hinweiszeile zur Übertragung ist vor dem Senden sichtbar (externer Provider).
4. [ ] Jeder `EstimateError` hat einen eigenen deutschen Text und einen Weg zur manuellen Eingabe.
5. [ ] Jeder Bestandteil zeigt seine Herkunft. Bei BLS-Treffer gilt dessen kcal/100 g.
6. [ ] Der Regler rechnet nur über `MealComposition` (keine Formel im ViewModel) und zeigt Gramm und kcal je Stufe.
7. [ ] Geänderte Portionsgrößen in den Einstellungen wirken bei der nächsten Schätzung.
8. [ ] Der gespeicherte Eintrag hat source PHOTO_AI und den bearbeiteten Namen und kcal.
9. [ ] Eine Rotation während des Ladens bricht die Anfrage nicht ab (ViewModel).
10. [ ] `scripts/check.sh` grün.

## Testfälle
Automatisiert (Fake-Estimator, Fake-FoodCatalog):
- `ResolveComponents`: Bestandteile „Spaghetti, gekocht“ (KI 150), „Bolognese-Soße“ (KI 110), „Parmesan“ (KI 390); Katalog kennt nur „Spaghetti, gekocht“ mit 158 → Spaghetti 158 / BLS, die anderen KI.
- ViewModel: Estimate mit den vier Bestandteilen aus 25b (Σ 420 g) und ohne BLS-Treffer → `Suggestion`, kcal 667; Regler „klein“ (0,75) → 315 g, 495 kcal; kcal manuell 600 → Speichern erzeugt 600; danach Regler „groß“ → 525 g, Wert wieder berechnet.
- Fallback `{Pizza, 850}` → keine Bestandteile, „Bearbeiten“ gesperrt; klein → 638, groß → 1063.
- Portionsfaktor klein 0,60 aus den Einstellungen → Regler „klein“ ergibt 252 g.
- Failure(RateLimited) → `Error` mit passendem Textschlüssel; Failure(NoKey) → Hinweis auf Einstellungen.
- Abbrechen während `Loading` → Job abgebrochen, Temp-Datei gelöscht.
- `TempPhotoStore.clear()` löscht nur Dateien unterhalb von `cache/capture/`.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro; Emulator API 34 mit virtueller Kamera)
1. Eintrag hinzufügen → „Foto“ → Aufnehmen: Kamera öffnet ohne Berechtigungsdialog.
2. Foto sichtbar, Hinweis zur Übertragung steht über dem Button.
3. „Kalorien schätzen“ → Ladeanzeige → Vorschlag mit Name, Gesamtgewicht, kcal und Bestandteilliste. Mindestens ein Bestandteil trägt „BLS“.
4. Regler klein/groß → Gramm und kcal ändern sich; kcal von Hand ändern → Speichern → Eintrag erscheint in der Tagesliste.
5. Einstellungen → KI → Portionsgröße klein auf 60 % → neue Schätzung, „klein“ zeigt entsprechend weniger Gramm.
6. Flugmodus: Schätzen → freundliche Netzwerk-Meldung, „Manuell eintragen“ funktioniert.
7. Ohne Key (Einstellungen) → Hinweis auf Einstellungen.
8. Galerie-Weg mit vorhandenem Foto (Löschung von `cache/capture/` sichert ein automatischer Test ab, D-86).
9. Eine Kantinen- oder Restaurantmahlzeit schätzen und das Ergebnis mit deiner Erwartung vergleichen (Rückmeldung für Prompt-Anpassungen).

## Risiken
- Wird die Kamera-App wegen Speicherdruck beendet, muss die Temp-Uri im `rememberSaveable`- bzw. ViewModel-State überleben.
- Große Fotos verkleinert der Provider (25), hier werden nur Bytes gelesen.
- Ein falscher BLS-Treffer (roh statt gekocht) verfälscht die kcal stark. Die Herkunft muss deshalb sichtbar sein. Korrigiert wird in 26a.
- Der Abgleich mit 15 Bestandteilen braucht 15 Suchanfragen; sie müssen im Hintergrund laufen (Dispatcher IO, < 200 ms gesamt).

## Kontextbedarf
Mittel: READMEs feature-intake, ai-estimation, core-domain, core-data; [I2], [I4], [I5], D-46, D-56 bis D-59.

## Agent-Zuschnitt
- Sonnet: Screen, ViewModel, Capture, FileProvider, `ResolveComponents`, Einstellungsabschnitt, Tests.
- Haiku: Manifest/XML, strings, README.
- Opus-Review: keine CAMERA-Permission, Temp-Löschung in allen Pfaden, Hinweiszeile an der richtigen Stelle, feature-intake kennt nur Interfaces (kein OpenRouter, kein Room), keine kcal-Formel außerhalb core-domain, Rundung nach D-15.
