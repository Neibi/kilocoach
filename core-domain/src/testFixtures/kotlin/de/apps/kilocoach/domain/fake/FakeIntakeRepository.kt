// Diese Datei ist ein In-Memory-Fake des IntakeRepository auf MutableStateFlow-Basis.
// Tests befüllen ihn über upsert oder setAll; Tages- und Bereichsabfragen filtern den Bestand.
// Genutzt wird er in den Tests von core-domain (04a, 04b) und anderer Module über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Fake für [IntakeRepository]; [setAll] ersetzt den gesamten Bestand. */
class FakeIntakeRepository(initial: List<IntakeEntry> = emptyList()) : IntakeRepository {
    private val state = MutableStateFlow(initial)

    fun setAll(items: List<IntakeEntry>) {
        state.value = items
    }

    override fun observeDay(date: LogicalDate): Flow<List<IntakeEntry>> = observeRange(date, date)

    override fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<IntakeEntry>> =
        state.map { list -> list.filter { it.logicalDate in from..to } }

    override suspend fun upsert(entry: IntakeEntry) {
        state.update { list -> list.filterNot { it.id == entry.id } + entry }
    }

    override suspend fun delete(id: String) {
        state.update { list -> list.filterNot { it.id == id } }
    }
}
