// Diese Datei testet DataStoreSettingsRepository: Startwerte, Speichern und Neuladen aller Felder sowie die Perioden in Room.
// Sie nutzt einen Datei-DataStore im temporären Ordner und eine In-Memory-Datenbank unter Robolectric.
// Getestet wird DataStoreSettingsRepository.kt in data/settings.
package de.apps.kilocoach.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.data.at
import de.apps.kilocoach.data.date
import de.apps.kilocoach.data.db.KilocoachDatabase
import de.apps.kilocoach.data.inMemoryDb
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.SettingsPeriod
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {
    private lateinit var db: KilocoachDatabase
    private lateinit var file: File
    private var scope = newScope()
    private lateinit var dataStore: DataStore<Preferences>

    private fun newScope() = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun repo() = DataStoreSettingsRepository(dataStore, db.settingsPeriodDao())

    @Before fun setUp() {
        db = inMemoryDb()
        file = File.createTempFile("settings", ".preferences_pb").also { it.delete() }
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
    }

    @After fun tearDown() {
        scope.cancel()
        db.close()
        file.delete()
    }

    private val full = AppSettings(
        updatedAt = at("06-01T10:00:00"),
        startDate = date("06-01"),
        targetWeightKg = 72.5,
        divergenceThresholdKg = 1.5,
        portionFactorSmall = 0.5,
        portionFactorLarge = 1.5,
        eveningReminderEnabled = false,
        eveningReminderTime = java.time.LocalTime.of(19, 30),
        stepBaseline = 4500,
    )

    private fun period(id: String, from: String, factor: Double, deficit: Int) =
        SettingsPeriod(id, at("06-01T00:00:00"), date(from), factor, deficit)

    @Test fun freshStateHasDefaults() = runBlocking {
        val s = repo().observe().first()
        assertEquals(Instant.EPOCH, s.updatedAt)
        assertNull(s.startDate)
        assertNull(s.targetWeightKg)
        assertEquals(1.0, s.divergenceThresholdKg)
        assertEquals(0.75, s.portionFactorSmall)
        assertEquals(1.25, s.portionFactorLarge)
        assertEquals(true, s.eveningReminderEnabled)
        assertEquals(java.time.LocalTime.of(22, 0), s.eveningReminderTime)
        assertEquals(3000, s.stepBaseline)
    }

    @Test fun saveAndReloadAllFields() = runBlocking {
        repo().save(full)
        assertEquals(full, repo().observe().first())
    }

    @Test fun nullableFieldsCanBeResetToNull() = runBlocking {
        val r = repo()
        r.save(full)
        r.save(full.copy(startDate = null, targetWeightKg = null))
        val s = r.observe().first()
        assertNull(s.startDate)
        assertNull(s.targetWeightKg)
        assertEquals(1.5, s.divergenceThresholdKg)
    }

    @Test fun updatedAtIsStoredAsGiven() = runBlocking {
        val stamp = Instant.ofEpochMilli(1_234_567L)
        repo().save(full.copy(updatedAt = stamp))
        assertEquals(stamp, repo().observe().first().updatedAt)
    }

    @Test fun newRepositoryOnSameFileSeesSavedValue() = runBlocking {
        repo().save(full.copy(divergenceThresholdKg = 1.5))
        // cancelAndJoin statt cancel: Erst wenn der alte Scope beendet ist, gibt DataStore die Datei frei.
        // Sonst meldet die neue Instanz auf langsamen Rechnern (CI) "multiple DataStores active".
        scope.coroutineContext.job.cancelAndJoin()
        scope = newScope()
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        assertEquals(1.5, repo().observe().first().divergenceThresholdKg)
    }

    @Test fun periodsAreSortedAscending() = runBlocking {
        val r = repo()
        r.upsertPeriod(period("b", "06-10", 1.3, 250))
        r.upsertPeriod(period("a", "06-01", 1.2, 300))
        val list = r.observePeriods().first()
        assertEquals(listOf(date("06-01"), date("06-10")), list.map { it.validFrom })
    }

    @Test fun periodWithSameValidFromReplacesExisting() = runBlocking {
        val r = repo()
        r.upsertPeriod(period("a", "06-01", 1.2, 300))
        r.upsertPeriod(period("b", "06-10", 1.3, 250))
        r.upsertPeriod(period("c", "06-10", 1.4, 250))
        val list = r.observePeriods().first()
        assertEquals(2, list.size)
        assertEquals(1.4, list[1].baseFactor)
        assertEquals("c", list[1].id)
    }
}
