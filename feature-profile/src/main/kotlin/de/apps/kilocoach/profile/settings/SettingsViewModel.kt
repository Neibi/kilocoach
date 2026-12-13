// Diese Datei ist das ViewModel der Einstellungen: es liest den heute gültigen Basisfaktor aus den Einstellungsperioden und ändert ihn
// per Stepper (−/+) über UpdateSettingsPeriod (core-domain, D-8). Außerdem verwaltet es Schalter und Uhrzeit der Abend-Erinnerung (D-79),
// die es als AppSettings speichert; :app plant den Alarm bei jeder Änderung neu. Dazu kommen die Portionsfaktoren klein/groß (D-57, Stepper in 0,05er-Schritten, Grenzen aus PortionFactors).
// Außerdem hält es den Health-Connect-Zustand (Status, Verweigerung, Gehen-Typ) und den Schritte-Sockel in 500er-Schritten (D-96).
// Das Raster stammt aus BaseFactor; SettingsScreen, PortionSection und HealthConnectSection zeigen den Zustand.
package de.apps.kilocoach.profile.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.apps.kilocoach.domain.activity.StepsAvailability
import de.apps.kilocoach.domain.activity.StepsLimits
import de.apps.kilocoach.domain.activity.StepsSource
import de.apps.kilocoach.domain.activity.stepsWalkingType
import de.apps.kilocoach.domain.balance.SettingsHistory
import de.apps.kilocoach.domain.energy.BaseFactor
import de.apps.kilocoach.domain.meal.PortionFactors
import de.apps.kilocoach.domain.model.ActivityType
import de.apps.kilocoach.domain.model.AppSettings
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.settings.UpdateSettingsPeriod
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.EveningSchedule
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.profile.ProfileDependencies
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime

/** Zustand von Health Connect für die Schritte (D-96). */
enum class HealthConnectStatus { CONNECTED, NOT_CONNECTED, NEEDS_INSTALL, UNAVAILABLE }

/** Zustand der Einstellungen; [baseFactor] ist `null`, bis eine Periode geladen ist, dann sind beide Knöpfe gesperrt. */
data class SettingsUiState(
    val baseFactor: Double? = null,
    val canDecrease: Boolean = false,
    val canIncrease: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderTime: LocalTime = EveningSchedule.EVENING_TIME,
    val portionSmall: Double = PortionFactors().small,
    val portionLarge: Double = PortionFactors().large,
    val stepBaseline: Int = StepsLimits.DEFAULT_STEP_BASELINE,
    val healthStatus: HealthConnectStatus = HealthConnectStatus.UNAVAILABLE,
    /** Die Berechtigung wurde gerade angefragt und nicht erteilt. */
    val permissionDenied: Boolean = false,
    /** Es gibt einen Aktivitätstyp „Gehen“ für die Schritte; sonst zeigt der Abschnitt einen Hinweis. */
    val hasWalkingType: Boolean = true,
) {
    val canDecreaseBaseline: Boolean get() = stepBaseline - StepsLimits.STEP_BASELINE_STEP >= StepsLimits.STEP_BASELINE_MIN
    val canIncreaseBaseline: Boolean get() = stepBaseline + StepsLimits.STEP_BASELINE_STEP <= StepsLimits.STEP_BASELINE_MAX

    val canDecreaseSmall: Boolean get() = portionStep(portionSmall, -1) in PortionFactors.SMALL_RANGE
    val canIncreaseSmall: Boolean get() = portionStep(portionSmall, 1) in PortionFactors.SMALL_RANGE
    val canDecreaseLarge: Boolean get() = portionStep(portionLarge, -1) in PortionFactors.LARGE_RANGE
    val canIncreaseLarge: Boolean get() = portionStep(portionLarge, 1) in PortionFactors.LARGE_RANGE
}

/** Schrittweite der Portionsfaktoren (D-57). */
private const val PORTION_STEP = 0.05

