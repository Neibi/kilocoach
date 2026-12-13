// Diese Datei bündelt Testhilfen für die Backup-Tests: Umgebung (In-Memory-DB, DataStore, Backup-Ordner, Clock) und Beispieldaten.
// Jede BackupEnv ist ein eigenes "Gerät"; JSON-Dateien für den Import entstehen durch Export aus einer zweiten Umgebung.
// Genutzt wird sie von RoundtripTest, MergeTest, ValidationTest, MigrationChainTest, SafetyBackupTest und NoSecretTest.
package de.apps.kilocoach.data.backup

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.apps.kilocoach.data.at
import de.apps.kilocoach.data.date
import de.apps.kilocoach.data.db.KilocoachDatabase
import de.apps.kilocoach.data.inMemoryDb
import de.apps.kilocoach.data.mapper.toEntity
import de.apps.kilocoach.data.settings.DataStoreSettingsRepository
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.DayRecord
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.DrinkType
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.repository.ImportMode
import de.apps.kilocoach.domain.repository.ImportResult
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.time.Instant

/** Ein "Gerät": eigene DB, eigener DataStore, eigener Backup-Ordner (existiert zunächst nicht) und feste Clock. */
class BackupEnv(start: Instant = at("07-01T12:00:00")) {
    val db: KilocoachDatabase = inMemoryDb()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val settingsFile = File.createTempFile("settings", ".preferences_pb").also { it.delete() }
    val settings = DataStoreSettingsRepository(
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { settingsFile }),
        db.settingsPeriodDao(),
    )
    val clock = FixedClock(start)
    private val root = Files.createTempDirectory("kilocoach-backup-test").toFile()
    val dir = File(root, "backups")

    fun service(chain: MigrationChain = MigrationChain()) = JsonBackupService(db, settings, clock, dir, chain)

    suspend fun export(chain: MigrationChain = MigrationChain()): String {
        val out = ByteArrayOutputStream()
        service(chain).exportJson(out)
        return out.toString(Charsets.UTF_8)
    }

    suspend fun import(json: String, mode: ImportMode, chain: MigrationChain = MigrationChain()): ImportResult =
        service(chain).import(json.byteInputStream(), mode)

    suspend fun preview(json: String, chain: MigrationChain = MigrationChain()) = service(chain).preview(json.byteInputStream())

    fun backupFiles(): List<String> = dir.listFiles().orEmpty().map { it.name }.sorted()

    fun close() {
        scope.cancel()
        db.close()
        settingsFile.delete()
        root.deleteRecursively()
    }

    suspend fun appSettings(): AppSettings = settings.observe().first()
}

/** Läuft [block] in einer frischen Umgebung und gibt deren Export zurück (z. B. als Importdatei). */
suspend fun fileFrom(block: suspend BackupEnv.() -> Unit): String {
    val env = BackupEnv()
    try {
        env.block()
        return env.export()
    } finally {
        env.close()
    }
}

fun String.input() = ByteArrayInputStream(toByteArray(Charsets.UTF_8))

// --- Beispieldaten -------------------------------------------------------------------------------------------

fun dishOf(id: String, name: String, updated: String, kcal: Int = 300) = Dish(id, at(updated), name, kcal, null)

fun drinkOf(id: String, name: String, updated: String, kcal: Int = 400) = DrinkType(id, at(updated), name, kcal)

fun typeOf(id: String, name: String, updated: String, met: Double = 5.0) = ActivityType(id, at(updated), name, met, null)

fun intakeOf(id: String, day: String, updated: String = "06-01T00:00:00", dishId: String? = null, drinkTypeId: String? = null) =
    IntakeEntry(
        id, at(updated), date(day), at("${day}T12:00:00"), "Essen $id", 100, IntakeSource.MANUAL, dishId, drinkTypeId, null,
    )

fun activityOf(id: String, day: String, typeId: String, updated: String = "06-01T00:00:00") =
    ActivityEntry(id, at(updated), date(day), typeId, 30, null, ActivitySource.MANUAL, null, null, false)

fun dayOf(id: String, day: String, updated: String, closed: Boolean = true) =
    DayRecord(id, at(updated), date(day), closed, if (closed) at(updated) else null)

