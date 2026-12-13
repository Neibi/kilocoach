// Diese Datei ist das ViewModel des Daten-Abschnitts der Einstellungen: JSON-Export, CSV-Export und Import mit Vorschau und Moduswahl.
// Die Datei-Streams öffnet DataSection über SAF und reicht sie als Lambdas herein; das ViewModel kennt keine Android-Typen und ruft den
// BackupService (core-domain) auf. Es hält die Importdatei im Speicher, bis der Nutzer bestätigt oder abbricht (nie Import ohne Vorschau).
package de.apps.kilocoach.profile.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.repository.BackupError
import de.apps.kilocoach.domain.repository.BackupImportException
import de.apps.kilocoach.domain.repository.BackupService
import de.apps.kilocoach.domain.repository.ImportMode
import de.apps.kilocoach.domain.repository.ImportPreview
import de.apps.kilocoach.domain.repository.ImportResult
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import de.apps.kilocoach.profile.ProfileDependencies
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream

/** Einfache Hinweise ohne Zusatzdaten. */
enum class DataMessage { EXPORT_OK, EXPORT_FAILED, READ_FAILED, IMPORT_FAILED }

/** Der gerade sichtbare Dialog; es gibt höchstens einen. */
sealed interface DataDialog {
    /** Vorschau der gewählten Datei mit Moduswahl; erst „Importieren“ ändert Daten. */
    data class Preview(val preview: ImportPreview, val mode: ImportMode = ImportMode.MERGE) : DataDialog

    data class Result(val result: ImportResult) : DataDialog

    /** Datei nicht importierbar (Fehlercodes aus der Vorschau oder dem Import). */
    data class Invalid(val errors: List<BackupError>) : DataDialog

    data class Message(val message: DataMessage) : DataDialog
}

data class DataUiState(val busy: Boolean = false, val dialog: DataDialog? = null)

class DataViewModel(
    private val backup: BackupService,
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow(DataUiState())
    val state: StateFlow<DataUiState> = _state.asStateFlow()

    /** Die gewählte Importdatei; nur gesetzt, solange die Vorschau offen ist. */
    private var pendingFile: ByteArray? = null

    fun suggestedJsonName() = "kilocoach-backup-${today()}.json"

    fun suggestedCsvName() = "kilocoach-export-${today()}.zip"

    private fun today() = LogicalDay.of(clock.now(), zoneProvider.zone())

    /** Schreibt den JSON-Export in den von [open] gelieferten Stream (SAF). */
    fun exportJson(open: () -> OutputStream?) = export(open) { backup.exportJson(it) }

    /** Schreibt den CSV-Export (ZIP) in den von [open] gelieferten Stream (SAF). */
    fun exportCsv(open: () -> OutputStream?) = export(open) { backup.exportCsv(it) }

    private fun export(open: () -> OutputStream?, write: suspend (OutputStream) -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val ok = runCatching {
                withContext(io) { (open() ?: error("Kein Ziel")).use { write(it) } }
            }.isSuccess
            _state.value = DataUiState(dialog = DataDialog.Message(if (ok) DataMessage.EXPORT_OK else DataMessage.EXPORT_FAILED))
        }
    }

    /** Liest die gewählte Datei und zeigt die Vorschau; es wird nichts importiert. */
    fun onImportFile(open: () -> InputStream?) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = runCatching {
                withContext(io) {
                    val bytes = (open() ?: error("Keine Datei")).use { it.readBytes() }
                    bytes to backup.preview(ByteArrayInputStream(bytes))
                }
            }
            val (bytes, preview) = result.getOrNull() ?: run {
                _state.value = DataUiState(dialog = DataDialog.Message(DataMessage.READ_FAILED))
                return@launch
            }
            if (preview.errors.isNotEmpty()) {
                _state.value = DataUiState(dialog = DataDialog.Invalid(preview.errors))
            } else {
                pendingFile = bytes
                _state.value = DataUiState(dialog = DataDialog.Preview(preview))
            }
        }
    }

    fun onModeChange(mode: ImportMode) = _state.update { s ->
        val d = s.dialog
        if (d is DataDialog.Preview) s.copy(dialog = d.copy(mode = mode)) else s
    }

    /** Importiert die Datei der offenen Vorschau im gewählten Modus. */
    fun onConfirmImport() {
        val s = _state.value
        val dialog = s.dialog as? DataDialog.Preview ?: return
        val bytes = pendingFile ?: return
        if (s.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val outcome = runCatching { withContext(io) { backup.import(ByteArrayInputStream(bytes), dialog.mode) } }
            pendingFile = null
            val next = outcome.fold(
                onSuccess = { DataDialog.Result(it) },
                onFailure = { e ->
                    if (e is BackupImportException) DataDialog.Invalid(e.errors) else DataDialog.Message(DataMessage.IMPORT_FAILED)
                },
            )
            _state.value = DataUiState(dialog = next)
        }
    }

    /** Schließt jeden Dialog; bei offener Vorschau ist das der Abbruch (nichts wird geändert). */
    fun onDismiss() {
        if (_state.value.busy) return
        pendingFile = null
        _state.value = DataUiState()
    }

    companion object {
        fun factory(deps: ProfileDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer { DataViewModel(deps.backupService, deps.clock, deps.zoneProvider) }
        }
    }
}
