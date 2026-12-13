// Diese Datei definiert die typsichere Route des Tagescheck-Screens. Sie wird in DashboardGraph.kt registriert (mit Deep Link)
// und von :app angesteuert (Hinweis „offene Vortage“, Tagescheck-Link im Dashboard; später die Benachrichtigung aus Aufgabe 18).
package de.apps.kilocoach.dashboard.daycheck

import kotlinx.serialization.Serializable

/** Basis des Deep Links; `:app` trägt dasselbe Schema im Manifest ein. Aufruf: `kilocoach://daycheck/2026-12-03`. */
const val DAY_CHECK_DEEP_LINK_BASE = "kilocoach://daycheck"

/** Tagescheck für den logischen Tag [date] (ISO, `yyyy-MM-dd`; LogicalDate ist nicht serialisierbar). */
@Serializable
data class DayCheckRoute(val date: String)

/** Schlüssel im SavedStateHandle des Tagescheck-Eintrags: der gerade gezeigte Tag (ISO); :app vergleicht damit für den Link „Zum Tagescheck“. */
const val DAY_CHECK_SHOWN_DATE_KEY = "dayCheckShownDate"
