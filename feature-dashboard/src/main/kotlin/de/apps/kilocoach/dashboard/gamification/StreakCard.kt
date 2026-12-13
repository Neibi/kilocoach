// Diese Datei zeigt die Dashboard-Karte „Streak“ (D-107): Flamme mit Zahl, Fortschrittsbalken mit Zielflagge, Punktkette Mo–So der laufenden Woche und genau eine Textzeile.
// Der StreakCardState (StreakCardState.kt) liefert Zahl, Marken, Kette und Zeile; Texte kommen aus strings.xml (Präfix dashboard_streak_), Punktfarben aus weeks/dayCellColor (StatusColors, core-ui).
// DashboardScreen setzt die Karte unter die Bögen und übergibt onOpenDay: offene Punkte und die Zeile (Nachtrag bzw. Gestern) öffnen den Tagescheck. Die Grafik trägt eine zusammenfassende contentDescription.
package de.apps.kilocoach.dashboard.gamification

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.dashboard.R
import de.apps.kilocoach.dashboard.weeks.DayCellKind
import de.apps.kilocoach.dashboard.weeks.dayCellColor
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.ui.format.formatKcal
import de.apps.kilocoach.ui.theme.LocalStatusColors
import java.util.Locale

private val DOT_SIZE = 14.dp

@Composable
fun StreakCard(state: StreakCardState, onOpenDay: (LogicalDate) -> Unit, modifier: Modifier = Modifier) {
    val days = pluralStringResource(R.plurals.dashboard_streak_days, state.days, state.days)
    val description = stringResource(
        R.string.dashboard_streak_description,
        days,
        pluralStringResource(R.plurals.dashboard_streak_days, state.milestoneNext, state.milestoneNext),
    )
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.dashboard_streak_title), style = MaterialTheme.typography.titleMedium)
            Column(
                Modifier.semantics(mergeDescendants = true) { contentDescription = description },
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_streak_flame),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        state.days.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        pluralStringResource(R.plurals.dashboard_streak_days_unit, state.days),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.showWeekTendedBadge) Chip(stringResource(R.string.dashboard_streak_chip_week_tended))
                }
                MilestoneBar(state)
            }
            DotChain(state.chain, onOpenDay)
            StreakLine(state.line)
        }
    }
}

@Composable
private fun MilestoneBar(state: StreakCardState) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            state.milestonePrev.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        LinearProgressIndicator(
            progress = { state.progress },
            modifier = Modifier.weight(1f).heightIn(min = 8.dp),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Icon(
            painterResource(R.drawable.ic_streak_flag),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            state.milestoneNext.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun DotChain(chain: List<ChainDot>, onOpenDay: (LogicalDate) -> Unit) {
    val colors = LocalStatusColors.current
    val neutral = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.onSurfaceVariant
    val faint = MaterialTheme.colorScheme.outlineVariant
    val shortNames = stringArrayResource(R.array.weeks_weekdays_short)
    val longNames = stringArrayResource(R.array.weeks_weekdays_long)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        chain.forEach { dot ->
            val weekday = dot.date.value.dayOfWeek.value - 1
            val open = dot.phase == ChainPhase.PAST && dot.kind == DayCellKind.OPEN_PAST
            val dashed = open || dot.phase == ChainPhase.BEFORE_START
            val future = dot.phase == ChainPhase.FUTURE
            val description = when {
                dot.isToday -> stringResource(R.string.dashboard_streak_dot_today)
                open -> stringResource(R.string.dashboard_streak_dot_open, longNames[weekday])
                else -> longNames[weekday]
            }
            val click = if (dot.phase == ChainPhase.PAST || dot.phase == ChainPhase.TODAY) Modifier.clickable { onOpenDay(dot.date) } else Modifier
            Column(
                Modifier.then(click).heightIn(min = 48.dp).padding(horizontal = 4.dp).clearAndSetSemantics { contentDescription = description },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val fill = dayCellColor(dot.kind, colors, neutral)
                Canvas(Modifier.size(DOT_SIZE)) {
                    val stroke = 2.dp.toPx()
                    when {
                        dot.isToday -> drawCircle(outline, radius = (size.minDimension - stroke) / 2, style = Stroke(stroke))
                        future -> drawCircle(faint, radius = (size.minDimension - stroke) / 2, style = Stroke(stroke))
                        dashed -> drawCircle(
                            outline,
                            radius = (size.minDimension - stroke) / 2,
                            style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))),
                        )
                        else -> drawCircle(fill)
                    }
                }
                Text(
                    shortNames[weekday],
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StreakLine(text: StreakText) {
    val variants = stringArrayResource(arrayFor(text.situation))
    val template = variants[pickVariant(text.seed, variants.size)]
    val argument = when (text.situation.arg) {
        StreakArg.NONE -> ""
        StreakArg.KCAL -> formatKcal(text.number ?: 0, signed = true)
        StreakArg.DAYS -> {
            val days = text.number ?: 0
            if (text.situation == StreakSituation.WAITING) {
                pluralStringResource(R.plurals.dashboard_streak_days_dative, days, days)
            } else {
                pluralStringResource(R.plurals.dashboard_streak_days, days, days)
            }
        }
    }
    Text(
        text = String.format(Locale.GERMANY, template, argument),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Chip(label: String) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Array je Situation; Namen und Anzahl stehen in strings.xml (`dashboard_streak_<key>`). */
private fun arrayFor(situation: StreakSituation): Int = when (situation) {
    StreakSituation.RUNNING -> R.array.dashboard_streak_running
    StreakSituation.RUNNING_ONE -> R.array.dashboard_streak_running_one
    StreakSituation.WAITING -> R.array.dashboard_streak_waiting
    StreakSituation.FRESH -> R.array.dashboard_streak_fresh
    StreakSituation.GOAL -> R.array.dashboard_streak_goal
    StreakSituation.SLIGHT_DEFICIT -> R.array.dashboard_streak_slight_deficit
    StreakSituation.BALANCED -> R.array.dashboard_streak_balanced
    StreakSituation.SURPLUS -> R.array.dashboard_streak_surplus
    StreakSituation.VERY_LARGE_DEFICIT -> R.array.dashboard_streak_very_large_deficit
    StreakSituation.INVALID -> R.array.dashboard_streak_invalid
    StreakSituation.SMALL_SURPLUS -> R.array.dashboard_streak_small_surplus
}
