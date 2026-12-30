package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.R
import com.example.data.advisor.AdvisorLiveTelemetryContext
import com.example.data.advisor.VehicleVinDecoder
import com.example.data.preferences.ScreenDimensionMode
import com.example.data.preferences.resolveHudGlassColor
import com.example.data.security.CloudActivationCode
import com.example.data.security.CloudDeviceLicense
import com.example.data.security.CloudGateMode
import com.example.data.security.CloudGateUiState
import com.example.data.security.CloudLicenseRepository
import com.example.data.security.CloudUiState
import com.example.data.security.authStateFlow
import com.example.data.security.createCredentialManagerOrNull
import com.example.data.security.signOutGoogle
import com.example.data.support.CloudOwnerAlertRouting
import com.example.data.support.OwnerAiSecretaryEngine
import com.example.data.support.OwnerNotificationChannels
import com.example.data.support.OwnerSecretaryUiState
import com.example.data.support.OwnerSystemNotifier
import com.example.data.support.SupportRequestRecord
import com.example.data.support.SupportRequestRepository
import com.example.data.weather.WeatherUiState
import com.example.ui.components.BottomCarbonDock
import com.example.ui.components.BottomDockRenderState
import com.example.ui.components.CloudAuthSignInGate
import com.example.ui.components.CloudLicenseGateOverlay
import com.example.ui.components.CockpitLayoutEditorDialog
import com.example.ui.components.DailyVinReminderBanner
import com.example.ui.components.DeviceActivationGateOverlay
import com.example.ui.components.FloatingMiniMapOverlay
import com.example.ui.components.ContextualTabHelpBanner
import com.example.ui.components.HomeCockpitStage
import com.example.ui.components.InteractiveAppGuideCatalog
import com.example.ui.components.InteractiveGuidedTourOverlay
import com.example.ui.components.InteractiveHelpControlDialog
import com.example.ui.components.MediaScreen
import com.example.ui.components.NavigationScreen
import com.example.ui.components.Obd2DevicePickerDialog
import com.example.ui.components.OnboardingWelcomePromptDialog
import com.example.ui.components.OwnerAiSecretaryDialog
import com.example.ui.components.OwnerHomeAlertBanner
import com.example.ui.components.RoadHazardApproachingBanner
import com.example.ui.components.RoadHazardManagerDialog
import com.example.ui.components.RoadHazardQuickSaveOverlay
import com.example.ui.components.RoadHazardStatusToastBanner
import com.example.ui.components.RoadShockAutoPromptBanner
import com.example.ui.components.ScenicBackgroundCanvas
import com.example.ui.components.ScreenDimensionsDialog
import com.example.ui.components.ScreenMetricsInfo
import com.example.ui.components.SmartVehicleAdvisorDialog
import com.example.ui.components.TopStatusBar
import com.example.ui.components.VehicleSelectorDialog
import com.example.ui.components.VinEntryOptionalDialog
import com.example.ui.components.WeatherAtmosphereOverlay
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.CustomizationSection
import com.example.ui.screens.DeviceAppsScreen
import com.example.ui.screens.MaintenanceDashboardScreen
import com.example.ui.screens.PhoneDialerScreen
import com.example.ui.screens.SettingsMainTab
import com.example.ui.screens.VehicleTelemetryScreen
import com.example.ui.theme.HavalCockpitTheme
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.ObsidianBlack
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.math.roundToInt

private sealed interface CloudAuthRuntimeState {
    data object Initializing : CloudAuthRuntimeState
    data class Ready(
        val auth: FirebaseAuth,
        val firestore: FirebaseFirestore,
        val user: FirebaseUser?
    ) : CloudAuthRuntimeState
    data class FirebaseUnconfigured(val reasonAr: String) : CloudAuthRuntimeState
}

