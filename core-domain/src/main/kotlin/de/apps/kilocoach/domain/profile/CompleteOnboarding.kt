// Diese Datei schließt das Onboarding ab: aus den vier Angaben entstehen Startmessung, Starttag, erste Einstellungsperiode und Profil.
// Die Eingabe kommt aus OnboardingViewModel (feature-profile), die Repositories und Uhr aus dem AppContainer.
// Das Profil wird zuletzt geschrieben, weil es das Startkriterium der App ist (resolveStart in :app).
package de.apps.kilocoach.domain.profile

import de.apps.kilocoach.domain.energy.DeficitLimits
import de.apps.kilocoach.domain.energy.DeficitMax
import de.apps.kilocoach.domain.energy.EnergyCalculator
import de.apps.kilocoach.domain.energy.EnergyConstants
import de.apps.kilocoach.domain.model.Profile
import de.apps.kilocoach.domain.model.SettingsPeriod
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.time.ZoneProvider
import de.apps.kilocoach.domain.weight.WeightMeasurement
import kotlinx.coroutines.flow.first
import java.util.UUID

/**
 * Onboarding-Abschluss [P1]/[P2], D-25, D-72. Reihenfolge der Schreibzugriffe: Messung, `startDate`, erste
 * [SettingsPeriod] (validFrom = Starttag, Basisfaktor 1,2, Zieldefizit [ProfileLimits.DEFAULT_TARGET_DEFICIT_KCAL]
 * bzw. 0 bei gesperrtem Regler [E6]), **zuletzt** das Profil. Bricht der Vorgang ab, fehlt das Profil und er wird wiederholt;
 * die früheren Schritte sind idempotent (Messung und Periode ersetzen vorhandene am Starttag).
 */
class CompleteOnboarding(
    private val profileRepo: ProfileRepository,
    private val weightRepo: WeightRepository,
    private val settingsRepo: SettingsRepository,
    private val clock: Clock,
    private val zoneProvider: ZoneProvider,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    /** Legt alles an; wirft [IllegalArgumentException], wenn [input] die [ProfileValidator]-Prüfung nicht besteht. */
    suspend operator fun invoke(input: ProfileInput) {
        val now = clock.now()
        val today = LogicalDay.of(now, zoneProvider.zone())
        require(ProfileValidator.validate(input, today).isEmpty()) { "Ungültige Profilangaben" }

        // Wiederholung nach Abbruch: eine vorhandene Messung des heutigen Tages wird ersetzt, es entsteht keine zweite.
        val existing = weightRepo.observeAll().first().firstOrNull { it.logicalDate == today }
        weightRepo.upsert(
            WeightMeasurement(
                id = existing?.id ?: newId(),
                updatedAt = now,
                logicalDate = today,
                timestamp = now,
                kg = input.weightKg,
            ),
        )

        settingsRepo.save(settingsRepo.observe().first().copy(updatedAt = now, startDate = today))

        val baseFactor = EnergyConstants.DEFAULT_BASE_FACTOR
        val bmr = EnergyCalculator.bmr(
            input.sex,
            input.weightKg,
            input.heightCm.toDouble(),
            EnergyCalculator.age(input.birthYear, today),
        )
        val max = DeficitLimits.maxDeficit(avgTdee = null, bmr = bmr, baseFactor = baseFactor)
        val deficit = initialDeficit(max)
        settingsRepo.upsertPeriod(
            SettingsPeriod(
                id = newId(),
                updatedAt = now,
                validFrom = today,
                baseFactor = baseFactor,
                targetDeficitKcal = deficit,
            ),
        )

        profileRepo.save(
            Profile(
                id = newId(),
                updatedAt = now,
                heightCm = input.heightCm,
                birthYear = input.birthYear,
                sex = input.sex,
                createdDate = today,
            ),
        )
    }

    companion object {
        /** Zieldefizit der ersten Periode: 0 bei gesperrtem Regler [E6], sonst min([ProfileLimits.DEFAULT_TARGET_DEFICIT_KCAL], Maximum), D-72. */
        fun initialDeficit(max: DeficitMax): Int =
            if (max.locked) 0 else minOf(ProfileLimits.DEFAULT_TARGET_DEFICIT_KCAL, max.valueKcal)
    }
}
