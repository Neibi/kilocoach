// Diese Testdatei prüft AiSettingsViewModel mit Fake-SecretStore und FakeAiModelRepository: Speichern ruft put je Anbieter genau einmal auf, der UI-Zustand
// enthält den Key danach nicht (Feld geleert, auch nicht in toString), Löschen entfernt ihn, leere Eingaben schreiben nichts, und die Modellliste
// lässt sich ergänzen, aktiv setzen und kürzen (nie unter einen Eintrag). Gemini Nano (Fake-OnDeviceModel): Auswahl startet den Download genau einmal,
// UNAVAILABLE ist nicht wählbar, Nano ist nicht löschbar und steht als letzte Zeile der Liste.
package de.apps.kilocoach.profile.settings

import de.apps.kilocoach.domain.fake.FakeAiModelRepository
import de.apps.kilocoach.domain.repository.SecretStore
import de.apps.kilocoach.domain.settings.AiModelConfig
import de.apps.kilocoach.domain.settings.AiProvider
import de.apps.kilocoach.domain.settings.DEFAULT_AI_MODELS
import de.apps.kilocoach.domain.settings.GEMINI_API_KEY
import de.apps.kilocoach.domain.settings.NANO_MODEL
import de.apps.kilocoach.domain.settings.OnDeviceModel
import de.apps.kilocoach.domain.settings.OnDeviceStatus
import de.apps.kilocoach.domain.settings.OPENROUTER_API_KEY
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class RecordingSecretStore : SecretStore {
    val values = mutableMapOf<String, String>()
    var putCalls = 0
    override suspend fun get(key: String): String? = values[key]
    override suspend fun put(key: String, value: String) { putCalls++; values[key] = value }
    override suspend fun clear(key: String) { values.remove(key) }
}

