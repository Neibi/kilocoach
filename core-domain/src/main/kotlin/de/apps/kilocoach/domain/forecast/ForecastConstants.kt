// Diese Datei enthält die Konstanten der Gewichtsprognose: Fensterlänge und Mindestanzahl Tage der Ist-Prognose.
// Die 7700 kcal pro kg stehen nicht hier, sondern einmalig in EnergyConstants.KCAL_PER_KG.
// Genutzt werden die Werte von Forecast ([G5], D-21).
package de.apps.kilocoach.domain.forecast

/** Länge des Fensters der Ist-Prognose in Tagen (die 28 Tage vor heute, D-21). */
const val FORECAST_WINDOW_DAYS = 28

/** Mindestanzahl abgeschlossener Tage im Fenster, ab der eine Ist-Prognose entsteht (D-21). */
const val FORECAST_MIN_DAYS = 7
