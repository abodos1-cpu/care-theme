package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.apps.DeviceAppsLoader
import com.example.data.apps.InstalledAppInfo
import com.example.data.audio.CarAudioEngine
import com.example.data.audio.MusicPlayerState
import com.example.data.audio.QuranStationCategory
import com.example.data.hazard.ActiveRoadHazardAlert
import com.example.data.hazard.PendingQuickHazardCapture
import com.example.data.hazard.RoadHazardEngine
import com.example.data.hazard.RoadHazardEntity
import com.example.data.hazard.RoadHazardRepository
import com.example.data.hazard.RoadHazardShareCodec
import com.example.data.hazard.RoadHazardType
import com.example.data.hazard.RoadHazardVoiceAnnouncer
import com.example.data.hazard.RoadShockDetector
import com.example.data.hazard.RoadShockPromptState
import com.example.data.local.AppDatabase
import java.io.File
import com.example.data.local.MaintenanceItemEntity
import com.example.data.local.MaintenanceRepository
import com.example.data.local.ServiceHistoryEntity
import com.example.data.prayer.PrayerTimesCalculator
import com.example.data.prayer.PrayerTimesUiState
import com.example.data.preferences.CockpitFontFamilyPreset
import com.example.data.preferences.CockpitPreferencesRepository
import com.example.data.preferences.CockpitSettings
import com.example.data.preferences.CockpitTextColorPreset
import com.example.data.preferences.HudBackgroundStyle
import com.example.data.preferences.ScreenDimensionMode
import com.example.data.preferences.SpeedometerBarColorPreset
import com.example.data.preferences.SpeedometerSize
import com.example.data.preferences.SpeedometerStyle
import com.example.data.preferences.TirePressureUnit
import com.example.data.preferences.TopIconsAlignment
import com.example.data.preferences.WeatherEffectPreviewMode
import com.example.data.preferences.WeatherIconStyle
import com.example.data.preferences.WeatherScreenEffectStyle
import com.example.data.telemetry.Obd2Manager
import com.example.data.telemetry.ObdAdapterType
import com.example.data.telemetry.ObdDeviceCandidate
import com.example.data.telemetry.ObdLiveSnapshot
import com.example.data.telemetry.SystemConnectivityMonitor
import com.example.data.telemetry.SystemConnectivityState
import com.example.data.telemetry.TripTrackerService
import com.example.data.telemetry.VehicleTelemetryManager
import com.example.data.telemetry.VehicleTelemetryState
import com.example.data.weather.WeatherPresets
import com.example.data.weather.WeatherService
import com.example.data.weather.WeatherUiState
import com.example.data.security.CloudLicenseRules
import com.example.data.security.DeviceIdentitySnapshot
import com.example.data.security.DeviceLicenseManager
import com.example.data.security.DeviceLicenseUiState
import com.example.data.advisor.PrimaryDocumentType
import com.example.data.advisor.VehicleVinDecoder
import com.example.data.advisor.VinDecodedProfile
import com.example.data.preferences.CustomVehicleRegistry
import com.example.data.preferences.VehicleColorOption
import com.example.data.preferences.VehicleModelSpec
import com.example.data.preferences.VinVehicleMatchResult
import com.example.data.preferences.matchVehicleModelFromVin
import com.example.data.preferences.resolveVehicleModel
import com.example.data.vehicle.Vehicle360PackManager
import com.example.data.vehicle.VehiclePackUiState
import com.example.data.update.ApkDownloadResult
import com.example.data.update.ApkInstallStatusBus
import com.example.data.update.ApkInstallUiState
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateInstaller
import com.example.data.update.UpdateCheckState
import java.lang.ref.WeakReference
import java.util.TimeZone
import kotlin.math.roundToInt
import com.example.ui.theme.CockpitAccentTheme
import com.example.ui.theme.CockpitBackgroundScene
import com.example.ui.theme.ReadyThemePreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatArabicWeekday(date: Date = Date()): String {
    val cal = Calendar.getInstance().apply { time = date }
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SUNDAY -> "الأحد"
        Calendar.MONDAY -> "الإثنين"
        Calendar.TUESDAY -> "الثلاثاء"
        Calendar.WEDNESDAY -> "الأربعاء"
        Calendar.THURSDAY -> "الخميس"
        Calendar.FRIDAY -> "الجمعة"
        Calendar.SATURDAY -> "السبت"
        else -> ""
    }
}

fun formatNumericDate(date: Date = Date()): String =
    SimpleDateFormat("yyyy/M/d", Locale.US).format(date)

fun formatArabicWeekdayAndDate(date: Date = Date()): String {
    val weekdayAr = formatArabicWeekday(date)
    val dateStr = formatNumericDate(date)
    return if (weekdayAr.isNotEmpty()) "$weekdayAr • $dateStr" else dateStr
}

enum class CockpitDestination(val route: String, val labelAr: String) {
    COCKPIT("cockpit", "الرئيسية"),
    APPS("apps", "التطبيقات"),
    NAVIGATION("navigation", "الخرائط"),
    MEDIA("media", "القرآن"),
    MAINTENANCE("maintenance", "الصيانة"),
    VEHICLE("vehicle", "السيارة"),
    CUSTOMIZE("customize", "الإعدادات"),
    PHONE("phone", "الاتصال")
}

@Immutable
data class MaintenanceCardModel(
    val entity: MaintenanceItemEntity,
    val distanceDrivenKm: Double,
    val remainingKm: Double,
    val consumedPercent: Int,
    val remainingPercent: Int
) {
    val statusLevel: MaintenanceStatusLevel
        get() = when {
            consumedPercent >= 90 -> MaintenanceStatusLevel.CRITICAL
            consumedPercent >= 75 -> MaintenanceStatusLevel.WARNING
            else -> MaintenanceStatusLevel.OPTIMAL
        }
}

enum class MaintenanceStatusLevel { OPTIMAL, WARNING, CRITICAL }

@Immutable
data class ClockDateState(
    val timeText: String = "00:00",
    val periodAr: String = "ص",
    val weekdayAr: String = "",
    val numericDateText: String = "",
    val dateTextAr: String = "",
    val minuteBucket: Long = 0L
)

@Immutable
data class MaintenanceReminderBanner(
    val id: String,
    val titleAr: String,
    val detailAr: String,
    val isCritical: Boolean
)

@Immutable
data class AppUpdateUiBundle(
    val checkState: UpdateCheckState = UpdateCheckState.Idle,
    val installState: ApkInstallUiState = ApkInstallUiState.Idle,
    val isBannerDismissed: Boolean = false
)

@Immutable
data class HardwareActivationSnapshot(
    val isLoaded: Boolean = false,
    val deviceIdentity: DeviceIdentitySnapshot? = null,
    val hasValidLocalCloudActivation: Boolean = false,
    val activatedUid: String = "",
    val activatedEmail: String = ""
)

@Immutable
data class RoadHazardUiBundle(
    val hazards: List<RoadHazardEntity> = emptyList(),
    val activeAlert: ActiveRoadHazardAlert? = null,
    val pendingQuickCapture: PendingQuickHazardCapture? = null,
    val shockPrompt: RoadShockPromptState? = null,
    val hasShockHardwareSensor: Boolean = false,
    val statusMessageAr: String? = null
)

@Immutable
data class CockpitUiState(
    val settings: CockpitSettings = CockpitSettings(),
    val telemetry: VehicleTelemetryState = VehicleTelemetryState(),
    val connectivity: SystemConnectivityState = SystemConnectivityState(),
    val music: MusicPlayerState = MusicPlayerState(),
    val weather: WeatherUiState = WeatherUiState.Loading,
    val prayerTimes: PrayerTimesUiState = PrayerTimesUiState(),
    val clockDate: ClockDateState = ClockDateState(),
    val maintenanceCards: List<MaintenanceCardModel> = emptyList(),
    val serviceHistory: List<ServiceHistoryEntity> = emptyList(),
    val deviceApps: List<InstalledAppInfo> = emptyList(),
    val isDeviceAppsLoading: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val overspeedAlertActive: Boolean = false,
    val engineTempAlertActive: Boolean = false,
    val gearboxTempAlertActive: Boolean = false,
    val tirePressureAlertActive: Boolean = false,
    val lowTireAlertSummaryAr: String = "",
    val activeMaintenanceAlert: MaintenanceReminderBanner? = null,
    val isAlertTonePlaying: Boolean = false,
    val liveTripElapsedSeconds: Long = 0L,
    val isBackgroundTripTrackerRunning: Boolean = false,
    val obdSnapshot: ObdLiveSnapshot = ObdLiveSnapshot(),
    val obdDevices: List<ObdDeviceCandidate> = emptyList(),
    val appUpdate: AppUpdateUiBundle = AppUpdateUiBundle(),
    val deviceLicense: DeviceLicenseUiState = DeviceLicenseUiState(),
    val licenseFeedbackErrorAr: String = ""
)

class CockpitViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = CockpitPreferencesRepository(application)
    private val db = AppDatabase.getInstance(application)
    private val maintenanceRepo = MaintenanceRepository(db.maintenanceDao())
    private val roadHazardRepo = RoadHazardRepository(db.roadHazardDao())
    private val roadHazardEngine = RoadHazardEngine()
    private val weatherService = WeatherService()
    private val audioEngine = CarAudioEngine(application, viewModelScope)
    private val roadHazardAnnouncer = RoadHazardVoiceAnnouncer(application) { durationMs ->
        audioEngine.duckTemporarily(durationMs)
    }
    private val roadShockDetector = RoadShockDetector(
        context = application,
        currentSpeedProvider = { telemetryManager.state.value.speedKmh },
        onStrongShockDetected = { peakG -> onRoadShockImpulseDetected(peakG) }
    )
    private val connectivityMonitor = SystemConnectivityMonitor(application)
    private val obd2Manager = Obd2Manager(application, viewModelScope)

    private val telemetryManager = VehicleTelemetryManager(
        context = application,
        scope = viewModelScope,
        onDistanceTraveledKm = { delta ->
            val shouldWriteHere = telemetryManagerStateIsDemo() || !TripTrackerService.isRunning.value
            if (shouldWriteHere) {
                viewModelScope.launch { prefsRepo.addDistanceKm(delta) }
            }
        }
    )

    private fun telemetryManagerStateIsDemo(): Boolean =
        telemetryManager.state.value.isDemoSimulationActive

    private val weatherFlow = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    private val clockFlow = MutableStateFlow(ClockDateState())
    private val locationPermissionFlow = MutableStateFlow(false)
    private val deviceAppsFlow = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val deviceAppsLoadingFlow = MutableStateFlow(true)

    private val overspeedAlertActiveFlow = MutableStateFlow(false)
    private val engineTempAlertActiveFlow = MutableStateFlow(false)
    private val gearboxTempAlertActiveFlow = MutableStateFlow(false)
    private val tirePressureAlertActiveFlow = MutableStateFlow(false)
    private val lowTireAlertSummaryFlow = MutableStateFlow("")
    private val activeMaintenanceAlertFlow = MutableStateFlow<MaintenanceReminderBanner?>(null)
    private val isAlertTonePlayingFlow = MutableStateFlow(false)
    private val liveTripExtraSecondsFlow = MutableStateFlow(0L)
    private val appUpdateCheckStateFlow = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    private val apkInstallStateFlow = MutableStateFlow<ApkInstallUiState>(ApkInstallUiState.Idle)
    private val dismissedUpdateBannerTagFlow = MutableStateFlow<String?>(null)
    private val deviceIdentityFlow = MutableStateFlow<DeviceIdentitySnapshot?>(null)
    val currentDeviceIdentityFlow: StateFlow<DeviceIdentitySnapshot?> = deviceIdentityFlow.asStateFlow()
    val preferencesRepository: CockpitPreferencesRepository get() = prefsRepo
    private val keystoreTagFlow = MutableStateFlow<Pair<Boolean, ByteArray?>>(false to null)
    private val loadedSettingsFlow = prefsRepo.settingsFlow
        .map { true to it }
        .onStart { emit(false to CockpitSettings()) }
    val hardwareActivationFlow: StateFlow<HardwareActivationSnapshot> = combine(
        deviceIdentityFlow,
        keystoreTagFlow,
        loadedSettingsFlow
    ) { identity, (keystoreLoaded, keystoreTag), (settingsLoaded, settings) ->
        if (!settingsLoaded || identity == null || !keystoreLoaded) {
            HardwareActivationSnapshot(
                isLoaded = false,
                deviceIdentity = identity
            )
        } else {
            val secret = DeviceLicenseManager.readConfiguredActivationSecret()
            val expectedProof = DeviceLicenseManager.computeBindingProof(
                deviceId = identity.deviceId,
                certDigestHex = identity.certDigestHex,
                secret = secret,
                keystoreMacBytes = keystoreTag
            )
            val savedBindingValid = DeviceLicenseManager.isSavedBindingValidForDevice(
                identity = identity,
                settings = settings,
                secret = secret,
                expectedProofDigestOverride = expectedProof
            )
            val localCloudActive = identity.hasValidSignature &&
                CloudLicenseRules.isPermanentDeviceActivationValid(
                    cachedUid = settings.cloudLicenseUid,
                    currentUid = settings.cloudLicenseUid,
                    savedDeviceBindingValid = savedBindingValid,
                    cachedStatus = settings.cloudLicenseStatus
                )
            HardwareActivationSnapshot(
                isLoaded = true,
                deviceIdentity = identity,
                hasValidLocalCloudActivation = localCloudActive,
                activatedUid = if (localCloudActive) settings.cloudLicenseUid else "",
                activatedEmail = if (localCloudActive) settings.cloudLicenseEmail else ""
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = HardwareActivationSnapshot()
        )
    private val licenseTickFlow = MutableStateFlow(System.currentTimeMillis())
    private val licenseFeedbackErrorFlow = MutableStateFlow("")
    private var licenseLockoutJob: Job? = null

    private val apkStatusAction: String = "${application.packageName}.ACTION_APK_INSTALL_STATUS"

    private val toneLock = Any()
    private var toneGenerator: ToneGenerator? = null
    private var alertToneJob: Job? = null
    private var continuousTireAlarmJob: Job? = null
    private var overspeedLingerJob: Job? = null
    private var engineAlertJob: Job? = null
    private var gearboxAlertJob: Job? = null
    private var maintenanceBannerJob: Job? = null
    private var installSessionWatchdogJob: Job? = null
    private var quickHazardAutoSaveJob: Job? = null
    private var shockPromptTimeoutJob: Job? = null
    private var hazardStatusClearJob: Job? = null
    private var foregroundActivityRef: WeakReference<Activity>? = null

    private val activeRoadHazardAlertFlow = MutableStateFlow<ActiveRoadHazardAlert?>(null)
    private val pendingQuickHazardCaptureFlow = MutableStateFlow<PendingQuickHazardCapture?>(null)
    private val roadShockPromptFlow = MutableStateFlow<RoadShockPromptState?>(null)
    private val roadHazardStatusMessageFlow = MutableStateFlow<String?>(null)
    private val hasShockHardwareSensorFlow = MutableStateFlow(false)
    @Volatile
    private var lastQuickCaptureRawCoords: Pair<Double, Double>? = null

    val roadHazardUiState: StateFlow<RoadHazardUiBundle> = combine(
        roadHazardRepo.hazards,
        activeRoadHazardAlertFlow,
        pendingQuickHazardCaptureFlow,
        roadShockPromptFlow,
        combine(roadHazardStatusMessageFlow, hasShockHardwareSensorFlow) { msg, hasSensor -> msg to hasSensor }
    ) { hazards, activeAlert, pendingCapture, shockPrompt, (statusMessage, hasShockSensor) ->
        RoadHazardUiBundle(
            hazards = hazards,
            activeAlert = activeAlert,
            pendingQuickCapture = pendingCapture,
            shockPrompt = shockPrompt,
            hasShockHardwareSensor = hasShockSensor,
            statusMessageAr = statusMessage
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = RoadHazardUiBundle()
        )

    private var lastHandledStreetEventId: Long = 0L
    private var lastOverspeedAlarmMillis: Long = 0L
    private var wasOverSpeedLimit: Boolean = false
    private var wasEngineOverheated: Boolean = false
    private var lastEngineAlarmMillis: Long = 0L
    private var wasGearboxOverheated: Boolean = false
    private var lastGearboxAlarmMillis: Long = 0L
    private var dismissedTireAlertKey: String? = null
    private val notifiedMaintenanceKeys = mutableSetOf<String>()
    private val prayerCacheLock = Any()
    private var lastPrayerCacheKey: String = ""
    private var lastPrayerCachedState: PrayerTimesUiState = PrayerTimesUiState()

    private fun computePrayerState(
        minuteBucket: Long,
        cityId: String,
        gpsLat: Double?,
        gpsLon: Double?
    ): PrayerTimesUiState {
        val presetCity = WeatherPresets.findById(cityId)
        val useGpsCoord = (cityId == "gps" && gpsLat != null && gpsLon != null)
        val effectiveLat = if (useGpsCoord) gpsLat else presetCity.lat
        val effectiveLon = if (useGpsCoord) gpsLon else presetCity.lon
        val locationLabel = if (useGpsCoord) "موقعي الحالي" else presetCity.nameAr
        val targetTz = if (useGpsCoord) TimeZone.getDefault() else PrayerTimesCalculator.timeZoneForPresetCity(cityId)
        val safeMillis = if (minuteBucket > 0L) minuteBucket * 60_000L else System.currentTimeMillis()
        val cacheKey = "$minuteBucket|$cityId|${(effectiveLat * 100.0).roundToInt()}|${(effectiveLon * 100.0).roundToInt()}|${targetTz.id}"
        synchronized(prayerCacheLock) {
            if (cacheKey == lastPrayerCacheKey) {
                return lastPrayerCachedState
            }
        }
        val computed = PrayerTimesCalculator.computePrayerTimesUiState(
            nowMillis = safeMillis,
            latDeg = effectiveLat,
            lonDeg = effectiveLon,
            timeZone = targetTz,
            locationNameAr = locationLabel,
            isFromGps = useGpsCoord
        )
        synchronized(prayerCacheLock) {
            lastPrayerCacheKey = cacheKey
            lastPrayerCachedState = computed
        }
        return computed
    }

    private data class AlertUiBundle(
        val overspeedActive: Boolean,
        val engineTempActive: Boolean,
        val gearboxTempActive: Boolean,
        val tirePressureActive: Boolean,
        val lowTireSummary: String,
        val maintenanceBanner: MaintenanceReminderBanner?,
        val isTonePlaying: Boolean,
        val liveTripExtraSec: Long,
        val isTrackerRunning: Boolean,
        val obdSnapshot: ObdLiveSnapshot,
        val obdDevices: List<ObdDeviceCandidate>
    )

    private data class SafetyAlertFlags(
        val overspeedActive: Boolean,
        val engineTempActive: Boolean,
        val gearboxTempActive: Boolean,
        val tirePressureActive: Boolean,
        val lowTireSummary: String
    )

    private val safetyAlertFlagsFlow = combine(
        overspeedAlertActiveFlow,
        engineTempAlertActiveFlow,
        gearboxTempAlertActiveFlow,
        tirePressureAlertActiveFlow,
        lowTireAlertSummaryFlow
    ) { over, eng, gbx, tireActive, tireSummary ->
        SafetyAlertFlags(over, eng, gbx, tireActive, tireSummary)
    }

    private val obdCombinedFlow = combine(
        obd2Manager.snapshot,
        obd2Manager.discoveredDevices,
        TripTrackerService.isRunning
    ) { snap, devs, trackerRunning -> Triple(snap, devs, trackerRunning) }

    private val alertsFlow = combine(
        safetyAlertFlagsFlow,
        activeMaintenanceAlertFlow,
        isAlertTonePlayingFlow,
        liveTripExtraSecondsFlow,
        obdCombinedFlow
    ) { safety, maintenance, tonePlaying, tripExtraSec, obdTriple ->
        AlertUiBundle(
            overspeedActive = safety.overspeedActive,
            engineTempActive = safety.engineTempActive,
            gearboxTempActive = safety.gearboxTempActive,
            tirePressureActive = safety.tirePressureActive,
            lowTireSummary = safety.lowTireSummary,
            maintenanceBanner = maintenance,
            isTonePlaying = tonePlaying,
            liveTripExtraSec = tripExtraSec,
            isTrackerRunning = obdTriple.third,
            obdSnapshot = obdTriple.first,
            obdDevices = obdTriple.second
        )
    }

    private val appUpdateBundleFlow = combine(
        appUpdateCheckStateFlow,
        apkInstallStateFlow,
        dismissedUpdateBannerTagFlow
    ) { checkState, installState, dismissedTag ->
        val availableTag = (checkState as? UpdateCheckState.UpdateAvailable)?.releaseTag
        AppUpdateUiBundle(
            checkState = checkState,
            installState = installState,
            isBannerDismissed = availableTag != null && availableTag == dismissedTag
        )
    }

    private val deviceLicenseFlow = combine(
        deviceIdentityFlow,
        prefsRepo.settingsFlow,
        keystoreTagFlow,
        licenseTickFlow,
        licenseFeedbackErrorFlow
    ) { identity, settings, (keystoreLoaded, keystoreTag), nowMillis, feedbackError ->
        if (identity == null) {
            return@combine DeviceLicenseUiState() to feedbackError
        }
        val secret = DeviceLicenseManager.readConfiguredActivationSecret()
        val state = if (!keystoreLoaded && DeviceLicenseManager.isConfiguredSecretValue(secret) && settings.activatedDeviceId.isNotBlank()) {
            DeviceLicenseManager.evaluateAccessState(
                identity = identity,
                settings = CockpitSettings(),
                nowMillis = nowMillis
            )
        } else {
            val expectedProof = DeviceLicenseManager.computeBindingProof(
                deviceId = identity.deviceId,
                certDigestHex = identity.certDigestHex,
                secret = secret,
                keystoreMacBytes = keystoreTag
            )
            DeviceLicenseManager.evaluateAccessState(
                identity = identity,
                settings = settings,
                nowMillis = nowMillis,
                expectedProofDigestOverride = expectedProof
            )
        }
        state to feedbackError
    }

    val themeSettingsFlow: StateFlow<CockpitSettings> = prefsRepo.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = CockpitSettings()
        )

    val appUpdateStateFlow: StateFlow<AppUpdateUiBundle> = appUpdateBundleFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = AppUpdateUiBundle()
        )

    val uiState: StateFlow<CockpitUiState> = combine(
        prefsRepo.settingsFlow,
        telemetryManager.state,
        connectivityMonitor.state,
        audioEngine.state,
        weatherFlow,
        clockFlow,
        maintenanceRepo.maintenanceItems,
        maintenanceRepo.serviceHistory,
        locationPermissionFlow,
        deviceAppsFlow,
        deviceAppsLoadingFlow,
        alertsFlow,
        appUpdateBundleFlow,
        deviceLicenseFlow
    ) { values ->
        val settings = values[0] as CockpitSettings
        val telemetry = values[1] as VehicleTelemetryState
        val connectivity = values[2] as SystemConnectivityState
        val music = values[3] as MusicPlayerState
        val weather = values[4] as WeatherUiState
        val clockDate = values[5] as ClockDateState
        @Suppress("UNCHECKED_CAST")
        val items = values[6] as List<MaintenanceItemEntity>
        @Suppress("UNCHECKED_CAST")
        val history = values[7] as List<ServiceHistoryEntity>
        val hasPerm = values[8] as Boolean
        @Suppress("UNCHECKED_CAST")
        val apps = values[9] as List<InstalledAppInfo>
        val appsLoading = values[10] as Boolean
        val alertBundle = values[11] as AlertUiBundle
        val appUpdateBundle = values[12] as AppUpdateUiBundle
        @Suppress("UNCHECKED_CAST")
        val licensePair = values[13] as Pair<DeviceLicenseUiState, String>

        val safeOdometerKm = if (settings.odometerKm.isFinite()) settings.odometerKm else 0.0
        val cards = items.map { item ->
            val safeInterval = item.intervalKm.coerceAtLeast(1)
            val driven = (safeOdometerKm - item.lastServiceKm).coerceAtLeast(0.0)
            val remaining = (safeInterval - driven).coerceAtLeast(0.0)
            val consumed = ((driven / safeInterval.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            val remainPct = (100 - consumed).coerceIn(0, 100)
            MaintenanceCardModel(
                entity = item,
                distanceDrivenKm = driven,
                remainingKm = remaining,
                consumedPercent = consumed,
                remainingPercent = remainPct
            )
        }

        val prayerTimes = computePrayerState(
            minuteBucket = clockDate.minuteBucket,
            cityId = settings.selectedCityId,
            gpsLat = telemetry.latitude,
            gpsLon = telemetry.longitude
        )

        CockpitUiState(
            settings = settings,
            telemetry = telemetry,
            connectivity = connectivity,
            music = music,
            weather = weather,
            prayerTimes = prayerTimes,
            clockDate = clockDate,
            maintenanceCards = cards,
            serviceHistory = history,
            deviceApps = apps,
            isDeviceAppsLoading = appsLoading,
            hasLocationPermission = hasPerm,
            overspeedAlertActive = alertBundle.overspeedActive,
            engineTempAlertActive = alertBundle.engineTempActive,
            gearboxTempAlertActive = alertBundle.gearboxTempActive,
            tirePressureAlertActive = alertBundle.tirePressureActive,
            lowTireAlertSummaryAr = alertBundle.lowTireSummary,
            activeMaintenanceAlert = alertBundle.maintenanceBanner,
            isAlertTonePlaying = alertBundle.isTonePlaying,
            liveTripElapsedSeconds = settings.tripElapsedSeconds + alertBundle.liveTripExtraSec,
            isBackgroundTripTrackerRunning = alertBundle.isTrackerRunning,
            obdSnapshot = alertBundle.obdSnapshot,
            obdDevices = alertBundle.obdDevices,
            appUpdate = appUpdateBundle,
            deviceLicense = licensePair.first,
            licenseFeedbackErrorAr = licensePair.second
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = CockpitUiState()
        )

    init {
        startClockTicker()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { CustomVehicleRegistry.loadFromDisk(getApplication()) }
            val identity = runCatching {
                DeviceLicenseManager.captureDeviceIdentity(getApplication())
            }.getOrElse {
                DeviceIdentitySnapshot(
                    deviceId = DeviceLicenseManager.computeDeviceId(
                        androidId = "fallback_${android.os.Build.MODEL}",
                        packageName = getApplication<Application>().packageName,
                        certDigestHex = ""
                    ),
                    certDigestHex = "",
                    signingPrefix = "",
                    hasValidSignature = true
                )
            }
            deviceIdentityFlow.value = identity
            val ksTag = runCatching {
                DeviceLicenseManager.computeKeystoreBindingTag(
                    deviceId = identity.deviceId,
                    certDigestHex = identity.certDigestHex
                )
            }.getOrNull()
            keystoreTagFlow.value = true to ksTag
        }
        viewModelScope.launch {
            ApkInstallStatusBus.events.collect { statusIntent ->
                onPackageInstallerStatusBroadcast(statusIntent)
            }
        }
        viewModelScope.launch(Dispatchers.Default) {
            delay(1_400L)
            observeSpeedAndStreetAlerts()
            observeVehicleSafetyAlerts()
            observeMaintenanceReminders()
            observeObd2Connection()
            observeBackgroundTripTracker()
            observeRoadHazards()
            observeRoadShockDetector()
        }
        viewModelScope.launch(Dispatchers.IO) {
            val initialSettings = prefsRepo.settingsFlow.first()
            maintenanceRepo.ensureSeeded(initialSettings.odometerKm)
            roadHazardRepo.initialize()
            hasShockHardwareSensorFlow.value = roadShockDetector.hasHardwareSensor
            delay(1_600L)
            connectivityMonitor.startMonitoring()
            telemetryManager.startCompassUpdates()
            delay(750L)
            obd2Manager.startMonitoring(
                autoConnect = initialSettings.obdAutoConnect,
                adapterType = initialSettings.obdAdapterType,
                savedAddress = initialSettings.obdPreferredDeviceAddress,
                host = initialSettings.obdWifiHost,
                port = initialSettings.obdWifiPort
            )
            refreshWeather()
            delay(1_100L)
            refreshDeviceApps()
            delay(2_800L)
            checkForAppUpdates(silentIfError = true)
        }
    }

    private data class ObdConfigKey(
        val autoConnect: Boolean,
        val adapterType: ObdAdapterType,
        val savedAddress: String,
        val host: String,
        val port: Int
    )

    private fun observeObd2Connection() {
        viewModelScope.launch(Dispatchers.Default) {
            obd2Manager.snapshot.collect { snap ->
                telemetryManager.applyObdSnapshot(snap)
                val ecuVin = snap.vehicleVin
                if (!ecuVin.isNullOrBlank() && com.example.data.advisor.VehicleVinDecoder.isValidVinFormat(ecuVin)) {
                    val current = prefsRepo.settingsFlow.first()
                    if (current.vehicleVin.isBlank() ||
                        (current.vehicleVin.equals(ecuVin, ignoreCase = true) && !current.vehicleVinVerifiedByObd)
                    ) {
                        val decoded = com.example.data.advisor.VehicleVinDecoder.decodeWithOnlineNhtsa(
                            rawVin = ecuVin,
                            verifiedByObd = true
                        )
                        prefsRepo.saveVehicleVinProfile(
                            vin = decoded.vin,
                            make = decoded.make.ifBlank { current.vehicleVinMake },
                            model = decoded.model.ifBlank { current.vehicleVinModel },
                            year = decoded.modelYear.ifBlank { current.vehicleVinYear },
                            engine = decoded.engineSummary.ifBlank { current.vehicleVinEngine },
                            verifiedByObd = true,
                            todayKey = com.example.data.advisor.VehicleVinDecoder.todayDayKey()
                        )
                    }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.settingsFlow
                .map { s ->
                    ObdConfigKey(
                        autoConnect = s.obdAutoConnect,
                        adapterType = s.obdAdapterType,
                        savedAddress = s.obdPreferredDeviceAddress,
                        host = s.obdWifiHost,
                        port = s.obdWifiPort
                    )
                }
                .distinctUntilChanged()
                .collect { cfg ->
                    obd2Manager.updateConfig(
                        autoConnect = cfg.autoConnect,
                        adapterType = cfg.adapterType,
                        savedAddress = cfg.savedAddress,
                        host = cfg.host,
                        port = cfg.port
                    )
                }
        }
    }

    private fun observeBackgroundTripTracker() {
        viewModelScope.launch(Dispatchers.Default) {
            combine(
                locationPermissionFlow,
                prefsRepo.settingsFlow.map { it.tripBackgroundTrackingEnabled }.distinctUntilChanged()
            ) { perm, enabled -> perm to enabled }
                .distinctUntilChanged()
                .collect { (hasPerm, enabled) ->
                    syncBackgroundTripService(hasPerm, enabled)
                }
        }
    }

    private fun syncBackgroundTripService(hasLocationPerm: Boolean, enabled: Boolean) {
        val ctx = getApplication<Application>()
        if (hasLocationPerm && enabled) {
            if (!TripTrackerService.isRunning.value) {
                TripTrackerService.start(ctx)
            }
        } else if (TripTrackerService.isRunning.value) {
            TripTrackerService.stop(ctx)
        }
    }

    private fun observeSpeedAndStreetAlerts() {
        viewModelScope.launch(Dispatchers.Default) {
            val speedConfigFlow = prefsRepo.settingsFlow
                .map { s -> Triple(s.speedAlertSoundEnabled, s.gpsAutoSpeedLimit, s.speedLimitKmh) }
                .distinctUntilChanged()
            combine(speedConfigFlow, telemetryManager.state) { cfg, telemetry ->
                cfg to telemetry
            }.collect { (cfg, telemetry) ->
                val (soundEnabled, gpsAutoSpeedLimit, manualSpeedLimit) = cfg
                val effectiveLimit = if (gpsAutoSpeedLimit && telemetry.gpsRoadSpeedLimitKmh != null) {
                    telemetry.gpsRoadSpeedLimitKmh
                } else {
                    manualSpeedLimit
                }

                // Street entry is now a silent visual notification ONLY (no audio tone on street entry)
                if (telemetry.streetEntryEventId > lastHandledStreetEventId) {
                    lastHandledStreetEventId = telemetry.streetEntryEventId
                }

                // Trigger 5-second loud alarm & 5-second visual warning ONLY when exceeding speed limit
                val isOver = telemetry.speedKmh > effectiveLimit && telemetry.speedKmh > 0
                val now = System.currentTimeMillis()
                if (isOver) {
                    overspeedAlertActiveFlow.value = true
                    overspeedLingerJob?.cancel()
                    if ((!wasOverSpeedLimit || now - lastOverspeedAlarmMillis >= 15_000L) && soundEnabled) {
                        lastOverspeedAlarmMillis = now
                        playLoudFiveSecondAlert()
                    }
                } else if (wasOverSpeedLimit && overspeedAlertActiveFlow.value) {
                    // Keep warning visible for 5 seconds only after dropping below speed limit
                    overspeedLingerJob?.cancel()
                    overspeedLingerJob = viewModelScope.launch {
                        delay(5_000L)
                        overspeedAlertActiveFlow.value = false
                    }
                }
                wasOverSpeedLimit = isOver
            }
        }
    }

    private fun observeVehicleSafetyAlerts() {
        viewModelScope.launch(Dispatchers.Default) {
            val safetyThresholdsFlow = prefsRepo.settingsFlow
                .map { s -> Triple(s.engineTempWarningC, s.gearboxTempWarningC, s.tirePressureAlertPsi) }
                .distinctUntilChanged()
            combine(safetyThresholdsFlow, telemetryManager.state) { thresholds, telemetry ->
                thresholds to telemetry
            }.collect { (thresholds, telemetry) ->
                val (engineTempWarningC, gearboxTempWarningC, tirePressureAlertPsi) = thresholds
                val now = System.currentTimeMillis()

                // 1. Engine Coolant Temperature Warning (default >= 105°C, 5-second visual + audio alert)
                val isEngineHot = telemetry.engineTempC >= engineTempWarningC
                if (isEngineHot) {
                    if (!wasEngineOverheated || now - lastEngineAlarmMillis >= 25_000L) {
                        lastEngineAlarmMillis = now
                        engineTempAlertActiveFlow.value = true
                        engineAlertJob?.cancel()
                        engineAlertJob = viewModelScope.launch {
                            delay(5_000L)
                            engineTempAlertActiveFlow.value = false
                        }
                        playLoudFiveSecondAlert()
                    }
                } else {
                    engineAlertJob?.cancel()
                    engineTempAlertActiveFlow.value = false
                }
                wasEngineOverheated = isEngineHot

                // 2. Gearbox Fluid Temperature Warning (default >= 105°C, 5-second visual + audio alert)
                val isGearboxHot = telemetry.gearboxTempC >= gearboxTempWarningC
                if (isGearboxHot) {
                    if (!wasGearboxOverheated || now - lastGearboxAlarmMillis >= 25_000L) {
                        lastGearboxAlarmMillis = now
                        gearboxTempAlertActiveFlow.value = true
                        gearboxAlertJob?.cancel()
                        gearboxAlertJob = viewModelScope.launch {
                            delay(5_000L)
                            gearboxTempAlertActiveFlow.value = false
                        }
                        playLoudFiveSecondAlert()
                    }
                } else {
                    gearboxAlertJob?.cancel()
                    gearboxTempAlertActiveFlow.value = false
                }
                wasGearboxOverheated = isGearboxHot

                // 3. Tire Pressure Warning (<= 25 PSI critical, allowed 30+ PSI; continuous alarm until manual close)
                val tires = listOf(
                    telemetry.frontLeftTire,
                    telemetry.frontRightTire,
                    telemetry.rearLeftTire,
                    telemetry.rearRightTire
                )
                val lowTires = tires.filter { it.pressurePsi <= tirePressureAlertPsi }
                if (lowTires.isNotEmpty()) {
                    val key = lowTires.map { it.id }.sorted().joinToString(",")
                    lowTireAlertSummaryFlow.value = lowTires.joinToString(" • ") {
                        "${it.labelAr} (${it.pressurePsi} PSI)"
                    }
                    if (key != dismissedTireAlertKey) {
                        tirePressureAlertActiveFlow.value = true
                        startContinuousTireAlarm()
                    }
                } else {
                    if (tires.all { it.pressurePsi >= 30 }) {
                        dismissedTireAlertKey = null
                    }
                    stopContinuousTireAlarm()
                    tirePressureAlertActiveFlow.value = false
                    lowTireAlertSummaryFlow.value = ""
                }
            }
        }
    }

    private fun observeMaintenanceReminders() {
        viewModelScope.launch(Dispatchers.Default) {
            combine(
                prefsRepo.settingsFlow.map { it.odometerKm }.distinctUntilChanged(),
                maintenanceRepo.maintenanceItems
            ) { odometerKm, items ->
                odometerKm to items
            }.collect { (odometerKm, items) ->
                if (items.isEmpty()) return@collect
                val safeOdometerKm = if (odometerKm.isFinite()) odometerKm else 0.0
                val alertCards = items.map { item ->
                    val safeInterval = item.intervalKm.coerceAtLeast(1)
                    val driven = (safeOdometerKm - item.lastServiceKm).coerceAtLeast(0.0)
                    val remaining = (safeInterval - driven).coerceAtLeast(0.0)
                    val consumed = ((driven / safeInterval.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                    val remainPct = (100 - consumed).coerceIn(0, 100)
                    MaintenanceCardModel(item, driven, remaining, consumed, remainPct)
                }.filter { it.statusLevel != MaintenanceStatusLevel.OPTIMAL }

                // Clean out keys that returned to OPTIMAL after service reset
                val activeKeys = alertCards.map { "${it.entity.id}_${it.statusLevel.name}" }.toSet()
                notifiedMaintenanceKeys.retainAll(activeKeys)

                val newlyDue = alertCards
                    .sortedByDescending { it.consumedPercent }
                    .firstOrNull { "${it.entity.id}_${it.statusLevel.name}" !in notifiedMaintenanceKeys }

                if (newlyDue != null) {
                    notifiedMaintenanceKeys.add("${newlyDue.entity.id}_${newlyDue.statusLevel.name}")
                    val isCrit = newlyDue.statusLevel == MaintenanceStatusLevel.CRITICAL
                    val detail = if (isCrit) {
                        "تجاوز الاستهلاك ${newlyDue.consumedPercent}% — المتبقي ${String.format(Locale.US, "%,.0f", newlyDue.remainingKm)} كم"
                    } else {
                        "اقترب موعد الصيانة (${newlyDue.consumedPercent}%) — المتبقي ${String.format(Locale.US, "%,.0f", newlyDue.remainingKm)} كم"
                    }
                    triggerMaintenanceReminderAlert(
                        banner = MaintenanceReminderBanner(
                            id = newlyDue.entity.id,
                            titleAr = "تذكير صيانة: ${newlyDue.entity.titleAr}",
                            detailAr = detail,
                            isCritical = isCrit
                        ),
                        playSound = false
                    )
                }
            }
        }
    }

    private fun triggerMaintenanceReminderAlert(
        banner: MaintenanceReminderBanner,
        playSound: Boolean
    ) {
        activeMaintenanceAlertFlow.value = banner
        maintenanceBannerJob?.cancel()
        maintenanceBannerJob = viewModelScope.launch {
            delay(12_000L)
            activeMaintenanceAlertFlow.value = null
        }
        if (playSound) {
            playLoudFiveSecondAlert()
        }
    }

    private fun getOrCreateToneGeneratorLocked(): ToneGenerator {
        return toneGenerator ?: ToneGenerator(AudioManager.STREAM_ALARM, 100).also {
            toneGenerator = it
        }
    }

    /** Plays a crisp alarm tone on STREAM_ALARM for 5 seconds on overspeed or thermal alerts. */
    fun playLoudFiveSecondAlert() {
        if (continuousTireAlarmJob?.isActive == true) return
        alertToneJob?.cancel()
        alertToneJob = viewModelScope.launch(Dispatchers.Default) {
            isAlertTonePlayingFlow.value = true
            try {
                val startTime = System.currentTimeMillis()
                while (isActive && System.currentTimeMillis() - startTime < 5_000L) {
                    synchronized(toneLock) {
                        getOrCreateToneGeneratorLocked()
                            .startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 460)
                    }
                    delay(580L)
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            } finally {
                synchronized(toneLock) {
                    runCatching { toneGenerator?.stopTone() }
                }
                if (continuousTireAlarmJob?.isActive != true) {
                    isAlertTonePlayingFlow.value = false
                }
            }
        }
    }

    /** Plays a persistent alarm loop on STREAM_ALARM for low tire pressure until manually dismissed. */
    private fun startContinuousTireAlarm() {
        if (continuousTireAlarmJob?.isActive == true) return
        alertToneJob?.cancel()
        continuousTireAlarmJob = viewModelScope.launch(Dispatchers.Default) {
            isAlertTonePlayingFlow.value = true
            try {
                while (isActive && tirePressureAlertActiveFlow.value) {
                    synchronized(toneLock) {
                        getOrCreateToneGeneratorLocked()
                            .startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 520)
                    }
                    delay(700L)
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            } finally {
                synchronized(toneLock) {
                    runCatching { toneGenerator?.stopTone() }
                }
                isAlertTonePlayingFlow.value = false
            }
        }
    }

    private fun stopContinuousTireAlarm() {
        continuousTireAlarmJob?.cancel()
        continuousTireAlarmJob = null
        if (alertToneJob?.isActive != true) {
            isAlertTonePlayingFlow.value = false
            synchronized(toneLock) {
                runCatching { toneGenerator?.stopTone() }
            }
        }
    }

    fun stopAlertTone() {
        alertToneJob?.cancel()
        continuousTireAlarmJob?.cancel()
        continuousTireAlarmJob = null
        isAlertTonePlayingFlow.value = false
        synchronized(toneLock) {
            runCatching { toneGenerator?.stopTone() }
        }
    }

    fun dismissTirePressureAlert() {
        val telemetry = telemetryManager.state.value
        val threshold = uiState.value.settings.tirePressureAlertPsi
        val lowIds = listOf(
            telemetry.frontLeftTire,
            telemetry.frontRightTire,
            telemetry.rearLeftTire,
            telemetry.rearRightTire
        ).filter { it.pressurePsi <= threshold }
            .map { it.id }
            .sorted()
            .joinToString(",")
        if (lowIds.isNotEmpty()) {
            dismissedTireAlertKey = lowIds
        }
        stopContinuousTireAlarm()
        tirePressureAlertActiveFlow.value = false
    }

    fun dismissActiveAlerts() {
        stopAlertTone()
        overspeedLingerJob?.cancel()
        overspeedAlertActiveFlow.value = false
        engineAlertJob?.cancel()
        engineTempAlertActiveFlow.value = false
        gearboxAlertJob?.cancel()
        gearboxTempAlertActiveFlow.value = false
        if (tirePressureAlertActiveFlow.value) {
            dismissTirePressureAlert()
        }
        maintenanceBannerJob?.cancel()
        activeMaintenanceAlertFlow.value = null
        telemetryManager.dismissStreetEntryAlert()
    }

    fun refreshDeviceApps() {
        viewModelScope.launch {
            deviceAppsLoadingFlow.value = true
            deviceAppsFlow.value = DeviceAppsLoader.loadInstalledApps(getApplication())
            deviceAppsLoadingFlow.value = false
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch(Dispatchers.Default) {
            clockFlow.value = buildClockDateState()
            while (isActive) {
                delay(1000L)
                val next = buildClockDateState()
                if (next != clockFlow.value) {
                    clockFlow.value = next
                }
                val tel = telemetryManager.state.value
                val isDriving = tel.speedKmh > 0 || tel.isDemoSimulationActive || tel.rpm > 1050
                if (TripTrackerService.isRunning.value || !isDriving) {
                    // Flush any accumulated seconds once when stopping or handing off to TripTrackerService,
                    // then stay completely idle so stationary HUD doesn't recompose every second.
                    val pending = liveTripExtraSecondsFlow.value
                    if (pending > 0L) {
                        liveTripExtraSecondsFlow.value = 0L
                        if (!TripTrackerService.isRunning.value) {
                            prefsRepo.addTripElapsedSeconds(pending)
                        }
                    }
                } else {
                    val nextExtra = liveTripExtraSecondsFlow.value + 1L
                    if (nextExtra >= 30L) {
                        liveTripExtraSecondsFlow.value = 0L
                        prefsRepo.addTripElapsedSeconds(nextExtra)
                    } else {
                        liveTripExtraSecondsFlow.value = nextExtra
                    }
                }
            }
        }
    }

    private fun buildClockDateState(): ClockDateState {
        val now = Date()
        val timeFmt = SimpleDateFormat("hh:mm", Locale.US)
        val amPmFmt = SimpleDateFormat("a", Locale.US)
        val isAm = amPmFmt.format(now).equals("AM", ignoreCase = true)
        val weekday = formatArabicWeekday(now)
        val dateNum = formatNumericDate(now)
        return ClockDateState(
            timeText = timeFmt.format(now),
            periodAr = if (isAm) "ص" else "م",
            weekdayAr = weekday,
            numericDateText = dateNum,
            dateTextAr = if (weekday.isNotEmpty()) "$weekday • $dateNum" else dateNum,
            minuteBucket = now.time / 60_000L
        )
    }

    fun onLocationPermissionResult(granted: Boolean) {
        locationPermissionFlow.value = granted
        if (granted) {
            viewModelScope.launch(Dispatchers.Default) {
                telemetryManager.startGpsUpdates()
            }
            refreshWeather()
        }
        viewModelScope.launch(Dispatchers.Default) {
            delay(150L)
            syncBackgroundTripService(granted, uiState.value.settings.tripBackgroundTrackingEnabled)
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val settings = prefsRepo.settingsFlow.first()
            val tel = telemetryManager.state.value
            val presetCity = WeatherPresets.findById(settings.selectedCityId)
            val gpsLat = tel.latitude
            val gpsLon = tel.longitude
            val useGps = settings.selectedCityId == "gps" && gpsLat != null && gpsLon != null

            val lat = if (useGps) gpsLat else presetCity.lat
            val lon = if (useGps) gpsLon else presetCity.lon
            val label = if (useGps) "موقعي الحالي" else presetCity.nameAr

            weatherFlow.value = WeatherUiState.Loading
            weatherFlow.value = weatherService.fetchCurrentWeather(lat, lon, label, useGps)
        }
    }

    fun selectWeatherCity(cityId: String) {
        viewModelScope.launch {
            prefsRepo.setSelectedCityId(cityId)
            refreshWeather()
        }
    }

    // Telemetry & Drive Controls
    fun toggleDemoSimulation() = telemetryManager.toggleDemoSimulation()
    fun toggleLowTirePressureDemo() = telemetryManager.toggleLowTirePressureDemo()

    // Mileage & Maintenance
    fun updateOdometer(newKm: Double) {
        viewModelScope.launch { prefsRepo.setOdometerKm(newKm) }
    }

    fun addDemoMileage(km: Double) {
        viewModelScope.launch { prefsRepo.addDistanceKm(km) }
    }

    fun resetTripMeter() {
        liveTripExtraSecondsFlow.value = 0L
        viewModelScope.launch { prefsRepo.resetTrip() }
    }

    fun resetTripBMeter() {
        viewModelScope.launch { prefsRepo.resetTripB() }
    }

    fun resetAllTripMeters() {
        liveTripExtraSecondsFlow.value = 0L
        viewModelScope.launch { prefsRepo.resetAllTripMeters() }
    }

    fun resetAllMetersIncludingOdometer() {
        liveTripExtraSecondsFlow.value = 0L
        viewModelScope.launch { prefsRepo.resetAllMetersIncludingOdometer() }
    }

    fun setTripCustomScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setTripCustomScale(scale) }
    }

    fun setTripBackgroundTrackingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setTripBackgroundTrackingEnabled(enabled)
            syncBackgroundTripService(locationPermissionFlow.value, enabled)
        }
    }

    fun setMiniMapSizeFractions(widthFraction: Float, heightFraction: Float) {
        viewModelScope.launch { prefsRepo.setMiniMapSizeFractions(widthFraction, heightFraction) }
    }

    fun setMiniMapAutoLaunchGoogleMaps(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setMiniMapAutoLaunchGoogleMaps(enabled) }
    }

    fun setDockTabVisible(route: String, visible: Boolean) {
        viewModelScope.launch { prefsRepo.setDockTabVisible(route, visible) }
    }

    fun moveDockTab(route: String, delta: Int) {
        viewModelScope.launch { prefsRepo.moveDockTab(route, delta) }
    }

    fun moveDockTabToIndex(key: String, targetIndex: Int) {
        viewModelScope.launch { prefsRepo.moveDockTabToIndex(key, targetIndex) }
    }

    fun swapDockTabs(routeA: String, routeB: String) {
        viewModelScope.launch { prefsRepo.swapDockTabs(routeA, routeB) }
    }

    fun addDockAppShortcut(packageName: String, targetIndex: Int? = null) {
        viewModelScope.launch { prefsRepo.addDockAppShortcut(packageName, targetIndex) }
    }

    fun replaceDockItemWithApp(oldKey: String, packageName: String) {
        viewModelScope.launch { prefsRepo.replaceDockItemWithApp(oldKey, packageName) }
    }

    fun moveHomeMiddleWidget(widgetKey: String, delta: Int) {
        viewModelScope.launch { prefsRepo.moveHomeMiddleWidget(widgetKey, delta) }
    }

    fun swapHomeMiddleWidgets(keyA: String, keyB: String) {
        viewModelScope.launch { prefsRepo.swapHomeMiddleWidgets(keyA, keyB) }
    }

    fun setHomeMiddleWidgetScale(widgetKey: String, scale: Float) {
        viewModelScope.launch { prefsRepo.setHomeMiddleWidgetScale(widgetKey, scale) }
    }

    fun setMiddleWidgetPosition(widgetKey: String, xFrac: Float, yFrac: Float) {
        viewModelScope.launch { prefsRepo.setMiddleWidgetPosition(widgetKey, xFrac, yFrac) }
    }

    fun resetMiddleWidgetPosition(widgetKey: String) {
        viewModelScope.launch { prefsRepo.resetMiddleWidgetPosition(widgetKey) }
    }

    fun bringMiddleWidgetToFront(widgetKey: String) {
        viewModelScope.launch { prefsRepo.bringMiddleWidgetToFront(widgetKey) }
    }

    fun moveHomeBottomTile(tileKey: String, delta: Int) {
        viewModelScope.launch { prefsRepo.moveHomeBottomTile(tileKey, delta) }
    }

    fun swapHomeBottomTiles(keyA: String, keyB: String) {
        viewModelScope.launch { prefsRepo.swapHomeBottomTiles(keyA, keyB) }
    }

    fun moveTopIcon(iconKey: String, delta: Int) {
        viewModelScope.launch { prefsRepo.moveTopIcon(iconKey, delta) }
    }

    fun swapTopIcons(keyA: String, keyB: String) {
        viewModelScope.launch { prefsRepo.swapTopIcons(keyA, keyB) }
    }

    fun setHomeWidgetVisible(widgetKey: String, visible: Boolean) {
        viewModelScope.launch { prefsRepo.setHomeWidgetVisible(widgetKey, visible) }
    }

    fun setTopIconVisible(iconKey: String, visible: Boolean) {
        viewModelScope.launch { prefsRepo.setTopIconVisible(iconKey, visible) }
    }

    fun resetLayoutToDefault() {
        viewModelScope.launch { prefsRepo.resetLayoutToDefault() }
    }

    fun resetMaintenanceItem(item: MaintenanceItemEntity, notes: String) {
        viewModelScope.launch {
            val odo = prefsRepo.settingsFlow.first().odometerKm
            maintenanceRepo.resetMaintenanceItem(item, odo, notes)
            activeMaintenanceAlertFlow.value?.let {
                if (it.id == item.id) activeMaintenanceAlertFlow.value = null
            }
        }
    }

    fun updateMaintenanceInterval(item: MaintenanceItemEntity, newIntervalKm: Int) {
        viewModelScope.launch {
            maintenanceRepo.updateInterval(item, newIntervalKm)
        }
    }

    fun addCustomMaintenanceReminder(titleAr: String, subtitleAr: String, intervalKm: Int) {
        viewModelScope.launch {
            val odo = prefsRepo.settingsFlow.first().odometerKm
            maintenanceRepo.addCustomReminder(titleAr, subtitleAr, intervalKm, odo)
            triggerMaintenanceReminderAlert(
                banner = MaintenanceReminderBanner(
                    id = "created_${System.currentTimeMillis()}",
                    titleAr = "تم تفعيل تذكير: $titleAr",
                    detailAr = "سيتم تنبيهك كل ${String.format(Locale.US, "%,d", intervalKm.coerceAtLeast(500))} كم",
                    isCritical = false
                ),
                playSound = false
            )
        }
    }

    fun updateCustomMaintenanceReminder(
        item: MaintenanceItemEntity,
        newTitleAr: String,
        newSubtitleAr: String,
        newIntervalKm: Int
    ) {
        viewModelScope.launch {
            maintenanceRepo.updateCustomReminder(item, newTitleAr, newSubtitleAr, newIntervalKm)
        }
    }

    fun deleteCustomMaintenanceReminder(id: String) {
        viewModelScope.launch {
            maintenanceRepo.deleteCustomReminder(id)
        }
    }

    // Vehicle Primary Documents & Optional Date Reminders
    fun setPrimaryDocumentExpiryDate(type: PrimaryDocumentType, isoDate: String) {
        viewModelScope.launch {
            prefsRepo.setPrimaryDocumentExpiryDate(type, isoDate)
        }
    }

    fun addCustomDocumentReminder(
        titleAr: String,
        expiryIsoDate: String,
        note: String = ""
    ) {
        viewModelScope.launch {
            prefsRepo.addCustomDocumentReminder(titleAr, expiryIsoDate, note)
        }
    }

    fun updateCustomDocumentReminder(
        id: String,
        titleAr: String,
        expiryIsoDate: String,
        note: String = ""
    ) {
        viewModelScope.launch {
            prefsRepo.updateCustomDocumentReminder(id, titleAr, expiryIsoDate, note)
        }
    }

    fun deleteCustomDocumentReminder(id: String) {
        viewModelScope.launch {
            prefsRepo.deleteCustomDocumentReminder(id)
        }
    }

    // Customization
    fun selectBackgroundScene(scene: CockpitBackgroundScene) {
        viewModelScope.launch { prefsRepo.setBackgroundScene(scene) }
    }

    fun applyReadyThemePreset(preset: ReadyThemePreset) {
        viewModelScope.launch { prefsRepo.applyReadyThemePreset(preset) }
    }

    fun selectAccentTheme(theme: CockpitAccentTheme) {
        viewModelScope.launch { prefsRepo.setAccentTheme(theme) }
    }

    fun setTabColor(route: String, color: Color) {
        viewModelScope.launch { prefsRepo.setTabColor(route, color) }
    }

    fun setAllTabsColor(color: Color) {
        viewModelScope.launch { prefsRepo.setAllTabsColor(color) }
    }

    fun setCarOrientation(yawDeg: Float, pitchDeg: Float) {
        viewModelScope.launch { prefsRepo.setCarOrientation(yawDeg, pitchDeg) }
    }

    fun setCustomAccentColor(color: Color?) {
        viewModelScope.launch { prefsRepo.setCustomAccentColor(color) }
    }

    fun setTopIconsColor(color: Color?) {
        viewModelScope.launch { prefsRepo.setTopIconsColor(color) }
    }

    fun setMiddleIconsColor(color: Color?) {
        viewModelScope.launch { prefsRepo.setMiddleIconsColor(color) }
    }

    fun setBottomBarUnifiedColor(color: Color?) {
        viewModelScope.launch { prefsRepo.setBottomBarUnifiedColor(color) }
    }

    fun setUnifiedAllColors(color: Color) {
        viewModelScope.launch { prefsRepo.setUnifiedAllColors(color) }
    }

    fun resetCustomColorsToThemeDefault() {
        viewModelScope.launch { prefsRepo.resetCustomColorsToThemeDefault() }
    }

    fun selectSpeedometerStyle(style: SpeedometerStyle) {
        viewModelScope.launch { prefsRepo.setSpeedometerStyle(style) }
    }

    fun setSpeedometerBarColorPreset(preset: SpeedometerBarColorPreset) {
        viewModelScope.launch { prefsRepo.setSpeedometerBarColorPreset(preset) }
    }

    fun cycleSpeedometerStyle() {
        viewModelScope.launch {
            val current = prefsRepo.settingsFlow.first().speedometerStyle
            val styles = SpeedometerStyle.entries
            val next = styles[(styles.indexOf(current) + 1) % styles.size]
            prefsRepo.setSpeedometerStyle(next)
        }
    }

    fun selectSpeedometerSize(size: SpeedometerSize) {
        viewModelScope.launch { prefsRepo.setSpeedometerSize(size) }
    }

    fun setSpeedometerCustomScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setSpeedometerCustomScale(scale) }
    }

    fun setVehicleName(name: String) {
        viewModelScope.launch { prefsRepo.setVehicleName(name) }
    }

    private val _vehiclePackUiState = MutableStateFlow<VehiclePackUiState>(VehiclePackUiState.Idle)
    val vehiclePackUiState: StateFlow<VehiclePackUiState> = _vehiclePackUiState.asStateFlow()
    private var vehiclePackJob: Job? = null

    fun setSelectedVehicleProfile(
        brandId: String,
        modelId: String,
        variantAr: String,
        colorId: String,
        displayName: String
    ) {
        viewModelScope.launch {
            prefsRepo.setSelectedVehicleProfile(
                brandId = brandId,
                modelId = modelId,
                variantAr = variantAr,
                colorId = colorId,
                displayName = displayName
            )
        }
    }

    fun downloadOrGenerateVehiclePack(
        modelId: String,
        colorId: String,
        forceRedownload: Boolean = false,
        isActivatedUser: Boolean = false
    ) {
        CustomVehicleRegistry.loadFromDisk(getApplication())
        val model = resolveVehicleModel(modelId)
        downloadOrGenerateVehiclePackForSpec(
            model = model,
            colorId = colorId,
            forceRedownload = forceRedownload,
            isActivatedUser = isActivatedUser
        )
    }

    fun refreshFreeVehicleCatalogIndex(forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentDeviceId = deviceIdentityFlow.value?.deviceId
            Vehicle360PackManager.refreshCloudCatalogIndex(
                deviceId = currentDeviceId,
                forceRefresh = forceRefresh
            )
        }
    }

    fun installDeviceAssignedVehiclePack(
        assignment: com.example.data.vehicle.DeviceAssignedVehicleSpec,
        onInstalled: (VehicleModelSpec, VehicleColorOption) -> Unit = { _, _ -> }
    ) {
        vehiclePackJob?.cancel()
        vehiclePackJob = viewModelScope.launch(Dispatchers.IO) {
            val color = VehicleColorOption.fromId(assignment.colorId)
            _vehiclePackUiState.value = VehiclePackUiState.Working(
                modelId = assignment.modelId,
                colorId = color.id,
                stepIndex = 0,
                totalSteps = 5,
                statusAr = "جاري تنزيل سيارتك المخصصة (${assignment.titleAr}) من المستودع المجاني...",
                isAiTask = false,
                stageIndex = 1
            )
            try {
                val (spec, _) = Vehicle360PackManager.downloadDeviceAssignedVehiclePack(
                    context = getApplication(),
                    assignment = assignment,
                    onProgress = { progressState ->
                        _vehiclePackUiState.value = progressState
                    }
                )
                prefsRepo.setSelectedVehicleProfile(
                    brandId = spec.brand.id,
                    modelId = spec.id,
                    variantAr = spec.variantsAr.firstOrNull().orEmpty(),
                    colorId = color.id,
                    displayName = spec.shortTitleAr
                )
                _vehiclePackUiState.value = VehiclePackUiState.Success(
                    modelId = spec.id,
                    colorId = color.id,
                    messageAr = "تم تحميل وتطبيق سيارتك المخصصة (${spec.shortTitleAr}) بـ 360° مجاناً ✓",
                    readyForPreviewSave = true
                )
                withContext(Dispatchers.Main) {
                    onInstalled(spec, color)
                }
            } catch (e: CancellationException) {
                _vehiclePackUiState.value = VehiclePackUiState.Idle
                throw e
            } catch (e: Exception) {
                _vehiclePackUiState.value = VehiclePackUiState.Error(
                    modelId = assignment.modelId,
                    colorId = color.id,
                    messageAr = e.localizedMessage ?: "تعذر تنزيل السيارة المخصصة حالياً. تحقق من الإنترنت وحاول مجدداً."
                )
            }
        }
    }

    fun downloadOrGenerateVehiclePackForSpec(
        model: VehicleModelSpec,
        colorId: String,
        forceRedownload: Boolean = false,
        isActivatedUser: Boolean = false
    ) {
        vehiclePackJob?.cancel()
        val color = VehicleColorOption.fromId(colorId)
        val currentDeviceId = deviceIdentityFlow.value?.deviceId
        vehiclePackJob = viewModelScope.launch(Dispatchers.IO) {
            if (model.isDynamicVinModel) {
                CustomVehicleRegistry.registerAndPersist(getApplication(), model)
            }
            _vehiclePackUiState.value = VehiclePackUiState.Working(
                modelId = model.id,
                colorId = color.id,
                stepIndex = 0,
                totalSteps = 10,
                statusAr = "جاري فحص المستودع المجاني لـ ${model.shortTitleAr} (${color.labelAr})...",
                isAiTask = false,
                stageIndex = 1
            )
            try {
                Vehicle360PackManager.downloadOrGenerateVehiclePack(
                    context = getApplication(),
                    model = model,
                    color = color,
                    forceRedownload = forceRedownload,
                    deviceId = currentDeviceId,
                    isActivatedUser = isActivatedUser,
                    onProgress = { progressState ->
                        _vehiclePackUiState.value = progressState
                    }
                )
                _vehiclePackUiState.value = VehiclePackUiState.Success(
                    modelId = model.id,
                    colorId = color.id,
                    messageAr = "اكتمل تحميل وتنقية مجسم 360° لـ ${model.shortTitleAr} (${color.labelAr}) — عاين السيارة ثم اضغط حفظ ✓",
                    readyForPreviewSave = true
                )
            } catch (e: CancellationException) {
                _vehiclePackUiState.value = VehiclePackUiState.Idle
                throw e
            } catch (e: com.example.data.advisor.AiQuotaExceededException) {
                _vehiclePackUiState.value = VehiclePackUiState.Error(
                    modelId = model.id,
                    colorId = color.id,
                    messageAr = e.quotaMessageAr,
                    isAppCheckError = false,
                    isNotInRepoYet = false
                )
            } catch (e: Exception) {
                val isAppCheck = com.example.data.vehicle.VehicleAiImageEnhancer.isAppCheckError(e)
                val isBilling = com.example.data.vehicle.VehicleAiImageEnhancer.isBillingOrPlanError(e)
                _vehiclePackUiState.value = VehiclePackUiState.Error(
                    modelId = model.id,
                    colorId = color.id,
                    messageAr = if (isBilling) {
                        "هذه السيارة (${model.shortTitleAr}) ليست مضافة في المستودع المجاني بعد. اضغط «طلب تجهيز سيارتي 360° مجاناً» وسنجهزها وننزلها مباشرة على معرّف شاشتك بدون أي تكلفة."
                    } else {
                        e.localizedMessage ?: "هذه السيارة ليست متوفرة بعد في المستودع المجاني — يمكنك طلب تجهيزها مجاناً بالأسفل."
                    },
                    isAppCheckError = isAppCheck && !isBilling,
                    isNotInRepoYet = isBilling || !isAppCheck
                )
            }
        }
    }

    fun enhanceVehiclePackWithAi(
        modelId: String,
        colorId: String,
        isActivatedUser: Boolean = false
    ) {
        vehiclePackJob?.cancel()
        CustomVehicleRegistry.loadFromDisk(getApplication())
        val model = resolveVehicleModel(modelId)
        val color = VehicleColorOption.fromId(colorId)
        vehiclePackJob = viewModelScope.launch(Dispatchers.IO) {
            _vehiclePackUiState.value = VehiclePackUiState.Working(
                modelId = model.id,
                colorId = color.id,
                stepIndex = 0,
                totalSteps = 5,
                statusAr = "جاري تشغيل تحسين الذكاء الاصطناعي لـ ${model.shortTitleAr}...",
                isAiTask = true
            )
            try {
                Vehicle360PackManager.enhanceVehiclePackWithAi(
                    context = getApplication(),
                    model = model,
                    color = color,
                    isActivatedUser = isActivatedUser,
                    onProgress = { progressState ->
                        _vehiclePackUiState.value = progressState
                    }
                )
                _vehiclePackUiState.value = VehiclePackUiState.Success(
                    modelId = model.id,
                    colorId = color.id,
                    messageAr = "تم تحسين الدقة والجنوط والألوان وحفظ النسخة الأصلية للاستعادة ✨"
                )
            } catch (e: CancellationException) {
                _vehiclePackUiState.value = VehiclePackUiState.Idle
                throw e
            } catch (e: com.example.data.advisor.AiQuotaExceededException) {
                _vehiclePackUiState.value = VehiclePackUiState.Error(
                    modelId = model.id,
                    colorId = color.id,
                    messageAr = e.quotaMessageAr,
                    isAppCheckError = false
                )
            } catch (e: Exception) {
                val isAppCheck = com.example.data.vehicle.VehicleAiImageEnhancer.isAppCheckError(e)
                _vehiclePackUiState.value = VehiclePackUiState.Error(
                    modelId = model.id,
                    colorId = color.id,
                    messageAr = e.localizedMessage ?: "تعذر تحسين الصور بالذكاء الاصطناعي. حاول مجدداً.",
                    isAppCheckError = isAppCheck
                )
            }
        }
    }

    fun restoreOriginalVehiclePack(modelId: String, colorId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val restored = Vehicle360PackManager.restoreOriginalPack(getApplication(), modelId, colorId)
            _vehiclePackUiState.value = if (restored) {
                VehiclePackUiState.Success(
                    modelId = modelId,
                    colorId = colorId,
                    messageAr = "تمت استعادة الصور الأصلية بنجاح ✓"
                )
            } else {
                VehiclePackUiState.Error(
                    modelId = modelId,
                    colorId = colorId,
                    messageAr = "لا توجد نسخة أصلية محفوظة لاستعادتها."
                )
            }
        }
    }

    fun deleteCachedVehiclePack(modelId: String, colorId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            Vehicle360PackManager.deleteCachedPack(getApplication(), modelId, colorId)
            _vehiclePackUiState.value = VehiclePackUiState.Success(
                modelId = modelId,
                colorId = colorId,
                messageAr = "تم حذف حزمة الصور من ذاكرة الجهاز."
            )
        }
    }

    fun cancelVehiclePackTask() {
        vehiclePackJob?.cancel()
        vehiclePackJob = null
        _vehiclePackUiState.value = VehiclePackUiState.Idle
    }

    fun clearVehiclePackStatus() {
        if (_vehiclePackUiState.value !is VehiclePackUiState.Working) {
            _vehiclePackUiState.value = VehiclePackUiState.Idle
        }
    }

    fun decodeVinForVehicleSelector(
        rawVin: String,
        onResult: (VinDecodedProfile, VinVehicleMatchResult?) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val decoded = VehicleVinDecoder.decodeWithOnlineNhtsa(rawVin, verifiedByObd = false)
            if (VehicleVinDecoder.isValidVinFormat(decoded.vin)) {
                prefsRepo.saveVehicleVinProfile(
                    vin = decoded.vin,
                    make = decoded.make,
                    model = decoded.model,
                    year = decoded.modelYear,
                    engine = decoded.engineSummary,
                    verifiedByObd = false,
                    todayKey = VehicleVinDecoder.todayDayKey()
                )
            }
            val match = matchVehicleModelFromVin(
                make = decoded.make,
                model = decoded.model,
                year = decoded.modelYear,
                vin = decoded.vin,
                bodyClass = decoded.bodyClass
            )
            if (match != null && match.model.isDynamicVinModel) {
                CustomVehicleRegistry.registerAndPersist(getApplication(), match.model)
            }
            withContext(Dispatchers.Main) {
                onResult(decoded, match)
            }
        }
    }

    fun setHudBackgroundStyle(style: HudBackgroundStyle) {
        viewModelScope.launch { prefsRepo.setHudBackgroundStyle(style) }
    }

    fun setHudBackgroundAlpha(alpha: Float) {
        viewModelScope.launch { prefsRepo.setHudBackgroundAlpha(alpha) }
    }

    fun setTabBackgroundAlpha(alpha: Float) {
        viewModelScope.launch { prefsRepo.setTabBackgroundAlpha(alpha) }
    }

    fun setAllTransparency(alpha: Float) {
        viewModelScope.launch { prefsRepo.setAllTransparency(alpha) }
    }

    fun setWeatherIconStyle(style: WeatherIconStyle) {
        viewModelScope.launch { prefsRepo.setWeatherIconStyle(style) }
    }

    fun setWeatherScreenEffectStyle(style: WeatherScreenEffectStyle) {
        viewModelScope.launch { prefsRepo.setWeatherScreenEffectStyle(style) }
    }

    fun setWeatherEffectPreviewMode(mode: WeatherEffectPreviewMode) {
        viewModelScope.launch { prefsRepo.setWeatherEffectPreviewMode(mode) }
    }

    fun setCompassCustomScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setCompassCustomScale(scale) }
    }

    fun setEyeComfortLevel(level: Float) {
        viewModelScope.launch { prefsRepo.setEyeComfortLevel(level) }
    }

    fun setTirePressureUnit(unit: TirePressureUnit) {
        viewModelScope.launch { prefsRepo.setTirePressureUnit(unit) }
    }

    fun setSpeedLimitKmh(limit: Int) {
        viewModelScope.launch { prefsRepo.setSpeedLimitKmh(limit) }
    }

    fun setGpsAutoSpeedLimit(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setGpsAutoSpeedLimit(enabled) }
    }

    fun setSpeedAlertSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setSpeedAlertSoundEnabled(enabled)
            if (!enabled && !tirePressureAlertActiveFlow.value) stopAlertTone()
        }
    }

    fun setEngineTempWarningC(tempC: Int) {
        viewModelScope.launch { prefsRepo.setEngineTempWarningC(tempC) }
    }

    fun setGearboxTempWarningC(tempC: Int) {
        viewModelScope.launch { prefsRepo.setGearboxTempWarningC(tempC) }
    }

    fun setTirePressureAlertPsi(psi: Int) {
        viewModelScope.launch { prefsRepo.setTirePressureAlertPsi(psi) }
    }

    fun cycleStreetSpeedLimit() {
        viewModelScope.launch {
            val presets = listOf(40, 60, 80, 100, 120)
            val current = prefsRepo.settingsFlow.first().speedLimitKmh
            val nextIdx = (presets.indexOfFirst { it >= current } + 1) % presets.size
            prefsRepo.setSpeedLimitKmh(presets[nextIdx])
        }
    }

    fun setScreenDimensionMode(mode: ScreenDimensionMode) {
        viewModelScope.launch { prefsRepo.setScreenDimensionMode(mode) }
    }

    fun setAutoUiScale(auto: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoUiScale(auto) }
    }

    fun setManualUiScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setManualUiScale(scale) }
    }

    fun setCarSplitRatio(ratio: Float) {
        viewModelScope.launch { prefsRepo.setCarSplitRatio(ratio) }
    }

    fun setScreenMarginDp(marginDp: Int) {
        viewModelScope.launch { prefsRepo.setScreenMarginDp(marginDp) }
    }

    fun setLeftDockSafePaddingDp(paddingDp: Int) {
        viewModelScope.launch { prefsRepo.setLeftDockSafePaddingDp(paddingDp) }
    }

    fun setTopBarAutoMode(auto: Boolean) {
        viewModelScope.launch { prefsRepo.setTopBarAutoMode(auto) }
    }

    fun setTopBarIconsAlignment(alignment: TopIconsAlignment) {
        viewModelScope.launch { prefsRepo.setTopBarIconsAlignment(alignment) }
    }

    fun setTopBarIconsScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setTopBarIconsScale(scale) }
    }

    fun setMiddleBarIconsScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setMiddleBarIconsScale(scale) }
    }

    fun setBottomBarIconsScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setBottomBarIconsScale(scale) }
    }

    fun setAllBarsIconsScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setAllBarsIconsScale(scale) }
    }

    fun resetBarsIconsScaleToDefault() {
        viewModelScope.launch { prefsRepo.resetBarsIconsScaleToDefault() }
    }

    fun setFontFamilyPreset(preset: CockpitFontFamilyPreset) {
        viewModelScope.launch { prefsRepo.setFontFamilyPreset(preset) }
    }

    fun setFontScaleMultiplier(scale: Float) {
        viewModelScope.launch { prefsRepo.setFontScaleMultiplier(scale) }
    }

    fun setBoldTextEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBoldTextEnabled(enabled) }
    }

    fun setFontColorPreset(preset: CockpitTextColorPreset) {
        viewModelScope.launch { prefsRepo.setFontColorPreset(preset) }
    }

    fun resetScreenDimensionsToAuto() {
        viewModelScope.launch { prefsRepo.resetScreenDimensionsToAuto() }
    }

    // OBD-II Multi-Adapter Controls
    fun onBluetoothPermissionResult(granted: Boolean) {
        if (granted) {
            obd2Manager.refreshBondedDevices()
            if (uiState.value.settings.obdAutoConnect) {
                obd2Manager.tryAutoConnectIfIdle(silentIfNone = true)
            }
        }
    }

    fun setObdAutoConnect(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setObdAutoConnect(enabled) }
    }

    fun setObdAdapterType(type: ObdAdapterType) {
        viewModelScope.launch { prefsRepo.setObdAdapterType(type) }
    }

    fun scanObdDevices() {
        obd2Manager.refreshBondedDevices()
        obd2Manager.startBleDiscovery()
    }

    fun connectObdDevice(device: ObdDeviceCandidate) {
        viewModelScope.launch {
            prefsRepo.setObdPreferredDevice(device.name, device.address)
            val chosenType = uiState.value.settings.obdAdapterType.let {
                if (it == ObdAdapterType.AUTO_SMART) device.adapterType else it
            }
            obd2Manager.connectByAddress(device.address, chosenType)
        }
    }

    fun connectObdWifi(host: String, port: Int) {
        viewModelScope.launch {
            prefsRepo.setObdAdapterType(ObdAdapterType.WIFI_TCP)
            prefsRepo.setObdWifiEndpoint(host, port)
            obd2Manager.connectWifi(host, port)
        }
    }

    fun autoConnectObdNow() {
        obd2Manager.refreshBondedDevices()
        obd2Manager.tryAutoConnectIfIdle(silentIfNone = false)
    }

    fun disconnectObd() {
        obd2Manager.disconnect(userInitiated = true)
    }

    // Quran Radio & Audio Player
    fun selectQuranCategory(category: QuranStationCategory) = audioEngine.selectCategory(category)
    fun togglePlayPause() = audioEngine.togglePlayPause()
    fun nextTrack() = audioEngine.nextTrack()
    fun previousTrack() = audioEngine.previousTrack()
    fun selectTrack(index: Int) = audioEngine.selectTrack(index)
    fun selectAudioEpisode(episodeIndex: Int) = audioEngine.selectEpisode(episodeIndex)
    fun nextAudioEpisode() = audioEngine.nextEpisode()
    fun previousAudioEpisode() = audioEngine.previousEpisode()
    fun seekMusic(fraction: Float) = audioEngine.seekToFraction(fraction)
    fun setMusicVolume(volume: Float) = audioEngine.setVolume(volume)
    fun toggleMusicShuffle() = audioEngine.toggleShuffle()
    fun toggleMusicRepeat() = audioEngine.toggleRepeat()
    fun addLocalAudioFile(uri: Uri) = audioEngine.addLocalAudioUri(uri)
    fun setPreferredPhoneAppPackage(packageName: String) {
        viewModelScope.launch { prefsRepo.setPreferredPhoneAppPackage(packageName) }
    }

    fun setPreferredNavigationAppPackage(packageName: String) {
        viewModelScope.launch { prefsRepo.setPreferredNavigationAppPackage(packageName) }
    }

    // In-App GitHub Auto-Updater (shared between Home Cockpit alert banner & Settings card)
    fun checkForAppUpdates(silentIfError: Boolean = false) {
        if (appUpdateCheckStateFlow.value is UpdateCheckState.Checking) return
        if (!silentIfError) {
            appUpdateCheckStateFlow.value = UpdateCheckState.Checking
        }
        viewModelScope.launch {
            val result = AppUpdateChecker.checkLatestRelease(
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE
            )
            if (silentIfError && result is UpdateCheckState.Error && appUpdateCheckStateFlow.value is UpdateCheckState.Idle) {
                return@launch
            }
            appUpdateCheckStateFlow.value = result
        }
    }

    fun setForegroundActivity(activity: Activity?) {
        foregroundActivityRef = activity?.let(::WeakReference)
    }

    private fun resolveLaunchContext(): Context {
        val act = foregroundActivityRef?.get()
        return if (act != null && !act.isFinishing && !act.isDestroyed) {
            act
        } else {
            getApplication<Application>()
        }
    }

    fun triggerOneTapAppUpdate(
        preferredUrl: String? = null,
        checkFirstIfNeeded: Boolean = false
    ) {
        if (apkInstallStateFlow.value is ApkInstallUiState.Downloading) return
        val cachedReady = when (val cur = apkInstallStateFlow.value) {
            is ApkInstallUiState.NeedsInstallPermission -> cur.readyApk
            is ApkInstallUiState.Installing -> cur.readyApk
            else -> null
        }
        if (!checkFirstIfNeeded &&
            cachedReady != null &&
            cachedReady.apkFile.exists() &&
            cachedReady.apkFile.length() > 1_000_000L
        ) {
            val latestAvailableCode = (appUpdateCheckStateFlow.value as? UpdateCheckState.UpdateAvailable)?.latestVersionCode
            if (latestAvailableCode == null || cachedReady.versionCode >= latestAvailableCode) {
                launchReadyApkInstall(cachedReady)
                return
            }
        }

        viewModelScope.launch {
            var targetUrl = preferredUrl
            if (checkFirstIfNeeded && targetUrl == null) {
                appUpdateCheckStateFlow.value = UpdateCheckState.Checking
                val checked = AppUpdateChecker.checkLatestRelease(
                    currentVersionName = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE
                )
                appUpdateCheckStateFlow.value = checked
                when (checked) {
                    is UpdateCheckState.UpdateAvailable -> {
                        if (cachedReady != null &&
                            cachedReady.apkFile.exists() &&
                            cachedReady.apkFile.length() > 1_000_000L &&
                            checked.latestVersionCode != null &&
                            cachedReady.versionCode >= checked.latestVersionCode
                        ) {
                            launchReadyApkInstall(cachedReady)
                            return@launch
                        }
                        targetUrl = checked.apkDownloadUrl
                    }
                    else -> {
                        if (apkInstallStateFlow.value is ApkInstallUiState.Failed) {
                            apkInstallStateFlow.value = ApkInstallUiState.Idle
                        }
                        return@launch
                    }
                }
            } else if (targetUrl == null) {
                targetUrl = (appUpdateCheckStateFlow.value as? UpdateCheckState.UpdateAvailable)?.apkDownloadUrl
                    ?: (appUpdateCheckStateFlow.value as? UpdateCheckState.UpToDate)?.apkDownloadUrl
            }

            val downloadStartedAt = System.currentTimeMillis()
            apkInstallStateFlow.value = ApkInstallUiState.Downloading(0L, -1L)
            val appCtx = getApplication<Application>()
            when (
                val result = AppUpdateChecker.downloadAndVerifyApk(
                    context = appCtx,
                    preferredUrl = targetUrl,
                    onProgress = { downloaded, total ->
                        if (apkInstallStateFlow.value is ApkInstallUiState.Downloading) {
                            val elapsedMs = (System.currentTimeMillis() - downloadStartedAt).coerceAtLeast(1L)
                            val (speedBps, etaSec) = com.example.data.update.computeDownloadSpeedAndEta(
                                downloadedBytes = downloaded,
                                totalBytes = total,
                                elapsedMillis = elapsedMs
                            )
                            apkInstallStateFlow.value = ApkInstallUiState.Downloading(
                                downloadedBytes = downloaded,
                                totalBytes = total,
                                speedBytesPerSec = speedBps,
                                estimatedSecondsRemaining = etaSec
                            )
                        }
                    }
                )
            ) {
                is ApkDownloadResult.Failed -> {
                    apkInstallStateFlow.value = ApkInstallUiState.Failed(result.messageAr, readyApk = null)
                }
                is ApkDownloadResult.ReadyToInstall -> {
                    launchReadyApkInstall(result)
                }
            }
        }
    }

    fun launchReadyApkInstall(readyApk: ApkDownloadResult.ReadyToInstall) {
        val appCtx = getApplication<Application>()
        if (!readyApk.isSignatureCompatible) {
            installSessionWatchdogJob?.cancel()
            viewModelScope.launch {
                val savedName = AppUpdateInstaller.exportApkToDownloads(
                    context = appCtx,
                    apkFile = readyApk.apkFile,
                    displayFileName = "car-launcher-v${readyApk.versionName}-b${readyApk.versionCode}.apk"
                )
                val sigDetails = buildString {
                    append("تعارض في التوقيع الرقمي")
                    if (!readyApk.installedSigPrefix.isNullOrBlank() && !readyApk.archiveSigPrefix.isNullOrBlank()) {
                        append(" (المثبّت: ${readyApk.installedSigPrefix} ≠ التحديث: ${readyApk.archiveSigPrefix})")
                    }
                    append(". ")
                    if (savedName != null) {
                        append("تم حفظ ملف التحديث ($savedName) في مجلد التنزيلات (Downloads) — احذف النسخة الحالية مرة واحدة ثم ثبّته من التنزيلات، وبعدها تتثبت التحديثات القادمة تلقائياً بدون حذف.")
                    } else {
                        append("احذف النسخة الحالية مرة واحدة فقط ثم ثبّت النسخة الجديدة، وبعدها تتثبت التحديثات القادمة تلقائياً بدون حذف.")
                    }
                }
                apkInstallStateFlow.value = ApkInstallUiState.Failed(
                    messageAr = sigDetails,
                    readyApk = readyApk,
                    isSignatureConflict = true
                )
            }
            return
        }
        if (!AppUpdateInstaller.canRequestPackageInstalls(appCtx)) {
            apkInstallStateFlow.value = ApkInstallUiState.NeedsInstallPermission(readyApk)
            AppUpdateInstaller.openUnknownSourcesSettings(resolveLaunchContext())
            return
        }
        apkInstallStateFlow.value = ApkInstallUiState.Installing(readyApk)
        installSessionWatchdogJob?.cancel()
        viewModelScope.launch {
            val sessionResult = AppUpdateInstaller.installViaPackageInstallerSession(
                context = appCtx,
                apkFile = readyApk.apkFile,
                statusAction = apkStatusAction
            )
            if (sessionResult.isSuccess) {
                installSessionWatchdogJob?.cancel()
                installSessionWatchdogJob = viewModelScope.launch {
                    delay(3_000L)
                    val cur = apkInstallStateFlow.value
                    if (cur is ApkInstallUiState.Installing && cur.readyApk.apkFile == readyApk.apkFile) {
                        val fallback = AppUpdateInstaller.installViaFileProviderIntent(
                            context = appCtx,
                            apkFile = readyApk.apkFile,
                            launchContext = resolveLaunchContext()
                        )
                        if (fallback.isFailure) {
                            apkInstallStateFlow.value = ApkInstallUiState.Failed(
                                messageAr = "تعذر فتح نافذة تثبيت التطبيق على الشاشة.",
                                readyApk = readyApk
                            )
                        }
                    }
                }
            } else {
                installSessionWatchdogJob?.cancel()
                val intentFallback = AppUpdateInstaller.installViaFileProviderIntent(
                    context = appCtx,
                    apkFile = readyApk.apkFile,
                    launchContext = resolveLaunchContext()
                )
                if (intentFallback.isFailure) {
                    apkInstallStateFlow.value = ApkInstallUiState.Failed(
                        messageAr = "تعذر تشغيل مثبّت التطبيق على الشاشة: ${intentFallback.exceptionOrNull()?.localizedMessage ?: "خطأ غير معروف"}",
                        readyApk = readyApk
                    )
                }
            }
        }
    }

    fun installPendingApkViaSystemChooser(readyApk: ApkDownloadResult.ReadyToInstall) {
        installSessionWatchdogJob?.cancel()
        val appCtx = getApplication<Application>()
        apkInstallStateFlow.value = ApkInstallUiState.Installing(readyApk)
        val res = AppUpdateInstaller.installViaFileProviderIntent(
            context = appCtx,
            apkFile = readyApk.apkFile,
            launchContext = resolveLaunchContext()
        )
        if (res.isFailure) {
            apkInstallStateFlow.value = ApkInstallUiState.Failed(
                messageAr = "تعذر فتح المثبّت البديل: ${res.exceptionOrNull()?.localizedMessage ?: "خطأ"}",
                readyApk = readyApk
            )
        }
    }

    fun resumePendingInstallIfPermitted() {
        val appCtx = getApplication<Application>()
        val pending = apkInstallStateFlow.value as? ApkInstallUiState.NeedsInstallPermission ?: return
        if (AppUpdateInstaller.canRequestPackageInstalls(appCtx)) {
            launchReadyApkInstall(pending.readyApk)
        }
    }

    fun onPackageInstallerStatusBroadcast(intent: Intent) {
        ApkInstallStatusBus.clearReplayCache()
        val currentState = apkInstallStateFlow.value
        val currentApk = when (currentState) {
            is ApkInstallUiState.Installing -> currentState.readyApk
            is ApkInstallUiState.NeedsInstallPermission -> currentState.readyApk
            is ApkInstallUiState.Failed -> currentState.readyApk
            else -> null
        }
        if (currentApk == null && currentState !is ApkInstallUiState.Installing) {
            return
        }
        installSessionWatchdogJob?.cancel()
        val appCtx = getApplication<Application>()
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_INTENT,
                    Intent::class.java
                )
                val safeConfirmIntent = confirmIntent?.takeIf {
                    AppUpdateInstaller.isSafePackageInstallerPromptIntent(appCtx, it)
                }?.let { verified ->
                    Intent(verified).apply {
                        removeFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    }
                }
                if (safeConfirmIntent != null) {
                    val fgActivity = foregroundActivityRef?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
                    val launched = if (fgActivity != null) {
                        runCatching { fgActivity.startActivity(Intent(safeConfirmIntent)) }
                    } else {
                        Result.failure(IllegalStateException("no_foreground_activity"))
                    }
                    val finalLaunched = if (launched.isSuccess) {
                        launched
                    } else {
                        val newTaskIntent = Intent(safeConfirmIntent).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { appCtx.startActivity(newTaskIntent) }
                    }
                    if (finalLaunched.isFailure && currentApk != null) {
                        val fallback = AppUpdateInstaller.installViaFileProviderIntent(
                            context = appCtx,
                            apkFile = currentApk.apkFile,
                            launchContext = resolveLaunchContext()
                        )
                        if (fallback.isFailure) {
                            apkInstallStateFlow.value = ApkInstallUiState.Failed(
                                messageAr = "تعذر فتح نافذة تأكيد التثبيت على الشاشة.",
                                readyApk = currentApk
                            )
                        }
                    }
                } else if (currentApk != null) {
                    val fallback = AppUpdateInstaller.installViaFileProviderIntent(
                        context = appCtx,
                        apkFile = currentApk.apkFile,
                        launchContext = resolveLaunchContext()
                    )
                    if (fallback.isFailure) {
                        apkInstallStateFlow.value = ApkInstallUiState.Failed(
                            messageAr = "تعذر التحقق من نافذة التثبيت التلقائي على الشاشة.",
                            readyApk = currentApk
                        )
                    }
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                apkInstallStateFlow.value = ApkInstallUiState.Success
            }

            else -> {
                val isConflict = AppUpdateInstaller.isSignatureConflictStatus(status, statusMessage)
                if (isConflict && currentApk != null) {
                    viewModelScope.launch {
                        val savedName = AppUpdateInstaller.exportApkToDownloads(
                            context = appCtx,
                            apkFile = currentApk.apkFile,
                            displayFileName = "car-launcher-v${currentApk.versionName}-b${currentApk.versionCode}.apk"
                        )
                        val msg = if (savedName != null) {
                            "تعارض في التوقيع الرقمي: تم حفظ التحديث ($savedName) في مجلد التنزيلات (Downloads). احذف النسخة الحالية مرة واحدة ثم ثبّت الملف المحفوظ، وبعدها تتثبت التحديثات القادمة مباشرة بدون حذف."
                        } else {
                            AppUpdateInstaller.mapPackageInstallerStatusToMessageAr(status, statusMessage)
                        }
                        apkInstallStateFlow.value = ApkInstallUiState.Failed(
                            messageAr = msg,
                            readyApk = currentApk,
                            isSignatureConflict = true
                        )
                    }
                } else {
                    apkInstallStateFlow.value = ApkInstallUiState.Failed(
                        messageAr = AppUpdateInstaller.mapPackageInstallerStatusToMessageAr(status, statusMessage),
                        readyApk = currentApk,
                        isSignatureConflict = isConflict
                    )
                }
            }
        }
    }

    fun dismissHomeUpdateBanner() {
        val avail = appUpdateCheckStateFlow.value as? UpdateCheckState.UpdateAvailable
        if (avail != null) {
            dismissedUpdateBannerTagFlow.value = avail.releaseTag
        }
        val curInstall = apkInstallStateFlow.value
        if (curInstall is ApkInstallUiState.Failed || curInstall is ApkInstallUiState.Success) {
            apkInstallStateFlow.value = ApkInstallUiState.Idle
        }
    }

    private suspend fun getOrCaptureDeviceIdentity(): DeviceIdentitySnapshot {
        return deviceIdentityFlow.value ?: withContext(Dispatchers.IO) {
            DeviceLicenseManager.captureDeviceIdentity(getApplication()).also {
                deviceIdentityFlow.value = it
            }
        }
    }

    private suspend fun ensureKeystoreTagLoaded(identity: DeviceIdentitySnapshot): ByteArray? {
        val current = keystoreTagFlow.value
        if (current.first) return current.second
        val tag = DeviceLicenseManager.computeKeystoreBindingTag(
            deviceId = identity.deviceId,
            certDigestHex = identity.certDigestHex
        )
        keystoreTagFlow.value = true to tag
        return tag
    }

    private fun startLicenseLockoutTicker(untilMillis: Long) {
        licenseLockoutJob?.cancel()
        licenseLockoutJob = viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                licenseTickFlow.value = now
                if (now >= untilMillis) break
                delay(1_000L)
            }
        }
    }

    fun activateDeviceWithCode(rawCode: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val identity = getOrCaptureDeviceIdentity()
            val settings = prefsRepo.settingsFlow.first()
            val now = System.currentTimeMillis()
            if (settings.activationLockoutUntilMillis > now) {
                licenseTickFlow.value = now
                startLicenseLockoutTicker(settings.activationLockoutUntilMillis)
                return@launch
            }
            val secret = DeviceLicenseManager.readConfiguredActivationSecret()
            if (!DeviceLicenseManager.isConfiguredSecretValue(secret)) {
                licenseFeedbackErrorFlow.value = "لم يتم تفعيل مفتاح كود التفعيل في إعدادات البناء."
                return@launch
            }
            val valid = DeviceLicenseManager.verifyActivationCode(
                secret = secret,
                deviceId = identity.deviceId,
                candidateCode = rawCode
            )
            if (valid) {
                val tag = ensureKeystoreTagLoaded(identity)
                val proof = DeviceLicenseManager.computeBindingProof(
                    deviceId = identity.deviceId,
                    certDigestHex = identity.certDigestHex,
                    secret = secret,
                    keystoreMacBytes = tag
                )
                prefsRepo.saveDeviceActivationBinding(
                    deviceId = identity.deviceId,
                    proofDigest = proof,
                    certDigest = identity.certDigestHex
                )
                licenseFeedbackErrorFlow.value = ""
            } else {
                val nextAttempts = settings.failedActivationAttempts + 1
                val lockoutDuration = DeviceLicenseManager.computeLockoutDurationMillis(nextAttempts)
                val lockoutUntil = if (lockoutDuration > 0L) now + lockoutDuration else 0L
                prefsRepo.recordFailedActivationAttempt(nextAttempts, lockoutUntil)
                licenseTickFlow.value = now
                licenseFeedbackErrorFlow.value = if (lockoutDuration > 0L) {
                    "كود التفعيل غير صحيح — تم تقييد المحاولات مؤقتاً."
                } else {
                    "كود التفعيل غير صحيح لهذا الجهاز."
                }
                if (lockoutUntil > now) {
                    startLicenseLockoutTicker(lockoutUntil)
                }
            }
        }
    }

    fun claimLocalDeviceBinding() {
        viewModelScope.launch(Dispatchers.IO) {
            val identity = getOrCaptureDeviceIdentity()
            val secret = DeviceLicenseManager.readConfiguredActivationSecret()
            val tag = ensureKeystoreTagLoaded(identity)
            val proof = DeviceLicenseManager.computeBindingProof(
                deviceId = identity.deviceId,
                certDigestHex = identity.certDigestHex,
                secret = secret,
                keystoreMacBytes = tag
            )
            prefsRepo.saveDeviceActivationBinding(
                deviceId = identity.deviceId,
                proofDigest = proof,
                certDigest = identity.certDigestHex
            )
            licenseFeedbackErrorFlow.value = ""
        }
    }

    fun resetLocalDeviceBinding() {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.clearDeviceActivationBinding()
            licenseFeedbackErrorFlow.value = ""
        }
    }

    fun saveVehicleVinProfile(
        vin: String,
        make: String,
        model: String,
        year: String,
        engine: String,
        verifiedByObd: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.saveVehicleVinProfile(
                vin = vin,
                make = make,
                model = model,
                year = year,
                engine = engine,
                verifiedByObd = verifiedByObd,
                todayKey = com.example.data.advisor.VehicleVinDecoder.todayDayKey()
            )
        }
    }

    fun markVinInitialPromptDismissed() {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.markVinInitialPromptDismissed(
                todayKey = com.example.data.advisor.VehicleVinDecoder.todayDayKey()
            )
        }
    }

    fun markVinDailyReminderShown() {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.markVinDailyReminderShown(
                todayKey = com.example.data.advisor.VehicleVinDecoder.todayDayKey()
            )
        }
    }

    fun saveSmartAdvisorCachedReportJson(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.saveSmartAdvisorCachedReportJson(rawJson)
        }
    }

    // =========================================================================
    // Personal Road Hazard Points (100% Offline)
    // =========================================================================

    private fun observeRoadHazards() {
        viewModelScope.launch(Dispatchers.Default) {
            val hazardSettingsFlow = prefsRepo.settingsFlow
                .map { s -> s.roadHazardAlertsEnabled to s.roadHazardVoiceEnabled }
                .distinctUntilChanged()

            combine(
                telemetryManager.state,
                roadHazardRepo.hazards,
                hazardSettingsFlow
            ) { telemetry, hazards, (alertsEnabled, voiceEnabled) ->
                Triple(telemetry, hazards, alertsEnabled to voiceEnabled)
            }.collect { (telemetry, hazards, flags) ->
                val (alertsEnabled, voiceEnabled) = flags
                val lat = telemetry.latitude
                val lon = telemetry.longitude
                val heading = telemetry.compassBearingDeg.takeIf {
                    telemetry.hasGpsLock || telemetry.hasLiveCompassSensor
                }

                if (lat != null && lon != null) {
                    roadHazardEngine.recordBreadCrumb(
                        latitude = lat,
                        longitude = lon,
                        headingDeg = heading,
                        speedKmh = telemetry.speedKmh
                    )
                }

                if (!alertsEnabled || lat == null || lon == null || hazards.isEmpty()) {
                    if (activeRoadHazardAlertFlow.value != null) {
                        activeRoadHazardAlertFlow.value = null
                    }
                    return@collect
                }

                val active = roadHazardEngine.evaluateApproaching(
                    hazards = hazards,
                    currentLat = lat,
                    currentLon = lon,
                    currentHeadingDeg = heading,
                    currentSpeedKmh = telemetry.speedKmh
                )
                activeRoadHazardAlertFlow.value = active

                if (active != null && active.shouldPlayAudioNow) {
                    roadHazardAnnouncer.announceHazard(
                        alert = active,
                        voiceEnabled = voiceEnabled
                    )
                    viewModelScope.launch(Dispatchers.IO) {
                        roadHazardRepo.recordPass(active.hazard.id)
                    }
                }
            }
        }
    }

    private fun observeRoadShockDetector() {
        viewModelScope.launch(Dispatchers.Default) {
            prefsRepo.settingsFlow
                .map { it.roadHazardShockDetectionEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled && roadShockDetector.hasHardwareSensor) {
                        roadShockDetector.start()
                    } else {
                        roadShockDetector.stop()
                    }
                }
        }
    }

    private fun onRoadShockImpulseDetected(peakGForce: Float) {
        if (pendingQuickHazardCaptureFlow.value != null) return
        val telemetry = telemetryManager.state.value
        val lat = telemetry.latitude ?: return
        val lon = telemetry.longitude ?: return
        val heading = telemetry.compassBearingDeg.takeIf {
            telemetry.hasGpsLock || telemetry.hasLiveCompassSensor
        }
        viewModelScope.launch(Dispatchers.Default) {
            val settings = prefsRepo.settingsFlow.first()
            if (!settings.roadHazardShockDetectionEnabled) return@launch
            val resolved = roadHazardEngine.resolveBackOffsetPoint(
                currentLat = lat,
                currentLon = lon,
                currentHeadingDeg = heading,
                currentSpeedKmh = telemetry.speedKmh,
                backOffsetEnabled = settings.roadHazardBackOffsetEnabled
            )
            val promptId = System.currentTimeMillis()
            roadShockPromptFlow.value = RoadShockPromptState(
                promptId = promptId,
                peakGForce = peakGForce,
                latitude = resolved.latitude,
                longitude = resolved.longitude,
                headingDeg = resolved.headingDeg,
                speedKmh = telemetry.speedKmh,
                appliedBackOffsetMeters = resolved.appliedOffsetMeters
            )
            shockPromptTimeoutJob?.cancel()
            shockPromptTimeoutJob = viewModelScope.launch {
                delay(6_500L)
                if (roadShockPromptFlow.value?.promptId == promptId) {
                    roadShockPromptFlow.value = null
                }
            }
        }
    }

    private fun showRoadHazardStatusToast(messageAr: String) {
        roadHazardStatusMessageFlow.value = messageAr
        hazardStatusClearJob?.cancel()
        hazardStatusClearJob = viewModelScope.launch {
            delay(3_400L)
            if (roadHazardStatusMessageFlow.value == messageAr) {
                roadHazardStatusMessageFlow.value = null
            }
        }
    }

    fun consumeRoadHazardStatusMessage() {
        roadHazardStatusMessageFlow.value = null
    }

    fun triggerQuickHazardCapture() {
        val telemetry = telemetryManager.state.value
        val lat = telemetry.latitude
        val lon = telemetry.longitude
        if (lat == null || lon == null || !RoadHazardRepository.isValidCoordinate(lat, lon)) {
            showRoadHazardStatusToast("بانتظار إشارة GPS لتحديد موقع نقطة التحذير بدقة")
            return
        }
        val heading = telemetry.compassBearingDeg.takeIf {
            telemetry.hasGpsLock || telemetry.hasLiveCompassSensor
        }
        viewModelScope.launch(Dispatchers.Default) {
            val settings = prefsRepo.settingsFlow.first()
            val resolved = roadHazardEngine.resolveBackOffsetPoint(
                currentLat = lat,
                currentLon = lon,
                currentHeadingDeg = heading,
                currentSpeedKmh = telemetry.speedKmh,
                backOffsetEnabled = settings.roadHazardBackOffsetEnabled
            )
            lastQuickCaptureRawCoords = lat to lon
            val captureId = System.currentTimeMillis()
            val defaultBothDir = telemetry.speedKmh < 75
            pendingQuickHazardCaptureFlow.value = PendingQuickHazardCapture(
                captureId = captureId,
                latitude = resolved.latitude,
                longitude = resolved.longitude,
                headingDeg = resolved.headingDeg,
                speedKmh = telemetry.speedKmh,
                defaultBothDirections = defaultBothDir,
                appliedBackOffsetMeters = resolved.appliedOffsetMeters,
                capturedAtMillis = captureId
            )
            scheduleQuickHazardAutoSave(captureId = captureId, delayMillis = 5_000L)
        }
    }

    fun extendQuickHazardCaptureForRadarLimit() {
        val pending = pendingQuickHazardCaptureFlow.value ?: return
        scheduleQuickHazardAutoSave(
            captureId = pending.captureId,
            delayMillis = 6_000L,
            fallbackType = RoadHazardType.RADAR,
            fallbackRadarLimit = (telemetryManager.state.value.gpsRoadSpeedLimitKmh ?: 80)
        )
    }

    private fun scheduleQuickHazardAutoSave(
        captureId: Long,
        delayMillis: Long,
        fallbackType: RoadHazardType = RoadHazardType.GENERAL_WARNING,
        fallbackRadarLimit: Int? = null
    ) {
        quickHazardAutoSaveJob?.cancel()
        quickHazardAutoSaveJob = viewModelScope.launch {
            delay(delayMillis)
            if (pendingQuickHazardCaptureFlow.value?.captureId == captureId) {
                commitQuickHazardCapture(
                    type = fallbackType,
                    radarSpeedLimitKmh = fallbackRadarLimit
                )
            }
        }
    }

    fun commitQuickHazardCapture(
        type: RoadHazardType,
        radarSpeedLimitKmh: Int? = null,
        bothDirectionsOverride: Boolean? = null
    ) {
        val pending = pendingQuickHazardCaptureFlow.value ?: return
        quickHazardAutoSaveJob?.cancel()
        pendingQuickHazardCaptureFlow.value = null
        val rawCoords = lastQuickCaptureRawCoords
        lastQuickCaptureRawCoords = null

        val useBackOffset = type == RoadHazardType.SPEED_BUMP ||
            type == RoadHazardType.POTHOLE ||
            type == RoadHazardType.GENERAL_WARNING
        val saveLat = if (useBackOffset || rawCoords == null) pending.latitude else rawCoords.first
        val saveLon = if (useBackOffset || rawCoords == null) pending.longitude else rawCoords.second
        val bothDirections = bothDirectionsOverride ?: when (type) {
            RoadHazardType.RADAR -> false
            else -> pending.defaultBothDirections
        }

        viewModelScope.launch(Dispatchers.IO) {
            val saved = roadHazardRepo.addHazard(
                type = type,
                latitude = saveLat,
                longitude = saveLon,
                headingDeg = pending.headingDeg,
                bothDirections = bothDirections,
                titleAr = type.labelAr,
                radarSpeedLimitKmh = radarSpeedLimitKmh
            )
            if (saved != null) {
                // Immediately put newly saved point into cooldown so it doesn't alert right after saving
                roadHazardEngine.dismissAndCooldown(saved.id)
                val offsetSuffix = if (useBackOffset && pending.appliedBackOffsetMeters >= 15) {
                    " (تعويض -${pending.appliedBackOffsetMeters} م)"
                } else {
                    ""
                }
                showRoadHazardStatusToast("تم حفظ «${saved.displayTitleAr}»$offsetSuffix")
            }
        }
    }

    fun cancelQuickHazardCapture() {
        quickHazardAutoSaveJob?.cancel()
        pendingQuickHazardCaptureFlow.value = null
        lastQuickCaptureRawCoords = null
    }

    fun confirmShockPromptSave(type: RoadHazardType = RoadHazardType.SPEED_BUMP) {
        val prompt = roadShockPromptFlow.value ?: return
        shockPromptTimeoutJob?.cancel()
        roadShockPromptFlow.value = null
        viewModelScope.launch(Dispatchers.IO) {
            val saved = roadHazardRepo.addHazard(
                type = type,
                latitude = prompt.latitude,
                longitude = prompt.longitude,
                headingDeg = prompt.headingDeg,
                bothDirections = prompt.speedKmh < 75,
                titleAr = type.labelAr
            )
            if (saved != null) {
                roadHazardEngine.dismissAndCooldown(saved.id)
                showRoadHazardStatusToast("تم حفظ «${saved.displayTitleAr}» تلقائياً من حساس الاهتزاز")
            }
        }
    }

    fun dismissShockPrompt() {
        shockPromptTimeoutJob?.cancel()
        roadShockPromptFlow.value = null
    }

    fun dismissActiveHazardAlert() {
        val active = activeRoadHazardAlertFlow.value ?: return
        roadHazardEngine.dismissAndCooldown(active.hazard.id)
        activeRoadHazardAlertFlow.value = null
    }

    fun deleteRoadHazard(hazardId: String) {
        if (activeRoadHazardAlertFlow.value?.hazard?.id == hazardId) {
            activeRoadHazardAlertFlow.value = null
        }
        roadHazardEngine.clearHazardState(hazardId)
        viewModelScope.launch(Dispatchers.IO) {
            roadHazardRepo.deleteHazard(hazardId)
            showRoadHazardStatusToast("تم حذف نقطة التحذير")
        }
    }

    fun updateRoadHazard(
        existing: RoadHazardEntity,
        newType: RoadHazardType,
        newTitleAr: String,
        bothDirections: Boolean,
        radarSpeedLimitKmh: Int?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            roadHazardRepo.updateHazard(
                existing = existing,
                newType = newType,
                newTitleAr = newTitleAr,
                bothDirections = bothDirections,
                radarSpeedLimitKmh = radarSpeedLimitKmh
            )
            showRoadHazardStatusToast("تم تحديث نقطة التحذير")
        }
    }

    suspend fun exportRoadHazardsToShareFile(context: Context): File? = withContext(Dispatchers.IO) {
        val list = roadHazardUiState.value.hazards
        if (list.isEmpty()) {
            showRoadHazardStatusToast("لا توجد نقاط تحذير محفوظة للتصدير")
            return@withContext null
        }
        val json = RoadHazardShareCodec.exportPackJson(list)
        val dir = File(context.cacheDir, "hazards").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val outFile = File(dir, "road_hazards_$stamp.json")
        runCatching {
            outFile.writeText(json, Charsets.UTF_8)
            outFile
        }.getOrNull()
    }

    fun importRoadHazardsFromJson(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val parsedResult = RoadHazardShareCodec.parseImportPackJson(rawJson)
            val parsed = parsedResult.getOrElse { err ->
                showRoadHazardStatusToast(err.message ?: "ملف النقاط غير صالح أو فارغ")
                return@launch
            }
            if (parsed.isEmpty()) {
                showRoadHazardStatusToast("ملف النقاط غير صالح أو فارغ")
                return@launch
            }
            val addedCount = roadHazardRepo.mergeImportedHazards(parsed)
            val msg = if (addedCount > 0) {
                "تم استيراد $addedCount نقطة تحذير جديدة بنجاح"
            } else {
                "جميع النقاط في الملف محفوظة مسبقاً"
            }
            showRoadHazardStatusToast(msg)
        }
    }

    fun setRoadHazardAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setRoadHazardAlertsEnabled(enabled) }
    }

    fun setRoadHazardVoiceEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setRoadHazardVoiceEnabled(enabled) }
    }

    fun setRoadHazardBackOffsetEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setRoadHazardBackOffsetEnabled(enabled) }
    }

    fun setRoadHazardShockDetectionEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setRoadHazardShockDetectionEnabled(enabled) }
    }

    fun setOnboardingTourCompleted(completed: Boolean) {
        viewModelScope.launch { prefsRepo.setOnboardingTourCompleted(completed) }
    }

    fun setInteractiveHelpModeEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setInteractiveHelpModeEnabled(enabled) }
    }

    override fun onCleared() {
        super.onCleared()
        alertToneJob?.cancel()
        continuousTireAlarmJob?.cancel()
        overspeedLingerJob?.cancel()
        engineAlertJob?.cancel()
        gearboxAlertJob?.cancel()
        maintenanceBannerJob?.cancel()
        installSessionWatchdogJob?.cancel()
        licenseLockoutJob?.cancel()
        quickHazardAutoSaveJob?.cancel()
        shockPromptTimeoutJob?.cancel()
        hazardStatusClearJob?.cancel()
        vehiclePackJob?.cancel()
        roadShockDetector.stop()
        roadHazardAnnouncer.release()
        obd2Manager.release()
        audioEngine.release()
        telemetryManager.release()
        connectivityMonitor.release()
        synchronized(toneLock) {
            runCatching { toneGenerator?.release() }
            toneGenerator = null
        }
    }
}
