package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.apps.DeviceAppsLoader
import com.example.data.apps.InstalledAppInfo
import com.example.data.apps.resolvePreferredNavigationDisplayName
import com.example.data.hazard.RoadHazardEntity
import com.example.data.preferences.NAV_APP_BUILTIN_MAP
import com.example.data.preferences.clampMiniMapHeightFraction
import com.example.data.preferences.clampMiniMapWidthFraction
import com.example.data.telemetry.VehicleTelemetryState
import com.example.data.telemetry.compassDirectionAr
import com.example.data.telemetry.formatCoordinatesCompact
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class NavDestinationPreset(
    val id: String,
    val titleAr: String,
    val distanceKm: String,
    val etaMin: Int,
    val nextTurnAr: String
)

private val navPresets = listOf(
    NavDestinationPreset("home", "المنزل", "14.2 كم", 16, "اتجه يميناً بعد 450 م • طريق الملك فهد"),
    NavDestinationPreset("fuel", "أقرب محطة وقود", "3.4 كم", 5, "استمر للأمام 1.2 كم • مخرج 7"),
    NavDestinationPreset("service", "مركز صيانة هافال", "19.8 كم", 22, "انعطف يساراً بعد 800 م • طريق خريص"),
    NavDestinationPreset("work", "مقر العمل", "11.5 كم", 14, "الطريق سالك • سرعة متوقعة 85 كم/س")
)

