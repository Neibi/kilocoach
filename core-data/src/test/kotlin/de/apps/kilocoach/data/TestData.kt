// Diese Datei bündelt Testhilfen für core-data: Datenbank-Fabrik (In-Memory) und Beispielobjekte aller Modelle.
// Die Beispiele gibt es mit allen nullbaren Feldern gesetzt (full) und leer (sparse).
// Genutzt wird sie von den DAO-, Repository-, Mapper- und Seeder-Tests.
package de.apps.kilocoach.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.apps.kilocoach.data.db.KilocoachDatabase
import de.apps.kilocoach.domain.energy.Sex
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivitySource
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.model.DayRecord
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.DrinkType
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.IntakeSource
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import java.time.Instant

fun inMemoryDb(): KilocoachDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), KilocoachDatabase::class.java)
        .allowMainThreadQueries()
        .build()

fun date(text: String) = LogicalDate.parse("2025-$text")

fun at(text: String): Instant = Instant.parse("2025-${text}Z")

fun intake(id: String, date: LogicalDate, ts: Instant, kcal: Int = 100) =
    IntakeEntry(id, ts, date, ts, "Essen $id", kcal, IntakeSource.MANUAL, null, null, null)

fun weight(id: String, date: LogicalDate, ts: Instant, kg: Double = 80.0) = WeightMeasurement(id, ts, date, ts, kg)

fun activity(id: String, date: LogicalDate, externalId: String? = null, excluded: Boolean = false) =
    ActivityEntry(id, at("06-01T10:00:00"), date, "t1", 30, null, ActivitySource.MANUAL, null, externalId, excluded)

fun dish(id: String, name: String, lastUsedAt: Instant?) = Dish(id, at("06-01T00:00:00"), name, 300, lastUsedAt)

val profileFull = Profile("p1", at("06-01T08:00:00"), 180, 1990, Sex.FEMALE, date("06-01"))
val weightFull = weight("w1", date("06-01"), at("06-01T07:00:00"), 81.5)
val intakeFull = IntakeEntry(
    "i1", at("06-01T12:00:00"), date("06-01"), at("06-01T12:30:00"), "Cola", 140,
    IntakeSource.DRINK, "d1", "dt1", 0.33,
    drinkTaps = mapOf(330 to 2, 500 to 1),
)
val intakeSparse = intake("i2", date("06-01"), at("06-01T12:30:00"))
val dishFull = dish("d1", "Pasta", at("06-01T12:00:00"))
val dishSparse = dish("d2", "Suppe", null)
val drinkType = DrinkType("dt1", at("06-01T00:00:00"), "Cola", 420, listOf(330, 500, 1000))
val activityTypeFull = ActivityType("t1", at("06-01T00:00:00"), "Rad", 8.0, 8)
val activityTypeSparse = ActivityType("t2", at("06-01T00:00:00"), "Sport", null, null)
val activityFull = ActivityEntry(
    "a1", at("06-01T10:00:00"), date("06-01"), "t1", 45, 12.5, ActivitySource.HEALTH_CONNECT, "com.app", "ext-1", true,
)
val activitySparse = activity("a2", date("06-01"))
val dayFull = DayRecord("r1", at("06-01T22:00:00"), date("06-01"), true, at("06-01T22:00:00"))
val daySparse = DayRecord("r2", at("06-02T22:00:00"), date("06-02"), false, null)
val period = SettingsPeriod("s1", at("06-01T00:00:00"), date("06-01"), 1.35, 500)
