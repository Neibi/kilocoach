# tools/bls

`convert_bls.py` erzeugt aus der BLS-4.0-Excel-Datei (blsdb.de/download, `BLS_4_0_2025_DE.zip`) den Katalog `core-data/src/main/assets/food/bls_4_0.tsv`. Es läuft einmalig von Hand, nicht im Gradle-Build. Excel und ZIP kommen nicht ins Repo.

```
python -I tools/bls/convert_bls.py <BLS_4_0_Daten_2025_DE.xlsx> core-data/src/main/assets/food/bls_4_0.tsv
```
Benötigt `openpyxl` (z. B. in einem venv). Die Arbeitsmappe wird `read_only` geöffnet, die Spalten werden über ihre Kopfzeilentexte gefunden.

## Quelle und Spalten
Blatt `BLS_4_0_Daten_2025_DE`, Spalten (Index 0, 1, 6): `BLS Code`, `Lebensmittelbezeichnung`, `ENERCC Energie (Kilokalorien) [kcal/100g]`.
Max Rubner-Institut (2025): Bundeslebensmittelschlüssel (BLS), Version 4.0 – Deutsche Nährstoffdatenbank. Karlsruhe. Lizenz CC BY 4.0, DOI https://doi.org/10.25826/Data20251217-134202-0. Übernommen sind nur die Energiewerte (Änderungshinweis).

## Ergebnis
- Ausgabe: Kopfzeile `code\tname\tkcal`, UTF-8, kcal ganzzahlig oder mit einer Nachkommastelle wie in der Quelle.
- Zeilen: 7.140 Datenzeilen (7.141 Zeilen inkl. Kopfzeile), davon 0 ohne Energiewert übersprungen (alle 7.140 BLS-Einträge haben kcal). Alle Werte liegen zwischen 0 und 900.
- SHA-256: `c9605cca7f1a00dd138c304b236b5bc93268a464fe0150d028d9dcdf05e1baa7` (344.769 Byte).
- Ändert sich die Datei, muss `FoodCatalogSeeder.BLS_ASSET_VERSION` erhöht werden.

## Prüfung des Rankers mit 20 typischen KI-Namen
`FoodMatchRanker` im strikten Modus (wie `bestMatch`) gegen die echte TSV, jeweils bester Treffer. Gut = richtiges Lebensmittel und plausibler Zustand; kein Treffer = `null`, es gilt der KI-Wert (sicher, aber ohne Katalog).

| KI-Name | Bester Treffer (kcal/100 g) | Urteil |
|---|---|---|
| Spaghetti, gekocht | kein Treffer | kein Treffer |
| Reis, gekocht | Reis gekocht (112) | gut |
| Kartoffeln, gekocht | Kartoffeln mit Schale gekocht (87) | gut |
| Hähnchenbrust, gebraten | Hähnchenbrustfilet gebraten (145) | gut |
| Olivenöl | Olivenöl (899) | gut |
| Butter | Butter gesalzen (732) | gut |
| Vollmilch | Vollmilch frisch, 3,5 % Fett, pasteurisiert (62) | gut |
| Haferflocken | Haferflocken gesüßt, mit Sojadrink und Fruchtmischung (131) | schlecht (BLS: „Hafer Flocken“, 348) |
| Apfel | Apfel roh (58) | gut |
| Banane | Banane roh (79) | gut |
| Brot, Vollkorn | kein Treffer | kein Treffer |
| Gouda | Gouda 48 % Fett i. Tr. (379) | gut |
| Parmesan | Parmesan mind. 30 % Fett i. Tr. (391) | gut |
| Tomatensoße | kein Treffer (vorher „Bohnen weiß, in Tomatensoße“) | kein Treffer |
| Rührei | Rührei gebraten (203) | gut |
| Salat, gemischt | Gemischter Salat mit Essigmarinade (115) | akzeptabel |
| Joghurt, natur | kein Treffer | kein Treffer |
| Quark, mager | Quark (Magerstufe) mit Konfitüre (90) | schlecht (BLS: „Speisequark Magerstufe“) |
| Lachs, gebraten | Lachs gebraten ohne Fett (Ofen) (198) | gut |
| Pommes frites | Pommes frites (239) | gut |

Ergebnis: 13 gut, 1 akzeptabel, 4 kein Treffer (harmlos), 2 schlecht (Haferflocken, Quark mager).

BLS-nahe Varianten, wie der Prompt sie jetzt anfordert (`MealPrompt`):

| KI-Name | Bester Treffer (kcal/100 g) | Urteil |
|---|---|---|
| Teigwaren, gekocht | Teigwaren eifrei, gekocht (146) | gut |
| Hafer Flocken | Hafer Flocken (348) | gut |
| Speisequark Magerstufe | Speisequark Magerstufe, Magerquark < 10 % Fett i. Tr. (66) | gut |
| Joghurt mild 3,5 % Fett | Joghurt mild, mind. 3,5 % Fett (67) | gut |
| Joghurt mild | Joghurt mild, mind. 3,5 % Fett (67) | gut |
| Roggenvollkornbrot | Roggenvollkornbrot (193) | gut |
| Tomatensoße | kein Treffer | kein Treffer (BLS hat keinen eigenen Eintrag) |

## Ranker-Regeln über die Spezifikation hinaus
Die Rangfolge (ganze Wörter vor Wortanfängen, Treffer am Namensanfang, Zahlen/Kürzel zählen nicht als Zusatzwörter) kam nach dem ersten Lauf dazu (vorher z. B. „Butterreis“ für Butter, „Reiskroketten mit Parmesan“ für Parmesan). Für den automatischen Abgleich (`bestMatch`, `strict = true`) gilt zusätzlich „ein falscher Treffer ist schlimmer als keiner“:
- Steht der Suchbegriff nur hinter „mit“, „in“, „auf“ oder „und“, ist er Beilage und der Kandidat fällt weg („Bohnen weiß, in Tomatensoße“, „Vollkornbrot mit Quark“).
- Ein Wort, das den Suchbegriff mit 6 oder mehr Restbuchstaben verlängert, gilt als anderes Lebensmittel („Vollmilchpulver“); bei Bindestrich-Komposita müssen alle Teile zur Suche passen („Haferflocken-Nussplätzchen“ fällt weg).
- Die freie Suche (`search`) wendet das nicht an, damit Teileingaben wie „vollmi“ weiter treffen.

Offene Grenzen: Komposita und getrennte Schreibung („Speisequark“, „Hafer Flocken“) werden bei Nicht-BLS-Namen nicht gefunden, deshalb fordert der Prompt BLS-nahe Namen an. „Haferflocken“ findet noch Gerichte mit Haferflocken, „Quark, mager“ ein Gericht mit Quark. Die Korrektur der Treffer geschieht in 26a.