private class FakeOnDevice(var current: OnDeviceStatus) : OnDeviceModel {
    var downloads = 0
    override suspend fun status() = current
    override fun startDownload() {
        downloads++
        current = OnDeviceStatus.DOWNLOADING
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AiSettingsViewModelTest {
    private val or = DEFAULT_AI_MODELS[0]
    private val gem = DEFAULT_AI_MODELS[1]

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun vm(store: SecretStore = RecordingSecretStore(), onDevice: OnDeviceModel = FakeOnDevice(OnDeviceStatus.UNAVAILABLE)) =
        AiSettingsViewModel(store, FakeAiModelRepository(), onDevice)

    @Test fun saveStoresKeyOnceAndStateHasNoKey() {
        val store = RecordingSecretStore()
        val vm = vm(store)
        assertFalse(vm.state.value.key(AiProvider.OPENROUTER).hasKey)
        vm.onInputChange(AiProvider.OPENROUTER, " sk-abc ")
        vm.onSave(AiProvider.OPENROUTER)
        assertEquals(1, store.putCalls)
        assertEquals("sk-abc", store.values[OPENROUTER_API_KEY])
        assertNull(store.values[GEMINI_API_KEY])
        val state = vm.state.value
        assertTrue(state.key(AiProvider.OPENROUTER).hasKey)
        assertFalse(state.key(AiProvider.GEMINI).hasKey)
        assertEquals("", state.key(AiProvider.OPENROUTER).input)
        assertFalse(state.toString().contains("sk-abc"))
    }

    @Test fun saveGeminiKeyUsesGeminiSlot() {
        val store = RecordingSecretStore()
        val vm = vm(store)
        vm.onInputChange(AiProvider.GEMINI, "g-key")
        assertFalse(vm.state.value.toString().contains("g-key"))
        vm.onSave(AiProvider.GEMINI)
        assertEquals("g-key", store.values[GEMINI_API_KEY])
        assertNull(store.values[OPENROUTER_API_KEY])
        assertTrue(vm.state.value.key(AiProvider.GEMINI).hasKey)
        assertFalse(vm.state.value.toString().contains("g-key"))
    }

    @Test fun clearRemovesKey() {
        val store = RecordingSecretStore().apply { values[OPENROUTER_API_KEY] = "sk-abc" }
        val vm = vm(store)
        assertTrue(vm.state.value.key(AiProvider.OPENROUTER).hasKey)
        vm.onClear(AiProvider.OPENROUTER)
        assertNull(store.values[OPENROUTER_API_KEY])
        assertFalse(vm.state.value.key(AiProvider.OPENROUTER).hasKey)
    }

    @Test fun blankInputWritesNothing() {
        val store = RecordingSecretStore()
        val vm = vm(store)
        vm.onInputChange(AiProvider.GEMINI, "   ")
        vm.onSave(AiProvider.GEMINI)
        assertEquals(0, store.putCalls)
    }

    @Test fun toggleVisibility() {
        val vm = vm()
        vm.onToggleVisible(AiProvider.GEMINI)
        assertTrue(vm.state.value.key(AiProvider.GEMINI).keyVisible)
        assertFalse(vm.state.value.key(AiProvider.OPENROUTER).keyVisible)
        vm.onToggleVisible(AiProvider.GEMINI)
        assertFalse(vm.state.value.key(AiProvider.GEMINI).keyVisible)
    }

    @Test fun stateStartsWithDefaultModels() {
        val s = vm().state.value
        assertEquals(DEFAULT_AI_MODELS + NANO_MODEL, s.models)
        assertEquals(or, s.active)
    }

    @Test fun addSetActiveAndRemoveModels() {
        val vm = vm()
        vm.addModel(AiProvider.GEMINI, " gemini-x ")
        val x = AiModelConfig(AiProvider.GEMINI, "gemini-x")
        assertEquals(listOf(or, gem, x, NANO_MODEL), vm.state.value.models)
        vm.addModel(AiProvider.GEMINI, "gemini-x")
        vm.addModel(AiProvider.GEMINI, "  ")
        assertEquals(4, vm.state.value.models.size)
        vm.setActive(x)
        assertEquals(x, vm.state.value.active)
        vm.removeModel(x)
        assertEquals(or, vm.state.value.active)
        vm.removeModel(gem)
        vm.removeModel(or)
        assertEquals(listOf(or, NANO_MODEL), vm.state.value.models)
    }

    @Test fun selectingDownloadableNanoStartsDownloadOnce() {
        val fake = FakeOnDevice(OnDeviceStatus.DOWNLOADABLE)
        val vm = vm(onDevice = fake)
        vm.setActive(NANO_MODEL)
        vm.setActive(NANO_MODEL)
        assertEquals(NANO_MODEL, vm.state.value.active)
        assertEquals(1, fake.downloads)
        assertEquals(OnDeviceStatus.DOWNLOADING, vm.state.value.nanoStatus)
    }

    @Test fun selectingAvailableNanoDoesNotDownload() {
        val fake = FakeOnDevice(OnDeviceStatus.AVAILABLE)
        val vm = vm(onDevice = fake)
        vm.setActive(NANO_MODEL)
        assertEquals(NANO_MODEL, vm.state.value.active)
        assertEquals(0, fake.downloads)
    }

    @Test fun unavailableNanoCannotBeSelected() {
        val fake = FakeOnDevice(OnDeviceStatus.UNAVAILABLE)
        val vm = vm(onDevice = fake)
        vm.setActive(NANO_MODEL)
        assertEquals(or, vm.state.value.active)
        assertEquals(0, fake.downloads)
        assertEquals(OnDeviceStatus.UNAVAILABLE, vm.state.value.nanoStatus)
    }

    @Test fun nanoCannotBeRemoved() {
        val vm = vm(onDevice = FakeOnDevice(OnDeviceStatus.AVAILABLE))
        vm.setActive(NANO_MODEL)
        vm.removeModel(NANO_MODEL)
        assertEquals(NANO_MODEL, vm.state.value.active)
        assertEquals(DEFAULT_AI_MODELS + NANO_MODEL, vm.state.value.models)
    }
}
