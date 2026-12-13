// Diese Datei zeichnet den Bilanzring des Tagescheck: Füllung = Zufuhr/Verbrauch, darüber ein zweiter Bogen für den Überschuss, in der Mitte die Bilanz.
// Die Werte und die Farbe der Bilanz kommen vom Aufrufer (DayCheckScreen in feature-dashboard); die Bogenanteile liefert die reine Funktion ringSweeps.
// Farben stammen aus MaterialTheme und LocalStatusColors (theme/StatusColors.kt); das Vorzeichen trägt die Aussage, die Farbe nie allein.
package de.apps.kilocoach.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.ui.R
import de.apps.kilocoach.ui.format.formatKcal
import de.apps.kilocoach.ui.theme.LocalGaugeColors
import de.apps.kilocoach.ui.theme.LocalStatusColors

/** Anteile der beiden Bögen, jeweils 0..1: [first] = Zufuhr/Verbrauch (höchstens 1), [second] = Überschuss über 100 % (höchstens 1). */
data class RingSweeps(val first: Float, val second: Float)

/** Reine Geometrie des Rings; bei [tdee] <= 0 oder negativer [intake] gibt es keine Bögen (keine Division). */
fun ringSweeps(intake: Int, tdee: Int): RingSweeps {
    if (tdee <= 0 || intake <= 0) return RingSweeps(0f, 0f)
    val ratio = intake.toDouble() / tdee
    return RingSweeps(ratio.coerceAtMost(1.0).toFloat(), (ratio - 1.0).coerceIn(0.0, 1.0).toFloat())
}

/** Ring mit der Bilanz in der Mitte (groß, fett, in [balanceColor]); [intakeKcal] und [tdeeKcal] bestimmen die Bögen. */
@Composable
fun BalanceRing(
    intakeKcal: Int,
    tdeeKcal: Int,
    balanceKcal: Int,
    balanceColor: Color,
    modifier: Modifier = Modifier,
) {
    val sweeps = ringSweeps(intakeKcal, tdeeKcal)
    val track = MaterialTheme.colorScheme.surfaceVariant
    val primary = LocalGaugeColors.current.intake // Zufuhr in derselben Farbe wie das Zufuhrband auf „Heute“ (DayRainbow)
    val surplus = LocalStatusColors.current.surplus
    val description = stringResource(
        R.string.balance_ring_description,
        formatKcal(balanceKcal, signed = true),
        formatKcal(intakeKcal, includeUnit = false),
        formatKcal(tdeeKcal),
    )
    Box(
        modifier.aspectRatio(1f).semantics(mergeDescendants = true) { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val width = size.minDimension * 0.10f
            val thin = width * 0.6f
            val c1 = width / 2
            val c2 = width + width * 0.2f + thin / 2 // zweiter Bogen innen versetzt
            drawArc(track, 0f, 360f, false, topLeft = origin(c1), size = arcSize(c1), style = Stroke(width))
            if (sweeps.first > 0f) {
                drawArc(
                    primary, -90f, 360f * sweeps.first, false,
                    topLeft = origin(c1), size = arcSize(c1), style = Stroke(width, cap = StrokeCap.Round),
                )
            }
            if (sweeps.second > 0f) {
                drawArc(
                    surplus, -90f, 360f * sweeps.second, false,
                    topLeft = origin(c2), size = arcSize(c2), style = Stroke(thin, cap = StrokeCap.Round),
                )
            }
        }
        Column(
            Modifier.padding(horizontal = 24.dp).clearAndSetSemantics { },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = buildAnnotatedString {
                    append(formatKcal(balanceKcal, signed = true, includeUnit = false))
                    withStyle(SpanStyle(fontSize = MaterialTheme.typography.titleSmall.fontSize)) {
                        append(" ")
                        append(stringResource(R.string.balance_ring_unit))
                    }
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = balanceColor,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.balance_ring_unit_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** Linke obere Ecke eines Bogens, dessen Mittellinie [c] vom Rand des quadratischen Bereichs entfernt liegt. */
private fun DrawScope.origin(c: Float) = Offset((size.width - size.minDimension) / 2 + c, (size.height - size.minDimension) / 2 + c)

private fun DrawScope.arcSize(c: Float) = Size(size.minDimension - 2 * c, size.minDimension - 2 * c)
