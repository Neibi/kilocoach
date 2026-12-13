# 38 – Katalogsuche: mehr Treffer

## Klärung (2026-12-10, D-106)
- Nutzer: Möglichst alle Treffer zeigen, Scrollen ist in Ordnung. Komposita bleiben unverändert (nur Wortanfänge).
- Opus: Die Liste in `FoodSearchSheet` wird eine `LazyColumn`, die Suche liefert bis zu 200 Treffer (FTS-Kandidaten 200, Ranking wie bisher). Bei genau 200 steht unten ein Hinweis „Weitere Treffer – Suchbegriff verfeinern“. `bestMatch` (Foto, strikt, D-88) behält 50 Kandidaten.

## Umfang
### Enthalten
- core-data `food/RoomFoodCatalog.kt`: getrennte Kandidatenzahl für `search` (200) und `bestMatch` (50).
- core-domain `food/FoodCatalog.kt`: Default-Limit von `search` = 200 (Konstante `SEARCH_LIMIT`).
- feature-intake `photo/edit/FoodSearchSheet.kt`: Trefferliste als `LazyColumn` mit eigener Scrollfläche (Suchfeld bleibt oben stehen), Hinweis bei vollem Limit. Gilt für alle Aufrufer (Zutat hinzufügen, Foto-Nachbearbeitung, Getränke aus 37).
- Tests: RoomFoodCatalog (mehr als 20 Treffer, Limit 200).
### Ausdrücklich nicht enthalten
- Suche in Wortmitte, Paging, andere Datenquellen.

## Akzeptanzkriterien
1. [x] Eine Suche mit vielen Treffern (z. B. „brot“) zeigt mehr als 20 Einträge, die Liste scrollt flüssig, und das Suchfeld bleibt sichtbar.
2. [x] Die Reihenfolge der ersten Treffer ist unverändert (FoodMatchRanker).
3. [x] Die Foto-Zuordnung (bestMatch) ist unverändert.
4. [x] Kopfkommentare, READMEs, `scripts/check.sh` grün.
