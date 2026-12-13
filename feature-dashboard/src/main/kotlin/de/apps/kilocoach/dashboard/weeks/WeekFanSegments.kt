// Diese Datei baut die Segmente des Wochenfächers auf Heute: fanFill ist die reine Skalierung der Füllung, fanSegments macht aus den Tageszellen und der Live-Bilanz von heute FanSegment-Werte.
// Die Eingaben kommen aus DashboardUiState.Content (weekCells, balanceKcal, targetDeficit); Farben liefern dayCellColor (DayStrip.kt) und balanceTone (daycheck/BalanceTone.kt).
// DashboardScreen übergibt die Segmente an WeekFan (core-ui). Die Füllung ist reine Darstellung (D-107), keine Fachformel.
package de.apps.kilocoach.dashboard.weeks

import androidx.compose.ui.graphics.Color
import de.apps.kilocoach.dashboard.daycheck.BalanceTone
import de.apps.kilocoach.dashboard.daycheck.balanceTone
import de.apps.kilocoach.ui.components.FanSegment
import de.apps.kilocoach.ui.theme.StatusColors
import kotlin.math.abs

/** Radiale Füllung eines Tages: `clamp(|Bilanz| / (2 × Zieldefizit), 0,15, 1)`; bei Zieldefizit ≤ 0 voll (1). */
fun fanFill(balance: Int, targetDeficit: Int): Float {
    if (targetDeficit <= 0) return 1f
    return (abs(balance).toFloat() / (2f * targetDeficit)).coerceIn(0.15f, 1f)
}

/**
 * 7 Segmente Mo–So: Tage mit Zahl gefüllt in der Farbe der Tagesleiste, offene und künftige Tage nur als Umriss;
 * heute (Zelle [DayCellKind.EMPTY] am Index von [today]) aus der Live-Bilanz, mit Rand, ohne Einträge nur als Umriss.
 * [todayIndex] ist 0 = Montag … 6 = Sonntag, [labels] die Wochentagskürzel.
 */
fun fanSegments(
    cells: List<DayCell>,
    labels: List<String>,
    todayIndex: Int,
    todayBalance: Int,
    todayInvalid: Boolean,
    nothingLogged: Boolean,
    targetDeficit: Int,
    colors: StatusColors,
    neutral: Color,
): List<FanSegment> = cells.map { cell ->
    val label = labels[cell.weekday]
    if (cell.weekday == todayIndex) {
        if (nothingLogged) return@map FanSegment(label, null, 0f, outlined = true, highlighted = true)
        val color = when (balanceTone(todayBalance, todayInvalid)) {
            BalanceTone.DEFICIT -> colors.deficit
            BalanceTone.SURPLUS -> colors.surplus
            BalanceTone.NEUTRAL -> neutral
            BalanceTone.MUTED -> colors.muted
        }
        return@map FanSegment(label, color, fanFill(todayBalance, targetDeficit), outlined = false, highlighted = true)
    }
    when (cell.kind) {
        DayCellKind.EMPTY, DayCellKind.OPEN_PAST -> FanSegment(label, null, 0f, outlined = true, highlighted = false)
        else -> FanSegment(label, dayCellColor(cell.kind, colors, neutral), fanFill(cell.kcal, targetDeficit), outlined = false, highlighted = false)
    }
}
