// Diese Testdatei prüft DataStoreAiModelRepository mit einem Datei-DataStore im temporären Ordner unter Robolectric: Startliste,
// Duplikate, Löschen (aktiv, letzter Eintrag), Aktiv-Wahl, Überleben eines Neustarts (neue Instanz auf derselben Datei) unlesbare Werte und Gemini Nano als aktives Modell.
// Getestet wird DataStoreAiModelRepository.kt in data/settings.
package de.apps.kilocoach.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.apps.kilocoach.domain.settings.AiModelConfig
import de.apps.kilocoach.domain.settings.AiModelsState
import de.apps.kilocoach.domain.settings.AiProvider
import de.apps.kilocoach.domain.settings.DEFAULT_AI_MODELS
import de.apps.kilocoach.domain.settings.NANO_MODEL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class AiModelRepositoryTest {
    private lateinit var file: File
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var dataStore: DataStore<Preferences>

    private val or = DEFAULT_AI_MODELS[0]
    private val gem = DEFAULT_AI_MODELS[1]

    private fun repo() = DataStoreAiModelRepository(dataStore)

    @Before fun setUp() {
        file = File.createTempFile("aimodels", ".preferences_pb").also { it.delete() }
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
    }

    @After fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test fun emptyStoreGivesDefaultListWithFirstActive() = runBlocking {
        val s = repo().observe().first()
        assertEquals(DEFAULT_AI_MODELS, s.models)
        assertEquals(or, s.active)
    }

    @Test fun addDuplicateAndBlankAreIgnored() = runBlocking {
        val r = repo()
        val x = AiModelConfig(AiProvider.OPENROUTER, "qwen/x:free")
        assertTrue(r.add(x.copy(modelId = " qwen/x:free ")))
        assertFalse(r.add(x))
        assertFalse(r.add(AiModelConfig(AiProvider.GEMINI, "  ")))
        assertEquals(listOf(or, gem, x), r.observe().first().models)
    }

    @Test fun removeActiveMakesFirstActiveAndLastCannotBeRemoved() = runBlocking {
        val r = repo()
        r.setActive(gem)
        assertTrue(r.remove(gem))
        assertEquals(AiModelsState(listOf(or), or), r.observe().first())
        assertFalse(r.remove(or))
        assertEquals(listOf(or), r.observe().first().models)
    }

    @Test fun changesSurviveNewInstance() = runBlocking {
        val x = AiModelConfig(AiProvider.GEMINI, "gemini-x")
        repo().apply { add(x); setActive(x) }
        val s = repo().observe().first()
        assertEquals(listOf(or, gem, x), s.models)
        assertEquals(x, s.active)
    }

    @Test fun unreadableStoredValuesGiveDefaults() = runBlocking {
        dataStore.edit {
            it[SettingsKeys.AI_MODELS] = "kaputt{"
            it[SettingsKeys.AI_ACTIVE_MODEL] = "[]"
        }
        assertEquals(AiModelsState.DEFAULT, repo().observe().first())
        dataStore.edit { it[SettingsKeys.AI_MODELS] = "[]" }
        assertEquals(AiModelsState.DEFAULT, repo().observe().first())
    }

    @Test fun unknownActiveFallsBackToFirst() = runBlocking {
        val r = repo()
        r.add(AiModelConfig(AiProvider.GEMINI, "g2"))
        dataStore.edit { it[SettingsKeys.AI_ACTIVE_MODEL] = """{"provider":"GEMINI","modelId":"weg"}""" }
        assertEquals(or, r.observe().first().active)
    }

    @Test fun nanoCanBeActiveAndSurvivesNewInstanceButIsNeverInList() = runBlocking {
        repo().setActive(NANO_MODEL)
        val s = repo().observe().first()
        assertEquals(NANO_MODEL, s.active)
        assertEquals(DEFAULT_AI_MODELS, s.models)
        assertFalse(repo().add(NANO_MODEL))
        assertFalse(repo().remove(NANO_MODEL))
    }
}
