// Diese Datei enthält die reine Logik für „Zusammenführen“ (D-11, D-42), „Ersetzen“ und die Behandlung verwaister Verweise.
// Eingaben sind der lokale und der importierte BackupSnapshot; Ausgabe ist, was geschrieben werden muss, samt Zählern und Warnungen.
// Genutzt wird sie von JsonBackupService (Import) und BackupValidator (Warnungen der Vorschau); sie greift nicht auf Room zu.
package de.apps.kilocoach.data.backup

import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.repository.BackupDataType
import de.apps.kilocoach.domain.repository.BackupWarning
import de.apps.kilocoach.domain.repository.BackupWarningCode
import de.apps.kilocoach.domain.repository.TypeResult
import java.time.Instant
import java.util.Locale

/** Was ein Import schreiben muss: nur geänderte oder neue Zeilen ([write]), Zähler je Datenart und Warnungen. */
internal class MergeOutcome(
    val write: BackupSnapshot,
    val perType: Map<BackupDataType, TypeResult>,
    val warnings: List<BackupWarning>,
)

/** Snapshot nach dem Bereinigen verwaister Verweise plus die Warnungen dazu. */
internal class Fixed(val snapshot: BackupSnapshot, val warnings: List<BackupWarning>)

internal object MergeEngine {

    /**
     * `dishId`/`drinkTypeId` ohne Ziel werden `null` (Warnung); eine Aktivität ohne Typ bleibt stehen (nur Warnung).
     * Ein Ziel gilt als vorhanden, wenn es in [snapshot] oder in den `extra*Ids` (lokale Daten bei MERGE) steht.
     */
    fun fixOrphans(
        snapshot: BackupSnapshot,
        extraDishIds: Set<String> = emptySet(),
        extraDrinkTypeIds: Set<String> = emptySet(),
        extraActivityTypeIds: Set<String> = emptySet(),
    ): Fixed {
        val dishIds = snapshot.dishes.mapTo(extraDishIds.toMutableSet()) { it.id }
        val drinkIds = snapshot.drinkTypes.mapTo(extraDrinkTypeIds.toMutableSet()) { it.id }
        val typeIds = snapshot.activityTypes.mapTo(extraActivityTypeIds.toMutableSet()) { it.id }
        val warnings = mutableListOf<BackupWarning>()
        val intake = snapshot.intake.map { e ->
            var fixed = e
            if (e.dishId != null && e.dishId !in dishIds) {
                warnings += BackupWarning(BackupWarningCode.ORPHAN_DISH_ID, e.id)
                fixed = fixed.copy(dishId = null)
            }
            if (e.drinkTypeId != null && e.drinkTypeId !in drinkIds) {
                warnings += BackupWarning(BackupWarningCode.ORPHAN_DRINK_TYPE_ID, e.id)
                fixed = fixed.copy(drinkTypeId = null)
            }
            fixed
        }
        snapshot.activities.filter { it.typeId !in typeIds }
            .forEach { warnings += BackupWarning(BackupWarningCode.ORPHAN_ACTIVITY_TYPE_ID, it.id) }
        return Fixed(snapshot.copy(intake = intake), warnings)
    }

    /** „Ersetzen“: alles aus der Datei (verwaiste Verweise bereinigt) wird geschrieben, vorher werden alle Tabellen geleert. */
    fun replace(imported: BackupSnapshot): MergeOutcome {
        val fixed = fixOrphans(imported)
        val s = fixed.snapshot
        val perType = mapOf(
            BackupDataType.PROFILE to added(if (s.profile != null) 1 else 0),
            BackupDataType.WEIGHTS to added(s.weights.size),
            BackupDataType.INTAKE to added(s.intake.size),
            BackupDataType.DISHES to added(s.dishes.size),
            BackupDataType.DRINK_TYPES to added(s.drinkTypes.size),
            BackupDataType.ACTIVITY_TYPES to added(s.activityTypes.size),
            BackupDataType.ACTIVITIES to added(s.activities.size),
            BackupDataType.DAY_RECORDS to added(s.dayRecords.size),
            BackupDataType.SETTINGS to TypeResult(0, if (s.settings != null) 1 else 0, 0),
            BackupDataType.SETTINGS_PERIODS to added(s.periods.size),
        )
        return MergeOutcome(s, perType, fixed.warnings)
    }

