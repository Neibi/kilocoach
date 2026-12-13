# 25a – Nährwertkatalog BLS 4.0
## Klärung (2026-12-07, D-86)
Diese Punkte gehen dem Rest der Datei vor.
- Opus: Der Download funktioniert aus der Sandbox: `https://www.blsdb.de/assets/uploads/BLS_4_0_2025_DE.zip?token=0EJX-HNFJ-1D5X-Q34R-DANL-XH0R-3L1P-OLDE` (ZIP, ca. 14 MB, Stand 2026-12-07). Herunterladen in ein eigenes leeres Verzeichnis außerhalb des Repos (z. B. `/tmp/bls/`), Python mit `-I` starten. ZIP und Excel kommen nicht ins Repo. Fehlt `openpyxl`, darf es in ein venv unter `/tmp` installiert werden.
- Opus: DOI `10.25826/Data20251217-134202-0` (Link `https://doi.org/10.25826/Data20251217-134202-0`). Zitat wie in „Enthalten“ plus „Karlsruhe.“.
- Opus: Prüfschritt 3 (Stichproben mit blsdb.de) macht Opus beim Review aus der Excel-Datei; der Nutzer prüft nur Schritt 1 und 2.

## Ziel
Die App enthält die Energiewerte des Bundeslebensmittelschlüssels 4.0 als lokale, schreibgeschützte Datenbank mit Suche und automatischem Abgleich für KI-Bestandteile (D-59). Die Quellenangabe nach CC BY 4.0 ist sichtbar.

## Umfang
### Enthalten
- Import-Skript `tools/bls/convert_bls.py` (läuft einmalig auf dem Rechner, nicht im Gradle-Build; Python-Standardbibliothek plus `openpyxl`).
  Es liest die BLS-4.0-Excel-Datei von blsdb.de/download. Kann die Sandbox sie nicht laden, lädt der Nutzer sie herunter; die Excel-Datei kommt nicht ins Repo.
  Übernommen werden BLS-Code, deutsche Bezeichnung und Energie in kcal/100 g. Die Spalte wird beim Umsetzen anhand der BLS-Dokumentation bestimmt und im README genannt.
  Ausgabe: `core-data/src/main/assets/food/bls_4_0.tsv` (UTF-8) plus Zeilenzahl und SHA-256 im README.
- core-domain: `FoodItem(blsCode, name, kcalPer100g)`, Interface `FoodCatalog { search(query, limit = 20); bestMatch(name) }`, `FoodNameNormalizer` (Kleinschreibung, ä→ae, ö→oe, ü→ue, ß→ss, Satzzeichen → Leerzeichen, Mehrfach-Leerzeichen zusammenfassen) und `FoodMatchRanker` (rein, testbar):
  - Kandidat nur, wenn jedes Wort des gesuchten Namens als Wortanfang in der BLS-Bezeichnung vorkommt.
  - Rangfolge: weniger zusätzliche Wörter, dann zubereiteter Zustand („gekocht“, „gegart“, „gebraten“, „zubereitet“) vor rohem, dann kürzere Bezeichnung, dann BLS-Code.
  - Kein Kandidat → `null` (dann gilt der KI-Wert).
- core-data: eigene Room-Datenbank `FoodDatabase` (Datei `food.db`, getrennt von der Nutzerdatenbank, nicht im Export und nicht von „Ersetzen“ betroffen). Inhalt: Entity `FoodItemEntity` mit FTS4-Tabelle auf der normalisierten Bezeichnung, DAO, `RoomFoodCatalog : FoodCatalog` (FTS-Präfixsuche, bis zu 50 Kandidaten, danach `FoodMatchRanker`).
  `FoodCatalogSeeder` liest die TSV beim ersten Start oder wenn sich `BLS_ASSET_VERSION` ändert, in einer Transaktion, im Hintergrund.
- Einstellungen (feature-profile): Eintrag „Quellen“ mit „Max Rubner-Institut (2025): Bundeslebensmittelschlüssel (BLS), Version 4.0 – Deutsche Nährstoffdatenbank. Lizenz CC BY 4.0. In Kilocoach sind nur die Energiewerte übernommen.“ und DOI-Link.
- `FoodCatalog` wird im `AppContainer` gebaut und über `IntakeDependencies` bereitgestellt (genutzt in 26, 26a).
### Ausdrücklich nicht enthalten
- Such-UI (26a), andere Nährstoffe als kcal, eigene Lebensmittel des Nutzers, Abgleich mit Open Food Facts (26b).

