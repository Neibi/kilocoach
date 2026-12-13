# 44 – Gerichte: Favoriten und „Gericht hinzufügen“

## Klärung (2026-12-13, D-113)
- Nutzer: Der Modus „Liste“ funktioniert wie die Getränke (D-110). Die Liste zeigt nur die Favoriten, alphabetisch. Der Knopf „Gericht hinzufügen“ öffnet ein Sheet mit allen übrigen Gerichten (alphabetisch, Suchfeld), und ein Tipp trägt das Gericht für den Tag ein (wie heute ein Tipp in der Liste, mit Snackbar und „Rückgängig“).
- Nutzer: Den Stern setzt man direkt in der Zeile.
- Nutzer: Nach dem Update ist **keins** der vorhandenen Gerichte Favorit (Flag kommt schon mit Room v9 aus Aufgabe 43). Neu angelegte Gerichte sind Favorit.
- Opus (nicht gefragt): Der Stern steht in der Zeile der Favoritenliste und im Sheet, jeweils vor dem Stift. Ein Tipp schaltet sofort (upsert mit neuem `updatedAt`). Ein im Sheet gesternter Eintrag verschwindet aus dem Sheet und steht danach in der Liste. „Neu angelegt“ heißt: „Neues Gericht“, „Zur Gerichteliste“ (Foto, Barcode, Bearbeiten-Dialog) und die Gericht-Seite. „Ersetzen?“ behält das Flag des vorhandenen Gerichts. Reihenfolge: „Neues Gericht“ (Button) und „Gericht hinzufügen“ (OutlinedButton) oben in voller Breite, darunter die Favoriten. Leertext ohne Favoriten, z. B. „Noch keine Favoriten. Tippe bei einem Gericht auf den Stern oder wähle es über „Gericht hinzufügen“.“ (Sonnet darf glätten). `sortDishes` (nach letzter Nutzung) entfällt für die Liste, weil sie alphabetisch ist. Bleibt die Funktion ungenutzt, fliegt sie samt Test raus. Suche als einfacher Teiltext-Filter ohne Groß/klein, wie `DrinkPickSheet`. Das Herkunftssymbol aus 43 steht auch im Sheet.

## Umfang
### Enthalten
- core-domain: Sortierung/Filter für Favoriten und das Sheet (alphabetisch ohne Groß/klein) als kleine Funktion mit Test, z. B. `splitDishes(dishes, query)`.
- feature-intake `dishes/DishListViewModel.kt`: `favorites`, `others` (gefiltert nach Suchtext), `onToggleFavorite(dish)`; neue Gerichte mit `favorite = true` in `SaveDish` und den „Zur Gerichteliste“-Pfaden.
- feature-intake `dishes/DishList.kt`: Knöpfe oben, Favoritenliste mit Stern und Stift, Leertext. Neu `dishes/DishPickSheet.kt` (Aufbau wie `drinks/DrinkPickSheet.kt`, `FoodSearchField` wiederverwenden, wenn es passt): Name, kcal, Herkunftssymbol, Stern; Tipp auf die Zeile trägt ein und schließt das Sheet.
- Sterne: vorhandene `ic_star`/`ic_star_outline` aus feature-intake.
- Tests: DishListViewModel (Liste zeigt nur Favoriten alphabetisch; Stern schaltet; Sheet ohne Favoriten, Suche; neues Gericht ist Favorit; Ersetzen behält Flag).
### Ausdrücklich nicht enthalten
- Favoriten im Tagescheck oder auf dem Start-Tab, eigene Sortierung, Buchstaben-Überschriften, Favoriten in der CSV.

## Akzeptanzkriterien
1. [x] Nach dem Update zeigt „Liste“ den Leertext; alle Gerichte stehen unter „Gericht hinzufügen“ alphabetisch, mit Suche.
2. [x] Tipp im Sheet trägt das Gericht für den Tag ein (Snackbar mit Rückgängig) und schließt das Sheet.
3. [x] Stern in der Liste oder im Sheet macht ein Gericht zum Favoriten bzw. nimmt es heraus; die Liste ist alphabetisch.
4. [x] „Neues Gericht“ und „Zur Gerichteliste“ ergeben Favoriten.
5. [x] Stift öffnet wie bisher Dialog bzw. Gericht-Seite.
6. [x] Kopfkommentare (D-53), READMEs (core-domain, feature-intake), `scripts/check.sh` grün.
