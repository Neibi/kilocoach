# integration-openfoodfacts

**Zweck:** `ProductLookup` über die Open-Food-Facts-API (nur Barcode-Nummer, D-60). Aufgabe 26b.

**Typ:** Android-Lib, Convention-Plugin `kilocoach.android.library` (Package `de.apps.kilocoach.openfoodfacts`)

**Abhängigkeiten:** `:core-domain`, OkHttp, kotlinx.serialization (JSON), kotlinx-coroutines; Tests: `mockwebserver3`, `kotlinx-coroutines-test`.

**API:**
- `OpenFoodFactsLookup(client: OkHttpClient, userAgent: String, baseUrl: HttpUrl = https://world.openfoodfacts.org/) : ProductLookup` (Interface und `Product`/`ProductResult` in `core-domain`, `domain/food`). `lookup(barcode)` sendet `GET api/v2/product/{code}?fields=product_name,product_name_de,nutriments,serving_quantity,product_quantity` auf `Dispatchers.IO`. Eine Nummer, die nicht `^\d{8,14}$` entspricht, ergibt `NotFound` ohne Request.
- Abbildung: Status 0 im Body oder HTTP 404 → `NotFound`; andere Codes, unlesbarer Body → `Unavailable`; `IOException` (inkl. Zeitüberschreitung) → `Network`; Name = `product_name_de`, sonst `product_name` (kann leer sein); kcal/100 g = `energy-kcal_100g`, sonst `energy_100g` (kJ) / 4,184; ohne Energie → `NoKcal(name)`. `serving_quantity` und `product_quantity` können Zahl oder Text sein (Komma erlaubt), gelesen wird nachsichtig, nur positive, auf ganze Gramm gerundete Werte zählen. Die Funktion wirft nie, außer bei Abbruch der Coroutine.
- Timeout: `AppContainer` baut einen eigenen `OkHttpClient` mit `callTimeout` 15 s (keine Wiederholung). `OffDtos.kt` enthält die DTOs und die tolerante Zahlenauswertung.

**Daten (D5/D-52):** Gesendet werden nur die Barcode-Nummer (im Pfad), die Feldliste und der `User-Agent` `Kilocoach-Android/<versionName>` (bewusst ohne Kontaktangabe, Nutzerentscheidung). Keine Cookies, kein Key, keine Konto- oder Gerätedaten. Der Aufruf geschieht nur nach einem erfolgreichen Scan. Die Daten stammen von Open Food Facts (Lizenz ODbL, Angabe unter Einstellungen → Quellen) und sind nutzergepflegt, daher in der Oberfläche editierbar.

**Tests:** `OpenFoodFactsLookupTest` (MockWebServer): Haselnusscreme 539 kcal/Portion 15 g → `Found`, Pfad/Query/User-Agent, kJ 2252 → 538,2, Packung 400 g (Zahl als Text), Mengen ≤ 0 ignoriert, Status 0 und 404 → `NotFound`, ohne Energie → `NoKcal`, Zeitüberschreitung und Verbindungsfehler → `Network`, 503 und Müll → `Unavailable`, ungültige Nummer („12AB“ u. a.) → kein Request; ausgeführt über `scripts/check.sh` (bzw. `scripts/gradle.sh :integration-openfoodfacts:testDebugUnitTest`).