## Betroffene Module und Dateien
- tools/bls/convert_bls.py, tools/bls/README.md
- core-domain/src/main/kotlin/de/apps/kilocoach/domain/food/FoodItem.kt, FoodCatalog.kt, FoodNameNormalizer.kt, FoodMatchRanker.kt (+ Tests)
- core-data/src/main/kotlin/de/apps/kilocoach/data/food/FoodDatabase.kt, FoodItemEntity.kt, FoodDao.kt, RoomFoodCatalog.kt, FoodCatalogSeeder.kt (+ Robolectric-Tests mit kleiner Fixture-TSV)
- core-data/src/main/assets/food/bls_4_0.tsv, core-data/README.md
- feature-profile/src/main/kotlin/de/apps/kilocoach/profile/settings/SourcesSection.kt, strings.xml, README.md
- app/src/main/kotlin/de/apps/kilocoach/app/AppContainer.kt

## Abhängigkeiten
- 05 (Room-Setup, Seed-Mechanismus), 10 (Einstellungsscreen). READMEs: core-domain, core-data, feature-profile.

## Akzeptanzkriterien
1. [ ] Zeilenzahl der TSV entspricht dem BLS (7.140; Abweichungen durch fehlende Energiewerte sind im README begründet), alle kcal/100 g liegen zwischen 0 und 900.
2. [ ] Die Normalisierung ist auf Datenbank- und Suchseite dieselbe Funktion.
3. [ ] Der Seeder ist idempotent und läuft bei unveränderter Version nicht erneut.
4. [ ] `food.db` taucht weder im JSON-Export noch im CSV-Export auf und bleibt bei „Ersetzen“ unberührt.
5. [ ] Die Quellenangabe mit Lizenz und Änderungshinweis ist in den Einstellungen sichtbar und steht im README.
6. [ ] Der Größenzuwachs der APK ist im README notiert (Erwartung < 2 MB).
7. [ ] `scripts/check.sh` grün.

## Testfälle
Automatisiert (`FoodMatchRanker` mit Fixture, nicht mit echten BLS-Namen):
- Fixture: „Spaghetti, roh“ (350), „Spaghetti, gekocht“ (150), „Spaghetti Bolognese, Gericht“ (130), „Bolognese-Soße“ (110), „Käse, Parmesan“ (390), „Rapsöl“ (884).
- `bestMatch("Spaghetti, gekocht")` → „Spaghetti, gekocht“. `bestMatch("Spaghetti")` → „Spaghetti, gekocht“ (gleich viele Zusatzwörter wie „roh“, zubereitet gewinnt).
- `bestMatch("Parmesan")` → „Käse, Parmesan“. `bestMatch("Bolognese Soße")` → „Bolognese-Soße“ (Bindestrich wird zum Leerzeichen).
- `bestMatch("Käse")` und `bestMatch("kaese")` liefern dasselbe. `bestMatch("Tofu")` → null.
- `search("spag")` → alle drei Spaghetti-Einträge, Bolognese-Gericht zuletzt.
- Seeder: Fixture-TSV mit 6 Zeilen → 6 Einträge; zweiter Lauf → weiterhin 6; neue Version → neu befüllt.
Manuell: Skript lokal mit der echten Datei laufen lassen und Stichproben prüfen (siehe unten).

### Manuelle Prüfung durch Nutzer (Pixel 11 Pro)
1. Frisch installieren und öffnen → der Start dauert nicht spürbar länger (Seeder läuft im Hintergrund).
2. Einstellungen → Quellen → BLS-Angabe mit Lizenz und Hinweis sichtbar, DOI-Link öffnet den Browser.
3. Fünf Stichproben aus der TSV (z. B. Vollmilch, Haferflocken, Apfel, Butter, Kartoffeln gekocht) mit blsdb.de vergleichen → kcal/100 g stimmen.
4. Die Suche selbst wird in 26/26a geprüft.

## Risiken
- Die echten BLS-Bezeichnungen sind anders aufgebaut als die Fixture. Der Ranker wird nach dem Import mit 20 typischen KI-Namen geprüft, die Ergebnisse stehen in `tools/bls/README.md`, nötige Anpassungen kommen in diese Aufgabe.
- Roh gegenüber gekocht ist der größte Fehler (Nudeln, Reis: Faktor 2–3). Deshalb die Zustandsregel, die sichtbare Herkunft und die Korrektur in 26a.
- CC BY verlangt Namensnennung und den Hinweis auf Änderungen. Beides ist Pflichtbestandteil der Abnahme.

## Kontextbedarf
Mittel: READMEs core-domain, core-data, feature-profile; D-59; BLS-Dokumentation (blsdb.de) für Spaltennamen.

## Agent-Zuschnitt
- Sonnet: Ranker, Normalizer, Room-Teil, Seeder, Tests, Skript.
- Haiku: Skript-Lauf und Stichprobentabelle, strings, README.
- Opus-Review: Lizenztext, getrennte Datenbank (kein Export), dieselbe Normalisierung auf beiden Seiten, Zustandsregel im Ranker, kein Netzwerk zur Laufzeit.
