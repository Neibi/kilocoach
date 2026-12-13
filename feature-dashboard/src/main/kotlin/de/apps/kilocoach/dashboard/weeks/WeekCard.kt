// Diese Datei zeigt eine Wochenkarte (Zeitraum, ⌀, Summe, „x von n Tagen“) und die gemeinsame Textzeile weekSummaryLine.
// Darunter folgen die Tagesleiste (DayStrip.kt) und die Wochenplaketten als Chips (nur erfüllte, ohne Chip keine Zeile).
// Die Werte kommen fertig als WeekCardState aus WeeksViewModel (WeeksScreen); weekSummaryLine nutzt auch die Karte „Diese Woche“ im DashboardScreen.
// Bei weniger als 3 Tagen steht „zu wenig Daten“ ohne Zahlen, ⌀ und Summe erscheinen sonst immer zusammen ([T7], [T8]).
package de.apps.kilocoach.dashboard.weeks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.apps.kilocoach.dashboard.R
import de.apps.kilocoach.domain.balance.WeekSummary
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.ui.format.formatKcal

/** „⌀ −80 kcal/Tag · Summe −240 kcal · 3 von 3 Tagen“ bzw. „zu wenig Daten · 2 von 3 Tagen“. */
@Composable
fun weekSummaryLine(summary: WeekSummary): String {
    val avg = summary.avgBalance
    val sum = summary.sumBalance
    return if (summary.enoughData && avg != null && sum != null) {
        stringResource(R.string.weeks_line, formatKcal(avg, signed = true), formatKcal(sum, signed = true), summary.closedDays, summary.daysInWeek)
    } else {
        stringResource(R.string.weeks_line_few, summary.closedDays, summary.daysInWeek)
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun WeekCard(state: WeekCardState, onOpenDay: (LogicalDate) -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.weeks_period_kw, state.summary.week.week, formatWeekPeriod(state.from, state.to)),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(weekSummaryLine(state.summary), style = MaterialTheme.typography.bodyMedium)
            DayStrip(state.days, onOpenDay, Modifier.padding(top = 8.dp))
            val badges = state.badges
            if (badges.tended || badges.slightlyNegative || badges.goalDays >= 1) {
                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (badges.tended) WeekChip(stringResource(R.string.weeks_chip_tended))
                    if (badges.slightlyNegative) WeekChip(stringResource(R.string.weeks_chip_slightly_negative))
                    if (badges.goalDays >= 1) WeekChip(stringResource(R.string.weeks_chip_goal_days, badges.goalDays))
                }
            }
        }
    }
}

@Composable
private fun WeekChip(label: String) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
