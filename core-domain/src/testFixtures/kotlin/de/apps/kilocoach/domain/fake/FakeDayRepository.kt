// Diese Datei ist ein In-Memory-Fake des DayRepository auf MutableStateFlow-Basis.
// Die Datensätze werden mit setAll gesetzt; es gibt keinen Schreibzugriff mehr (D-81).
// Genutzt wird er in den Tests von core-domain (04a, 04b) und anderer Module über testFixtures.
package de.apps.kilocoach.domain.fake

import de.apps.kilocoach.domain.model.DayRecord
import de.apps.kilocoach.domain.repository.DayRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Fake für [DayRepository]; der Parameter [clock] bleibt aus Kompatibilität mit den Aufrufern und wird nicht genutzt. */
@Suppress("UNUSED_PARAMETER")
class FakeDayRepository(clock: Clock? = null) : DayRepository {
    private val state = MutableStateFlow<List<DayRecord>>(emptyList())

    fun setAll(items: List<DayRecord>) {
        state.value = items
    }

    override fun observeRange(from: LogicalDate, to: LogicalDate): Flow<List<DayRecord>> =
        state.map { list -> list.filter { it.logicalDate in from..to } }
}
