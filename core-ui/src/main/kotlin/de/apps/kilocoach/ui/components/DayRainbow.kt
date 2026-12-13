// Diese Datei zeichnet die Tagesringe der Heute-Seite (Name DayRainbow aus Aufgabe 39): Vollkreis mit Außenring Verbrauch (Grund + Aktivität, zweifarbig) und Innenring Zufuhr auf gemeinsamer Skala, ab 12 Uhr im Uhrzeigersinn.
// Die Werte und die Farbe der Bilanz kommen vom Aufrufer (DashboardScreen in feature-dashboard); die Ringanteile liefert die reine Funktion rainbowSweeps, die Bandfarben LocalGaugeColors (theme/GaugeColors.kt).
// Im Kreis stehen die Bilanz (fett, mit Vorzeichen) und darunter „von <Verbrauch>“; die Farbe trägt nie allein die Aussage, die contentDescription nennt alle Werte.
package de.apps.kilocoach.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.ui.R
import de.apps.kilocoach.ui.format.formatKcal
import de.apps.kilocoach.ui.theme.LocalGaugeColors

/** Anteile am Vollkreis (je 360°), jeweils 0..1: [base] + [activity] = Verbrauchsband, [intake] = Zufuhrband (gemeinsame Skala `max(tdee, intake)`). */
data class RainbowSweeps(val base: Float, val activity: Float, val intake: Float)

/** Reine Geometrie der Ringe; [activity] wird auf 0..[tdee] begrenzt; ohne Verbrauch und ohne Zufuhr gibt es keine Bänder (keine Division). */
fun rainbowSweeps(intake: Int, tdee: Int, activity: Int): RainbowSweeps {
    val tdeePos = tdee.coerceAtLeast(0)
    val intakePos = intake.coerceAtLeast(0)
    val scale = maxOf(tdeePos, intakePos)
    if (scale <= 0) return RainbowSweeps(0f, 0f, 0f)
    val act = activity.coerceIn(0, tdeePos)
    return RainbowSweeps(
        base = (tdeePos - act).toFloat() / scale,
        activity = act.toFloat() / scale,
        intake = intakePos.toFloat() / scale,
    )
}

/** Tagesringe mit der Bilanz im Kreis (fett, in [balanceColor]) und „von [tdeeKcal]“ darunter; [activityKcal] ist der Aktivitätsanteil von [tdeeKcal]. */
@Composable
fun DayRainbow(
    intakeKcal: Int,
    tdeeKcal: Int,
    activityKcal: Int,
    balanceKcal: Int,
    balanceColor: Color,
    modifier: Modifier = Modifier,
) {
    val sweeps = rainbowSweeps(intakeKcal, tdeeKcal, activityKcal)
    val colors = LocalGaugeColors.current
    val track = MaterialTheme.colorScheme.surfaceVariant
    val description = stringResource(
        R.string.day_rainbow_description,
        formatKcal(balanceKcal, signed = true),
        formatKcal(intakeKcal),
        formatKcal(tdeeKcal),
        formatKcal(activityKcal),
    )
    Box(
        modifier.fillMaxWidth().aspectRatio(1f).semantics(mergeDescendants = true) { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).clearAndSetSemantics { }) {
            val band = size.width * 0.08f
            val gap = band * 0.25f
            val outer = band / 2 // Mittellinie des Außenrings, Abstand vom Rand
            val inner = band + gap + band / 2
            band(track, 0f, 1f, outer, band)
            band(track, 0f, 1f, inner, band)
            val outerRound = sweeps.base + sweeps.activity < 0.999f // geschlossener Ring ohne runde Enden (wie BalanceRing)
            band(colors.base, 0f, sweeps.base, outer, band, outerRound)
            band(colors.activity, sweeps.base, sweeps.activity, outer, band, outerRound)
            band(colors.intake, 0f, sweeps.intake, inner, band, sweeps.intake < 0.999f)
        }
        // Innenraum: Bilanz in titleLarge wie die Wochenzahl, „von …“ in bodySmall wie die Unterzeile des Fächers (Nutzerwunsch B16).
        Column(Modifier.padding(horizontal = 24.dp).clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                formatKcal(balanceKcal, signed = true, includeUnit = false),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = balanceColor,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.day_rings_of, formatKcal(tdeeKcal, includeUnit = false)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Zeichnet ein Stück ([from]..[from]+[length], Anteile von 360° ab 12 Uhr) des Rings, dessen Mittellinie [inset] vom Rand liegt; [round] = runde Enden bei offenem Ring. */
private fun DrawScope.band(color: Color, from: Float, length: Float, inset: Float, width: Float, round: Boolean = false) {
    if (length <= 0f) return
    val diameter = size.width - 2 * inset
    drawArc(
        color = color,
        startAngle = -90f + 360f * from,
        sweepAngle = 360f * length,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = Size(diameter, diameter),
        style = Stroke(width, cap = if (round) StrokeCap.Round else StrokeCap.Butt),
    )
}
