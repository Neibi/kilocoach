// Diese Datei ist ein In-Memory-Fake des ActivityRepository auf MutableStateFlow-Basis.
// Tests befüllen ihn über upsert oder setAll; Tages- und Bereichsabfragen filtern den Bestand.
// Genutzt wird er in den Tests von core-domain (04a, 04b) und anderer Module über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Fake für [ActivityRepository]; [setAll] ersetzt den gesamten Bestand. */
class FakeActivityRepository(initial: List<ActivityEntry> = emptyList()) : ActivityRepository {
    private val state = MutableStateFlow(initial)

    fun setAll(items: List<ActivityEntry>) {
        state.value = items
    }

    override fun observeDay(date: LogicalDate): Flow<List<ActivityEntry>> = observeRange(date, date)

    override fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<ActivityEntry>> =
        state.map { list -> list.filter { it.logicalDate in from..to } }

    override suspend fun upsert(entry: ActivityEntry) {
        state.update { list -> list.filterNot { it.id == entry.id } + entry }
    }

    override suspend fun delete(id: String) {
        state.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun hasEntriesForType(typeId: String): Boolean = state.value.any { it.typeId == typeId }

    override suspend fun lastEntryOfType(typeId: String): ActivityEntry? =
        state.value.filter { it.typeId == typeId }.maxByOrNull { it.updatedAt }
}