@Composable
fun NavigationMapCard(
    telemetry: VehicleTelemetryState,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onOpenFullMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    var selectedPreset by remember { mutableStateOf(navPresets.first()) }

    Surface(
        modifier = modifier.testTag("navigation_map_card"),
        color = CockpitCard,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, CockpitOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = "خريطة الملاحة",
                        tint = accent.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "خريطة الملاحة",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                IconButton(
                    onClick = onOpenFullMap,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_full_map_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "توسيع الخريطة",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Turn instruction banner
            Surface(
                color = CockpitCardElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TurnRight,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedPreset.nextTurnAr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "الوجهة: ${selectedPreset.titleAr} • ${selectedPreset.distanceKm} (${selectedPreset.etaMin} دقيقة)",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.primary
                        )
                    }
                }
            }

            // Interactive Vector Night Map Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                NightAutomotiveMapCanvas(
                    bearingDeg = telemetry.compassBearingDeg,
                    accentColor = accent.primary,
                    zoomScale = 1f,
                    panOffset = Offset.Zero,
                    modifier = Modifier.fillMaxSize()
                )

                // GPS status pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clickable {
                            if (!hasLocationPermission) onRequestLocationPermission()
                        },
                    color = ObsidianBlack.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CockpitOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = "حالة GPS",
                            tint = if (telemetry.hasGpsLock) StatusOptimal else accent.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                telemetry.hasGpsLock -> "GPS متصل"
                                hasLocationPermission -> "جاري تحديد الموقع"
                                else -> "تفعيل GPS"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Quick destination chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                navPresets.forEach { preset ->
                    val selected = preset.id == selectedPreset.id
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedPreset = preset },
                        color = if (selected) accent.primarySoft else CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.titleAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) accent.primary else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NavigationScreen(
    telemetry: VehicleTelemetryState,
    hasLocationPermission: Boolean,
    isInternetConnected: Boolean = true,
    preferredNavAppPackage: String = "",
    deviceApps: List<InstalledAppInfo> = emptyList(),
    onSelectPreferredNavApp: (String) -> Unit = {},
    onOpenPreferredNavApp: ((queryOverride: String?, adjacentSplit: Boolean) -> Unit)? = null,
    onRequestLocationPermission: () -> Unit,
    roadHazards: List<RoadHazardEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val context = LocalContext.current
    var zoom by remember { mutableFloatStateOf(1.1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var mapZoomLevel by remember { mutableIntStateOf(16) }
    var mapStyleMode by remember { mutableStateOf(LiveMapStyleMode.NIGHT_TRAFFIC) }
    var recenterToken by remember { mutableIntStateOf(0) }
    var webMapFailed by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf(navPresets.first()) }
    var showNavAppPicker by remember { mutableStateOf(false) }

    val activeLat = telemetry.latitude ?: 24.7136
    val activeLon = telemetry.longitude ?: 46.6753
    val preferredNavName = remember(preferredNavAppPackage, deviceApps) {
        resolvePreferredNavigationDisplayName(preferredNavAppPackage, deviceApps)
    }

    LaunchedEffect(isInternetConnected) {
        if (isInternetConnected) {
            webMapFailed = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CockpitOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "نظام الملاحة المباشر - هافال H9",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        val coords = if (telemetry.latitude != null && telemetry.longitude != null) {
                            String.format("%.4f, %.4f", telemetry.latitude, telemetry.longitude)
                        } else {
                            "24.7136, 46.6753 (موقع افتراضي حتى تفعيل GPS)"
                        }
                        Text(
                            text = telemetry.currentStreetName?.takeIf { it.isNotBlank() }?.let { "$it • $coords" } ?: coords,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextSecondary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!hasLocationPermission) {
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onRequestLocationPermission),
                                color = accent.primary,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("تفعيل GPS", color = ObsidianBlack, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showNavAppPicker = true }
                                .testTag("nav_screen_pick_app_button"),
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = "اختيار برنامج الخرائط", tint = accent.primary, modifier = Modifier.size(18.dp))
                                Text("برنامج الخرائط: $preferredNavName", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (preferredNavAppPackage == NAV_APP_BUILTIN_MAP) {
                                        showNavAppPicker = true
                                    } else if (onOpenPreferredNavApp != null) {
                                        onOpenPreferredNavApp(selectedPreset.titleAr, false)
                                    } else {
                                        DeviceAppsLoader.launchPreferredNavigationApp(
                                            context = context,
                                            preferredPackage = preferredNavAppPackage,
                                            latitude = activeLat,
                                            longitude = activeLon,
                                            queryOverride = selectedPreset.titleAr,
                                            adjacentSplit = false
                                        )
                                    }
                                }
                                .testTag("nav_screen_open_preferred_button"),
                            color = accent.primary,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (preferredNavAppPackage == NAV_APP_BUILTIN_MAP) {
                                        "تعيين تطبيق ملاحة"
                                    } else {
                                        "فتح في $preferredNavName"
                                    },
                                    color = ObsidianBlack,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }

                // Permanent Default Map App Banner
                Surface(
                    color = CockpitCardElevated.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showNavAppPicker = true }
                        .testTag("nav_screen_permanent_app_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Navigation, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    text = "البرنامج الدائم لفتح الخرائط: $preferredNavName",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "اضغط هنا (أو اضغط مطولاً على تبويبة الخرائط بالأسفل) للتبديل بين Google Maps و OsmAnd وأي خرائط في الشاشة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            color = accent.primarySoft,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "تغيير الدائم",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Large Interactive Live Google Map (with offline vector fallback)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(ObsidianBlack)
                ) {
                    if (!webMapFailed) {
                        GoogleLiveWebMap(
                            latitude = activeLat,
                            longitude = activeLon,
                            bearingDeg = telemetry.compassBearingDeg,
                            speedKmh = telemetry.speedKmh,
                            zoomLevel = mapZoomLevel,
                            styleMode = mapStyleMode,
                            recenterToken = recenterToken,
                            roadHazards = roadHazards,
                            onZoomChangedByUser = { mapZoomLevel = it },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        panOffset += dragAmount
                                    }
                                }
                        ) {
                            NightAutomotiveMapCanvas(
                                bearingDeg = telemetry.compassBearingDeg,
                                accentColor = accent.primary,
                                zoomScale = zoom,
                                panOffset = panOffset,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Speed + Compass overlay
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        color = ObsidianBlack.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${telemetry.speedKmh} كم/س",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = ChakraPetchFontFamily),
                                color = accent.primary
                            )
                            Icon(Icons.Rounded.Explore, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${telemetry.compassBearingDeg.toInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }

                    // Map Style Toggle Chips (Night + Traffic / Day / Satellite)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiveMapStyleMode.entries.forEach { mode ->
                            val selected = mode == mapStyleMode
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        mapStyleMode = mode
                                        webMapFailed = false
                                    },
                                color = if (selected) accent.primary else ObsidianBlack.copy(alpha = 0.84f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = mode.labelAr,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) ObsidianBlack else TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Map Zoom & Recenter controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    mapZoomLevel = (mapZoomLevel + 1).coerceAtMost(20)
                                    zoom = (zoom + 0.25f).coerceAtMost(2.5f)
                                },
                            color = ObsidianBlack.copy(alpha = 0.86f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CockpitOutline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "تكبير الخريطة", tint = TextPrimary)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    mapZoomLevel = (mapZoomLevel - 1).coerceAtLeast(4)
                                    zoom = (zoom - 0.25f).coerceAtLeast(0.6f)
                                },
                            color = ObsidianBlack.copy(alpha = 0.86f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CockpitOutline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "تصغير الخريطة", tint = TextPrimary)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    panOffset = Offset.Zero
                                    zoom = 1.1f
                                    mapZoomLevel = 16
                                    webMapFailed = false
                                    recenterToken++
                                },
                            color = accent.primary,
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = "إعادة التمركز", tint = ObsidianBlack)
                            }
                        }
                    }
                }

                // Destination selector row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    navPresets.forEach { preset ->
                        val active = preset.id == selectedPreset.id
                        val icon = when (preset.id) {
                            "home" -> Icons.Rounded.Home
                            "fuel" -> Icons.Rounded.LocalGasStation
                            "work" -> Icons.Rounded.Work
                            else -> Icons.AutoMirrored.Rounded.DirectionsBike
                        }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedPreset = preset },
                            color = if (active) accent.primarySoft else CockpitCardElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = if (active) accent.primary else TextSecondary, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(preset.titleAr, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text("${preset.distanceKm} • ${preset.etaMin} د", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNavAppPicker) {
        NavigationAppPickerDialog(
            currentPreferredPackage = preferredNavAppPackage,
            deviceApps = deviceApps,
            onSelectNavigationApp = onSelectPreferredNavApp,
            onLaunchNow = {
                if (onOpenPreferredNavApp != null) {
                    onOpenPreferredNavApp(selectedPreset.titleAr, false)
                } else {
                    DeviceAppsLoader.launchPreferredNavigationApp(
                        context = context,
                        preferredPackage = preferredNavAppPackage,
                        latitude = activeLat,
                        longitude = activeLon,
                        queryOverride = selectedPreset.titleAr,
                        adjacentSplit = false
                    )
                }
            },
            onDismiss = { showNavAppPicker = false }
        )
    }
}

