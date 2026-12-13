# 31 – Widget/Schnellkachel und Feinschliff (Planungsaufgabe)
## Ziel
Prüfen, ob ein Homescreen-Widget (Glance) oder eine Quick-Settings-Kachel für [U4] (Kamera direkt, letztes Gericht erneut eintragen) lohnt, und eine Feinschliff-Liste aus Nutzer-Feedback in Teilaufgaben überführen. Ergebnis ist ein Dokument.

## Umfang
### Enthalten
- Recherche aktueller Doku (Web): `TileService` (ab API 24; `startActivityAndCollapse(PendingIntent)` ab API 34, Intent-Variante für 31–33), Jetpack Glance (`androidx.glance:glance-appwidget`, aktuelle Version), App-Shortcuts (`ShortcutManager`) als billigste Alternative (Langdruck auf das App-Symbol).
- Vergleichstabelle Widget / Kachel / Shortcut: Aufwand (S/M/L), neue Bibliothek (Glance bräuchte eine Entscheidung, D-3/CLAUDE.md), Nutzen für "Kamera direkt" und "letztes Gericht erneut", Wartungsrisiko, Bedienung mit einer Hand.
- Zu klärende Technik: Kamera direkt = Deep Link `kilocoach://intake/photo` mit sofort gestartetem `TakePicture` (Aufgabe 26); "Letztes Gericht erneut" = Eintrag aus `DishRepository` (zuletzt genutzt, [I3]) mit heutigem logischem Tag, sofort mit Rückgängig-Möglichkeit (Toast/Snackbar), nie ohne Rückmeldung.
- Empfehlung (zu bestätigen): zuerst Deep Links in `:app` plus Shortcut/Kachel, Glance nur bei klarem Bedarf.
- Feinschliff-Liste: Vorlage mit Spalten Nr, Beobachtung, Schweregrad (stört/schön), Screen, Aufwand; zu füllen aus Nutzer-Feedback nach M2/M3. Aus der Liste entstehen Teilaufgaben 31a… (klein, je ein Screen oder ein Thema).
- Vorläufige Teilaufgaben (bedingt):
  - 31a Deep Links `intake/photo` und `intake/last-dish` in `:app`. Klein.
  - 31b Quick-Settings-Kachel "Foto" (`notifications`-unabhängig, eigenes kleines Package in `:app`). Klein/mittel.
  - 31c Glance-Widget (nur nach Entscheidung für Bibliothek). Mittel.
  - 31d Feinschliff-Paket 1 aus der Liste.
- Rückfragen: Wie oft wird die Kamera tatsächlich gebraucht? Reicht ein Shortcut? Widget auf dem Homescreen gewünscht oder Kachel? Welche drei Dinge stören im Alltag am meisten?
### Ausdrücklich nicht enthalten
- Implementierung, neue Einstellungen, Änderungen an Fachlogik.

## Betroffene Module und Dateien
- docs/widget-bewertung.md (neu), docs/tasks/31a-….md bis 31d-….md (neu), docs/ROADMAP.md (Abschluss-Commit)
- Später: app/src/main/kotlin/de/apps/kilocoach/app/quick/ (Kachel, Shortcuts), app/src/main/res/xml/shortcuts.xml

## Abhängigkeiten
- M3 (Aufgaben 13, 26 abgeschlossen). READMEs: feature-intake (Routen), app.

## Akzeptanzkriterien
1. [ ] `docs/widget-bewertung.md` enthält die Vergleichstabelle mit Quellenangaben (Doku-Links, Abrufdatum).
2. [ ] Empfehlung mit Aufwand je Option und Entscheidungsbedarf (Bibliothek) liegt vor.
3. [ ] Feinschliff-Liste mit mindestens den vom Nutzer genannten Punkten ist gefüllt und priorisiert.
4. [ ] Jede Teilaufgabe 31a… liegt im Standardformat vor und ist klein.
5. [ ] Der Nutzer hat Empfehlung und Priorität freigegeben; ROADMAP ergänzt.

## Testfälle
Planung ohne Code. Prüfbare Beispiele für spätere Teilaufgaben: Kachel "Foto" tippen bei gesperrtem Gerät → Entsperraufforderung, danach Kameraaufnahme; "Letztes Gericht erneut" mit Gericht 700 kcal → neuer `IntakeEntry` (DISH, 700 kcal) am heutigen logischen Tag, Rückgängig entfernt ihn; um 02:30 landet der Eintrag auf dem Vortag [T1].

### Manuelle Prüfung durch Nutzer
1. Bewertung und Empfehlung lesen, Entscheidung treffen (Widget, Kachel, Shortcut, nichts).
2. Feinschliff-Liste ergänzen und priorisieren.
3. Teilaufgaben freigeben. Später auf Pixel 11 Pro und Emulator API 31/34 (Kachel-API-Unterschiede 31–33 vs. 34).

## Risiken
- Glance-API ist jünger und ändert sich häufiger; zusätzliche Bibliothek widerspricht dem Minimalprinzip (D-3).
- Ein "ein Tipp"-Eintrag ohne Rückfrage kann versehentlich Daten erzeugen; Rückgängig ist Pflicht.

## Kontextbedarf
Klein: [U4], D-3, README feature-intake; Web-Doku zu TileService/Glance/Shortcuts.

## Agent-Zuschnitt
- Sonnet: Recherche und Bewertungsdokument, Teilaufgaben entwerfen.
- Haiku: Tabellen und Listen formatieren.
- Opus-Review: Quellen aktuell, Empfehlung begründet, Abhängigkeit/Entscheidungsbedarf klar, Teilaufgaben klein und testbar.
