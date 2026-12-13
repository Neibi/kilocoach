// Diese Datei enthält den reinen Mapper der Dashboard-Karte „Streak“ (D-53, [U5], D-100, D-107): StreakCardState, buildStreakCardState und pickVariant.
// Eingaben sind die DaySummary-Werte ab dem Starttag (DashboardViewModel); Serie, Kategorie und Plaketten kommen aus AchievementRules (core-domain), hier gibt es keine eigene Formel.
// Dazu kommen Zahl, Marken und Fortschritt (D-107), die Kette der 7 Tage Montag bis Sonntag der laufenden Woche (Zellart aus weeks/pastDayKind) und genau eine Textzeile. Der Mapper liefert nur Situation, Variantenindex und Zahl; StreakCard.kt löst daraus die Texte aus strings.xml (Präfix dashboard_streak_) auf.
package de.apps.kilocoach.dashboard.gamification

import de.apps.kilocoach.dashboard.weeks.DayCellKind
import de.apps.kilocoach.dashboard.weeks.pastDayKind
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.gamification.AchievementRules
import de.apps.kilocoach.domain.gamification.DayCategory
import de.apps.kilocoach.domain.gamification.StreakState
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalWeek

/** Art der Zahl, die eine Situation in ihre Texte einsetzt (`%1$s`). */
enum class StreakArg { NONE, DAYS, KCAL }

/**
 * Textsituation der Karte. [index] fließt in [pickVariant] ein. Die Varianten stehen in der `string-array`-Ressource
 * `dashboard_streak_<key>` (docs/gamification.md Abschnitt 4); ihre Anzahl ist frei, StreakCard wählt über die tatsächliche Array-Länge.
 */
enum class StreakSituation(val index: Int, val key: String, val arg: StreakArg) {
    RUNNING(0, "running", StreakArg.DAYS),
    RUNNING_ONE(1, "running_one", StreakArg.NONE),
    WAITING(2, "waiting", StreakArg.DAYS),
    FRESH(3, "fresh", StreakArg.NONE),
    GOAL(4, "goal", StreakArg.NONE),
    SLIGHT_DEFICIT(5, "slight_deficit", StreakArg.KCAL),
    BALANCED(6, "balanced", StreakArg.NONE),
    SURPLUS(7, "surplus", StreakArg.KCAL),
    VERY_LARGE_DEFICIT(8, "very_large_deficit", StreakArg.KCAL),
    INVALID(9, "invalid", StreakArg.NONE),
    SMALL_SURPLUS(10, "small_surplus", StreakArg.KCAL),
}

/**
 * Ein Text der Karte: [seed] = Epochentag des logischen Heute + Situationsindex; StreakCard wählt damit über
 * `pickVariant(seed, Array-Länge)` die Variante. [number] ist die Tage- bzw. kcal-Zahl (`null` ohne Platzhalter).
 */
data class StreakText(val situation: StreakSituation, val seed: Long, val number: Int?)

/** Lage eines Kettenpunkts: vor dem Starttag, vergangen (ab Starttag), heute oder in der Zukunft der laufenden Woche. */
enum class ChainPhase { BEFORE_START, PAST, TODAY, FUTURE }

/** Ein Punkt der Kette: [kind] ist die Zellart eines Tages in [ChainPhase.PAST] ([DayCellKind.OPEN_PAST] = offen; jeder vergangene Punkt öffnet seinen Tagescheck), sonst ohne Bedeutung. */
data class ChainDot(val date: LogicalDate, val kind: DayCellKind, val phase: ChainPhase) {
    val isToday: Boolean get() = phase == ChainPhase.TODAY
}

/**
 * Zustand der Karte (D-107). [days] ist die Serie, [progress] der Anteil zwischen [milestonePrev] und [milestoneNext] (0..1).
 * [chain] sind immer 7 Punkte, Montag bis Sonntag der logischen Woche von heute (vergangene Tage ab dem Start und heute öffnen ihren Tagescheck). [line] ist die eine Textzeile (nicht antippbar).
 */