@Composable
private fun NightAutomotiveMapCanvas(
    bearingDeg: Float,
    accentColor: Color,
    zoomScale: Float,
    panOffset: Offset,
    modifier: Modifier = Modifier
) {
    val routePath = remember { Path() }
    val arrowPath = remember { Path() }
    Canvas(modifier = modifier) {
        drawRect(
            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                colors = listOf(Color(0xFF15171E), Color(0xFF080A0F)),
                center = Offset(size.width * 0.55f, size.height * 0.48f),
                radius = size.maxDimension * 0.85f
            )
        )

        val w = size.width
        val h = size.height
        val cx = w * 0.5f + panOffset.x
        val cy = h * 0.5f + panOffset.y

        val gridSpacing = 48.dp.toPx() * zoomScale
        val blockRoadGlow = Color(0xFFD97706).copy(alpha = 0.24f)
        val blockRoadCore = Color(0xFFFBBF24).copy(alpha = 0.42f)

        var gx = (cx % gridSpacing) - gridSpacing
        while (gx < w + gridSpacing) {
            drawLine(blockRoadGlow, Offset(gx, 0f), Offset(gx, h), strokeWidth = 5.dp.toPx())
            drawLine(blockRoadCore, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1.2.dp.toPx())
            gx += gridSpacing
        }
        var gy = (cy % gridSpacing) - gridSpacing
        while (gy < h + gridSpacing) {
            drawLine(blockRoadGlow, Offset(0f, gy), Offset(w, gy), strokeWidth = 5.dp.toPx())
            drawLine(blockRoadCore, Offset(0f, gy), Offset(w, gy), strokeWidth = 1.2.dp.toPx())
            gy += gridSpacing
        }

        val highwayGlow = Color(0xFFF59E0B).copy(alpha = 0.34f)
        val highwayCore = Color(0xFFFDE68A).copy(alpha = 0.78f)
        drawLine(
            highwayGlow,
            Offset(cx - 280 * zoomScale, cy - 190 * zoomScale),
            Offset(cx + 280 * zoomScale, cy + 190 * zoomScale),
            strokeWidth = 11.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            highwayCore,
            Offset(cx - 280 * zoomScale, cy - 190 * zoomScale),
            Offset(cx + 280 * zoomScale, cy + 190 * zoomScale),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )

        routePath.reset()
        routePath.moveTo(cx, cy)
        routePath.lineTo(cx, cy - 48 * zoomScale)
        routePath.lineTo(cx + 64 * zoomScale, cy - 92 * zoomScale)
        routePath.lineTo(cx + 64 * zoomScale, cy - 170 * zoomScale)
        drawPath(
            path = routePath,
            color = accentColor.copy(alpha = 0.28f),
            style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = routePath,
            color = accentColor,
            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        rotate(degrees = bearingDeg, pivot = Offset(cx, cy)) {
            drawCircle(
                color = accentColor.copy(alpha = 0.22f),
                radius = 20.dp.toPx(),
                center = Offset(cx, cy)
            )
            arrowPath.reset()
            arrowPath.moveTo(cx, cy - 12.dp.toPx())
            arrowPath.lineTo(cx + 9.dp.toPx(), cy + 9.dp.toPx())
            arrowPath.lineTo(cx, cy + 4.dp.toPx())
            arrowPath.lineTo(cx - 9.dp.toPx(), cy + 9.dp.toPx())
            arrowPath.close()
            drawPath(arrowPath, color = accentColor)
        }
    }
}

