// Diese Datei zeichnet den Wochenfächer der Heute-Seite: Halbkreis aus 7 gleich großen Segmenten Mo–So, je Segment radiale Füllung in Tagesfarbe oder nur ein Umriss (offen/künftig), heute mit Rand.
// Die Segmente (Farbe, Füllung, Beschriftung) baut der Aufrufer (DashboardScreen in feature-dashboard) aus den Tageszellen; die reine Funktion fanWedges liefert die Winkel.
// Unter dem Bogen stehen die Mitte (z. B. „⌀ −320“) und eine Zeile; die Farbe trägt nie allein die Aussage, die contentDescription liefert der Aufrufer.
package de.apps.kilocoach.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ein Segment des Fächers: [label] = Wochentag, [fill] = radialer Füllanteil 0..1 (von innen nach außen),
 * [color] = Füllfarbe (`null` oder [outlined] = nur Umriss), [highlighted] = Rand für heute.
 */
@Immutable
data class FanSegment(val label: String, val color: Color?, val fill: Float, val outlined: Boolean, val highlighted: Boolean)

/** Start- und Sweep-Winkel (Grad, Compose-Zählung: 180° = links, im Uhrzeigersinn) eines Segments. */
data class FanWedge(val startAngle: Float, val sweepAngle: Float)

/** Teilt den oberen Halbkreis in [count] gleiche Segmente von links nach rechts mit [gapDegrees] Lücke dazwischen. */
fun fanWedges(count: Int, gapDegrees: Float = 2f): List<FanWedge> {
    if (count <= 0) return emptyList()
    val slot = 180f / count
    val sweep = (slot - gapDegrees).coerceAtLeast(0f)
    return List(count) { FanWedge(180f + slot * it + (slot - sweep) / 2, sweep) }
}

/** Wochenfächer; [centerText] groß und fett unter dem Bogen, [subText] klein darunter. */
@Composable
fun WeekFan(
    segments: List<FanSegment>,
    centerText: String,
    subText: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val outline = MaterialTheme.colorScheme.outline
    val rim = MaterialTheme.colorScheme.onSurface
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val track = MaterialTheme.colorScheme.surfaceVariant
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = labelColor)
    val measurer = rememberTextMeasurer()
    val wedges = fanWedges(segments.size)
    Column(
        modifier.semantics(mergeDescendants = true) { this.contentDescription = contentDescription },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(2f).clearAndSetSemantics { }) {
            val pad = 20.dp.toPx()
            val outer = size.width / 2 - pad
            val inner = outer * 0.42f
            val center = Offset(size.width / 2, size.height - 3.dp.toPx())
            val hairline = 1.dp.toPx()
            segments.forEachIndexed { i, seg ->
                val wedge = wedges[i]
                val full = wedgePath(center, inner, outer, wedge)
                drawPath(full, track.copy(alpha = 0.5f), style = Fill)
                val color = seg.color
                if (color != null && !seg.outlined && seg.fill > 0f) {
                    val top = inner + (outer - inner) * seg.fill.coerceIn(0f, 1f)
                    drawPath(wedgePath(center, inner, top, wedge), color, style = Fill)
                }
                drawPath(full, outline, style = Stroke(hairline))
                if (seg.highlighted) drawPath(full, rim, style = Stroke(hairline * 3))
                val mid = Math.toRadians((wedge.startAngle + wedge.sweepAngle / 2).toDouble())
                val labelRadius = outer + pad * 0.5f
                val layout = measurer.measure(seg.label, labelStyle.let { if (seg.highlighted) it.copy(fontWeight = FontWeight.Bold) else it })
                drawText(
                    layout,
                    topLeft = Offset(
                        center.x + labelRadius * cos(mid).toFloat() - layout.size.width / 2,
                        center.y + labelRadius * sin(mid).toFloat() - layout.size.height / 2,
                    ),
                )
            }
        }
        Text(
            centerText,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics { },
        )
        Text(
            subText,
            style = MaterialTheme.typography.bodySmall,
            color = labelColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

/** Ringsektor zwischen den Radien [inner] und [outer] um [center] im Winkelbereich von [wedge]. */
private fun DrawScope.wedgePath(center: Offset, inner: Float, outer: Float, wedge: FanWedge): Path = Path().apply {
    arcTo(Rect(center, outer), wedge.startAngle, wedge.sweepAngle, true)
    arcTo(Rect(center, inner), wedge.startAngle + wedge.sweepAngle, -wedge.sweepAngle, false)
    close()
}
