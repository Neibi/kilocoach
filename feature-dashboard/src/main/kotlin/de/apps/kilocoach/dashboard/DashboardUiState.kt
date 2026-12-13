// Diese Datei definiert DashboardUiState und die reine Mapper-Funktion buildDashboardState.
// Die Eingabe sind die DaySummary-Werte aus ObserveDaySummaries (ab dem Starttag bis heute); die Vortage ohne Einträge und die laufende Woche kommen aus
// OpenDaysNotice und WeekAggregator (core-domain), die Tageszellen der Woche aus buildDayCells (weeks/WeeksUiState.kt), die Karte „Dranbleiben“ aus buildStreakCardState (gamification/StreakCardState.kt); hier wird nichts gerechnet. DashboardViewModel erzeugt den Zustand, DashboardScreen zeigt ihn an.
package de.apps.kilocoach.dashboard

import de.apps.kilocoach.dashboard.gamification.StreakCardState
import de.apps.kilocoach.dashboard.gamification.buildStreakCardState
import de.apps.kilocoach.dashboard.weeks.DayCell
import de.apps.kilocoach.dashboard.weeks.buildDayCells
import de.apps.kilocoach.domain.balance.DayStatus
import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.balance.OpenDaysNotice
import de.apps.kilocoach.domain.balance.WeekAggregator
import de.apps.kilocoach.domain.balance.WeekSummary
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalWeek
import kotlin.math.roundToInt

/** Zustand des Dashboards. */
sealed interface DashboardUiState {
    /** Für heute gibt es (noch) keine Tageswerte, z. B. ohne Profil. */
    data object Loading : DashboardUiState

    /**
     * [activityKcal] ist der Aktivitätsanteil des Verbrauchs (gerundet); [targetDeficit] das Zieldefizit des Tages (Skala der Fächerfüllung); [todayInvalid] = Status UNGÜLTIG.
     * [today] ist der Tag für den Link „Tagescheck“. [weekCells] sind die 7 Tageszellen Mo–So der laufenden Woche (heute ist dort leer, sein Fächersegment kommt aus der Live-Bilanz).
     * [week] ist die laufende Woche bis heute aus dem WeekAggregator (Karte „Diese Woche“).
     * [weekNumber] ist die Woche seit dem Start (1 = Startwoche, D-111) für den Seitentitel.
     * [streak] ist die Karte „Streak“ (`null` = ausgeblendet, solange es keinen vergangenen Tag seit dem Start gibt).
     * [openDays] sind die vergangenen Tage ohne Einträge aufsteigend; der erste ist der älteste. Heute ist nie abgeschlossen (D-81).
     */
    data class Content(
        val intakeKcal: Int,
        val tdeeKcal: Int,
        val activityKcal: Int,
        val balanceKcal: Int,
        val targetDeficit: Int,
        val todayInvalid: Boolean,
        val nothingLogged: Boolean,
        val openDays: List<LogicalDate>,
        val today: LogicalDate,
        val week: WeekSummary,
        val weekCells: List<DayCell>,
        val streak: StreakCardState? = null,
        val weekNumber: Int = 1,
    ) : DashboardUiState
}

/**
 * Baut den Zustand aus den Tageswerten ab [startDate]; ohne Eintrag für [today] ist es [DashboardUiState.Loading].
 * Ohne [startDate] gilt der erste Tag der Liste (ObserveDaySummaries beginnt bei `max(from, startDate)`).
 */
fun buildDashboardState(
    summaries: List<DaySummary>,
    today: LogicalDate,
    startDate: LogicalDate = summaries.minOfOrNull { it.date } ?: today,
): DashboardUiState {
    val current = summaries.firstOrNull { it.date == today } ?: return DashboardUiState.Loading
    return DashboardUiState.Content(
        intakeKcal = current.intakeKcal,
        tdeeKcal = current.tdee,
        activityKcal = current.activityKcal.roundToInt(),
        balanceKcal = current.balance,
        targetDeficit = current.targetDeficit,
        todayInvalid = current.status == DayStatus.INVALID,
        nothingLogged = current.intakeKcal == 0 && current.activityKcal == 0.0,
        openDays = OpenDaysNotice.openPastDays(summaries, today, startDate),
        today = today,
        week = WeekAggregator.summarize(LogicalWeek.weekOf(today), summaries, startDate, today),
        weekCells = buildDayCells(LogicalWeek.firstDay(LogicalWeek.weekOf(today)), summaries.associateBy { it.date }, startDate, today),
        streak = buildStreakCardState(summaries, today, startDate),
        weekNumber = LogicalWeek.numberSinceStart(startDate, today),
    )
}
