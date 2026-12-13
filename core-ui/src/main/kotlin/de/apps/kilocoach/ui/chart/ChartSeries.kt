// Diese Datei beschreibt die Daten des Liniendiagramms (LineChart): Punkte mit Zahlenwerten, Darstellungsstil und eine Farbrolle.
// Sie ist fachlogikfrei; welche Zahl was bedeutet (Epoch-Tage, kg, kcal), entscheidet allein der Aufrufer über die Beschriftungs-Lambdas.
// Die Farbrolle wird erst im Composable auf MaterialTheme.colorScheme abgebildet, damit hell und dunkel stimmen.
package de.apps.kilocoach.ui.chart

/** Ein Punkt im Diagramm in Datenkoordinaten. */
data class ChartPoint(val x: Double, val y: Double)

/** Darstellung einer Serie: einzelne Punkte, durchgezogene Linie oder gestrichelte Linie. */
enum class SeriesStyle { POINTS, LINE, LINE_DASHED }

/** Farbrolle einer Serie; sie wird im Diagramm auf das Farbschema des Themes abgebildet. */
enum class ChartColorRole { PRIMARY, SECONDARY, TERTIARY }

/** Eine Serie; [points] sollten nach `x` aufsteigend sortiert sein (wichtig für Linien). */
data class ChartSeries(val points: List<ChartPoint>, val style: SeriesStyle, val colorRole: ChartColorRole = ChartColorRole.PRIMARY)
