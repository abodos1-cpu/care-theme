package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prayer.PrayerTimesUiState
import com.example.data.preferences.clampMiddleWidgetScale
import com.example.data.weather.WeatherPresets
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.LocalCockpitUiStyle
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PrayerQiblaWidget(
    prayerTimes: PrayerTimesUiState,
    compassBearingDeg: Float,
    hasLiveCompassSensor: Boolean,
    selectedCityId: String,
    hasGpsLock: Boolean,
    hudBackgroundAlpha: Float,
    scale: Float = 1.0f,
    isEditMode: Boolean = false,
    onLongPressEdit: (() -> Unit)? = null,
    onSelectCity: (String) -> Unit = {},
    availableWidth: Dp = 200.dp,
    availableHeight: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val middleAccent = accent.middleIconColor
    val secondaryAccent = if (accent.hasCustomMiddleIcons) middleAccent else accent.secondary
    val textColors = LocalCockpitTextColors.current
    val uiStyle = LocalCockpitUiStyle.current
    val safeScale = clampMiddleWidgetScale(scale)
    var showDetailsDialog by remember { mutableStateOf(false) }

    val relativeQiblaAngle = if (hasLiveCompassSensor) {
        (((prayerTimes.qibla.bearingDeg - compassBearingDeg) % 360f) + 360f) % 360f
    } else {
        prayerTimes.qibla.bearingDeg
    }
    val animatedNeedleAngle by animateFloatAsState(
        targetValue = relativeQiblaAngle,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "qibla_needle_angle"
    )

    val legibilityShadow = Shadow(
        color = Color.Black.copy(alpha = 0.88f),
        offset = Offset(0f, 1.5f),
        blurRadius = 4f
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = modifier
                .clip(uiStyle.cardShape(compact = false))
                .then(
                    if (!isEditMode) {
                        Modifier.combinedClickable(
                            onClick = { showDetailsDialog = true },
                            onLongClick = onLongPressEdit
                        )
                    } else {
                        Modifier
                    }
                )
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            middleAccent.copy(alpha = (hudBackgroundAlpha * 0.28f).coerceIn(0.05f, 0.20f)),
                            Color.Black.copy(alpha = (hudBackgroundAlpha * 0.36f).coerceIn(0.04f, 0.22f)),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("prayer_qibla_widget")
        ) {
            val boxFactor = minOf(availableWidth.value / 196f, availableHeight.value / 96f).coerceIn(0.62f, 2.00f)
            val fontScale = maxOf(boxFactor, safeScale * 0.88f).coerceIn(0.64f, 1.85f)
            val dialSize = (minOf(availableHeight * 0.74f, availableWidth * 0.42f)).coerceIn(42.dp, 150.dp)

            val next = prayerTimes.nextPrayer
            val remainingClean = remember(prayerTimes.remainingTextAr) {
                prayerTimes.remainingTextAr
                    .removePrefix("بعد ")
                    .trim()
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy((6f * fontScale.coerceIn(0.75f, 1.3f)).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Right side (RTL start): Large Next Prayer + Remaining Time directly below
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mosque,
                            contentDescription = "الصلاة القادمة",
                            tint = middleAccent,
                            modifier = Modifier.size((12f * fontScale).dp.coerceIn(10.dp, 22.dp))
                        )
                        Icon(
                            imageVector = if (prayerTimes.isFromGps) Icons.Rounded.GpsFixed else Icons.Rounded.LocationOn,
                            contentDescription = prayerTimes.locationNameAr,
                            tint = secondaryAccent.copy(alpha = 0.90f),
                            modifier = Modifier.size((10f * fontScale).dp.coerceIn(8.dp, 18.dp))
                        )
                        Text(
                            text = prayerTimes.locationNameAr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (9.5f * fontScale).sp,
                                shadow = legibilityShadow
                            ),
                            color = textColors.heading.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Prominent Next Prayer Name + Time
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(top = 1.dp)
                    ) {
                        Text(
                            text = next?.titleAr ?: "الصلاة",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (16f * fontScale).sp,
                                shadow = legibilityShadow
                            ),
                            color = middleAccent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (next != null) {
                            Text(
                                text = "${next.formattedTime}${next.periodAr}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = (15.5f * fontScale).sp,
                                    fontFeatureSettings = "tnum",
                                    shadow = legibilityShadow
                                ),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Remaining Time directly underneath Next Prayer
                    Row(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(middleAccent.copy(alpha = 0.16f))
                            .padding(horizontal = (6f * fontScale.coerceIn(0.8f, 1.2f)).dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "متبقي $remainingClean",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (11.5f * fontScale).sp,
                                fontFeatureSettings = "tnum",
                                shadow = legibilityShadow
                            ),
                            color = textColors.primary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Left side (RTL end): Large Qibla Compass + Bearing Degree
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    QiblaMiniCompassDial(
                        arrowAngleDeg = animatedNeedleAngle,
                        accentColor = middleAccent,
                        secondaryColor = secondaryAccent,
                        showNorthMarker = !hasLiveCompassSensor,
                        modifier = Modifier.size(dialSize)
                    )
                    Text(
                        text = "${prayerTimes.qibla.bearingDeg.roundToInt()}° ${prayerTimes.qibla.directionAr}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (9.5f * fontScale).sp,
                            fontFeatureSettings = "tnum",
                            shadow = legibilityShadow
                        ),
                        color = middleAccent,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showDetailsDialog) {
        PrayerQiblaDetailDialog(
            prayerTimes = prayerTimes,
            selectedCityId = selectedCityId,
            hasGpsLock = hasGpsLock,
            hasLiveCompassSensor = hasLiveCompassSensor,
            onSelectCity = { cityId ->
                onSelectCity(cityId)
                showDetailsDialog = false
            },
            onDismiss = { showDetailsDialog = false }
        )
    }
}

@Composable
private fun QiblaMiniCompassDial(
    arrowAngleDeg: Float,
    accentColor: Color,
    secondaryColor: Color,
    showNorthMarker: Boolean,
    modifier: Modifier = Modifier
) {
    val needlePath = remember { Path() }
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = (minOf(size.width, size.height) / 2f) - 2.dp.toPx()
        if (radius <= 2f) return@Canvas

        // Soft ambient glow behind Qibla dial (borderless aesthetic)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.24f),
                    accentColor.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = radius * 1.12f
            ),
            radius = radius * 1.12f,
            center = Offset(cx, cy)
        )

        // Subtle outer compass track
        drawCircle(
            color = accentColor.copy(alpha = 0.42f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.8.dp.toPx())
        )

        // Tick marks every 45 deg
        for (i in 0 until 8) {
            val angleRad = (i * 45.0 - 90.0) * (PI / 180.0)
            val isMajor = i % 2 == 0
            val rIn = radius * if (isMajor) 0.77f else 0.85f
            val rOut = radius * 0.96f
            drawLine(
                color = if (i == 0 && showNorthMarker) secondaryColor else accentColor.copy(alpha = if (isMajor) 0.62f else 0.30f),
                start = Offset(cx + (cos(angleRad) * rIn).toFloat(), cy + (sin(angleRad) * rIn).toFloat()),
                end = Offset(cx + (cos(angleRad) * rOut).toFloat(), cy + (sin(angleRad) * rOut).toFloat()),
                strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Rotated Qibla pointer + Kaaba glyph at tip
        rotate(degrees = arrowAngleDeg, pivot = Offset(cx, cy)) {
            val tipY = cy - radius * 0.74f
            val tailY = cy + radius * 0.44f
            val halfW = radius * 0.17f

            // Glowing Qibla arrow head pointing toward Kaaba
            needlePath.reset()
            needlePath.moveTo(cx, tipY)
            needlePath.lineTo(cx + halfW, cy + radius * 0.04f)
            needlePath.lineTo(cx, cy - radius * 0.06f)
            needlePath.lineTo(cx - halfW, cy + radius * 0.04f)
            needlePath.close()
            drawPath(path = needlePath, color = accentColor)

            // Subtle tail shaft
            drawLine(
                color = secondaryColor.copy(alpha = 0.52f),
                start = Offset(cx, cy + radius * 0.02f),
                end = Offset(cx, tailY),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Stylized Kaaba icon at Qibla bearing on the ring
            val kSize = (radius * 0.28f).coerceIn(5.dp.toPx(), 10.dp.toPx())
            val kTop = cy - radius * 0.93f
            drawRoundRect(
                color = Color(0xFF111827),
                topLeft = Offset(cx - kSize / 2f, kTop),
                size = Size(kSize, kSize),
                cornerRadius = CornerRadius(1.5.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFFE5B84B),
                topLeft = Offset(cx - kSize / 2f, kTop),
                size = Size(kSize, kSize),
                cornerRadius = CornerRadius(1.5.dp.toPx()),
                style = Stroke(width = 1.1.dp.toPx())
            )
            // Golden Kaaba belt
            drawLine(
                color = Color(0xFFFBBF24),
                start = Offset(cx - kSize * 0.42f, kTop + kSize * 0.34f),
                end = Offset(cx + kSize * 0.42f, kTop + kSize * 0.34f),
                strokeWidth = 1.2.dp.toPx()
            )
        }

        // Center pivot
        drawCircle(
            color = accentColor,
            radius = 3.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

@Composable
private fun PrayerQiblaDetailDialog(
    prayerTimes: PrayerTimesUiState,
    selectedCityId: String,
    hasGpsLock: Boolean,
    hasLiveCompassSensor: Boolean,
    onSelectCity: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CockpitCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Mosque, contentDescription = null, tint = accent.primary)
                    Column {
                        Text(
                            text = "مواقيت الصلاة واتجاه القبلة",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${prayerTimes.locationNameAr} • تقويم ${prayerTimes.methodNameAr}" +
                                if (prayerTimes.isRamadanIshaRule) " (رمضان +120د)" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.primary
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Qibla detail summary
                    Surface(
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Explore, contentDescription = null, tint = accent.primary)
                                Column {
                                    Text(
                                        text = "القبلة: ${prayerTimes.qibla.bearingDeg.roundToInt()}° (${prayerTimes.qibla.directionAr})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "المسافة لمكة: ${prayerTimes.qibla.distanceKm} كم • " +
                                            if (hasLiveCompassSensor) "موجه بالبوصلة الحية" else "زاوية من الشمال الحقيقي",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Full 6 prayer times list
                    prayerTimes.entries.forEach { entry ->
                        Surface(
                            color = if (entry.isNext) accent.primary.copy(alpha = 0.16f) else CockpitCardElevated.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp),
                            border = if (entry.isNext) BorderStroke(1.dp, accent.primary) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (entry.isNext) "${entry.titleAr} (القادمة ${prayerTimes.remainingTextAr})" else entry.titleAr,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (entry.isNext) accent.primary else TextPrimary
                                )
                                Text(
                                    text = "${entry.formattedTime} ${entry.periodAr}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    // Quick city / GPS switcher (also syncs Weather)
                    Text(
                        text = "الموقع (تتحدث المواقيت والطقس معاً):",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val gpsSelected = selectedCityId == "gps"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectCity("gps") },
                            color = if (gpsSelected) accent.primary else CockpitCardElevated,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (hasGpsLock) "GPS حالي" else "GPS تلقائي",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (gpsSelected) ObsidianBlack else TextPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                            )
                        }
                        WeatherPresets.cities.take(3).forEach { city ->
                            val selected = selectedCityId == city.id
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectCity(city.id) },
                                color = if (selected) accent.primary else CockpitCardElevated,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = city.nameAr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) ObsidianBlack else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WeatherPresets.cities.drop(3).forEach { city ->
                            val selected = selectedCityId == city.id
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectCity(city.id) },
                                color = if (selected) accent.primary else CockpitCardElevated,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = city.nameAr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) ObsidianBlack else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("إغلاق", color = accent.primary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
