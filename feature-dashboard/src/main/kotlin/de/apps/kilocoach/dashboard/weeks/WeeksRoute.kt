// Diese Datei definiert die typsichere Route der Wochenauswertung. Sie wird in DashboardGraph.kt registriert
// und von :app über den Callback onOpenWeeks angesteuert (Tipp auf die Karte „Diese Woche“ im DashboardScreen).
package de.apps.kilocoach.dashboard.weeks

import kotlinx.serialization.Serializable

/** Wochenauswertung mit Kopfkarte „Seit Start“. */
@Serializable
data object WeeksRoute
