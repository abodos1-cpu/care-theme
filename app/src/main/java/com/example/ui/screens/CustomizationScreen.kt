package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.CockpitFontFamilyPreset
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
import com.example.data.preferences.resolveHudGlassColor
import com.example.data.security.CloudActivationCode
import com.example.data.security.CloudDeviceLicense
import com.example.data.security.CloudGateUiState
import com.example.data.security.CloudUiState
import com.example.data.security.DeviceLicenseUiState
import com.example.data.support.SupportRequestCategory
import com.example.data.support.SupportRequestRecord
import com.example.data.telemetry.ObdAdapterType
import com.example.data.telemetry.ObdLiveSnapshot
import com.example.data.update.ApkDownloadResult
import com.example.data.update.ApkInstallUiState
import com.example.data.update.UpdateCheckState
import com.example.ui.CockpitDestination
import com.example.ui.components.AdminLicenseManagerCard
import com.example.ui.components.AppUpdateCard
import com.example.ui.components.CloudProtectionSettingsCard
import com.example.ui.components.CockpitLayoutEditorContent
import com.example.ui.components.CustomerSupportMaintenanceCard
import com.example.ui.components.DeviceProtectionCard
import com.example.ui.components.LauncherUtils
import com.example.ui.components.Obd2ConnectionCard
import com.example.ui.components.OwnerAiSecretaryLauncherCard
import com.example.ui.components.ScreenDimensionsControlsBody
import com.example.ui.components.ScreenMetricsInfo
import com.example.ui.theme.CockpitAccentTheme
import com.example.ui.theme.CockpitBackgroundScene
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ReadyThemePreset
import com.example.ui.theme.ReadyThemePresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CustomizationSection {
    ALL,
    THEMES
}