fun periodOf(id: String, from: String, updated: String, factor: Double = 1.35, deficit: Int = 500) =
    SettingsPeriod(id, at(updated), date(from), factor, deficit)

fun settingsOf(updated: String, start: String?, threshold: Double = 1.0) = AppSettings(
    at(updated), start?.let { date(it) }, null, threshold, 0.75, 1.25,
)

suspend fun BackupEnv.put(vararg items: Any) {
    for (item in items) {
        when (item) {
            is Profile -> db.profileDao().apply { deleteAll(); upsert(item.toEntity()) }
            is WeightMeasurement -> db.weightDao().upsert(item.toEntity())
            is IntakeEntry -> db.intakeDao().upsert(item.toEntity())
            is Dish -> db.dishDao().upsert(item.toEntity())
            is DrinkType -> db.drinkTypeDao().upsert(item.toEntity())
            is ActivityType -> db.activityTypeDao().upsert(item.toEntity())
            is ActivityEntry -> db.activityEntryDao().upsert(item.toEntity())
            is DayRecord -> db.dayRecordDao().upsert(item.toEntity())
            is SettingsPeriod -> db.settingsPeriodDao().upsert(item.toEntity())
            is AppSettings -> settings.save(item)
            else -> error("Unbekannter Typ ${item::class}")
        }
    }
}

/** Datenbestand der Aufgabe: Profil, 3 Gewichte, 4 Zufuhr, 2 Gerichte, 2 Aktivitätstypen, 1 Aktivität, 2 Tage, 2 Perioden, Settings. */
suspend fun BackupEnv.seedFull() = put(
    Profile("p1", at("06-01T08:00:00"), 180, 1990, Sex.FEMALE, date("06-01")),
    WeightMeasurement("w1", at("06-01T07:00:00"), date("06-01"), at("06-01T07:00:00"), 81.5),
    WeightMeasurement("w2", at("06-02T07:00:00"), date("06-02"), at("06-02T07:00:00"), 81.0),
    WeightMeasurement("w3", at("06-03T07:00:00"), date("06-03"), at("06-03T07:00:00"), 80.5),
    dishOf("d1", "Pasta", "06-01T00:00:00"),
    Dish("d2", at("06-01T00:00:00"), "Suppe", 150, at("06-02T12:00:00")),
    ActivityType("t1", at("06-01T00:00:00"), "Rad", null, 8),
    ActivityType("t2", at("06-01T00:00:00"), "Sport", 6.0, null),
    intakeOf("i1", "06-01", dishId = "d1"),
    intakeOf("i2", "06-01"),
    intakeOf("i3", "06-02"),
    intakeOf("i4", "06-03"),
    activityOf("a1", "06-02", "t1"),
    dayOf("r1", "06-01", "06-01T22:00:00"),
    dayOf("r2", "06-02", "06-02T22:00:00", closed = false),
    periodOf("s1", "06-01", "06-01T00:00:00"),
    periodOf("s2", "06-15", "06-15T00:00:00", factor = 1.4, deficit = 400),
    AppSettings(at("06-02T10:00:00"), date("06-01"), 72.5, 1.5, 0.5, 1.5),
)

// --- JSON-Bearbeitung -----------------------------------------------------------------------------------------

fun editRoot(json: String, f: (MutableMap<String, JsonElement>) -> Unit): String {
    val m = Json.parseToJsonElement(json).jsonObject.toMutableMap()
    f(m)
    return JsonObject(m).toString()
}

fun editData(json: String, f: (MutableMap<String, JsonElement>) -> Unit): String = editRoot(json) { root ->
    val data = root.getValue("data").jsonObject.toMutableMap()
    f(data)
    root["data"] = JsonObject(data)
}

/** Ändert in jedem Objekt des Arrays [key] unter `data` die Felder. */
fun editRecords(json: String, key: String, f: (MutableMap<String, JsonElement>) -> Unit): String = editData(json) { data ->
    data[key] = JsonArray(
        data.getValue(key).jsonArray.map { e ->
            val m = e.jsonObject.toMutableMap()
            f(m)
            JsonObject(m)
        },
    )
}
