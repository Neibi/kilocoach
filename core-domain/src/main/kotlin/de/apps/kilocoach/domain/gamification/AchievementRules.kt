// Diese Datei enthält die reinen Gamification-Regeln: Serie, Plaketten, Tagesziel und Tageskategorie (D-100, [U5]).
// Eingaben sind DaySummary-Listen (aus ObserveDaySummaries), Starttag und das logische Heute; nichts wird gespeichert.
// Genutzt wird sie von den Textregeln (30b) und der Tagesleiste (30c) sowie von Dashboard (Streak-Marken, D-107) und Wochenauswertung.
package de.apps.kilocoach.domain.gamification

import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.balance.WeekSummary
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalWeek
import de.apps.kilocoach.domain.time.WeekId

/** Kategorie eines eingetragenen Tages ([U5], D-100, docs/gamification.md 2.6). */
enum class DayCategory { GOAL, SLIGHT_DEFICIT, BALANCED, SMALL_SURPLUS, SURPLUS, VERY_LARGE_DEFICIT, INVALID }

/** Zustand der Serie ([U5], D-100, 2.2). */
sealed interface StreakState {
    /** Kein vergangener Tag seit dem Start: keine Serie, keine Karte. */
    data object None : StreakState

    /** Neue Serie, Länge 0. */
    data object Fresh : StreakState

    /** Gestern ist OFFEN, die Serie bis vorgestern ([days]) wartet auf den Nachtrag. */
    data class Waiting(val days: Int) : StreakState

    /** Gestern ist eingetragen, die Serie läuft mit [days] Tagen. */
    data class Running(val days: Int) : StreakState
}

/** Wochenplaketten ([U5], D-100, 2.7): „Woche gepflegt“, „Leicht im Minus“ und Anzahl ZIEL-Tage. */
data class WeekBadges(val tended: Boolean, val slightlyNegative: Boolean, val goalDays: Int)

/**
 * Regeln für Serie, Plaketten, Tagesziel und Kategorien ([U5], D-100). Alles wird aus [DaySummary] abgeleitet.
 * `DaySummary.balance` ist ganzzahlig (D-15), es wird nicht erneut gerundet.
 */
object AchievementRules {
    /** Untergrenze des Tagesziel-Fensters und Schwelle für „sehr großes Defizit“ ([U5], D-100). */
    const val GOAL_MIN_BALANCE = -500

    /** Obere Fensterkante in Prozent des Zieldefizits: balance ≤ −0,8 · Ziel ([U5], D-100). */
    const val GOAL_FACTOR_PERCENT = 80

    /** Höchste Bilanz der Kategorie „kleines Plus“, unabhängig vom Ziel ([U5], D-100). */
    const val SMALL_SURPLUS_MAX_BALANCE = 200

    /** Feste Streak-Marken vor dem 100er-Raster (D-107): 3, 7, 14, 30, 50, 100. Danach folgt jeder volle Hunderter. */
    val STREAK_MILESTONES: List<Int> = listOf(3, 7, 14, 30, 50, 100)

    /** Abstand der Streak-Marken ab der letzten festen Marke (D-107). */
    const val MILESTONE_STEP_AFTER_FIXED = 100

    /** Eingetragene Tage für „Woche gepflegt“ (begrenzt durch die Tage der Woche, [U5], D-100). */
    const val TENDED_WEEK_DAYS = 5

    /** Eingetragen = vergangener Tag mit Mahlzeit, also `CLOSED` oder `INVALID` (D-81, 2.1). */
    fun isEntered(summary: DaySummary): Boolean = summary.status != DayStatus.OPEN

    /** Kategorie nach 2.6 in dieser Prüfreihenfolge; `null` bei `OPEN`. */
    fun category(summary: DaySummary): DayCategory? = when {
        summary.status == DayStatus.OPEN -> null
        summary.status == DayStatus.INVALID -> DayCategory.INVALID
        summary.balance < GOAL_MIN_BALANCE -> DayCategory.VERY_LARGE_DEFICIT
        isGoalReached(summary) -> DayCategory.GOAL
        summary.balance < 0 -> DayCategory.SLIGHT_DEFICIT
        summary.balance == 0 -> DayCategory.BALANCED
        summary.balance <= SMALL_SURPLUS_MAX_BALANCE -> DayCategory.SMALL_SURPLUS
        else -> DayCategory.SURPLUS
    }

