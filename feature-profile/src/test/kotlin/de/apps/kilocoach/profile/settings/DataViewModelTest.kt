// Diese Testdatei prüft DataViewModel mit einem Fake-BackupService: Vorschau, Moduswahl, Ergebnis, Fehlerpfade, Abbruch und Exportnamen.
// Sie nutzt FixedClock/FixedZoneProvider aus core-domain; der Fake zählt Aufrufe von import und schreibt Dummy-Bytes beim Export.
// Getestet wird DataViewModel.kt (Android-frei, SAF-Streams kommen als Lambdas).
package de.apps.kilocoach.profile.settings

import de.apps.kilocoach.domain.repository.BackupDataType
import de.apps.kilocoach.domain.repository.BackupError
import de.apps.kilocoach.domain.repository.BackupErrorCode
import de.apps.kilocoach.domain.repository.BackupImportException
import de.apps.kilocoach.domain.repository.BackupService
import de.apps.kilocoach.domain.repository.ImportMode
import de.apps.kilocoach.domain.repository.ImportPreview
import de.apps.kilocoach.domain.repository.ImportResult
import de.apps.kilocoach.domain.repository.TypeResult
import de.apps.kilocoach.domain.time.FixedClock
import de.apps.kilocoach.domain.time.FixedZoneProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DataViewModelTest {
    private val okPreview = ImportPreview(1, null, BackupDataType.entries.associateWith { 2 }, null, null, emptyList(), emptyList(), false)
    private val okResult = ImportResult(BackupDataType.entries.associateWith { TypeResult(1, 0, 0) }, emptyList(), "b.json")

    private class FakeBackup(var preview: ImportPreview, var importError: Exception? = null, var result: ImportResult) : BackupService {
        val importModes = mutableListOf<ImportMode>()
        var csvCalls = 0
        override suspend fun exportJson(out: OutputStream) = out.write(1)
        override suspend fun exportCsv(out: OutputStream) { csvCalls++; out.write(2) }
        override suspend fun preview(input: InputStream) = preview
        override suspend fun import(input: InputStream, mode: ImportMode): ImportResult {
            importModes += mode
            importError?.let { throw it }
            return result
        }
    }

    private val dispatcher = UnconfinedTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After fun tearDown() = Dispatchers.resetMain()

    private fun fake() = FakeBackup(okPreview, result = okResult)

    private fun vm(f: FakeBackup) = DataViewModel(
        f, FixedClock(Instant.parse("2026-12-03T10:00:00Z")), FixedZoneProvider(ZoneId.of("Europe/Berlin")), dispatcher,
    )

    private fun DataViewModel.pick() = onImportFile { "x".byteInputStream() }

    @Test fun `Vorschau, Moduswahl, Ergebnis`() = runTest {
        val f = fake()
        val vm = vm(f)
        vm.pick()
        assertEquals(DataDialog.Preview(okPreview, ImportMode.MERGE), vm.state.value.dialog)
        assertTrue(f.importModes.isEmpty())
        vm.onModeChange(ImportMode.REPLACE)
        assertEquals(ImportMode.REPLACE, (vm.state.value.dialog as DataDialog.Preview).mode)
        vm.onConfirmImport()
        assertEquals(listOf(ImportMode.REPLACE), f.importModes)
        assertEquals(DataDialog.Result(okResult), vm.state.value.dialog)
        vm.onDismiss()
        assertNull(vm.state.value.dialog)
    }

    @Test fun `Abbruch ruft import nicht auf`() = runTest {
        val f = fake()
        val vm = vm(f)
        vm.pick()
        vm.onDismiss()
        vm.onConfirmImport()
        assertTrue(f.importModes.isEmpty())
        assertNull(vm.state.value.dialog)
    }

    @Test fun `ungueltige Datei zeigt Fehler statt Vorschau`() = runTest {
        val errors = listOf(BackupError(BackupErrorCode.NEWER_VERSION))
        val f = fake().apply { preview = okPreview.copy(errors = errors) }
        val vm = vm(f)
        vm.pick()
        assertEquals(DataDialog.Invalid(errors), vm.state.value.dialog)
        vm.onConfirmImport()
        assertTrue(f.importModes.isEmpty())
    }

    @Test fun `Fehler beim Import und unlesbare Datei`() = runTest {
        val errors = listOf(BackupError(BackupErrorCode.NOT_JSON))
        val f = fake().apply { importError = BackupImportException(errors) }
        val vm = vm(f)
        vm.pick()
        vm.onConfirmImport()
        assertEquals(DataDialog.Invalid(errors), vm.state.value.dialog)
        vm.onDismiss()
        f.importError = IllegalStateException("kaputt")
        vm.pick()
        vm.onConfirmImport()
        assertEquals(DataDialog.Message(DataMessage.IMPORT_FAILED), vm.state.value.dialog)
        vm.onDismiss()
        vm.onImportFile { null }
        assertEquals(DataDialog.Message(DataMessage.READ_FAILED), vm.state.value.dialog)
    }

    @Test fun `Export schreibt und meldet Erfolg oder Fehler, Namen mit Datum`() = runTest {
        val f = fake()
        val vm = vm(f)
        val out = ByteArrayOutputStream()
        vm.exportCsv { out }
        assertEquals(listOf<Byte>(2), out.toByteArray().toList())
        assertEquals(DataDialog.Message(DataMessage.EXPORT_OK), vm.state.value.dialog)
        vm.onDismiss()
        vm.exportJson { null }
        assertEquals(DataDialog.Message(DataMessage.EXPORT_FAILED), vm.state.value.dialog)
        assertEquals("kilocoach-backup-2026-12-03.json", vm.suggestedJsonName())
        assertEquals("kilocoach-export-2026-12-03.zip", vm.suggestedCsvName())
    }
}
