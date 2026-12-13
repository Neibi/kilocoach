// Diese Datei zeigt die Tagesleiste Mo–So einer Wochenkarte: je Zelle Wochentag und kcal (ohne Einheit, farbig; Nutzerwunsch nach dem Test von B12: keine Pfeile), Aussehen laut docs/gamification.md 3.2.
// Die DayCell-Liste kommt aus WeekCardState (WeeksUiState.kt, buildWeeksState); Farben liefern die StatusColors aus core-ui (dayCellColor, auch vom Wochenfächer in WeekFanSegments.kt genutzt), Texte strings.xml (Präfix weeks_cell_).
// WeekCard setzt die Leiste ein; der Tipp auf einen antippbaren Tag ruft onOpenDay (DashboardGraph.kt, Tagescheck). Farbe trägt nie allein: Vorzeichen, „·“, „!“ und contentDescription tragen die Aussage.
package de.apps.kilocoach.dashboard.weeks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.dashboard.R
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.ui.format.formatKcal
import de.apps.kilocoach.ui.theme.LocalStatusColors
import de.apps.kilocoach.ui.theme.StatusColors
import kotlin.math.abs

@Composable
fun DayStrip(days: List<DayCell>, onOpenDay: (LogicalDate) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        days.forEach { cell -> DayCellView(cell, onOpenDay, Modifier.weight(1f)) }
    }
}

/** Farbe einer Zelle (gemeinsam für die Tagesleiste und den Wochenfächer auf Heute); [neutral] ist die Textfarbe für leer und ±0. */
fun dayCellColor(kind: DayCellKind, colors: StatusColors, neutral: Color): Color = when (kind) {
    DayCellKind.EMPTY, DayCellKind.BALANCED -> neutral
    DayCellKind.OPEN_PAST, DayCellKind.VERY_LARGE_DEFICIT, DayCellKind.INVALID -> colors.muted
    DayCellKind.DEFICIT -> colors.deficit
    DayCellKind.SURPLUS -> colors.surplus
}

@Composable
private fun DayCellView(cell: DayCell, onOpenDay: (LogicalDate) -> Unit, modifier: Modifier) {
    val colors = LocalStatusColors.current
    val short = stringArrayResource(R.array.weeks_weekdays_short)[cell.weekday]
    val long = stringArrayResource(R.array.weeks_weekdays_long)[cell.weekday]
    val value = formatKcal(cell.kcal, signed = true, includeUnit = false)
    val spoken = formatKcal(abs(cell.kcal))
    val description = when (cell.kind) {
        DayCellKind.EMPTY -> long
        DayCellKind.OPEN_PAST -> stringResource(R.string.weeks_cell_open, long)
        DayCellKind.BALANCED -> stringResource(R.string.weeks_cell_balanced, long)
        DayCellKind.DEFICIT -> stringResource(R.string.weeks_cell_deficit, long, spoken)
        DayCellKind.SURPLUS -> stringResource(R.string.weeks_cell_surplus, long, spoken)
        DayCellKind.VERY_LARGE_DEFICIT -> stringResource(R.string.weeks_cell_very_large_deficit, long, spoken)
        DayCellKind.INVALID -> stringResource(R.string.weeks_cell_invalid, long)
    }
    val color = dayCellColor(cell.kind, colors, LocalContentColor.current)
    val number = when (cell.kind) {
        DayCellKind.EMPTY -> ""
        DayCellKind.OPEN_PAST -> "·"
        DayCellKind.BALANCED -> stringResource(R.string.weeks_cell_balanced_text)
        DayCellKind.DEFICIT, DayCellKind.SURPLUS, DayCellKind.VERY_LARGE_DEFICIT -> value
        DayCellKind.INVALID -> "$value!"
    }
    val click = if (cell.tappable) Modifier.clickable(onClickLabel = stringResource(R.string.weeks_cell_open_day)) { onOpenDay(cell.date) } else Modifier
    Column(
        modifier.then(click).heightIn(min = 48.dp).padding(vertical = 4.dp).clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(short, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            number,
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
        )
    }
}
