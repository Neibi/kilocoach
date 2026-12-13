# 26d – Foto-Einträge kennzeichnen, als Gericht übernehmen, Tagesliste nur bei „Manuell“
## Klärung (2026-12-08, D-91)
- Nutzer: Foto-Einträge sollen in der Tagesliste erkennbar sein. Ein Foto-Vorschlag soll sich in die Gerichteliste übernehmen lassen (z. B. „Pizza Salami“). In den Modi „Liste“ und „Foto“ entfällt die Tagesliste, weil sie dort irritiert.
- Opus: Kennzeichnung durch ein kleines Kamera-Symbol vor dem Namen (mit contentDescription „Foto-Eintrag“), überall dort, wo die Tagesliste der Mahlzeiten erscheint. Das Gericht übernimmt nur Name und aktuelle kcal; Bestandteile gehören nicht zum Gericht ([I1], Gerichte sind Name + kcal). Ist der Name schon in der Liste, erscheint eine Snackbar „Gibt es schon in der Gerichteliste“ und nichts wird geändert. In den Modi „Liste“ und „Foto“ entfallen Tagesliste und Tagessumme, die Datumsleiste bleibt.

## Umfang
- feature-intake: Tagesliste in `IntakeScreen` zeigt bei `source == PHOTO_AI` ein Kamera-Icon (neues Vector-Drawable `ic_photo_camera.xml`, keine Bibliothek) vor dem Namen.
- Foto-Vorschlag (`PhotoEntryScreen`, neu und gespeicherter Eintrag): Textbutton „Zur Gerichteliste“. Er legt über die vorhandene Gerichte-Logik (`DishValidator`, `DishRepository`, wie `DishListViewModel.onSave` beim Neuanlegen) ein Gericht mit Name und `kcal` des Vorschlags an. Snackbar „Zur Gerichteliste hinzugefügt“ bzw. „Gibt es schon in der Gerichteliste“. Bei ungültigem Namen oder kcal ist der Button gesperrt.
- `IntakeScreen`: Tagesliste und Summe nur im Modus `MANUAL`.
## Akzeptanzkriterien
1. [ ] Foto-Einträge tragen in der Tagesliste das Kamera-Symbol, andere nicht.
2. [ ] „Zur Gerichteliste“ legt ein Gericht mit Name und kcal an, eine Dublette wird gemeldet und nicht angelegt.
3. [ ] In „Liste“ und „Foto“ ist keine Tagesliste und keine Summe sichtbar, in „Manuell“ schon.
4. [ ] `scripts/check.sh` grün, Tests für Gericht-Übernahme (neu, Dublette) im PhotoViewModel.