    /** „Zusammenführen“ nach D-11 und D-42; Gleichstand bei `updatedAt` (Millisekunden) gewinnt lokal. */
    fun merge(local: BackupSnapshot, imported: BackupSnapshot): MergeOutcome {
        val (dishes, dishMap) = matchByName(local.dishes, imported.dishes, { it.id }, { it.name }) { d, id -> d.copy(id = id) }
        val (drinks, drinkMap) = matchByName(local.drinkTypes, imported.drinkTypes, { it.id }, { it.name }) { d, id -> d.copy(id = id) }
        val (types, typeMap) = matchByName(local.activityTypes, imported.activityTypes, { it.id }, { it.name }) { t, id -> t.copy(id = id) }

        val rewritten = imported.copy(
            dishes = dishes,
            drinkTypes = drinks,
            activityTypes = types,
            intake = imported.intake.map { it.copy(dishId = it.dishId?.let { d -> dishMap[d] ?: d }, drinkTypeId = it.drinkTypeId?.let { d -> drinkMap[d] ?: d }) },
            activities = imported.activities.map { it.copy(typeId = typeMap[it.typeId] ?: it.typeId) },
        )
        val fixed = fixOrphans(
            rewritten,
            extraDishIds = local.dishes.mapTo(mutableSetOf()) { it.id },
            extraDrinkTypeIds = local.drinkTypes.mapTo(mutableSetOf()) { it.id },
            extraActivityTypeIds = local.activityTypes.mapTo(mutableSetOf()) { it.id },
        )
        val r = fixed.snapshot

        val mDishes = mergeKeyed(local.dishes, r.dishes, { it.id }, { it.updatedAt })
        val mDrinks = mergeKeyed(local.drinkTypes, r.drinkTypes, { it.id }, { it.updatedAt })
        val mTypes = mergeKeyed(local.activityTypes, r.activityTypes, { it.id }, { it.updatedAt })
        val mWeights = mergeKeyed(local.weights, r.weights, { it.id }, { it.updatedAt })
        val mIntake = mergeKeyed(local.intake, r.intake, { it.id }, { it.updatedAt })
        val mActivities = mergeKeyed(local.activities, r.activities, { it.id }, { it.updatedAt })
        val mDays = mergeKeyed(local.dayRecords, r.dayRecords, { it.logicalDate }, { it.updatedAt })
        val mPeriods = mergeKeyed(local.periods, r.periods, { it.validFrom }, { it.updatedAt })
        val (profileWrite, profileResult) = mergeProfile(local.profile, r.profile)
        val (settingsWrite, settingsResult) = mergeSettings(local.settings, r.settings)

        val write = BackupSnapshot(
            profile = profileWrite,
            weights = mWeights.writes,
            intake = mIntake.writes,
            dishes = mDishes.writes,
            drinkTypes = mDrinks.writes,
            activityTypes = mTypes.writes,
            activities = mActivities.writes,
            dayRecords = mDays.writes,
            settings = settingsWrite,
            periods = mPeriods.writes,
        )
        val perType = mapOf(
            BackupDataType.PROFILE to profileResult,
            BackupDataType.WEIGHTS to mWeights.result,
            BackupDataType.INTAKE to mIntake.result,
            BackupDataType.DISHES to mDishes.result,
            BackupDataType.DRINK_TYPES to mDrinks.result,
            BackupDataType.ACTIVITY_TYPES to mTypes.result,
            BackupDataType.ACTIVITIES to mActivities.result,
            BackupDataType.DAY_RECORDS to mDays.result,
            BackupDataType.SETTINGS to settingsResult,
            BackupDataType.SETTINGS_PERIODS to mPeriods.result,
        )
        return MergeOutcome(write, perType, fixed.warnings)
    }

