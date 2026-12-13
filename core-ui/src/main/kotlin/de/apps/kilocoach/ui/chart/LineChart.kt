// Diese Datei zeichnet das generische Liniendiagramm auf einem Compose-Canvas: Gitterlinien, Achsenbeschriftung und beliebig viele Serien
// (Punkte, Linie, gestrichelte Linie). Farben kommen aus MaterialTheme.colorScheme, Beschriftungen als Lambdas vom Aufrufer; es gibt keine Fachbegriffe
// und keine Interaktion. Überlappende x-Beschriftungen werden ausgelassen; die Skalenmathematik steckt in ChartScale.
package de.apps.kilocoach.ui.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.max

private val CHART_HEIGHT = 220.dp
private val POINT_RADIUS = 3.dp
private val LINE_WIDTH = 2.dp
private val LABEL_GAP = 6.dp

/**
 * Liniendiagramm mit festen Achsenbereichen [xRange] und [yRange] (z. B. aus [ChartScale.niceTicks]).
 * Y-Ticks kommen aus [yTicks] (Standard: schöne Ticks des Bereichs), X-Ticks aus [xTicks] (Standard: höchstens 5 gleichmäßige).
 * Die Beschriftung der Achsen liefern [xLabel] und [yLabel]; [contentDescription] ist der Text für Screenreader.
 */
@Composable
fun LineChart(
    series: List<ChartSeries>,
    xRange: ClosedFloatingPointRange<Double>,
    yRange: ClosedFloatingPointRange<Double>,
    xLabel: (Double) -> String,
    yLabel: (Double) -> String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    xTicks: List<Double>? = null,
    yTicks: List<Double>? = null,
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val colors = mapOf(
        ChartColorRole.PRIMARY to MaterialTheme.colorScheme.primary,
        ChartColorRole.SECONDARY to MaterialTheme.colorScheme.secondary,
        ChartColorRole.TERTIARY to MaterialTheme.colorScheme.tertiary,
    )
    val x = ChartScale.safeRange(xRange.start, xRange.endInclusive)
    val y = ChartScale.safeRange(yRange.start, yRange.endInclusive)
    val xs = xTicks ?: ChartScale.niceTicks(x.start, x.endInclusive, 5).ticks.filter { it in x }
    val ys = yTicks ?: ChartScale.niceTicks(y.start, y.endInclusive, 5).ticks.filter { it in y }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(CHART_HEIGHT)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val gap = LABEL_GAP.toPx()
        val yTexts = ys.map { it to measurer.measure(yLabel(it), labelStyle) }
        val xTexts = xs.map { it to measurer.measure(xLabel(it), labelStyle) }
        val left = (yTexts.maxOfOrNull { it.second.size.width } ?: 0) + gap
        val bottom = (xTexts.maxOfOrNull { it.second.size.height } ?: 0) + gap
        val topPad = (yTexts.firstOrNull()?.second?.size?.height ?: 0) / 2f
        val plotLeft = left
        val plotRight = size.width - (xTexts.lastOrNull()?.second?.size?.width ?: 0) / 2f
        val plotTop = topPad
        val plotBottom = size.height - bottom
        val plotW = max(plotRight - plotLeft, 1f)
        val plotH = max(plotBottom - plotTop, 1f)
        fun px(v: Double) = plotLeft + ChartScale.map(v, x.start, x.endInclusive, plotW)
        fun py(v: Double) = plotBottom - ChartScale.map(v, y.start, y.endInclusive, plotH)

        yTexts.forEach { (v, text) ->
            val yy = py(v)
            drawLine(gridColor, Offset(plotLeft, yy), Offset(plotRight, yy), strokeWidth = 1.dp.toPx())
            drawText(text, topLeft = Offset(plotLeft - gap - text.size.width, yy - text.size.height / 2f))
        }
        var lastRight = Float.NEGATIVE_INFINITY
        xTexts.forEach { (v, text) ->
            val xx = px(v)
            drawLine(gridColor, Offset(xx, plotTop), Offset(xx, plotBottom), strokeWidth = 1.dp.toPx())
            val tx = (xx - text.size.width / 2f).coerceIn(0f, size.width - text.size.width)
            if (tx >= lastRight + gap) {
                drawText(text, topLeft = Offset(tx, plotBottom + gap))
                lastRight = tx + text.size.width
            }
        }
        series.forEach { s -> drawSeries(s, colors.getValue(s.colorRole), ::px, ::py) }
    }
}

private fun DrawScope.drawSeries(series: ChartSeries, color: Color, px: (Double) -> Float, py: (Double) -> Float) {
    when (series.style) {
        SeriesStyle.POINTS -> series.points.forEach { drawCircle(color, POINT_RADIUS.toPx(), Offset(px(it.x), py(it.y))) }
        SeriesStyle.LINE, SeriesStyle.LINE_DASHED -> {
            if (series.points.isEmpty()) return
            val path = Path()
            series.points.forEachIndexed { i, p ->
                if (i == 0) path.moveTo(px(p.x), py(p.y)) else path.lineTo(px(p.x), py(p.y))
            }
            val effect = if (series.style == SeriesStyle.LINE_DASHED) PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx())) else null
            if (series.points.size == 1) {
                drawCircle(color, POINT_RADIUS.toPx(), Offset(px(series.points[0].x), py(series.points[0].y)))
            } else {
                drawPath(path, color, style = Stroke(width = LINE_WIDTH.toPx(), pathEffect = effect))
            }
        }
    }
}