@Composable
fun CustomizationScreen(
    settings: CockpitSettings,
    screenMetrics: ScreenMetricsInfo,
    selectedSection: CustomizationSection = CustomizationSection.ALL,
    onSelectSection: (CustomizationSection) -> Unit = {},
    isEditLayoutMode: Boolean,
    onToggleEditLayoutMode: (Boolean) -> Unit,
    onSetDockTabVisible: (String, Boolean) -> Unit,
    onMoveDockTab: (String, Int) -> Unit,
    onSetHomeWidgetVisible: (String, Boolean) -> Unit,
    onMoveHomeMiddleWidget: (String, Int) -> Unit = { _, _ -> },
    onMoveHomeBottomTile: (String, Int) -> Unit = { _, _ -> },
    onSetTopIconVisible: (String, Boolean) -> Unit,
    onMoveTopIcon: (String, Int) -> Unit = { _, _ -> },
    onResetLayoutToDefault: () -> Unit,
    onNavigate: (CockpitDestination) -> Unit,
    onTripScaleChange: (Float) -> Unit,
    onToggleTripBackgroundTracking: (Boolean) -> Unit = {},
    onResetAllTrips: () -> Unit,
    onApplyReadyThemePreset: (ReadyThemePreset) -> Unit,
    onSelectBackgroundScene: (CockpitBackgroundScene) -> Unit = {},
    onSelectAccentTheme: (CockpitAccentTheme) -> Unit,
    onSetTabColor: (String, Color) -> Unit,
    onSetAllTabsColor: (Color) -> Unit,
    onSetCustomAccentColor: (Color?) -> Unit = {},
    onSetTopIconsColor: (Color?) -> Unit = {},
    onSetMiddleIconsColor: (Color?) -> Unit = {},
    onSetBottomBarUnifiedColor: (Color?) -> Unit = {},
    onSetUnifiedAllColors: (Color) -> Unit = {},
    onResetCustomColorsToDefault: () -> Unit = {},
    onHudBackgroundStyleChange: (HudBackgroundStyle) -> Unit,
    onAllTransparencyChange: (Float) -> Unit,
    onHudBackgroundAlphaChange: (Float) -> Unit,
    onTabBackgroundAlphaChange: (Float) -> Unit,
    onCompassScaleChange: (Float) -> Unit,
    onUpdateVehicleName: (String) -> Unit,
    onOpenVehicleSelector: () -> Unit = {},
    onOpenSmartAdvisor: () -> Unit = {},
    onOpenVinDialog: () -> Unit = {},
    onSmartAdvisorScaleChange: (Float) -> Unit = {},
    onResetSmartAdvisorPosition: () -> Unit = {},
    onSelectSpeedometerStyle: (SpeedometerStyle) -> Unit,
    onSelectSpeedometerSize: (SpeedometerSize) -> Unit,
    onSpeedometerCustomScaleChange: (Float) -> Unit,
    onSelectSpeedometerBarColor: (SpeedometerBarColorPreset) -> Unit = {},
    onSelectWeatherIconStyle: (WeatherIconStyle) -> Unit = {},
    onSelectWeatherScreenEffectStyle: (WeatherScreenEffectStyle) -> Unit = {},
    onSelectWeatherEffectPreviewMode: (WeatherEffectPreviewMode) -> Unit = {},
    onSelectScreenMode: (ScreenDimensionMode) -> Unit,
    onToggleAutoUiScale: (Boolean) -> Unit,
    onManualUiScaleChange: (Float) -> Unit,
    onCarSplitRatioChange: (Float) -> Unit,
    onScreenMarginChange: (Int) -> Unit,
    onLeftDockSafePaddingChange: (Int) -> Unit = {},
    onToggleTopBarAutoMode: (Boolean) -> Unit,
    onSelectTopBarAlignment: (TopIconsAlignment) -> Unit,
    onTopBarScaleChange: (Float) -> Unit,
    onMiddleBarScaleChange: (Float) -> Unit = {},
    onBottomBarScaleChange: (Float) -> Unit = {},
    onAllBarsScaleChange: (Float) -> Unit = {},
    onResetBarsScaleToDefault: () -> Unit = {},
    onResetScreenDimensionsAuto: () -> Unit,
    onSelectFontFamily: (CockpitFontFamilyPreset) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onToggleBoldText: (Boolean) -> Unit,
    onSelectFontColor: (CockpitTextColorPreset) -> Unit,
    onEyeComfortChange: (Float) -> Unit,
    onPressureUnitChange: (TirePressureUnit) -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onToggleGpsAutoSpeedLimit: (Boolean) -> Unit,
    onToggleSpeedAlertSound: (Boolean) -> Unit,
    onEngineTempWarningChange: (Int) -> Unit = {},
    onGearboxTempWarningChange: (Int) -> Unit = {},
    onTirePressureAlertPsiChange: (Int) -> Unit = {},
    onToggleTireTest: () -> Unit = {},
    obdSnapshot: ObdLiveSnapshot = ObdLiveSnapshot(),
    onToggleObdAutoConnect: (Boolean) -> Unit = {},
    onSelectObdAdapterType: (ObdAdapterType) -> Unit = {},
    onOpenObdDevicePicker: () -> Unit = {},
    onAutoConnectObdNow: () -> Unit = {},
    onDisconnectObd: () -> Unit = {},
    appUpdateState: UpdateCheckState = UpdateCheckState.Idle,
    apkInstallState: ApkInstallUiState = ApkInstallUiState.Idle,
    onCheckAndInstallOneTap: () -> Unit = {},
    onCheckUpdatesOnly: () -> Unit = {},
    onDirectDownloadUpdate: (String?) -> Unit = {},
    onInstallUpdateFallback: (ApkDownloadResult.ReadyToInstall) -> Unit = {},
    deviceLicenseState: DeviceLicenseUiState = DeviceLicenseUiState(),
    onClaimLocalDeviceBinding: () -> Unit = {},
    onResetLocalDeviceBinding: () -> Unit = {},
    cloudGateState: CloudGateUiState = CloudGateUiState(),
    adminGeneratedCodes: List<String> = emptyList(),
    adminCodesState: CloudUiState<List<CloudActivationCode>> = CloudUiState.Success(emptyList()),
    adminLicensesState: CloudUiState<List<CloudDeviceLicense>> = CloudUiState.Success(emptyList()),
    onGenerateAdminCodes: (Int, String) -> Unit = { _, _ -> },
    onGrantImmediateTransfer: (String) -> Unit = {},
    onToggleLicenseStatus: (String, String) -> Unit = { _, _ -> },
    onSignOutCloud: () -> Unit = {},
    roadHazardCount: Int = 0,
    hasShockHardwareSensor: Boolean = false,
    onToggleRoadHazardAlerts: (Boolean) -> Unit = {},
    onToggleRoadHazardVoice: (Boolean) -> Unit = {},
    onToggleRoadHazardBackOffset: (Boolean) -> Unit = {},
    onToggleRoadHazardShockDetection: (Boolean) -> Unit = {},
    onRoadHazardScaleChange: (Float) -> Unit = {},
    onResetRoadHazardPosition: () -> Unit = {},
    onOpenRoadHazardManager: () -> Unit = {},
    onExportRoadHazardsPack: () -> Unit = {},
    onImportRoadHazardsPack: () -> Unit = {},
    isInteractiveHelpModeEnabled: Boolean = false,
    onOpenHelpCenter: () -> Unit = {},
    onActiveMainTabChanged: (SettingsMainTab) -> Unit = {},
    mySupportRequests: List<SupportRequestRecord> = emptyList(),
    isSubmittingSupportRequest: Boolean = false,
    supportRequestFeedbackAr: String? = null,
    onSubmitSupportRequest: (SupportRequestCategory, String, String) -> Unit = { _, _, _ -> },
    onDeleteMySupportRequest: (SupportRequestRecord) -> Unit = {},
    onClearSupportRequestFeedback: () -> Unit = {},
    ownerPendingVehicleCount: Int = 0,
    ownerPendingSupportCount: Int = 0,
    isOwnerTelegramConfigured: Boolean = false,
    onOpenOwnerSecretary: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current
    val cardGlassColor = resolveHudGlassColor(
        style = settings.hudBackgroundStyle,
        accent = accent,
        alpha = (settings.hudBackgroundAlpha + 0.44f).coerceIn(0.45f, 0.88f)
    )

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeMainTab by rememberSaveable {
        mutableStateOf(
            if (selectedSection == CustomizationSection.THEMES) {
                SettingsMainTab.THEMES_WALLPAPERS
            } else {
                SettingsMainTab.VEHICLE_SMART
            }
        )
    }
    val rememberedSubTabs = remember {
        mutableStateMapOf<SettingsMainTab, SettingsSubTab>().apply {
            SettingsMainTab.entries.forEach { tab ->
                put(tab, tab.subTabs().first())
            }
        }
    }
    val activeSubTab = rememberedSubTabs[activeMainTab] ?: activeMainTab.subTabs().first()

    // Sync external direct shortcut to Themes tab
    LaunchedEffect(selectedSection) {
        if (selectedSection == CustomizationSection.THEMES) {
            searchQuery = ""
            activeMainTab = SettingsMainTab.THEMES_WALLPAPERS
            rememberedSubTabs[SettingsMainTab.THEMES_WALLPAPERS] = SettingsSubTab.THEMES_PACKS
        }
    }

    val searchResults by remember(searchQuery) {
        derivedStateOf { SettingsSearchCatalog.search(searchQuery) }
    }

    var selectedTabRoute by remember { mutableStateOf(CockpitDestination.APPS.route) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var draftVehicleName by remember(settings.vehicleName) { mutableStateOf(settings.vehicleName) }

    val editableTabs = remember {
        listOf(
            CockpitDestination.APPS to "التطبيقات",
            CockpitDestination.NAVIGATION to "الخرائط",
            CockpitDestination.MEDIA to "القرآن",
            CockpitDestination.MAINTENANCE to "الصيانة",
            CockpitDestination.VEHICLE to "السيارة",
            CockpitDestination.CUSTOMIZE to "الإعدادات",
            CockpitDestination.PHONE to "الاتصال"
        )
    }
    val sceneRows = remember { CockpitBackgroundScene.entries.chunked(3) }
    val isDefaultLauncher by produceState(initialValue = false, context) {
        value = withContext(Dispatchers.IO) {
            LauncherUtils.isDefaultHomeLauncher(context)
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeMainTab, activeSubTab, searchQuery) {
        listState.scrollToItem(0)
    }
    LaunchedEffect(activeMainTab) {
        onActiveMainTabChanged(activeMainTab)
        if (activeMainTab == SettingsMainTab.LAUNCHER_UPDATES && appUpdateState is UpdateCheckState.Idle) {
            onCheckUpdatesOnly()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("customization_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pinned Search Bar + Help Button + Level-1 Main Tabs + Level-2 Sub-Tabs
        SettingsNavigationHeader(
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            activeMainTab = activeMainTab,
            activeSubTab = activeSubTab,
            cardGlassColor = cardGlassColor,
            hasUpdateAvailable = appUpdateState is UpdateCheckState.UpdateAvailable,
            isInteractiveHelpModeEnabled = isInteractiveHelpModeEnabled,
            onOpenHelpCenter = onOpenHelpCenter,
            onSelectMainTab = { tab ->
                activeMainTab = tab
                onSelectSection(
                    if (tab == SettingsMainTab.THEMES_WALLPAPERS) {
                        CustomizationSection.THEMES
                    } else {
                        CustomizationSection.ALL
                    }
                )
            },
            onSelectSubTab = { subTab ->
                rememberedSubTabs[activeMainTab] = subTab
            }
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("settings_content_list"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (searchQuery.isNotBlank()) {
                if (searchResults.isEmpty()) {
                    item(key = "search_empty") {
                        SettingsSearchEmptyStateCard(
                            query = searchQuery,
                            cardGlassColor = cardGlassColor,
                            onClearSearch = { searchQuery = "" }
                        )
                    }
                } else {
                    items(searchResults, key = { "search_${it.id}" }) { entry ->
                        SettingsSearchResultCard(
                            entry = entry,
                            cardGlassColor = cardGlassColor,
                            onJumpToEntry = { chosen ->
                                searchQuery = ""
                                activeMainTab = chosen.mainTab
                                rememberedSubTabs[chosen.mainTab] = chosen.subTab
                                onSelectSection(
                                    if (chosen.mainTab == SettingsMainTab.THEMES_WALLPAPERS) {
                                        CustomizationSection.THEMES
                                    } else {
                                        CustomizationSection.ALL
                                    }
                                )
                            }
                        )
                    }
                }
            } else {
                when (activeSubTab) {
                    // ==================== 1. السيارة والذكي ====================
                    SettingsSubTab.VEHICLE_IDENTITY -> {
                        item(key = "vehicle_hero_banner") {
                            VehicleIdentityHeroCard(
                                settings = settings,
                                onEditNameClick = {
                                    draftVehicleName = settings.vehicleName
                                    showEditNameDialog = true
                                },
                                onOpenVehicleSelector = onOpenVehicleSelector
                            )
                        }
                    }

                    SettingsSubTab.SMART_ADVISOR_VIN -> {
                        item(key = "smart_advisor_vin_card") {
                            SmartAdvisorAndVinSettingsCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                isObdConnected = obdSnapshot.isConnected,
                                onOpenSmartAdvisor = onOpenSmartAdvisor,
                                onOpenVinDialog = onOpenVinDialog,
                                onSmartAdvisorScaleChange = onSmartAdvisorScaleChange,
                                onToggleSmartAdvisorVisible = { visible ->
                                    onSetHomeWidgetVisible("smart_advisor", visible)
                                },
                                onResetSmartAdvisorPosition = onResetSmartAdvisorPosition
                            )
                        }
                    }

                    SettingsSubTab.OBD2_CONNECTION -> {
                        item(key = "obd2_connection_card") {
                            Obd2ConnectionCard(
                                settings = settings,
                                obdSnapshot = obdSnapshot,
                                onToggleAutoConnect = onToggleObdAutoConnect,
                                onSelectAdapterType = onSelectObdAdapterType,
                                onOpenDevicePicker = onOpenObdDevicePicker,
                                onAutoConnectNow = onAutoConnectObdNow,
                                onDisconnect = onDisconnectObd
                            )
                        }
                    }

                    // ==================== 2. الثيمات والخلفيات ====================
                    SettingsSubTab.THEMES_PACKS -> {
                        item(key = "themes_presets_header") {
                            ThemesPresetsHeaderCard(cardGlassColor = cardGlassColor)
                        }
                        items(ReadyThemePresets.presets, key = { "preset_${it.id}" }) { preset ->
                            ThemePresetItemRow(
                                preset = preset,
                                settings = settings,
                                onApplyReadyThemePreset = onApplyReadyThemePreset
                            )
                        }
                    }

                    SettingsSubTab.WALLPAPERS -> {
                        item(key = "background_scenes_header") {
                            BackgroundWallpapersHeaderCard(cardGlassColor = cardGlassColor)
                        }
                        itemsIndexed(sceneRows, key = { idx, _ -> "scene_row_$idx" }) { _, rowScenes ->
                            BackgroundWallpapersRow(
                                rowScenes = rowScenes,
                                activeScene = settings.backgroundScene,
                                onSelectBackgroundScene = onSelectBackgroundScene
                            )
                        }
                    }

                    SettingsSubTab.GLASS_ACCENT -> {
                        item(key = "transparency_card") {
                            TransparencyAndGlassCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                onAllTransparencyChange = onAllTransparencyChange,
                                onHudBackgroundAlphaChange = onHudBackgroundAlphaChange,
                                onTabBackgroundAlphaChange = onTabBackgroundAlphaChange,
                                onHudBackgroundStyleChange = onHudBackgroundStyleChange
                            )
                        }
                        item(key = "accent_theme_card") {
                            GeneralAccentThemeCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                onSelectAccentTheme = onSelectAccentTheme
                            )
                        }
                    }

                    // ==================== 3. الألوان والخطوط ====================
                    SettingsSubTab.BARS_COLORS -> {
                        item(key = "unified_theme_colors_card") {
                            UnifiedThemeAndBarsColorCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                onSetCustomAccentColor = onSetCustomAccentColor,
                                onSetTopIconsColor = onSetTopIconsColor,
                                onSetMiddleIconsColor = onSetMiddleIconsColor,
                                onSetBottomBarUnifiedColor = onSetBottomBarUnifiedColor,
                                onSetUnifiedAllColors = onSetUnifiedAllColors,
                                onResetCustomColorsToDefault = onResetCustomColorsToDefault
                            )
                        }
                    }

                    SettingsSubTab.TAB_COLORS -> {
                        item(key = "tab_colors_card") {
                            IndividualTabColorsCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                selectedTabRoute = selectedTabRoute,
                                editableTabs = editableTabs,
                                onSelectTabRoute = { selectedTabRoute = it },
                                onSetTabColor = onSetTabColor,
                                onSetAllTabsColor = onSetAllTabsColor
                            )
                        }
                    }

                    SettingsSubTab.FONTS_TEXT -> {
                        item(key = "typography_card") {
                            TypographySettingsCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                onSelectFontFamily = onSelectFontFamily,
                                onFontScaleChange = onFontScaleChange,
                                onToggleBoldText = onToggleBoldText,
                                onSelectFontColor = onSelectFontColor
                            )
                        }
                    }

                    // ==================== 4. العدادات والطقس ====================
                    SettingsSubTab.SPEEDOMETER -> {
                        item(key = "speedometer_card") {
                            SpeedometerSettingsCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                onSpeedometerCustomScaleChange = onSpeedometerCustomScaleChange,
                                onSelectSpeedometerSize = onSelectSpeedometerSize,
                                onSelectSpeedometerStyle = onSelectSpeedometerStyle,
                                onSelectSpeedometerBarColor = onSelectSpeedometerBarColor
                            )
                        }
                    }

                    SettingsSubTab.COMPASS_TRIP -> {
                        item(key = "compass_trip_card") {
                            CompassAndTripSettingsCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                onCompassScaleChange = onCompassScaleChange,
                                onTripScaleChange = onTripScaleChange,
                                onResetAllTrips = onResetAllTrips,
                                onToggleTripBackgroundTracking = onToggleTripBackgroundTracking
                            )
                        }
                    }

                    SettingsSubTab.WEATHER_FX -> {
                        item(key = "weather_visuals_card") {
                            WeatherVisualsSettingsCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                onSelectWeatherIconStyle = onSelectWeatherIconStyle,
                                onSelectWeatherScreenEffectStyle = onSelectWeatherScreenEffectStyle,
                                onSelectWeatherEffectPreviewMode = onSelectWeatherEffectPreviewMode
                            )
                        }
                    }

                    // ==================== 5. الشاشة والترتيب ====================
                    SettingsSubTab.SCREEN_DIMENSIONS -> {
                        item(key = "screen_dimensions_card") {
                            Surface(
                                color = cardGlassColor,
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("screen_dimensions_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = accent.primary)
                                        Text(
                                            text = "أبعاد الشاشة وأيقونات الشريط العلوي",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = textColors.heading
                                        )
                                    }
                                    ScreenDimensionsControlsBody(
                                        settings = settings,
                                        metrics = screenMetrics,
                                        onSelectMode = onSelectScreenMode,
                                        onToggleAutoScale = onToggleAutoUiScale,
                                        onManualScaleChange = onManualUiScaleChange,
                                        onCarSplitChange = onCarSplitRatioChange,
                                        onMarginChange = onScreenMarginChange,
                                        onLeftDockSafePaddingChange = onLeftDockSafePaddingChange,
                                        onToggleTopBarAutoMode = onToggleTopBarAutoMode,
                                        onSelectTopBarAlignment = onSelectTopBarAlignment,
                                        onTopBarScaleChange = onTopBarScaleChange,
                                        onResetAuto = onResetScreenDimensionsAuto
                                    )
                                }
                            }
                        }
                    }

                    SettingsSubTab.ICON_SIZES -> {
                        item(key = "unified_bars_size_card") {
                            UnifiedBarsIconAndTabSizeCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                onTopBarScaleChange = onTopBarScaleChange,
                                onMiddleBarScaleChange = onMiddleBarScaleChange,
                                onBottomBarScaleChange = onBottomBarScaleChange,
                                onAllBarsScaleChange = onAllBarsScaleChange,
                                onResetBarsScaleToDefault = onResetBarsScaleToDefault
                            )
                        }
                    }

                    SettingsSubTab.LAYOUT_TABS -> {
                        item(key = "settings_layout_editor_card") {
                            Surface(
                                color = cardGlassColor,
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_layout_editor_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = accent.primary)
                                        Text(
                                            text = "تعديل التبويبات والأيقونات والتنقل السهل",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = textColors.heading
                                        )
                                    }
                                    CockpitLayoutEditorContent(
                                        settings = settings,
                                        isEditLayoutMode = isEditLayoutMode,
                                        onToggleEditLayoutMode = onToggleEditLayoutMode,
                                        onSetDockTabVisible = onSetDockTabVisible,
                                        onMoveDockTab = onMoveDockTab,
                                        onSetHomeWidgetVisible = onSetHomeWidgetVisible,
                                        onMoveHomeMiddleWidget = onMoveHomeMiddleWidget,
                                        onMoveHomeBottomTile = onMoveHomeBottomTile,
                                        onSetTopIconVisible = onSetTopIconVisible,
                                        onMoveTopIcon = onMoveTopIcon,
                                        onNavigate = onNavigate,
                                        onResetLayout = onResetLayoutToDefault
                                    )
                                }
                            }
                        }
                    }

                    // ==================== 6. التنبيهات والنظام ====================
                    SettingsSubTab.ROAD_HAZARDS -> {
                        item(key = "road_hazards_card") {
                            RoadHazardsSettingsCard(
                                settings = settings,
                                savedCount = roadHazardCount,
                                hasShockHardwareSensor = hasShockHardwareSensor,
                                cardGlassColor = cardGlassColor,
                                onToggleAlertsEnabled = onToggleRoadHazardAlerts,
                                onToggleVoiceEnabled = onToggleRoadHazardVoice,
                                onToggleBackOffsetEnabled = onToggleRoadHazardBackOffset,
                                onToggleShockDetectionEnabled = onToggleRoadHazardShockDetection,
                                onToggleHomeButtonVisible = { visible ->
                                    onSetHomeWidgetVisible("road_hazard_quick", visible)
                                },
                                onHomeButtonScaleChange = onRoadHazardScaleChange,
                                onResetHomeButtonPosition = onResetRoadHazardPosition,
                                onOpenHazardManager = onOpenRoadHazardManager,
                                onExportSharePack = onExportRoadHazardsPack,
                                onImportPack = onImportRoadHazardsPack
                            )
                        }
                    }

                    SettingsSubTab.SPEED_EYE_UNITS -> {
                        item(key = "alerts_units_card") {
                            SpeedEyeUnitsSettingsCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                onToggleGpsAutoSpeedLimit = onToggleGpsAutoSpeedLimit,
                                onToggleSpeedAlertSound = onToggleSpeedAlertSound,
                                onEyeComfortChange = onEyeComfortChange,
                                onSpeedLimitChange = onSpeedLimitChange,
                                onPressureUnitChange = onPressureUnitChange
                            )
                        }
                    }

                    SettingsSubTab.SAFETY_LIMITS -> {
                        item(key = "safety_thresholds_card") {
                            SafetyThresholdsSettingsCard(
                                settings = settings,
                                cardGlassColor = cardGlassColor,
                                onEngineTempWarningChange = onEngineTempWarningChange,
                                onGearboxTempWarningChange = onGearboxTempWarningChange,
                                onTirePressureAlertPsiChange = onTirePressureAlertPsiChange,
                                onToggleTireTest = onToggleTireTest
                            )
                        }
                    }

                    SettingsSubTab.LAUNCHER_UPDATES -> {
                        item(key = "home_launcher_card") {
                            HomeLauncherSettingsCard(
                                cardGlassColor = cardGlassColor,
                                isDefaultLauncher = isDefaultLauncher
                            )
                        }
                        item(key = "app_update_card") {
                            AppUpdateCard(
                                cardGlassColor = cardGlassColor,
                                updateState = appUpdateState,
                                installUiState = apkInstallState,
                                onCheckAndInstallOneTap = onCheckAndInstallOneTap,
                                onCheckOnly = onCheckUpdatesOnly,
                                onDirectDownloadAndInstall = onDirectDownloadUpdate,
                                onInstallViaFallback = onInstallUpdateFallback
                            )
                        }
                    }

                    SettingsSubTab.PROTECTION_LICENSE -> {
                        item(key = "device_protection_card") {
                            if (cloudGateState.userId.isNotBlank()) {
                                CloudProtectionSettingsCard(
                                    cardGlassColor = cardGlassColor,
                                    deviceId = deviceLicenseState.deviceId,
                                    signingPrefix = deviceLicenseState.signingPrefix,
                                    gateState = cloudGateState,
                                    onSignOut = onSignOutCloud
                                )
                            } else {
                                DeviceProtectionCard(
                                    cardGlassColor = cardGlassColor,
                                    licenseState = deviceLicenseState,
                                    onClaimLocalBinding = onClaimLocalDeviceBinding,
                                    onResetLocalBinding = onResetLocalDeviceBinding
                                )
                            }
                        }
                        item(key = "customer_support_maintenance_card") {
                            CustomerSupportMaintenanceCard(
                                cardGlassColor = cardGlassColor,
                                accentColor = accent.primary,
                                isSignedIn = cloudGateState.userId.isNotBlank(),
                                deviceId = deviceLicenseState.deviceId,
                                vehicleContext = settings.vehicleName.ifBlank { settings.selectedVehicleModelId },
                                appVersion = com.example.BuildConfig.VERSION_NAME,
                                myRequests = mySupportRequests,
                                isSubmitting = isSubmittingSupportRequest,
                                feedbackAr = supportRequestFeedbackAr,
                                onSubmitRequest = onSubmitSupportRequest,
                                onDeleteRequest = onDeleteMySupportRequest,
                                onClearFeedback = onClearSupportRequestFeedback
                            )
                        }
                        if (cloudGateState.isOwnerAdmin) {
                            item(key = "owner_secretary_launcher_card") {
                                OwnerAiSecretaryLauncherCard(
                                    cardGlassColor = cardGlassColor,
                                    accentColor = accent.primary,
                                    pendingVehicleCount = ownerPendingVehicleCount,
                                    pendingSupportCount = ownerPendingSupportCount,
                                    isTelegramConfigured = isOwnerTelegramConfigured,
                                    onOpenSecretary = onOpenOwnerSecretary
                                )
                            }
                            item(key = "admin_license_manager_card") {
                                AdminLicenseManagerCard(
                                    cardGlassColor = cardGlassColor,
                                    gateState = cloudGateState,
                                    generatedCodes = adminGeneratedCodes,
                                    codesState = adminCodesState,
                                    licensesState = adminLicensesState,
                                    onGenerateCodes = onGenerateAdminCodes,
                                    onGrantImmediateTransfer = onGrantImmediateTransfer,
                                    onToggleLicenseStatus = onToggleLicenseStatus
                                )
                            }
                        }
                    }
                }
            }

            item(key = "settings_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showEditNameDialog) {
        EditVehicleNameDialog(
            draftVehicleName = draftVehicleName,
            onDraftChange = { draftVehicleName = it },
            onDismiss = { showEditNameDialog = false },
            onSave = onUpdateVehicleName
        )
    }
}