    /** Tagesziel (2.5): `CLOSED` und `−500 ≤ balance ≤ −0,8 · Ziel`, ganzzahlig (`5·balance ≤ −4·Ziel` bei 80 %). */
    fun isGoalReached(summary: DaySummary): Boolean =
        summary.status == DayStatus.CLOSED &&
            summary.balance >= GOAL_MIN_BALANCE &&
            100 * summary.balance <= -GOAL_FACTOR_PERCENT * summary.targetDeficit

    /** Serie nach 2.2: endet gestern, nie vor [startDate], heute zählt nicht, `INVALID` setzt fort. */
    fun streak(summaries: List<DaySummary>, today: LogicalDate, startDate: LogicalDate): StreakState {
        if (today <= startDate) return StreakState.None
        val entered = summaries.associateBy { it.date }
        fun isIn(d: LogicalDate) = entered[d]?.let(::isEntered) == true
        fun runEndingAt(end: LogicalDate): Int {
            var n = 0
            var d = end
            while (d >= startDate && isIn(d)) {
                n++
                d = d.minusDays(1)
            }
            return n
        }
        val yesterday = today.minusDays(1)
        if (isIn(yesterday)) return StreakState.Running(runEndingAt(yesterday))
        val dayBefore = yesterday.minusDays(1)
        if (dayBefore >= startDate && isIn(dayBefore)) return StreakState.Waiting(runEndingAt(dayBefore))
        return StreakState.Fresh
    }

    /** Nächste Streak-Marke: kleinste Marke > [days] (D-107); nach 100 jeder volle Hunderter (200, 300 …). */
    fun nextMilestone(days: Int): Int =
        STREAK_MILESTONES.firstOrNull { it > days }
            ?: ((days / MILESTONE_STEP_AFTER_FIXED + 1) * MILESTONE_STEP_AFTER_FIXED)

    /** Vorherige Streak-Marke: größte Marke ≤ [days] (D-107), 0 wenn noch keine erreicht ist. */
    fun previousMilestone(days: Int): Int =
        if (days >= STREAK_MILESTONES.last()) days / MILESTONE_STEP_AFTER_FIXED * MILESTONE_STEP_AFTER_FIXED
        else STREAK_MILESTONES.lastOrNull { it <= days } ?: 0

    /**
     * „Woche gepflegt“ (2.4): eingetragene Tage der Woche bis gestern ≥ `min(5, n)`, `n` = Tage ab [startDate].
     * Eine Woche ohne Tage (vor dem Start, n = 0) ist nie gepflegt.
     */
    fun isWeekTended(
        summaries: List<DaySummary>,
        week: WeekId,
        startDate: LogicalDate,
        today: LogicalDate,
    ): Boolean {
        val days = LogicalWeek.daysInWeek(week, startDate)
        if (days.isEmpty()) return false
        val byDate = summaries.associateBy { it.date }
        val entered = days.count { it < today && byDate[it]?.let(::isEntered) == true }
        return entered >= minOf(TENDED_WEEK_DAYS, days.size)
    }

    /**
     * Wochenplaketten (2.7). „Leicht im Minus“ nutzt das ⌀ aus [weekSummary] (keine zweite Formel, D-15),
     * `goalDays` zählt `GOAL`-Tage mit Datum in der Woche; `INVALID` zählt nie.
     */
    fun weekBadges(
        summaries: List<DaySummary>,
        weekSummary: WeekSummary,
        startDate: LogicalDate,
        today: LogicalDate,
    ): WeekBadges {
        val week = weekSummary.week
        val avg = weekSummary.avgBalance
        return WeekBadges(
            tended = isWeekTended(summaries, week, startDate, today),
            slightlyNegative = weekSummary.enoughData && avg != null && avg >= GOAL_MIN_BALANCE && avg < 0,
            goalDays = summaries.associateBy { it.date }.values.count {
                LogicalWeek.weekOf(it.date) == week && isGoalReached(it)
            },
        )
    }
}
