// Diese Datei enthält die @Preview-Funktionen für das Liniendiagramm in Android Studio: ein einzelner Punkt und 12 Wochen Daten,
// jeweils hell, dunkel und mit großer Schrift (fontScale 1,5). Sie dient nur der Sichtprüfung und wird in der App nicht verwendet.
package de.apps.kilocoach.ui.chart

import android.content.res.Configuration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import de.apps.kilocoach.ui.theme.KilocoachTheme
import kotlin.math.sin

private fun label(v: Double) = "T${v.toInt()}"

private fun yText(v: Double) = String.format(java.util.Locale.GERMANY, "%.0f", v)

@Composable
private fun PreviewFrame(series: List<ChartSeries>, xRange: ClosedFloatingPointRange<Double>, y: NiceAxis, xTicks: List<Double>?) {
    KilocoachTheme {
        Surface {
            LineChart(series, xRange, y.min..y.max, ::label, ::yText, "Beispieldiagramm", xTicks = xTicks, yTicks = y.ticks)
        }
    }
}

@Preview(name = "1 Punkt hell", showBackground = true)
@Preview(name = "1 Punkt dunkel", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "1 Punkt Schrift 1,5", fontScale = 1.5f, showBackground = true)
@Composable
private fun ChartOnePointPreview() {
    val points = listOf(ChartPoint(7.0, 80.0))
    PreviewFrame(listOf(ChartSeries(points, SeriesStyle.POINTS)), 0.0..7.0, ChartScale.niceTicks(80.0, 80.0, 5), listOf(0.0, 7.0))
}

@Preview(name = "12 Wochen hell", showBackground = true)
@Preview(name = "12 Wochen dunkel", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "12 Wochen Schrift 1,5", fontScale = 1.5f, showBackground = true)
@Composable
private fun ChartTwelveWeeksPreview() {
    val raw = (0..84 step 3).map { ChartPoint(it.toDouble(), 86.0 - it * 0.06 + sin(it * 0.9) * 0.6) }
    val trend = (0..84).map { ChartPoint(it.toDouble(), 86.0 - it * 0.06) }
    val series = listOf(
        ChartSeries(raw, SeriesStyle.POINTS, ChartColorRole.SECONDARY),
        ChartSeries(trend, SeriesStyle.LINE, ChartColorRole.PRIMARY),
        ChartSeries(listOf(ChartPoint(0.0, 85.0), ChartPoint(84.0, 80.0)), SeriesStyle.LINE_DASHED, ChartColorRole.TERTIARY),
    )
    val axis = ChartScale.niceTicks(79.0, 87.0, 5)
    PreviewFrame(series, 0.0..84.0, axis, listOf(0.0, 21.0, 42.0, 63.0, 84.0))
}
