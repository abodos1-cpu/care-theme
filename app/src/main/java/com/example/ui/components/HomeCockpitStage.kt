package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.preferences.DEFAULT_HOME_BOTTOM_TILES_ORDER
import com.example.data.preferences.DEFAULT_HOME_MIDDLE_WIDGETS_ORDER
import com.example.data.preferences.HudBackgroundStyle
import com.example.data.preferences.SpeedometerBarColorPreset
import com.example.data.preferences.SpeedometerSize
import com.example.data.preferences.SpeedometerStyle
import com.example.data.preferences.WeatherEffectPreviewMode
import com.example.data.preferences.WeatherIconStyle
import com.example.data.preferences.WeatherScreenEffectStyle
import com.example.data.preferences.clampFreeWidgetOffsetFrac
import com.example.data.preferences.clampMiddleWidgetScale
import com.example.data.preferences.maxScaleForMiddleWidget
import com.example.data.preferences.normalizeOrderedKeys
import com.example.data.preferences.resolveDefaultMiddleWidgetPosition
import com.example.data.preferences.resolveHudGlassColor
import com.example.data.advisor.AdvisorHealthEngine
import com.example.data.advisor.AdvisorHealthLevel
import com.example.data.weather.WeatherUiState
import com.example.data.update.ApkDownloadResult
import com.example.data.update.ApkInstallUiState
import com.example.data.update.AppUpdateInstaller
import com.example.data.update.UpdateCheckState
import com.example.ui.AppUpdateUiBundle
import com.example.ui.CockpitDestination
import com.example.ui.CockpitUiState
import com.example.ui.MaintenanceReminderBanner
import com.example.ui.MaintenanceStatusLevel
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.LocalCockpitUiStyle
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.ThemeDecoratedIcon
import com.example.ui.theme.themeSurfaceDecorator
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HomeCockpitStage(
    state: CockpitUiState,
    isWide: Boolean,
    carSplitRatio: Float = 0.50f,
    isShortScreen: Boolean = false,
    isEditLayoutMode: Boolean = false,
    onEnterEditLayoutMode: () -> Unit = {},
    onExitEditLayoutMode: () -> Unit = {},
    onOpenLayoutEditor: () -> Unit = {},
    onResetLayoutToDefault: () -> Unit = {},
    onToggleHomeWidget: (String, Boolean) -> Unit = { _, _ -> },
    onMoveHomeMiddleWidget: (String, Int) -> Unit = { _, _ -> },
    onSwapHomeMiddleWidgets: (String, String) -> Unit = { _, _ -> },
    onSetHomeMiddleWidgetScale: (String, Float) -> Unit = { _, _ -> },
    onSetMiddleWidgetPosition: (String, Float, Float) -> Unit = { _, _, _ -> },
    onBringMiddleWidgetToFront: (String) -> Unit = {},
    onMoveHomeBottomTile: (String, Int) -> Unit = { _, _ -> },
    onSwapHomeBottomTiles: (String, String) -> Unit = { _, _ -> },
    onCycleSpeedometerStyle: () -> Unit,
    onSelectSpeedometerStyle: (SpeedometerStyle) -> Unit,
    onSelectSpeedometerSize: (SpeedometerSize) -> Unit,
    onSelectSpeedometerBarColor: (SpeedometerBarColorPreset) -> Unit = {},
    onSetSpeedometerScale: (Float) -> Unit,
    onSetTripScale: (Float) -> Unit,
    onToggleTripBackgroundTracking: (Boolean) -> Unit = {},
    onResetTripA: () -> Unit,
    onResetTripB: () -> Unit,
    onResetAllTrips: () -> Unit,
    onResetAllIncludingOdometer: () -> Unit,
    onSelectHudBackgroundStyle: (HudBackgroundStyle) -> Unit,
    onHudBackgroundAlphaChange: (Float) -> Unit,
    onCompassScaleChange: (Float) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onUpdateVehicleName: (String) -> Unit,
    onSetCarOrientation: (Float, Float) -> Unit = { _, _ -> },
    onSelectWeatherCity: (String) -> Unit = {},
    onRefreshWeather: () -> Unit = {},
    onSelectWeatherIconStyle: (WeatherIconStyle) -> Unit = {},
    onSelectWeatherScreenEffectStyle: (WeatherScreenEffectStyle) -> Unit = {},
    onSelectWeatherEffectPreviewMode: (WeatherEffectPreviewMode) -> Unit = {},
    onCycleStreetSpeedLimit: () -> Unit,
    onToggleGpsAutoSpeedLimit: (Boolean) -> Unit = {},
    onToggleSpeedAlertSound: (Boolean) -> Unit = {},
    onStopAlertTone: () -> Unit = {},
    onDismissAlerts: () -> Unit = {},
    onDismissTireAlert: () -> Unit = {},
    onTriggerOneTapUpdate: (String?) -> Unit = {},
    onInstallUpdateFallback: (ApkDownloadResult.ReadyToInstall) -> Unit = {},
    onDismissUpdateBanner: () -> Unit = {},
    onNavigate: (CockpitDestination) -> Unit,
    onOpenThemes: () -> Unit = { onNavigate(CockpitDestination.CUSTOMIZE) },
    onOpenSmartAdvisor: () -> Unit = {},
    roadHazardCount: Int = 0,
    onQuickSaveRoadHazard: () -> Unit = {},
    availableStageHeightDp: Dp = 420.dp,
    availableStageWidthDp: Dp = 900.dp,
    isPostFirstFrame: Boolean = true,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val middleAccent = accent.middleIconColor
    val settings = state.settings
    val telemetry = state.telemetry
    val hudAlpha = settings.hudBackgroundAlpha.coerceIn(0.03f, 0.90f)
    val glassColor = resolveHudGlassColor(
        style = settings.hudBackgroundStyle,
        accent = accent,
        alpha = hudAlpha
    )
    val customBarColor = if (settings.speedometerBarColorPreset == SpeedometerBarColorPreset.THEME_AUTO) {
        middleAccent
    } else {
        settings.speedometerBarColorPreset.resolveColor(middleAccent)
    }
    val gpsRoadLimit = telemetry.gpsRoadSpeedLimitKmh
    val isGpsLimitActive = settings.gpsAutoSpeedLimit && gpsRoadLimit != null
    val effectiveSpeedLimitKmh = if (isGpsLimitActive && gpsRoadLimit != null) {
        gpsRoadLimit
    } else {
        settings.speedLimitKmh
    }
    val isOverSpeedLimit = telemetry.speedKmh > effectiveSpeedLimitKmh && telemetry.speedKmh > 0

    val hasAnyBottomTile = settings.showTileEngineTemp ||
        settings.showTileGearboxTemp ||
        settings.showHomeTripMeter ||
        settings.showTileTirePressure ||
        settings.showTileMaintenance

    val orderedVisibleMiddleKeys = remember(
        settings.homeMiddleWidgetsOrder,
        settings.showHomeVehicleHero,
        settings.showHomeSpeedometer,
        settings.showHomePrayerWidget,
        settings.showHomeWeatherWidget,
        settings.showHomeVehicleBadge,
        settings.showHomeThemesShortcut,
        settings.showHomeSmartAdvisor,
        settings.showHomeRoadHazardButton
    ) {
        normalizeOrderedKeys(settings.homeMiddleWidgetsOrder, DEFAULT_HOME_MIDDLE_WIDGETS_ORDER)
            .filter { key ->
                when (key) {
                    "vehicle_hero" -> settings.showHomeVehicleHero
                    "speedometer" -> settings.showHomeSpeedometer
                    "prayer_qibla" -> settings.showHomePrayerWidget
                    "weather_widget" -> settings.showHomeWeatherWidget
                    "vehicle_badge" -> settings.showHomeVehicleBadge
                    "themes_4k" -> settings.showHomeThemesShortcut
                    "smart_advisor" -> settings.showHomeSmartAdvisor
                    "road_hazard_quick" -> settings.showHomeRoadHazardButton
                    else -> false
                }
            }
    }

    var activeMiddleEditKey by remember(isEditLayoutMode, orderedVisibleMiddleKeys) {
        mutableStateOf(
            orderedVisibleMiddleKeys.lastOrNull { it == "prayer_qibla" }
                ?: orderedVisibleMiddleKeys.lastOrNull()
        )
    }

    fun scaleForMiddleKey(key: String): Float = when (key) {
        "vehicle_hero" -> settings.homeCarScale
        "speedometer" -> settings.speedometerCustomScale
        "prayer_qibla" -> settings.homePrayerScale
        "weather_widget" -> settings.homeWeatherScale
        "vehicle_badge" -> settings.homeVehicleBadgeScale
        "themes_4k" -> settings.homeThemesShortcutScale
        "smart_advisor" -> settings.homeSmartAdvisorScale
        "road_hazard_quick" -> settings.homeRoadHazardScale
        else -> 1.0f
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        val stageHeight = availableStageHeightDp
        val stagePadding = if (isShortScreen || stageHeight < 420.dp) 4.dp else 6.dp
        val verticalGap = if (isShortScreen || stageHeight < 420.dp) 4.dp else 6.dp
        val fitFactor = if (isWide) {
            (stageHeight.value / 375f).coerceIn(0.76f, 1.0f)
        } else {
            (stageHeight.value / 620f).coerceIn(0.74f, 1.0f)
        }
        val fittedTripScale = (settings.tripCustomScale * fitFactor).coerceIn(0.75f, 1.35f)
        val middleScale = settings.middleBarIconsScale.coerceIn(0.75f, 1.45f)

        Column(modifier = Modifier.fillMaxSize()) {
            // Unbounded Free 2D Middle Canvas (single-pass layout without nested SubcomposeLayout)
            val density = LocalDensity.current
            val estimatedMiddleW = (availableStageWidthDp - stagePadding * 2).coerceAtLeast(240.dp)
            val estimatedMiddleH = (stageHeight - if (hasAnyBottomTile) 88.dp else 8.dp).coerceAtLeast(180.dp)
            var measuredCanvasW by remember { mutableStateOf(estimatedMiddleW) }
            var measuredCanvasH by remember { mutableStateOf(estimatedMiddleH) }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .zIndex(2f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = stagePadding, vertical = 2.dp)
                        .onSizeChanged { intSize ->
                            val wDp = with(density) { intSize.width.toDp() }
                            val hDp = with(density) { intSize.height.toDp() }
                            if (wDp > 0.dp && abs(wDp.value - measuredCanvasW.value) > 0.5f) {
                                measuredCanvasW = wDp
                            }
                            if (hDp > 0.dp && abs(hDp.value - measuredCanvasH.value) > 0.5f) {
                                measuredCanvasH = hDp
                            }
                        }
                ) {
                    val canvasW = if (measuredCanvasW.value > 0f) measuredCanvasW else estimatedMiddleW
                    val canvasH = if (measuredCanvasH.value > 0f) measuredCanvasH else estimatedMiddleH
                    val useWideFreeDefaults = isWide && canvasW >= 560.dp

                    if (isPostFirstFrame && orderedVisibleMiddleKeys.isNotEmpty()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                orderedVisibleMiddleKeys.forEachIndexed { idx, key ->
                                    val baseSize = resolveBaseSizeForMiddleWidget(
                                        key = key,
                                        canvasWidth = canvasW,
                                        canvasHeight = canvasH,
                                        isWideCanvas = useWideFreeDefaults
                                    )
                                    val savedPos = settings.middleWidgetPositions[key]
                                        ?: resolveDefaultMiddleWidgetPosition(key, useWideFreeDefaults)
                                    val persistedScale = clampMiddleWidgetScale(scaleForMiddleKey(key), key)

                                    FreeMiddleWidgetSlot(
                                        slotKey = key,
                                        zOrderIndex = idx,
                                        isEditMode = isEditLayoutMode,
                                        isSelected = isEditLayoutMode && activeMiddleEditKey == key,
                                        allowDirectDragOutsideEditMode = (key == "smart_advisor" || key == "road_hazard_quick"),
                                        onDirectTap = when (key) {
                                            "smart_advisor" -> onOpenSmartAdvisor
                                            "road_hazard_quick" -> onQuickSaveRoadHazard
                                            else -> null
                                        },
                                        accentColor = if (key == "vehicle_hero") accent.primary else middleAccent,
                                        canvasWidth = canvasW,
                                        canvasHeight = canvasH,
                                        baseWidth = baseSize.first,
                                        baseHeight = baseSize.second,
                                        centerXFrac = savedPos.first,
                                        centerYFrac = savedPos.second,
                                        persistedScale = persistedScale,
                                        onSelectActive = {
                                            activeMiddleEditKey = key
                                            onBringMiddleWidgetToFront(key)
                                        },
                                        onEnterEditMode = {
                                            activeMiddleEditKey = key
                                            onBringMiddleWidgetToFront(key)
                                            onEnterEditLayoutMode()
                                        },
                                        onCommitPosition = { xFrac, yFrac ->
                                            onSetMiddleWidgetPosition(key, xFrac, yFrac)
                                        },
                                        onCommitScale = { newScale ->
                                            onSetHomeMiddleWidgetScale(key, newScale)
                                        },
                                        onRemove = { onToggleHomeWidget(key, false) }
                                    ) { liveSlotScale, slotW, slotH, updateSlotLiveScale ->
                                        when (key) {
                                            "vehicle_hero" -> VehicleHeroPanel(
                                                state = state,
                                                glassColor = glassColor,
                                                enableCarDragRotation = !isEditLayoutMode,
                                                onOpenCar3D = { onNavigate(CockpitDestination.VEHICLE) },
                                                onSetCarOrientation = onSetCarOrientation,
                                                modifier = Modifier.fillMaxSize()
                                            )

                                            "speedometer" -> HomeSpeedometerWidget(
                                                speedKmh = telemetry.speedKmh,
                                                rpm = telemetry.rpm,
                                                odometerKm = settings.odometerKm,
                                                speedLimitKmh = effectiveSpeedLimitKmh,
                                                isGpsLimitActive = isGpsLimitActive,
                                                currentStreetName = telemetry.currentStreetName,
                                                gpsAutoSpeedLimit = settings.gpsAutoSpeedLimit,
                                                speedAlertSoundEnabled = settings.speedAlertSoundEnabled,
                                                style = settings.speedometerStyle,
                                                size = settings.speedometerSize,
                                                barColorPreset = settings.speedometerBarColorPreset,
                                                barColor = customBarColor,
                                                customScale = liveSlotScale,
                                                isOverLimit = isOverSpeedLimit,
                                                accentColor = middleAccent,
                                                secondaryAccentColor = if (accent.hasCustomMiddleIcons) middleAccent else accent.secondary,
                                                glassColor = glassColor,
                                                hudBackgroundStyle = settings.hudBackgroundStyle,
                                                hudBackgroundAlpha = hudAlpha,
                                                onCycleSpeedometerStyle = onCycleSpeedometerStyle,
                                                onSelectSpeedometerStyle = onSelectSpeedometerStyle,
                                                onSelectSpeedometerSize = onSelectSpeedometerSize,
                                                onSelectSpeedometerBarColor = onSelectSpeedometerBarColor,
                                                onLiveScalePreview = updateSlotLiveScale,
                                                onSetSpeedometerScale = { newScale ->
                                                    onSetSpeedometerScale(clampMiddleWidgetScale(newScale, "speedometer"))
                                                },
                                                onSelectHudBackgroundStyle = onSelectHudBackgroundStyle,
                                                onHudBackgroundAlphaChange = onHudBackgroundAlphaChange,
                                                onCycleStreetSpeedLimit = onCycleStreetSpeedLimit,
                                                onToggleGpsAutoSpeedLimit = onToggleGpsAutoSpeedLimit,
                                                onToggleSpeedAlertSound = onToggleSpeedAlertSound,
                                                availableWidth = slotW,
                                                availableHeight = slotH,
                                                modifier = Modifier.fillMaxSize()
                                            )

                                            "prayer_qibla" -> PrayerQiblaWidget(
                                                prayerTimes = state.prayerTimes,
                                                compassBearingDeg = telemetry.compassBearingDeg,
                                                hasLiveCompassSensor = telemetry.hasLiveCompassSensor,
                                                selectedCityId = settings.selectedCityId,
                                                hasGpsLock = telemetry.hasGpsLock,
                                                hudBackgroundAlpha = hudAlpha,
                                                scale = liveSlotScale,
                                                isEditMode = isEditLayoutMode,
                                                onLongPressEdit = {
                                                    activeMiddleEditKey = key
                                                    onBringMiddleWidgetToFront(key)
                                                    onEnterEditLayoutMode()
                                                },
                                                onSelectCity = onSelectWeatherCity,
                                                availableWidth = slotW,
                                                availableHeight = slotH,
                                                modifier = Modifier.fillMaxSize()
                                            )

                                            "weather_widget" -> WeatherMiddleWidget(
                                                weather = state.weather,
                                                selectedCityId = settings.selectedCityId,
                                                hasGpsLock = telemetry.hasGpsLock,
                                                hudBackgroundAlpha = hudAlpha,
                                                weatherIconStyle = settings.weatherIconStyle,
                                                weatherScreenEffectStyle = settings.weatherScreenEffectStyle,
                                                weatherEffectPreviewMode = settings.weatherEffectPreviewMode,
                                                scale = liveSlotScale,
                                                isEditMode = isEditLayoutMode,
                                                onLongPressEdit = {
                                                    activeMiddleEditKey = key
                                                    onBringMiddleWidgetToFront(key)
                                                    onEnterEditLayoutMode()
                                                },
                                                onSelectWeatherCity = onSelectWeatherCity,
                                                onRefreshWeather = onRefreshWeather,
                                                onSelectWeatherIconStyle = onSelectWeatherIconStyle,
                                                onSelectWeatherScreenEffectStyle = onSelectWeatherScreenEffectStyle,
                                                onSelectWeatherEffectPreviewMode = onSelectWeatherEffectPreviewMode,
                                                availableWidth = slotW,
                                                availableHeight = slotH,
                                                modifier = Modifier.fillMaxSize()
                                            )

                                            "vehicle_badge" -> VehicleNameBadgeWidget(
                                                vehicleName = settings.vehicleName,
                                                glassColor = glassColor,
                                                hudBackgroundAlpha = hudAlpha,
                                                scale = liveSlotScale,
                                                isEditMode = isEditLayoutMode,
                                                onLongPressEdit = {
                                                    activeMiddleEditKey = key
                                                    onBringMiddleWidgetToFront(key)
                                                    onEnterEditLayoutMode()
                                                },
                                                onUpdateVehicleName = onUpdateVehicleName,
                                                availableWidth = slotW,
                                                availableHeight = slotH,
                                                modifier = Modifier.fillMaxSize()
                                            )

                                            "themes_4k" -> ThemesShortcutWidget(
                                                glassColor = glassColor,
                                                hudBackgroundAlpha = hudAlpha,
                                                middleBarScale = middleScale,
                                                scale = liveSlotScale,
                                                isEditMode = isEditLayoutMode,
                                                onLongPressEdit = {
                                                    activeMiddleEditKey = key
                                                    onBringMiddleWidgetToFront(key)
                                                    onEnterEditLayoutMode()
                                                },
                                                onOpenThemes = onOpenThemes,
                                                availableWidth = slotW,
                                                availableHeight = slotH,
                                                modifier = Modifier.fillMaxSize()
                                            )

                                            "smart_advisor" -> {
                                                val overdueCount = remember(state.maintenanceCards) {
                                                    state.maintenanceCards.count {
                                                        it.statusLevel == MaintenanceStatusLevel.CRITICAL
                                                    }
                                                }
                                                val advisorHealth = remember(
                                                    state.obdSnapshot,
                                                    settings.vehicleVin,
                                                    overdueCount
                                                ) {
                                                    AdvisorHealthEngine.evaluate(
                                                        obd = state.obdSnapshot,
                                                        hasVehicleVin = settings.vehicleVin.isNotBlank(),
                                                        overdueMaintenanceCount = overdueCount
                                                    )
                                                }
                                                SmartAdvisorShortcutWidget(
                                                    glassColor = glassColor,
                                                    hudBackgroundAlpha = hudAlpha,
                                                    healthLevel = advisorHealth.level,
                                                    isObdConnected = state.obdSnapshot.isConnected,
                                                    middleBarScale = middleScale,
                                                    scale = liveSlotScale,
                                                    availableWidth = slotW,
                                                    availableHeight = slotH,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }

                                            "road_hazard_quick" -> RoadHazardQuickWidget(
                                                glassColor = glassColor,
                                                hudBackgroundAlpha = hudAlpha,
                                                savedCount = roadHazardCount,
                                                alertsEnabled = settings.roadHazardAlertsEnabled,
                                                middleBarScale = middleScale,
                                                scale = liveSlotScale,
                                                availableWidth = slotW,
                                                availableHeight = slotH,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Edit Mode Bar anchored over bottom of middle canvas (zero position jump)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isEditLayoutMode,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = stagePadding, vertical = 4.dp)
                        .zIndex(100f)
                ) {
                    HomeEditModeBar(
                        state = state,
                        orderedVisibleMiddleKeys = orderedVisibleMiddleKeys,
                        activeMiddleKey = activeMiddleEditKey,
                        onSelectActiveMiddleKey = { selected ->
                            activeMiddleEditKey = selected
                            onBringMiddleWidgetToFront(selected)
                        },
                        onBringToFront = onBringMiddleWidgetToFront,
                        onMiddleWidgetScaleChange = onSetHomeMiddleWidgetScale,
                        accentColor = accent.primary,
                        glassColor = glassColor,
                        onAddWidget = { key -> onToggleHomeWidget(key, true) },
                        onOpenLayoutEditor = onOpenLayoutEditor,
                        onResetLayout = onResetLayoutToDefault,
                        onDone = onExitEditLayoutMode
                    )
                }

                // Floating Safety Alerts
                SpeedAndStreetAlertOverlay(
                    isOverSpeedLimit = isOverSpeedLimit || state.overspeedAlertActive,
                    engineTempAlertActive = state.engineTempAlertActive,
                    gearboxTempAlertActive = state.gearboxTempAlertActive,
                    tirePressureAlertActive = state.tirePressureAlertActive,
                    lowTireAlertSummaryAr = state.lowTireAlertSummaryAr,
                    engineTempC = telemetry.engineTempC,
                    engineTempWarningC = settings.engineTempWarningC,
                    gearboxTempC = telemetry.gearboxTempC,
                    gearboxTempWarningC = settings.gearboxTempWarningC,
                    tirePressureAlertPsi = settings.tirePressureAlertPsi,
                    showStreetEntryAlert = telemetry.showStreetEntryAlert,
                    currentStreetName = telemetry.currentStreetName,
                    currentSpeedKmh = telemetry.speedKmh,
                    speedLimitKmh = effectiveSpeedLimitKmh,
                    isGpsLimitActive = isGpsLimitActive,
                    maintenanceAlert = state.activeMaintenanceAlert,
                    isAlertTonePlaying = state.isAlertTonePlaying,
                    appUpdate = state.appUpdate,
                    accentColor = accent.primary,
                    glassColor = glassColor,
                    onStopAlertTone = onStopAlertTone,
                    onDismissAlerts = onDismissAlerts,
                    onDismissTireAlert = onDismissTireAlert,
                    onTriggerOneTapUpdate = onTriggerOneTapUpdate,
                    onInstallUpdateFallback = onInstallUpdateFallback,
                    onDismissUpdateBanner = onDismissUpdateBanner,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(90f)
                        .padding(horizontal = stagePadding, vertical = 6.dp)
                )
            }

            // Bottom Strip: Ordered dynamically with drag / tap-swap / arrow reordering
            if (hasAnyBottomTile) {
                HomeBottomTelemetryStrip(
                    state = state,
                    isWide = isWide,
                    fittedTripScale = fittedTripScale,
                    middleBarScale = middleScale,
                    hudAlpha = hudAlpha,
                    glassColor = glassColor,
                    isEditLayoutMode = isEditLayoutMode,
                    onEnterEditLayoutMode = onEnterEditLayoutMode,
                    onRemoveWidget = { key -> onToggleHomeWidget(key, false) },
                    onMoveTile = onMoveHomeBottomTile,
                    onSwapTiles = onSwapHomeBottomTiles,
                    onSetTripScale = onSetTripScale,
                    onToggleTripBackgroundTracking = onToggleTripBackgroundTracking,
                    onResetTripA = onResetTripA,
                    onResetTripB = onResetTripB,
                    onResetAllTrips = onResetAllTrips,
                    onResetAllIncludingOdometer = onResetAllIncludingOdometer,
                    onNavigate = onNavigate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = stagePadding, end = stagePadding, bottom = verticalGap)
                        .zIndex(1f)
                )
            }
        }
    }
}

private fun resolveBaseSizeForMiddleWidget(
    key: String,
    canvasWidth: Dp,
    canvasHeight: Dp,
    isWideCanvas: Boolean
): Pair<Dp, Dp> = when (key) {
    "vehicle_hero" -> if (isWideCanvas) {
        (canvasWidth * 0.42f).coerceIn(270.dp, 395.dp) to (canvasHeight * 0.66f).coerceIn(170.dp, 255.dp)
    } else {
        (canvasWidth * 0.78f).coerceIn(235.dp, 340.dp) to (canvasHeight * 0.43f).coerceIn(152.dp, 218.dp)
    }

    "speedometer" -> {
        val side = if (isWideCanvas) {
            (canvasHeight * 0.60f).coerceIn(140.dp, 206.dp)
        } else {
            min(canvasWidth * 0.43f, canvasHeight * 0.35f).coerceIn(124.dp, 184.dp)
        }
        side to side
    }

    "prayer_qibla" -> if (isWideCanvas) {
        200.dp to 96.dp
    } else {
        186.dp to 90.dp
    }

    "weather_widget" -> if (isWideCanvas) {
        248.dp to 78.dp
    } else {
        214.dp to 70.dp
    }

    "vehicle_badge" -> if (isWideCanvas) {
        172.dp to 42.dp
    } else {
        154.dp to 38.dp
    }

    "themes_4k" -> if (isWideCanvas) {
        140.dp to 44.dp
    } else {
        128.dp to 40.dp
    }

    "smart_advisor" -> if (isWideCanvas) {
        118.dp to 36.dp
    } else {
        108.dp to 34.dp
    }

    "road_hazard_quick" -> if (isWideCanvas) {
        118.dp to 36.dp
    } else {
        108.dp to 34.dp
    }

    else -> 180.dp to 120.dp
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FreeMiddleWidgetSlot(
    slotKey: String,
    zOrderIndex: Int,
    isEditMode: Boolean,
    isSelected: Boolean,
    allowDirectDragOutsideEditMode: Boolean = false,
    onDirectTap: (() -> Unit)? = null,
    accentColor: Color,
    canvasWidth: Dp,
    canvasHeight: Dp,
    baseWidth: Dp,
    baseHeight: Dp,
    centerXFrac: Float,
    centerYFrac: Float,
    persistedScale: Float,
    onSelectActive: () -> Unit,
    onEnterEditMode: () -> Unit,
    onCommitPosition: (Float, Float) -> Unit,
    onCommitScale: (Float) -> Unit,
    onRemove: () -> Unit,
    content: @Composable (liveScale: Float, slotWidth: Dp, slotHeight: Dp, updateLiveScale: (Float) -> Unit) -> Unit
) {
    val density = LocalDensity.current
    val canvasWpx = with(density) { canvasWidth.toPx() }.coerceAtLeast(1f)
    val canvasHpx = with(density) { canvasHeight.toPx() }.coerceAtLeast(1f)

    var liveXFrac by remember(slotKey, centerXFrac) { mutableFloatStateOf(centerXFrac) }
    var liveYFrac by remember(slotKey, centerYFrac) { mutableFloatStateOf(centerYFrac) }
    var liveScale by remember(slotKey, persistedScale) {
        mutableFloatStateOf(clampMiddleWidgetScale(persistedScale, slotKey))
    }
    var isDraggingPos by remember(slotKey, isEditMode) { mutableStateOf(false) }
    var isResizingLive by remember(slotKey) { mutableStateOf(false) }

    val slotWidth = (baseWidth * liveScale).coerceAtLeast(36.dp)
    val slotHeight = (baseHeight * liveScale).coerceAtLeast(26.dp)
    val slotWpx = with(density) { slotWidth.toPx() }
    val slotHpx = with(density) { slotHeight.toPx() }

    val topLeftX = (liveXFrac * canvasWpx - slotWpx / 2f).roundToInt()
    val topLeftY = (liveYFrac * canvasHpx - slotHpx / 2f).roundToInt()

    val effectiveZ = when {
        isDraggingPos || isResizingLive -> 60f
        isSelected -> 40f + zOrderIndex
        else -> zOrderIndex.toFloat()
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(topLeftX, topLeftY) }
            .minimumInteractiveComponentSize()
            .size(width = slotWidth, height = slotHeight)
            .zIndex(effectiveZ)
            .then(
                if (!isEditMode && allowDirectDragOutsideEditMode) {
                    // Unified gesture: 1-finger direct drag anywhere on screen, 2-finger pinch resize, quick tap to open, long-press to enter edit mode
                    Modifier.pointerInput(slotKey, canvasWpx, canvasHpx, onDirectTap) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downTimeMs = System.currentTimeMillis()
                            var totalDrag = Offset.Zero
                            var dragStarted = false
                            var pinchActive = false
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    val zoom = event.calculateZoom()
                                    if (abs(zoom - 1f) > 0.004f) {
                                        if (!pinchActive) {
                                            pinchActive = true
                                            isResizingLive = true
                                            if (dragStarted) {
                                                dragStarted = false
                                                isDraggingPos = false
                                            }
                                        }
                                        liveScale = clampMiddleWidgetScale(liveScale * zoom, slotKey)
                                        event.changes.forEach { it.consume() }
                                    }
                                } else if (!pinchActive) {
                                    val primary = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    if (primary != null && primary.pressed) {
                                        val delta = primary.position - primary.previousPosition
                                        totalDrag += delta
                                        if (!dragStarted && totalDrag.getDistance() > touchSlop) {
                                            dragStarted = true
                                            isDraggingPos = true
                                            onSelectActive()
                                        }
                                        if (dragStarted) {
                                            primary.consume()
                                            liveXFrac = clampFreeWidgetOffsetFrac(liveXFrac + delta.x / canvasWpx)
                                            liveYFrac = clampFreeWidgetOffsetFrac(liveYFrac + delta.y / canvasHpx)
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })

                            when {
                                pinchActive -> {
                                    isResizingLive = false
                                    onCommitScale(liveScale)
                                }
                                dragStarted -> {
                                    isDraggingPos = false
                                    onCommitPosition(liveXFrac, liveYFrac)
                                }
                                else -> {
                                    val heldMs = System.currentTimeMillis() - downTimeMs
                                    if (heldMs >= 520L) {
                                        onEnterEditMode()
                                    } else {
                                        onDirectTap?.invoke()
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Direct 2-finger pinch resize on screen at any time (Normal Mode & Edit Mode)
                    Modifier
                        .pointerInput(slotKey) {
                            awaitEachGesture {
                                var pinchActive = false
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2) {
                                        val zoom = event.calculateZoom()
                                        if (abs(zoom - 1f) > 0.004f) {
                                            if (!pinchActive) {
                                                pinchActive = true
                                                isResizingLive = true
                                            }
                                            liveScale = clampMiddleWidgetScale(liveScale * zoom, slotKey)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                                if (pinchActive) {
                                    isResizingLive = false
                                    onCommitScale(liveScale)
                                }
                            }
                        }
                        .then(
                            if (!isEditMode) {
                                Modifier.combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                    onLongClick = onEnterEditMode
                                )
                            } else {
                                Modifier
                            }
                        )
                }
            )
    ) {
        content(liveScale, slotWidth, slotHeight) { newPreviewScale ->
            liveScale = clampMiddleWidgetScale(newPreviewScale, slotKey)
        }

        if (!isEditMode && isDraggingPos && allowDirectDragOutsideEditMode) {
            Surface(
                modifier = Modifier.matchParentSize(),
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.8.dp, accentColor)
            ) {}
        }

        if (isEditMode) {
            // Unbounded free 2D drag & select-to-front surface
            Surface(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .pointerInput(slotKey, canvasWpx, canvasHpx) {
                        detectDragGestures(
                            onDragStart = {
                                isDraggingPos = true
                                onSelectActive()
                            },
                            onDragEnd = {
                                isDraggingPos = false
                                onCommitPosition(liveXFrac, liveYFrac)
                            },
                            onDragCancel = {
                                isDraggingPos = false
                                onCommitPosition(liveXFrac, liveYFrac)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                liveXFrac = clampFreeWidgetOffsetFrac(liveXFrac + dragAmount.x / canvasWpx)
                                liveYFrac = clampFreeWidgetOffsetFrac(liveYFrac + dragAmount.y / canvasHpx)
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSelectActive
                    )
                    .testTag("edit_slot_$slotKey"),
                color = if (isSelected) accentColor.copy(alpha = 0.12f) else accentColor.copy(alpha = 0.04f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.2.dp,
                    color = if (isSelected) accentColor else accentColor.copy(alpha = 0.65f)
                )
            ) {}

            val isCompactSlot = slotHeight < 66.dp || slotWidth < 145.dp
            val removeSize = if (isCompactSlot) 22.dp else 28.dp
            val resizeSize = if (isCompactSlot) 26.dp else 34.dp

            // Remove (hide) widget button at Top-End
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(removeSize)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
                    .testTag("remove_widget_$slotKey"),
                color = StatusCritical,
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                shadowElevation = 6.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إزالة العنصر من الشاشة",
                        tint = Color.White,
                        modifier = Modifier.size(if (isCompactSlot) 12.dp else 15.dp)
                    )
                }
            }

            // Corner drag-to-resize handle at Bottom-End (drag outward/inward to resize smoothly)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .size(resizeSize)
                    .clip(CircleShape)
                    .pointerInput(slotKey) {
                        detectDragGestures(
                            onDragStart = {
                                isResizingLive = true
                                onSelectActive()
                            },
                            onDragEnd = {
                                isResizingLive = false
                                onCommitScale(liveScale)
                            },
                            onDragCancel = {
                                isResizingLive = false
                                onCommitScale(liveScale)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val sensitivityDivisor = if (liveScale >= 2.0f) 140f else 200f
                                val deltaScale = (dragAmount.x + dragAmount.y) / sensitivityDivisor
                                liveScale = clampMiddleWidgetScale(liveScale + deltaScale, slotKey)
                            }
                        )
                    }
                    .testTag("drag_resize_handle_$slotKey"),
                color = if (isResizingLive) Color.White else accentColor,
                shape = CircleShape,
                border = BorderStroke(1.dp, ObsidianBlack.copy(alpha = 0.55f)),
                shadowElevation = 6.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "اسحب لتكبير أو تصغير الحجم",
                        tint = ObsidianBlack,
                        modifier = Modifier.size(if (isCompactSlot) 13.dp else 16.dp)
                    )
                }
            }

            // Direct (- | 100% | +) precision resize pill at Bottom-Start when tall/wide enough
            if (!isCompactSlot) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp),
                    color = Color.Black.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.78f)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val step = if (liveScale > 2.2f) 0.25f else 0.10f
                                    val next = clampMiddleWidgetScale(liveScale - step, slotKey)
                                    liveScale = next
                                    onSelectActive()
                                    onCommitScale(next)
                                }
                                .testTag("shrink_widget_$slotKey"),
                            color = accentColor.copy(alpha = 0.24f),
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "تصغير", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = "${(liveScale * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            color = accentColor
                        )
                        Surface(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val step = if (liveScale >= 2.0f) 0.25f else 0.10f
                                    val next = clampMiddleWidgetScale(liveScale + step, slotKey)
                                    liveScale = next
                                    onSelectActive()
                                    onCommitScale(next)
                                }
                                .testTag("enlarge_widget_$slotKey"),
                            color = accentColor.copy(alpha = 0.24f),
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "تكبير", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // Live % readout pill during direct pinch or corner-drag resize
        if (isResizingLive) {
            Surface(
                color = accentColor,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .zIndex(5f)
            ) {
                Text(
                    text = "${(liveScale * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = ObsidianBlack,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditableHomeSlot(
    isEditMode: Boolean,
    accentColor: Color,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    slotKey: String = "",
    isSwapSelected: Boolean = false,
    canMoveEarlier: Boolean = false,
    canMoveLater: Boolean = false,
    scalePercentText: String? = null,
    onStepScale: ((Float) -> Unit)? = null,
    onEnterEditMode: (() -> Unit)? = null,
    onTapInEditMode: (() -> Unit)? = null,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var dragAccumulatedPx by remember(slotKey, isEditMode) { mutableFloatStateOf(0f) }
    val swapHighlight = Color(0xFFFBBF24)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = if (isEditMode && slotKey.isNotEmpty()) (dragAccumulatedPx * 0.24f).coerceIn(-18f, 18f) else 0f
            }
            .then(
                if (isEditMode && onMoveEarlier != null && onMoveLater != null) {
                    Modifier.pointerInput(slotKey) {
                        detectHorizontalDragGestures(
                            onDragEnd = { dragAccumulatedPx = 0f },
                            onDragCancel = { dragAccumulatedPx = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumulatedPx += dragAmount
                                // RTL row: dragging right shifts earlier (-1), dragging left shifts later (+1)
                                val threshold = 48f
                                if (dragAccumulatedPx <= -threshold) {
                                    onMoveLater()
                                    dragAccumulatedPx = 0f
                                } else if (dragAccumulatedPx >= threshold) {
                                    onMoveEarlier()
                                    dragAccumulatedPx = 0f
                                }
                            }
                        )
                    }
                } else if (!isEditMode && onEnterEditMode != null) {
                    Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = onEnterEditMode
                    )
                } else {
                    Modifier
                }
            )
    ) {
        content()

        if (isEditMode) {
            if (onTapInEditMode != null) {
                Surface(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onTapInEditMode)
                        .testTag("edit_slot_$slotKey"),
                    color = if (isSwapSelected) swapHighlight.copy(alpha = 0.16f) else accentColor.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (isSwapSelected) 2.2.dp else 1.2.dp,
                        color = if (isSwapSelected) swapHighlight else accentColor.copy(alpha = 0.70f)
                    )
                ) {}
            }

            if (canMoveEarlier && onMoveEarlier != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(3.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMoveEarlier)
                        .testTag("move_earlier_$slotKey"),
                    color = accentColor,
                    shape = CircleShape,
                    shadowElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "تقديم الموضع",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (canMoveLater && onMoveLater != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMoveLater)
                        .testTag("move_later_$slotKey"),
                    color = accentColor,
                    shape = CircleShape,
                    shadowElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "تأخير الموضع",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
                    .testTag("remove_widget_$slotKey"),
                color = StatusCritical,
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                shadowElevation = 6.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إزالة العنصر من الشاشة",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Direct on-widget resize pill (+/-) for middle-stage widgets
            if (onStepScale != null && scalePercentText != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.75f)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .clickable { onStepScale(-0.08f) }
                                .testTag("shrink_widget_$slotKey"),
                            color = accentColor.copy(alpha = 0.22f),
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "تصغير", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = scalePercentText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            color = accentColor
                        )
                        Surface(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .clickable { onStepScale(0.08f) }
                                .testTag("enlarge_widget_$slotKey"),
                            color = accentColor.copy(alpha = 0.22f),
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "تكبير", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            } else if (isSwapSelected) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp),
                    color = swapHighlight,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "اختر بديلاً",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                        color = ObsidianBlack,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeEditModeBar(
    state: CockpitUiState,
    orderedVisibleMiddleKeys: List<String>,
    activeMiddleKey: String?,
    onSelectActiveMiddleKey: (String) -> Unit,
    onBringToFront: (String) -> Unit,
    onMiddleWidgetScaleChange: (String, Float) -> Unit,
    accentColor: Color,
    glassColor: Color,
    onAddWidget: (String) -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onResetLayout: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    val hiddenWidgets = buildList {
        if (!s.showHomeVehicleBadge) add("vehicle_badge" to "اسم السيارة")
        if (!s.showHomeThemesShortcut) add("themes_4k" to "الثيمات 4K")
        if (!s.showHomeSmartAdvisor) add("smart_advisor" to "المستشار الذكي")
        if (!s.showHomeRoadHazardButton) add("road_hazard_quick" to "نقاط التحذير")
        if (!s.showHomeVehicleHero) add("vehicle_hero" to "السيارة")
        if (!s.showHomeSpeedometer) add("speedometer" to "عداد السرعة")
        if (!s.showHomePrayerWidget) add("prayer_qibla" to "مواقيت الصلاة")
        if (!s.showHomeWeatherWidget) add("weather_widget" to "الطقس")
        if (!s.showHomeTripMeter) add("trip_meter" to "عداد الرحلة")
        if (!s.showTileEngineTemp) add("tile_engine_temp" to "حرارة المحرك")
        if (!s.showTileGearboxTemp) add("tile_gearbox_temp" to "حرارة القير")
        if (!s.showTileTirePressure) add("tile_tire_pressure" to "ضغط الإطارات")
        if (!s.showTileMaintenance) add("tile_maintenance" to "الصيانة")
    }

    val middleLabels = mapOf(
        "vehicle_badge" to Pair("اسم السيارة", Icons.Rounded.Edit),
        "themes_4k" to Pair("الثيمات 4K", Icons.Rounded.Wallpaper),
        "smart_advisor" to Pair("المستشار", Icons.Rounded.AutoAwesome),
        "road_hazard_quick" to Pair("نقطة تحذير", Icons.Rounded.Warning),
        "vehicle_hero" to Pair("السيارة", Icons.Rounded.DirectionsCar),
        "speedometer" to Pair("السرعة", Icons.Rounded.Speed),
        "prayer_qibla" to Pair("الصلاة", Icons.Rounded.Mosque),
        "weather_widget" to Pair("الطقس", Icons.Rounded.WbSunny)
    )
    val selectedKey = activeMiddleKey?.takeIf { it in orderedVisibleMiddleKeys }
        ?: orderedVisibleMiddleKeys.lastOrNull()

    fun currentScaleFor(key: String): Float = when (key) {
        "vehicle_badge" -> s.homeVehicleBadgeScale
        "themes_4k" -> s.homeThemesShortcutScale
        "smart_advisor" -> s.homeSmartAdvisorScale
        "road_hazard_quick" -> s.homeRoadHazardScale
        "vehicle_hero" -> s.homeCarScale
        "speedometer" -> s.speedometerCustomScale
        "prayer_qibla" -> s.homePrayerScale
        "weather_widget" -> s.homeWeatherScale
        else -> 1.0f
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            color = glassColor.copy(alpha = 0.92f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.2.dp, accentColor),
            shadowElevation = 10.dp,
            modifier = modifier
                .fillMaxWidth()
                .testTag("home_edit_mode_bar")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "تحريك حر 2D (يسمح بالتداخل) + تكبير من الزاوية أو باللمس:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                    hiddenWidgets.forEach { (key, label) ->
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAddWidget(key) }
                                .testTag("add_hidden_widget_$key"),
                            color = accentColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenLayoutEditor),
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Text("التبويبات والشريط", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onResetLayout)
                            .testTag("quick_reset_layout_button"),
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "إعادة الافتراضي", tint = accentColor, modifier = Modifier.size(16.dp))
                            Text("الافتراضي", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onDone)
                            .testTag("done_edit_layout_button"),
                        color = accentColor,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "تم", tint = ObsidianBlack, modifier = Modifier.size(16.dp))
                            Text("تم", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ObsidianBlack)
                        }
                    }
                }

                if (selectedKey != null && orderedVisibleMiddleKeys.isNotEmpty()) {
                    val maxKeyScale = maxScaleForMiddleWidget(selectedKey)
                    val activeScale = clampMiddleWidgetScale(currentScaleFor(selectedKey), selectedKey)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        orderedVisibleMiddleKeys.forEach { key ->
                            val meta = middleLabels[key] ?: return@forEach
                            val isSelected = key == selectedKey
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSelectActiveMiddleKey(key)
                                        onBringToFront(key)
                                    },
                                color = if (isSelected) accentColor else CockpitCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isSelected) accentColor else CockpitOutline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        meta.second,
                                        contentDescription = meta.first,
                                        tint = if (isSelected) ObsidianBlack else accentColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        meta.first,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) ObsidianBlack else TextPrimary
                                    )
                                }
                            }
                        }

                        Text(
                            text = "الحجم ${(activeScale * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimary
                        )
                        Surface(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val step = if (activeScale > 2.2f) 0.25f else 0.12f
                                    onMiddleWidgetScaleChange(
                                        selectedKey,
                                        clampMiddleWidgetScale(activeScale - step, selectedKey)
                                    )
                                }
                                .testTag("edit_bar_shrink_active"),
                            color = CockpitCardElevated,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CockpitOutline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "تصغير العنصر المحدد", tint = TextPrimary, modifier = Modifier.size(15.dp))
                            }
                        }
                        Slider(
                            value = activeScale,
                            onValueChange = { onMiddleWidgetScaleChange(selectedKey, clampMiddleWidgetScale(it, selectedKey)) },
                            valueRange = 0.40f..maxKeyScale,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = CockpitOutline
                            ),
                            modifier = Modifier
                                .width(155.dp)
                                .testTag("middle_widget_size_slider")
                        )
                        Surface(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val step = if (activeScale >= 2.0f) 0.25f else 0.12f
                                    onMiddleWidgetScaleChange(
                                        selectedKey,
                                        clampMiddleWidgetScale(activeScale + step, selectedKey)
                                    )
                                }
                                .testTag("edit_bar_enlarge_active"),
                            color = CockpitCardElevated,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CockpitOutline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "تكبير العنصر المحدد", tint = TextPrimary, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleHeroPanel(
    state: CockpitUiState,
    glassColor: Color,
    enableCarDragRotation: Boolean = true,
    onOpenCar3D: () -> Unit,
    onSetCarOrientation: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val middleAccent = accent.middleIconColor
    val heroUiStyle = LocalCockpitUiStyle.current
    val heroBtnShape = heroUiStyle.cardShape(compact = true)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Interactive3DHavalCarView(
                yawDeg = state.settings.carYawDeg,
                pitchDeg = state.settings.carPitchDeg,
                accentColor = middleAccent,
                contentDescription = "سيارتي ${state.settings.vehicleName}",
                vehicleModelId = state.settings.selectedVehicleModelId,
                vehicleColorId = state.settings.selectedVehicleColorId,
                enableDragRotation = enableCarDragRotation,
                showTurntableRing = true,
                onOrientationChanged = onSetCarOrientation,
                modifier = Modifier.fillMaxSize()
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .heightIn(min = 28.dp)
                    .clip(heroBtnShape)
                    .clickable(onClick = onOpenCar3D)
                    .testTag("open_car_3d_studio_button"),
                color = glassColor.copy(alpha = (glassColor.alpha + 0.12f).coerceAtMost(0.80f)),
                shape = heroBtnShape,
                border = BorderStroke(0.9.dp, middleAccent.copy(alpha = 0.48f))
            ) {
                Text(
                    text = "3D",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = middleAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VehicleNameBadgeWidget(
    vehicleName: String,
    glassColor: Color,
    hudBackgroundAlpha: Float,
    scale: Float = 1.0f,
    isEditMode: Boolean = false,
    onLongPressEdit: (() -> Unit)? = null,
    onUpdateVehicleName: (String) -> Unit,
    availableWidth: Dp = 172.dp,
    availableHeight: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val middleAccent = accent.middleIconColor
    val uiStyle = LocalCockpitUiStyle.current
    val cardShape = uiStyle.cardShape(compact = true)
    val badgeScale = clampMiddleWidgetScale(scale)
    var showEditNameDialog by remember { mutableStateOf(false) }
    var draftVehicleName by remember(vehicleName) { mutableStateOf(vehicleName) }
    val resolvedName = vehicleName.ifBlank { "هافال H9 بلاك إيديشن" }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(cardShape)
                .then(
                    if (!isEditMode) {
                        Modifier.combinedClickable(
                            onClick = {
                                draftVehicleName = vehicleName
                                showEditNameDialog = true
                            },
                            onLongClick = onLongPressEdit
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("edit_vehicle_name_button")
        ) {
            val fitScale = minOf(availableWidth.value / 172f, availableHeight.value / 42f).coerceIn(0.36f, 2.85f)
            val eff = maxOf(fitScale, badgeScale * 0.85f).coerceIn(0.38f, 2.85f)
            val hPad = (9f * eff).dp.coerceIn(4.dp, 26.dp)
            val vPad = (5f * eff).dp.coerceIn(2.dp, 16.dp)
            val fontSize = (11.5f * eff).coerceIn(6.5f, 30f).sp
            val iconSize = (13f * eff).dp.coerceIn(8.dp, 34.dp)

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = glassColor.copy(alpha = (hudBackgroundAlpha * 0.86f + 0.14f).coerceIn(0.24f, 0.86f)),
                shape = cardShape,
                border = BorderStroke(
                    width = (uiStyle.borderWidthDp * eff.coerceIn(0.6f, 1.8f)).dp,
                    color = middleAccent.copy(alpha = 0.45f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .themeSurfaceDecorator(
                            mode = uiStyle.surfaceDecoratorMode,
                            highlightColor = middleAccent,
                            isActive = false
                        )
                        .padding(horizontal = hPad, vertical = vPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = resolvedName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = fontSize
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width((5f * eff).dp.coerceIn(2.dp, 12.dp)))
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "تعديل اسم السيارة",
                        tint = middleAccent,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }

    if (showEditNameDialog) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AlertDialog(
                onDismissRequest = { showEditNameDialog = false },
                containerColor = CockpitCard,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = { Text("تعديل اسم السيارة", style = MaterialTheme.typography.titleLarge) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "أدخل الاسم الذي ترغب بعرضه في الشاشة الرئيسية:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        OutlinedTextField(
                            value = draftVehicleName,
                            onValueChange = { draftVehicleName = it },
                            singleLine = true,
                            label = { Text("اسم السيارة") },
                            placeholder = { Text("مثال: هافال H9 بلاك إيديشن") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.primary,
                                unfocusedBorderColor = CockpitOutline,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = accent.primary,
                                unfocusedLabelColor = TextSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vehicle_name_input")
                        )
                        TextButton(
                            onClick = { draftVehicleName = "هافال H9 بلاك إيديشن" }
                        ) {
                            Text("استعادة الافتراضي", color = accent.primary)
                        }
                    }
                },
                confirmButton = {
                    val dialogCtx = LocalContext.current
                    TextButton(
                        onClick = {
                            onUpdateVehicleName(draftVehicleName)
                            android.widget.Toast.makeText(dialogCtx, "تم حفظ اسم السيارة ✓", android.widget.Toast.LENGTH_SHORT).show()
                            showEditNameDialog = false
                        }
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = "حفظ", tint = accent.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حفظ", color = accent.primary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditNameDialog = false }) {
                        Text("إلغاء", color = TextSecondary)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThemesShortcutWidget(
    glassColor: Color,
    hudBackgroundAlpha: Float,
    middleBarScale: Float = 1.0f,
    scale: Float = 1.0f,
    isEditMode: Boolean = false,
    onLongPressEdit: (() -> Unit)? = null,
    onOpenThemes: () -> Unit,
    availableWidth: Dp = 140.dp,
    availableHeight: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val middleAccent = accent.middleIconColor
    val uiStyle = LocalCockpitUiStyle.current
    val cardShape = uiStyle.cardShape(compact = true)
    val tScale = clampMiddleWidgetScale(scale)
    val mScale = middleBarScale.coerceIn(0.80f, 1.30f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(cardShape)
                .then(
                    if (!isEditMode) {
                        Modifier.combinedClickable(
                            onClick = onOpenThemes,
                            onLongClick = onLongPressEdit
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("open_themes_shortcut")
        ) {
            val fitScale = minOf(availableWidth.value / 140f, availableHeight.value / 44f).coerceIn(0.36f, 2.85f)
            val eff = maxOf(fitScale, tScale * mScale * 0.85f).coerceIn(0.38f, 2.85f)
            val hPad = (9f * eff).dp.coerceIn(4.dp, 26.dp)
            val vPad = (5f * eff).dp.coerceIn(2.dp, 16.dp)
            val iconSize = (18f * eff).dp.coerceIn(10.dp, 46.dp)
            val badgeSize = (24f * eff).dp.coerceIn(14.dp, 58.dp)
            val fontSize = (12f * eff).coerceIn(6.5f, 32f).sp

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = glassColor.copy(alpha = (hudBackgroundAlpha * 0.88f + 0.16f).coerceIn(0.28f, 0.88f)),
                shape = cardShape,
                border = BorderStroke(
                    width = (uiStyle.borderWidthDp * eff.coerceIn(0.6f, 1.8f)).dp,
                    color = middleAccent.copy(alpha = 0.55f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .themeSurfaceDecorator(
                            mode = uiStyle.surfaceDecoratorMode,
                            highlightColor = middleAccent,
                            isActive = false
                        )
                        .padding(horizontal = hPad, vertical = vPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    ThemeDecoratedIcon(
                        imageVector = Icons.Rounded.Wallpaper,
                        contentDescription = "فتح الثيمات",
                        tint = middleAccent,
                        badgeMode = uiStyle.iconBadgeMode,
                        iconSize = iconSize,
                        containerSize = badgeSize
                    )
                    Spacer(modifier = Modifier.width((5f * eff).dp.coerceIn(2.dp, 12.dp)))
                    Text(
                        text = "الثيمات 4K",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = fontSize),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartAdvisorShortcutWidget(
    glassColor: Color,
    hudBackgroundAlpha: Float,
    healthLevel: AdvisorHealthLevel,
    isObdConnected: Boolean,
    middleBarScale: Float = 1.0f,
    scale: Float = 0.90f,
    availableWidth: Dp = 118.dp,
    availableHeight: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val middleAccent = accent.middleIconColor
    val uiStyle = LocalCockpitUiStyle.current
    val cardShape = uiStyle.cardShape(compact = true)
    val sScale = clampMiddleWidgetScale(scale, "smart_advisor")
    val mScale = middleBarScale.coerceIn(0.80f, 1.30f)

    val statusDotColor: Color? = when (healthLevel) {
        AdvisorHealthLevel.CRITICAL -> StatusCritical
        AdvisorHealthLevel.CAUTION, AdvisorHealthLevel.NEEDS_VIN -> StatusCaution
        AdvisorHealthLevel.OPTIMAL -> if (isObdConnected) StatusOptimal else null
    }
    val borderColor = when (healthLevel) {
        AdvisorHealthLevel.CRITICAL -> StatusCritical.copy(alpha = 0.88f)
        AdvisorHealthLevel.CAUTION -> StatusCaution.copy(alpha = 0.78f)
        else -> middleAccent.copy(alpha = 0.62f)
    }
    val iconTint = when (healthLevel) {
        AdvisorHealthLevel.CRITICAL -> StatusCritical
        else -> middleAccent
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(cardShape)
                .testTag("home_smart_advisor_widget")
        ) {
            val fitScale = minOf(availableWidth.value / 118f, availableHeight.value / 36f).coerceIn(0.36f, 2.85f)
            val eff = maxOf(fitScale, sScale * mScale * 0.82f).coerceIn(0.38f, 2.85f)
            val hPad = (7f * eff).dp.coerceIn(3.dp, 22.dp)
            val vPad = (4f * eff).dp.coerceIn(2.dp, 14.dp)
            val iconSize = (15f * eff).dp.coerceIn(9.dp, 40.dp)
            val badgeSize = (20f * eff).dp.coerceIn(13.dp, 50.dp)
            val fontSize = (10.5f * eff).coerceIn(6.5f, 28f).sp
            val dotSize = (6f * eff).dp.coerceIn(4.dp, 12.dp)

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = glassColor.copy(alpha = (hudBackgroundAlpha * 0.88f + 0.16f).coerceIn(0.28f, 0.88f)),
                shape = cardShape,
                border = BorderStroke(
                    width = (uiStyle.borderWidthDp * eff.coerceIn(0.6f, 1.8f)).dp,
                    color = borderColor
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .themeSurfaceDecorator(
                            mode = uiStyle.surfaceDecoratorMode,
                            highlightColor = iconTint,
                            isActive = healthLevel == AdvisorHealthLevel.CRITICAL
                        )
                        .padding(horizontal = hPad, vertical = vPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box {
                        ThemeDecoratedIcon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "المستشار الذكي — اسحب لتغيير المكان أو اضغط للفتح",
                            tint = iconTint,
                            badgeMode = uiStyle.iconBadgeMode,
                            iconSize = iconSize,
                            containerSize = badgeSize
                        )
                        if (statusDotColor != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(dotSize)
                                    .clip(CircleShape)
                                    .background(statusDotColor)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width((4f * eff).dp.coerceIn(2.dp, 10.dp)))
                    Text(
                        text = "المستشار الذكي",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = fontSize
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RoadHazardQuickWidget(
    glassColor: Color,
    hudBackgroundAlpha: Float,
    savedCount: Int,
    alertsEnabled: Boolean,
    middleBarScale: Float = 1.0f,
    scale: Float = 0.90f,
    availableWidth: Dp = 118.dp,
    availableHeight: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val uiStyle = LocalCockpitUiStyle.current
    val cardShape = uiStyle.cardShape(compact = true)
    val sScale = clampMiddleWidgetScale(scale, "road_hazard_quick")
    val mScale = middleBarScale.coerceIn(0.80f, 1.30f)
    val warnTint = if (alertsEnabled) StatusCaution else TextSecondary

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(cardShape)
                .testTag("home_road_hazard_quick_widget")
        ) {
            val fitScale = minOf(availableWidth.value / 118f, availableHeight.value / 36f).coerceIn(0.36f, 2.85f)
            val eff = maxOf(fitScale, sScale * mScale * 0.82f).coerceIn(0.38f, 2.85f)
            val hPad = (7f * eff).dp.coerceIn(3.dp, 22.dp)
            val vPad = (4f * eff).dp.coerceIn(2.dp, 14.dp)
            val iconSize = (15f * eff).dp.coerceIn(9.dp, 40.dp)
            val badgeSize = (20f * eff).dp.coerceIn(13.dp, 50.dp)
            val fontSize = (10.5f * eff).coerceIn(6.5f, 28f).sp

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = glassColor.copy(alpha = (hudBackgroundAlpha * 0.88f + 0.16f).coerceIn(0.28f, 0.88f)),
                shape = cardShape,
                border = BorderStroke(
                    width = (uiStyle.borderWidthDp * eff.coerceIn(0.6f, 1.8f)).dp,
                    color = warnTint.copy(alpha = 0.72f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .themeSurfaceDecorator(
                            mode = uiStyle.surfaceDecoratorMode,
                            highlightColor = warnTint,
                            isActive = alertsEnabled && savedCount > 0
                        )
                        .padding(horizontal = hPad, vertical = vPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    ThemeDecoratedIcon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = "حفظ نقطة تحذير سريعة على الطريق — اضغط للحفظ أو اسحب لتغيير المكان",
                        tint = warnTint,
                        badgeMode = uiStyle.iconBadgeMode,
                        iconSize = iconSize,
                        containerSize = badgeSize
                    )
                    Spacer(modifier = Modifier.width((4f * eff).dp.coerceIn(2.dp, 10.dp)))
                    Text(
                        text = if (savedCount > 0) "تحذير ($savedCount)" else "نقطة تحذير",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = fontSize
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeatherMiddleWidget(
    weather: WeatherUiState,
    selectedCityId: String,
    hasGpsLock: Boolean,
    hudBackgroundAlpha: Float,
    weatherIconStyle: WeatherIconStyle = WeatherIconStyle.VOLUMETRIC_3D,
    weatherScreenEffectStyle: WeatherScreenEffectStyle = WeatherScreenEffectStyle.DYNAMIC_AUTO,
    weatherEffectPreviewMode: WeatherEffectPreviewMode = WeatherEffectPreviewMode.LIVE_AUTO,
    scale: Float = 1.0f,
    isEditMode: Boolean = false,
    onLongPressEdit: (() -> Unit)? = null,
    onSelectWeatherCity: (String) -> Unit,
    onRefreshWeather: () -> Unit,
    onSelectWeatherIconStyle: (WeatherIconStyle) -> Unit = {},
    onSelectWeatherScreenEffectStyle: (WeatherScreenEffectStyle) -> Unit = {},
    onSelectWeatherEffectPreviewMode: (WeatherEffectPreviewMode) -> Unit = {},
    availableWidth: Dp = 248.dp,
    availableHeight: Dp = 78.dp,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val middleAccent = accent.middleIconColor
    val textColors = LocalCockpitTextColors.current
    val uiStyle = LocalCockpitUiStyle.current
    val wScale = clampMiddleWidgetScale(scale)
    var showWeatherCityDialog by remember { mutableStateOf(false) }

    val effectiveWeather = remember(weather, weatherEffectPreviewMode) {
        resolveEffectiveWeatherVisual(weather, weatherEffectPreviewMode)
    }

    val weatherAccent = remember(effectiveWeather.category, effectiveWeather.isDay, middleAccent) {
        when (effectiveWeather.category) {
            EffectiveWeatherCondition.RAIN, EffectiveWeatherCondition.STORM -> Color(0xFF38BDF8)
            EffectiveWeatherCondition.DUST -> Color(0xFFF59E0B)
            EffectiveWeatherCondition.SNOW -> Color(0xFFE0F2FE)
            EffectiveWeatherCondition.CLOUDY -> Color(0xFF94A3B8)
            EffectiveWeatherCondition.CLEAR_DAY -> Color(0xFFFBBF24)
            EffectiveWeatherCondition.CLEAR_NIGHT -> Color(0xFF93C5FD)
        }
    }

    val containerShape = when (weatherIconStyle) {
        WeatherIconStyle.FROSTED_NEON_CAPSULE -> RoundedCornerShape(999.dp)
        WeatherIconStyle.MOTORSPORT_RADAR -> RoundedCornerShape(20.dp)
        else -> uiStyle.cardShape(compact = false)
    }

    val containerBgModifier = when (weatherIconStyle) {
        WeatherIconStyle.MINIMAL_BORDERLESS -> Modifier
        WeatherIconStyle.FROSTED_NEON_CAPSULE -> Modifier
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xCC0B1322),
                        Color(0xB8111B2E)
                    )
                ),
                shape = containerShape
            )
        WeatherIconStyle.MOTORSPORT_RADAR -> Modifier
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0x99080E18),
                        Color(0x55060A12),
                        Color.Transparent
                    )
                )
            )
        WeatherIconStyle.VOLUMETRIC_3D -> Modifier
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        middleAccent.copy(alpha = (hudBackgroundAlpha * 0.22f).coerceIn(0.03f, 0.14f)),
                        Color.Black.copy(alpha = (hudBackgroundAlpha * 0.24f).coerceIn(0.02f, 0.16f)),
                        Color.Transparent
                    )
                )
            )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            color = Color.Transparent,
            shape = containerShape,
            border = if (weatherIconStyle == WeatherIconStyle.FROSTED_NEON_CAPSULE) {
                BorderStroke(1.3.dp, weatherAccent.copy(alpha = 0.72f))
            } else {
                null
            },
            modifier = modifier
                .clip(containerShape)
                .then(
                    if (!isEditMode) {
                        Modifier.combinedClickable(
                            onClick = { showWeatherCityDialog = true },
                            onLongClick = onLongPressEdit
                        )
                    } else {
                        Modifier
                    }
                )
                .then(containerBgModifier)
                .padding(
                    horizontal = if (weatherIconStyle == WeatherIconStyle.FROSTED_NEON_CAPSULE) 12.dp else 6.dp,
                    vertical = 3.dp
                )
                .testTag("weather_pill")
        ) {
            Box(contentAlignment = Alignment.Center) {
                val boxScale = minOf(availableWidth.value / 248f, availableHeight.value / 78f).coerceIn(0.60f, 1.95f)
                val effectiveScale = maxOf(boxScale, wScale * 0.88f).coerceIn(0.60f, 1.85f)
                val iconWidth = (84.dp * effectiveScale).coerceIn(48.dp, 155.dp)
                val iconHeight = (66.dp * effectiveScale).coerceIn(38.dp, 122.dp)
                val tempFontSize = when (weatherIconStyle) {
                    WeatherIconStyle.MINIMAL_BORDERLESS -> (25f * effectiveScale).sp
                    WeatherIconStyle.MOTORSPORT_RADAR -> (22f * effectiveScale).sp
                    else -> (20.5f * effectiveScale).sp
                }

                when (weather) {
                    is WeatherUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WeatherStyledGlyph(
                                style = weatherIconStyle,
                                weatherCode = effectiveWeather.weatherCode,
                                isDay = effectiveWeather.isDay,
                                windSpeedKmh = effectiveWeather.windKmh,
                                weatherAccent = weatherAccent,
                                iconWidth = iconWidth,
                                iconHeight = iconHeight
                            )
                            Text(
                                text = "جاري تحديث الطقس...",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = (11.5f * effectiveScale).sp,
                                    shadow = Shadow(color = Color.Black.copy(alpha = 0.85f), blurRadius = 4f)
                                ),
                                color = textColors.primary
                            )
                        }
                    }

                    is WeatherUiState.Ready -> {
                        val activeCode = effectiveWeather.weatherCode
                        val activeWind = effectiveWeather.windKmh
                        val activeIsDay = effectiveWeather.isDay
                        val activeCondition = effectiveWeather.conditionAr

                        val glowColors = when (effectiveWeather.category) {
                            EffectiveWeatherCondition.RAIN, EffectiveWeatherCondition.STORM ->
                                listOf(Color(0xFF38BDF8).copy(alpha = 0.28f), Color(0xFF60A5FA).copy(alpha = 0.08f), Color.Transparent)
                            EffectiveWeatherCondition.DUST ->
                                listOf(Color(0xFFF59E0B).copy(alpha = 0.28f), Color(0xFFD97706).copy(alpha = 0.08f), Color.Transparent)
                            EffectiveWeatherCondition.CLEAR_DAY ->
                                listOf(Color(0xFFFBBF24).copy(alpha = 0.26f), Color(0xFFF59E0B).copy(alpha = 0.08f), Color.Transparent)
                            else ->
                                listOf(Color(0xFF93C5FD).copy(alpha = 0.22f), Color(0xFF3B82F6).copy(alpha = 0.08f), Color.Transparent)
                        }
                        val cityTextColor = when (effectiveWeather.category) {
                            EffectiveWeatherCondition.DUST -> Color(0xFFFCD34D)
                            EffectiveWeatherCondition.CLEAR_DAY -> Color(0xFFFDE68A)
                            else -> Color(0xFFBAE6FD)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((8f * effectiveScale.coerceIn(0.75f, 1.25f)).dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (weatherIconStyle != WeatherIconStyle.MINIMAL_BORDERLESS) {
                                    Box(
                                        modifier = Modifier
                                            .size(iconWidth * 1.12f)
                                            .background(Brush.radialGradient(colors = glowColors))
                                    )
                                }
                                WeatherStyledGlyph(
                                    style = weatherIconStyle,
                                    weatherCode = activeCode,
                                    isDay = activeIsDay,
                                    windSpeedKmh = activeWind,
                                    weatherAccent = weatherAccent,
                                    iconWidth = iconWidth,
                                    iconHeight = iconHeight
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "${weather.temperatureC}°",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = ChakraPetchFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = tempFontSize,
                                            fontFeatureSettings = "tnum",
                                            shadow = Shadow(
                                                color = Color.Black.copy(alpha = 0.90f),
                                                offset = Offset(0f, 1.5f),
                                                blurRadius = 4f
                                            )
                                        ),
                                        color = if (weatherIconStyle == WeatherIconStyle.MOTORSPORT_RADAR) weatherAccent else Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = weather.cityNameAr,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (13f * effectiveScale).sp,
                                            shadow = Shadow(color = Color.Black.copy(alpha = 0.85f), blurRadius = 4f)
                                        ),
                                        color = cityTextColor,
                                        modifier = Modifier.padding(bottom = 2.dp),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = activeCondition,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = (11f * effectiveScale).sp,
                                            shadow = Shadow(color = Color.Black.copy(alpha = 0.88f), blurRadius = 4f)
                                        ),
                                        color = Color.White.copy(alpha = 0.94f),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Air,
                                            contentDescription = "سرعة الرياح",
                                            tint = if (effectiveWeather.category == EffectiveWeatherCondition.DUST) {
                                                Color(0xFFFBBF24)
                                            } else {
                                                Color(0xFF7DD3FC)
                                            },
                                            modifier = Modifier.size((12.5f * effectiveScale).dp.coerceIn(10.dp, 22.dp))
                                        )
                                        Text(
                                            text = "$activeWind كم/س",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = ChakraPetchFontFamily,
                                                fontSize = (10.5f * effectiveScale).sp,
                                                fontFeatureSettings = "tnum",
                                                shadow = Shadow(color = Color.Black.copy(alpha = 0.88f), blurRadius = 3f)
                                            ),
                                            color = Color.White.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is WeatherUiState.Error -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WeatherStyledGlyph(
                                style = weatherIconStyle,
                                weatherCode = if (weatherEffectPreviewMode != WeatherEffectPreviewMode.LIVE_AUTO) {
                                    effectiveWeather.weatherCode
                                } else {
                                    2
                                },
                                isDay = effectiveWeather.isDay,
                                windSpeedKmh = effectiveWeather.windKmh,
                                weatherAccent = weatherAccent,
                                iconWidth = iconWidth,
                                iconHeight = iconHeight
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = weather.cityNameAr,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = (12.5f * effectiveScale).sp,
                                        shadow = Shadow(color = Color.Black.copy(alpha = 0.85f), blurRadius = 4f)
                                    ),
                                    color = Color(0xFFBAE6FD)
                                )
                                Text(
                                    text = "اضغط لتحديث الطقس والمؤثرات",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (10.5f * effectiveScale).sp,
                                        shadow = Shadow(color = Color.Black.copy(alpha = 0.85f), blurRadius = 3f)
                                    ),
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWeatherCityDialog) {
        WeatherCityDialog(
            selectedCityId = selectedCityId,
            hasGpsLock = hasGpsLock,
            selectedIconStyle = weatherIconStyle,
            selectedEffectStyle = weatherScreenEffectStyle,
            selectedPreviewMode = weatherEffectPreviewMode,
            onSelectIconStyle = onSelectWeatherIconStyle,
            onSelectEffectStyle = onSelectWeatherScreenEffectStyle,
            onSelectPreviewMode = onSelectWeatherEffectPreviewMode,
            onDismiss = { showWeatherCityDialog = false },
            onSelectCity = { cityId ->
                onSelectWeatherCity(cityId)
                showWeatherCityDialog = false
            },
            onRefresh = {
                onRefreshWeather()
                showWeatherCityDialog = false
            }
        )
    }
}

@Composable
private fun WeatherStyledGlyph(
    style: WeatherIconStyle,
    weatherCode: Int,
    isDay: Boolean,
    windSpeedKmh: Int,
    weatherAccent: Color,
    iconWidth: Dp,
    iconHeight: Dp
) {
    when (style) {
        WeatherIconStyle.VOLUMETRIC_3D -> {
            LargeDynamicWeatherCanvas(
                weatherCode = weatherCode,
                isDay = isDay,
                windSpeedKmh = windSpeedKmh,
                minimalOutline = false,
                modifier = Modifier.size(width = iconWidth, height = iconHeight)
            )
        }

        WeatherIconStyle.MINIMAL_BORDERLESS -> {
            LargeDynamicWeatherCanvas(
                weatherCode = weatherCode,
                isDay = isDay,
                windSpeedKmh = windSpeedKmh,
                minimalOutline = true,
                modifier = Modifier.size(width = iconWidth, height = iconHeight)
            )
        }

        WeatherIconStyle.MOTORSPORT_RADAR -> {
            val radarTransition = rememberInfiniteTransition(label = "weather_radar_ring")
            val sweepDegState = radarTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4800, easing = LinearEasing)
                ),
                label = "radar_sweep"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(width = iconWidth, height = iconHeight)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rad = minOf(size.width, size.height) * 0.45f
                    drawCircle(
                        color = weatherAccent.copy(alpha = 0.25f),
                        radius = rad,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawArc(
                        color = weatherAccent,
                        startAngle = sweepDegState.value,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = Offset(center.x - rad, center.y - rad),
                        size = Size(rad * 2f, rad * 2f),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                LargeDynamicWeatherCanvas(
                    weatherCode = weatherCode,
                    isDay = isDay,
                    windSpeedKmh = windSpeedKmh,
                    minimalOutline = false,
                    modifier = Modifier.size(width = iconWidth * 0.72f, height = iconHeight * 0.72f)
                )
            }
        }

        WeatherIconStyle.FROSTED_NEON_CAPSULE -> {
            LargeDynamicWeatherCanvas(
                weatherCode = weatherCode,
                isDay = isDay,
                windSpeedKmh = windSpeedKmh,
                minimalOutline = false,
                modifier = Modifier.size(width = iconWidth * 0.90f, height = iconHeight * 0.90f)
            )
        }
    }
}

@Composable
private fun LargeDynamicWeatherCanvas(
    weatherCode: Int,
    isDay: Boolean,
    windSpeedKmh: Int,
    minimalOutline: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isRain = weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82)
    val isStorm = weatherCode in listOf(95, 96, 99)
    val isSnow = weatherCode in listOf(71, 73, 75)
    val isDust = weatherCode in listOf(45, 48) || (!isRain && !isStorm && !isSnow && windSpeedKmh >= 28)
    val isClear = weatherCode == 0 && !isDust
    val needsSunSpin = isClear && isDay
    val needsCloudDrift = !isClear && !isDust
    val needsParticles = isRain || isStorm || isSnow || isDust
    val needsWind = (windSpeedKmh >= 14 && !isClear) || isDust

    val transition = if (needsSunSpin || needsCloudDrift || needsParticles || needsWind) {
        rememberInfiniteTransition(label = "hero_weather_fx")
    } else null

    val spinDegState = if (needsSunSpin && transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing)),
            label = "weather_sun_spin"
        )
    } else null
    val cloudDriftState = if (needsCloudDrift && transition != null) {
        transition.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(tween(3200), repeatMode = RepeatMode.Reverse),
            label = "weather_cloud_drift"
        )
    } else null
    val particlePhaseState = if (needsParticles && transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing)),
            label = "weather_particles"
        )
    } else null
    val windPhaseState = if (needsWind && transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(if (windSpeedKmh >= 20) 1400 else 2200, easing = LinearEasing)),
            label = "weather_wind"
        )
    } else null
    val windPath = remember { Path() }
    val boltPath = remember { Path() }

    Canvas(modifier = modifier) {
        val spinDeg = spinDegState?.value ?: 0f
        val cloudDrift = cloudDriftState?.value ?: 0f
        val particlePhase = particlePhaseState?.value ?: 0f
        val windPhase = windPhaseState?.value ?: 0f
        val w = size.width
        val h = size.height
        val cx = w * 0.48f
        val cy = h * 0.44f

        if (isClear && isDay) {
            rotate(degrees = spinDeg, pivot = Offset(cx, cy)) {
                for (i in 0 until 10) {
                    val ang = (i * 36.0) * (PI / 180.0)
                    val rIn = h * 0.25f
                    val rOut = h * 0.42f
                    drawLine(
                        color = Color(0xFFF59E0B).copy(alpha = 0.90f),
                        start = Offset(cx + (cos(ang) * rIn).toFloat(), cy + (sin(ang) * rIn).toFloat()),
                        end = Offset(cx + (cos(ang) * rOut).toFloat(), cy + (sin(ang) * rOut).toFloat()),
                        strokeWidth = (if (minimalOutline) 2.0f else 2.6f).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            if (minimalOutline) {
                drawCircle(
                    color = Color(0xFFFBBF24),
                    radius = h * 0.21f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.4.dp.toPx())
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF8DC), Color(0xFFFBBF24), Color(0xFFF59E0B)),
                        center = Offset(cx, cy),
                        radius = h * 0.28f
                    ),
                    radius = h * 0.24f,
                    center = Offset(cx, cy)
                )
            }
        } else if (isClear && !isDay) {
            if (minimalOutline) {
                drawArc(
                    color = Color(0xFFBAE6FD),
                    startAngle = 35f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(cx - h * 0.22f, cy - h * 0.22f),
                    size = Size(h * 0.44f, h * 0.44f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                drawCircle(
                    color = Color(0xFFFEF08A),
                    radius = h * 0.24f,
                    center = Offset(cx - w * 0.04f, cy)
                )
                drawCircle(
                    color = Color(0xCC09101D),
                    radius = h * 0.21f,
                    center = Offset(cx + w * 0.08f, cy - h * 0.07f)
                )
            }
            val starA = 0.40f + abs(cloudDrift) / 4f * 0.60f
            drawCircle(Color(0xFFBAE6FD).copy(alpha = starA), 2.3.dp.toPx(), Offset(w * 0.82f, h * 0.22f))
            drawCircle(Color.White.copy(alpha = 1f - starA * 0.35f), 1.9.dp.toPx(), Offset(w * 0.20f, h * 0.28f))
            drawCircle(Color(0xFFFEF08A).copy(alpha = starA), 1.7.dp.toPx(), Offset(w * 0.74f, h * 0.56f))
        } else if (isDust) {
            // Swirling desert dust storm icon: hazy amber sun + horizontal wind/sand streams
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.75f), Color(0xFFF59E0B).copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(cx + w * 0.12f, cy - h * 0.14f),
                    radius = h * 0.26f
                ),
                radius = h * 0.22f,
                center = Offset(cx + w * 0.12f, cy - h * 0.14f)
            )
            for (row in 0..2) {
                val yBase = h * (0.36f + row * 0.17f)
                val shift = ((windPhase + row * 0.32f) % 1f) * w * 0.22f
                val sx = w * 0.10f + shift
                windPath.reset()
                windPath.moveTo(sx, yBase)
                windPath.cubicTo(
                    sx + w * 0.20f,
                    yBase - 4.dp.toPx(),
                    sx + w * 0.36f,
                    yBase + 4.dp.toPx(),
                    sx + w * 0.55f,
                    yBase - 1.dp.toPx()
                )
                drawPath(
                    path = windPath,
                    color = if (row % 2 == 0) Color(0xFFFCD34D) else Color(0xFFF59E0B).copy(alpha = 0.85f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            for (i in 0..5) {
                val frac = (particlePhase + i * 0.16f) % 1f
                val px = w * 0.14f + frac * w * 0.72f
                val py = h * (0.28f + (i % 3) * 0.22f)
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.90f - frac * 0.35f),
                    radius = (1.8f + (i % 2) * 0.8f).dp.toPx(),
                    center = Offset(px, py)
                )
            }
        } else {
            if (weatherCode in listOf(1, 2)) {
                if (isDay) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFF3C4), Color(0xFFFBBF24), Color(0xFFF59E0B).copy(alpha = 0.85f))
                        ),
                        radius = h * 0.18f,
                        center = Offset(cx + w * 0.18f, cy - h * 0.14f)
                    )
                } else {
                    drawCircle(
                        color = Color(0xFFFEF08A),
                        radius = h * 0.17f,
                        center = Offset(cx + w * 0.16f, cy - h * 0.15f)
                    )
                    drawCircle(
                        color = Color(0xCC09101D),
                        radius = h * 0.14f,
                        center = Offset(cx + w * 0.23f, cy - h * 0.20f)
                    )
                }
            }

            val driftPx = cloudDrift.dp.toPx() * 0.55f
            if (minimalOutline) {
                val strokeColor = if (isStorm || isRain) Color(0xFF7DD3FC) else Color(0xFFE2E8F0)
                drawCircle(strokeColor, h * 0.16f, Offset(cx - w * 0.12f + driftPx, cy + h * 0.02f), style = Stroke(2.2.dp.toPx()))
                drawCircle(strokeColor, h * 0.20f, Offset(cx + w * 0.03f + driftPx, cy - h * 0.05f), style = Stroke(2.2.dp.toPx()))
                drawCircle(strokeColor, h * 0.14f, Offset(cx + w * 0.20f + driftPx, cy + h * 0.03f), style = Stroke(2.2.dp.toPx()))
            } else {
                val backCloudColor = if (isStorm) Color(0xFF64748B).copy(alpha = 0.75f) else Color(0xFF94A3B8).copy(alpha = 0.68f)
                drawCircle(backCloudColor, h * 0.17f, Offset(cx - w * 0.20f - driftPx * 0.6f, cy - h * 0.06f))
                drawCircle(backCloudColor, h * 0.20f, Offset(cx - driftPx * 0.6f, cy - h * 0.12f))

                val mainCloudTop = if (isStorm) Color(0xFF94A3B8) else Color(0xFFF8FAFC)
                val mainCloudBase = if (isStorm) Color(0xFF475569) else Color(0xFFCBD5E1)
                drawCircle(mainCloudBase, h * 0.18f, Offset(cx - w * 0.14f + driftPx, cy + h * 0.03f))
                drawCircle(mainCloudTop, h * 0.22f, Offset(cx + w * 0.03f + driftPx, cy - h * 0.03f))
                drawCircle(mainCloudBase, h * 0.16f, Offset(cx + w * 0.21f + driftPx, cy + h * 0.04f))
            }
        }

        if ((!isClear && !isDust) || windSpeedKmh >= 14) {
            if (!isDust) {
                val streakAlpha = if (windSpeedKmh >= 18) 0.76f else 0.46f
                for (row in 0..1) {
                    val yBase = h * (0.64f + row * 0.14f)
                    val shift = ((windPhase + row * 0.4f) % 1f) * w * 0.34f
                    val startX = w * 0.08f + shift
                    windPath.reset()
                    windPath.moveTo(startX, yBase)
                    windPath.cubicTo(
                        startX + w * 0.16f,
                        yBase - 3.dp.toPx(),
                        startX + w * 0.26f,
                        yBase + 3.dp.toPx(),
                        startX + w * 0.42f,
                        yBase - 1.dp.toPx()
                    )
                    drawPath(
                        path = windPath,
                        color = Color(0xFFE0F2FE).copy(alpha = streakAlpha),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        if (isRain || isStorm) {
            for (i in 0..5) {
                val frac = (particlePhase + i * 0.18f) % 1f
                val startX = w * (0.20f + i * 0.11f) - frac * 5.dp.toPx()
                val startY = h * 0.56f + frac * h * 0.32f
                drawLine(
                    color = if (i % 2 == 0) Color(0xFF38BDF8) else Color(0xFFBAE6FD),
                    start = Offset(startX, startY),
                    end = Offset(startX - 4.dp.toPx(), startY + 8.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        if (isStorm) {
            val flashAlpha = if (particlePhase > 0.65f || particlePhase in 0.2f..0.28f) 1f else 0.25f
            boltPath.reset()
            boltPath.moveTo(cx + w * 0.02f, cy + h * 0.08f)
            boltPath.lineTo(cx - w * 0.09f, cy + h * 0.28f)
            boltPath.lineTo(cx + w * 0.02f, cy + h * 0.28f)
            boltPath.lineTo(cx - w * 0.07f, cy + h * 0.48f)
            drawPath(
                path = boltPath,
                color = Color(0xFFFDE047).copy(alpha = flashAlpha),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        if (isSnow) {
            for (i in 0..4) {
                val frac = (particlePhase + i * 0.22f) % 1f
                val sx = w * (0.24f + i * 0.13f) + sin(frac * PI * 2.0).toFloat() * 3.dp.toPx()
                val sy = h * 0.58f + frac * h * 0.34f
                drawCircle(
                    color = Color.White.copy(alpha = 1f - frac * 0.5f),
                    radius = 2.2.dp.toPx(),
                    center = Offset(sx, sy)
                )
            }
        }
    }
}

@Composable
private fun SpeedAndStreetAlertOverlay(
    isOverSpeedLimit: Boolean,
    engineTempAlertActive: Boolean,
    gearboxTempAlertActive: Boolean,
    tirePressureAlertActive: Boolean,
    lowTireAlertSummaryAr: String,
    engineTempC: Int,
    engineTempWarningC: Int,
    gearboxTempC: Int,
    gearboxTempWarningC: Int,
    tirePressureAlertPsi: Int,
    showStreetEntryAlert: Boolean,
    currentStreetName: String?,
    currentSpeedKmh: Int,
    speedLimitKmh: Int,
    isGpsLimitActive: Boolean,
    maintenanceAlert: MaintenanceReminderBanner?,
    isAlertTonePlaying: Boolean,
    appUpdate: AppUpdateUiBundle,
    accentColor: Color,
    glassColor: Color,
    onStopAlertTone: () -> Unit,
    onDismissAlerts: () -> Unit,
    onDismissTireAlert: () -> Unit,
    onTriggerOneTapUpdate: (String?) -> Unit,
    onInstallUpdateFallback: (ApkDownloadResult.ReadyToInstall) -> Unit,
    onDismissUpdateBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showAppUpdateBanner = when (appUpdate.installState) {
        is ApkInstallUiState.Downloading,
        is ApkInstallUiState.NeedsInstallPermission,
        is ApkInstallUiState.Installing,
        is ApkInstallUiState.Failed -> true
        ApkInstallUiState.Idle,
        ApkInstallUiState.Success ->
            appUpdate.checkState is UpdateCheckState.UpdateAvailable && !appUpdate.isBannerDismissed
    }
    val showAny = tirePressureAlertActive ||
        engineTempAlertActive ||
        gearboxTempAlertActive ||
        isOverSpeedLimit ||
        maintenanceAlert != null ||
        showAppUpdateBanner ||
        (showStreetEntryAlert && !currentStreetName.isNullOrBlank())

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AnimatedVisibility(visible = showAny, modifier = modifier) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (tirePressureAlertActive) {
                    val pulseTransition = rememberInfiniteTransition(label = "tire_alert_pulse")
                    val pulseAlphaState = pulseTransition.animateFloat(
                        initialValue = 0.72f,
                        targetValue = 0.98f,
                        animationSpec = infiniteRepeatable(tween(480), repeatMode = RepeatMode.Reverse),
                        label = "tire_pulse_alpha"
                    )
                    Surface(
                        color = StatusCritical,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.8.dp, Color.White),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .graphicsLayer { alpha = pulseAlphaState.value }
                            .testTag("tire_pressure_warning_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.TireRepair,
                                contentDescription = "تحذير ضغط الإطارات",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "تحذير: انخفاض ضغط الإطارات ($tirePressureAlertPsi PSI فأقل)!",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text(
                                    text = "${lowTireAlertSummaryAr.ifBlank { "إطار منخفض" }} • الحد المسموح 30 PSI فأكثر",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ChakraPetchFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = Color.White.copy(alpha = 0.95f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onDismissTireAlert)
                                    .testTag("tire_alert_manual_close_button"),
                                color = Color.Black.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق التنبيه", tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text("إغلاق", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                }
                            }
                        }
                    }
                }

                if (engineTempAlertActive) {
                    Surface(
                        color = StatusCritical.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier.testTag("engine_temp_warning_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.DeviceThermostat, contentDescription = "تحذير حرارة المكينة", tint = Color.White, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "تحذير: ارتفاع حرارة المكينة (${engineTempC}°C)!",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text(
                                    text = "تجاوزت الحد المضبوط (${engineTempWarningC}°C) • تنبيه 5 ثوانٍ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.94f)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDismissAlerts),
                                color = Color.Black.copy(alpha = 0.35f),
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق التنبيه", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                if (gearboxTempAlertActive) {
                    Surface(
                        color = Color(0xFFD97706).copy(alpha = 0.94f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier.testTag("gearbox_temp_warning_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "تحذير حرارة القير", tint = Color.White, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "تحذير: ارتفاع حرارة القير (${gearboxTempC}°C)!",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text(
                                    text = "تجاوزت الحد المضبوط (${gearboxTempWarningC}°C) • تنبيه 5 ثوانٍ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.94f)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDismissAlerts),
                                color = Color.Black.copy(alpha = 0.35f),
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق التنبيه", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                when {
                    isOverSpeedLimit -> {
                        val pulseTransition = rememberInfiniteTransition(label = "overspeed_pulse")
                        val pulseAlphaState = pulseTransition.animateFloat(
                            initialValue = 0.52f,
                            targetValue = 0.96f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(520),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulse_alpha"
                        )
                        Surface(
                            color = StatusCritical,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .graphicsLayer { alpha = pulseAlphaState.value }
                                .testTag("overspeed_warning_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Warning,
                                    contentDescription = "تحذير تجاوز السرعة",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "تنبيه: تجاوزت السرعة المحددة ($speedLimitKmh كم/س)!",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = buildString {
                                            if (!currentStreetName.isNullOrBlank()) {
                                                append("الشارع: $currentStreetName • ")
                                            }
                                            append("سرعتك الحالية: $currentSpeedKmh كم/س")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = ChakraPetchFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = Color.White.copy(alpha = 0.94f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isAlertTonePlaying && !tirePressureAlertActive) {
                                    Surface(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onStopAlertTone),
                                        color = Color.Black.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.VolumeOff, contentDescription = "كتم المنبه", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onDismissAlerts),
                                    color = Color.Black.copy(alpha = 0.35f),
                                    shape = CircleShape
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق التنبيه", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    maintenanceAlert != null -> {
                        val bg = if (maintenanceAlert.isCritical) StatusCritical.copy(alpha = 0.92f) else glassColor.copy(alpha = 0.92f)
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.4.dp, if (maintenanceAlert.isCritical) Color.White else accentColor),
                            shadowElevation = 8.dp,
                            modifier = Modifier.testTag("maintenance_reminder_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Build,
                                    contentDescription = "تذكير الصيانة",
                                    tint = if (maintenanceAlert.isCritical) Color.White else accentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = maintenanceAlert.titleAr,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = maintenanceAlert.detailAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (maintenanceAlert.isCritical) Color.White.copy(alpha = 0.92f) else accentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onDismissAlerts),
                                    color = Color.Black.copy(alpha = 0.35f),
                                    shape = CircleShape
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق التنبيه", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    !currentStreetName.isNullOrBlank() && showStreetEntryAlert -> {
                        Surface(
                            color = glassColor.copy(alpha = 0.90f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.85f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier.testTag("street_entry_alert_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = "إشعار دخول شارع",
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = "دخول: $currentStreetName",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isGpsLimitActive) {
                                            "السرعة المحددة بالشارع (GPS): $speedLimitKmh كم/س"
                                        } else {
                                            "نطاق السرعة المضبوط: $speedLimitKmh كم/س"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = ChakraPetchFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = accentColor
                                    )
                                }
                                Surface(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onDismissAlerts),
                                    color = Color.Black.copy(alpha = 0.25f),
                                    shape = CircleShape
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = TextPrimary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (showAppUpdateBanner) {
                    val bannerContext = LocalContext.current
                    val dlState = appUpdate.installState
                    val available = appUpdate.checkState as? UpdateCheckState.UpdateAvailable
                    val borderColor = when (dlState) {
                        is ApkInstallUiState.Failed -> StatusCritical
                        is ApkInstallUiState.NeedsInstallPermission -> Color(0xFFF59E0B)
                        else -> StatusOptimal
                    }
                    Surface(
                        color = glassColor.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.4.dp, borderColor),
                        shadowElevation = 8.dp,
                        modifier = Modifier.testTag("home_app_update_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "تنبيه تحديث التطبيق",
                                tint = borderColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                when (dlState) {
                                    is ApkInstallUiState.Downloading -> {
                                        val pctText = if (dlState.totalBytes > 0L) {
                                            val pct = ((dlState.downloadedBytes * 100f) / dlState.totalBytes)
                                                .roundToInt()
                                                .coerceIn(0, 100)
                                            "$pct%"
                                        } else {
                                            "${(dlState.downloadedBytes / (1024 * 1024f)).roundToInt()} MB"
                                        }
                                        Text(
                                            text = "جارٍ تنزيل التحديث الجديد ($pctText)...",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "سيتم تشغيل التثبيت تلقائياً فور اكتمال التحقق",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusOptimal
                                        )
                                    }

                                    is ApkInstallUiState.NeedsInstallPermission -> {
                                        Text(
                                            text = "تم تنزيل التحديث (v${dlState.readyApk.versionName} #${dlState.readyApk.versionCode})",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "اضغط تثبيت مباشر أو فعّل إذن المصادر غير المعروفة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFFBBF24)
                                        )
                                    }

                                    is ApkInstallUiState.Installing -> {
                                        Text(
                                            text = "جاهز للتثبيت (v${dlState.readyApk.versionName} #${dlState.readyApk.versionCode})",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "وافق على نافذة التثبيت الظاهرة على الشاشة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentColor
                                        )
                                    }

                                    is ApkInstallUiState.Failed -> {
                                        Text(
                                            text = "تعذر إكمال التحديث",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = StatusCritical
                                        )
                                        Text(
                                            text = dlState.messageAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    else -> {
                                        val verText = available?.let {
                                            "v${it.latestVersionName}" + (it.latestVersionCode?.let { c -> " #$c" } ?: "")
                                        } ?: ""
                                        Text(
                                            text = "يتوفر تحديث جديد ($verText) ✓",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = StatusOptimal
                                        )
                                        Text(
                                            text = "اضغط تحديث الآن للتنزيل والتثبيت بضغطة زر",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }

                            when (dlState) {
                                is ApkInstallUiState.Downloading -> Unit

                                is ApkInstallUiState.NeedsInstallPermission -> {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onInstallUpdateFallback(dlState.readyApk) }
                                            .testTag("home_install_fallback_button"),
                                        color = StatusOptimal,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "تثبيت الآن",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ObsidianBlack
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { AppUpdateInstaller.openUnknownSourcesSettings(bannerContext) },
                                        color = Color(0xFFF59E0B),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "الإذن",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ObsidianBlack
                                            )
                                        }
                                    }
                                }

                                is ApkInstallUiState.Installing -> {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onInstallUpdateFallback(dlState.readyApk) },
                                        color = accentColor,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "فتح المثبّت",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ObsidianBlack
                                            )
                                        }
                                    }
                                }

                                is ApkInstallUiState.Failed -> {
                                    if (dlState.isSignatureConflict) {
                                        Surface(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { AppUpdateInstaller.requestAppUninstall(bannerContext) }
                                                .testTag("home_uninstall_conflict_button"),
                                            color = Color(0xFFF59E0B),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "حذف القديمة",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = ObsidianBlack
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val ready = dlState.readyApk
                                                    if (ready != null) {
                                                        onInstallUpdateFallback(ready)
                                                    } else {
                                                        onTriggerOneTapUpdate(available?.apkDownloadUrl)
                                                    }
                                                },
                                            color = accentColor,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (dlState.readyApk != null) "تثبيت بديل" else "إعادة المحاولة",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = ObsidianBlack
                                                )
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onTriggerOneTapUpdate(available?.apkDownloadUrl) }
                                            .testTag("home_update_now_button"),
                                        color = StatusOptimal,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "تحديث الآن",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = ObsidianBlack
                                            )
                                        }
                                    }
                                }
                            }

                            if (dlState !is ApkInstallUiState.Downloading) {
                                Surface(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onDismissUpdateBanner)
                                        .testTag("dismiss_home_update_banner_button"),
                                    color = Color.Black.copy(alpha = 0.25f),
                                    shape = CircleShape
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "إغلاق تنبيه التحديث",
                                            tint = TextPrimary,
                                            modifier = Modifier.size(16.dp)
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
}

@Composable
private fun HomeSpeedometerWidget(
    speedKmh: Int,
    rpm: Int,
    odometerKm: Double,
    speedLimitKmh: Int,
    isGpsLimitActive: Boolean,
    currentStreetName: String?,
    gpsAutoSpeedLimit: Boolean,
    speedAlertSoundEnabled: Boolean,
    style: SpeedometerStyle,
    size: SpeedometerSize,
    barColorPreset: SpeedometerBarColorPreset,
    barColor: Color,
    customScale: Float,
    isOverLimit: Boolean,
    accentColor: Color,
    secondaryAccentColor: Color,
    glassColor: Color,
    hudBackgroundStyle: HudBackgroundStyle,
    hudBackgroundAlpha: Float,
    onCycleSpeedometerStyle: () -> Unit,
    onSelectSpeedometerStyle: (SpeedometerStyle) -> Unit,
    onSelectSpeedometerSize: (SpeedometerSize) -> Unit,
    onSelectSpeedometerBarColor: (SpeedometerBarColorPreset) -> Unit,
    onLiveScalePreview: (Float) -> Unit = {},
    onSetSpeedometerScale: (Float) -> Unit,
    onSelectHudBackgroundStyle: (HudBackgroundStyle) -> Unit,
    onHudBackgroundAlphaChange: (Float) -> Unit,
    onCycleStreetSpeedLimit: () -> Unit,
    onToggleGpsAutoSpeedLimit: (Boolean) -> Unit,
    onToggleSpeedAlertSound: (Boolean) -> Unit,
    availableWidth: Dp = 180.dp,
    availableHeight: Dp = 180.dp,
    modifier: Modifier = Modifier
) {
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var dragScale by remember(customScale) { mutableFloatStateOf(clampMiddleWidgetScale(customScale, "speedometer")) }
    var isResizing by remember { mutableStateOf(false) }
    val activeScale = clampMiddleWidgetScale(dragScale, "speedometer")
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val animatedSpeed by animateFloatAsState(
        targetValue = speedKmh.toFloat().coerceIn(0f, 220f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "floating_speed"
    )
    val gaugeColor = if (isOverLimit) StatusCritical else barColor
    val gaugeBrush = remember(gaugeColor, barColorPreset, secondaryAccentColor, isOverLimit) {
        Brush.linearGradient(
            colors = when {
                isOverLimit -> listOf(StatusCritical, Color(0xFFFF8A65))
                barColorPreset == SpeedometerBarColorPreset.THEME_AUTO -> listOf(gaugeColor, secondaryAccentColor, gaugeColor)
                else -> listOf(gaugeColor.copy(alpha = 0.85f), gaugeColor, Color.White.copy(alpha = 0.85f))
            }
        )
    }

    // Borderless, Open-Canvas Speedometer seamlessly scaling to the slot bounds (up to 500%)
    Box(
        modifier = modifier.testTag("floating_speedometer_overlay"),
        contentAlignment = Alignment.Center
    ) {
        val maxAvail = min(availableWidth * 0.92f, availableHeight * 0.90f).coerceAtLeast(106.dp)
        val rawTargetDial = (maxAvail * 0.90f).coerceIn(104.dp, maxAvail)
        val dialSize by animateDpAsState(
            targetValue = rawTargetDial,
            animationSpec = spring(stiffness = if (isResizing) Spring.StiffnessHigh else Spring.StiffnessMediumLow),
            label = "borderless_dial_size"
        )
        val speedFontSp = (dialSize.value * 0.30f).coerceIn(28f, 260f).sp
        val unitFontSp = (dialSize.value * 0.058f).coerceIn(9.5f, 44f).sp

        // Wide ambient radial halo fading cleanly to transparent (zero borders or rectangular box)
        Box(
            modifier = Modifier
                .size(dialSize * 1.18f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            (if (isOverLimit) StatusCritical else accentColor).copy(alpha = 0.20f),
                            secondaryAccentColor.copy(alpha = 0.07f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Subtle floating Resize & Tune buttons at top corner (zero enclosing box)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .pointerInput(isRtl) {
                        detectDragGestures(
                            onDragStart = { isResizing = true },
                            onDragEnd = {
                                isResizing = false
                                onSetSpeedometerScale(dragScale)
                            },
                            onDragCancel = {
                                isResizing = false
                                onSetSpeedometerScale(dragScale)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val horizontalDir = if (isRtl) -1f else 1f
                                val divisor = if (dragScale >= 2.0f) 140f else 200f
                                val delta = (-dragAmount.y + dragAmount.x * horizontalDir) / divisor
                                dragScale = clampMiddleWidgetScale(dragScale + delta, "speedometer")
                                onLiveScalePreview(dragScale)
                            }
                        )
                    }
                    .testTag("speedometer_drag_resize_handle"),
                shape = CircleShape,
                color = if (isResizing) accentColor else Color.Black.copy(alpha = 0.24f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "اسحب لتكبير أو تصغير عداد السرعة",
                        tint = if (isResizing) ObsidianBlack else accentColor.copy(alpha = 0.90f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable { showCustomizeDialog = true }
                    .testTag("speedometer_tune_button"),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.24f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "إعدادات عداد السرعة والتنبيه",
                        tint = accentColor.copy(alpha = 0.90f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        // Giant Borderless Dial + Street Name + GPS Road Speed Sign
        Box(
            modifier = Modifier
                .size(dialSize)
                .clip(CircleShape)
                .clickable(onClick = onCycleSpeedometerStyle)
                .testTag("switch_speedometer_button"),
            contentAlignment = Alignment.Center
        ) {
            MultiStyleSpeedometerDialCanvas(
                style = style,
                animatedSpeed = animatedSpeed,
                rpm = rpm.toFloat(),
                gaugeBrush = gaugeBrush,
                barColor = barColor,
                accentColor = accentColor,
                secondaryColor = secondaryAccentColor,
                isOverLimit = isOverLimit
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Text(
                    text = "${animatedSpeed.toInt()}",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = speedFontSp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.80f),
                            offset = Offset(0f, 2.5f),
                            blurRadius = 6f
                        )
                    ),
                    color = if (isOverLimit) StatusCritical else Color.White
                )
                Text(
                    text = "كم/س",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = unitFontSp,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    ),
                    color = accentColor
                )
            }

            // Total Vehicle Odometer (ممشى السيارة الكامل) cleanly integrated inside bottom mouth of speedometer dial
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.34f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("speedometer_odometer_badge"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "الممشى ${String.format("%,.0f", odometerKm)} كم",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (11.5f * activeScale.coerceIn(0.85f, 2.80f)).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accentColor,
                        maxLines = 1
                    )
                }
            }
        }

        // Subtle street name chip shown only when GPS street name is available
        if (!currentStreetName.isNullOrBlank()) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.30f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("street_speed_zone_chip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isGpsLimitActive) Icons.Rounded.GpsFixed else Icons.Rounded.LocationOn,
                        contentDescription = "الشارع",
                        tint = if (isOverLimit) StatusCritical else accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = currentStreetName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontFeatureSettings = "tnum",
                            fontSize = 10.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isResizing) {
            Surface(
                color = accentColor,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = "${(activeScale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ObsidianBlack,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }

    if (showCustomizeDialog) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AlertDialog(
                onDismissRequest = { showCustomizeDialog = false },
                containerColor = CockpitCard,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = {
                    Text(
                        text = "تخصيص عداد السرعة والتنبيه (${(activeScale * 100).toInt()}%)",
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("speedometer_inline_customizer")
                    ) {
                        Text("الحجم:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SpeedometerSize.entries.forEach { sizeOpt ->
                                val selected = sizeOpt == size
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectSpeedometerSize(sizeOpt) }
                                        .testTag("home_speed_size_${sizeOpt.id}"),
                                    color = if (selected) accentColor else CockpitCardElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) accentColor else CockpitOutline)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = sizeOpt.labelAr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) ObsidianBlack else TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        Text("النمط (${SpeedometerStyle.entries.size} أشكال):", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SpeedometerStyle.entries.forEach { styleOpt ->
                                val selected = styleOpt == style
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectSpeedometerStyle(styleOpt) }
                                        .testTag("home_speed_style_${styleOpt.id}"),
                                    color = if (selected) accentColor else CockpitCardElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) accentColor else CockpitOutline)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = styleOpt.shortLabelAr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) ObsidianBlack else TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        Text("لون شريط العداد:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpeedometerBarColorPreset.entries.forEach { preset ->
                                val selected = preset == barColorPreset
                                val swatch = preset.resolveColor(accentColor)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectSpeedometerBarColor(preset) }
                                        .padding(2.dp)
                                        .testTag("speed_bar_color_${preset.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(swatch),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = preset.labelAr,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = if (selected) accentColor else TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // GPS Auto Speed Limit & Sound Alert toggles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                Text("تحديد سرعة الشارع تلقائياً بـ GPS", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                            Switch(
                                checked = gpsAutoSpeedLimit,
                                onCheckedChange = onToggleGpsAutoSpeedLimit,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBlack,
                                    checkedTrackColor = accentColor
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                                Text("منبه صوتي (5 ثوانٍ) لتجاوز السرعة فقط", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                            Switch(
                                checked = speedAlertSoundEnabled,
                                onCheckedChange = onToggleSpeedAlertSound,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBlack,
                                    checkedTrackColor = accentColor
                                )
                            )
                        }

                        Text(
                            text = "شفافية باقي الأيقونات: ${(hudBackgroundAlpha * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Slider(
                            value = hudBackgroundAlpha.coerceIn(0.05f, 0.85f),
                            onValueChange = onHudBackgroundAlphaChange,
                            valueRange = 0.05f..0.85f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = CockpitOutline
                            ),
                            modifier = Modifier.testTag("home_hud_alpha_slider")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HudBackgroundStyle.entries.forEach { bgStyle ->
                                val selected = bgStyle == hudBackgroundStyle
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectHudBackgroundStyle(bgStyle) }
                                        .testTag("home_hud_bg_${bgStyle.id}"),
                                    color = if (selected) accentColor else bgStyle.swatchColor.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) accentColor else CockpitOutline)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = bgStyle.labelAr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) ObsidianBlack else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    val speedDialogCtx = LocalContext.current
                    TextButton(
                        onClick = {
                            android.widget.Toast.makeText(speedDialogCtx, "تم حفظ إعدادات عداد السرعة ✓", android.widget.Toast.LENGTH_SHORT).show()
                            showCustomizeDialog = false
                        }
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = "حفظ", tint = accentColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حفظ", color = accentColor, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}

private data class QuickTileData(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val value: String,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
private fun HomeBottomTelemetryStrip(
    state: CockpitUiState,
    isWide: Boolean,
    fittedTripScale: Float,
    middleBarScale: Float = 1.10f,
    hudAlpha: Float,
    glassColor: Color,
    isEditLayoutMode: Boolean,
    onEnterEditLayoutMode: () -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveTile: (String, Int) -> Unit,
    onSwapTiles: (String, String) -> Unit,
    onSetTripScale: (Float) -> Unit,
    onToggleTripBackgroundTracking: (Boolean) -> Unit,
    onResetTripA: () -> Unit,
    onResetTripB: () -> Unit,
    onResetAllTrips: () -> Unit,
    onResetAllIncludingOdometer: () -> Unit,
    onNavigate: (CockpitDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabColors = state.settings.tabColors
    val settings = state.settings
    val oilRemaining = state.maintenanceCards.firstOrNull { it.entity.id == "engine_oil" }?.remainingPercent ?: 100
    val accent = LocalCockpitAccent.current
    val uiStyle = LocalCockpitUiStyle.current
    val iconSet = uiStyle.iconSet
    var selectedSwapTileKey by remember(isEditLayoutMode) { mutableStateOf<String?>(null) }

    val engineColor = when {
        state.telemetry.engineTempC >= settings.engineTempWarningC -> StatusCritical
        state.telemetry.engineTempC >= settings.engineTempWarningC - 5 -> com.example.ui.theme.StatusCaution
        accent.hasCustomMiddleIcons -> accent.middleIconColor
        else -> tabColors.vehicle
    }
    val engineTile = if (settings.showTileEngineTemp) {
        QuickTileData(
            key = "tile_engine_temp",
            icon = iconSet.engineTemp,
            title = "حرارة المحرك",
            value = "${state.telemetry.engineTempC}°C",
            color = engineColor,
            onClick = { onNavigate(CockpitDestination.VEHICLE) }
        )
    } else null

    val gearboxColor = when {
        state.telemetry.gearboxTempC >= settings.gearboxTempWarningC -> StatusCritical
        state.telemetry.gearboxTempC >= settings.gearboxTempWarningC - 5 -> com.example.ui.theme.StatusCaution
        accent.hasCustomMiddleIcons -> accent.middleIconColor
        else -> accent.secondary
    }
    val gearboxTile = if (settings.showTileGearboxTemp) {
        QuickTileData(
            key = "tile_gearbox_temp",
            icon = iconSet.gearboxTemp,
            title = "حرارة القير",
            value = "${state.telemetry.gearboxTempC}°C",
            color = gearboxColor,
            onClick = { onNavigate(CockpitDestination.VEHICLE) }
        )
    } else null

    val minTirePsi = minOf(
        state.telemetry.frontLeftTire.pressurePsi,
        state.telemetry.frontRightTire.pressurePsi,
        state.telemetry.rearLeftTire.pressurePsi,
        state.telemetry.rearRightTire.pressurePsi
    )
    val tireColor = when {
        minTirePsi <= settings.tirePressureAlertPsi -> StatusCritical
        minTirePsi < 30 -> com.example.ui.theme.StatusCaution
        accent.hasCustomMiddleIcons -> accent.middleIconColor
        else -> StatusOptimal
    }
    val tireTile = if (settings.showTileTirePressure) {
        QuickTileData(
            key = "tile_tire_pressure",
            icon = iconSet.tirePressure,
            title = "الإطارات",
            value = if (minTirePsi <= settings.tirePressureAlertPsi) "$minTirePsi PSI !" else "$minTirePsi PSI",
            color = tireColor,
            onClick = { onNavigate(CockpitDestination.VEHICLE) }
        )
    } else null

    val maintTile = if (settings.showTileMaintenance) {
        QuickTileData(
            key = "tile_maintenance",
            icon = iconSet.maintenance,
            title = "تذكير الصيانة",
            value = "الزيت $oilRemaining% متبقي",
            color = if (accent.hasCustomMiddleIcons) accent.middleIconColor else tabColors.maintenance,
            onClick = { onNavigate(CockpitDestination.MAINTENANCE) }
        )
    } else null

    val orderedVisibleKeys = (
        settings.homeBottomTilesOrder + DEFAULT_HOME_BOTTOM_TILES_ORDER.filterNot { it in settings.homeBottomTilesOrder }
    ).distinct().filter { key ->
        when (key) {
            "tile_engine_temp" -> engineTile != null
            "tile_gearbox_temp" -> gearboxTile != null
            "tile_tire_pressure" -> tireTile != null
            "trip_meter" -> settings.showHomeTripMeter
            "tile_maintenance" -> maintTile != null
            else -> false
        }
    }

    fun handleSwapTap(key: String) {
        val current = selectedSwapTileKey
        if (current == null) {
            selectedSwapTileKey = key
        } else if (current == key) {
            selectedSwapTileKey = null
        } else {
            onSwapTiles(current, key)
            selectedSwapTileKey = null
        }
    }

    @Composable
    fun RenderOrderedSlot(key: String, idx: Int, totalCount: Int, slotModifier: Modifier) {
        EditableHomeSlot(
            isEditMode = isEditLayoutMode,
            accentColor = accent.middleIconColor,
            onRemove = { onRemoveWidget(key) },
            slotKey = key,
            isSwapSelected = isEditLayoutMode && selectedSwapTileKey == key,
            canMoveEarlier = idx > 0,
            canMoveLater = idx < totalCount - 1,
            onEnterEditMode = onEnterEditLayoutMode,
            onTapInEditMode = { handleSwapTap(key) },
            onMoveEarlier = { onMoveTile(key, -1) },
            onMoveLater = { onMoveTile(key, 1) },
            modifier = slotModifier
        ) {
            when (key) {
                "trip_meter" -> HomeTripMeterWidget(
                    tripKm = settings.tripKm,
                    tripElapsedSeconds = state.liveTripElapsedSeconds,
                    odometerKm = settings.odometerKm,
                    customScale = fittedTripScale,
                    tripBackgroundTrackingEnabled = settings.tripBackgroundTrackingEnabled,
                    isBackgroundTripTrackerRunning = state.isBackgroundTripTrackerRunning,
                    accentColor = accent.middleIconColor,
                    secondaryAccentColor = if (accent.hasCustomMiddleIcons) accent.middleIconColor else accent.secondary,
                    glassColor = glassColor,
                    hudBackgroundAlpha = hudAlpha,
                    onSetTripScale = onSetTripScale,
                    onToggleBackgroundTracking = onToggleTripBackgroundTracking,
                    onResetTripA = onResetTripA,
                    onResetAllTrips = onResetAllTrips,
                    onResetAllIncludingOdometer = onResetAllIncludingOdometer,
                    compactStrip = true,
                    middleBarScale = middleBarScale,
                    modifier = Modifier.fillMaxWidth()
                )
                "tile_engine_temp" -> engineTile?.let { tile ->
                    QuickStatTile(tile.icon, tile.title, tile.value, tile.color, glassColor, compactTile = true, middleBarScale = middleBarScale, onClick = tile.onClick, modifier = Modifier.fillMaxWidth())
                }
                "tile_gearbox_temp" -> gearboxTile?.let { tile ->
                    QuickStatTile(tile.icon, tile.title, tile.value, tile.color, glassColor, compactTile = true, middleBarScale = middleBarScale, onClick = tile.onClick, modifier = Modifier.fillMaxWidth())
                }
                "tile_tire_pressure" -> tireTile?.let { tile ->
                    QuickStatTile(tile.icon, tile.title, tile.value, tile.color, glassColor, compactTile = true, middleBarScale = middleBarScale, onClick = tile.onClick, modifier = Modifier.fillMaxWidth())
                }
                "tile_maintenance" -> maintTile?.let { tile ->
                    QuickStatTile(tile.icon, tile.title, tile.value, tile.color, glassColor, compactTile = false, middleBarScale = middleBarScale, onClick = tile.onClick, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    fun weightForTileKey(key: String): Float = when (key) {
        "trip_meter" -> 1.22f
        "tile_maintenance" -> 0.96f
        "tile_tire_pressure" -> 0.78f
        else -> 0.86f
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (isWide) {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                orderedVisibleKeys.forEachIndexed { idx, key ->
                    RenderOrderedSlot(
                        key = key,
                        idx = idx,
                        totalCount = orderedVisibleKeys.size,
                        slotModifier = Modifier.weight(weightForTileKey(key))
                    )
                }
            }
        } else {
            val firstRow = orderedVisibleKeys.take(3)
            val secondRow = orderedVisibleKeys.drop(3)
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (firstRow.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        firstRow.forEach { key ->
                            val globalIdx = orderedVisibleKeys.indexOf(key)
                            RenderOrderedSlot(
                                key = key,
                                idx = globalIdx,
                                totalCount = orderedVisibleKeys.size,
                                slotModifier = Modifier.weight(weightForTileKey(key))
                            )
                        }
                    }
                }
                if (secondRow.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        secondRow.forEach { key ->
                            val globalIdx = orderedVisibleKeys.indexOf(key)
                            RenderOrderedSlot(
                                key = key,
                                idx = globalIdx,
                                totalCount = orderedVisibleKeys.size,
                                slotModifier = Modifier.weight(weightForTileKey(key))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatTile(
    icon: ImageVector,
    title: String,
    value: String,
    color: Color,
    glassColor: Color,
    compactTile: Boolean = false,
    middleBarScale: Float = 1.10f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColors = LocalCockpitTextColors.current
    val uiStyle = LocalCockpitUiStyle.current
    val tileShape = uiStyle.cardShape(compact = false)
    val mScale = middleBarScale.coerceIn(0.75f, 1.45f)
    val textScale = mScale.coerceIn(0.84f, 1.28f)
    Surface(
        modifier = modifier
            .heightIn(min = (58f * mScale).dp.coerceAtLeast(48.dp))
            .clip(tileShape)
            .clickable(onClick = onClick),
        color = glassColor.copy(alpha = (glassColor.alpha + 0.10f).coerceAtMost(0.86f)),
        shape = tileShape,
        border = BorderStroke(uiStyle.borderWidthDp.dp, color.copy(alpha = 0.48f))
    ) {
        Column(
            modifier = Modifier
                .themeSurfaceDecorator(
                    mode = uiStyle.surfaceDecoratorMode,
                    highlightColor = color,
                    isActive = false
                )
                .padding(horizontal = if (compactTile) 7.dp else 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ThemeDecoratedIcon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = color,
                    badgeMode = uiStyle.iconBadgeMode,
                    iconSize = ((if (compactTile) 18f else 20f) * mScale).dp,
                    containerSize = ((if (compactTile) 25f else 28f) * mScale).dp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = ((if (compactTile) 11.5f else 12.5f) * textScale).sp
                    ),
                    color = textColors.heading,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = ((if (compactTile) 14f else 15.5f) * textScale).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = textColors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