@Composable
fun HavalCockpitApp(viewModel: CockpitViewModel) {
    val themeSettings by viewModel.themeSettingsFlow.collectAsStateWithLifecycle()
    val appUpdateBundle by viewModel.appUpdateStateFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appCoroutineScope = rememberCoroutineScope()
    var currentDestination by rememberSaveable { mutableStateOf(CockpitDestination.COCKPIT) }
    var customizationSection by rememberSaveable { mutableStateOf(CustomizationSection.ALL) }
    var showScreenDimensionsDialog by remember { mutableStateOf(false) }
    var showMiniMapOverlay by remember { mutableStateOf(false) }
    var isEditLayoutMode by remember { mutableStateOf(false) }
    var showLayoutEditorDialog by remember { mutableStateOf(false) }
    var showObdDeviceDialog by remember { mutableStateOf(false) }
    var showVehicleSelectorDialog by remember { mutableStateOf(false) }
    var autoStartVin360Pipeline by remember { mutableStateOf(false) }
    var showNavAppPickerDialog by remember { mutableStateOf(false) }
    var showVinEntryDialog by remember { mutableStateOf(false) }
    var isVinFirstTimeModal by remember { mutableStateOf(false) }
    var showDailyVinReminderBanner by remember { mutableStateOf(false) }
    var showSmartAdvisorDialog by remember { mutableStateOf(false) }
    var showRoadHazardManagerDialog by remember { mutableStateOf(false) }
    var vinPromptEvaluatedThisLaunch by rememberSaveable { mutableStateOf(false) }
    var onboardingPromptEvaluatedThisLaunch by rememberSaveable { mutableStateOf(false) }
    var showOnboardingWelcomeDialog by remember { mutableStateOf(false) }
    var activeTourStepIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var showHelpControlDialog by remember { mutableStateOf(false) }
    var activeSettingsMainTab by rememberSaveable { mutableStateOf(SettingsMainTab.VEHICLE_SMART) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val hostActivity = context as? Activity

    DisposableEffect(lifecycleOwner, hostActivity) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.setForegroundActivity(hostActivity)
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.setForegroundActivity(hostActivity)
                    viewModel.resumePendingInstallIfPermitted()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.setForegroundActivity(null)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.setForegroundActivity(null)
        }
    }

    val bluetoothPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN
            )
        }
    }

    val hasBluetoothPermissions = remember(context) {
        {
            bluetoothPermissions.all { perm ->
                ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val btGranted = bluetoothPermissions.all { perm -> result[perm] == true }
        viewModel.onBluetoothPermissionResult(btGranted)
        showObdDeviceDialog = true
        if (btGranted) {
            viewModel.scanObdDevices()
        }
    }

    val importRoadHazardsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        appCoroutineScope.launch(Dispatchers.IO) {
            val rawText = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val maxBytes = 512 * 1024
                    val buf = ByteArray(maxBytes)
                    var total = 0
                    while (total < maxBytes) {
                        val read = stream.read(buf, total, maxBytes - total)
                        if (read <= 0) break
                        total += read
                    }
                    String(buf, 0, total, Charsets.UTF_8)
                }
            }.getOrNull()
            if (rawText != null) {
                viewModel.importRoadHazardsFromJson(rawText)
            } else {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "تعذر قراءة ملف نقاط التحذير", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val exportAndShareRoadHazards: () -> Unit = remember(context, viewModel, appCoroutineScope) {
        {
            appCoroutineScope.launch {
                val file = viewModel.exportRoadHazardsToShareFile(context) ?: return@launch
                runCatching {
                    val shareUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_STREAM, shareUri)
                        putExtra(Intent.EXTRA_SUBJECT, "حزمة نقاط التحذير الشخصية على الطريق")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(sendIntent, "مشاركة حزمة نقاط التحذير")
                    if (context !is Activity) {
                        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                }.onFailure {
                    Toast.makeText(context, "تعذر فتح قائمة المشاركة", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val launchImportRoadHazards: () -> Unit = remember(importRoadHazardsLauncher) {
        {
            runCatching {
                importRoadHazardsLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        }
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1300L)
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            viewModel.onLocationPermissionResult(true)
        }
        if (hasBluetoothPermissions()) {
            viewModel.onBluetoothPermissionResult(true)
        }
    }

    val requestLocationPermissions = remember(permissionLauncher) {
        {
            val perms = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permissionLauncher.launch(perms)
        }
    }

    val openObdPickerWithPermission = remember(context, viewModel, bluetoothPermissionLauncher) {
        {
            if (hasBluetoothPermissions()) {
                viewModel.scanObdDevices()
                showObdDeviceDialog = true
            } else {
                bluetoothPermissionLauncher.launch(bluetoothPermissions)
            }
        }
    }

    fun openPreferredNavigationApp(queryOverride: String? = null, adjacentSplit: Boolean = false) {
        val currentState = viewModel.uiState.value
        val telemetryNow = currentState.telemetry
        com.example.data.apps.DeviceAppsLoader.launchPreferredNavigationApp(
            context = context,
            preferredPackage = currentState.settings.preferredNavigationAppPackage,
            latitude = telemetryNow.latitude,
            longitude = telemetryNow.longitude,
            queryOverride = queryOverride,
            adjacentSplit = adjacentSplit,
            onOpenBuiltinMap = {
                showMiniMapOverlay = false
                isEditLayoutMode = false
                customizationSection = CustomizationSection.ALL
                currentDestination = CockpitDestination.NAVIGATION
            }
        )
    }

    val onBackToHomeAction = remember {
        {
            isEditLayoutMode = false
            customizationSection = CustomizationSection.ALL
            currentDestination = CockpitDestination.COCKPIT
        }
    }
    val onOpenVehicleSelectorAction = remember { { showVehicleSelectorDialog = true } }
    val onOpenLayoutEditorAction = remember { { showLayoutEditorDialog = true } }
    val onToggleDirectEditModeAction = remember {
        {
            isEditLayoutMode = !isEditLayoutMode
            if (isEditLayoutMode) currentDestination = CockpitDestination.COCKPIT
        }
    }
    val onOpenScreenDimensionsAction = remember { { showScreenDimensionsDialog = true } }
    val onLaunchExternalNavigationAction = remember(context, viewModel) {
        { openPreferredNavigationApp(queryOverride = null, adjacentSplit = false) }
    }
    val onDockSelectAction: (CockpitDestination) -> Unit = remember {
        { dest ->
            showMiniMapOverlay = false
            isEditLayoutMode = false
            customizationSection = CustomizationSection.ALL
            currentDestination = dest
        }
    }

    BackHandler(
        enabled = activeTourStepIndex != null ||
            showHelpControlDialog ||
            showOnboardingWelcomeDialog ||
            showMiniMapOverlay ||
            isEditLayoutMode ||
            currentDestination != CockpitDestination.COCKPIT
    ) {
        when {
            activeTourStepIndex != null -> {
                activeTourStepIndex = null
                viewModel.setOnboardingTourCompleted(true)
            }
            showHelpControlDialog -> showHelpControlDialog = false
            showOnboardingWelcomeDialog -> {
                showOnboardingWelcomeDialog = false
                viewModel.setOnboardingTourCompleted(true)
            }
            showMiniMapOverlay -> showMiniMapOverlay = false
            isEditLayoutMode -> isEditLayoutMode = false
            else -> {
                customizationSection = CustomizationSection.ALL
                currentDestination = CockpitDestination.COCKPIT
            }
        }
    }

    val hwActivation by viewModel.hardwareActivationFlow.collectAsStateWithLifecycle()
    val cloudRuntimeState by produceState<CloudAuthRuntimeState>(
        initialValue = CloudAuthRuntimeState.Initializing,
        context
    ) {
        withFrameNanos { }
        withFrameNanos { }
        val initResult = withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                if (FirebaseApp.getApps(appCtx).isEmpty()) {
                    FirebaseApp.initializeApp(appCtx)
                }
                if (FirebaseApp.getApps(appCtx).isEmpty()) {
                    error("FirebaseApp not configured")
                }
                val databaseId = appCtx.getString(R.string.firestore_database_id)
                val fbAuth = Firebase.auth
                val fbDb = FirebaseFirestore.getInstance(databaseId)
                fbAuth to fbDb
            }
        }
        val pair = initResult.getOrNull()
        if (pair == null) {
            value = CloudAuthRuntimeState.FirebaseUnconfigured(
                reasonAr = "لم يتم تضمين ملف إعدادات Firebase داخل هذه الحزمة. أضف GOOGLE_SERVICES_JSON_BASE64 في إعدادات GitHub Secrets ثم أعد بناء التحديث لتفعيل تسجيل الدخول والمستشار الذكي."
            )
            return@produceState
        }
        val (auth, firestore) = pair
        value = CloudAuthRuntimeState.Ready(auth = auth, firestore = firestore, user = auth.currentUser)
        auth.authStateFlow().collect { user ->
            value = CloudAuthRuntimeState.Ready(auth = auth, firestore = firestore, user = user)
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        HavalCockpitTheme(
            accentTheme = themeSettings.accentTheme,
            customAccentColorArgb = themeSettings.customAccentColorArgb,
            topIconsColorArgb = themeSettings.topIconsColorArgb,
            middleIconsColorArgb = themeSettings.middleIconsColorArgb,
            uiStylePreset = themeSettings.uiStylePreset,
            fontFamilyPreset = themeSettings.fontFamilyPreset,
            fontScaleMultiplier = themeSettings.fontScaleMultiplier,
            boldTextEnabled = themeSettings.boldTextEnabled,
            fontColorPreset = themeSettings.fontColorPreset
        ) {
            val runtime = cloudRuntimeState
            val resolvedDeviceIdentity = hwActivation.deviceIdentity
            val isLocallyUnlocked = hwActivation.hasValidLocalCloudActivation
            if (runtime is CloudAuthRuntimeState.Initializing || !hwActivation.isLoaded || resolvedDeviceIdentity == null) {
                var showLoadingSpinner by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(350L)
                    showLoadingSpinner = true
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack),
                    contentAlignment = Alignment.Center
                ) {
                    if (showLoadingSpinner) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(34.dp),
                            strokeWidth = 3.dp,
                            color = LocalCockpitAccent.current.primary
                        )
                    }
                }
            } else if (runtime is CloudAuthRuntimeState.FirebaseUnconfigured && !isLocallyUnlocked) {
                CloudAuthSignInGate(
                    deviceId = resolvedDeviceIdentity.deviceId,
                    hasValidSignature = resolvedDeviceIdentity.hasValidSignature,
                    appUpdateState = appUpdateBundle.checkState,
                    apkInstallState = appUpdateBundle.installState,
                    onAuthSuccess = {},
                    onCheckAndInstallUpdate = {
                        viewModel.triggerOneTapAppUpdate(
                            preferredUrl = null,
                            checkFirstIfNeeded = true
                        )
                    },
                    unconfiguredMessageAr = runtime.reasonAr
                )
            } else {
            val readyRuntime = runtime as? CloudAuthRuntimeState.Ready
            val activeUser = readyRuntime?.user
            if (!isLocallyUnlocked && activeUser == null) {
                CloudAuthSignInGate(
                    deviceId = resolvedDeviceIdentity.deviceId,
                    hasValidSignature = resolvedDeviceIdentity.hasValidSignature,
                    appUpdateState = appUpdateBundle.checkState,
                    apkInstallState = appUpdateBundle.installState,
                    onAuthSuccess = {},
                    onCheckAndInstallUpdate = {
                        viewModel.triggerOneTapAppUpdate(
                            preferredUrl = null,
                            checkFirstIfNeeded = true
                        )
                    }
                )
            } else {
                val uid = activeUser?.uid
                key(uid ?: "local_bound") {
                    val credentialManagerLazy = remember(context) { lazy { createCredentialManagerOrNull(context) } }
                    val authScope = rememberCoroutineScope()
                    val cloudViewModel: CloudLicenseViewModel? = if (readyRuntime != null && activeUser != null && uid != null) {
                        viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    CloudLicenseViewModel(
                                        repository = CloudLicenseRepository(readyRuntime.firestore, readyRuntime.auth),
                                        prefsRepo = viewModel.preferencesRepository,
                                        deviceIdentity = resolvedDeviceIdentity,
                                        currentUserId = uid,
                                        currentUserEmail = activeUser.email.orEmpty(),
                                        currentUserDisplayName = activeUser.displayName,
                                        isEmailVerified = activeUser.isEmailVerified
                                    )
                                }
                            }
                        )
                    } else {
                        null
                    }
                    val cloudGateState = if (cloudViewModel != null) {
                        val collected by cloudViewModel.gateState.collectAsStateWithLifecycle()
                        collected
                    } else {
                        remember(hwActivation.activatedUid, hwActivation.activatedEmail) {
                            CloudGateUiState(
                                mode = CloudGateMode.UNLOCKED,
                                userId = hwActivation.activatedUid,
                                userEmail = hwActivation.activatedEmail,
                                isEmailVerified = true,
                                isOwnerAdmin = false
                            )
                        }
                    }
                    val adminGeneratedCodes = if (cloudViewModel != null) {
                        val collected by cloudViewModel.lastGeneratedCodes.collectAsStateWithLifecycle()
                        collected
                    } else {
                        emptyList()
                    }
                    val adminCodesState: CloudUiState<List<CloudActivationCode>> = if (cloudViewModel != null) {
                        val collected by cloudViewModel.adminCodesState.collectAsStateWithLifecycle()
                        collected
                    } else {
                        CloudUiState.Success(emptyList())
                    }
                    val adminLicensesState: CloudUiState<List<CloudDeviceLicense>> = if (cloudViewModel != null) {
                        val collected by cloudViewModel.adminLicensesState.collectAsStateWithLifecycle()
                        collected
                    } else {
                        CloudUiState.Success(emptyList())
                    }
                    val vehicleRequestRepo = remember(readyRuntime?.firestore, readyRuntime?.auth) {
                        readyRuntime?.let {
                            com.example.data.vehicle.VehicleRequestRepository(it.firestore, it.auth)
                        }
                    }
                    val myVehicleRequests by produceState(
                        initialValue = emptyList<com.example.data.vehicle.Vehicle360RequestRecord>(),
                        key1 = uid,
                        key2 = vehicleRequestRepo
                    ) {
                        if (uid != null && vehicleRequestRepo != null) {
                            vehicleRequestRepo.observeMyRequests(uid).collect { value = it }
                        } else {
                            value = emptyList()
                        }
                    }
                    val adminVehicleRequests by produceState(
                        initialValue = emptyList<com.example.data.vehicle.Vehicle360RequestRecord>(),
                        key1 = cloudGateState.isOwnerAdmin,
                        key2 = vehicleRequestRepo
                    ) {
                        if (cloudGateState.isOwnerAdmin && vehicleRequestRepo != null) {
                            vehicleRequestRepo.observeAllRequestsForAdmin().collect { value = it }
                        } else {
                            value = emptyList()
                        }
                    }
                    var isSubmittingVehicleRequest by remember { mutableStateOf(false) }
                    var vehicleRequestFeedbackAr by remember { mutableStateOf<String?>(null) }

                    val supportRequestRepo = remember(readyRuntime?.firestore, readyRuntime?.auth) {
                        readyRuntime?.let { SupportRequestRepository(it.firestore, it.auth) }
                    }
                    val mySupportRequests by produceState(
                        initialValue = emptyList<SupportRequestRecord>(),
                        key1 = uid,
                        key2 = supportRequestRepo
                    ) {
                        if (uid != null && supportRequestRepo != null) {
                            supportRequestRepo.observeMySupportRequests(uid).collect { value = it }
                        } else {
                            value = emptyList()
                        }
                    }
                    val adminSupportRequests by produceState(
                        initialValue = emptyList<SupportRequestRecord>(),
                        key1 = cloudGateState.isOwnerAdmin,
                        key2 = supportRequestRepo
                    ) {
                        if (cloudGateState.isOwnerAdmin && supportRequestRepo != null) {
                            supportRequestRepo.observeAllSupportRequestsForAdmin().collect { value = it }
                        } else {
                            value = emptyList()
                        }
                    }
                    var isSubmittingSupportRequest by remember { mutableStateOf(false) }
                    var supportRequestFeedbackAr by remember { mutableStateOf<String?>(null) }
                    var showOwnerSecretaryDialog by remember { mutableStateOf(false) }
                    var dismissedOwnerAlertCount by remember { mutableStateOf(0) }
                    var secretaryUiState by remember { mutableStateOf<OwnerSecretaryUiState>(OwnerSecretaryUiState.Idle) }
                    var ownerChannelsConfig by remember {
                        mutableStateOf(OwnerNotificationChannels.loadConfig(context))
                    }
                    val ownerPendingVehicleCount = remember(adminVehicleRequests) {
                        adminVehicleRequests.count { it.isPending }
                    }
                    val ownerPendingSupportCount = remember(adminSupportRequests) {
                        adminSupportRequests.count { it.isOpenForTriage }
                    }
                    val ownerTotalPendingCount = ownerPendingVehicleCount + ownerPendingSupportCount
                    LaunchedEffect(ownerTotalPendingCount) {
                        if (ownerTotalPendingCount < dismissedOwnerAlertCount) {
                            dismissedOwnerAlertCount = ownerTotalPendingCount
                        }
                    }
                    LaunchedEffect(cloudGateState.isOwnerAdmin, readyRuntime?.firestore) {
                        val fs = readyRuntime?.firestore
                        if (cloudGateState.isOwnerAdmin && fs != null) {
                            val cloudRouting = OwnerNotificationChannels.fetchCloudAlertRouting(fs)
                            ownerChannelsConfig = OwnerNotificationChannels.saveConfig(
                                context,
                                ownerChannelsConfig.copy(
                                    ownerEmail = cloudRouting.ownerEmail,
                                    autoEmailEnabled = cloudRouting.autoEmailEnabled,
                                    cloudWebhookUrl = cloudRouting.webhookUrl
                                )
                            )
                        }
                    }
                    LaunchedEffect(cloudGateState.isOwnerAdmin, adminVehicleRequests, adminSupportRequests) {
                        if (!cloudGateState.isOwnerAdmin) return@LaunchedEffect
                        val pendingVehicles = adminVehicleRequests.filter { it.isPending }
                        val openSupports = adminSupportRequests.filter { it.isOpenForTriage }
                        val incomingIds = pendingVehicles.map { "veh:${it.id}" } +
                            openSupports.map { "sup:${it.id}" }
                        val newlyArrivedIds = OwnerNotificationChannels.recordAndReturnNewRequestIds(
                            context = context,
                            incomingIds = incomingIds
                        )
                        if (newlyArrivedIds.isNotEmpty()) {
                            // Re-show the in-app top owner banner whenever any fresh customer request arrives
                            dismissedOwnerAlertCount = 0
                            val newVehicles = pendingVehicles.filter { "veh:${it.id}" in newlyArrivedIds }
                            val newSupports = openSupports.filter { "sup:${it.id}" in newlyArrivedIds }
                            val notifTitle = when {
                                newVehicles.isNotEmpty() && newSupports.isNotEmpty() ->
                                    "وصلت ${newlyArrivedIds.size} طلبات عملاء جديدة (سيارات + صيانة)"
                                newVehicles.isNotEmpty() ->
                                    "🚗 طلب سيارة 360° جديد: ${newVehicles.first().displayTitleAr}"
                                else ->
                                    "🛠️ بلاغ عميل جديد: ${newSupports.first().title}"
                            }
                            val notifBody = buildString {
                                newVehicles.take(2).forEach { v ->
                                    appendLine("• سيارة: ${v.displayTitleAr} (${v.colorId}) — جهاز ${v.deviceId.takeLast(6)}")
                                }
                                newSupports.take(2).forEach { s ->
                                    appendLine("• صيانة/دعم: ${s.title}")
                                }
                                append("الإجمالي قيد الانتظار: $ownerTotalPendingCount")
                            }.trim()

                            OwnerSystemNotifier.showOwnerInboxNotification(
                                context = context,
                                titleAr = notifTitle,
                                bodyAr = notifBody,
                                pendingTotal = ownerTotalPendingCount
                            )

                            val cfg = ownerChannelsConfig
                            if (cfg.isTelegramConfigured && cfg.autoForwardTelegramOnOwnerDevice) {
                                authScope.launch(Dispatchers.IO) {
                                    OwnerNotificationChannels.sendTelegramMessage(
                                        botToken = cfg.telegramBotToken,
                                        chatId = cfg.telegramChatId,
                                        messageText = "🔔 $notifTitle\n\n$notifBody"
                                    )
                                }
                            }
                        }
                    }
                    LaunchedEffect(resolvedDeviceIdentity.deviceId) {
                        viewModel.refreshFreeVehicleCatalogIndex(forceRefresh = false)
                    }
                    val onSignOutCloud = remember(credentialManagerLazy, authScope, cloudViewModel) {
                        {
                            signOutGoogle(
                                credentialManager = credentialManagerLazy.value,
                                scope = authScope,
                                onBeforeSignOut = {
                                    if (cloudViewModel != null) {
                                        cloudViewModel.clearLocalCacheForSignOut()
                                    } else {
                                        viewModel.preferencesRepository.clearCloudLicenseCache()
                                    }
                                }
                            )
                        }
                    }

                    if (!isLocallyUnlocked && cloudGateState.mode != CloudGateMode.UNLOCKED && cloudViewModel != null) {
                        CloudLicenseGateOverlay(
                            gateState = cloudGateState,
                            deviceId = resolvedDeviceIdentity.deviceId,
                            appUpdateState = appUpdateBundle.checkState,
                            apkInstallState = appUpdateBundle.installState,
                            onRedeemCode = cloudViewModel::redeemActivationCode,
                            onClaimOwnerDirect = cloudViewModel::claimOwnerDirectBinding,
                            onTransferToThisDevice = cloudViewModel::transferLicenseToCurrentDevice,
                            onSignOut = onSignOutCloud,
                            onCheckAndInstallUpdate = {
                                viewModel.triggerOneTapAppUpdate(
                                    preferredUrl = null,
                                    checkFirstIfNeeded = true
                                )
                            }
                        )
                    } else {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val roadHazardUi by viewModel.roadHazardUiState.collectAsStateWithLifecycle()
            val isUserActivated = remember(cloudGateState, state.deviceLicense, isLocallyUnlocked) {
                cloudGateState.isOwnerAdmin ||
                    (cloudGateState.mode == CloudGateMode.UNLOCKED && cloudGateState.license?.status == "active") ||
                    isLocallyUnlocked ||
                    (!state.deviceLicense.isLocked && state.deviceLicense.isActivatedLocally)
            }
            val smartAdvisorViewModel: SmartAdvisorViewModel = viewModel()
            val advisorUiState by smartAdvisorViewModel.uiState.collectAsStateWithLifecycle()
            var isPostFirstFrame by remember { mutableStateOf(false) }
            var isAmbientEffectsReady by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                withFrameNanos { }
                withFrameNanos { }
                withContext(Dispatchers.IO) {
                    context.imageLoader
                }
                isPostFirstFrame = true
                kotlinx.coroutines.delay(650L)
                isAmbientEffectsReady = true
            }

            LaunchedEffect(
                isPostFirstFrame,
                state.settings.smartAdvisorCachedReportJson,
                state.settings.vehicleVin
            ) {
                if (!isPostFirstFrame) return@LaunchedEffect
                smartAdvisorViewModel.hydrateCachedReportIfNeeded(
                    cachedJson = state.settings.smartAdvisorCachedReportJson,
                    currentVin = state.settings.vehicleVin
                )
            }

            // First-run interactive welcome prompt (only when stationary/slow so it never distracts while driving)
            LaunchedEffect(
                isAmbientEffectsReady,
                state.settings.onboardingTourCompleted,
                state.telemetry.speedKmh
            ) {
                if (!isAmbientEffectsReady) return@LaunchedEffect
                if (
                    InteractiveAppGuideCatalog.shouldAutoPromptOnboarding(
                        onboardingTourCompleted = state.settings.onboardingTourCompleted,
                        speedKmh = state.telemetry.speedKmh,
                        alreadyEvaluatedThisLaunch = onboardingPromptEvaluatedThisLaunch
                    )
                ) {
                    kotlinx.coroutines.delay(500L)
                    if (
                        InteractiveAppGuideCatalog.shouldAutoPromptOnboarding(
                            onboardingTourCompleted = state.settings.onboardingTourCompleted,
                            speedKmh = state.telemetry.speedKmh,
                            alreadyEvaluatedThisLaunch = onboardingPromptEvaluatedThisLaunch
                        )
                    ) {
                        onboardingPromptEvaluatedThisLaunch = true
                        showOnboardingWelcomeDialog = true
                    }
                }
            }

            // Live tab switching as the user progresses through the interactive guided tour
            LaunchedEffect(activeTourStepIndex) {
                val idx = activeTourStepIndex ?: return@LaunchedEffect
                val step = InteractiveAppGuideCatalog.tourSteps.getOrNull(idx) ?: return@LaunchedEffect
                showMiniMapOverlay = false
                isEditLayoutMode = false
                customizationSection = CustomizationSection.ALL
                currentDestination = step.destination
                step.settingsMainTab?.let { activeSettingsMainTab = it }
            }

            // Optional first-run VIN prompt and once-daily reminder (after onboarding completes & first frame settles)
            LaunchedEffect(
                isAmbientEffectsReady,
                state.settings.onboardingTourCompleted,
                showOnboardingWelcomeDialog,
                activeTourStepIndex,
                state.settings.vehicleVin,
                state.settings.vinPromptInitialShown,
                state.settings.vinLastReminderDayKey
            ) {
                if (!isAmbientEffectsReady ||
                    vinPromptEvaluatedThisLaunch ||
                    !state.settings.onboardingTourCompleted ||
                    showOnboardingWelcomeDialog ||
                    activeTourStepIndex != null
                ) return@LaunchedEffect
                kotlinx.coroutines.delay(900L)
                vinPromptEvaluatedThisLaunch = true
                val todayKey = VehicleVinDecoder.todayDayKey()
                if (state.settings.vehicleVin.isBlank()) {
                    if (!state.settings.vinPromptInitialShown) {
                        isVinFirstTimeModal = true
                        showVinEntryDialog = true
                    } else if (
                        VehicleVinDecoder.shouldShowDailyVinReminder(
                            savedVin = state.settings.vehicleVin,
                            initialPromptShown = state.settings.vinPromptInitialShown,
                            lastReminderDayKey = state.settings.vinLastReminderDayKey,
                            todayKey = todayKey
                        )
                    ) {
                        showDailyVinReminderBanner = true
                        viewModel.markVinDailyReminderShown()
                    }
                }
            }

            val buildAdvisorContext: () -> AdvisorLiveTelemetryContext = {
                val maintSummary = state.maintenanceCards
                    .filter { it.remainingPercent <= 25 }
                    .take(3)
                    .joinToString("، ") { "${it.entity.titleAr} (متبقي ${it.remainingKm.toInt()} كم)" }
                val tpms = state.obdSnapshot.tpmsReading
                AdvisorLiveTelemetryContext(
                    vin = state.settings.vehicleVin,
                    make = state.settings.vehicleVinMake,
                    model = state.settings.vehicleVinModel,
                    modelYear = state.settings.vehicleVinYear,
                    engine = state.settings.vehicleVinEngine,
                    fallbackVehicleName = state.settings.vehicleName,
                    verifiedByObd = state.settings.vehicleVinVerifiedByObd,
                    isObdConnected = state.obdSnapshot.isConnected,
                    odometerKm = state.settings.odometerKm,
                    engineTempC = state.obdSnapshot.engineTempC,
                    gearboxTempC = state.obdSnapshot.gearboxTempC,
                    batteryVolts = state.obdSnapshot.batteryVolts,
                    frontLeftPsi = tpms?.flPsi,
                    frontRightPsi = tpms?.frPsi,
                    rearLeftPsi = tpms?.rlPsi,
                    rearRightPsi = tpms?.rrPsi,
                    ambientTempC = (state.weather as? WeatherUiState.Ready)?.temperatureC,
                    maintenanceAlertsSummary = maintSummary
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBlack,
                                Color(0xFF090E17),
                                ObsidianBlack
                            )
                        )
                    )
            ) {
                ScenicBackgroundCanvas(
                    scene = state.settings.backgroundScene,
                    subtleScrimAlpha = if (currentDestination == CockpitDestination.COCKPIT) 0.20f else 0.56f,
                    enableImageLoad = isPostFirstFrame,
                    modifier = Modifier.fillMaxSize()
                )
                if (isAmbientEffectsReady) {
                    WeatherAtmosphereOverlay(
                        weather = state.weather,
                        effectStyle = state.settings.weatherScreenEffectStyle,
                        previewMode = state.settings.weatherEffectPreviewMode,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                val rawWidthDp = maxWidth.value.roundToInt()
                val rawHeightDp = maxHeight.value.roundToInt()

                // Automatic optimal UI scale for phones, 7"–10" car head units, 12.3"+ ultrawides, and tablets
                val autoScale = when {
                    maxWidth < 380.dp || maxHeight < 420.dp -> 0.88f
                    maxWidth >= 1120.dp && maxHeight >= 640.dp -> 1.08f
                    else -> 1.0f
                }
                val effectiveScale = if (state.settings.autoUiScale) {
                    autoScale
                } else {
                    state.settings.manualUiScale.coerceIn(0.82f, 1.20f)
                }

                val baseDensity = LocalDensity.current
                val scaledDensity = remember(baseDensity, effectiveScale) {
                    Density(
                        density = baseDensity.density * effectiveScale,
                        fontScale = baseDensity.fontScale
                    )
                }

                val scaledMaxWidth = maxWidth / effectiveScale
                val scaledMaxHeight = maxHeight / effectiveScale

                CompositionLocalProvider(LocalDensity provides scaledDensity) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.displayCutout)
                            .absolutePadding(left = state.settings.leftDockSafePaddingDp.dp)
                    ) {
                        val isWideScreen = when (state.settings.screenDimensionMode) {
                            ScreenDimensionMode.AUTO -> scaledMaxWidth >= 600.dp
                            ScreenDimensionMode.COMPACT -> false
                            ScreenDimensionMode.WIDE, ScreenDimensionMode.ULTRAWIDE -> true
                        }
                        val isShortScreen = scaledMaxHeight < 500.dp
                        val marginDp = if (state.settings.screenDimensionMode == ScreenDimensionMode.AUTO) {
                            state.settings.screenMarginDp.coerceAtMost(4).dp
                        } else {
                            state.settings.screenMarginDp.dp
                        }
                        val metricsInfo = ScreenMetricsInfo(
                            rawWidthDp = rawWidthDp,
                            rawHeightDp = rawHeightDp,
                            effectiveScale = effectiveScale,
                            isWideActive = isWideScreen
                        )

                        Column(modifier = Modifier.fillMaxSize()) {
                            TopStatusBar(
                                clockDate = state.clockDate,
                                weather = state.weather,
                                connectivity = state.connectivity,
                                hudBackgroundStyle = state.settings.hudBackgroundStyle,
                                hudBackgroundAlpha = state.settings.hudBackgroundAlpha,
                                isMiniMapOpen = showMiniMapOverlay,
                                hasGpsLock = state.telemetry.hasGpsLock,
                                isObdConnected = state.telemetry.isObdConnected,
                                selectedCityId = state.settings.selectedCityId,
                                compassBearingDeg = state.telemetry.compassBearingDeg,
                                hasLiveCompassSensor = state.telemetry.hasLiveCompassSensor,
                                latitude = state.telemetry.latitude,
                                longitude = state.telemetry.longitude,
                                compassCustomScale = state.settings.compassCustomScale,
                                showTopCompass = state.settings.showTopCompass,
                                onCompassScaleChange = viewModel::setCompassCustomScale,
                                isCompact = !isWideScreen,
                                canNavigateBack = currentDestination != CockpitDestination.COCKPIT,
                                showTopWeather = state.settings.showTopWeather,
                                showTopDimensions = state.settings.showTopDimensions,
                                showTopConnectivity = state.settings.showTopConnectivity,
                                showTopMiniMap = state.settings.showTopMiniMap,
                                showTopLayoutEditor = state.settings.showTopLayoutEditor,
                                topBarIconsOrder = state.settings.topBarIconsOrder,
                                isEditLayoutMode = isEditLayoutMode,
                                topBarAutoMode = state.settings.topBarAutoMode,
                                topBarIconsAlignment = state.settings.topBarIconsAlignment,
                                topBarIconsScale = state.settings.topBarIconsScale,
                                selectedVehicleBrandId = state.settings.selectedVehicleBrandId,
                                enableLogoBitmap = isPostFirstFrame,
                                onBackToHome = onBackToHomeAction,
                                onOpenVehicleSelector = onOpenVehicleSelectorAction,
                                onOpenLayoutEditor = onOpenLayoutEditorAction,
                                onToggleDirectEditMode = onToggleDirectEditModeAction,
                                onSwapTopIcons = viewModel::swapTopIcons,
                                onOpenScreenDimensions = onOpenScreenDimensionsAction,
                                onRequestLocationPermission = requestLocationPermissions,
                                onOpenObdPicker = openObdPickerWithPermission,
                                onToggleMiniMap = {
                                    val opening = !showMiniMapOverlay
                                    showMiniMapOverlay = opening
                                    if (opening && state.settings.miniMapAutoLaunchGoogleMaps) {
                                        openPreferredNavigationApp(queryOverride = null, adjacentSplit = false)
                                    }
                                },
                                onSelectWeatherCity = viewModel::selectWeatherCity,
                                onRefreshWeather = viewModel::refreshWeather,
                                isInteractiveHelpModeEnabled = state.settings.interactiveHelpModeEnabled,
                                onOpenHelpCenter = { showHelpControlDialog = true }
                            )

                            val activeHelpInfo = remember(
                                currentDestination,
                                activeSettingsMainTab
                            ) {
                                if (currentDestination == CockpitDestination.CUSTOMIZE) {
                                    InteractiveAppGuideCatalog.helpForSettingsTab(activeSettingsMainTab)
                                } else {
                                    InteractiveAppGuideCatalog.helpForMainTab(currentDestination)
                                }
                            }
                            AnimatedVisibility(
                                visible = state.settings.interactiveHelpModeEnabled && activeTourStepIndex == null,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = marginDp.coerceAtLeast(6.dp), vertical = 4.dp)
                            ) {
                                ContextualTabHelpBanner(
                                    helpInfo = activeHelpInfo,
                                    onDisableHelpMode = { viewModel.setInteractiveHelpModeEnabled(false) },
                                    onStartFullTour = {
                                        viewModel.setOnboardingTourCompleted(true)
                                        activeTourStepIndex = 0
                                    }
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(horizontal = marginDp, vertical = (marginDp / 2).coerceAtLeast(0.dp))
                            ) {
                                Crossfade(
                                    targetState = currentDestination,
                                    animationSpec = tween(durationMillis = 85),
                                    label = "cockpit_tab_switch"
                                ) { activeDestination ->
                                when (activeDestination) {
                                    CockpitDestination.COCKPIT -> {
                                        HomeCockpitStage(
                                            state = state,
                                            isWide = isWideScreen,
                                            carSplitRatio = state.settings.carSplitRatio,
                                            isShortScreen = isShortScreen,
                                            isEditLayoutMode = isEditLayoutMode,
                                            onEnterEditLayoutMode = { isEditLayoutMode = true },
                                            onExitEditLayoutMode = { isEditLayoutMode = false },
                                            onOpenLayoutEditor = { showLayoutEditorDialog = true },
                                            onResetLayoutToDefault = viewModel::resetLayoutToDefault,
                                            onToggleHomeWidget = viewModel::setHomeWidgetVisible,
                                            onMoveHomeMiddleWidget = viewModel::moveHomeMiddleWidget,
                                            onSwapHomeMiddleWidgets = viewModel::swapHomeMiddleWidgets,
                                            onSetHomeMiddleWidgetScale = viewModel::setHomeMiddleWidgetScale,
                                            onSetMiddleWidgetPosition = viewModel::setMiddleWidgetPosition,
                                            onBringMiddleWidgetToFront = viewModel::bringMiddleWidgetToFront,
                                            onMoveHomeBottomTile = viewModel::moveHomeBottomTile,
                                            onSwapHomeBottomTiles = viewModel::swapHomeBottomTiles,
                                            onCycleSpeedometerStyle = viewModel::cycleSpeedometerStyle,
                                            onSelectSpeedometerStyle = viewModel::selectSpeedometerStyle,
                                            onSelectSpeedometerSize = viewModel::selectSpeedometerSize,
                                            onSetSpeedometerScale = viewModel::setSpeedometerCustomScale,
                                            onSelectSpeedometerBarColor = viewModel::setSpeedometerBarColorPreset,
                                            onSetTripScale = viewModel::setTripCustomScale,
                                            onToggleTripBackgroundTracking = viewModel::setTripBackgroundTrackingEnabled,
                                            onResetTripA = viewModel::resetTripMeter,
                                            onResetTripB = viewModel::resetTripBMeter,
                                            onResetAllTrips = viewModel::resetAllTripMeters,
                                            onResetAllIncludingOdometer = viewModel::resetAllMetersIncludingOdometer,
                                            onSelectHudBackgroundStyle = viewModel::setHudBackgroundStyle,
                                            onHudBackgroundAlphaChange = viewModel::setHudBackgroundAlpha,
                                            onCompassScaleChange = viewModel::setCompassCustomScale,
                                            onSelectWeatherCity = viewModel::selectWeatherCity,
                                            onRefreshWeather = viewModel::refreshWeather,
                                            onSelectWeatherIconStyle = viewModel::setWeatherIconStyle,
                                            onSelectWeatherScreenEffectStyle = viewModel::setWeatherScreenEffectStyle,
                                            onSelectWeatherEffectPreviewMode = viewModel::setWeatherEffectPreviewMode,
                                            onRequestLocationPermission = requestLocationPermissions,
                                            onUpdateVehicleName = viewModel::setVehicleName,
                                            onSetCarOrientation = viewModel::setCarOrientation,
                                            onCycleStreetSpeedLimit = viewModel::cycleStreetSpeedLimit,
                                            onToggleGpsAutoSpeedLimit = viewModel::setGpsAutoSpeedLimit,
                                            onToggleSpeedAlertSound = viewModel::setSpeedAlertSoundEnabled,
                                            onStopAlertTone = viewModel::stopAlertTone,
                                            onDismissAlerts = viewModel::dismissActiveAlerts,
                                            onDismissTireAlert = viewModel::dismissTirePressureAlert,
                                            onTriggerOneTapUpdate = { url ->
                                                viewModel.triggerOneTapAppUpdate(
                                                    preferredUrl = url,
                                                    checkFirstIfNeeded = (url == null)
                                                )
                                            },
                                            onInstallUpdateFallback = viewModel::installPendingApkViaSystemChooser,
                                            onDismissUpdateBanner = viewModel::dismissHomeUpdateBanner,
                                            onNavigate = {
                                                isEditLayoutMode = false
                                                customizationSection = CustomizationSection.ALL
                                                currentDestination = it
                                            },
                                            onOpenThemes = {
                                                isEditLayoutMode = false
                                                customizationSection = CustomizationSection.THEMES
                                                currentDestination = CockpitDestination.CUSTOMIZE
                                            },
                                            onOpenSmartAdvisor = {
                                                showDailyVinReminderBanner = false
                                                showSmartAdvisorDialog = true
                                            },
                                            roadHazardCount = roadHazardUi.hazards.size,
                                            onQuickSaveRoadHazard = viewModel::triggerQuickHazardCapture,
                                            availableStageHeightDp = (scaledMaxHeight - 132.dp).coerceAtLeast(220.dp),
                                            availableStageWidthDp = (scaledMaxWidth - state.settings.leftDockSafePaddingDp.dp - marginDp * 2).coerceAtLeast(280.dp),
                                            isPostFirstFrame = isPostFirstFrame,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    CockpitDestination.APPS -> {
                                        DeviceAppsScreen(
                                            apps = state.deviceApps,
                                            isLoading = state.isDeviceAppsLoading,
                                            onRefreshApps = viewModel::refreshDeviceApps,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    CockpitDestination.MAINTENANCE -> {
                                        MaintenanceDashboardScreen(
                                            odometerKm = state.settings.odometerKm,
                                            tripKm = state.settings.tripKm,
                                            cards = state.maintenanceCards,
                                            history = state.serviceHistory,
                                            onUpdateOdometer = viewModel::updateOdometer,
                                            onAddDemoMileage = viewModel::addDemoMileage,
                                            onResetTrip = viewModel::resetTripMeter,
                                            onResetItem = viewModel::resetMaintenanceItem,
                                            onUpdateInterval = viewModel::updateMaintenanceInterval,
                                            onAddCustomReminder = viewModel::addCustomMaintenanceReminder,
                                            onUpdateCustomReminder = viewModel::updateCustomMaintenanceReminder,
                                            onDeleteCustomReminder = viewModel::deleteCustomMaintenanceReminder,
                                            istimaraExpiryDate = state.settings.istimaraExpiryDate,
                                            insuranceExpiryDate = state.settings.insuranceExpiryDate,
                                            licenseExpiryDate = state.settings.licenseExpiryDate,
                                            customDocumentRemindersJson = state.settings.customDocumentRemindersJson,
                                            onUpdatePrimaryDocumentDate = viewModel::setPrimaryDocumentExpiryDate,
                                            onAddCustomDocumentReminder = viewModel::addCustomDocumentReminder,
                                            onUpdateCustomDocumentReminder = viewModel::updateCustomDocumentReminder,
                                            onDeleteCustomDocumentReminder = viewModel::deleteCustomDocumentReminder,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    CockpitDestination.NAVIGATION -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                        ) {
                                            NavigationScreen(
                                                telemetry = state.telemetry,
                                                hasLocationPermission = state.hasLocationPermission,
                                                isInternetConnected = state.connectivity.isInternetConnected,
                                                preferredNavAppPackage = state.settings.preferredNavigationAppPackage,
                                                deviceApps = state.deviceApps,
                                                onSelectPreferredNavApp = viewModel::setPreferredNavigationAppPackage,
                                                onOpenPreferredNavApp = { query, adjacent ->
                                                    openPreferredNavigationApp(queryOverride = query, adjacentSplit = adjacent)
                                                },
                                                onRequestLocationPermission = requestLocationPermissions,
                                                roadHazards = roadHazardUi.hazards
                                            )
                                        }
                                    }

                                    CockpitDestination.MEDIA -> {
                                        MediaScreen(
                                            music = state.music,
                                            onSelectCategory = viewModel::selectQuranCategory,
                                            onTogglePlayPause = viewModel::togglePlayPause,
                                            onNext = viewModel::nextTrack,
                                            onPrevious = viewModel::previousTrack,
                                            onSelectTrack = viewModel::selectTrack,
                                            onSelectEpisode = viewModel::selectAudioEpisode,
                                            onSeek = viewModel::seekMusic,
                                            onVolumeChange = viewModel::setMusicVolume,
                                            onToggleShuffle = viewModel::toggleMusicShuffle,
                                            onToggleRepeat = viewModel::toggleMusicRepeat,
                                            onAddLocalAudio = viewModel::addLocalAudioFile,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                        CockpitDestination.VEHICLE -> {
                                            VehicleTelemetryScreen(
                                                state = state,
                                                isWide = isWideScreen,
                                                onSelectSpeedometerStyle = viewModel::selectSpeedometerStyle,
                                                onSelectSpeedometerSize = viewModel::selectSpeedometerSize,
                                                onSetCarOrientation = viewModel::setCarOrientation,
                                                onToggleTireTest = viewModel::toggleLowTirePressureDemo,
                                                onToggleObdAutoConnect = viewModel::setObdAutoConnect,
                                                onSelectObdAdapterType = viewModel::setObdAdapterType,
                                                onOpenObdDevicePicker = openObdPickerWithPermission,
                                                onAutoConnectObdNow = viewModel::autoConnectObdNow,
                                                onDisconnectObd = viewModel::disconnectObd,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }

                                    CockpitDestination.CUSTOMIZE -> {
                                        CustomizationScreen(
                                            settings = state.settings,
                                            screenMetrics = metricsInfo,
                                            selectedSection = customizationSection,
                                            onSelectSection = { customizationSection = it },
                                            isEditLayoutMode = isEditLayoutMode,
                                            onToggleEditLayoutMode = {
                                                isEditLayoutMode = it
                                                if (it) currentDestination = CockpitDestination.COCKPIT
                                            },
                                            onSetDockTabVisible = viewModel::setDockTabVisible,
                                            onMoveDockTab = viewModel::moveDockTab,
                                            onSetHomeWidgetVisible = viewModel::setHomeWidgetVisible,
                                            onMoveHomeMiddleWidget = viewModel::moveHomeMiddleWidget,
                                            onMoveHomeBottomTile = viewModel::moveHomeBottomTile,
                                            onSetTopIconVisible = viewModel::setTopIconVisible,
                                            onMoveTopIcon = viewModel::moveTopIcon,
                                            onResetLayoutToDefault = viewModel::resetLayoutToDefault,
                                            onNavigate = {
                                                isEditLayoutMode = false
                                                customizationSection = CustomizationSection.ALL
                                                currentDestination = it
                                            },
                                            onTripScaleChange = viewModel::setTripCustomScale,
                                            onToggleTripBackgroundTracking = viewModel::setTripBackgroundTrackingEnabled,
                                            onResetAllTrips = viewModel::resetAllTripMeters,
                                            onApplyReadyThemePreset = viewModel::applyReadyThemePreset,
                                            onSelectBackgroundScene = viewModel::selectBackgroundScene,
                                            onSelectAccentTheme = viewModel::selectAccentTheme,
                                            onSetTabColor = viewModel::setTabColor,
                                            onSetAllTabsColor = viewModel::setAllTabsColor,
                                            onSetCustomAccentColor = viewModel::setCustomAccentColor,
                                            onSetTopIconsColor = viewModel::setTopIconsColor,
                                            onSetMiddleIconsColor = viewModel::setMiddleIconsColor,
                                            onSetBottomBarUnifiedColor = viewModel::setBottomBarUnifiedColor,
                                            onSetUnifiedAllColors = viewModel::setUnifiedAllColors,
                                            onResetCustomColorsToDefault = viewModel::resetCustomColorsToThemeDefault,
                                            onHudBackgroundStyleChange = viewModel::setHudBackgroundStyle,
                                            onAllTransparencyChange = viewModel::setAllTransparency,
                                            onHudBackgroundAlphaChange = viewModel::setHudBackgroundAlpha,
                                            onTabBackgroundAlphaChange = viewModel::setTabBackgroundAlpha,
                                            onCompassScaleChange = viewModel::setCompassCustomScale,
                                            onUpdateVehicleName = viewModel::setVehicleName,
                                            onOpenVehicleSelector = { showVehicleSelectorDialog = true },
                                            onOpenSmartAdvisor = { showSmartAdvisorDialog = true },
                                            onOpenVinDialog = { showVinEntryDialog = true },
                                            onSmartAdvisorScaleChange = { scale ->
                                                viewModel.setHomeMiddleWidgetScale("smart_advisor", scale)
                                            },
                                            onResetSmartAdvisorPosition = {
                                                viewModel.resetMiddleWidgetPosition("smart_advisor")
                                            },
                                            onSelectSpeedometerStyle = viewModel::selectSpeedometerStyle,
                                            onSelectSpeedometerSize = viewModel::selectSpeedometerSize,
                                            onSpeedometerCustomScaleChange = viewModel::setSpeedometerCustomScale,
                                            onSelectSpeedometerBarColor = viewModel::setSpeedometerBarColorPreset,
                                            onSelectWeatherIconStyle = viewModel::setWeatherIconStyle,
                                            onSelectWeatherScreenEffectStyle = viewModel::setWeatherScreenEffectStyle,
                                            onSelectWeatherEffectPreviewMode = viewModel::setWeatherEffectPreviewMode,
                                            onSelectScreenMode = viewModel::setScreenDimensionMode,
                                            onToggleAutoUiScale = viewModel::setAutoUiScale,
                                            onManualUiScaleChange = viewModel::setManualUiScale,
                                            onCarSplitRatioChange = viewModel::setCarSplitRatio,
                                            onScreenMarginChange = viewModel::setScreenMarginDp,
                                            onLeftDockSafePaddingChange = viewModel::setLeftDockSafePaddingDp,
                                            onToggleTopBarAutoMode = viewModel::setTopBarAutoMode,
                                            onSelectTopBarAlignment = viewModel::setTopBarIconsAlignment,
                                            onTopBarScaleChange = viewModel::setTopBarIconsScale,
                                            onMiddleBarScaleChange = viewModel::setMiddleBarIconsScale,
                                            onBottomBarScaleChange = viewModel::setBottomBarIconsScale,
                                            onAllBarsScaleChange = viewModel::setAllBarsIconsScale,
                                            onResetBarsScaleToDefault = viewModel::resetBarsIconsScaleToDefault,
                                            onResetScreenDimensionsAuto = viewModel::resetScreenDimensionsToAuto,
                                            onSelectFontFamily = viewModel::setFontFamilyPreset,
                                            onFontScaleChange = viewModel::setFontScaleMultiplier,
                                            onToggleBoldText = viewModel::setBoldTextEnabled,
                                            onSelectFontColor = viewModel::setFontColorPreset,
                                            onEyeComfortChange = viewModel::setEyeComfortLevel,
                                            onPressureUnitChange = viewModel::setTirePressureUnit,
                                            onSpeedLimitChange = viewModel::setSpeedLimitKmh,
                                            onToggleGpsAutoSpeedLimit = viewModel::setGpsAutoSpeedLimit,
                                            onToggleSpeedAlertSound = viewModel::setSpeedAlertSoundEnabled,
                                            onEngineTempWarningChange = viewModel::setEngineTempWarningC,
                                            onGearboxTempWarningChange = viewModel::setGearboxTempWarningC,
                                            onTirePressureAlertPsiChange = viewModel::setTirePressureAlertPsi,
                                            onToggleTireTest = viewModel::toggleLowTirePressureDemo,
                                            obdSnapshot = state.obdSnapshot,
                                            onToggleObdAutoConnect = viewModel::setObdAutoConnect,
                                            onSelectObdAdapterType = viewModel::setObdAdapterType,
                                            onOpenObdDevicePicker = openObdPickerWithPermission,
                                            onAutoConnectObdNow = viewModel::autoConnectObdNow,
                                            onDisconnectObd = viewModel::disconnectObd,
                                            appUpdateState = state.appUpdate.checkState,
                                            apkInstallState = state.appUpdate.installState,
                                            onCheckAndInstallOneTap = {
                                                viewModel.triggerOneTapAppUpdate(
                                                    preferredUrl = null,
                                                    checkFirstIfNeeded = true
                                                )
                                            },
                                            onCheckUpdatesOnly = {
                                                viewModel.checkForAppUpdates(silentIfError = false)
                                            },
                                            onDirectDownloadUpdate = { url ->
                                                viewModel.triggerOneTapAppUpdate(
                                                    preferredUrl = url,
                                                    checkFirstIfNeeded = false
                                                )
                                            },
                                            onInstallUpdateFallback = viewModel::installPendingApkViaSystemChooser,
                                            deviceLicenseState = state.deviceLicense,
                                            onClaimLocalDeviceBinding = viewModel::claimLocalDeviceBinding,
                                            onResetLocalDeviceBinding = viewModel::resetLocalDeviceBinding,
                                            cloudGateState = cloudGateState,
                                            adminGeneratedCodes = adminGeneratedCodes,
                                            adminCodesState = adminCodesState,
                                            adminLicensesState = adminLicensesState,
                                            onGenerateAdminCodes = { count, tag -> cloudViewModel?.generateAdminCodes(count, tag) },
                                            onGrantImmediateTransfer = { targetUid -> cloudViewModel?.grantImmediateTransferToUser(targetUid) },
                                            onToggleLicenseStatus = { targetUid, status -> cloudViewModel?.toggleUserLicenseStatus(targetUid, status) },
                                            onSignOutCloud = onSignOutCloud,
                                            roadHazardCount = roadHazardUi.hazards.size,
                                            hasShockHardwareSensor = roadHazardUi.hasShockHardwareSensor,
                                            onToggleRoadHazardAlerts = viewModel::setRoadHazardAlertsEnabled,
                                            onToggleRoadHazardVoice = viewModel::setRoadHazardVoiceEnabled,
                                            onToggleRoadHazardBackOffset = viewModel::setRoadHazardBackOffsetEnabled,
                                            onToggleRoadHazardShockDetection = viewModel::setRoadHazardShockDetectionEnabled,
                                            onRoadHazardScaleChange = { scale ->
                                                viewModel.setHomeMiddleWidgetScale("road_hazard_quick", scale)
                                            },
                                            onResetRoadHazardPosition = {
                                                viewModel.resetMiddleWidgetPosition("road_hazard_quick")
                                            },
                                            onOpenRoadHazardManager = { showRoadHazardManagerDialog = true },
                                            onExportRoadHazardsPack = exportAndShareRoadHazards,
                                            onImportRoadHazardsPack = launchImportRoadHazards,
                                            isInteractiveHelpModeEnabled = state.settings.interactiveHelpModeEnabled,
                                            onOpenHelpCenter = { showHelpControlDialog = true },
                                            onActiveMainTabChanged = { tab -> activeSettingsMainTab = tab },
                                            mySupportRequests = mySupportRequests,
                                            isSubmittingSupportRequest = isSubmittingSupportRequest,
                                            supportRequestFeedbackAr = supportRequestFeedbackAr,
                                            onSubmitSupportRequest = { category, title, description ->
                                                val repo = supportRequestRepo
                                                if (repo == null) {
                                                    supportRequestFeedbackAr = "يرجى التأكد من تسجيل الدخول بحساب Google أولاً."
                                                } else {
                                                    isSubmittingSupportRequest = true
                                                    supportRequestFeedbackAr = null
                                                    authScope.launch {
                                                        val res = repo.submitSupportRequest(
                                                            category = category,
                                                            title = title,
                                                            description = description,
                                                            deviceId = resolvedDeviceIdentity.deviceId,
                                                            vehicleContext = state.settings.vehicleName.ifBlank { state.settings.selectedVehicleModelId },
                                                            appVersion = com.example.BuildConfig.VERSION_NAME
                                                        )
                                                        isSubmittingSupportRequest = false
                                                        if (res.isSuccess) {
                                                            supportRequestFeedbackAr =
                                                                "تم رفع البلاغ بنجاح ✓ تم إشعار المالك والسكرتير الذكي فوراً."
                                                            readyRuntime?.let { rt ->
                                                                val vehicleCtx = state.settings.vehicleName.ifBlank {
                                                                    state.settings.selectedVehicleModelId
                                                                }
                                                                authScope.launch(Dispatchers.IO) {
                                                                    OwnerNotificationChannels.dispatchInstantCustomerRequestAlert(
                                                                        firestore = rt.firestore,
                                                                        eventType = "support_request",
                                                                        subject = "🛠️ ${category.labelAr}: ${title.trim()}",
                                                                        messageAr = buildString {
                                                                            appendLine("📩 بلاغ جديد من عميل تطبيق car-theme")
                                                                            appendLine("التصنيف: ${category.labelAr}")
                                                                            appendLine("العنوان: ${title.trim()}")
                                                                            appendLine("التفاصيل: ${description.trim()}")
                                                                            appendLine("السيارة: $vehicleCtx")
                                                                            appendLine("معرّف الجهاز: ${resolvedDeviceIdentity.deviceId}")
                                                                            appendLine("الإصدار: ${com.example.BuildConfig.VERSION_NAME}")
                                                                        }.trim(),
                                                                        customerEmail = rt.auth.currentUser?.email.orEmpty(),
                                                                        metadata = mapOf(
                                                                            "category" to category.id,
                                                                            "deviceId" to resolvedDeviceIdentity.deviceId,
                                                                            "vehicle" to vehicleCtx,
                                                                            "appVersion" to com.example.BuildConfig.VERSION_NAME
                                                                        )
                                                                    )
                                                                }
                                                            }
                                                        } else {
                                                            supportRequestFeedbackAr = res.exceptionOrNull()?.localizedMessage
                                                                ?: "تعذر إرسال البلاغ حالياً. تحقق من الإنترنت وحاول مجدداً."
                                                        }
                                                    }
                                                }
                                            },
                                            onDeleteMySupportRequest = { ticket ->
                                                val repo = supportRequestRepo ?: return@CustomizationScreen
                                                authScope.launch {
                                                    repo.deleteSupportRequest(ticket.id)
                                                }
                                            },
                                            onClearSupportRequestFeedback = { supportRequestFeedbackAr = null },
                                            ownerPendingVehicleCount = ownerPendingVehicleCount,
                                            ownerPendingSupportCount = ownerPendingSupportCount,
                                            isOwnerTelegramConfigured = ownerChannelsConfig.isTelegramConfigured,
                                            onOpenOwnerSecretary = {
                                                if (cloudGateState.isOwnerAdmin) {
                                                    showOwnerSecretaryDialog = true
                                                }
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    CockpitDestination.PHONE -> {
                                        PhoneDialerScreen(
                                            connectivity = state.connectivity,
                                            hudBackgroundStyle = state.settings.hudBackgroundStyle,
                                            hudBackgroundAlpha = state.settings.hudBackgroundAlpha,
                                            preferredPhoneAppPackage = state.settings.preferredPhoneAppPackage,
                                            onSelectPreferredPhoneApp = viewModel::setPreferredPhoneAppPackage,
                                            onRequestBluetoothPermission = {
                                                bluetoothPermissionLauncher.launch(bluetoothPermissions)
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                }
                            }

                            val oilRemainingPercent = state.maintenanceCards
                                .firstOrNull { it.entity.id == "engine_oil" }?.remainingPercent ?: 100
                            val dockRenderState = remember(
                                state.settings.tabColors,
                                state.settings.bottomBarUnifiedColorArgb,
                                state.settings.hudBackgroundStyle,
                                state.settings.tabBackgroundAlpha,
                                state.settings.bottomBarIconsScale,
                                state.settings.visibleDockTabs,
                                state.deviceApps,
                                state.settings.preferredNavigationAppPackage,
                                state.music.currentTrack.title,
                                oilRemainingPercent,
                                state.telemetry.engineTempC,
                                state.telemetry.frontLeftTire.pressurePsi,
                                state.connectivity.isBluetoothConnected
                            ) {
                                BottomDockRenderState(
                                    tabColors = state.settings.tabColors,
                                    bottomBarUnifiedColorArgb = state.settings.bottomBarUnifiedColorArgb,
                                    hudBackgroundStyle = state.settings.hudBackgroundStyle,
                                    tabBackgroundAlpha = state.settings.tabBackgroundAlpha,
                                    bottomBarIconsScale = state.settings.bottomBarIconsScale,
                                    visibleDockTabs = state.settings.visibleDockTabs,
                                    deviceAppsCount = state.deviceApps.size,
                                    currentTrackTitle = state.music.currentTrack.title,
                                    oilRemainingPercent = oilRemainingPercent,
                                    engineTempC = state.telemetry.engineTempC,
                                    frontLeftTirePsi = state.telemetry.frontLeftTire.pressurePsi,
                                    isBluetoothConnected = state.connectivity.isBluetoothConnected,
                                    deviceApps = state.deviceApps,
                                    preferredNavigationAppPackage = state.settings.preferredNavigationAppPackage
                                )
                            }

                            BottomCarbonDock(
                                currentDestination = currentDestination,
                                dockState = dockRenderState,
                                isShortScreen = isShortScreen,
                                isEditLayoutMode = isEditLayoutMode,
                                availableWidthDp = (scaledMaxWidth - state.settings.leftDockSafePaddingDp.dp).coerceAtLeast(240.dp),
                                onSelect = onDockSelectAction,
                                onLaunchExternalNavigation = onLaunchExternalNavigationAction,
                                onSelectPreferredNavApp = viewModel::setPreferredNavigationAppPackage,
                                onOpenLayoutEditor = onOpenLayoutEditorAction,
                                onMoveDockTab = viewModel::moveDockTab,
                                onMoveDockTabToIndex = viewModel::moveDockTabToIndex,
                                onSwapDockTabs = viewModel::swapDockTabs,
                                onSetDockTabVisible = viewModel::setDockTabVisible,
                                onAddDockAppShortcut = viewModel::addDockAppShortcut,
                                onReplaceDockItemWithApp = viewModel::replaceDockItemWithApp
                            )
                        }

                        val activeAccent = LocalCockpitAccent.current
                        val miniMapGlassColor = resolveHudGlassColor(
                            style = state.settings.hudBackgroundStyle,
                            accent = activeAccent,
                            alpha = state.settings.hudBackgroundAlpha
                        )
                        val preferredNavLabel = remember(
                            state.settings.preferredNavigationAppPackage,
                            state.deviceApps
                        ) {
                            com.example.data.apps.resolvePreferredNavigationDisplayName(
                                preferredPackage = state.settings.preferredNavigationAppPackage,
                                installedApps = state.deviceApps
                            )
                        }
                        AnimatedVisibility(
                            visible = showMiniMapOverlay,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 62.dp, start = 10.dp, end = 10.dp)
                        ) {
                            FloatingMiniMapOverlay(
                                telemetry = state.telemetry,
                                hasLocationPermission = state.hasLocationPermission,
                                isInternetConnected = state.connectivity.isInternetConnected,
                                surfaceColor = miniMapGlassColor,
                                maxStageWidthDp = (scaledMaxWidth - 20.dp).coerceAtLeast(300.dp),
                                maxStageHeightDp = (scaledMaxHeight - 116.dp).coerceAtLeast(280.dp),
                                widthFraction = state.settings.miniMapWidthFraction,
                                heightFraction = state.settings.miniMapHeightFraction,
                                autoLaunchGoogleMaps = state.settings.miniMapAutoLaunchGoogleMaps,
                                onResizeFractions = viewModel::setMiniMapSizeFractions,
                                onToggleAutoLaunchGoogleMaps = viewModel::setMiniMapAutoLaunchGoogleMaps,
                                onRequestLocationPermission = requestLocationPermissions,
                                onExpandFullMap = {
                                    showMiniMapOverlay = false
                                    currentDestination = CockpitDestination.NAVIGATION
                                },
                                onOpenGoogleMaps = { query, adjacent ->
                                    openPreferredNavigationApp(queryOverride = query, adjacentSplit = adjacent)
                                },
                                preferredNavAppLabel = preferredNavLabel,
                                onOpenNavAppPicker = { showNavAppPickerDialog = true },
                                roadHazards = roadHazardUi.hazards,
                                onDismiss = { showMiniMapOverlay = false }
                            )
                        }

                        if (showScreenDimensionsDialog) {
                            ScreenDimensionsDialog(
                                settings = state.settings,
                                metrics = metricsInfo,
                                onSelectMode = viewModel::setScreenDimensionMode,
                                onToggleAutoScale = viewModel::setAutoUiScale,
                                onManualScaleChange = viewModel::setManualUiScale,
                                onCarSplitChange = viewModel::setCarSplitRatio,
                                onMarginChange = viewModel::setScreenMarginDp,
                                onLeftDockSafePaddingChange = viewModel::setLeftDockSafePaddingDp,
                                onToggleTopBarAutoMode = viewModel::setTopBarAutoMode,
                                onSelectTopBarAlignment = viewModel::setTopBarIconsAlignment,
                                onTopBarScaleChange = viewModel::setTopBarIconsScale,
                                onResetAuto = viewModel::resetScreenDimensionsToAuto,
                                onDismiss = { showScreenDimensionsDialog = false }
                            )
                        }

                        if (showLayoutEditorDialog) {
                            CockpitLayoutEditorDialog(
                                settings = state.settings,
                                isEditLayoutMode = isEditLayoutMode,
                                onToggleEditLayoutMode = {
                                    isEditLayoutMode = it
                                    if (it) currentDestination = CockpitDestination.COCKPIT
                                },
                                onSetDockTabVisible = viewModel::setDockTabVisible,
                                onMoveDockTab = viewModel::moveDockTab,
                                onSetHomeWidgetVisible = viewModel::setHomeWidgetVisible,
                                onMoveHomeMiddleWidget = viewModel::moveHomeMiddleWidget,
                                onMoveHomeBottomTile = viewModel::moveHomeBottomTile,
                                onSetTopIconVisible = viewModel::setTopIconVisible,
                                onMoveTopIcon = viewModel::moveTopIcon,
                                onNavigate = {
                                    showMiniMapOverlay = false
                                    isEditLayoutMode = false
                                    customizationSection = CustomizationSection.ALL
                                    currentDestination = it
                                },
                                onResetLayout = viewModel::resetLayoutToDefault,
                                onDismiss = { showLayoutEditorDialog = false }
                            )
                        }

                        if (showObdDeviceDialog) {
                            Obd2DevicePickerDialog(
                                settings = state.settings,
                                obdSnapshot = state.obdSnapshot,
                                devices = state.obdDevices,
                                onScanDevices = {
                                    if (hasBluetoothPermissions()) {
                                        viewModel.scanObdDevices()
                                    } else {
                                        bluetoothPermissionLauncher.launch(bluetoothPermissions)
                                    }
                                },
                                onSelectDevice = viewModel::connectObdDevice,
                                onConnectWifi = viewModel::connectObdWifi,
                                onSelectAdapterType = viewModel::setObdAdapterType,
                                onToggleAutoConnect = viewModel::setObdAutoConnect,
                                onDisconnect = viewModel::disconnectObd,
                                onDismiss = { showObdDeviceDialog = false }
                            )
                        }

                        if (showVehicleSelectorDialog) {
                            val vehiclePackState by viewModel.vehiclePackUiState.collectAsStateWithLifecycle()
                            VehicleSelectorDialog(
                                settings = state.settings,
                                packUiState = vehiclePackState,
                                autoStartVinPipeline = autoStartVin360Pipeline,
                                currentDeviceId = resolvedDeviceIdentity.deviceId,
                                isOwnerAdmin = cloudGateState.isOwnerAdmin,
                                myVehicleRequests = myVehicleRequests,
                                adminVehicleRequests = adminVehicleRequests,
                                isSubmittingVehicleRequest = isSubmittingVehicleRequest,
                                vehicleRequestFeedbackAr = vehicleRequestFeedbackAr,
                                onRefreshFreeCatalogIndex = viewModel::refreshFreeVehicleCatalogIndex,
                                onInstallDeviceAssignedVehicle = { assignment, onInstalled ->
                                    viewModel.installDeviceAssignedVehiclePack(assignment, onInstalled)
                                },
                                onSubmitVehicleRequest = { reqModel, reqColor, reqVin ->
                                    val repo = vehicleRequestRepo
                                    if (repo == null) {
                                        vehicleRequestFeedbackAr = "يرجى التأكد من تسجيل الدخول بحساب Google لإرسال طلبك."
                                    } else {
                                        isSubmittingVehicleRequest = true
                                        vehicleRequestFeedbackAr = null
                                        authScope.launch {
                                            val result = repo.submitVehicleRequest(
                                                model = reqModel,
                                                color = reqColor,
                                                deviceId = resolvedDeviceIdentity.deviceId,
                                                vin = reqVin
                                            )
                                            isSubmittingVehicleRequest = false
                                            if (result.isSuccess) {
                                                vehicleRequestFeedbackAr =
                                                    "تم إرسال طلبك بنجاح ✓ تم إشعار المالك فوراً وستصل سيارتك (${reqModel.shortTitleAr}) تلقائياً على شاشتك فور تجهيزها."
                                                readyRuntime?.let { rt ->
                                                    authScope.launch(Dispatchers.IO) {
                                                        OwnerNotificationChannels.dispatchInstantCustomerRequestAlert(
                                                            firestore = rt.firestore,
                                                            eventType = "vehicle_request",
                                                            subject = "🚗 طلب سيارة 360° جديدة: ${reqModel.shortTitleAr}",
                                                            messageAr = buildString {
                                                                appendLine("🚗 طلب إضافة سيارة 360° جديدة في تطبيق car-theme")
                                                                appendLine("السيارة: ${reqModel.shortTitleAr} (${reqModel.fullEnglishDescriptor})")
                                                                appendLine("اللون المطلوب: ${reqColor.labelAr} (${reqColor.id})")
                                                                if (reqVin.isNotBlank()) {
                                                                    appendLine("رقم الهيكل (VIN): ${reqVin.trim()}")
                                                                }
                                                                appendLine("معرّف الجهاز: ${resolvedDeviceIdentity.deviceId}")
                                                                appendLine("الإصدار: ${com.example.BuildConfig.VERSION_NAME}")
                                                            }.trim(),
                                                            customerEmail = rt.auth.currentUser?.email.orEmpty(),
                                                            metadata = mapOf(
                                                                "modelId" to reqModel.id,
                                                                "make" to reqModel.makeEn,
                                                                "model" to reqModel.modelEn.ifBlank { reqModel.shortTitleAr },
                                                                "year" to reqModel.studioYear.toString(),
                                                                "color" to reqColor.id,
                                                                "vin" to reqVin.trim(),
                                                                "deviceId" to resolvedDeviceIdentity.deviceId
                                                            )
                                                        )
                                                    }
                                                }
                                            } else {
                                                vehicleRequestFeedbackAr = result.exceptionOrNull()?.localizedMessage
                                                    ?: "تعذر إرسال الطلب حالياً. تحقق من الإنترنت وحاول مجدداً."
                                            }
                                        }
                                    }
                                },
                                onAdminMarkRequestFulfilled = { req ->
                                    val repo = vehicleRequestRepo ?: return@VehicleSelectorDialog
                                    authScope.launch {
                                        val res = repo.updateRequestStatusAsAdmin(
                                            requestId = req.id,
                                            newStatus = "fulfilled",
                                            adminNote = "تم التجهيز والإضافة للمستودع وتخصيصها لشاشتك"
                                        )
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(
                                                context,
                                                if (res.isSuccess) "تم تحديد الطلب كمكتمل ✓" else "تعذر تحديث حالة الطلب",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                onAdminDeleteRequest = { req ->
                                    val repo = vehicleRequestRepo ?: return@VehicleSelectorDialog
                                    authScope.launch {
                                        repo.cancelMyPendingRequest(req.id)
                                    }
                                },
                                onDownloadVehiclePack = { modelId, colorId, forceRedownload ->
                                    viewModel.downloadOrGenerateVehiclePack(
                                        modelId = modelId,
                                        colorId = colorId,
                                        forceRedownload = forceRedownload,
                                        isActivatedUser = isUserActivated
                                    )
                                },
                                onDownloadVehiclePackForSpec = { spec, colorId, forceRedownload ->
                                    viewModel.downloadOrGenerateVehiclePackForSpec(
                                        model = spec,
                                        colorId = colorId,
                                        forceRedownload = forceRedownload,
                                        isActivatedUser = isUserActivated
                                    )
                                },
                                onEnhanceVehiclePackWithAi = { modelId, colorId ->
                                    viewModel.enhanceVehiclePackWithAi(
                                        modelId = modelId,
                                        colorId = colorId,
                                        isActivatedUser = isUserActivated
                                    )
                                },
                                onRestoreOriginalPack = viewModel::restoreOriginalVehiclePack,
                                onDeleteCachedPack = viewModel::deleteCachedVehiclePack,
                                onCancelPackTask = viewModel::cancelVehiclePackTask,
                                onClearPackStatus = {
                                    vehicleRequestFeedbackAr = null
                                    viewModel.clearVehiclePackStatus()
                                },
                                onDecodeVinAndMatch = viewModel::decodeVinForVehicleSelector,
                                onConfirmSelection = viewModel::setSelectedVehicleProfile,
                                onDismiss = {
                                    vehicleRequestFeedbackAr = null
                                    viewModel.clearVehiclePackStatus()
                                    autoStartVin360Pipeline = false
                                    showVehicleSelectorDialog = false
                                }
                            )
                        }

                        if (showNavAppPickerDialog) {
                            com.example.ui.components.NavigationAppPickerDialog(
                                currentPreferredPackage = state.settings.preferredNavigationAppPackage,
                                deviceApps = state.deviceApps,
                                onSelectNavigationApp = viewModel::setPreferredNavigationAppPackage,
                                onLaunchNow = {
                                    openPreferredNavigationApp(queryOverride = null, adjacentSplit = false)
                                },
                                onDismiss = { showNavAppPickerDialog = false }
                            )
                        }

                        AnimatedVisibility(
                            visible = cloudGateState.isOwnerAdmin &&
                                ownerTotalPendingCount > 0 &&
                                ownerTotalPendingCount > dismissedOwnerAlertCount &&
                                !showOwnerSecretaryDialog &&
                                !showVehicleSelectorDialog &&
                                !showSmartAdvisorDialog,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 56.dp, start = 14.dp, end = 14.dp)
                        ) {
                            OwnerHomeAlertBanner(
                                pendingVehicleCount = ownerPendingVehicleCount,
                                pendingSupportCount = ownerPendingSupportCount,
                                accentColor = LocalCockpitAccent.current.primary,
                                onOpenSecretary = { showOwnerSecretaryDialog = true },
                                onDismiss = { dismissedOwnerAlertCount = ownerTotalPendingCount }
                            )
                        }

                        if (showOwnerSecretaryDialog &&
                            cloudGateState.isOwnerAdmin &&
                            OwnerAiSecretaryEngine.isCurrentFirebaseUserVerifiedOwner()
                        ) {
                            OwnerAiSecretaryDialog(
                                accentColor = LocalCockpitAccent.current.primary,
                                vehicleRequests = adminVehicleRequests,
                                supportRequests = adminSupportRequests,
                                secretaryUiState = secretaryUiState,
                                channelsConfig = ownerChannelsConfig,
                                onAnalyzeWithGemini = {
                                    if (!OwnerAiSecretaryEngine.isCurrentFirebaseUserVerifiedOwner()) {
                                        secretaryUiState = OwnerSecretaryUiState.Error(
                                            "أدوات المالك محمية: يجب تسجيل الدخول بحساب المالك الموثّق في FirebaseAuth أولاً."
                                        )
                                        return@OwnerAiSecretaryDialog
                                    }
                                    secretaryUiState = OwnerSecretaryUiState.Analyzing(
                                        "جاري تحليل طلبات السيارات 360° وبلاغات الصيانة وفرز أهميتها بـ Gemini..."
                                    )
                                    authScope.launch {
                                        val result = OwnerAiSecretaryEngine.analyzePendingInbox(
                                            vehicleRequests = adminVehicleRequests,
                                            supportRequests = adminSupportRequests
                                        )
                                        result.onSuccess { brief ->
                                            secretaryUiState = OwnerSecretaryUiState.Ready(brief)
                                            // Persist AI-assigned priorities back onto matching open support tickets
                                            val repo = supportRequestRepo
                                            if (repo != null) {
                                                val openSupportIds = adminSupportRequests
                                                    .filter { it.isOpenForTriage }
                                                    .map { it.id }
                                                    .toSet()
                                                brief.prioritizedItems.forEach { item ->
                                                    item.relatedRequestIds
                                                        .filter { it in openSupportIds }
                                                        .forEach { ticketId ->
                                                            repo.updateSupportRequestAsAdmin(
                                                                requestId = ticketId,
                                                                aiPriority = item.priority.id
                                                            )
                                                        }
                                                }
                                            }
                                        }.onFailure { err ->
                                            secretaryUiState = OwnerSecretaryUiState.Error(
                                                err.localizedMessage ?: "تعذر إكمال التحليل بـ Gemini حالياً. أعد المحاولة."
                                            )
                                        }
                                    }
                                },
                                onMarkVehicleFulfilled = { req ->
                                    if (!OwnerAiSecretaryEngine.isCurrentFirebaseUserVerifiedOwner()) return@OwnerAiSecretaryDialog
                                    val repo = vehicleRequestRepo ?: return@OwnerAiSecretaryDialog
                                    authScope.launch {
                                        val res = repo.updateRequestStatusAsAdmin(
                                            requestId = req.id,
                                            newStatus = "fulfilled",
                                            adminNote = "تم التجهيز والإضافة للمستودع وتخصيصها لشاشتك"
                                        )
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(
                                                context,
                                                if (res.isSuccess) "تم تحديد طلب السيارة كمكتمل ✓" else "تعذر تحديث حالة الطلب",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                onDeleteVehicleRequest = { req ->
                                    if (!OwnerAiSecretaryEngine.isCurrentFirebaseUserVerifiedOwner()) return@OwnerAiSecretaryDialog
                                    val repo = vehicleRequestRepo ?: return@OwnerAiSecretaryDialog
                                    authScope.launch {
                                        repo.cancelMyPendingRequest(req.id)
                                    }
                                },
                                onUpdateSupportStatus = { ticket, newStatus, adminNote ->
                                    if (!OwnerAiSecretaryEngine.isCurrentFirebaseUserVerifiedOwner()) return@OwnerAiSecretaryDialog
                                    val repo = supportRequestRepo ?: return@OwnerAiSecretaryDialog
                                    authScope.launch {
                                        val res = repo.updateSupportRequestAsAdmin(
                                            requestId = ticket.id,
                                            newStatus = newStatus,
                                            adminNote = adminNote
                                        )
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(
                                                context,
                                                if (res.isSuccess) "تم تحديث حالة البلاغ ✓" else "تعذر تحديث البلاغ",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                onDeleteSupportRequest = { ticket ->
                                    if (!OwnerAiSecretaryEngine.isCurrentFirebaseUserVerifiedOwner()) return@OwnerAiSecretaryDialog
                                    val repo = supportRequestRepo ?: return@OwnerAiSecretaryDialog
                                    authScope.launch {
                                        repo.deleteSupportRequest(ticket.id)
                                    }
                                },
                                onSaveChannelsConfig = { updated ->
                                    if (!OwnerAiSecretaryEngine.isCurrentFirebaseUserVerifiedOwner()) return@OwnerAiSecretaryDialog
                                    val saved = OwnerNotificationChannels.saveConfig(context, updated)
                                    ownerChannelsConfig = saved
                                    val fs = readyRuntime?.firestore
                                    if (cloudGateState.isOwnerAdmin && fs != null) {
                                        authScope.launch {
                                            val syncRes = OwnerNotificationChannels.saveCloudAlertRoutingAsOwner(
                                                firestore = fs,
                                                routing = CloudOwnerAlertRouting(
                                                    autoEmailEnabled = saved.autoEmailEnabled,
                                                    ownerEmail = saved.ownerEmail,
                                                    webhookUrl = saved.cloudWebhookUrl
                                                )
                                            )
                                            if (syncRes.isFailure) {
                                                withContext(Dispatchers.Main) {
                                                    Toast.makeText(
                                                        context,
                                                        syncRes.exceptionOrNull()?.localizedMessage
                                                            ?: "تعذرت مزامنة الإعدادات السحابية حالياً",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                    }
                                },
                                onDismiss = { showOwnerSecretaryDialog = false }
                            )
                        }

                        AnimatedVisibility(
                            visible = showDailyVinReminderBanner &&
                                state.settings.vehicleVin.isBlank() &&
                                !showVinEntryDialog &&
                                !showSmartAdvisorDialog &&
                                !(cloudGateState.isOwnerAdmin && ownerTotalPendingCount > dismissedOwnerAlertCount && ownerTotalPendingCount > 0),
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 60.dp, start = 14.dp, end = 14.dp)
                        ) {
                            DailyVinReminderBanner(
                                onEnterVinClick = {
                                    showDailyVinReminderBanner = false
                                    isVinFirstTimeModal = false
                                    showVinEntryDialog = true
                                },
                                onDismiss = {
                                    showDailyVinReminderBanner = false
                                    viewModel.markVinDailyReminderShown()
                                }
                            )
                        }

                        if (showVinEntryDialog) {
                            VinEntryOptionalDialog(
                                settings = state.settings,
                                obdSnapshot = state.obdSnapshot,
                                isDecodingVin = advisorUiState.isDecodingVin,
                                decodedProfile = advisorUiState.decodedVinProfile,
                                isFirstTimePrompt = isVinFirstTimeModal,
                                onVinTextChanged = { vin, byObd ->
                                    smartAdvisorViewModel.decodeVinOnline(vin, byObd)
                                },
                                onOpenObdPicker = {
                                    showVinEntryDialog = false
                                    openObdPickerWithPermission()
                                },
                                onSaveAndBuild360 = { vin, make, model, year, engine, verifiedByObd ->
                                    viewModel.saveVehicleVinProfile(
                                        vin = vin,
                                        make = make,
                                        model = model,
                                        year = year,
                                        engine = engine,
                                        verifiedByObd = verifiedByObd
                                    )
                                    showVinEntryDialog = false
                                    showDailyVinReminderBanner = false
                                    autoStartVin360Pipeline = true
                                    showVehicleSelectorDialog = true
                                },
                                onSaveProfile = { vin, make, model, year, engine, verifiedByObd ->
                                    viewModel.saveVehicleVinProfile(
                                        vin = vin,
                                        make = make,
                                        model = model,
                                        year = year,
                                        engine = engine,
                                        verifiedByObd = verifiedByObd
                                    )
                                    showVinEntryDialog = false
                                    showDailyVinReminderBanner = false
                                    showSmartAdvisorDialog = true
                                    val updatedCtx = buildAdvisorContext().copy(
                                        vin = vin,
                                        make = make,
                                        model = model,
                                        modelYear = year,
                                        engine = engine,
                                        verifiedByObd = verifiedByObd
                                    )
                                    smartAdvisorViewModel.analyzeVehicle(
                                        contextData = updatedCtx,
                                        isActivatedUser = isUserActivated,
                                        onPersistReportJson = viewModel::saveSmartAdvisorCachedReportJson
                                    )
                                },
                                onDismiss = {
                                    showVinEntryDialog = false
                                    viewModel.markVinInitialPromptDismissed()
                                }
                            )
                        }

                        if (showSmartAdvisorDialog) {
                            val overdueMaintenanceCount = remember(state.maintenanceCards) {
                                state.maintenanceCards.count {
                                    it.statusLevel == MaintenanceStatusLevel.CRITICAL
                                }
                            }
                            SmartVehicleAdvisorDialog(
                                settings = state.settings,
                                obdSnapshot = state.obdSnapshot,
                                advisorState = advisorUiState,
                                overdueMaintenanceCount = overdueMaintenanceCount,
                                onEditVinClick = {
                                    showSmartAdvisorDialog = false
                                    isVinFirstTimeModal = false
                                    showVinEntryDialog = true
                                },
                                onOpenObdPicker = {
                                    showSmartAdvisorDialog = false
                                    openObdPickerWithPermission()
                                },
                                onRefreshSpecsReport = {
                                    smartAdvisorViewModel.analyzeVehicle(
                                        contextData = buildAdvisorContext(),
                                        isActivatedUser = isUserActivated,
                                        onPersistReportJson = viewModel::saveSmartAdvisorCachedReportJson
                                    )
                                },
                                onAskQuestion = { question ->
                                    smartAdvisorViewModel.askQuestion(
                                        question = question,
                                        contextData = buildAdvisorContext(),
                                        isActivatedUser = isUserActivated
                                    )
                                },
                                onClearChat = smartAdvisorViewModel::clearChat,
                                onDismiss = { showSmartAdvisorDialog = false }
                            )
                        }

                        // Approaching Personal Road Hazard Live Countdown Banner
                        RoadHazardApproachingBanner(
                            alert = roadHazardUi.activeAlert,
                            onDeleteFixed = viewModel::deleteRoadHazard,
                            onDismiss = viewModel::dismissActiveHazardAlert,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 60.dp, start = 14.dp, end = 14.dp)
                        )

                        // Brief Confirmation Toast for Hazard Save / Delete / Import
                        RoadHazardStatusToastBanner(
                            messageAr = roadHazardUi.statusMessageAr,
                            onDismiss = viewModel::consumeRoadHazardStatusMessage,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(
                                    top = if (roadHazardUi.activeAlert != null) 142.dp else 62.dp,
                                    start = 16.dp,
                                    end = 16.dp
                                )
                        )

                        // 5-Second Zero-Distraction Quick-Save Hazard Overlay
                        RoadHazardQuickSaveOverlay(
                            pending = roadHazardUi.pendingQuickCapture,
                            onSelectType = { type, radarLimit, bothDir ->
                                viewModel.commitQuickHazardCapture(
                                    type = type,
                                    radarSpeedLimitKmh = radarLimit,
                                    bothDirectionsOverride = bothDir
                                )
                            },
                            onRadarStepOpened = viewModel::extendQuickHazardCaptureForRadarLimit,
                            onCancel = viewModel::cancelQuickHazardCapture,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 86.dp, start = 14.dp, end = 14.dp)
                        )

                        // Optional Accelerometer Bump/Pothole Auto-Detect Prompt
                        if (roadHazardUi.pendingQuickCapture == null) {
                            RoadShockAutoPromptBanner(
                                prompt = roadHazardUi.shockPrompt,
                                onSaveType = viewModel::confirmShockPromptSave,
                                onDismiss = viewModel::dismissShockPrompt,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 86.dp, start = 14.dp, end = 14.dp)
                            )
                        }

                        if (showRoadHazardManagerDialog) {
                            RoadHazardManagerDialog(
                                hazards = roadHazardUi.hazards,
                                onQuickSaveNow = viewModel::triggerQuickHazardCapture,
                                onUpdateHazard = viewModel::updateRoadHazard,
                                onDeleteHazard = viewModel::deleteRoadHazard,
                                onExportSharePack = exportAndShareRoadHazards,
                                onImportPack = launchImportRoadHazards,
                                onDismiss = { showRoadHazardManagerDialog = false }
                            )
                        }

                        if (showOnboardingWelcomeDialog) {
                            OnboardingWelcomePromptDialog(
                                onStartInteractiveTour = { enableHelpModeAfter ->
                                    showOnboardingWelcomeDialog = false
                                    viewModel.setOnboardingTourCompleted(true)
                                    if (enableHelpModeAfter) {
                                        viewModel.setInteractiveHelpModeEnabled(true)
                                    }
                                    activeTourStepIndex = 0
                                },
                                onSkipTour = { enableHelpMode ->
                                    showOnboardingWelcomeDialog = false
                                    viewModel.setOnboardingTourCompleted(true)
                                    if (enableHelpMode) {
                                        viewModel.setInteractiveHelpModeEnabled(true)
                                    }
                                }
                            )
                        }

                        val currentTourIdx = activeTourStepIndex
                        if (currentTourIdx != null) {
                            InteractiveGuidedTourOverlay(
                                stepIndex = currentTourIdx,
                                steps = InteractiveAppGuideCatalog.tourSteps,
                                onPrevious = {
                                    activeTourStepIndex = (currentTourIdx - 1).coerceAtLeast(0)
                                },
                                onNext = {
                                    val next = currentTourIdx + 1
                                    if (next < InteractiveAppGuideCatalog.tourSteps.size) {
                                        activeTourStepIndex = next
                                    } else {
                                        activeTourStepIndex = null
                                        viewModel.setOnboardingTourCompleted(true)
                                        currentDestination = CockpitDestination.COCKPIT
                                    }
                                },
                                onFinish = { keepHelpMode ->
                                    activeTourStepIndex = null
                                    viewModel.setOnboardingTourCompleted(true)
                                    if (keepHelpMode) {
                                        viewModel.setInteractiveHelpModeEnabled(true)
                                    }
                                    currentDestination = CockpitDestination.COCKPIT
                                },
                                onDismiss = {
                                    activeTourStepIndex = null
                                    viewModel.setOnboardingTourCompleted(true)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (showHelpControlDialog) {
                            InteractiveHelpControlDialog(
                                isHelpModeEnabled = state.settings.interactiveHelpModeEnabled,
                                onToggleHelpMode = viewModel::setInteractiveHelpModeEnabled,
                                onStartFullTour = {
                                    viewModel.setOnboardingTourCompleted(true)
                                    activeTourStepIndex = 0
                                },
                                onDismiss = { showHelpControlDialog = false }
                            )
                        }
                    }
                }

                if (state.settings.eyeComfortLevel > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFFF9800).copy(alpha = state.settings.eyeComfortLevel * 0.14f))
                    )
                }

                if (state.deviceLicense.isLocked) {
                    DeviceActivationGateOverlay(
                        licenseState = state.deviceLicense,
                        appUpdateState = state.appUpdate.checkState,
                        apkInstallState = state.appUpdate.installState,
                        feedbackErrorAr = state.licenseFeedbackErrorAr,
                        onSubmitActivationCode = viewModel::activateDeviceWithCode,
                        onCheckAndInstallUpdate = {
                            viewModel.triggerOneTapAppUpdate(
                                preferredUrl = null,
                                checkFirstIfNeeded = true
                            )
                        }
                    )
                }
            }
                    }
                }
            }
            }
        }
    }
}
