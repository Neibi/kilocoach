# 26b – Barcode-Erfassung
## Klärung (2026-12-08, D-94)
Diese Punkte gehen dem Rest der Datei vor.
- Nutzer: Die Produktkarte bekommt „Zur Gerichteliste“ wie Foto-Vorschlag und Bearbeiten-Dialog (D-91, D-93). Übernommen werden Name und die kcal der eingegebenen Gramm, über `SaveDish`. Das ersetzt „Produkte als Gericht speichern“ unter „Nicht enthalten“.
- Opus: Vor dem Umsetzen die aktuelle Doku zu `play-services-code-scanner` (Version, keine CAMERA-Berechtigung) und zur Open-Food-Facts-API v2 (User-Agent-Regeln) prüfen. Test nur auf dem Pixel 11 Pro.

## Ziel
Der Nutzer scannt den Barcode eines verpackten Produkts. Die App holt Name und kcal/100 g von Open Food Facts, der Nutzer gibt die Menge in Gramm an, und die App speichert den Eintrag ([I2], [I8], D-60).

## Umfang
### Enthalten
- Neues Modul `integration-openfoodfacts` (Android-Lib, OkHttp, kotlinx.serialization; build-logic-Plugin wie die anderen Integrationen).
  `OpenFoodFactsLookup : ProductLookup` (Interface in core-domain): GET `https://world.openfoodfacts.org/api/v2/product/{code}?fields=product_name,product_name_de,nutriments,serving_quantity,product_quantity`.
  - kcal/100 g aus `energy-kcal_100g`, sonst `energy_100g` (kJ) / 4,184.
  - Name: `product_name_de`, sonst `product_name`.
  - Ergebnis `ProductResult`: `Found(Product(name, kcalPer100g, servingGrams?, packageGrams?))`, `NoKcal(name)`, `NotFound`, `Network`, `Unavailable`. Timeout 15 s, keine Wiederholung, kein Key.
  - User-Agent `Kilocoach-Android/<versionName>` ohne persönliche Kontaktdaten (siehe Risiken). Barcode nur aus Ziffern (8–14 Stellen), sonst kein Aufruf.
- Scanner: `GmsBarcodeScanning` aus `com.google.android.gms:play-services-code-scanner` (aktuelle Version und Datenschutzhinweise der Doku prüfen). Formate EAN-13, EAN-8, UPC-A, UPC-E.
  Nach dem Merge der Manifeste wird geprüft, dass keine `CAMERA`-Berechtigung hinzugekommen ist.
- feature-intake: Eingabeweg „Barcode“ im Umschalter aktivieren. Über dem Button „Scannen“ steht dauerhaft „Die Barcode-Nummer wird an Open Food Facts gesendet.“ (wie D-46).
  Ablauf: Scannen → Laden → Produktkarte mit Name (editierbar), kcal/100 g (editierbar), Gramm (vorbelegt: Portion, sonst Packung, sonst 100) und berechneten kcal (`Nutrition.kcalFor`, gerundet).
  Speichern als `IntakeEntry(source = BARCODE, name, kcal)`.
- Fehler: Scanner nicht verfügbar → Hinweis und „Manuell eintragen“; Scan abgebrochen → zurück ohne Meldung; `NotFound` → „Produkt nicht gefunden“ und „Manuell eintragen“; `NoKcal` → Name übernommen, kcal/100 g leer und Pflichtfeld; `Network`/`Unavailable` → freundlicher Text.
- Einstellungen → Quellen: „Produktdaten: Open Food Facts, Lizenz ODbL“.
### Ausdrücklich nicht enthalten
- Offline-Cache, Produkte als Gericht speichern, Barcode als Bestandteil einer Foto-Mahlzeit, andere Nährwerte, Produkte bei Open Food Facts anlegen.

## Betroffene Module und Dateien
- settings.gradle.kts, integration-openfoodfacts/ (build.gradle.kts, `OpenFoodFactsLookup.kt`, `OffDtos.kt`, Tests mit MockWebServer, README.md)
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/food/ProductLookup.kt, ProductResult.kt
- feature-intake/src/main/kotlin/de/apps/kilocoach/intake/barcode/BarcodeEntryScreen.kt, BarcodeViewModel.kt, BarcodeScanner.kt; IntakeDependencies.kt, IntakeGraph.kt, strings.xml, README.md
- feature-profile/…/settings/SourcesSection.kt (Zeile ergänzen)
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt
- docs/ARCHITECTURE.md (Modul ist schon eingetragen; Prüfung)

