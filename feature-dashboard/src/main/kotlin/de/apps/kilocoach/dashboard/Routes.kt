// Diese Datei definiert die typsicheren Navigationsrouten des Features dashboard als @Serializable-Objekte.
// Sie werden in DashboardGraph.kt registriert und von :app für Bottom-Bar und „Mehr“ angesteuert; es gibt
// keine String-Routen. Die Screens dahinter sind bis zur jeweiligen Fachaufgabe Platzhalter.
package de.apps.kilocoach.dashboard

import kotlinx.serialization.Serializable

/** Graph des Features dashboard; nur als Ziel für die Navigation auf Tab-Ebene. */
@Serializable
data object DashboardGraphRoute

/** Heute (Dashboard). */
@Serializable
data object DashboardRoute
