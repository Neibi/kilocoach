# 37 – Getränke: höhere kcal-Grenze, 20 ml, Katalogsuche

## Klärung (2026-12-10, D-106)
- Nutzer: Grenze kcal/l 1..9000 (Liköre liegen über 4000 kcal/l). Neue Schnellmenge 20 ml (2 cl); 40 ml nicht, ein Doppelter = 2× 20. Beim Anlegen/Bearbeiten eines Getränks eine Katalogsuche im BLS, nur Gruppen N (alkoholfreie Getränke) und P (alkoholische Getränke).
- Opus: kcal/l = round(kcal/100 g × 10). Die Dichte wird nicht berücksichtigt (bei Likören ca. 5–10 % zu niedrig), der Wert bleibt im Feld änderbar. Eine Auswahl füllt Name (gekürzt auf 60 Zeichen, D-11) und kcal/l, die Mengen bleiben unverändert. Es gibt keine Verknüpfung zum Katalogeintrag, gespeichert wird wie bisher nur Name und kcal/l.

## Umfang
### Enthalten
- core-domain `intake/DrinkKcal.kt`: `MAX_KCAL_PER_LITER = 9000`, Kommentare/KDoc anpassen. `intake/DrinkAmounts.kt`: `ALLOWED_ML` beginnt mit 20 (`listOf(20, 100, 200, ...)`). Prüfen, dass `formatMl(20)` „0,02“ ergibt, sonst anpassen. `sanitize` behält 20.
- core-domain `food/FoodCatalog.kt`: `search(query, limit = 20, codePrefixes: Set<Char>? = null)`. Wenn gesetzt, gibt es nur Treffer, deren BLS-Code mit einem der Buchstaben beginnt. Dazu eine Konstante `DRINK_GROUPS = setOf('N', 'P')`.
- core-data `food/FoodDao.kt` / `RoomFoodCatalog.kt`: Filter in SQL (`substr(f.code,1,1) IN (...)` oder zwei Varianten der Abfrage), damit die 50 FTS-Kandidaten nicht von Nicht-Getränken verdrängt werden.
- feature-intake `drinks/DrinkTypeListScreen.kt` + `DrinkTypeListViewModel.kt`: Im Bearbeiten-Dialog ein Knopf „Aus Katalog suchen“. Er öffnet die vorhandene Suche (`photo/edit/FoodSearchSheet.kt` wiederverwenden, ohne Gramm-Feld) mit Getränkefilter. Die Auswahl setzt Name und kcal/l im Dialog-Zustand, der Validator bleibt unverändert. Fehlertext `drink_types_kcal_error` nutzt schon die Konstanten.
- Tests: DrinkKcal/DrinkTypeValidator (9000 ok, 9001 Fehler), DrinkAmounts (20 erlaubt), RoomFoodCatalog/FoodDao (Filter N/P), DrinkTypeListViewModel (Auswahl füllt Name/kcal).
### Ausdrücklich nicht enthalten
- Suche in Wortmitte (Komposita, Nutzerentscheidung: bleibt bei Wortanfängen), Dichtekorrektur, Open Food Facts für Getränke, Änderung der Backup-Prüfung (prüft nur kcal ≥ 0).

## Akzeptanzkriterien
1. [x] 9000 kcal/l speicherbar, 9001 zeigt den Fehler „Ganze Zahl von 1 bis 9000“.
2. [x] 20 ml ist als Schnellmenge wählbar und erscheint als „0,02 l“ auf der Karte. Zähler und Undo funktionieren wie bei den anderen Mengen.
3. [x] Die Katalogsuche im Getränke-Dialog zeigt nur Einträge der Gruppen N und P („Eierlikör“ findet P546000, „Käse“ findet nichts).
4. [x] Die Auswahl füllt Name und kcal/l (Eierlikör 294 kcal/100 g → 2940), beides bleibt änderbar.
5. [x] Kopfkommentare (D-53), READMEs (core-domain, core-data, feature-intake), `scripts/check.sh` grün.