    private fun added(n: Int) = TypeResult(n, 0, 0)

    /** Name ohne Randleerzeichen und Groß-/Kleinschreibung (D-11). */
    private fun normalized(name: String) = name.trim().lowercase(Locale.ROOT)

    /**
     * Schreibt Importeinträge ohne `id`-Treffer, aber mit Namenstreffer auf die lokale `id` um (`id`-Treffer hat Vorrang).
     * Liefert die umgeschriebene Liste und die Abbildung importierte `id` -> `id` im Ergebnis.
     */
    private fun <T> matchByName(
        local: List<T>,
        imported: List<T>,
        id: (T) -> String,
        name: (T) -> String,
        withId: (T, String) -> T,
    ): Pair<List<T>, Map<String, String>> {
        val localIds = local.mapTo(mutableSetOf(), id)
        val byName = HashMap<String, String>()
        local.sortedBy(id).forEach { byName.putIfAbsent(normalized(name(it)), id(it)) }
        val map = HashMap<String, String>()
        val list = imported.map { item ->
            val own = id(item)
            val target = if (own in localIds) own else byName[normalized(name(item))] ?: own
            map[own] = target
            if (target == own) item else withId(item, target)
        }
        return list to map
    }

    private class Merged<T>(val writes: List<T>, val result: TypeResult)

    /** Zusammenführen über einen Schlüssel: neuer gewinnt, Gleichstand lokal, unbekannte kommen hinzu. */
    private fun <T, K> mergeKeyed(local: List<T>, imported: List<T>, key: (T) -> K, updatedAt: (T) -> Instant): Merged<T> {
        val work = LinkedHashMap<K, T>()
        local.forEach { work[key(it)] = it }
        val written = LinkedHashMap<K, T>()
        val addedKeys = mutableSetOf<K>()
        val updatedKeys = mutableSetOf<K>()
        for (item in imported) {
            val k = key(item)
            val current = work[k]
            if (current == null) {
                work[k] = item
                written[k] = item
                addedKeys += k
            } else if (isNewer(updatedAt(item), updatedAt(current)) && item != current) {
                work[k] = item
                written[k] = item
                if (k !in addedKeys) updatedKeys += k
            }
        }
        val unchanged = (imported.size - addedKeys.size - updatedKeys.size).coerceAtLeast(0)
        return Merged(written.values.toList(), TypeResult(addedKeys.size, updatedKeys.size, unchanged))
    }

    private fun isNewer(imported: Instant, local: Instant) = imported.toEpochMilli() > local.toEpochMilli()

    private fun mergeProfile(local: Profile?, imported: Profile?): Pair<Profile?, TypeResult> = when {
        imported == null -> null to TypeResult(0, 0, 0)
        local == null -> imported to TypeResult(1, 0, 0)
        isNewer(imported.updatedAt, local.updatedAt) && imported != local -> imported to TypeResult(0, 1, 0)
        else -> null to TypeResult(0, 0, 1)
    }

    /** Neueres `updatedAt` gewinnt (Gleichstand lokal), `startDate` ist das frühere beider Werte (D-25, D-42). */
    private fun mergeSettings(local: AppSettings?, imported: AppSettings?): Pair<AppSettings?, TypeResult> {
        if (imported == null) return null to TypeResult(0, 0, 0)
        if (local == null) return imported to TypeResult(0, 1, 0)
        val winner = if (isNewer(imported.updatedAt, local.updatedAt)) imported else local
        val start = listOfNotNull(local.startDate, imported.startDate).minOrNull()
        val result = winner.copy(startDate = start)
        return if (result == local) null to TypeResult(0, 0, 1) else result to TypeResult(0, 1, 0)
    }
}