data class StreakCardState(
    val days: Int,
    val milestonePrev: Int,
    val milestoneNext: Int,
    val progress: Float,
    val chain: List<ChainDot>,
    val line: StreakText,
    val yesterdayDate: LogicalDate,
    val showWeekTendedBadge: Boolean,
)

/** Deterministische Variantenwahl, stabil über den logischen Tag [today]; auch für negative Epochentage im Bereich `0 until count`. */
fun pickVariant(today: LogicalDate, situationIndex: Int, count: Int): Int =
    pickVariant(today.value.toEpochDay() + situationIndex, count)

/** Variante zu einem [seed] (siehe [StreakText]) bei [count] Einträgen, immer im Bereich `0 until count`. */
fun pickVariant(seed: Long, count: Int): Int = Math.floorMod(seed, count.toLong()).toInt()

/** Baut die Karte; `null` solange es keinen vergangenen Tag seit [startDate] gibt (`StreakState.None`). */
fun buildStreakCardState(summaries: List<DaySummary>, today: LogicalDate, startDate: LogicalDate): StreakCardState? {
    val state = AchievementRules.streak(summaries, today, startDate)
    val streak = when (state) {
        StreakState.None -> return null
        StreakState.Fresh -> text(StreakSituation.FRESH, today, null)
        is StreakState.Running ->
            if (state.days >= 2) text(StreakSituation.RUNNING, today, state.days) else text(StreakSituation.RUNNING_ONE, today, null)
        is StreakState.Waiting -> text(StreakSituation.WAITING, today, state.days)
    }
    val yesterdayDate = today.minusDays(1)
    val yesterday = summaries.lastOrNull { it.date == yesterdayDate }?.let { day ->
        val situation = when (AchievementRules.category(day)) {
            DayCategory.GOAL -> StreakSituation.GOAL
            DayCategory.SLIGHT_DEFICIT -> StreakSituation.SLIGHT_DEFICIT
            DayCategory.BALANCED -> StreakSituation.BALANCED
            DayCategory.SMALL_SURPLUS -> StreakSituation.SMALL_SURPLUS
            DayCategory.SURPLUS -> StreakSituation.SURPLUS
            DayCategory.VERY_LARGE_DEFICIT -> StreakSituation.VERY_LARGE_DEFICIT
            DayCategory.INVALID -> StreakSituation.INVALID
            null -> return@let null
        }
        text(situation, today, day.balance)
    }
    val days = when (state) {
        is StreakState.Running -> state.days
        is StreakState.Waiting -> state.days
        else -> 0
    }
    val prev = AchievementRules.previousMilestone(days)
    val next = AchievementRules.nextMilestone(days)
    val byDate = summaries.associateBy { it.date }
    val monday = LogicalWeek.firstDay(LogicalWeek.weekOf(today))
    val chain = (0L..6L).map { monday.plusDays(it) }.map { date ->
        when {
            date == today -> ChainDot(date, DayCellKind.EMPTY, ChainPhase.TODAY)
            date > today -> ChainDot(date, DayCellKind.EMPTY, ChainPhase.FUTURE)
            date < startDate -> ChainDot(date, DayCellKind.OPEN_PAST, ChainPhase.BEFORE_START)
            else -> ChainDot(date, pastDayKind(byDate[date]), ChainPhase.PAST)
        }
    }
    val waiting = state is StreakState.Waiting
    return StreakCardState(
        days = days,
        milestonePrev = prev,
        milestoneNext = next,
        progress = ((days - prev).toFloat() / (next - prev)).coerceIn(0f, 1f),
        chain = chain,
        line = if (waiting) streak else yesterday ?: streak,
        yesterdayDate = yesterdayDate,
        showWeekTendedBadge = AchievementRules.isWeekTended(summaries, LogicalWeek.weekOf(today), startDate, today),
    )
}

/** Die Zahl wird nur mitgegeben, wenn die Situation sie braucht. */
private fun text(situation: StreakSituation, today: LogicalDate, number: Int?) = StreakText(
    situation,
    today.value.toEpochDay() + situation.index,
    number.takeIf { situation.arg != StreakArg.NONE },
)
