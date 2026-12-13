// Diese Datei definiert die Erfassungswege (manuell, Liste, Foto, Getränke) als Enum und die Wahl des Anfangs-Reiters aus der Route.
// IntakeGraph übergibt IntakeRoute.mode an IntakeScreen, der damit initialMode aufruft; der Barcode-Scan ist kein eigener Weg mehr, sondern ein Knopf im Reiter Foto (D-101).
package de.apps.kilocoach.intake

/** Erfassungsweg (Reiter des Mahlzeiten-Tabs). */
enum class InputMode { MANUAL, LIST, PHOTO, DRINKS }

/** Anfangs-Reiter: der Modus der Route, ohne Angabe „Manuell“. */
fun initialMode(routeMode: InputMode?): InputMode = routeMode ?: InputMode.MANUAL
