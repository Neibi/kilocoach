# 36b – Gerichte mit Bestandteilen: Gericht-Seite und UI

## Klärung (2026-12-09, D-104)
Siehe 36a und D-104. Nutzerentscheidungen: Der Tageseintrag nimmt die Bestandteile als Kopie mit. Gerichte mit Bestandteilen lassen sich auch ohne Foto anlegen. Eine Dublette bei „Zur Gerichteliste“ fragt „Gericht ersetzen?“.

## Ziel
Gerichte mit Bestandteilen öffnen sich auf derselben Vorschlags- und Bearbeiten-Seite wie Foto-Einträge, als „Gericht-Modus“. Dort lassen sie sich ändern und löschen. „Zur Gerichteliste“ speichert die Bestandteile mit.

## Umfang (feature-intake, ggf. Verdrahtung in :app)
- **Route:** `PhotoGraphRoute` bekommt `dishMode: Boolean = false`, `dishId: String? = null` und `dishName: String = ""`. Die Factory (`PhotoCapture.kt`) reicht die Werte an `PhotoViewModel` weiter. Dazu braucht sie `dishRepository` aus `IntakeDependencies`, falls dort noch nicht vorhanden.
- **PhotoViewModel, Gericht-Modus** (`dishMode = true`, ohne Kamera, wie `entryId`):
  - Laden: Mit `dishId` wird das Gericht aus `DishRepository.observeAll().first()` gelesen. Hat es eine Komposition, wird sie wie beim Eintrag geladen (`kcalOverride`, wenn `dish.kcal` von `composition.kcal()` abweicht). Ohne Komposition gibt es `MealComposition.empty(name)`. Fehlt das Gericht, folgt CLOSE. Ohne `dishId` (neues Gericht) gibt es `MealComposition.empty(dishName)`.
  - Der Name im Vorschlag ist mit dem Gerichtnamen bzw. `dishName` vorbelegt.
  - Speichern: `SaveDish(name, kcal.toString(), existing = geladenes Gericht, composition = s.composition.rebased())`, danach SAVED. Bei Invalid (Dublette, Fehler) bleibt die Seite offen und es kommt das einmalige Ereignis `DishAddResult.DUPLICATE` bzw. ein Fehler-Hinweis.
  - Löschen mit Bestätigung (gleiche Dialog-Logik wie beim Eintrag). Das löscht das Gericht, die Einträge behalten ihre Kopie.
  - „Zur Gerichteliste“ ist im Gericht-Modus ausgeblendet.
- **`SaveDish`:** optionaler Parameter `composition: MealComposition? = null`, der in `Dish.composition` landet (nur wenn `editable`). Neu ist `replace(existing: Dish, kcal, composition)` bzw. ein Parameter, der das Gericht mit gleichem Namen ohne Dubletten-Fehler überschreibt: Id, Name und `lastUsedAt` bleiben, kcal, Komposition und `updatedAt` sind neu. Die einfachste Form wählt der Agent, die Regeln stehen weiterhin nur in `SaveDish`.
- **„Zur Gerichteliste“ im Foto-Vorschlag** (neue Aufnahme und gespeicherter Eintrag): speichert die Komposition mit (`rebased()`). Bei einer Dublette fragt ein Dialog „Gericht „X“ ersetzen?“ mit dem Text „Kalorien und Bestandteile werden durch diesen Vorschlag ersetzt. Bereits eingetragene Tage bleiben unverändert.“ und den Knöpfen „Abbrechen“ und „Ersetzen“. Ersetzen meldet „Gericht ersetzt“ (Snackbar). Der Zustand dafür steht in `EditState` (z. B. `confirmReplaceDish: Dish?`), so wie `confirmDelete`.
- **PhotoEntryScreen/ComponentEditScreen:** Im Gericht-Modus heißt die Seite „Gericht“, die Kamera- und Hinweiszeile entfällt wie bei `entryId`. Löschen fragt „Gericht löschen?“. Ist die Komposition leer, zeigt die Vorschlagsseite den Hinweis „Noch keine Bestandteile – über „Bearbeiten“ hinzufügen“, und Speichern ist gesperrt (`canSave`).
- **DishList/DishListViewModel:** Ein Tipp aufs Gericht fügt es weiter dem Tag hinzu. Das Stift-Symbol öffnet bei einem Gericht **mit** Komposition direkt die Gericht-Seite (Callback `onOpenDish(dishId)` nach außen, wie `onOpenPhotoEntry`), sonst wie bisher den Dialog. Eine kleine Zeile „mit Bestandteilen“ bzw. ein Symbol in der Liste ist optional, der Agent entscheidet selbst, ob das wenig Code kostet.
- **DishEditDialog:** neuer Textknopf „Mit Bestandteilen bearbeiten“ (bei „Neues Gericht“ und bei einem einfachen Gericht). Er schließt den Dialog und öffnet die Gericht-Seite mit `dishId` (falls vorhanden) und dem aktuell eingegebenen Namen.
- **IntakeViewModel.onEntryClick:** Die Bedingung lautet `entry.composition != null` (statt nur PHOTO_AI), sodass DISH-Einträge mit Kopie den Vorschlag öffnen. Das Kamera-Symbol in `IntakeScreen` bleibt nur bei PHOTO_AI.
- **IntakeGraph/IntakeScreen:** Navigation zur Gericht-Seite, nach SAVED zurück zur Gerichteliste.
- Strings auf Deutsch in `res/values/strings.xml`, README feature-intake, Kopfkommentare.

## Akzeptanzkriterien
1. [ ] „Zur Gerichteliste“ aus dem Foto-Vorschlag speichert das Gericht mit Bestandteilen. Das Stift-Symbol öffnet es auf der Gericht-Seite mit denselben Zutaten.
2. [ ] Eine Dublette fragt „Ersetzen?“. Ersetzen übernimmt kcal und Bestandteile, Id und Sortierung bleiben, „Abbrechen“ ändert nichts.
3. [ ] Eine Änderung auf der Gericht-Seite ändert das Gericht. Bereits eingetragene Tage (auch der heutige Eintrag) bleiben unverändert.
4. [ ] Ein hinzugefügtes Gericht mit Bestandteilen öffnet in der Tagesliste den Vorschlag mit eigener Kopie. Änderungen dort ändern das Gericht nicht.
5. [ ] „Mit Bestandteilen bearbeiten“ im Dialog ermöglicht ein neues Gericht bzw. das Ergänzen eines einfachen Gerichts über BLS-Suche bzw. einen eigenen Wert. Speichern ist erst mit kcal > 0 möglich.
6. [ ] Löschen eines Gerichts auf der Gericht-Seite fragt nach. Die Einträge bleiben.
7. [ ] Barcode und einfacher Dialog „Zur Gerichteliste“ (D-93) verhalten sich unverändert.
8. [ ] Tests in `PhotoViewModelTest` (Gericht-Modus: Laden, leer, Speichern mit rebased, Löschen, Ersetzen), `DishListViewModelTest`, `IntakeViewModelTest` (DISH-Eintrag mit Komposition öffnet den Vorschlag). Kopfkommentare, README, `scripts/check.sh` grün.

## Manuelle Prüfung (Pixel 11 Pro, im Block-Bericht B14 zusammengefasst)
Siehe Block-Bericht.
