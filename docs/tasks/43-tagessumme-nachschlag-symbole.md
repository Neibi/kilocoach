# 43 – Tagessumme: Nachschlag per Plus, Herkunftssymbole (Room v9)

## Klärung (2026-12-13, D-113)
- Nutzer: „Summe“ im Modus Manuell heißt „Tagessumme“.
- Nutzer: Jede Zeile der Tagessumme bekommt rechts neben den kcal ein kleines **+** (Nachschlag). Tippen auf die Zeile bearbeitet wie bisher.
  - Eintrag **mit Zutaten** (`composition != null`): + öffnet die Vorschlag-Seite (wie D-92/D-104) mit Klein/Mittel/Groß, aber als **neuer** Eintrag. Speichern legt einen zusätzlichen Eintrag an, der alte bleibt unverändert. Keine Voreinstellung: Die Portion steht wie beim Original.
  - Eintrag **ohne Zutaten**: + öffnet einen kleinen Dialog „Noch einmal“ mit Name und kcal vorbelegt (beides änderbar), „Hinzufügen“ legt einen neuen Eintrag an.
- Nutzer: Das Kamera-Symbol bleibt erhalten, wenn ein Foto-Gericht über „Zur Gerichteliste“ in die Liste kommt, und wieder beim Eintrag, der daraus entsteht. Manuell angelegte Gerichte/Einträge bekommen ein kleines Zettel-Symbol. Die Symbole stehen in der Tagessumme und in der Gerichteliste.
- Opus (nicht gefragt): Herkunft eines Gerichts als `Dish.origin: DishOrigin { MANUAL, PHOTO, BARCODE }`, gesetzt beim Anlegen nach der **Quelle des Eintrags**, nicht nach der Seite: Vorschlag-Seite aus einem Foto (PHOTO_AI) → PHOTO, aber im Manuell-Modus („Mit Zutaten erfassen“, `PhotoGraphRoute.manualMode`, MANUAL-Eintrag) → MANUAL; Barcode-Karte → BARCODE; „Neues Gericht“ und Gericht-Seite → MANUAL; „Zur Gerichteliste“ aus dem einfachen Bearbeiten-Dialog übernimmt die Herkunft des Eintrags (DISH-Einträge haben dort ohnehin kein „Zur Gerichteliste“). „Ersetzen?“ behält die Herkunft des neuen Inhalts. Migration: vorhandene Gerichte mit Zutaten → PHOTO, ohne → MANUAL (manuell mit Zutaten angelegte Gerichte bekommen dadurch die Kamera, das ist in Kauf genommen). Symbol in der Tagessumme aus der Quelle: PHOTO_AI → Kamera, BARCODE → Barcode, MANUAL → Zettel, DRINK → Glas, DISH → Herkunft des Gerichts per `dishId` (Gericht gelöscht → Zettel); kein neues Feld am Eintrag. Getränke-Zeilen bekommen **kein** + (Menge geht über den Getränke-Reiter). Der Nachschlag kopiert Quelle, `dishId` und Komposition des Originals mit neuer Id und aktuellem Zeitstempel. `lastUsedAt` des Gerichts bleibt unverändert. Das Favoriten-Flag aus Aufgabe 44 kommt in **dieselbe** Migration (eine Version für beide Felder): `dish.favorite INTEGER NOT NULL DEFAULT 0`, alle vorhandenen Gerichte ohne Favorit (Nutzer).

## Umfang
### Enthalten
- core-domain `model/Dish.kt`: `origin: DishOrigin = DishOrigin.MANUAL`, `favorite: Boolean = false` (nur das Feld, Logik in 44). Ein Use Case für den Nachschlag (`RepeatIntake` o. ä.: Kopie mit neuer Id/Zeit, optional geänderter Name/kcal bzw. Komposition), mit Tests.
- core-data: `DishEntity.origin` (Text, Default `'MANUAL'`) und `favorite`, Room **v9** mit Migration 8→9 (inkl. `UPDATE dish SET origin='PHOTO' WHERE composition IS NOT NULL`), Migrationstest. Mapper, `DishDto.origin`/`favorite` mit Standardwerten (fehlt das Feld → MANUAL/false), DtoMapper. Nicht in die CSV.
- feature-intake: `SaveDish`/„Zur Gerichteliste“-Pfade (Foto, Barcode, Bearbeiten-Dialog) setzen `origin`. `IntakeScreen.kt`: „Tagessumme“, Symbol links in jeder Zeile, + rechts (außer DRINK). `IntakeViewModel`: + ohne Zutaten öffnet `RepeatState`-Dialog, mit Zutaten sendet ein Ereignis an den Foto-Graphen mit einem Kopier-Modus (z. B. `PhotoGraphRoute(..., copyOf = entryId)`), in dem „Speichern“ einen neuen Eintrag anlegt statt `UpdatePhotoIntake`. `DishList.kt`: Herkunftssymbol vor dem Namen.
- Drawables: `ic_note` (Zettel), `ic_barcode`, `ic_drink` als eigene Vector-Drawables (D-71), gleiche Größe 20 dp wie die Kamera, je mit contentDescription.
- Tests: Migration 8→9, Backup-Roundtrip mit/ohne `origin`/`favorite`, Nachschlag-Use-Case, IntakeViewModel (+ öffnet Dialog bzw. Ereignis, DRINK ohne +), Herkunft beim Speichern aus Foto/Barcode/Manuell.
### Ausdrücklich nicht enthalten
- Portionsknöpfe für Einträge ohne Zutaten, Herkunft nachträglich ändern, Symbole im Tagescheck, Tagessumme in anderen Modi als Manuell (bleibt D-91).

## Akzeptanzkriterien
1. [x] Im Modus Manuell steht „Tagessumme: … kcal“.
2. [x] + an einem einfachen Eintrag öffnet „Noch einmal“ mit Name/kcal; „Hinzufügen“ ergibt einen zweiten Eintrag, die Tagessumme steigt.
3. [x] + an einem Eintrag mit Zutaten öffnet den Vorschlag mit Klein/Mittel/Groß; Speichern legt einen neuen Eintrag an, der alte ist unverändert.
4. [x] Getränke-Zeilen haben kein +.
5. [x] Foto-Gericht → „Zur Gerichteliste“ → in der Liste mit Kamera; daraus hinzugefügt → Eintrag mit Kamera. Manuelles Gericht/Eintrag mit Zettel, auch „Mit Zutaten erfassen“ → „Zur Gerichteliste“. Barcode mit Barcode-Symbol.
6. [x] Nach dem Update: alte Gerichte mit Zutaten zeigen die Kamera, die anderen den Zettel; kein Gericht ist Favorit.
7. [x] Export/Import behält Herkunft und Favorit, ältere Backups ohne die Felder lassen sich importieren.
8. [x] Kopfkommentare (D-53), READMEs (core-domain, core-data, feature-intake), `scripts/check.sh` grün.