## Abhängigkeiten
- 13 (Umschalter), 25b (`Nutrition.kcalFor`), 25a (`SourcesSection`, falls schon vorhanden, sonst hier anlegen). READMEs: feature-intake, core-domain.

## Akzeptanzkriterien
1. [ ] Das Merged Manifest enthält keine `CAMERA`-Berechtigung.
2. [ ] Netzwerkaufruf nur nach erfolgreichem Scan und nur mit gültiger Barcode-Nummer; keine anderen Daten im Request.
3. [ ] Jeder `ProductResult`-Fall hat einen Text und einen Weg zur manuellen Eingabe.
4. [ ] kcal werden über `Nutrition.kcalFor` berechnet, keine eigene Formel.
5. [ ] Der Eintrag hat source BARCODE und erscheint in der Tagesliste.
6. [ ] Quellenangabe Open Food Facts sichtbar.
7. [ ] `scripts/check.sh` grün.

## Testfälle
Automatisiert (MockWebServer, Fake-Scanner):
- Antwort mit `product_name_de` „Haselnusscreme“, `energy-kcal_100g` 539, `serving_quantity` 15 → `Found`; Vorbelegung 15 g → kcal 80,85 → 81.
- Nur `energy_100g` 2252 (kJ) → 538,2 kcal/100 g.
- `status` 0 bzw. 404 → `NotFound`. Ohne Energieangaben → `NoKcal("…")`. Timeout → `Network`. 503 → `Unavailable`.
- Ohne Portion, mit `product_quantity` 400 → Vorbelegung 400 g; ohne beides → 100 g.
- Barcode „12AB“ → kein Request.
- ViewModel: Gramm 30 bei 539 → 162 (161,7); Speichern → `IntakeEntry(source = BARCODE)`.

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro)
1. Eintrag hinzufügen → „Barcode“ → Hinweiszeile sichtbar → „Scannen“: Scanner öffnet ohne Berechtigungsdialog.
2. Ein verpacktes Produkt scannen → Name und kcal/100 g erscheinen; Gramm vorbelegt; kcal ändern sich beim Anpassen der Gramm.
3. Werte mit der Packung vergleichen → stimmen überein (Abweichungen bei Open Food Facts melden).
4. Speichern → Eintrag in der Tagesliste.
5. Barcode eines Produkts ohne Eintrag (oder Phantasie-Code) → „Produkt nicht gefunden“ und manuelle Eingabe.
6. Flugmodus → freundliche Netzwerk-Meldung.
7. Einstellungen → Quellen → Open-Food-Facts-Angabe sichtbar.

## Risiken
- Open Food Facts bittet in den API-Regeln um einen User-Agent mit Kontaktangabe. Ohne Entscheidung des Nutzers wird keine Kontaktangabe gesendet; vor Umsetzung mit dem Nutzer klären.
- Daten bei Open Food Facts sind von Nutzern gepflegt und manchmal falsch oder unvollständig; deshalb sind alle Felder editierbar.
- Der Code-Scanner lädt sein Modul über die Play-Dienste nach; beim ersten Scan kann es kurz dauern oder ohne Netz scheitern.
- Neues Modul und neue Bibliothek: Telemetrie der Play-Dienste-Bibliothek gegen D-52 prüfen und im README festhalten.

## Kontextbedarf
Mittel: READMEs feature-intake, core-domain; [I2], [I8], D-46, D-52, D-60; Doku Open-Food-Facts-API v2 und Google Code Scanner (Web).

## Agent-Zuschnitt
- Sonnet: Modul, Lookup, DTOs, Scanner-Anbindung, Screen, ViewModel, Tests.
- Haiku: Modulgerüst nach build-logic, strings, README, Gradle-Läufe.
- Opus-Review: keine CAMERA-Berechtigung, nur Barcode im Request, Fehlerpfade vollständig, Formel nur einmal, Quellenangabe.
