// Diese Datei bereitet die Daten des Gewichtsdiagramms als reine Funktion auf: Rohmessungen im Zeitraum als Punkte, die Trendlinie aus
// WeightTrend.series (Reihe über die ganze Historie, dann auf den Zeitraum gefiltert, am linken Rand ergänzt über trendAt), Y-Achse über ChartScale
// und höchstens fünf X-Ticks. WeightViewModel ruft sie auf, WeightChartSection zeigt das Ergebnis; es gibt keine eigene Trendformel.
package de.apps.kilocoach.weight

import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.TrendPoint
import de.apps.kilocoach.domain.weight.WeightMeasurement
import de.apps.kilocoach.domain.weight.WeightTrend
import de.apps.kilocoach.ui.chart.ChartPoint
import de.apps.kilocoach.ui.chart.ChartScale
import de.apps.kilocoach.ui.chart.NiceAxis
import kotlin.math.ceil

private const val MAX_X_LABELS = 5

/**
 * Zustand des Diagramms. [measurements] ist die Zahl der Messungen im Zeitraum (0 = Platzhalter statt Diagramm).
 * [xMin]..[xMax] sind Epoch-Tage (immer Breite > 0), [yAxis] kommt aus den sichtbaren Werten, [lastTrendKg] ist der Trend von heute.
 */
data class WeightChartState(
    val range: ChartRange,
    val measurements: Int = 0,
    val raw: List<ChartPoint> = emptyList(),
    val trend: List<ChartPoint> = emptyList(),
    val xMin: Double = 0.0,
    val xMax: Double = 1.0,
    val xTicks: List<Double> = emptyList(),
    val yAxis: NiceAxis = NiceAxis(listOf(79.0, 80.0, 81.0), 79.0, 81.0),
    val lastTrendKg: Double? = null,
) {
    val isEmpty: Boolean get() = measurements == 0
}

private fun LogicalDate.epochDay(): Double = value.toEpochDay().toDouble()

/** Gleichmäßige Tage von [from] bis [to] (rechts bei [to] verankert), höchstens [MAX_X_LABELS] Stück, aufsteigend. */
fun chartXTicks(from: LogicalDate, to: LogicalDate): List<Double> {
    val span = to.value.toEpochDay() - from.value.toEpochDay()
    if (span <= 0) return listOf(to.epochDay())
    val step = ceil(span.toDouble() / (MAX_X_LABELS - 1)).toLong()
    return generateSequence(to.value.toEpochDay()) { it - step }
        .takeWhile { it >= from.value.toEpochDay() }
        .map { it.toDouble() }
        .toList()
        .reversed()
}

fun buildWeightChart(range: ChartRange, today: LogicalDate, measurements: List<WeightMeasurement>): WeightChartState {
    val start = startDate(range, today, measurements.minOfOrNull { it.logicalDate })
    val inRange = measurements.filter { it.logicalDate in start..today }.sortedBy { it.timestamp }
    val series = WeightTrend.series(measurements)
    val lastTrend = WeightTrend.trendAt(today, series)
    if (inRange.isEmpty()) return WeightChartState(range, lastTrendKg = lastTrend)

    val trendInRange = series.filter { it.date in start..today }
    val leading = series.firstOrNull()?.takeIf { it.date < start }?.let {
        WeightTrend.trendAt(start, series)?.let { kg -> TrendPoint(start, kg) }
    }
    val trendPoints = (listOfNotNull(leading) + trendInRange).map { ChartPoint(it.date.epochDay(), it.trendKg) }
    val rawPoints = inRange.map { ChartPoint(it.logicalDate.epochDay(), it.kg) }
    val ys = (rawPoints + trendPoints).map { it.y }
    val xs = ChartScale.safeRange(start.epochDay(), today.epochDay())
    return WeightChartState(
        range = range,
        measurements = inRange.size,
        raw = rawPoints,
        trend = trendPoints,
        xMin = xs.start,
        xMax = xs.endInclusive,
        xTicks = chartXTicks(start, today),
        yAxis = ChartScale.niceTicks(ys.min(), ys.max(), 5),
        lastTrendKg = lastTrend,
    )
}
