# 13 – Gerichteliste (CRUD, zuletzt genutzt oben, Umschalter der Eingabewege)

## Klärung (2026-12-06, D-75)
Diese Punkte gehen dem Rest der Datei vor.
- Antippen eines Gerichts fügt es hinzu. Ein Stift-Symbol am Eintrag öffnet den Dialog „Bearbeiten“ mit Speichern und Löschen (Löschen mit Bestätigung). Ein Überlauf-Menü gibt es nicht.
- Umschalter: nur „Manuell“ und „Liste“ (siehe Klärung in 12). Kriterium 7 gilt ohne Foto und Barcode.
- „Rückgängig“ lässt `lastUsedAt` stehen. Zuerst wird der Eintrag geschrieben, dann das Gericht.

## Ziel
Der Nutzer pflegt eine Liste fester Gerichte [I3] und trägt ein Gericht mit einem Tipp als Eintrag ein. Zuletzt genutzte Gerichte stehen oben, der Umschalter schaltet zwischen manuell und Liste um [I2].

## Umfang
### Enthalten
- `core-domain`: `DishValidator` (Name 1–60 Zeichen, kcal 1–5000 wie `IntakeLimits`, Name eindeutig ohne Groß-/Kleinschreibung, damit der Namensabgleich D-11 eindeutig bleibt), Use Case `AddDishToDay(dishId, date)`: erzeugt einen `IntakeEntry` mit `source = DISH`, `dishId` und Name/kcal als Kopie, setzt `Dish.lastUsedAt = Clock.now()` und `updatedAt`.
- `feature-intake`: Modus „Liste“ im Umschalter aktiv; Gerichteliste (Name, kcal), Sortierung `lastUsedAt` absteigend, ungenutzte nach Name; Tippen auf ein Gericht fügt es dem gewählten Tag hinzu (Snackbar „Hinzugefügt“ mit „Rückgängig“, löscht nur den neuen Eintrag).
- Gerichte anlegen (Button „Neues Gericht“), bearbeiten und löschen (Überlauf-Menü am Eintrag, Löschen mit Bestätigung). Bestehende Einträge behalten ihren kopierten Namen und ihre kcal; Änderungen am Gericht wirken nur auf künftige Einträge.
- „Foto“ bleibt deaktiviert bis 26.

### Ausdrücklich nicht enthalten
- Suche/Filter, Kategorien (D-28), „Eintrag als Gericht speichern“, Import von Gerichten, Foto.

## Betroffene Module und Dateien
- `core-domain/src/main/kotlin/de/apps/kilocoach/domain/intake/DishValidator.kt`, `AddDishToDay.kt`; Tests unter `core-domain/src/test/…/intake/`
- `feature-intake/src/main/kotlin/de/apps/kilocoach/intake/dishes/DishListViewModel.kt`, `DishList.kt`, `DishEditDialog.kt`; Anpassung `InputModeSwitch.kt`, `IntakeScreen.kt`; `strings.xml`
- `feature-intake/src/test/…/DishListViewModelTest.kt`; READMEs `feature-intake`, `core-domain`

## Abhängigkeiten
- 12 (Erfassen-Screen, `InputMode`, Tagesliste, Datumsleiste). 04 (`DishRepository`, `IntakeRepository`). READMEs: `feature-intake/README.md`, `core-domain/README.md`.

## Akzeptanzkriterien
1. [ ] Sortierung: zuletzt genutzt zuerst, danach nie genutzte alphabetisch (Groß-/Kleinschreibung ignorieren).
2. [ ] Gericht tippen erzeugt exakt einen `IntakeEntry` mit `source = DISH`, `dishId` und kopierten Werten für den **gewählten** Tag.
3. [ ] `lastUsedAt` wird beim Hinzufügen aktualisiert und das Gericht rückt nach oben.
4. [ ] Doppelte Namen (ohne Groß-/Kleinschreibung) werden beim Anlegen/Bearbeiten abgewiesen.
5. [ ] Gericht ändern oder löschen lässt bestehende Einträge unverändert.
6. [ ] „Rückgängig“ entfernt den Eintrag, `lastUsedAt` bleibt (bewusst, dokumentiert).
7. [ ] Umschalter: Manuell und Liste aktiv, Foto und Barcode deaktiviert.

## Testfälle
Automatisiert:
| Eingabe | Erwartung |
|---|---|
| Gerichte: A (zuletzt 10:00), B (nie, „birne“), C (zuletzt 12:00), D (nie, „Apfel“) | Reihenfolge C, A, D, B |
| B hinzufügen um 14:00 | Reihenfolge B, C, A, D |
| `AddDishToDay(B, 06-08)` bei Instant 06-10 19:00 | Eintrag `logicalDate` 06-08, `source` DISH, Name/kcal wie B, `timestamp` 06-10 19:00 |
| Neues Gericht „PIZZA“ bei vorhandenem „Pizza“ | Fehler „existiert bereits“ |
| Gericht „Pizza“ von 700 auf 800 kcal ändern | alter Eintrag bleibt 700, neuer Eintrag 800 |
| Gericht löschen | bestehende Einträge mit `dishId` bleiben erhalten |
| Name „“ / kcal 0 / kcal 5001 | Fehler |
| Gericht tippen + Rückgängig | Eintrag weg, Gericht bleibt |

### Manuelle Prüfung durch Nutzer
Gerät: Pixel 11 Pro (Android 17), Emulator API 34.
1. Erfassen → „Liste“ → „Neues Gericht“: „Quesadilla“, 700 → Gericht erscheint.
2. Zweites Gericht „Salat“, 250 anlegen, dann „Quesadilla“ antippen → Eintrag erscheint in der Tagesliste, „Quesadilla“ steht ganz oben.
3. „Salat“ antippen → Reihenfolge Salat, Quesadilla.
4. „Quesadilla“ auf 750 ändern → vorhandener Eintrag zeigt weiter 700.
5. Gericht „quesadilla“ (klein) nochmals anlegen → Fehlermeldung.
6. Umschalten Manuell ↔ Liste mit einem Tipp, Foto ist ausgegraut.

## Risiken
- Durch `lastUsedAt` ändert sich `updatedAt`; beim Merge (D-11) kann dadurch die Gerichtsversion „neuer“ erscheinen. Gewollt, aber in DECISIONS festhalten.
- Zwei Schreibvorgänge (Eintrag, Gericht) ohne Transaktion: zuerst Eintrag, dann Gericht (schlimmster Fall: Eintrag ohne Sortier-Update).
- Lange Listen ohne Suche; erst bei Bedarf nachrüsten.

## Kontextbedarf
Klein: [I2], [I3], D-11, D-28, `feature-intake/README.md`.

## Agent-Zuschnitt
- **Sonnet:** Validator, Use Case, ViewModel, Screens, Tests.
- **Haiku:** Strings, Dialog-Gerüst, README.
- **Opus-Review:** Kopie statt Referenz beim Eintrag; Eindeutigkeitsregel passt zu D-11; Umschalter ohne Duplikat des Moduscodes aus 12.
