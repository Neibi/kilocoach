// Diese Datei enthält die Room-DAOs für alle Tabellen mit Flow-Abfragen, upsert und delete.
// Sortierung steht in den Abfragen (Zufuhr nach timestamp, Aktivitäten nach id, Gewichte nach Datum und Zeit, Gerichte nach lastUsedAt).
// Zusätzlich gibt es getAll/deleteAll für Export und Import (Aufgabe 07).
// Genutzt werden sie von den Room*Repository-Klassen in data/repository und von den DAO-Tests.
package de.apps.kilocoach.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import de.apps.kilocoach.data.db.entity.ActivityEntryEntity
import de.apps.kilocoach.data.db.entity.ActivityTypeEntity
import de.apps.kilocoach.data.db.entity.DayRecordEntity
import de.apps.kilocoach.data.db.entity.DishEntity
import de.apps.kilocoach.data.db.entity.DrinkTypeEntity
import de.apps.kilocoach.data.db.entity.IntakeEntryEntity
import de.apps.kilocoach.data.db.entity.ProfileEntity
import de.apps.kilocoach.data.db.entity.SettingsPeriodEntity
import de.apps.kilocoach.data.db.entity.WeightEntity
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    /** Alle Zeilen für Export und Import (Aufgabe 07), ohne feste Reihenfolge. */
    @Query("SELECT * FROM profile")
    suspend fun getAll(): List<ProfileEntity>

    @Query("SELECT * FROM profile LIMIT 1")
    fun observe(): Flow<ProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProfileEntity)

    @Query("DELETE FROM profile")
    suspend fun deleteAll()
}

@Dao
interface WeightDao {
    /** Alle Zeilen für Export und Import (Aufgabe 07), ohne feste Reihenfolge. */
    @Query("SELECT * FROM weight")
    suspend fun getAll(): List<WeightEntity>

    /** Leert die Tabelle (Import „Ersetzen“, Aufgabe 07). */
    @Query("DELETE FROM weight")
    suspend fun deleteAll()

    @Query("SELECT * FROM weight ORDER BY logicalDate ASC, timestamp ASC")
    fun observeAll(): Flow<List<WeightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WeightEntity)

    @Query("DELETE FROM weight WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface IntakeDao {
    /** Alle Zeilen für Export und Import (Aufgabe 07), ohne feste Reihenfolge. */
    @Query("SELECT * FROM intake_entry")
    suspend fun getAll(): List<IntakeEntryEntity>

    /** Leert die Tabelle (Import „Ersetzen“, Aufgabe 07). */
    @Query("DELETE FROM intake_entry")
    suspend fun deleteAll()

    @Query("SELECT * FROM intake_entry WHERE logicalDate = :date ORDER BY timestamp ASC, id ASC")
    fun observeDay(date: LogicalDate): Flow<List<IntakeEntryEntity>>

    @Query(
        "SELECT * FROM intake_entry WHERE logicalDate BETWEEN :from AND :to " +
            "ORDER BY logicalDate ASC, timestamp ASC, id ASC",
    )
    fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<IntakeEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: IntakeEntryEntity)

    @Query("DELETE FROM intake_entry WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface DishDao {
    /** Alle Zeilen für Export und Import (Aufgabe 07), ohne feste Reihenfolge. */
    @Query("SELECT * FROM dish")
    suspend fun getAll(): List<DishEntity>

    /** Leert die Tabelle (Import „Ersetzen“, Aufgabe 07). */
    @Query("DELETE FROM dish")
    suspend fun deleteAll()

    @Query("SELECT * FROM dish ORDER BY lastUsedAt IS NULL ASC, lastUsedAt DESC, name ASC")
    fun observeAll(): Flow<List<DishEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DishEntity)

    @Query("DELETE FROM dish WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface DrinkTypeDao {
    /** Alle Zeilen für Export und Import (Aufgabe 07), ohne feste Reihenfolge. */
    @Query("SELECT * FROM drink_type")
    suspend fun getAll(): List<DrinkTypeEntity>

    /** Leert die Tabelle (Import „Ersetzen“, Aufgabe 07). */
    @Query("DELETE FROM drink_type")
    suspend fun deleteAll()

    @Query("SELECT * FROM drink_type ORDER BY name ASC, id ASC")
    fun observeAll(): Flow<List<DrinkTypeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DrinkTypeEntity)

    @Query("DELETE FROM drink_type WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface ActivityTypeDao {
    /** Alle Zeilen für Export und Import (Aufgabe 07), ohne feste Reihenfolge. */
    @Query("SELECT * FROM activity_type")
    suspend fun getAll(): List<ActivityTypeEntity>

    /** Leert die Tabelle (Import „Ersetzen“, Aufgabe 07). */
    @Query("DELETE FROM activity_type")
    suspend fun deleteAll()

    @Query("SELECT * FROM activity_type ORDER BY name ASC, id ASC")
    fun observeAll(): Flow<List<ActivityTypeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ActivityTypeEntity)

    @Query("DELETE FROM activity_type WHERE id = :id")
    suspend fun delete(id: String)
}