private fun portionStep(value: Double, direction: Int): Double = PortionFactors.snap(value + direction * PORTION_STEP)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val updateSettingsPeriod: UpdateSettingsPeriod,
    private val today: Flow<LogicalDate>,
    private val clock: Clock,
    private val stepsSource: StepsSource,
    private val activityTypes: Flow<List<ActivityType>>,
) : ViewModel() {
    private val values = BaseFactor.values()

    private data class HealthState(val status: HealthConnectStatus, val denied: Boolean = false)

    private val health = MutableStateFlow(HealthState(statusWithoutPermission()))

    init {
        refreshHealthConnect()
    }

    val state: StateFlow<SettingsUiState> = combine(
        today, settingsRepository.observePeriods(), settingsRepository.observe(), health, activityTypes,
    ) { day, periods, settings, hc, types ->
        val factor = SettingsHistory.settingsAt(day, periods)?.baseFactor?.let(BaseFactor::snap)
        SettingsUiState(
            factor,
            canDecrease = factor != null && factor > values.first(),
            canIncrease = factor != null && factor < values.last(),
            reminderEnabled = settings.eveningReminderEnabled,
            reminderTime = settings.eveningReminderTime,
            portionSmall = PortionFactors.snap(settings.portionFactorSmall),
            portionLarge = PortionFactors.snap(settings.portionFactorLarge),
            stepBaseline = StepsLimits.snapBaseline(settings.stepBaseline),
            healthStatus = hc.status,
            permissionDenied = hc.denied,
            hasWalkingType = types.stepsWalkingType() != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onDecrease() = step(-1)

    fun onIncrease() = step(1)

    /** Schalter der Abend-Erinnerung; :app plant sofort neu bzw. löscht den Alarm. */
    fun onReminderEnabledChange(enabled: Boolean) = updateSettings { it.copy(eveningReminderEnabled = enabled) }

    /** Uhrzeit der Erinnerung; außerhalb 12:00..23:59 wird auf den Rand begrenzt (die UI lässt solche Werte nicht zu). */
    fun onReminderTimeChange(time: LocalTime) = updateSettings { it.copy(eveningReminderTime = EveningSchedule.coerce(time)) }

    fun onStepBaselineDecrease() = stepBaseline(-1)

    fun onStepBaselineIncrease() = stepBaseline(1)

    /** Sockel im 500er-Raster 0..10000; speichert sofort, :app synchronisiert danach neu (wirkt ab heute, D-96). */
    private fun stepBaseline(direction: Int) {
        val target = state.value.stepBaseline + direction * StepsLimits.STEP_BASELINE_STEP
        if (target !in StepsLimits.STEP_BASELINE_MIN..StepsLimits.STEP_BASELINE_MAX) return
        updateSettings { it.copy(stepBaseline = target) }
    }

    /**
     * Liest Verfügbarkeit und Berechtigung neu (beim Öffnen und nach dem Systemdialog). [afterRequest] merkt eine Verweigerung,
     * damit der Hinweis erscheint.
     */
    fun refreshHealthConnect(afterRequest: Boolean = false) {
        viewModelScope.launch {
            val status = statusWithoutPermission()
            val resolved = if (status == HealthConnectStatus.NOT_CONNECTED && stepsSource.hasPermission()) HealthConnectStatus.CONNECTED else status
            health.update {
                HealthState(resolved, denied = resolved == HealthConnectStatus.NOT_CONNECTED && (afterRequest || it.denied))
            }
        }
    }

    private fun statusWithoutPermission() = when (stepsSource.availability()) {
        StepsAvailability.AVAILABLE -> HealthConnectStatus.NOT_CONNECTED
        StepsAvailability.NEEDS_INSTALL -> HealthConnectStatus.NEEDS_INSTALL
        StepsAvailability.UNAVAILABLE -> HealthConnectStatus.UNAVAILABLE
    }

    fun onPortionSmallDecrease() = stepPortion(small = true, direction = -1)

    fun onPortionSmallIncrease() = stepPortion(small = true, direction = 1)

    fun onPortionLargeDecrease() = stepPortion(small = false, direction = -1)

    fun onPortionLargeIncrease() = stepPortion(small = false, direction = 1)

    /** Ein Schritt im 0,05er-Raster; Werte außerhalb der Grenzen aus [PortionFactors] werden nicht gespeichert. */
    private fun stepPortion(small: Boolean, direction: Int) {
        val s = state.value
        val range = if (small) PortionFactors.SMALL_RANGE else PortionFactors.LARGE_RANGE
        val target = portionStep(if (small) s.portionSmall else s.portionLarge, direction)
        if (target !in range) return
        updateSettings {
            if (small) it.copy(portionFactorSmall = target) else it.copy(portionFactorLarge = target)
        }
    }

    private fun updateSettings(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val current = settingsRepository.observe().first()
            settingsRepository.save(change(current).copy(updatedAt = clock.now()))
        }
    }

    /** Speichert den Nachbarwert im Raster sofort; das Defizit bleibt unverändert. */
    private fun step(direction: Int) {
        val current = state.value.baseFactor ?: return
        val target = values.getOrNull(values.indexOf(current) + direction) ?: return
        viewModelScope.launch { updateSettingsPeriod(today.first(), baseFactor = target) }
    }

    companion object {
        fun factory(deps: ProfileDependencies): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SettingsViewModel(
                    deps.settingsRepository, deps.updateSettingsPeriod, deps.observeCurrentLogicalDate(), deps.clock,
                    deps.stepsSource, deps.activityTypeRepository.observeAll(),
                )
            }
        }
    }
}
