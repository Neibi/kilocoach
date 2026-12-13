// Diese Datei ist das ViewModel des KI-Abschnitts der Einstellungen: es verwaltet je Anbieter das Eingabefeld für den API-Key (Speicherung im SecretStore)
// und die Modellliste samt aktivem Modell (AiModelRepository, beide aus core-domain) sowie den Status von Gemini Nano (OnDeviceModel, D-94: Auswahl startet den Download,
// solange er läuft wird alle 2 s neu gelesen). Gespeicherte Keys werden nie gelesen oder angezeigt, nur ob einer vorhanden ist;
// nach dem Speichern wird das Feld geleert. AiSection (AiSection.kt) zeigt den Zustand.
package de.apps.kilocoach.profile.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.repository.AiModelRepository
import de.apps.kilocoach.domain.repository.SecretStore
import de.apps.kilocoach.domain.settings.AiModelConfig
import de.apps.kilocoach.domain.settings.AiProvider
import de.apps.kilocoach.domain.settings.GEMINI_API_KEY
import de.apps.kilocoach.domain.settings.NANO_MODEL
import de.apps.kilocoach.domain.settings.OnDeviceModel
import de.apps.kilocoach.domain.settings.OnDeviceStatus
import de.apps.kilocoach.domain.settings.OPENROUTER_API_KEY
import de.apps.kilocoach.profile.ProfileDependencies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Key-Block eines Anbieters; [input] ist nur der Text im Eingabefeld, der gespeicherte Key steckt nie darin. */
data class AiKeyUiState(
    val input: String = "",
    val keyVisible: Boolean = false,
    val hasKey: Boolean = false,
) {
    // Der Key darf nie über toString (Logs) sichtbar werden.
    override fun toString(): String = "AiKeyUiState(hasKey=$hasKey)"
}

/** Zustand des KI-Abschnitts: ein Key-Block je Anbieter, Modellliste und aktives Modell (`null`, bis die Liste geladen ist). */
data class AiSettingsUiState(
    val keys: Map<AiProvider, AiKeyUiState> = KEY_PROVIDERS.associateWith { AiKeyUiState() },
    /** Wählbare Modelle inkl. Nano als letzte Zeile. */
    val models: List<AiModelConfig> = emptyList(),
    val active: AiModelConfig? = null,
    /** Status von Gemini Nano; `null`, bis er gelesen ist. */
    val nanoStatus: OnDeviceStatus? = null,
) {
    fun key(provider: AiProvider): AiKeyUiState = keys.getValue(provider)

    // Nur der Key-Zustand (ohne Eingabe) und Zähler, nie Texte der Eingabefelder.
    override fun toString(): String = "AiSettingsUiState(keys=$keys, models=${models.size})"
}

/** Anbieter mit eigenem API-Key (Nano braucht keinen). */
internal val KEY_PROVIDERS: List<AiProvider> = AiProvider.entries - AiProvider.NANO

private const val STATUS_POLL_MS = 2_000L

class AiSettingsViewModel(
    private val secretStore: SecretStore,
    private val aiModels: AiModelRepository,
    private val onDevice: OnDeviceModel,
) : ViewModel() {
    private var pollJob: Job? = null

    private val _state = MutableStateFlow(AiSettingsUiState())
    val state: StateFlow<AiSettingsUiState> = _state

    init {
        viewModelScope.launch { KEY_PROVIDERS.forEach { refresh(it) } }
        viewModelScope.launch { refreshStatus() }
        viewModelScope.launch {
            aiModels.observe().collect { s -> _state.update { it.copy(models = s.selectable, active = s.active) } }
        }
    }

    fun onInputChange(provider: AiProvider, text: String) = updateKey(provider) { it.copy(input = text) }

    fun onToggleVisible(provider: AiProvider) = updateKey(provider) { it.copy(keyVisible = !it.keyVisible) }

    /** Speichert den eingegebenen Key (getrimmt) und leert das Feld; leere Eingabe tut nichts. */
    fun onSave(provider: AiProvider) {
        val key = _state.value.key(provider).input.trim()
        if (key.isEmpty()) return
        viewModelScope.launch {
            secretStore.put(secretKey(provider), key)
            updateKey(provider) { it.copy(input = "", keyVisible = false) }
            refresh(provider)
        }
    }

    fun onClear(provider: AiProvider) {
        viewModelScope.launch {
            secretStore.clear(secretKey(provider))
            updateKey(provider) { it.copy(input = "", keyVisible = false) }
            refresh(provider)
        }
    }

    /** Fügt ein Modell hinzu (ID wird im Repository getrimmt; leer oder doppelt wird ignoriert). */
    fun addModel(provider: AiProvider, modelId: String) {
        viewModelScope.launch { aiModels.add(AiModelConfig(provider, modelId)) }
    }

    /** Entfernt ein Modell; der letzte Eintrag bleibt (das Repository lehnt ab). */
    fun removeModel(config: AiModelConfig) {
        viewModelScope.launch { aiModels.remove(config) }
    }

    /** Macht [config] aktiv; Nano nur, wenn das Gerät es kann, und startet dann bei Bedarf den Download. */
    fun setActive(config: AiModelConfig) {
        viewModelScope.launch {
            if (config != NANO_MODEL) {
                aiModels.setActive(config)
                return@launch
            }
            val status = readStatus()
            if (status == OnDeviceStatus.UNAVAILABLE) return@launch
            aiModels.setActive(config)
            if (status == OnDeviceStatus.DOWNLOADABLE) onDevice.startDownload()
            refreshStatus()
        }
    }

    private suspend fun readStatus(): OnDeviceStatus = try {
        onDevice.status()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        OnDeviceStatus.UNAVAILABLE
    }

    /** Liest den Nano-Status und fragt alle 2 s nach, solange der Download läuft. */
    private suspend fun refreshStatus() {
        val status = readStatus()
        _state.update { it.copy(nanoStatus = status) }
        if (status == OnDeviceStatus.DOWNLOADING && pollJob?.isActive != true) {
            pollJob = viewModelScope.launch {
                while (true) {
                    delay(STATUS_POLL_MS)
                    val next = readStatus()
                    _state.update { it.copy(nanoStatus = next) }
                    if (next != OnDeviceStatus.DOWNLOADING) break
                }
            }
        }
    }

    private fun secretKey(provider: AiProvider) = when (provider) {
        AiProvider.OPENROUTER -> OPENROUTER_API_KEY
        AiProvider.GEMINI -> GEMINI_API_KEY
        AiProvider.NANO -> error("Nano hat keinen Key")
    }

    private fun updateKey(provider: AiProvider, f: (AiKeyUiState) -> AiKeyUiState) =
        _state.update { it.copy(keys = it.keys + (provider to f(it.key(provider)))) }

    private suspend fun refresh(provider: AiProvider) {
        val has = !secretStore.get(secretKey(provider)).isNullOrEmpty()
        updateKey(provider) { it.copy(hasKey = has) }
    }

    companion object {
        fun factory(deps: ProfileDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer { AiSettingsViewModel(deps.secretStore, deps.aiModelRepository, deps.onDeviceModel) }
        }
    }
}
