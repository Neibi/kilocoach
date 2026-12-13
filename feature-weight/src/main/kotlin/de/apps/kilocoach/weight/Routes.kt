// Diese Datei definiert die typsicheren Navigationsrouten des Features weight als @Serializable-Objekte.
// Sie werden in WeightGraph.kt registriert und von :app für Bottom-Bar und „Mehr“ angesteuert; es gibt
// keine String-Routen. 
package de.apps.kilocoach.weight

import kotlinx.serialization.Serializable

/** Graph des Features weight; nur als Ziel für die Navigation auf Tab-Ebene. */
@Serializable
data object WeightGraphRoute

/** Gewicht. */
@Serializable
data object WeightRoute
