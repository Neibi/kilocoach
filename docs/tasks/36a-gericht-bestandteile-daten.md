# 36a – Gerichte mit Bestandteilen: Domain, Daten, Backup

## Klärung (2026-12-09, D-104)
Nutzerwunsch: Gerichte behalten ihre Bestandteile dauerhaft und sind änderbar. Vergangene Tage bleiben unverändert, weil Tageseinträge Kopien sind. Ein Tageseintrag aus einem Gericht mit Bestandteilen bekommt eine eigene Kopie der Komposition. Details siehe D-104.

## Ziel
`Dish` speichert optional eine `MealComposition`. `AddDishToDay` kopiert sie in den Eintrag, und `UpdatePhotoIntake` erlaubt Kompositionen auch bei Einträgen der Quelle DISH. Die Komposition wird in Room (v7) und im JSON-Backup gespeichert.

## Umfang
### core-domain
- `model/Dish.kt`: neues Feld `val composition: MealComposition? = null` (am Ende, Standard `null`).
- `meal/MealComposition.kt`:
  - `fun rebased(): MealComposition`: Grundlage (`baseline`) = aktuelle Bestandteile ohne Sperren und mit aktuellem `totalGrams`. Die Bestandteile selbst werden entsperrt, `portion = MEDIUM`, `portionFactor = 1.0`, `totalOpen = false` (aus 35), `nextId` bleibt. kcal bleiben gleich. Im Fallback (`editable = false`) liefert sie `this`.
  - `companion fun empty(name: String): MealComposition`: editierbar, ohne Bestandteile, `totalGrams = 0`, leere Grundlage. kcal = 0, also `canSave = false`. Prüfen und testen, dass `addComponent` auf einer leeren Komposition funktioniert (G = Gramm des neuen Bestandteils) und `removeComponent` den letzten nicht entfernt (unverändert R6).
- `intake/AddDishToDay.kt`: Der Eintrag bekommt `composition = dish.composition`. Die Quelle bleibt DISH.
- `intake/UpdatePhotoIntake.kt` (Zeile 24): Komposition gilt für die Quellen PHOTO_AI **und DISH** (`it?.editable == true` bleibt).
- Tests: `MealCompositionTest` (rebased, empty plus addComponent), `DishTest`/AddDishToDay-Test (Kopie der Komposition, Gericht ohne Komposition ergibt `null`), UpdatePhotoIntake-Test (DISH behält Komposition, MANUAL nicht).
### core-data
- `DishEntity` mit neuer Spalte `val composition: String? = null` (JSON über `CompositionCodec`, wie `IntakeEntryEntity`). Mapper `DishEntity.toDomain()` und `Dish.toEntity()` entsprechend.
- `KilocoachDatabase` auf Version 7, `MIGRATION_6_7`: `ALTER TABLE dish ADD COLUMN composition TEXT`. Schema-JSON 7 exportieren, Kopfkommentar anpassen, Migrationstest wie für 5→6.
- Backup: `DishDto` bekommt `val composition: JsonElement? = null` (optional, Schema v1 bleibt, alte Backups lesbar), Mapping in `DtoMapper` wie bei den Einträgen. Die CSV bleibt unverändert.
- Tests: Codec/Mapper-Roundtrip Dish mit und ohne Komposition, Backup-Roundtrip (wie `CompositionBackupTest`), Import eines Backups ohne Feld, Migrationstest 6→7.
### Nicht enthalten
UI (36b), `SaveDish`, Barcode.

## Akzeptanzkriterien
1. [ ] `Dish.composition` wird in Room v7 und im JSON-Backup gespeichert. Alte Daten und Backups ohne Feld laden mit `null`.
2. [ ] `AddDishToDay` kopiert die Komposition in den Eintrag (Quelle DISH). Spätere Änderungen am Gericht ändern bestehende Einträge nicht (Test: Gericht nach dem Hinzufügen ändern, der Eintrag behält kcal und Komposition).
3. [ ] `rebased()` erhält kcal und Gramm, setzt Grundlage, Sperren, Portion und `totalOpen` wie beschrieben. `reset()` nach `rebased()` ergibt denselben Stand.
4. [ ] `empty()` plus `addComponent` ergibt eine gültige Komposition (Invariante G = Σ).
5. [ ] `UpdatePhotoIntake` behält die Komposition bei DISH-Einträgen.
6. [ ] Kopfkommentare (D-53), READMEs core-domain und core-data, `scripts/check.sh` grün.

## Testwerte
Nudeln 200 g à 150, Sauce 100 g à 80, Käse 50 g à 400 (= 300 + 80 + 200 = 580 kcal, G 350). Mit Nudeln gesperrt, `portion = LARGE` und Faktor 1,25 ergibt `rebased()`: alle frei, MEDIUM, Faktor 1,0, Grundlage = dieselben Gramm, kcal unverändert.