/** Aktivitäts-Einträge haben keinen Zeitstempel; stabile Reihenfolge ist daher `logicalDate`, dann `id`. */
@Dao
interface ActivityEntryDao {
    /** Alle Zeilen für Export und Import (Aufgabe 07), ohne feste Reihenfolge. */
    @Query("SELECT * FROM activity_entry")
    suspend fun getAll(): List<ActivityEntryEntity>

    /** Leert die Tabelle (Import „Ersetzen“, Aufgabe 07). */
    @Query("DELETE FROM activity_entry")
    suspend fun deleteAll()

    @Query("SELECT * FROM activity_entry WHERE logicalDate = :date ORDER BY id ASC")
    fun observeDay(date: LogicalDate): Flow<List<ActivityEntryEntity>>

    @Query("SELECT * FROM activity_entry WHERE logicalDate BETWEEN :from AND :to ORDER BY logicalDate ASC, id ASC")
    fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<ActivityEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ActivityEntryEntity)

    @Query("DELETE FROM activity_entry WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM activity_entry WHERE typeId = :typeId)")
    suspend fun hasEntriesForType(typeId: String): Boolean

    @Query("SELECT * FROM activity_entry WHERE typeId = :typeId ORDER BY updatedAt DESC, id ASC LIMIT 1")
    suspend fun lastEntryOfType(typeId: String): ActivityEntryEntity?
}

@Dao
interface DayRecordDao {
    /** Alle Zeilen für Export und Import (Aufgabe 07), ohne feste Reihenfolge. */
    @Query("SELECT * FROM day_record")
    suspend fun getAll(): List<DayRecordEntity>

    /** Leert die Tabelle (Import „Ersetzen“, Aufgabe 07). */
    @Query("DELETE FROM day_record")
    suspend fun deleteAll()

    @Query("SELECT * FROM day_record WHERE logicalDate BETWEEN :from AND :to ORDER BY logicalDate ASC")
    fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<DayRecordEntity>>

    @Query("SELECT * FROM day_record WHERE logicalDate = :date LIMIT 1")
    suspend fun findByDate(date: LogicalDate): DayRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DayRecordEntity)
}

@Dao
interface SettingsPeriodDao {
    /** Alle Zeilen für Export und Import (Aufgabe 07), ohne feste Reihenfolge. */
    @Query("SELECT * FROM settings_period")
    suspend fun getAll(): List<SettingsPeriodEntity>

    /** Leert die Tabelle (Import „Ersetzen“, Aufgabe 07). */
    @Query("DELETE FROM settings_period")
    suspend fun deleteAll()

    @Query("SELECT * FROM settings_period ORDER BY validFrom ASC")
    fun observeAll(): Flow<List<SettingsPeriodEntity>>

    /** `REPLACE` löscht bei gleichem `validFrom` (eindeutiger Index) die ältere Zeile. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SettingsPeriodEntity)

    @Query("DELETE FROM settings_period WHERE id = :id")
    suspend fun delete(id: String)
}
