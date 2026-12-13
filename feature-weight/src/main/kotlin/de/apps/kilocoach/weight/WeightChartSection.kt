// Diese Datei zeigt das Gewichtsdiagramm im Gewicht-Tab: Zeitraum-Umschalter (1 W, 2 W, 4 W, 3 M, Alles) und darunter LineChart mit Rohpunkten
// und Trendlinie, oder einen Platzhaltertext, wenn im Zeitraum keine Messung liegt. Die Daten kommen fertig aus WeightChartState; hier wird nur beschriftet.
// Die Beschreibung für Screenreader nennt Zeitraum, letzte Trendzahl und Anzahl der Messungen.
package de.apps.kilocoach.weight

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.ui.chart.ChartColorRole
import de.apps.kilocoach.ui.chart.ChartSeries
import de.apps.kilocoach.ui.chart.LineChart
import de.apps.kilocoach.ui.chart.SeriesStyle

@Composable
private fun rangeLabel(range: ChartRange): String = stringResource(
    when (range) {
        ChartRange.WEEKS_1 -> R.string.weight_range_1w
        ChartRange.WEEKS_2 -> R.string.weight_range_2w
        ChartRange.WEEKS_4 -> R.string.weight_range_4w
        ChartRange.MONTHS_3 -> R.string.weight_range_3m
        ChartRange.ALL -> R.string.weight_range_all
    },
)

@Composable
fun WeightChartSection(chart: WeightChartState, onRangeSelected: (ChartRange) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ChartRange.entries.forEachIndexed { index, range ->
                SegmentedButton(
                    selected = range == chart.range,
                    onClick = { onRangeSelected(range) },
                    shape = SegmentedButtonDefaults.itemShape(index, ChartRange.entries.size),
                ) { Text(rangeLabel(range), maxLines = 1) }
            }
        }
        if (chart.isEmpty) {
            Text(
                stringResource(R.string.weight_chart_empty),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        } else {
            val description = stringResource(R.string.weight_chart_cd, rangeLabel(chart.range), formatKg(chart.lastTrendKg), chart.measurements)
            val ticks = chart.yAxis.ticks
            val step = if (ticks.size > 1) ticks[1] - ticks[0] else 1.0
            LineChart(
                series = listOf(
                    ChartSeries(chart.raw, SeriesStyle.POINTS, ChartColorRole.SECONDARY),
                    ChartSeries(chart.trend, SeriesStyle.LINE, ChartColorRole.PRIMARY),
                ),
                xRange = chart.xMin..chart.xMax,
                yRange = chart.yAxis.min..chart.yAxis.max,
                xLabel = ::formatChartDay,
                yLabel = { formatChartKg(it, step) },
                contentDescription = description,
                modifier = Modifier.padding(top = 8.dp),
                xTicks = chart.xTicks,
                yTicks = ticks,
            )
        }
    }
}
