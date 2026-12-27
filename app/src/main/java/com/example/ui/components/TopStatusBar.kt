package com.example.ui.components

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.preferences.DEFAULT_TOP_BAR_ICONS_ORDER
import com.example.data.preferences.HudBackgroundStyle
import com.example.data.preferences.TopIconsAlignment
import com.example.data.preferences.VehicleBrand
import com.example.data.preferences.WeatherEffectPreviewMode
import com.example.data.preferences.WeatherIconStyle
import com.example.data.preferences.WeatherScreenEffectStyle
import com.example.data.preferences.resolveHudGlassColor
import com.example.data.telemetry.SystemConnectivityState
import com.example.data.telemetry.compassDirectionAr
import com.example.data.telemetry.formatCoordinatesCompact
import com.example.data.weather.WeatherPresets
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.example.data.weather.WeatherUiState
import com.example.ui.ClockDateState
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.LocalCockpitUiStyle
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThemeDecoratedIcon
import com.example.ui.theme.themeSurfaceDecorator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TopStatusBar(
    clockDate: ClockDateState,
    weather: WeatherUiState,
    connectivity: SystemConnectivityState,
    hudBackgroundStyle: HudBackgroundStyle,
    hudBackgroundAlpha: Float,
    isMiniMapOpen: Boolean,
    hasGpsLock: Boolean,
    isObdConnected: Boolean = false,
    compassBearingDeg: Float = 0f,
    hasLiveCompassSensor: Boolean = false,
    latitude: Double? = null,
    longitude: Double? = null,
    compassCustomScale: Float = 1.0f,
    selectedCityId: String,
    isCompact: Boolean,
    canNavigateBack: Boolean,
    showTopCompass: Boolean = true,
    showTopWeather: Boolean = true,
    showTopDimensions: Boolean = true,
    showTopConnectivity: Boolean = true,
    showTopMiniMap: Boolean = true,
    showTopLayoutEditor: Boolean = true,
    topBarIconsOrder: List<String> = DEFAULT_TOP_BAR_ICONS_ORDER,
    isEditLayoutMode: Boolean = false,
    topBarAutoMode: Boolean = true,
    topBarIconsAlignment: TopIconsAlignment = TopIconsAlignment.LEFT,
    topBarIconsScale: Float = 1.08f,
    selectedVehicleBrandId: String = "haval",
    enableLogoBitmap: Boolean = true,
    onBackToHome: () -> Unit,
    onOpenVehicleSelector: () -> Unit = {},
    onOpenLayoutEditor: () -> Unit = {},
    onToggleDirectEditMode: () -> Unit = {},
    onSwapTopIcons: (String, String) -> Unit = { _, _ -> },
    onOpenScreenDimensions: () -> Unit,
    onCompassScaleChange: (Float) -> Unit = {},
    onRequestLocationPermission: () -> Unit,
    onOpenObdPicker: () -> Unit = {},
    onToggleMiniMap: () -> Unit,
    onSelectWeatherCity: (String) -> Unit,
    onRefreshWeather: () -> Unit,
    hasVehicleVin: Boolean = false,
    onOpenSmartAdvisor: () -> Unit = {},
    isInteractiveHelpModeEnabled: Boolean = false,
    onOpenHelpCenter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val glassColor = resolveHudGlassColor(hudBackgroundStyle, accent, hudBackgroundAlpha)
    var selectedSwapTopKey by remember(isEditLayoutMode) { mutableStateOf<String?>(null) }

    val activeIconScale = if (topBarAutoMode) {
        if (isCompact) 1.00f else 1.08f
    } else {
        topBarIconsScale.coerceIn(0.75f, 1.45f)
    }
    val horizontalAlign = when {
        topBarAutoMode || topBarIconsAlignment == TopIconsAlignment.AUTO -> {
            if (isCompact) Alignment.Start else Alignment.CenterHorizontally
        }
        topBarIconsAlignment == TopIconsAlignment.LEFT -> Alignment.Start
        topBarIconsAlignment == TopIconsAlignment.CENTER -> Alignment.CenterHorizontally
        topBarIconsAlignment == TopIconsAlignment.RIGHT -> Alignment.End
        else -> Alignment.Start
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
    ) {
        if (isCompact) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HavalLogoHeader(
                            canNavigateBack = canNavigateBack,
                            accentColor = accent.topIconColor,
                            brandId = selectedVehicleBrandId,
                            compact = true,
                            enableLogoBitmap = enableLogoBitmap,
                            onClick = onBackToHome,
                            onFiveSecondHold = onOpenVehicleSelector
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isInteractiveHelpModeEnabled) {
                                TopBarActiveHelpBadgeButton(
                                    accentColor = accent.topIconColor,
                                    onClick = onOpenHelpCenter
                                )
                            }
                            TopClockAndDateBlock(
                                clockDate = clockDate,
                                headingColor = textColors.heading,
                                accentColor = accent.topIconColor,
                                compact = true
                            )
                        }
                    }
                }
                if (showTopLayoutEditor || showTopConnectivity || showTopMiniMap || showTopDimensions || showTopCompass) {
                    TopStatusBarOrderedIconsRow(
                        topBarIconsOrder = topBarIconsOrder,
                        showTopLayoutEditor = showTopLayoutEditor,
                        showTopDimensions = showTopDimensions,
                        showTopCompass = showTopCompass,
                        showTopConnectivity = showTopConnectivity,
                        showTopMiniMap = showTopMiniMap,
                        isEditLayoutMode = isEditLayoutMode,
                        selectedSwapKey = selectedSwapTopKey,
                        onSelectSwapKey = { key ->
                            val current = selectedSwapTopKey
                            if (current == null) {
                                selectedSwapTopKey = key
                            } else if (current == key) {
                                selectedSwapTopKey = null
                            } else {
                                onSwapTopIcons(current, key)
                                selectedSwapTopKey = null
                            }
                        },
                        clockDate = clockDate,
                        connectivity = connectivity,
                        hasGpsLock = hasGpsLock,
                        isObdConnected = isObdConnected,
                        isMiniMapOpen = isMiniMapOpen,
                        compassBearingDeg = compassBearingDeg,
                        hasLiveCompassSensor = hasLiveCompassSensor,
                        latitude = latitude,
                        longitude = longitude,
                        compassCustomScale = compassCustomScale,
                        glassColor = glassColor,
                        accentColor = accent.topIconColor,
                        activeIconScale = activeIconScale,
                        horizontalAlign = horizontalAlign,
                        onOpenLayoutEditor = onOpenLayoutEditor,
                        onToggleDirectEditMode = onToggleDirectEditMode,
                        onOpenScreenDimensions = onOpenScreenDimensions,
                        onCompassScaleChange = onCompassScaleChange,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onOpenObdPicker = onOpenObdPicker,
                        onToggleMiniMap = onToggleMiniMap,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            // Wide Car Head Unit Header: < HAVAL on left, Ordered Top Icons (incl. الواجهة), Clock + Day/Date on trailing edge
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HavalLogoHeader(
                        canNavigateBack = canNavigateBack,
                        accentColor = accent.topIconColor,
                        brandId = selectedVehicleBrandId,
                        compact = false,
                        enableLogoBitmap = enableLogoBitmap,
                        onClick = onBackToHome,
                        onFiveSecondHold = onOpenVehicleSelector
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    TopStatusBarOrderedIconsRow(
                        topBarIconsOrder = topBarIconsOrder,
                        showTopLayoutEditor = showTopLayoutEditor,
                        showTopDimensions = showTopDimensions,
                        showTopCompass = showTopCompass,
                        showTopConnectivity = showTopConnectivity,
                        showTopMiniMap = showTopMiniMap,
                        isEditLayoutMode = isEditLayoutMode,
                        selectedSwapKey = selectedSwapTopKey,
                        onSelectSwapKey = { key ->
                            val current = selectedSwapTopKey
                            if (current == null) {
                                selectedSwapTopKey = key
                            } else if (current == key) {
                                selectedSwapTopKey = null
                            } else {
                                onSwapTopIcons(current, key)
                                selectedSwapTopKey = null
                            }
                        },
                        clockDate = clockDate,
                        connectivity = connectivity,
                        hasGpsLock = hasGpsLock,
                        isObdConnected = isObdConnected,
                        isMiniMapOpen = isMiniMapOpen,
                        compassBearingDeg = compassBearingDeg,
                        hasLiveCompassSensor = hasLiveCompassSensor,
                        latitude = latitude,
                        longitude = longitude,
                        compassCustomScale = compassCustomScale,
                        glassColor = glassColor,
                        accentColor = accent.topIconColor,
                        activeIconScale = activeIconScale,
                        horizontalAlign = horizontalAlign,
                        onOpenLayoutEditor = onOpenLayoutEditor,
                        onToggleDirectEditMode = onToggleDirectEditMode,
                        onOpenScreenDimensions = onOpenScreenDimensions,
                        onCompassScaleChange = onCompassScaleChange,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onOpenObdPicker = onOpenObdPicker,
                        onToggleMiniMap = onToggleMiniMap,
                        modifier = Modifier.weight(1f)
                    )

                    if (isInteractiveHelpModeEnabled) {
                        Spacer(modifier = Modifier.width(6.dp))
                        TopBarActiveHelpBadgeButton(
                            accentColor = accent.topIconColor,
                            onClick = onOpenHelpCenter
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    TopClockAndDateBlock(
                        clockDate = clockDate,
                        headingColor = textColors.heading,
                        accentColor = accent.topIconColor,
                        compact = false,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBarActiveHelpBadgeButton(
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        color = accentColor.copy(alpha = 0.22f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, accentColor),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("top_bar_active_help_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(StatusOptimal)
            )
            Text(
                text = "؟",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accentColor
            )
        }
    }
}

@Composable
private fun TopClockAndDateBlock(
    clockDate: ClockDateState,
    headingColor: Color,
    accentColor: Color,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(start = 6.dp, end = 10.dp)
            .testTag("top_clock_block"),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "${clockDate.timeText} ${if (clockDate.periodAr == "ص") "AM" else "PM"}",
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 13.sp else 14.5.sp,
                lineHeight = if (compact) 15.sp else 16.sp,
                fontFeatureSettings = "tnum"
            ),
            color = headingColor,
            maxLines = 1
        )
        val weekday = clockDate.weekdayAr
        val numericDate = clockDate.numericDateText.ifBlank { clockDate.dateTextAr }
        if (weekday.isNotBlank() || numericDate.isNotBlank()) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.testTag("top_weekday_date_row")
                ) {
                    if (weekday.isNotBlank()) {
                        Text(
                            text = weekday,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compact) 10.sp else 11.2.sp,
                                lineHeight = 13.sp
                            ),
                            color = headingColor.copy(alpha = 0.92f),
                            maxLines = 1,
                            modifier = Modifier.testTag("top_weekday_label")
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compact) 9.5.sp else 10.5.sp,
                                lineHeight = 13.sp
                            ),
                            color = accentColor.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                    if (numericDate.isNotBlank()) {
                        Text(
                            text = numericDate,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compact) 10.sp else 11.2.sp,
                                lineHeight = 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = accentColor,
                            maxLines = 1,
                            modifier = Modifier.testTag("top_date_label")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveCompassIndicator(
    bearingDeg: Float,
    hasLiveSensor: Boolean,
    hasGpsLock: Boolean,
    latitude: Double?,
    longitude: Double?,
    compassScale: Float,
    surfaceColor: Color,
    accentColor: Color,
    onScaleChange: (Float) -> Unit,
    onRequestLocationPermission: () -> Unit,
    compactTopBar: Boolean = false,
    iconScale: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val normalizedTarget = ((bearingDeg % 360f) + 360f) % 360f
    val continuousAngleHolder = remember { floatArrayOf(normalizedTarget) }
    var pinchScale by remember(compassScale) { mutableFloatStateOf(compassScale.coerceIn(0.78f, 1.45f)) }
    var showCompassSizeDialog by remember { mutableStateOf(false) }

    val activeScale = pinchScale.coerceIn(0.78f, 1.45f)
    val baseDialDp = if (compactTopBar) (27f * iconScale.coerceIn(0.75f, 1.45f)) else (32f * activeScale)
    val dialSize by animateDpAsState(
        targetValue = baseDialDp.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "compass_dial_size"
    )

    // Shortest-path angle interpolation so crossing 359° -> 1° rotates smoothly
    val currentAngle = continuousAngleHolder[0]
    val delta = ((normalizedTarget - (currentAngle % 360f) + 540f) % 360f) - 180f
    val nextAngle = currentAngle + delta
    SideEffect {
        continuousAngleHolder[0] = nextAngle
    }

    val animatedAngle by animateFloatAsState(
        targetValue = nextAngle,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "live_compass_angle"
    )
    val directionAr = compassDirectionAr(normalizedTarget)
    val degInt = normalizedTarget.roundToInt() % 360
    val coordsText = formatCoordinatesCompact(latitude, longitude)

    val uiStyle = LocalCockpitUiStyle.current
    val compassShape = uiStyle.cardShape(compact = true)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .heightIn(min = 48.dp)
                .then(if (compactTopBar) Modifier.widthIn(min = 124.dp, max = 188.dp) else Modifier.widthIn(min = 160.dp))
                .clip(compassShape)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        var zoomed = false
                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } >= 2) {
                                val zoom = event.calculateZoom()
                                if (abs(zoom - 1f) > 0.005f) {
                                    zoomed = true
                                    pinchScale = (pinchScale * zoom).coerceIn(0.78f, 1.45f)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                        if (zoomed) {
                            onScaleChange(pinchScale)
                        }
                    }
                }
                .clickable { showCompassSizeDialog = true }
                .testTag("live_compass_indicator"),
            color = if (compactTopBar) surfaceColor else surfaceColor.copy(alpha = (surfaceColor.alpha + 0.16f).coerceAtMost(0.86f)),
            shape = compassShape,
            border = BorderStroke(
                uiStyle.borderWidthDp.dp,
                if (hasGpsLock) StatusOptimal.copy(alpha = 0.55f) else accentColor.copy(alpha = 0.45f)
            )
        ) {
            Row(
                modifier = Modifier
                    .themeSurfaceDecorator(
                        mode = uiStyle.surfaceDecoratorMode,
                        highlightColor = if (hasGpsLock) StatusOptimal else accentColor,
                        isActive = hasGpsLock
                    )
                    .padding(
                        horizontal = if (compactTopBar) (6f * iconScale).dp else (8f * activeScale.coerceIn(0.85f, 1.25f)).dp,
                        vertical = 4.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compactTopBar) 5.dp else 7.dp)
            ) {
                // Compact Rotating Compass Dial integrated above vehicle hero
                val northArrowPath = remember { Path() }
                val southTailPath = remember { Path() }
                Canvas(modifier = Modifier.size(dialSize)) {
                    val radius = size.minDimension / 2f
                    drawCircle(
                        color = Color(0x99080E18),
                        radius = radius
                    )
                    drawCircle(
                        color = (if (hasGpsLock) StatusOptimal else accentColor).copy(alpha = 0.65f),
                        radius = radius - 1.dp.toPx(),
                        style = Stroke(width = 1.6.dp.toPx())
                    )

                    for (i in 0 until 8) {
                        val tickRad = (i * 45.0) * (PI / 180.0)
                        val isNorth = i == 6
                        val outerR = radius - 2.5.dp.toPx()
                        val innerR = outerR - if (i % 2 == 0) 5.dp.toPx() else 2.8.dp.toPx()
                        drawLine(
                            color = if (isNorth) StatusCritical else Color.White.copy(alpha = 0.45f),
                            start = Offset(
                                center.x + (cos(tickRad) * innerR).toFloat(),
                                center.y + (sin(tickRad) * innerR).toFloat()
                            ),
                            end = Offset(
                                center.x + (cos(tickRad) * outerR).toFloat(),
                                center.y + (sin(tickRad) * outerR).toFloat()
                            ),
                            strokeWidth = if (isNorth) 2.2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    rotate(degrees = animatedAngle, pivot = center) {
                        val tipLen = radius - 5.dp.toPx()
                        val tailLen = radius * 0.42f
                        val halfW = (3.8f * activeScale).dp.toPx()

                        northArrowPath.reset()
                        northArrowPath.moveTo(center.x, center.y - tipLen)
                        northArrowPath.lineTo(center.x + halfW, center.y)
                        northArrowPath.lineTo(center.x - halfW, center.y)
                        northArrowPath.close()
                        drawPath(northArrowPath, color = StatusCritical)

                        southTailPath.reset()
                        southTailPath.moveTo(center.x, center.y + tailLen)
                        southTailPath.lineTo(center.x + halfW * 0.8f, center.y)
                        southTailPath.lineTo(center.x - halfW * 0.8f, center.y)
                        southTailPath.close()
                        drawPath(southTailPath, color = accentColor.copy(alpha = 0.78f))
                    }

                    drawCircle(color = Color.White, radius = 2.2.dp.toPx(), center = center)
                }

                if (compactTopBar) {
                    Column(verticalArrangement = Arrangement.Center) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            hasGpsLock -> StatusOptimal
                                            hasLiveSensor -> accentColor
                                            else -> StatusCritical
                                        }
                                    )
                            )
                            Text(
                                text = directionAr,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (9.5f * iconScale).sp
                                ),
                                color = TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "${degInt.toString().padStart(3, '0')}°",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (9.5f * iconScale).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accentColor,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = coordsText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontSize = (8.4f * iconScale).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (latitude != null) TextPrimary.copy(alpha = 0.90f) else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.Center) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = directionAr,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (13f * activeScale.coerceIn(0.9f, 1.3f)).sp
                                ),
                                color = TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "${degInt.toString().padStart(3, '0')}°",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (13f * activeScale.coerceIn(0.9f, 1.3f)).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accentColor
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            hasGpsLock -> StatusOptimal
                                            hasLiveSensor -> accentColor
                                            else -> StatusCritical
                                        }
                                    )
                            )
                            Text(
                                text = coordsText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontSize = (10f * activeScale.coerceIn(0.9f, 1.25f)).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (latitude != null) TextPrimary else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "تعديل حجم البوصلة",
                        tint = accentColor.copy(alpha = 0.75f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }

    if (showCompassSizeDialog) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AlertDialog(
                onDismissRequest = { showCompassSizeDialog = false },
                containerColor = CockpitCard,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = { Text("تخصيص البوصلة وحجمها", style = MaterialTheme.typography.titleLarge) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "حجم البوصلة الحالي: ${(activeScale * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = accentColor
                        )
                        Slider(
                            value = activeScale,
                            onValueChange = {
                                pinchScale = it
                                onScaleChange(it)
                            },
                            valueRange = 0.78f..1.45f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = CockpitOutline
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "مصغرة" to 0.85f,
                                "متوسطة" to 1.00f,
                                "كبيرة" to 1.32f
                            ).forEach { (label, preset) ->
                                val selected = abs(activeScale - preset) < 0.08f
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            pinchScale = preset
                                            onScaleChange(preset)
                                        },
                                    color = if (selected) accentColor else CockpitCardElevated,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            color = if (selected) ObsidianBlack else TextPrimary,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "الإحداثيات: $coordsText",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                },
                confirmButton = {
                    val compassCtx = LocalContext.current
                    TextButton(
                        onClick = {
                            onScaleChange(activeScale)
                            onRequestLocationPermission()
                            Toast.makeText(compassCtx, "تم حفظ حجم البوصلة وتحديث GPS ✓", Toast.LENGTH_SHORT).show()
                            showCompassSizeDialog = false
                        }
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = "حفظ", tint = accentColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حفظ وتحديث GPS", color = accentColor)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCompassSizeDialog = false }) {
                        Text("إغلاق", color = TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun HavalLogoHeader(
    canNavigateBack: Boolean,
    accentColor: Color,
    brandId: String = "haval",
    compact: Boolean = false,
    enableLogoBitmap: Boolean = true,
    onClick: () -> Unit,
    onFiveSecondHold: () -> Unit = {}
) {
    val logoWidth = if (compact) 148.dp else 192.dp
    val logoHeight = if (compact) 30.dp else 36.dp
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val brand = remember(brandId) { VehicleBrand.fromId(brandId) }
    val logoRequest = remember(context, brand.logoRes) {
        ImageRequest.Builder(context)
            .data(brand.logoRes)
            .size(384, 96)
            .precision(Precision.INEXACT)
            .crossfade(false)
            .build()
    }
    var holdElapsedMs by remember { mutableLongStateOf(0L) }
    var isPressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 70),
        label = "logo_press_scale"
    )
    val holdProgress = (holdElapsedMs / 2000f).coerceIn(0f, 1f)
    val showHoldBar = holdElapsedMs >= 280L

    Column(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .pointerInput(onClick, onFiveSecondHold) {
                val maxTouchMove = viewConfiguration.touchSlop * 2.5f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downTime = System.currentTimeMillis()
                    var openedByHold = false
                    var movedTooFar = false
                    isPressed = true
                    val holdJob = scope.launch {
                        delay(260L)
                        while (isActive) {
                            val elapsed = System.currentTimeMillis() - downTime
                            holdElapsedMs = elapsed
                            if (elapsed >= 2000L) {
                                openedByHold = true
                                holdElapsedMs = 0L
                                isPressed = false
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onFiveSecondHold()
                                break
                            }
                            delay(50L)
                        }
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { ch ->
                                if ((ch.position - down.position).getDistance() > maxTouchMove) {
                                    movedTooFar = true
                                }
                            }
                            if (event.changes.none { it.pressed }) {
                                break
                            }
                        }
                        val totalHeld = System.currentTimeMillis() - downTime
                        if (!openedByHold && !movedTooFar && totalHeld < 1200L) {
                            onClick()
                        }
                    } finally {
                        holdJob.cancel()
                        isPressed = false
                        holdElapsedMs = 0L
                    }
                }
            }
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .testTag("haval_header_logo"),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (canNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "العودة للشاشة الرئيسية",
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (enableLogoBitmap) {
                AsyncImage(
                    model = logoRequest,
                    contentDescription = "شعار ${brand.nameEn} — اضغط مطولاً ثانيتين لتغيير السيارة",
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier.size(width = logoWidth, height = logoHeight)
                )
            } else {
                Box(
                    modifier = Modifier.size(width = logoWidth, height = logoHeight),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = brand.nameEn,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }
        if (showHoldBar) {
            val remainingSec = ((2000L - holdElapsedMs).coerceAtLeast(0L) / 1000f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .width(logoWidth)
                    .padding(top = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(holdProgress)
                            .fillMaxHeight()
                            .background(accentColor)
                    )
                }
                Text(
                    text = String.format(java.util.Locale.US, "%.1fث", remainingSec),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }
        }
    }
}

@Composable
private fun LiveConnectivityStatusCluster(
    clockDate: ClockDateState,
    connectivity: SystemConnectivityState,
    hasGpsLock: Boolean,
    isObdConnected: Boolean,
    isMiniMapOpen: Boolean,
    surfaceColor: Color,
    compact: Boolean,
    scale: Float = 1.0f,
    showConnectivity: Boolean,
    showMiniMap: Boolean,
    onRequestLocationPermission: () -> Unit,
    onOpenObdPicker: () -> Unit,
    onToggleMiniMap: () -> Unit
) {
    val context = LocalContext.current

    fun openAndroidSettings(action: String) {
        try {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((4f * scale).dp),
        modifier = Modifier.testTag("top_connectivity_cluster")
    ) {
        if (!compact) {
            Text(
                text = "${clockDate.timeText} ${if (clockDate.periodAr == "ص") "AM" else "PM"}",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = TextPrimary,
                modifier = Modifier
                    .padding(end = 2.dp)
                    .testTag("top_clock_block")
            )
        }

        if (showConnectivity) {
            val topIconSet = LocalCockpitUiStyle.current.iconSet
            ConnectivityStatusChip(
                icon = topIconSet.obd,
                label = "OBD",
                isConnected = isObdConnected,
                surfaceColor = surfaceColor,
                scale = scale,
                contentDescription = if (isObdConnected) "OBD متصل بكمبيوتر السيارة" else "OBD مفصول — اضغط للإعداد",
                testTag = "status_obd_chip",
                onClick = onOpenObdPicker
            )

            ConnectivityStatusChip(
                icon = topIconSet.gps,
                label = "GPS",
                isConnected = hasGpsLock,
                surfaceColor = surfaceColor,
                scale = scale,
                contentDescription = if (hasGpsLock) "GPS متصل" else "GPS غير متصل",
                testTag = "status_gps_chip",
                onClick = onRequestLocationPermission
            )

            ConnectivityStatusChip(
                icon = topIconSet.internet,
                label = "نت",
                isConnected = connectivity.isInternetConnected,
                surfaceColor = surfaceColor,
                scale = scale,
                contentDescription = if (connectivity.isInternetConnected) "الإنترنت متصل" else "الإنترنت مقطوع",
                testTag = "status_internet_chip",
                onClick = { openAndroidSettings(Settings.ACTION_WIFI_SETTINGS) }
            )

            ConnectivityStatusChip(
                icon = topIconSet.bluetooth,
                label = "بلوتوث",
                isConnected = connectivity.isBluetoothConnected,
                surfaceColor = surfaceColor,
                scale = scale,
                contentDescription = if (connectivity.isBluetoothConnected) "البلوتوث متصل" else "البلوتوث غير متصل",
                testTag = "status_bluetooth_chip",
                onClick = { openAndroidSettings(Settings.ACTION_BLUETOOTH_SETTINGS) }
            )
        }

        if (showMiniMap) {
            MiniGoogleMapShortcut(
                isConnected = hasGpsLock || connectivity.isInternetConnected,
                isSelected = isMiniMapOpen,
                surfaceColor = surfaceColor,
                scale = scale,
                onClick = onToggleMiniMap
            )
        }
    }
}

@Composable
private fun ConnectivityStatusChip(
    icon: ImageVector,
    label: String,
    isConnected: Boolean,
    neutralWhenDisconnected: Boolean = false,
    surfaceColor: Color,
    scale: Float = 1.0f,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val uiStyle = LocalCockpitUiStyle.current
    val chipShape = uiStyle.cardShape(compact = true)
    val statusColor = when {
        accent.hasCustomTopIcons -> if (isConnected) accent.topIconColor else accent.topIconColor.copy(alpha = 0.62f)
        isConnected -> StatusOptimal
        neutralWhenDisconnected -> accent.topIconColor
        else -> StatusCritical
    }
    Surface(
        modifier = Modifier
            .heightIn(min = (48f * scale.coerceAtLeast(1f)).dp)
            .widthIn(min = (38f * scale).dp)
            .clip(chipShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = surfaceColor,
        shape = chipShape,
        border = BorderStroke(uiStyle.borderWidthDp.dp, statusColor.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .themeSurfaceDecorator(
                    mode = uiStyle.surfaceDecoratorMode,
                    highlightColor = statusColor,
                    isActive = isConnected
                )
                .padding(horizontal = (6f * scale).dp, vertical = (4f * scale.coerceIn(0.85f, 1.25f)).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ThemeDecoratedIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = statusColor,
                badgeMode = uiStyle.iconBadgeMode,
                iconSize = (18f * scale).dp,
                containerSize = (25f * scale).dp
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = (9.5f * scale.coerceIn(0.82f, 1.30f)).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = statusColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniGoogleMapShortcut(
    isConnected: Boolean,
    isSelected: Boolean,
    surfaceColor: Color,
    scale: Float = 1.0f,
    onClick: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val uiStyle = LocalCockpitUiStyle.current
    val tileShape = uiStyle.cardShape(compact = true)
    val statusColor = when {
        accent.hasCustomTopIcons -> accent.topIconColor
        isConnected -> StatusOptimal
        else -> StatusCritical
    }
    Surface(
        modifier = Modifier
            .heightIn(min = (48f * scale.coerceAtLeast(1f)).dp)
            .widthIn(min = (48f * scale).dp)
            .clip(tileShape)
            .clickable(onClick = onClick)
            .testTag("mini_map_google_shortcut"),
        color = if (isSelected) accent.topIconColor.copy(alpha = 0.22f) else surfaceColor,
        shape = tileShape,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else uiStyle.borderWidthDp.dp,
            color = if (isSelected) accent.topIconColor else statusColor.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier
                .themeSurfaceDecorator(
                    mode = uiStyle.surfaceDecoratorMode,
                    highlightColor = if (isSelected) accent.topIconColor else statusColor,
                    isActive = isSelected
                )
                .padding(horizontal = (7f * scale).dp, vertical = (3.5f * scale.coerceIn(0.85f, 1.25f)).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_google_maps_classic),
                contentDescription = "الخريطة المصغرة",
                modifier = Modifier.size((24f * scale).dp.coerceIn(19.dp, 36.dp))
            )
            Text(
                text = "خريطة",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = (9.5f * scale.coerceIn(0.82f, 1.30f)).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isSelected) accent.topIconColor else statusColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ProfessionalWeatherPill(
    weather: WeatherUiState,
    surfaceColor: Color,
    scale: Float = 1.0f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColors = LocalCockpitTextColors.current
    val uiStyle = LocalCockpitUiStyle.current
    val weatherShape = uiStyle.cardShape(compact = true)
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(max = (138f * scale).dp)
            .clip(weatherShape)
            .clickable(onClick = onClick)
            .testTag("weather_pill"),
        color = surfaceColor,
        shape = weatherShape,
        border = BorderStroke(uiStyle.borderWidthDp.dp, Color(0xFF38BDF8).copy(alpha = 0.45f))
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .themeSurfaceDecorator(
                        mode = uiStyle.surfaceDecoratorMode,
                        highlightColor = Color(0xFF38BDF8),
                        isActive = false
                    )
                    .padding(horizontal = (6f * scale).dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                when (weather) {
                    is WeatherUiState.Loading -> {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "جاري تحديث الطقس",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size((18f * scale).dp)
                        )
                        Text(
                            text = "الطقس...",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColors.secondary,
                            maxLines = 1
                        )
                    }

                    is WeatherUiState.Ready -> {
                        Box(
                            modifier = Modifier
                                .size((31f * scale).dp.coerceIn(26.dp, 38.dp))
                                .clip(CircleShape)
                                .background(Color(0x2638BDF8)),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedWeatherGlyph(
                                weatherCode = weather.weatherCode,
                                isDay = weather.isDay,
                                modifier = Modifier.size((24f * scale).dp.coerceIn(20.dp, 30.dp))
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${weather.temperatureC}°",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = (13f * scale).sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = textColors.primary
                                )
                                Text(
                                    text = weather.cityNameAr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (10f * scale).sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFFBAE6FD),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = weather.conditionAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = (9f * scale).sp),
                                color = textColors.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    is WeatherUiState.Error -> {
                        AnimatedWeatherGlyph(
                            weatherCode = 2,
                            isDay = true,
                            modifier = Modifier.size((22f * scale).dp)
                        )
                        Text(
                            text = weather.cityNameAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = textColors.secondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedWeatherGlyph(
    weatherCode: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier
) {
    val needsSpin = weatherCode == 0 && isDay
    val needsDrift = weatherCode != 0
    val needsRainDrop = weatherCode in listOf(51, 53, 55, 61, 63, 65, 71, 73, 75, 80, 81, 82, 95, 96, 99)
    val transition = if (needsSpin || needsDrift || needsRainDrop) {
        rememberInfiniteTransition(label = "weather_anim")
    } else null

    val spinDegState = if (needsSpin && transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
            label = "sun_spin"
        )
    } else null
    val driftState = if (needsDrift && transition != null) {
        transition.animateFloat(
            initialValue = -1.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(tween(2400), repeatMode = RepeatMode.Reverse),
            label = "cloud_drift"
        )
    } else null
    val dropPhaseState = if (needsRainDrop && transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
            label = "rain_drop"
        )
    } else null
    val boltPath = remember { Path() }

    Canvas(modifier = modifier) {
        val spinDeg = spinDegState?.value ?: 0f
        val drift = driftState?.value ?: 0f
        val dropPhase = dropPhaseState?.value ?: 0f
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (weatherCode) {
            0 -> {
                if (isDay) {
                    // Rotating sun rays in fixed warm sunlight colors
                    rotate(degrees = spinDeg, pivot = Offset(cx, cy)) {
                        val rayCount = 8
                        for (i in 0 until rayCount) {
                            val angle = (i * (360f / rayCount)) * (PI / 180.0)
                            val inner = w * 0.28f
                            val outer = w * 0.46f
                            drawLine(
                                color = Color(0xFFF59E0B),
                                start = Offset(cx + (cos(angle) * inner).toFloat(), cy + (sin(angle) * inner).toFloat()),
                                end = Offset(cx + (cos(angle) * outer).toFloat(), cy + (sin(angle) * outer).toFloat()),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFFFF8DC), Color(0xFFFBBF24), Color(0xFFF59E0B))),
                        radius = w * 0.23f,
                        center = Offset(cx, cy)
                    )
                } else {
                    // Twinkling stars + natural moonlight crescent
                    drawCircle(
                        color = Color(0xFFFEF08A),
                        radius = w * 0.26f,
                        center = Offset(cx - w * 0.04f, cy)
                    )
                    drawCircle(
                        color = Color(0xFF0A1220),
                        radius = w * 0.22f,
                        center = Offset(cx + w * 0.08f, cy - h * 0.06f)
                    )
                    val twinkleAlpha = 0.45f + (abs(drift) / 1.6f) * 0.55f
                    drawCircle(
                        color = Color(0xFFBAE6FD).copy(alpha = twinkleAlpha),
                        radius = 1.6.dp.toPx(),
                        center = Offset(w * 0.80f, h * 0.24f)
                    )
                }
            }
            51, 53, 55, 61, 63, 65, 80, 81, 82, 95, 96, 99 -> {
                // Drifting cloud + falling animated raindrops / lightning
                val isStorm = weatherCode in listOf(95, 96, 99)
                val cloudCx = cx + drift.dp.toPx() * 0.6f
                drawCircle(color = Color(0xFF94A3B8), radius = w * 0.19f, center = Offset(cloudCx - w * 0.14f, cy - h * 0.06f))
                drawCircle(color = if (isStorm) Color(0xFFCBD5E1) else Color(0xFFF8FAFC), radius = w * 0.23f, center = Offset(cloudCx + w * 0.05f, cy - h * 0.12f))
                drawCircle(color = Color(0xFF94A3B8), radius = w * 0.17f, center = Offset(cloudCx + w * 0.22f, cy - h * 0.05f))

                if (isStorm) {
                    val boltAlpha = if (dropPhase > 0.5f) 1f else 0.35f
                    boltPath.reset()
                    boltPath.moveTo(cx + w * 0.02f, cy + h * 0.06f)
                    boltPath.lineTo(cx - w * 0.08f, cy + h * 0.24f)
                    boltPath.lineTo(cx + w * 0.02f, cy + h * 0.24f)
                    boltPath.lineTo(cx - w * 0.06f, cy + h * 0.42f)
                    drawPath(boltPath, color = Color(0xFFFDE047).copy(alpha = boltAlpha), style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
                } else {
                    for (i in -1..1) {
                        val rx = cx + i * w * 0.18f
                        val yOffset = ((dropPhase + (i + 1) * 0.25f) % 1f) * h * 0.24f
                        drawLine(
                            color = Color(0xFF38BDF8),
                            start = Offset(rx, cy + h * 0.12f + yOffset * 0.4f),
                            end = Offset(rx - w * 0.04f, cy + h * 0.26f + yOffset * 0.4f),
                            strokeWidth = 1.7.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
            else -> {
                // Sun/moon in fixed natural color peeking behind crisp white/slate cloud
                drawCircle(
                    color = if (isDay) Color(0xFFFBBF24) else Color(0xFFFEF08A),
                    radius = w * 0.17f,
                    center = Offset(cx + w * 0.16f, cy - h * 0.16f)
                )
                val cloudCx = cx + drift.dp.toPx() * 0.8f
                drawCircle(color = Color(0xFFCBD5E1), radius = w * 0.20f, center = Offset(cloudCx - w * 0.14f, cy + h * 0.06f))
                drawCircle(color = Color(0xFFF8FAFC), radius = w * 0.23f, center = Offset(cloudCx + w * 0.04f, cy))
                drawCircle(color = Color(0xFFCBD5E1), radius = w * 0.17f, center = Offset(cloudCx + w * 0.20f, cy + h * 0.06f))
            }
        }
    }
}

@Composable
private fun TopStatusBarOrderedIconsRow(
    topBarIconsOrder: List<String>,
    showTopLayoutEditor: Boolean,
    showTopDimensions: Boolean,
    showTopCompass: Boolean,
    showTopConnectivity: Boolean,
    showTopMiniMap: Boolean,
    isEditLayoutMode: Boolean,
    selectedSwapKey: String?,
    onSelectSwapKey: (String) -> Unit,
    clockDate: ClockDateState,
    connectivity: SystemConnectivityState,
    hasGpsLock: Boolean,
    isObdConnected: Boolean,
    isMiniMapOpen: Boolean,
    compassBearingDeg: Float,
    hasLiveCompassSensor: Boolean,
    latitude: Double?,
    longitude: Double?,
    compassCustomScale: Float,
    glassColor: Color,
    accentColor: Color,
    activeIconScale: Float,
    horizontalAlign: Alignment.Horizontal,
    onOpenLayoutEditor: () -> Unit,
    onToggleDirectEditMode: () -> Unit,
    onOpenScreenDimensions: () -> Unit,
    onCompassScaleChange: (Float) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenObdPicker: () -> Unit,
    onToggleMiniMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ordered = (topBarIconsOrder + DEFAULT_TOP_BAR_ICONS_ORDER.filterNot { it in topBarIconsOrder }).distinct()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((4f * activeIconScale).dp, horizontalAlign)
        ) {
            ordered.forEach { key ->
                val isVisible = when (key) {
                    "layout_editor" -> showTopLayoutEditor
                    "dimensions" -> showTopDimensions
                    "compass" -> showTopCompass
                    "connectivity" -> showTopConnectivity
                    "mini_map" -> showTopMiniMap
                    else -> false
                }
                if (!isVisible) return@forEach

                val isSelectedForSwap = isEditLayoutMode && selectedSwapKey == key
                val slotBorderColor = when {
                    isSelectedForSwap -> Color(0xFFFBBF24)
                    isEditLayoutMode -> accentColor.copy(alpha = 0.72f)
                    else -> Color.Transparent
                }
                Box(
                    modifier = Modifier
                        .then(
                            if (isEditLayoutMode) {
                                Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelectedForSwap) Color(0x33FBBF24) else accentColor.copy(alpha = 0.08f))
                                    .clickable { onSelectSwapKey(key) }
                                    .padding(2.dp)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    when (key) {
                        "layout_editor" -> TopLayoutEditorButton(
                            isEditLayoutMode = isEditLayoutMode,
                            accentColor = accentColor,
                            surfaceColor = glassColor,
                            scale = activeIconScale,
                            onClick = if (isEditLayoutMode) {
                                { onSelectSwapKey(key) }
                            } else {
                                onOpenLayoutEditor
                            },
                            onLongClick = onToggleDirectEditMode
                        )
                        "dimensions" -> ScreenDimensionsButton(
                            accentColor = accentColor,
                            surfaceColor = glassColor,
                            scale = activeIconScale,
                            onClick = if (isEditLayoutMode) {
                                { onSelectSwapKey(key) }
                            } else {
                                onOpenScreenDimensions
                            }
                        )
                        "compass" -> Box {
                            LiveCompassIndicator(
                                bearingDeg = compassBearingDeg,
                                hasLiveSensor = hasLiveCompassSensor,
                                hasGpsLock = hasGpsLock,
                                latitude = latitude,
                                longitude = longitude,
                                compassScale = compassCustomScale,
                                surfaceColor = glassColor,
                                accentColor = accentColor,
                                onScaleChange = onCompassScaleChange,
                                onRequestLocationPermission = onRequestLocationPermission,
                                compactTopBar = true,
                                iconScale = activeIconScale
                            )
                            if (isEditLayoutMode) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectSwapKey(key) }
                                )
                            }
                        }
                        "connectivity" -> Box {
                            LiveConnectivityStatusCluster(
                                clockDate = clockDate,
                                connectivity = connectivity,
                                hasGpsLock = hasGpsLock,
                                isObdConnected = isObdConnected,
                                isMiniMapOpen = isMiniMapOpen,
                                surfaceColor = glassColor,
                                compact = true,
                                scale = activeIconScale,
                                showConnectivity = true,
                                showMiniMap = false,
                                onRequestLocationPermission = onRequestLocationPermission,
                                onOpenObdPicker = onOpenObdPicker,
                                onToggleMiniMap = onToggleMiniMap
                            )
                            if (isEditLayoutMode) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectSwapKey(key) }
                                )
                            }
                        }
                        "mini_map" -> Box {
                            MiniGoogleMapShortcut(
                                isConnected = hasGpsLock || connectivity.isInternetConnected,
                                isSelected = isMiniMapOpen,
                                surfaceColor = glassColor,
                                scale = activeIconScale,
                                onClick = if (isEditLayoutMode) {
                                    { onSelectSwapKey(key) }
                                } else {
                                    onToggleMiniMap
                                }
                            )
                        }
                    }
                    if (isEditLayoutMode && slotBorderColor != Color.Transparent) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .drawBehind {
                                    drawRoundRect(
                                        color = slotBorderColor,
                                        style = Stroke(width = if (isSelectedForSwap) 2.2.dp.toPx() else 1.dp.toPx()),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx())
                                    )
                                }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopLayoutEditorButton(
    isEditLayoutMode: Boolean,
    accentColor: Color,
    surfaceColor: Color,
    scale: Float = 1.0f,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val textColors = LocalCockpitTextColors.current
    val uiStyle = LocalCockpitUiStyle.current
    val editorShape = uiStyle.cardShape(compact = true)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = Modifier
                .heightIn(min = (48f * scale.coerceAtLeast(1f)).dp)
                .clip(editorShape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .testTag("edit_layout_button"),
            color = if (isEditLayoutMode) accentColor.copy(alpha = 0.24f) else surfaceColor,
            shape = editorShape,
            border = BorderStroke(if (isEditLayoutMode) 1.5.dp else uiStyle.borderWidthDp.dp, accentColor.copy(alpha = if (isEditLayoutMode) 0.95f else 0.55f))
        ) {
            Row(
                modifier = Modifier
                    .themeSurfaceDecorator(
                        mode = uiStyle.surfaceDecoratorMode,
                        highlightColor = accentColor,
                        isActive = isEditLayoutMode
                    )
                    .padding(horizontal = (8f * scale).dp, vertical = (5f * scale.coerceIn(0.85f, 1.25f)).dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
            ) {
                ThemeDecoratedIcon(
                    imageVector = uiStyle.iconSet.layoutEditor,
                    contentDescription = "تعديل الواجهة والأيقونات",
                    tint = accentColor,
                    badgeMode = uiStyle.iconBadgeMode,
                    iconSize = (18f * scale).dp,
                    containerSize = (25f * scale).dp
                )
                Text(
                    text = if (isEditLayoutMode) "إنهاء" else "الواجهة",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (11f * scale.coerceIn(0.82f, 1.30f)).sp
                    ),
                    color = if (isEditLayoutMode) accentColor else textColors.primary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ScreenDimensionsButton(
    accentColor: Color,
    surfaceColor: Color,
    scale: Float = 1.0f,
    onClick: () -> Unit
) {
    val textColors = LocalCockpitTextColors.current
    val uiStyle = LocalCockpitUiStyle.current
    val dimShape = uiStyle.cardShape(compact = true)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = Modifier
                .heightIn(min = (48f * scale.coerceAtLeast(1f)).dp)
                .clip(dimShape)
                .clickable(onClick = onClick)
                .testTag("screen_dimensions_button"),
            color = surfaceColor,
            shape = dimShape,
            border = BorderStroke(uiStyle.borderWidthDp.dp, accentColor.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .themeSurfaceDecorator(
                        mode = uiStyle.surfaceDecoratorMode,
                        highlightColor = accentColor,
                        isActive = false
                    )
                    .padding(horizontal = (8f * scale).dp, vertical = (5f * scale.coerceIn(0.85f, 1.25f)).dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
            ) {
                ThemeDecoratedIcon(
                    imageVector = uiStyle.iconSet.dimensions,
                    contentDescription = "تعديل أبعاد الشاشة",
                    tint = accentColor,
                    badgeMode = uiStyle.iconBadgeMode,
                    iconSize = (18f * scale).dp,
                    containerSize = (25f * scale).dp
                )
                Text(
                    text = "الأبعاد",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = (11f * scale.coerceIn(0.82f, 1.30f)).sp
                    ),
                    color = textColors.primary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun WeatherCityDialog(
    selectedCityId: String,
    hasGpsLock: Boolean,
    selectedIconStyle: WeatherIconStyle = WeatherIconStyle.VOLUMETRIC_3D,
    selectedEffectStyle: WeatherScreenEffectStyle = WeatherScreenEffectStyle.DYNAMIC_AUTO,
    selectedPreviewMode: WeatherEffectPreviewMode = WeatherEffectPreviewMode.LIVE_AUTO,
    onSelectIconStyle: (WeatherIconStyle) -> Unit = {},
    onSelectEffectStyle: (WeatherScreenEffectStyle) -> Unit = {},
    onSelectPreviewMode: (WeatherEffectPreviewMode) -> Unit = {},
    onDismiss: () -> Unit,
    onSelectCity: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CockpitCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("الطقس والمؤثرات التفاعلية", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "شكل أيقونة الطقس والحرارة:",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeatherIconStyle.entries.forEach { style ->
                            val active = style == selectedIconStyle
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectIconStyle(style) }
                                    .testTag("dialog_weather_icon_${style.id}"),
                                color = if (active) accent.primarySoft else CockpitCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (active) {
                                        Icon(Icons.Rounded.Check, contentDescription = "مختار", tint = accent.primary, modifier = Modifier.size(16.dp))
                                    }
                                    Text(style.titleAr, color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    Text(
                        text = "مؤثرات الشاشة الكاملة (مطر / غيوم / غبار):",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeatherScreenEffectStyle.entries.forEach { effect ->
                            val active = effect == selectedEffectStyle
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectEffectStyle(effect) }
                                    .testTag("dialog_weather_effect_${effect.id}"),
                                color = if (active) accent.primarySoft else CockpitCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (active) {
                                        Icon(Icons.Rounded.Check, contentDescription = "مختار", tint = accent.primary, modifier = Modifier.size(16.dp))
                                    }
                                    Text(effect.titleAr, color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    Text(
                        text = "معاينة وتجربة الجو على الشاشة:",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WeatherEffectPreviewMode.entries.forEach { preview ->
                            val active = preview == selectedPreviewMode
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectPreviewMode(preview) }
                                    .testTag("dialog_weather_preview_${preview.id}"),
                                color = if (active) accent.primarySoft else CockpitCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(preview.labelAr, color = if (active) accent.primary else TextPrimary, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    Text(
                        text = "مدينة الطقس:",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.primary
                    )
                    if (hasGpsLock) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectCity("gps") },
                            color = if (selectedCityId == "gps") accent.primarySoft else CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = accent.primary)
                                Text("الموقع الحالي (GPS)", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    WeatherPresets.cities.forEach { city ->
                        val active = city.id == selectedCityId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectCity(city.id) },
                            color = if (active) accent.primarySoft else CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(city.nameAr, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                                if (active) {
                                    Text("مختار", color = accent.primary, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val cityCtx = LocalContext.current
                TextButton(
                    onClick = {
                        Toast.makeText(cityCtx, "تم حفظ إعدادات الطقس والمؤثرات ✓", Toast.LENGTH_SHORT).show()
                        onRefresh()
                    }
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "حفظ", tint = accent.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("حفظ وتحديث", color = accent.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("إغلاق", color = TextSecondary)
                }
            }
        )
    }
}

private fun weatherIcon(code: Int, isDay: Boolean): ImageVector = when (code) {
    0 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    1, 2, 3 -> Icons.Rounded.Cloud
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> Icons.Rounded.Grain
    71, 73, 75 -> Icons.Rounded.AcUnit
    95, 96, 99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.Cloud
}

private fun weatherIconTint(code: Int, isDay: Boolean, accentColor: Color): Color = when (code) {
    0 -> if (isDay) Color(0xFFFBBF24) else accentColor
    95, 96, 99 -> Color(0xFFF87171)
    else -> accentColor
}
