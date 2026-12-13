// Diese Datei testet die DAOs gegen eine In-Memory-Datenbank unter Robolectric (Sortierung, Bereich, upsert, delete, Perioden).
// Die Beispieldaten kommen aus TestData.kt, getestet werden die DAOs aus data/db/dao über KilocoachDatabase.
// Die Repository-Ebene (Profil) deckt RoomRepositoriesTest ab.
package de.apps.kilocoach.data.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.activity
import de.apps.kilocoach.data.at
import de.apps.kilocoach.data.date
import de.apps.kilocoach.data.db.entity.SettingsPeriodEntity
import de.apps.kilocoach.data.dish
import de.apps.kilocoach.data.inMemoryDb
import de.apps.kilocoach.data.intake
import de.apps.kilocoach.data.mapper.toEntity
import de.apps.kilocoach.data.period
import de.apps.kilocoach.data.weight
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class DaoTest {
    private lateinit var db: KilocoachDatabase

    @Before fun setUp() { db = inMemoryDb() }

    @After fun tearDown() { db.close() }

    private suspend fun seedIntake() {
        val dao = db.intakeDao()
        dao.upsert(intake("b", date("06-01"), at("06-01T13:00:00")).toEntity())
        dao.upsert(intake("a", date("06-01"), at("06-01T08:00:00")).toEntity())
        dao.upsert(intake("c", date("06-02"), at("06-02T08:00:00")).toEntity())
    }

    @Test fun intakeDayIsOrderedByTimestamp() = runTest {
        seedIntake()
        assertEquals(listOf("a", "b"), db.intakeDao().observeDay(date("06-01")).first().map { it.id })
    }

    @Test fun intakeRangeIsInclusive() = runTest {
        seedIntake()
        assertEquals(listOf("a", "b", "c"), db.intakeDao().observeRange(date("06-01"), date("06-02")).first().map { it.id })
        assertEquals(listOf("c"), db.intakeDao().observeRange(date("06-02"), date("06-02")).first().map { it.id })
    }

    @Test fun upsertTwiceKeepsOneRow() = runTest {
        val dao = db.intakeDao()
        dao.upsert(intake("a", date("06-01"), at("06-01T08:00:00"), 100).toEntity())
        dao.upsert(intake("a", date("06-01"), at("06-01T08:00:00"), 250).toEntity())
        val rows = dao.observeDay(date("06-01")).first()
        assertEquals(1, rows.size)
        assertEquals(250, rows.single().kcal)
    }

    @Test fun deleteRemovesEntry() = runTest {
        seedIntake()
        db.intakeDao().delete("a")
        assertEquals(listOf("b"), db.intakeDao().observeDay(date("06-01")).first().map { it.id })
    }

    @Test fun explicitLogicalDateIsKept() = runTest {
        // 02:30 Berlin am 06-02 = 00:30 UTC; logicalDate 06-01 bleibt die Quelle der Wahrheit.
        db.intakeDao().upsert(intake("n", date("06-01"), at("06-02T00:30:00")).toEntity())
        assertEquals(1, db.intakeDao().observeDay(date("06-01")).first().size)
        assertEquals(0, db.intakeDao().observeDay(date("06-02")).first().size)
    }

    @Test fun dishesOrderedByLastUsedDescNullsLastThenName() = runTest {
        val dao = db.dishDao()
        dao.upsert(dish("A", "A", at("06-01T10:00:00")).toEntity())
        dao.upsert(dish("B", "B", null).toEntity())
        dao.upsert(dish("C", "C", at("06-01T12:00:00")).toEntity())
        dao.upsert(dish("D", "Aaa", null).toEntity())
        assertEquals(listOf("C", "A", "D", "B"), dao.observeAll().first().map { it.id })
    }

    @Test fun weightsOrderedByDateThenTimestamp() = runTest {
        val dao = db.weightDao()
        dao.upsert(weight("3", date("06-02"), at("06-02T07:00:00")).toEntity())
        dao.upsert(weight("2", date("06-01"), at("06-01T20:00:00")).toEntity())
        dao.upsert(weight("1", date("06-01"), at("06-01T07:00:00")).toEntity())
        assertEquals(listOf("1", "2", "3"), dao.observeAll().first().map { it.id })
    }

    @Test fun secondPeriodWithSameValidFromReplacesFirst() = runTest {
        val dao = db.settingsPeriodDao()
        dao.upsert(period.toEntity())
        dao.upsert(SettingsPeriodEntity("s2", period.updatedAt, period.validFrom, 1.5, 300))
        val rows = dao.observeAll().first()
        assertEquals(listOf("s2"), rows.map { it.id })
        assertEquals(300, rows.single().targetDeficitKcal)
    }

    @Test fun activityExternalIdAndExcludedSurvive() = runTest {
        val dao = db.activityEntryDao()
        dao.upsert(activity("x", date("06-01"), externalId = null).toEntity())
        dao.upsert(activity("y", date("06-01"), externalId = "ext", excluded = true).toEntity())
        val rows = dao.observeDay(date("06-01")).first().associateBy { it.id }
        assertEquals(null, rows.getValue("x").externalId)
        assertEquals("ext", rows.getValue("y").externalId)
        assertEquals(true, rows.getValue("y").excluded)
        assertEquals(false, rows.getValue("x").excluded)
    }
}
