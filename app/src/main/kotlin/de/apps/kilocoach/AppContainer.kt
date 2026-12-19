// Diese Datei verdrahtet die Datenebene (core-data) mit den Interfaces aus core-domain und stellt sie als
// lazy Singletons bereit. KilocoachApp erzeugt den Container; KilocoachRoot, StartViewModel und die
// Feature-Graphen in KilocoachNavHost erhalten ihn bzw. die XxxDependencies, die er implementiert.
// Nur :app darf core-data kennen (Architekturregel). Dazu gehört der Nährwertkatalog (eigene food.db) samt Seeder (25a) und die Produktsuche über Open Food Facts (26b).
package de.apps.kilocoach

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import de.apps.kilocoach.activity.ActivityDependencies
import de.apps.kilocoach.aiestimation.CalorieEstimator
import de.apps.kilocoach.aiestimation.ActiveModelEstimator
import de.apps.kilocoach.aiestimation.GeminiEstimator
import de.apps.kilocoach.aiestimation.GeminiNanoEstimator
import de.apps.kilocoach.aiestimation.MlKitNanoClient
import de.apps.kilocoach.aiestimation.OpenRouterEstimator
import de.apps.kilocoach.dashboard.DashboardDependencies
import de.apps.kilocoach.data.backup.CsvExporter
import de.apps.kilocoach.data.backup.JsonBackupService
import de.apps.kilocoach.data.db.KilocoachDatabase
import de.apps.kilocoach.data.food.FoodCatalogSeeder
import de.apps.kilocoach.data.food.FoodDatabase
import de.apps.kilocoach.data.food.RoomFoodCatalog
import de.apps.kilocoach.data.repository.RoomActivityRepository
import de.apps.kilocoach.data.repository.RoomActivityTypeRepository
import de.apps.kilocoach.data.repository.RoomDayRepository
import de.apps.kilocoach.data.repository.RoomDishRepository
import de.apps.kilocoach.data.repository.RoomDrinkTypeRepository
import de.apps.kilocoach.data.repository.RoomIntakeRepository
import de.apps.kilocoach.data.repository.RoomProfileRepository
import de.apps.kilocoach.data.repository.RoomWeightRepository
import de.apps.kilocoach.data.seed.ActivitySeeder
import de.apps.kilocoach.data.secret.AesGcmCipher
import de.apps.kilocoach.data.secret.DataStoreSecretStore
import de.apps.kilocoach.data.secret.KeystoreKeyProvider
import de.apps.kilocoach.data.settings.DataStoreAiModelRepository
import de.apps.kilocoach.data.settings.DataStoreSettingsRepository
import de.apps.kilocoach.domain.activity.AddActivityEntry
import de.apps.kilocoach.domain.activity.DeleteActivityType
import de.apps.kilocoach.domain.activity.StepsSource
import de.apps.kilocoach.domain.activity.SyncSteps
import de.apps.kilocoach.domain.activity.GarminImportPlan
import de.apps.kilocoach.domain.time.LogicalDay
import de.apps.kilocoach.domain.balance.ObserveDaySummaries
import de.apps.kilocoach.domain.food.FoodCatalog
import de.apps.kilocoach.domain.food.ProductLookup
import de.apps.kilocoach.openfoodfacts.OpenFoodFactsLookup
import de.apps.kilocoach.domain.forecast.ObserveForecast
import de.apps.kilocoach.domain.energy.ObserveDeficitLimits
import de.apps.kilocoach.domain.intake.AddDishToDay
import de.apps.kilocoach.domain.intake.AddManualIntake
import de.apps.kilocoach.domain.intake.UpdatePhotoIntake
import de.apps.kilocoach.domain.intake.SaveDrinks
import de.apps.kilocoach.domain.intake.SeedDrinkTypes
import de.apps.kilocoach.domain.profile.CompleteOnboarding
import de.apps.kilocoach.domain.profile.UpdateProfile
import de.apps.kilocoach.domain.repository.AiModelRepository
import de.apps.kilocoach.domain.settings.UpdateSettingsPeriod
import de.apps.kilocoach.domain.repository.ActivityRepository
import de.apps.kilocoach.domain.repository.ActivityTypeRepository
import de.apps.kilocoach.domain.repository.BackupService
import de.apps.kilocoach.domain.repository.DayRepository
import de.apps.kilocoach.domain.repository.DishRepository
import de.apps.kilocoach.domain.repository.DrinkTypeRepository
import de.apps.kilocoach.domain.repository.IntakeRepository
import de.apps.kilocoach.domain.repository.ProfileRepository
import de.apps.kilocoach.domain.repository.SecretStore
import de.apps.kilocoach.domain.repository.SettingsRepository
import de.apps.kilocoach.domain.repository.WeightRepository
import de.apps.kilocoach.domain.time.Clock
import de.apps.kilocoach.domain.time.ObserveCurrentLogicalDate
import de.apps.kilocoach.domain.time.SystemClock
import de.apps.kilocoach.domain.time.SystemZoneProvider
import de.apps.kilocoach.domain.time.ZoneProvider
import de.apps.kilocoach.domain.weight.DeleteWeightMeasurement
import de.apps.kilocoach.domain.weight.SaveWeightMeasurement
import de.apps.kilocoach.domain.weight.WeightReminder
import de.apps.kilocoach.healthconnect.HealthConnectStepsSource
import de.apps.kilocoach.healthconnect.GarminHealthConnectSource
import de.apps.kilocoach.intake.IntakeDependencies
import de.apps.kilocoach.notifications.EveningAlarmScheduler
import de.apps.kilocoach.notifications.NotificationController
import de.apps.kilocoach.notifications.NotificationDependencies
import de.apps.kilocoach.profile.ProfileDependencies
import de.apps.kilocoach.domain.settings.OnDeviceModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import de.apps.kilocoach.weight.WeightDependencies
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

