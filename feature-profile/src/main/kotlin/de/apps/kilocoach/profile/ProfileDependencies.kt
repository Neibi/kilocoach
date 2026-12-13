// Diese Datei enthält das Interface ProfileDependencies mit allem, was das Feature profile von außen braucht:
// Repositories, Uhr und die Use Cases für Onboarding, Profil, Defizit-Maximum und Einstellungsperioden sowie den BackupService für Export und Import und den SecretStore für die API-Keys und das AiModelRepository für die Modellliste und das OnDeviceModel (Gemini Nano) sowie die StepsSource und das ActivityTypeRepository für den Health-Connect-Abschnitt (D-96). AppContainer (:app) implementiert es
// und übergibt es an onboardingGraph und profileGraph in ProfileGraph.kt; die ViewModels lesen daraus.
package de.apps.kilocoach.profile

import de.apps.kilocoach.domain.activity.StepsSource
import de.apps.kilocoach.domain.energy.ObserveDeficitLimits
import de.apps.kilocoach.domain.profile.CompleteOnboarding
import de.apps.kilocoach.domain.profile.UpdateProfile
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import de.apps.kilocoach.domain.repository.AiModelRepository
import de.apps.kilocoach.domain.repository.BackupService
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.domain.repository.SecretStore
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.settings.OnDeviceModel
import de.apps.kilocoach.domain.settings.UpdateSettingsPeriod
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.ObserveCurrentLogicalDate
import de.apps.kilocoach.domain.time.ZoneProvider

/** Abhängigkeiten des Features profile. */
interface ProfileDependencies {
    val profileRepository: ProfileRepository
    val weightRepository: WeightRepository
    val settingsRepository: SettingsRepository
    val clock: Clock
    val zoneProvider: ZoneProvider
    val observeCurrentLogicalDate: ObserveCurrentLogicalDate
    val completeOnboarding: CompleteOnboarding
    val updateProfile: UpdateProfile
    val observeDeficitLimits: ObserveDeficitLimits
    val updateSettingsPeriod: UpdateSettingsPeriod
    val backupService: BackupService
    val secretStore: SecretStore
    val aiModelRepository: AiModelRepository
    val onDeviceModel: OnDeviceModel
    val stepsSource: StepsSource
    val activityTypeRepository: ActivityTypeRepository
}
