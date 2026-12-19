// Diese Datei berechnet je Tag eines Bereichs die DaySummary als Flow aus allen Datenquellen.
// Eingaben sind die Repositories (Profil, Gewicht, Zufuhr, Aktivität, Aktivitätstypen, Tagesdatensätze, Einstellungen) und Clock/ZoneProvider
// für das logische Heute (der Status ist abgeleitet, D-81); jede Änderung einer Quelle löst eine neue Emission aus.
// Genutzt wird sie von Wochenauswertung (04b), Dashboard und Diagrammen.
package de.apps.kilocoach.domain.balance

import de.apps.kilocoach.domain.activity.ActivityEnergy
import de.apps.kilocoach.domain.energy.EnergyCalculator
import de.apps.kilocoach.domain.model.ActivityEntry
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.model.DayRecord
import de.apps.kilocoach.domain.model.IntakeEntry
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import de.apps.kilocoach.domain.repository.DayRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import de.apps.kilocoach.domain.weight.WeightMeasurement
import de.apps.kilocoach.domain.weight.WeightTrend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Beobachtet die [DaySummary] aller Tage von `max(from, startDate)` bis [to] (aufsteigend, D-25).
 *
 * Leere Liste, wenn Profil, Einstellungsperiode, `startDate` oder Gewichtsmessung fehlen oder der Bereich leer ist (D-66).
 * Alle Quellen werden einmal je Bereich abgefragt (keine Abfrage pro Tag). Aktivitäts-kcal rechnen mit der gespeicherten
 * `durationMin` (D-66); `excluded`-Einträge, fehlende Typen und unvollständige Typen zählen 0 kcal.
 * Der Status ist abgeleitet (D-81): vergangen (vor dem logischen Heute aus [clock]/[zoneProvider]) und mindestens ein Zufuhreintrag
 * ergibt CLOSED bzw. INVALID, alles andere OPEN. `DayRecord.closed` wird ignoriert. Das Heute wird je Emission gelesen.
 */
class ObserveDaySummaries(
    private val profileRepo: ProfileRepository,
    private val weightRepo: WeightRepository,
    private val intakeRepo: IntakeRepository,
    private val activityRepo: ActivityRepository,
    private val activityTypeRepo: ActivityTypeRepository,
    private val dayRepo: DayRepository,
    private val settingsRepo: SettingsRepository,
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
) {
    /** Alle Quellen eines Emissionszeitpunkts (Zwischenobjekt, damit `combine` lesbar bleibt). */
    private data class DayInputs(
        val profile: Profile?,
        val weights: List<WeightMeasurement>,
        val intake: List<IntakeEntry>,
        val activities: List<ActivityEntry>,
        val activityTypes: List<ActivityType>,
        val dayRecords: List<DayRecord>,
        val settings: AppSettings,
        val periods: List<SettingsPeriod>,
    )

    /** Die Quellen zu Profil, Gewicht und Einträgen (kleine `combine`-Stufe, max. 5 Flows). */
    private data class EntryInputs(
        val profile: Profile?,
        val weights: List<WeightMeasurement>,
        val intake: List<IntakeEntry>,
        val activities: List<ActivityEntry>,
        val activityTypes: List<ActivityType>,
    )

    /** Die Quellen zu Tagesabschluss und Einstellungen. */
    private data class ConfigInputs(
        val dayRecords: List<DayRecord>,
        val settings: AppSettings,
        val periods: List<SettingsPeriod>,
    )

    operator fun invoke(from: LogicalDate, to: LogicalDate): Flow<List<DaySummary>> {
        val entries = combine(
            profileRepo.observe(),
            weightRepo.observeAll(),
            intakeRepo.observeRange(from, to),
            activityRepo.observeRange(from, to),
            activityTypeRepo.observeAll(),
            ::EntryInputs,
        )
        val config = combine(
            dayRepo.observeRange(from, to),
            settingsRepo.observe(),
            settingsRepo.observePeriods(),
            ::ConfigInputs,
        )
        return combine(entries, config) { e, c ->
            DayInputs(e.profile, e.weights, e.intake, e.activities, e.activityTypes, c.dayRecords, c.settings, c.periods)
        }.map { compute(it, from, to) }
    }

    private fun compute(inputs: DayInputs, from: LogicalDate, to: LogicalDate): List<DaySummary> {
        val profile = inputs.profile ?: return emptyList()
        val startDate = inputs.settings.startDate ?: return emptyList()
        if (inputs.periods.isEmpty() || inputs.weights.isEmpty()) return emptyList()
        val first = maxOf(from, startDate)
        if (first > to) return emptyList()

        val series = WeightTrend.series(inputs.weights)
        val types = inputs.activityTypes.associateBy { it.id }
        val intakeByDay = inputs.intake.groupBy { it.logicalDate }
        val activitiesByDay = inputs.activities.groupBy { it.logicalDate }
        val today = LogicalDay.of(clock.now(), zoneProvider.zone())

        val result = ArrayList<DaySummary>()
        var date = first
        while (date <= to) {
            val trendKg = WeightTrend.trendAt(date, series) ?: return emptyList()
            val bmr = EnergyCalculator.bmr(
                profile.sex, trendKg, profile.heightCm.toDouble(), EnergyCalculator.age(profile.birthYear, date),
            )
            val period = SettingsHistory.settingsAt(date, inputs.periods) ?: return emptyList()
            val activityKcal = activitiesByDay[date].orEmpty()
                .filter { !it.excluded }
                .sumOf { ActivityEnergy.netKcal(it, types[it.typeId], bmr, activitiesByDay[date].orEmpty()) }
            val tdee = EnergyCalculator.tdee(bmr, period.baseFactor, activityKcal)
            val minIntake = EnergyCalculator.minIntake(bmr)
            val dayIntake = intakeByDay[date].orEmpty()
            val intake = dayIntake.sumOf { it.kcal }
            result.add(
                DaySummary(
                    date = date,
                    trendKg = trendKg,
                    bmr = bmr,
                    baseFactor = period.baseFactor,
                    targetDeficit = period.targetDeficitKcal,
                    activityKcal = activityKcal,
                    tdee = tdee,
                    intakeKcal = intake,
                    minIntake = minIntake,
                    balance = intake - tdee,
                    status = DayEvaluator.status(date < today, dayIntake.isNotEmpty(), intake, minIntake),
                ),
            )
            date = date.plusDays(1)
        }
        return result
    }
}
