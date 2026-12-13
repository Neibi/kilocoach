# 41 – Getränke: Favoriten und „Getränk hinzufügen“

## Klärung (2026-12-11, D-110)
- Nutzer: Der Getränke-Reiter (Mahlzeiten → Getränke) zeigt bisher alle Getränketypen, das ist zu viel. Künftig zeigt er nur noch die Favoriten und die Getränke, die an dem Tag schon erfasst sind. Favorit markiert man nur in „Getränke verwalten“: Stern-Knopf in der Zeile und Schalter „Favorit“ im Anlegen/Bearbeiten-Dialog. Die Tageskarten bekommen keinen Stern. Nach dem Update ist **keins** der vorhandenen Getränke Favorit.
- Nutzer: „Getränk hinzufügen“ öffnet ein Sheet mit den übrigen Getränken (alphabetisch, mit Suchfeld). Ein Tipp fügt die Karte mit 0 l zum Tag hinzu, die Menge wählt man dort mit den Mengen-Knöpfen. Ohne Menge verschwindet die Karte wieder, wenn man den Tag verlässt.
- Nutzer: Der Tagescheck bleibt wie bisher: nur die Getränke des Tages, „Getränk ergänzen“ öffnet den Reiter.
- Nutzer: „Getränke verwalten“ bleibt, wird aber ein Knopf in voller Breite wie in Manuell, Liste und Foto.
- Opus (kleine Punkte, nicht gefragt): Neue Getränke sind im Dialog standardmäßig Favorit, damit ein frisch angelegtes Getränk gleich im Reiter steht. Seeds (Neuinstallation) sind keine Favoriten. Im Sheet steht nicht, was schon im Reiter ist (Favoriten und Getränke des Tages). Die Suche ist ein einfacher Filter über den Namen (Teiltext, ohne Groß/klein). Das Flag geht ins JSON-Backup (fehlt das Feld, gilt false) und nicht in die CSV. Wird bei einem Favoriten der Stern entfernt, bleibt er im Reiter, solange er an dem Tag Einträge hat.

## Umfang
### Enthalten
- core-domain `model/DrinkType.kt`: `favorite: Boolean = false`. `DrinkTypeSeeds` unverändert (false).
- core-data: `DrinkTypeEntity.favorite` (`@ColumnInfo(defaultValue = "0")`), Room **v8** mit Migration 7→8 (`ALTER TABLE … ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0`), Migrationstest. Mapper, `DrinkTypeDto.favorite: Boolean = false`, DtoMapper (Export/Import).
- feature-intake `drinks/DrinksViewModel.kt`: `showAllTypes` wird `showFavorites`. Im Reiter stehen die Zeilen mit Einträgen, die Favoriten und die per Sheet hinzugefügten (`pending`). Neu ist `onAddType(typeId)` (setzt `pending`) und eine `addable`-Liste: alle übrigen Typen, sortiert nach Name. Die Filterung nach dem Suchtext macht das Sheet oder das ViewModel, entscheidet Sonnet nach Aufwand.
- feature-intake `drinks/DrinksTab.kt`: Unter den Karten `Button` „Getränk hinzufügen“ (volle Breite, deaktiviert ohne `addable`) und `OutlinedButton` „Getränke verwalten“ (volle Breite) statt des TextButton. Leertext, wenn es weder Favoriten noch Tageseinträge gibt: z. B. „Noch keine Favoriten. Markiere Getränke unter „Getränke verwalten“ mit dem Stern oder füge eins hinzu.“ (Text darf Sonnet glätten). Der Text `drinks_no_types` bleibt für den Fall ohne Getränketypen.
- feature-intake neu `drinks/DrinkPickSheet.kt`: ModalBottomSheet mit Titel, Suchfeld und LazyColumn (Name, kcal/l). Ein Tipp ruft `onAddType` auf und schließt das Sheet. Aufbau wie `DrinkCatalogSheet` (FoodSearchField wiederverwenden, wenn es passt).
- feature-intake `drinks/DrinkTypeListScreen.kt` + `DrinkTypeListViewModel.kt`: Stern-IconButton in der Zeile vor dem Stift. Er schaltet das Flag sofort um (upsert mit neuem `updatedAt`), ist ausgefüllt oder umrandet und hat eine contentDescription. Im Dialog steht ein Schalter „Favorit“, bei neuen Getränken an. Eigene Vector-Drawables `ic_star` / `ic_star_outline` (keine Icon-Bibliothek, wie D-71).
- Tests: Migration 7→8, Backup-Roundtrip mit/ohne `favorite`, DrinksViewModel (Reiter zeigt Favoriten + Tageseinträge, nicht die anderen; `onAddType` zeigt die Karte mit 0 l; `addable` ohne die schon sichtbaren), DrinkTypeListViewModel (Stern schaltet, neuer Typ ist Favorit).
### Ausdrücklich nicht enthalten
- Stern auf der Tageskarte, Favoriten im Tagescheck, eigene Sortierung (Favoriten bleiben alphabetisch zwischen den anderen Zeilen), Favoriten in der CSV.

## Akzeptanzkriterien
1. [ ] Nach dem Update zeigt der Getränke-Reiter nur die Getränke mit Einträgen an dem Tag. Ein Tag ohne Getränke zeigt den Leertext.
2. [ ] Ein Stern in „Getränke verwalten“ macht das Getränk zum Favoriten. Es steht dann an jedem Tag mit 0 l im Reiter. Ohne Stern ist es an Tagen ohne Eintrag wieder weg.
3. [ ] „Getränk hinzufügen“ zeigt nur Getränke, die noch nicht im Reiter sind, mit Suchfeld. Ein Tipp fügt die Karte mit 0 l hinzu, die Mengen-Knöpfe speichern wie bisher.
4. [ ] Eine hinzugefügte Karte ohne Menge ist nach einem Tageswechsel weg, eine mit Menge bleibt.
5. [ ] Ein neues Getränk ist standardmäßig Favorit, der Schalter im Dialog lässt sich ausschalten.
6. [ ] „Getränk hinzufügen“ und „Getränke verwalten“ sind Knöpfe in voller Breite (gefüllt bzw. umrandet).
7. [ ] Der Tagescheck verhält sich unverändert.
8. [ ] Export/Import behält die Favoriten, ältere Backups ohne das Feld lassen sich importieren (alle ohne Favorit).
9. [ ] Kopfkommentare (D-53), READMEs (core-domain, core-data, feature-intake), `scripts/check.sh` grün.
