// Diese Datei testet Export, Vorschau und Import (REPLACE) von JsonBackupService als Roundtrip über zwei getrennte Umgebungen.
// Sie prüft Byte-Identität, Vorschau-Zahlen, dass die Vorschau nichts ändert, und dass kein Feld beim Roundtrip verloren geht.
// Getestet werden JsonBackupService.kt, DtoMapper.kt und dto/BackupDto.kt; Hilfen stehen in BackupTestSupport.kt.
package de.apps.kilocoach.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.at
import de.apps.kilocoach.data.backup.dto.ActivityDto
import de.apps.kilocoach.data.backup.dto.ActivityTypeDto
import de.apps.kilocoach.data.backup.dto.DayRecordDto
import de.apps.kilocoach.data.backup.dto.DishDto
import de.apps.kilocoach.data.backup.dto.DrinkTypeDto
import de.apps.kilocoach.data.backup.dto.IntakeDto
import de.apps.kilocoach.data.backup.dto.ProfileDto
import de.apps.kilocoach.data.backup.dto.SettingsDto
import de.apps.kilocoach.data.backup.dto.SettingsPeriodDto
import de.apps.kilocoach.data.backup.dto.WeightDto
import de.apps.kilocoach.data.date
import de.apps.kilocoach.data.mapper.toDomain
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
import de.apps.kilocoach.domain.repository.BackupDataType
import de.apps.kilocoach.domain.repository.ImportMode
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.Modifier
import kotlin.reflect.KClass
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class RoundtripTest {
    private lateinit var source: BackupEnv
    private lateinit var target: BackupEnv

    @Before fun setUp() {
        source = BackupEnv()
        target = BackupEnv()
    }

    @After fun tearDown() {
        source.close()
        target.close()
    }

    @Test fun exportImportReplaceExportIsByteIdentical() = runBlocking {
        source.seedFull()
        val first = source.export()
        val result = target.import(first, ImportMode.REPLACE)
        val second = target.export()
        assertEquals(first, second)
        assertEquals(3, result.perType.getValue(BackupDataType.WEIGHTS).added)
        assertTrue(first.contains("\"schemaVersion\": 1"))
        assertTrue(first.contains("\"exportedAt\": \"2025-07-01T12:00:00Z\""))
    }

    @Test fun exportOfEmptyDatabaseIsValidAndRoundtrips() = runBlocking {
        val first = source.export()
        target.import(first, ImportMode.REPLACE)
        assertEquals(first, target.export())
    }

    @Test fun previewReportsCountsPeriodAndVersion() = runBlocking {
        source.seedFull()
        val preview = target.preview(source.export())
        assertEquals(1, preview.schemaVersion)
        assertEquals(at("07-01T12:00:00"), preview.exportedAt)
        assertEquals(
            mapOf(
                BackupDataType.PROFILE to 1, BackupDataType.WEIGHTS to 3, BackupDataType.INTAKE to 4,
                BackupDataType.DISHES to 2, BackupDataType.DRINK_TYPES to 0, BackupDataType.ACTIVITY_TYPES to 2,
                BackupDataType.ACTIVITIES to 1, BackupDataType.DAY_RECORDS to 2, BackupDataType.SETTINGS to 1,
                BackupDataType.SETTINGS_PERIODS to 2,
            ),
            preview.counts,
        )
        assertEquals(date("06-01"), preview.dateFrom)
        assertEquals(date("06-03"), preview.dateTo)
        assertTrue(preview.errors.isEmpty())
        assertTrue(preview.warnings.isEmpty())
        assertEquals(false, preview.needsMigration)
    }

    @Test fun previewChangesNothing() = runBlocking {
        source.seedFull()
        target.put(dishOf("x", "Lokal", "05-01T00:00:00"), settingsOf("05-01T00:00:00", "05-01"))
        val file = source.export()
        val before = target.export()
        target.preview(file)
        assertEquals(before, target.export())
        assertTrue(target.backupFiles().isEmpty())
    }

    @Test fun exportIsDeterministicAndSorted() = runBlocking {
        source.put(
            intakeOf("b", "06-02"), intakeOf("a", "06-02"), intakeOf("z", "06-01"),
            dishOf("d9", "Z", "06-01T00:00:00"), dishOf("d1", "A", "06-01T00:00:00"),
        )
        val json = source.export()
        assertTrue(json.indexOf("\"z\"") < json.indexOf("\"a\""))
        assertTrue(json.indexOf("\"a\"") < json.indexOf("\"b\""))
        assertTrue(json.indexOf("\"d1\"") < json.indexOf("\"d9\""))
        assertEquals(json, source.export())
    }

    /** Jedes Feld (auch jedes nullbare) hat einen eigenen Nicht-Default-Wert; nach dem Roundtrip muss alles gleich sein. */
    @Test fun roundtripKeepsEveryFieldOfEveryType() = runBlocking {
        val profile = Profile("p-x", at("01-02T03:04:05.678"), 171, 1987, Sex.MALE, date("03-04"))
        val weight = WeightMeasurement("w-x", at("02-03T04:05:06.789"), date("02-03"), at("02-03T05:06:07.891"), 77.7)
        val intake = IntakeEntry(
            "i-x", at("03-04T05:06:07.123"), date("03-04"), at("03-04T06:07:08.234"), "Cola Zero", 42,
            IntakeSource.DRINK, "d-x", "dt-x", 0.33,
        )
        val dish = Dish("d-x", at("04-05T06:07:08.345"), "Käse-Spätzle", 612, at("04-06T07:08:09.456"))
        val drink = DrinkType("dt-x", at("05-06T07:08:09.567"), "Spezi", 391, listOf(100, 750))
        val type = ActivityType("t-x", at("06-07T08:09:10.678"), "Rad", 7.5, 66)
        val activity = ActivityEntry(
            "a-x", at("07-08T09:10:11.789"), date("07-08"), "t-x", 47, 13.25, ActivitySource.HEALTH_CONNECT, "com.app.x", "ext-9", true, 8234,
        )
        val day = DayRecord("r-x", at("08-09T10:11:12.891"), date("08-09"), true, at("08-09T22:23:24.912"))
        val period = SettingsPeriod("s-x", at("09-10T11:12:13.123"), date("09-10"), 1.45, 350)
        val settings = AppSettings(at("10-11T12:13:14.234"), date("10-12"), 69.9, 2.5, 0.6, 1.7, false, java.time.LocalTime.of(18, 45))
        source.put(profile, weight, intake, dish, drink, type, activity, day, period, settings)

        target.import(source.export(), ImportMode.REPLACE)

        val db = target.db
        assertEquals(profile, db.profileDao().getAll().single().toDomain())
        assertEquals(weight, db.weightDao().getAll().single().toDomain())
        assertEquals(intake, db.intakeDao().getAll().single().toDomain())
        assertEquals(dish, db.dishDao().getAll().single().toDomain())
        assertEquals(drink, db.drinkTypeDao().getAll().single().toDomain())
        assertEquals(type, db.activityTypeDao().getAll().single().toDomain())
        assertEquals(activity, db.activityEntryDao().getAll().single().toDomain())
        assertEquals(day, db.dayRecordDao().getAll().single().toDomain())
        assertEquals(period, db.settingsPeriodDao().getAll().single().toDomain())
        assertEquals(settings, target.appSettings())
    }

    /** Dateien vor D-78 kennen `amountsMl` nicht: Import setzt den Standard 0,2 / 0,33 / 0,5 l; ungültige Mengen werden bereinigt. */
    @Test fun importOfFileWithoutAmountsUsesDefault() = runBlocking {
        source.put(DrinkType("dt-a", at("05-06T07:08:09"), "Spezi", 391, listOf(100, 750)))
        val json = source.export()
        assertTrue(json.contains("\"amountsMl\""))
        val old = editData(json) { data ->
            data["drinkTypes"] = kotlinx.serialization.json.JsonArray(
                data.getValue("drinkTypes").jsonArray.map { e -> kotlinx.serialization.json.JsonObject(e.jsonObject - "amountsMl") },
            )
        }
        target.import(old, ImportMode.REPLACE)
        assertEquals(listOf(200, 330, 500), target.db.drinkTypeDao().getAll().single().toDomain().amountsMl)

        val bad = editRecords(json, "drinkTypes") {
            it["amountsMl"] = kotlinx.serialization.json.JsonArray(listOf(250, 500, 5).map { n -> kotlinx.serialization.json.JsonPrimitive(n) })
        }
        target.import(bad, ImportMode.REPLACE)
        assertEquals(listOf(500), target.db.drinkTypeDao().getAll().single().toDomain().amountsMl)
    }

    /** Der Schritte-Sockel (D-96) übersteht Export und Import; Dateien ohne Feld ergeben 3000, Werte außerhalb werden begrenzt. */
    @Test fun stepBaselineRoundtripAndOldFiles() = runBlocking {
        source.put(AppSettings(at("10-11T12:13:14"), date("10-12"), null, 1.0, 0.75, 1.25, stepBaseline = 5500))
        val json = source.export()
        target.import(json, ImportMode.REPLACE)
        assertEquals(5500, target.appSettings().stepBaseline)

        val old = editData(json) { data ->
            data["settings"] = kotlinx.serialization.json.JsonObject(data.getValue("settings").jsonObject - "stepBaseline")
        }
        target.import(old, ImportMode.REPLACE)
        assertEquals(3000, target.appSettings().stepBaseline)

        val high = editData(json) { data ->
            data["settings"] = kotlinx.serialization.json.JsonObject(
                data.getValue("settings").jsonObject + ("stepBaseline" to kotlinx.serialization.json.JsonPrimitive(99999)),
            )
        }
        target.import(high, ImportMode.REPLACE)
        assertEquals(10000, target.appSettings().stepBaseline)
    }

    /** Dateien vor Aufgabe 18 kennen die Abend-Erinnerung nicht: Import setzt an und 22:00 (D-79); unlesbare oder zu frühe Zeit wird bereinigt. */
    @Test fun importOfFileWithoutReminderUsesDefaults() = runBlocking {
        source.put(AppSettings(at("10-11T12:13:14"), date("10-12"), 69.9, 2.5, 0.6, 1.7, false, java.time.LocalTime.of(18, 45)))
        val json = source.export()
        assertTrue(json.contains("\"eveningReminderTime\": \"18:45\""))
        val old = editData(json) { data ->
            data["settings"] = kotlinx.serialization.json.JsonObject(
                data.getValue("settings").jsonObject - "eveningReminderEnabled" - "eveningReminderTime",
            )
        }
        target.import(old, ImportMode.REPLACE)
        val s = target.appSettings()
        assertEquals(true, s.eveningReminderEnabled)
        assertEquals(java.time.LocalTime.of(22, 0), s.eveningReminderTime)

        val early = editData(json) { data ->
            data["settings"] = kotlinx.serialization.json.JsonObject(
                data.getValue("settings").jsonObject + ("eveningReminderTime" to kotlinx.serialization.json.JsonPrimitive("07:30")),
            )
        }
        target.import(early, ImportMode.REPLACE)
        assertEquals(java.time.LocalTime.of(12, 0), target.appSettings().eveningReminderTime)
    }

    /** Neues Feld im Modell ohne DTO-Feld (oder umgekehrt) fällt hier auf, bevor es still verloren geht. */
    @Test fun dtoClassesHaveExactlyTheFieldsOfTheirModels() {
        val pairs: List<Pair<KClass<*>, KClass<*>>> = listOf(
            ProfileDto::class to Profile::class,
            WeightDto::class to WeightMeasurement::class,
            IntakeDto::class to IntakeEntry::class,
            DishDto::class to Dish::class,
            DrinkTypeDto::class to DrinkType::class,
            ActivityTypeDto::class to ActivityType::class,
            ActivityDto::class to ActivityEntry::class,
            DayRecordDto::class to DayRecord::class,
            SettingsDto::class to AppSettings::class,
            SettingsPeriodDto::class to SettingsPeriod::class,
        )
        for ((dto, model) in pairs) {
            assertEquals(fieldNames(model), fieldNames(dto), "Felder von ${dto.simpleName} und ${model.simpleName}")
        }
    }

    @Test fun dtosCarryNoRoomAnnotations() {
        val dtos = listOf(
            ProfileDto::class, WeightDto::class, IntakeDto::class, DishDto::class, DrinkTypeDto::class, ActivityTypeDto::class,
            ActivityDto::class, DayRecordDto::class, SettingsDto::class, SettingsPeriodDto::class,
        )
        for (dto in dtos) {
            val names = (dto.java.annotations.map { it.annotationClass.java.name } +
                dto.java.declaredFields.flatMap { f -> f.annotations.map { it.annotationClass.java.name } })
            assertTrue(names.none { it.startsWith("androidx.room") }, "${dto.simpleName}: $names")
        }
    }

    private fun fieldNames(c: KClass<*>): Set<String> =
        c.java.declaredFields.filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic }.map { it.name }.toSet()
}
