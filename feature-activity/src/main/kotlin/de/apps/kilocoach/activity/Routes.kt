// Diese Datei definiert die typsicheren Navigationsrouten des Features activity als @Serializable-Klassen.
// Sie werden in ActivityGraph.kt registriert; :app steuert ActivityGraphRoute über den Tab „Aktivitäten“ an (das Dashboard nutzt denselben Tab-Wechsel). Es gibt keine String-Routen.
// Das Datum wird als ISO-String übergeben, weil LogicalDate nicht serialisierbar ist.
package de.apps.kilocoach.activity

import kotlinx.serialization.Serializable

/** Graph des Features activity; nur als Ziel für die Navigation auf Tab-Ebene. */
@Serializable
data object ActivityGraphRoute

/** Aktivitäten eines Tages; [dateIso] ist der anzuzeigende logische Tag (`yyyy-MM-dd`), `null` bedeutet heute. */
@Serializable
data class ActivityRoute(val dateIso: String? = null)

/** Verwaltung der Aktivitätstypen; [editTypeId] öffnet direkt den Editor dieses Typs. */
@Serializable
data class ActivityTypesRoute(val editTypeId: String? = null)