@Composable
fun FloatingMiniMapOverlay(
    telemetry: VehicleTelemetryState,
    hasLocationPermission: Boolean,
    isInternetConnected: Boolean,
    surfaceColor: Color,
    maxStageWidthDp: Dp,
    maxStageHeightDp: Dp,
    widthFraction: Float,
    heightFraction: Float,
    autoLaunchGoogleMaps: Boolean,
    onResizeFractions: (Float, Float) -> Unit,
    onToggleAutoLaunchGoogleMaps: (Boolean) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onExpandFullMap: () -> Unit,
    onOpenGoogleMaps: (queryOverride: String?, adjacentSplit: Boolean) -> Unit,
    preferredNavAppLabel: String = "قوقل ماب",
    onOpenNavAppPicker: (() -> Unit)? = null,
    roadHazards: List<RoadHazardEntity> = emptyList(),
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val density = LocalDensity.current
    var liveWidthFraction by remember(widthFraction) {
        mutableFloatStateOf(clampMiniMapWidthFraction(widthFraction))
    }
    var liveHeightFraction by remember(heightFraction) {
        mutableFloatStateOf(clampMiniMapHeightFraction(heightFraction))
    }
    var mapZoomLevel by remember { mutableIntStateOf(16) }
    var mapStyleMode by remember { mutableStateOf(LiveMapStyleMode.NIGHT_TRAFFIC) }
    var recenterToken by remember { mutableIntStateOf(0) }
    var webMapFailed by remember { mutableStateOf(false) }
    var offlinePanOffset by remember { mutableStateOf(Offset.Zero) }
    var offlineZoom by remember { mutableFloatStateOf(1.15f) }

    val activeLat = telemetry.latitude ?: 24.7136
    val activeLon = telemetry.longitude ?: 46.6753

    LaunchedEffect(isInternetConnected) {
        if (isInternetConnected) {
            webMapFailed = false
        }
    }

    val panelWidthDp = (maxStageWidthDp * clampMiniMapWidthFraction(liveWidthFraction))
        .coerceIn(270.dp, (maxStageWidthDp - 16.dp).coerceAtLeast(270.dp))
    val panelHeightDp = (maxStageHeightDp * clampMiniMapHeightFraction(liveHeightFraction))
        .coerceIn(250.dp, (maxStageHeightDp - 16.dp).coerceAtLeast(250.dp))

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .size(width = panelWidthDp, height = panelHeightDp)
                .testTag("floating_mini_map_overlay"),
            color = surfaceColor.copy(alpha = (surfaceColor.alpha + 0.56f).coerceAtMost(0.94f)),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, accent.primary.copy(alpha = 0.72f)),
            shadowElevation = 16.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Concise Top Bar: Title/Street + Size Presets + Actions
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
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = "خرائط قوقل",
                                tint = accent.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = telemetry.currentStreetName?.takeIf { it.isNotBlank() }
                                        ?: "خرائط قوقل السريعة",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${telemetry.speedKmh} كم/س • ${compassDirectionAr(telemetry.compassBearingDeg)} • ${formatCoordinatesCompact(telemetry.latitude, telemetry.longitude)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ChakraPetchFontFamily,
                                        fontSize = 9.5.sp
                                    ),
                                    color = accent.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onExpandFullMap)
                                    .testTag("mini_map_expand_button"),
                                color = CockpitCardElevated.copy(alpha = 0.80f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, CockpitOutline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInFull,
                                        contentDescription = "فتح شاشة الملاحة",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDismiss)
                                    .testTag("mini_map_close_button"),
                                color = CockpitCardElevated.copy(alpha = 0.80f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, CockpitOutline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "إغلاق الخريطة",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Instant Resizable Size Presets + Auto-Launch Google Maps Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple("مصغرة", 0.36f, 0.56f),
                            Triple("نصف شاشة", 0.50f, 0.78f),
                            Triple("عريضة", 0.72f, 0.84f),
                            Triple("كاملة", 0.94f, 0.90f)
                        ).forEach { (label, wFrac, hFrac) ->
                            val selected = kotlin.math.abs(liveWidthFraction - wFrac) < 0.06f
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable {
                                        liveWidthFraction = wFrac
                                        liveHeightFraction = hFrac
                                        onResizeFractions(wFrac, hFrac)
                                    }
                                    .testTag("mini_map_size_${(wFrac * 100).toInt()}"),
                                color = if (selected) accent.primary else CockpitCardElevated.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = if (selected) ObsidianBlack else TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(CockpitCardElevated.copy(alpha = 0.65f))
                                .clickable { onToggleAutoLaunchGoogleMaps(!autoLaunchGoogleMaps) }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "فتح قوقل ماب تلقائي",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = if (autoLaunchGoogleMaps) accent.primary else TextSecondary,
                                maxLines = 1
                            )
                            Switch(
                                checked = autoLaunchGoogleMaps,
                                onCheckedChange = onToggleAutoLaunchGoogleMaps,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBlack,
                                    checkedTrackColor = accent.primary
                                ),
                                modifier = Modifier.size(width = 36.dp, height = 22.dp)
                            )
                        }
                    }

                    // Main Embedded Google Maps Area (with clean offline fallback)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianBlack)
                    ) {
                        if (!webMapFailed) {
                            GoogleLiveWebMap(
                                latitude = activeLat,
                                longitude = activeLon,
                                bearingDeg = telemetry.compassBearingDeg,
                                speedKmh = telemetry.speedKmh,
                                zoomLevel = mapZoomLevel,
                                styleMode = mapStyleMode,
                                recenterToken = recenterToken,
                                roadHazards = roadHazards,
                                onZoomChangedByUser = { mapZoomLevel = it },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            offlinePanOffset += dragAmount
                                        }
                                    }
                            ) {
                                NightAutomotiveMapCanvas(
                                    bearingDeg = telemetry.compassBearingDeg,
                                    accentColor = accent.primary,
                                    zoomScale = offlineZoom,
                                    panOffset = offlinePanOffset,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // GPS Pill Overlay
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clickable {
                                    if (!hasLocationPermission) {
                                        onRequestLocationPermission()
                                    } else {
                                        webMapFailed = false
                                        recenterToken++
                                    }
                                },
                            color = ObsidianBlack.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (telemetry.hasGpsLock) StatusOptimal else CockpitOutline)
                        ) {
                            Text(
                                text = if (telemetry.hasGpsLock) {
                                    "GPS دقيق • ${telemetry.speedKmh} كم/س"
                                } else if (!hasLocationPermission) {
                                    "اضغط لتفعيل GPS"
                                } else {
                                    "جاري تحديد الموقع..."
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontSize = 10.sp
                                ),
                                color = if (telemetry.hasGpsLock) StatusOptimal else accent.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        // Map Style Selector (Night Traffic / Day / Satellite)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                LiveMapStyleMode.NIGHT_TRAFFIC to "ليلي",
                                LiveMapStyleMode.DAY_TRAFFIC to "نهاري",
                                LiveMapStyleMode.SATELLITE to "قمر"
                            ).forEach { (mode, shortLabel) ->
                                val selected = mode == mapStyleMode
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            mapStyleMode = mode
                                            webMapFailed = false
                                        }
                                        .testTag("mini_map_style_${mode.id}"),
                                    color = if (selected) accent.primary else ObsidianBlack.copy(alpha = 0.82f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = shortLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (selected) ObsidianBlack else TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Concise Zoom + Recenter Floating Controls
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        mapZoomLevel = (mapZoomLevel + 1).coerceAtMost(20)
                                        offlineZoom = (offlineZoom + 0.25f).coerceAtMost(2.6f)
                                    },
                                color = ObsidianBlack.copy(alpha = 0.85f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, CockpitOutline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = "تكبير", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        mapZoomLevel = (mapZoomLevel - 1).coerceAtLeast(4)
                                        offlineZoom = (offlineZoom - 0.25f).coerceAtLeast(0.6f)
                                    },
                                color = ObsidianBlack.copy(alpha = 0.85f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, CockpitOutline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "تصغير", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        offlinePanOffset = Offset.Zero
                                        offlineZoom = 1.15f
                                        mapZoomLevel = 16
                                        webMapFailed = false
                                        recenterToken++
                                    },
                                color = accent.primary,
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = "توسيط موقعي", tint = ObsidianBlack, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Quick 1-Tap Google Maps Destinations + Direct Google Maps Launch + Resize Handle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenGoogleMaps(null, false) }
                                    .testTag("mini_map_open_google_maps"),
                                color = accent.primary,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = "فتح $preferredNavAppLabel",
                                        tint = ObsidianBlack,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "فتح $preferredNavAppLabel",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ObsidianBlack,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (onOpenNavAppPicker != null) {
                                Surface(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = onOpenNavAppPicker)
                                        .testTag("mini_map_switch_nav_app"),
                                    color = CockpitCardElevated.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapHoriz,
                                            contentDescription = "تغيير برنامج الخرائط",
                                            tint = accent.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            listOf(
                                "أقرب محطة وقود" to Icons.Rounded.LocalGasStation,
                                "المنزل" to Icons.Rounded.Home,
                                "صيانة هافال" to Icons.Rounded.Navigation
                            ).forEach { (query, icon) ->
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenGoogleMaps(query, false) },
                                    color = CockpitCardElevated.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CockpitOutline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(icon, contentDescription = null, tint = accent.primary, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = query,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Drag-to-resize grip corner (anchored at visual bottom-right of Top-Left panel)
                        Surface(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .pointerInput(maxStageWidthDp, maxStageHeightDp) {
                                    detectDragGestures(
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val maxWpx = with(density) { maxStageWidthDp.toPx() }.coerceAtLeast(1f)
                                            val maxHpx = with(density) { maxStageHeightDp.toPx() }.coerceAtLeast(1f)
                                            liveWidthFraction = clampMiniMapWidthFraction(
                                                liveWidthFraction + (dragAmount.x / maxWpx)
                                            )
                                            liveHeightFraction = clampMiniMapHeightFraction(
                                                liveHeightFraction + (dragAmount.y / maxHpx)
                                            )
                                        },
                                        onDragEnd = {
                                            onResizeFractions(liveWidthFraction, liveHeightFraction)
                                        }
                                    )
                                }
                                .testTag("mini_map_drag_resize_handle"),
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.65f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = "اسحب لتغيير حجم الخريطة",
                                    tint = accent.primary,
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