// Je ein DataStore-Delegate pro Datei (Einstellungen und verschlüsselte Geheimnisse, D-14).
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
private val Context.secretsDataStore: DataStore<Preferences> by preferencesDataStore(name = "secrets")

/**
 * Manuelle DI (D-5): alle Abhängigkeiten der App als lazy Singletons. Implementiert die (noch leeren)
 * Dependencies-Interfaces der Features, damit `:app` sich selbst an die Graphen übergeben kann.
 */
class AppContainer(context: Context) :
    ProfileDependencies,
    IntakeDependencies,
    ActivityDependencies,
    DashboardDependencies,
    WeightDependencies,
    NotificationDependencies {

    private val appContext: Context = context.applicationContext

    override val clock: Clock by lazy { SystemClock() }
    override val zoneProvider: ZoneProvider by lazy { SystemZoneProvider() }

    // Seeder laufen nur beim Anlegen der Datenbank; die Getränketypen legt stattdessen seedDrinkTypes beim App-Start an (nur bei leerer Tabelle).
    val database: KilocoachDatabase by lazy { KilocoachDatabase.build(appContext, listOf(ActivitySeeder())) }

    /** Eigene, schreibgeschützte Katalogdatenbank food.db (BLS, D-59), getrennt von der Nutzerdatenbank und nicht im Export. */
    private val foodDatabase: FoodDatabase by lazy { FoodDatabase.build(appContext) }
    override val foodCatalog: FoodCatalog by lazy { RoomFoodCatalog(foodDatabase.foodDao()) }
    val foodCatalogSeeder: FoodCatalogSeeder by lazy {
        FoodCatalogSeeder(foodDatabase, assetOpener = { appContext.assets.open("food/bls_4_0.tsv") })
    }

    override val profileRepository: ProfileRepository by lazy { RoomProfileRepository(database) }
    override val weightRepository: WeightRepository by lazy { RoomWeightRepository(database) }
    override val intakeRepository: IntakeRepository by lazy { RoomIntakeRepository(database) }
    override val dishRepository: DishRepository by lazy { RoomDishRepository(database) }
    override val drinkTypeRepository: DrinkTypeRepository by lazy { RoomDrinkTypeRepository(database) }
    override val activityTypeRepository: ActivityTypeRepository by lazy { RoomActivityTypeRepository(database) }
    override val activityRepository: ActivityRepository by lazy { RoomActivityRepository(database) }
    val dayRepository: DayRepository by lazy { RoomDayRepository(database) }

    override val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(appContext.settingsDataStore, database.settingsPeriodDao())
    }
    override val secretStore: SecretStore by lazy {
        DataStoreSecretStore(appContext.secretsDataStore, AesGcmCipher(KeystoreKeyProvider()))
    }
    override val backupService: BackupService by lazy {
        val csvExporter = CsvExporter(database, settingsRepository, clock, zoneProvider) { from, to ->
            observeDaySummaries(from, to).first()
        }
        JsonBackupService(database, settingsRepository, clock, backupDir = File(appContext.filesDir, "backups"), csvExporter = csvExporter)
    }

    override val aiModelRepository: AiModelRepository by lazy { DataStoreAiModelRepository(appContext.settingsDataStore) }

    /** Gemini Nano auf dem Gerät (Aufgabe 27, D-94): ein Schätzer für Aufruf und Download; der Client entsteht erst bei Bedarf und jeder Fehler ergibt „nicht verfügbar“. */
    private val nanoEstimator: GeminiNanoEstimator by lazy {
        GeminiNanoEstimator(MlKitNanoClient(), CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }
    override val onDeviceModel: OnDeviceModel get() = nanoEstimator

    /** KI-Schätzung mit dem aktiven Modell aus der Modellliste (Aufgaben 25, 25c); die Foto-Erfassung (Aufgabe 26) nutzt sie über IntakeDependencies. */
    private val activeModelEstimator: ActiveModelEstimator by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
        ActiveModelEstimator(
            aiModelRepository,
            secretStore,
            openRouter = { OpenRouterEstimator(client, secretStore, it) },
            gemini = { GeminiEstimator(client, secretStore, it) },
            nano = nanoEstimator,
        )
    }
    override val calorieEstimator: CalorieEstimator get() = activeModelEstimator

    /** Produktsuche bei Open Food Facts (26b): eigener Client mit 15 s, User-Agent „Kilocoach-Android/<versionName>“ ohne Kontaktdaten (Nutzerentscheidung). */
    override val productLookup: ProductLookup by lazy {
        val client = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build()
        val versionName = try {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
        } catch (e: Exception) {
            null
        }
        OpenFoodFactsLookup(client, "Kilocoach-Android/${versionName ?: "unknown"}")
    }

    override suspend fun activeProviderName(): String = activeModelEstimator.activeProviderName()

    override suspend fun activeModelOnDevice(): Boolean = activeModelEstimator.activeIsOnDevice()

    override val observeDaySummaries: ObserveDaySummaries by lazy {
        ObserveDaySummaries(
            profileRepo = profileRepository,
            weightRepo = weightRepository,
            intakeRepo = intakeRepository,
            activityRepo = activityRepository,
            activityTypeRepo = activityTypeRepository,
            dayRepo = dayRepository,
            settingsRepo = settingsRepository,
            clock = clock,
            zoneProvider = zoneProvider,
        )
    }
    override val observeForecast: ObserveForecast by lazy { ObserveForecast(settingsRepository, weightRepository, observeDaySummaries) }
    override val observeCurrentLogicalDate: ObserveCurrentLogicalDate by lazy { ObserveCurrentLogicalDate(clock, zoneProvider) }

    override val completeOnboarding: CompleteOnboarding by lazy {
        CompleteOnboarding(profileRepository, weightRepository, settingsRepository, clock, zoneProvider)
    }
    override val updateProfile: UpdateProfile by lazy {
        UpdateProfile(profileRepository, clock, zoneProvider)
    }
    override val saveWeightMeasurement: SaveWeightMeasurement by lazy {
        SaveWeightMeasurement(weightRepository, settingsRepository, clock, zoneProvider)
    }
    override val deleteWeightMeasurement: DeleteWeightMeasurement by lazy {
        DeleteWeightMeasurement(weightRepository, settingsRepository)
    }

    /** Tage seit der letzten Wägung, solange der Hinweis fällig ist ([G1]); ohne Profil `null`. „Heute“ wechselt über `observeCurrentLogicalDate` um 03:00. */
    override val weightReminderDays: Flow<Int?> by lazy {
        combine(weightRepository.observeAll(), profileRepository.observe(), observeCurrentLogicalDate()) { weights, profile, today ->
            profile?.let { WeightReminder.dueDays(weights.maxOfOrNull { it.logicalDate }, today, it.createdDate) }
        }.distinctUntilChanged()
    }
    override val observeDeficitLimits: ObserveDeficitLimits by lazy { ObserveDeficitLimits(observeDaySummaries) }
    override val updateSettingsPeriod: UpdateSettingsPeriod by lazy { UpdateSettingsPeriod(settingsRepository, clock) }
    override val addManualIntake: AddManualIntake by lazy { AddManualIntake(intakeRepository, clock) }
    override val updatePhotoIntake: UpdatePhotoIntake by lazy { UpdatePhotoIntake(intakeRepository, clock) }
    override val addDishToDay: AddDishToDay by lazy { AddDishToDay(dishRepository, intakeRepository, clock) }
    override val addActivityEntry: AddActivityEntry by lazy { AddActivityEntry(activityRepository, clock) }
    override val deleteActivityType: DeleteActivityType by lazy { DeleteActivityType(activityTypeRepository, activityRepository) }
    override val saveDrinks: SaveDrinks by lazy { SaveDrinks(intakeRepository, drinkTypeRepository, clock) }
    val seedDrinkTypes: SeedDrinkTypes by lazy { SeedDrinkTypes(drinkTypeRepository) }

    // Schritte aus Health Connect (Aufgabe 29, D-96): lazy, der HC-Client entsteht erst bei verfügbarem SDK.
    override val stepsSource: StepsSource by lazy { HealthConnectStepsSource(appContext, zoneProvider) }
    val garminSource: GarminHealthConnectSource by lazy { GarminHealthConnectSource(appContext, zoneProvider) }
    private val syncSteps: SyncSteps by lazy {
        SyncSteps(stepsSource, settingsRepository, activityTypeRepository, activityRepository, clock, zoneProvider)
    }
    private val syncStepsMutex = Mutex()

    /** Übernimmt die Schritte (App-Resume, nach der Berechtigung, nach Sockeländerung). Läufe sind serialisiert, Fehler werden verschluckt. */
    suspend fun syncStepsNow() {
        syncStepsMutex.withLock {
            try {
                syncSteps()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Der nächste Sync versucht es erneut; nichts Sensibles loggen.
            }
        }
    }

    private val garminMutex = Mutex()
    private val _garminImportReport = MutableStateFlow("Noch kein Import ausgeführt.")
    val garminImportReport: StateFlow<String> = _garminImportReport

    suspend fun syncGarminNow() {
        garminMutex.withLock {
            _garminImportReport.value = "Garmin-Daten werden importiert …"
            try {
                val now = clock.now()
                val zone = zoneProvider.zone()
                val today = LogicalDay.of(now, zone)
                val start = settingsRepository.observe().first().startDate
                if (start == null || start > today) {
                    _garminImportReport.value = "Kein gültiges Startdatum. Bitte zuerst das Profil einrichten."
                    return@withLock
                }
                val from = maxOf(start, today.minusDays(29))
                val imported = garminSource.readImport(from, today, now)
                val existingWeights = weightRepository.observeAll().first()
                val weights = GarminImportPlan.newWeights(imported.weights, existingWeights, start, today, zone, now)
                for (weight in weights) weightRepository.upsert(weight)
                val existing = activityRepository.observeRange(from, today).first().associateBy { it.externalId }
                val types = activityTypeRepository.observeAll().first().map { it.id }.toMutableSet()
                var newCount = 0
                var changed = 0
                for (training in imported.trainings) {
                    val type = GarminImportPlan.type(training, now)
                    if (types.add(type.id)) activityTypeRepository.upsert(type)
                    val initial = GarminImportPlan.training(training, null, now)
                    val previous = existing[initial.externalId]
                    val entry = GarminImportPlan.training(training, previous, now)
                    if (previous == null || previous != entry.copy(updatedAt = previous.updatedAt)) {
                        activityRepository.upsert(entry)
                        if (previous == null) newCount++ else changed++
                    }
                }
                _garminImportReport.value = imported.diagnostic +
                    "\nGewicht: ${weights.size} neu übernommen; ${imported.weights.size - weights.size} vorhanden, gleicher Wert, Starttag oder ungültig." +
                    "\nTraining: $newCount neu, $changed aktualisiert, ${imported.trainings.size - newCount - changed} unverändert." +
                    "\nTrainingsenergie zählt mit; Trainingsschritte werden von der Schrittenergie abgezogen. Ohne Trainingsschritte entfällt an diesem Tag die zusätzliche Schrittenergie."
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _garminImportReport.value = "Garmin-Import fehlgeschlagen: ${e.javaClass.simpleName}"
            }
        }
    }

    // Abend-Erinnerung (Aufgabe 18): Alarm, Benachrichtigung und Berechtigungsstatus.
    val eveningScheduler: EveningAlarmScheduler by lazy { EveningAlarmScheduler(appContext, clock, zoneProvider) }
    val notificationController: NotificationController by lazy { NotificationController(appContext) }

    private val _notificationsEnabled = MutableStateFlow(true)

    /** `false`, wenn Benachrichtigungen für die App ausgeschaltet oder (ab API 33) nicht erlaubt sind; der Dashboard-Hinweis liest das. */
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled

    /** Liest den Systemzustand neu (beim Fortsetzen der Activity und nach dem Berechtigungsdialog). */
    fun refreshNotificationsEnabled() {
        _notificationsEnabled.value = notificationController.areNotificationsEnabled()
    }

    private val appPrefs by lazy { appContext.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }

    /** Ob der Berechtigungsdialog nach dem Onboarding schon einmal gezeigt wurde (nur lokal, nicht im Export). */
    var notificationPermissionAsked: Boolean
        get() = appPrefs.getBoolean("notification_permission_asked", false)
        set(value) = appPrefs.edit().putBoolean("notification_permission_asked", value).apply()
}
