// Diese Datei testet die Room-Repositories (Profil-Singleton) und je einen Roundtrip der übrigen.
// Sie nutzt eine In-Memory-Datenbank unter Robolectric und die Beispiele aus TestData.kt.
// Getestet wird RoomRepositories.kt in data/repository.
package de.apps.kilocoach.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.activityFull
import de.apps.kilocoach.data.activityTypeFull
import de.apps.kilocoach.data.at
import de.apps.kilocoach.data.date
import de.apps.kilocoach.data.db.KilocoachDatabase
import de.apps.kilocoach.data.dishFull
import de.apps.kilocoach.data.drinkType
import de.apps.kilocoach.data.inMemoryDb
import de.apps.kilocoach.data.intakeFull
import de.apps.kilocoach.data.profileFull
import de.apps.kilocoach.data.weightFull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class RoomRepositoriesTest {
    private lateinit var db: KilocoachDatabase

    @Before fun setUp() { db = inMemoryDb() }

    @After fun tearDown() { db.close() }

    @Test fun secondProfileSaveKeepsExactlyOneProfile() = runTest {
        val repo = RoomProfileRepository(db)
        assertNull(repo.observe().first())
        repo.save(profileFull)
        val second = profileFull.copy(id = "p2", heightCm = 175)
        repo.save(second)
        assertEquals(second, repo.observe().first())
        assertEquals(1, db.query("SELECT COUNT(*) FROM profile", null).use { it.moveToFirst(); it.getInt(0) })
    }

    @Test fun upsertKeepsCallerUpdatedAt() = runTest {
        val repo = RoomWeightRepository(db)
        repo.upsert(weightFull)
        assertEquals(weightFull.updatedAt, repo.observeAll().first().single().updatedAt)
    }

    @Test fun roundTripsAndDeletes() = runTest {
        val intake = RoomIntakeRepository(db)
        intake.upsert(intakeFull)
        assertEquals(listOf(intakeFull), intake.observeDay(intakeFull.logicalDate).first())
        assertEquals(listOf(intakeFull), intake.observeRange(date("06-01"), date("06-03")).first())
        intake.delete(intakeFull.id)
        assertEquals(emptyList(), intake.observeDay(intakeFull.logicalDate).first())

        val dish = RoomDishRepository(db)
        dish.upsert(dishFull)
        assertEquals(listOf(dishFull), dish.observeAll().first())
        dish.delete(dishFull.id)
        assertEquals(emptyList(), dish.observeAll().first())

        val drink = RoomDrinkTypeRepository(db)
        drink.upsert(drinkType)
        assertEquals(listOf(drinkType), drink.observeAll().first())
        drink.delete(drinkType.id)
        assertEquals(emptyList(), drink.observeAll().first())

        val type = RoomActivityTypeRepository(db)
        type.upsert(activityTypeFull)
        assertEquals(listOf(activityTypeFull), type.observeAll().first())
        type.delete(activityTypeFull.id)
        assertEquals(emptyList(), type.observeAll().first())

        val act = RoomActivityRepository(db)
        act.upsert(activityFull)
        assertEquals(listOf(activityFull), act.observeDay(activityFull.logicalDate).first())
        assertEquals(listOf(activityFull), act.observeRange(date("06-01"), date("06-01")).first())
        act.delete(activityFull.id)
        assertEquals(emptyList(), act.observeDay(activityFull.logicalDate).first())

        val w = RoomWeightRepository(db)
        w.upsert(weightFull)
        w.delete(weightFull.id)
        assertEquals(emptyList(), w.observeAll().first())
    }
}
