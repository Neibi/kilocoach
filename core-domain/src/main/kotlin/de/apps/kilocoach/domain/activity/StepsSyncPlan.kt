// Diese Datei plant aus Tagesschritten die Änderungen an den Aktivitäts-Einträgen (D-96): Anlegen fehlender Tage, Aktualisieren von heute und gestern.
// Eingaben sind die Schritte je Tag und die vorhandenen Einträge des Bereichs, geliefert von SyncSteps; die Ausgabe schreibt SyncSteps ins ActivityRepository.
// Zusätzlich leitet sie den Hinweis „möglicherweise doppelt“ für die Aktivitätenliste ab (nicht gespeichert).
package de.apps.kilocoach.domain.activity

import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import java.util.UUID

/** Aktion des Schritte-Syncs: [entry] wird per `upsert` geschrieben. */
sealed interface StepsAction {
    val entry: ActivityEntry

    data class Insert(override val entry: ActivityEntry) : StepsAction
    data class Update(override val entry: ActivityEntry) : StepsAction
}

/** Reine Regeln des Schritte-Syncs (D-96, nicht rückwirkend). */
object StepsSyncPlan {

    /** `externalId` des Schritte-Eintrags eines Tages. */
    fun externalId(date: LogicalDate): String = StepsLimits.EXTERNAL_ID_PREFIX + date

    /**
     * Minuten aus Schritten: `round((steps − baseline) / STEPS_PER_MINUTE)`, kaufmännisch gerundet; Werte unter 1 ergeben 0
     * (kein Eintrag).
     */
    fun minutes(steps: Long, baseline: Int): Int {
        val diff = steps - baseline
        if (diff <= 0) return 0
        val half = StepsLimits.STEPS_PER_MINUTE / 2
        return Math.floorDiv(diff + half, StepsLimits.STEPS_PER_MINUTE.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    /** `true` für einen Eintrag, den der Schritte-Sync angelegt hat. */
    fun isStepsEntry(entry: ActivityEntry): Boolean =
        entry.source == ActivitySource.HEALTH_CONNECT && entry.externalId?.startsWith(StepsLimits.EXTERNAL_ID_PREFIX) == true

    /**
     * Plant die Änderungen. [existing] sind die Einträge des gelesenen Bereichs. Fehlender Tag mit mindestens 1 Minute: `Insert`
     * (Dauer aus dem aktuellen [baseline], rohe Schritte in `steps`) mit `excluded = true`, wenn am Tag ein manueller Eintrag des Typs
     * [walkingTypeId] existiert, sonst `false`. Vorhandener Schritte-Eintrag (`Id` und `excluded` bleiben):
     * - heute: Dauer neu aus den neuen Schritten und dem aktuellen [baseline]; unter 1 Minute bleibt der Eintrag unverändert;
     * - gestern: der Sockel wird nicht mehr angewendet, die Dauer wächst um `round(neu / STEPS_PER_MINUTE) − round(alt / STEPS_PER_MINUTE)`
     *   (kaufmännisch, Teleskop-Differenz: kleine Zuwächse gehen über mehrere Läufe nicht verloren), nur bei mehr Schritten als
     *   gespeichert (ohne gespeicherte Schritte keine Änderung); die neuen Schritte werden immer übernommen;
     * - ältere Tage nie. Eine Sockeländerung wirkt damit nur auf heute.
     */
    fun plan(
        daily: Map<LogicalDate, Long>,
        existing: List<ActivityEntry>,
        walkingTypeId: String,
        baseline: Int,
        today: LogicalDate,
        clock: Clock,
        newId: () -> String = { UUID.randomUUID().toString() },
    ): List<StepsAction> {
        val now = clock.now()
        val yesterday = today.minusDays(1)
        return daily.entries.sortedBy { it.key }.mapNotNull { (date, rawSteps) ->
            val steps = rawSteps.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
            val externalId = externalId(date)
            val current = existing.firstOrNull { it.logicalDate == date && isStepsEntry(it) && it.externalId == externalId }
            when {
                current == null -> {
                    val minutes = minutes(steps.toLong(), baseline)
                    if (minutes < 1) return@mapNotNull null
                    val manualWalking = existing.any {
                        it.logicalDate == date && it.source == ActivitySource.MANUAL && it.typeId == walkingTypeId
                    }
                    StepsAction.Insert(
                        ActivityEntry(
                            newId(), now, date, walkingTypeId, minutes, null, ActivitySource.HEALTH_CONNECT, null, externalId,
                            manualWalking, steps,
                        ),
                    )
                }
                date == today -> {
                    val minutes = minutes(steps.toLong(), baseline)
                    if (minutes < 1 || (current.steps == steps && current.durationMin == minutes)) return@mapNotNull null
                    StepsAction.Update(current.copy(durationMin = minutes, steps = steps, updatedAt = now))
                }
                date == yesterday -> {
                    val old = current.steps ?: return@mapNotNull null
                    if (steps <= old) return@mapNotNull null
                    // Teleskop-Differenz: Schritte immer übernehmen, kleine Nachlieferungen gehen über mehrere Syncs nicht verloren.
                    val extra = minutesFor(steps.toLong()) - minutesFor(old.toLong())
                    StepsAction.Update(current.copy(durationMin = current.durationMin + extra, steps = steps, updatedAt = now))
                }
                else -> null
            }
        }
    }

    /** `round(steps / STEPS_PER_MINUTE)` kaufmännisch, ohne Sockel. */
    private fun minutesFor(steps: Long): Int = minutes(steps, 0)

    /**
     * „Möglicherweise doppelt“ (abgeleitet): [entry] ist ein Schritte-Eintrag und [dayEntries] enthalten am selben Tag einen
     * manuellen Eintrag desselben Typs.
     */
    fun isPossiblyDouble(entry: ActivityEntry, dayEntries: List<ActivityEntry>): Boolean =
        isStepsEntry(entry) && dayEntries.any {
            it.logicalDate == entry.logicalDate && it.source == ActivitySource.MANUAL && it.typeId == entry.typeId
        }
}
