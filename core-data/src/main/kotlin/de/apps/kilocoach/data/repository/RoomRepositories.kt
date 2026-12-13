// Diese Datei enthält die Room-Implementierungen der acht Repository-Interfaces aus core-domain.
// Eingaben sind die DAOs der KilocoachDatabase; Ausgaben sind Domain-Modelle als Flow.
// Genutzt werden sie von der Verdrahtung in :app (AppContainer) und von RoomRepositoriesTest.
package de.apps.kilocoach.data.repository

import androidx.room.withTransaction
import de.apps.kilocoach.data.db.KilocoachDatabase
import de.apps.kilocoach.data.mapper.toDomain
import de.apps.kilocoach.data.mapper.toEntity
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.model.DayRecord
import de.apps.kilocoach.domain.model.Dish
import de.apps.kilocoach.domain.model.DrinkType
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import de.apps.kilocoach.domain.repository.DayRepository
import de.apps.kilocoach.domain.repository.DishRepository
import de.apps.kilocoach.domain.repository.DrinkTypeRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Es gibt immer höchstens ein Profil: `save` löscht alle Zeilen und legt das übergebene an (Id der letzten Speicherung). */
class RoomProfileRepository(private val db: KilocoachDatabase) : ProfileRepository {
    private val dao = db.profileDao()

    override fun observe(): Flow<Profile?> = dao.observe().map { it?.toDomain() }

    override suspend fun save(profile: Profile) {
        db.withTransaction {
            dao.deleteAll()
            dao.upsert(profile.toEntity())
        }
    }
}

class RoomWeightRepository(db: KilocoachDatabase) : WeightRepository {
    private val dao = db.weightDao()

    override fun observeAll(): Flow<List<WeightMeasurement>> = dao.observeAll().map { l -> l.map { it.toDomain() } }

    override suspend fun upsert(m: WeightMeasurement) = dao.upsert(m.toEntity())

    override suspend fun delete(id: String) = dao.delete(id)
}

class RoomIntakeRepository(db: KilocoachDatabase) : IntakeRepository {
    private val dao = db.intakeDao()

    override fun observeDay(date: LogicalDate): Flow<List<IntakeEntry>> =
        dao.observeDay(date).map { l -> l.map { it.toDomain() } }

    override fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<IntakeEntry>> =
        dao.observeRange(from, to).map { l -> l.map { it.toDomain() } }

    override suspend fun upsert(entry: IntakeEntry) = dao.upsert(entry.toEntity())

    override suspend fun delete(id: String) = dao.delete(id)
}

class RoomDishRepository(db: KilocoachDatabase) : DishRepository {
    private val dao = db.dishDao()

    override fun observeAll(): Flow<List<Dish>> = dao.observeAll().map { l -> l.map { it.toDomain() } }

    override suspend fun upsert(item: Dish) = dao.upsert(item.toEntity())

    override suspend fun delete(id: String) = dao.delete(id)
}

class RoomDrinkTypeRepository(db: KilocoachDatabase) : DrinkTypeRepository {
    private val dao = db.drinkTypeDao()

    override fun observeAll(): Flow<List<DrinkType>> = dao.observeAll().map { l -> l.map { it.toDomain() } }

    override suspend fun upsert(item: DrinkType) = dao.upsert(item.toEntity())

    override suspend fun delete(id: String) = dao.delete(id)
}

/** Kein Löschschutz auf dieser Ebene; den Schutz bietet der Use Case `DeleteActivityType` (Aufgabe 14). */
class RoomActivityTypeRepository(db: KilocoachDatabase) : ActivityTypeRepository {
    private val dao = db.activityTypeDao()

    override fun observeAll(): Flow<List<ActivityType>> = dao.observeAll().map { l -> l.map { it.toDomain() } }

    override suspend fun upsert(item: ActivityType) = dao.upsert(item.toEntity())

    override suspend fun delete(id: String) = dao.delete(id)
}

class RoomActivityRepository(db: KilocoachDatabase) : ActivityRepository {
    private val dao = db.activityEntryDao()

    override fun observeDay(date: LogicalDate): Flow<List<ActivityEntry>> =
        dao.observeDay(date).map { l -> l.map { it.toDomain() } }

    override fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<ActivityEntry>> =
        dao.observeRange(from, to).map { l -> l.map { it.toDomain() } }

    override suspend fun upsert(entry: ActivityEntry) = dao.upsert(entry.toEntity())

    override suspend fun delete(id: String) = dao.delete(id)

    override suspend fun hasEntriesForType(typeId: String): Boolean = dao.hasEntriesForType(typeId)

    override suspend fun lastEntryOfType(typeId: String): ActivityEntry? = dao.lastEntryOfType(typeId)?.toDomain()
}

/** Nur lesend (D-81): `closed` bleibt in Room und Export, wird aber nicht mehr geschrieben oder ausgewertet. */
class RoomDayRepository(
    db: KilocoachDatabase,
) : DayRepository {
    private val dao = db.dayRecordDao()

    override fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<DayRecord>> =
        dao.observeRange(from, to).map { l -> l.map { it.toDomain() } }
}
