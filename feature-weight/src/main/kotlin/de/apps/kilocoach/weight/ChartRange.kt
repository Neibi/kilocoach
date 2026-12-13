// Diese Datei definiert die Zeiträume des Gewichtsdiagramms (1, 2, 4 Wochen, 3 Monate, alles) und berechnet deren Starttag aus „heute“.
// Reine Funktion ohne Android-Bezug; sie wird von WeightChartData (Datenaufbereitung) genutzt und hat die Anzeige-Labels im Composable WeightChartSection.
package de.apps.kilocoach.weight

import de.apps.kilocoach.domain.time.LogicalDate

enum class ChartRange { WEEKS_1, WEEKS_2, WEEKS_4, MONTHS_3, ALL }

/** Erster angezeigter Tag: heute minus 1/2/4 Wochen bzw. 3 Monate; `ALL` ist die erste Messung ([firstDate]), ohne Messung heute. */
fun startDate(range: ChartRange, today: LogicalDate, firstDate: LogicalDate?): LogicalDate = when (range) {
    ChartRange.WEEKS_1 -> LogicalDate(today.value.minusWeeks(1))
    ChartRange.WEEKS_2 -> LogicalDate(today.value.minusWeeks(2))
    ChartRange.WEEKS_4 -> LogicalDate(today.value.minusWeeks(4))
    ChartRange.MONTHS_3 -> LogicalDate(today.value.minusMonths(3))
    ChartRange.ALL -> firstDate ?: today
}
