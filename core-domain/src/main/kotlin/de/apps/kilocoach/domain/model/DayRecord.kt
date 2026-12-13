// Diese Datei definiert den Tagesdatensatz, der nur den Abschluss eines Tages festhält.
// Er liegt im DayRepository und wird beim Abschließen oder Wiederöffnen gesetzt.
// Genutzt wird er von ObserveDaySummaries, das daraus mit DayEvaluator den Status ableitet.
package de.apps.kilocoach.domain.model

import de.apps.kilocoach.domain.time.LogicalDate
import java.time.Instant

/**
 * Abschlussstatus eines Tages. Es gibt bewusst kein Status-Feld: OFFEN/ABGESCHLOSSEN/UNGÜLTIG wird abgeleitet (D-7).
 * Fachlich ist der Datensatz pro [logicalDate] eindeutig (Merge beim Import, D-11), trotz [id].
 */
data class DayRecord(
    val id: String,
    val updatedAt: Instant,
    val logicalDate: LogicalDate,
    val closed: Boolean,
    val closedAt: Instant?,
)
