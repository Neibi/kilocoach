// Diese Datei definiert die typsicheren Navigationsrouten des Features intake als @Serializable-Klassen.
// Sie werden in IntakeGraph.kt registriert und von :app für die Bottom-Bar angesteuert; es gibt keine String-Routen.
// Das Datum der Erfassung wird als ISO-String übergeben, weil LogicalDate nicht serialisierbar ist.
package de.apps.kilocoach.intake

import kotlinx.serialization.Serializable

/** Graph des Features intake; nur als Ziel für die Navigation auf Tab-Ebene. */
@Serializable
data object IntakeGraphRoute

/** Erfassen (Mahlzeit); [dateIso] ist der anzuzeigende logische Tag (`yyyy-MM-dd`), `null` bedeutet heute; [mode] wählt den Anfangs-Reiter (`null` = Manuell). */
@Serializable
data class IntakeRoute(val dateIso: String? = null, val mode: InputMode? = null)

/** Getränkeverwaltung (Liste, Anlegen, Bearbeiten, Löschen), erreichbar aus dem Reiter Getränke (D-101). */
@Serializable
data object DrinkTypesRoute

/**
 * Verschachtelter Graph der Foto-Erfassung (Aufgabe 26); [dateIso] ist der Kontext-Tag (`yyyy-MM-dd`, `null` = heute),
 * [gallery] wählt die Galerie statt der Kamera für die automatische Aufnahme; [entryId] öffnet stattdessen einen gespeicherten Foto-Eintrag zum Bearbeiten (26c, ohne Kamera). Das PhotoViewModel hängt an diesem Graphen, damit 26a denselben Zustand nutzt.
 * Mit [dishMode] (36b, D-104) öffnet der Graph die Gericht-Seite: [dishId] = bestehendes Gericht (`null` = neues), [dishName] = vorbelegter Name.
 * Mit [copyOf] (D-113, Nachschlag) zeigt der Graph den Eintrag mit dieser Id wie beim Bearbeiten als Vorschlag, „Speichern“ legt aber einen neuen Eintrag an und das Original bleibt.
 * Mit [manualMode] (D-105) erfasst die Seite einen manuellen Eintrag mit Zutaten für den Tag [dateIso]: leere Komposition mit [dishName], ohne Kamera, Speichern legt einen MANUAL-Eintrag an.
 */
@Serializable
data class PhotoGraphRoute(
    val dateIso: String?,
    val gallery: Boolean,
    val entryId: String? = null,
    val dishMode: Boolean = false,
    val dishId: String? = null,
    val dishName: String = "",
    val manualMode: Boolean = false,
    val copyOf: String? = null,
)

/** Startziel des [PhotoGraphRoute]: Aufnahme, Vorschau, Schätzung und Vorschlag (Aufgabe 26). */
@Serializable
data object PhotoRoute

/** Bearbeiten-Seite für Bestandteile im [PhotoGraphRoute] (Aufgabe 26a); nutzt dasselbe PhotoViewModel wie [PhotoRoute]. */
@Serializable
data object ComponentEditRoute
