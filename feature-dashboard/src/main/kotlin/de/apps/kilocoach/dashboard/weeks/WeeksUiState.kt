// Diese Datei definiert WeeksUiState, WeeksEvent und die reine Mapper-Funktion buildWeeksState samt Zeitraum-Text formatWeekPeriod.
// Die Eingaben sind WeekSummary-Liste und CumulativeSummary aus ObserveWeekSummaries/ObserveCumulative, die DaySummary-Liste aus ObserveDaySummaries (core-domain) sowie Starttag und heute;
// hier wird nichts gerechnet, nur sortiert (neueste Woche zuerst), der Zeitraum gekürzt und je Tag ein DayCell (Zellzustand als Enum plus Zahl) aus AchievementRules.category
// sowie die Wochenplaketten aus AchievementRules.weekBadges übernommen. WeeksViewModel erzeugt den Zustand, WeeksScreen/WeekCard/DayStrip zeigen ihn an (Texte und Farben löst erst das Composable auf).
// buildDayCells (und pastDayKind für die Streak-Kette, D-107) nutzt auch buildDashboardState (DashboardUiState.kt) für den Wochenfächer auf der Heute-Seite.
package de.apps.kilocoach.dashboard.weeks

import de.apps.kilocoach.domain.balance.CumulativeSummary
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.balance.WeekSummary
import de.apps.kilocoach.domain.gamification.AchievementRules
import de.apps.kilocoach.domain.gamification.DayCategory
import de.apps.kilocoach.domain.gamification.WeekBadges
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalWeek
import java.util.Locale

/** Darstellung einer Zelle der Tagesleiste (docs/gamification.md 3.2). */
enum class DayCellKind {
    /** Heute, Zukunft, Tag vor dem Starttag: nichts anzeigen. */
    EMPTY,

    /** Vergangener Tag ab Starttag ohne Eintrag: „·“. */
    OPEN_PAST,

    /** `balance = 0`: „±0“ ohne Pfeil. */
    BALANCED,

    /** `−500 ≤ balance < 0`: grüne Zahl. */
    DEFICIT,

    /** `balance > 0`: rote Zahl mit +. */
    SURPLUS,

    /** `balance < −500`: graue Zahl. */
    VERY_LARGE_DEFICIT,

    /** UNGÜLTIG: graue Zahl mit „!“. */
    INVALID,
}

/**
 * Eine Zelle der Tagesleiste: [kcal] ist die Bilanz (nur bei Zuständen mit Zahl relevant, sonst 0);
 * [tappable] gilt vom Starttag bis gestern. [weekday] 0 = Montag … 6 = Sonntag.
 */
data class DayCell(val date: LogicalDate, val weekday: Int, val kind: DayCellKind, val kcal: Int, val tappable: Boolean)

/** Eine Wochenkarte: [summary] unverändert aus dem WeekAggregator, [from]..[to] der angezeigte Zeitraum (Teilwochen gekürzt, D-24); [days] Mo–So, [badges] Wochenplaketten (2.7). */
data class WeekCardState(
    val summary: WeekSummary,
    val from: LogicalDate,
    val to: LogicalDate,
    val days: List<DayCell>,
    val badges: WeekBadges,
)

/** Zustand der Wochenauswertung. */
sealed interface WeeksUiState {
    /** Noch keine Daten bzw. kein Starttag (z. B. ohne Profil). */
    data object Loading : WeeksUiState

    /** [weeks] neueste zuerst; [cumulative] mit `closedDays == 0` heißt „Noch keine abgeschlossenen Tage“. */
    data class Content(val cumulative: CumulativeSummary, val weeks: List<WeekCardState>) : WeeksUiState
}

/** Ereignisse des Screens. */
sealed interface WeeksEvent {
    data object Back : WeeksEvent
}

/** Baut den Zustand; [weeks] kommt aufsteigend aus ObserveWeekSummaries, [daySummaries] aus ObserveDaySummaries (Starttag..heute). Zeitraum: erste Woche ab [startDate], laufende bis [today]. */
fun buildWeeksState(
    weeks: List<WeekSummary>,
    cumulative: CumulativeSummary,
    startDate: LogicalDate,
    today: LogicalDate,
    daySummaries: List<DaySummary>,
): WeeksUiState.Content {
    val byDate = daySummaries.associateBy { it.date }
    return WeeksUiState.Content(
    cumulative = cumulative,
    weeks = weeks.asReversed().map { week ->
        val first = LogicalWeek.firstDay(week.week)
        val last = LogicalWeek.lastDay(week.week)
        WeekCardState(
            summary = week,
            from = maxOf(first, startDate),
            to = minOf(last, today),
            days = buildDayCells(first, byDate, startDate, today),
            badges = AchievementRules.weekBadges(daySummaries, week, startDate, today),
        )
    },
    )
}

/** 7 Zellen Mo–So der Woche ab [monday]; Tage vor [startDate], heute und Zukunft sind leer und nicht antippbar. */
internal fun buildDayCells(monday: LogicalDate, byDate: Map<LogicalDate, DaySummary>, startDate: LogicalDate, today: LogicalDate): List<DayCell> =
    (0..6).map { i ->
        val date = monday.plusDays(i.toLong())
        val past = date >= startDate && date < today
        val summary = byDate[date]
        if (!past) return@map DayCell(date, i, DayCellKind.EMPTY, 0, tappable = false)
        val kind = pastDayKind(summary)
        DayCell(date, i, kind, if (kind == DayCellKind.OPEN_PAST) 0 else summary?.balance ?: 0, tappable = true)
    }

/** Zellart eines vergangenen Tages ab Starttag: `null` (kein Eintrag bzw. OFFEN) = [DayCellKind.OPEN_PAST]; auch von der Streak-Kette genutzt (D-107). */
internal fun pastDayKind(summary: DaySummary?): DayCellKind = when (summary?.let(AchievementRules::category)) {
    null -> DayCellKind.OPEN_PAST
    DayCategory.GOAL, DayCategory.SLIGHT_DEFICIT -> DayCellKind.DEFICIT
    DayCategory.BALANCED -> DayCellKind.BALANCED
    DayCategory.SMALL_SURPLUS, DayCategory.SURPLUS -> DayCellKind.SURPLUS
    DayCategory.VERY_LARGE_DEFICIT -> DayCellKind.VERY_LARGE_DEFICIT
    DayCategory.INVALID -> DayCellKind.INVALID
}

private val WEEKDAYS = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")

/** Zeitraum wie „Mo 24.11. – So 30.11.“ (feste deutsche Kürzel, unabhängig vom Gerät). */
fun formatWeekPeriod(from: LogicalDate, to: LogicalDate): String = "${formatDay(from)} – ${formatDay(to)}"

private fun formatDay(date: LogicalDate): String {
    val d = date.value
    return String.format(Locale.GERMANY, "%s %02d.%02d.", WEEKDAYS[d.dayOfWeek.value - 1], d.dayOfMonth, d.monthValue)
}
