// Diese Datei definiert Zustand und Ereignisse des Tagescheck-Screens. DayCheckViewModel baut den Zustand aus DaySummary,
// Einträgen und Aktivitäten des gewählten Tages (Mahlzeiten ohne Getränke, mit Summen); DayCheckScreen zeigt ihn an und meldet DayCheckEvent (Tag zurück/vor, Datum gewählt) zurück.
package de.apps.kilocoach.dashboard.daycheck

import de.apps.kilocoach.domain.balance.DaySummary
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.time.LogicalDate

/** Aktivität zur Anzeige: Typname und Dauer (nicht ausgeblendete Einträge). */
data class DayCheckActivity(val id: String, val name: String, val durationMin: Int)

sealed interface DayCheckUiState {
    /** Noch keine Tageswerte (kein Profil oder Daten werden geladen). */
    data object Loading : DayCheckUiState

    /** [isToday] unterscheidet „Heute“ von vergangenen Tagen ohne Einträge (beide OPEN, D-81). */
    data class Content(
        val date: LogicalDate,
        val canGoBack: Boolean,
        val canGoForward: Boolean,
        /** Grenzen der Datumsauswahl (gleiche Regel wie die Pfeile): Starttag (`null` = unbegrenzt) und heute. */
        val minDate: LogicalDate?,
        val maxDate: LogicalDate,
        val isToday: Boolean,
        val summary: DaySummary,
        /** Mahlzeiten des Tages ohne Getränke (`IntakeSource.DRINK`), nach Zeit sortiert. */
        val meals: List<IntakeEntry>,
        /** Summe der [meals] in kcal; mit den Getränken ergibt sie die Zufuhr. */
        val mealsKcal: Int,
        val activities: List<DayCheckActivity>,
        /** `round(summary.activityKcal)`; nicht der Verbrauch (der enthält BMR und Basisfaktor). */
        val activitiesKcal: Int,
    ) : DayCheckUiState
}

sealed interface DayCheckEvent {
    data object PreviousDay : DayCheckEvent
    data object NextDay : DayCheckEvent

    /** Tag aus der Datumsauswahl; das ViewModel begrenzt ihn auf [Starttag, heute]. */
    data class SelectDate(val date: LogicalDate) : DayCheckEvent
}
