package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.hazard.ActiveRoadHazardAlert
import com.example.data.hazard.PendingQuickHazardCapture
import com.example.data.hazard.RadarAlertSeverity
import com.example.data.hazard.RoadHazardType
import com.example.data.hazard.RoadShockPromptState
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.ceil
import kotlinx.coroutines.delay

fun roadHazardIcon(type: RoadHazardType): ImageVector = when (type) {
    RoadHazardType.SPEED_BUMP -> Icons.Rounded.Warning
    RoadHazardType.POTHOLE -> Icons.Rounded.ReportProblem
    RoadHazardType.RADAR -> Icons.Rounded.Speed
    RoadHazardType.CURVE_DANGER -> Icons.Rounded.PriorityHigh
    RoadHazardType.SAND_TRAP -> Icons.Rounded.Terrain
    RoadHazardType.CAMELS -> Icons.Rounded.Pets
    RoadHazardType.FLOOD -> Icons.Rounded.WaterDrop
    RoadHazardType.CHECKPOINT -> Icons.Rounded.Security
    RoadHazardType.STEEP_SLOPE -> Icons.Rounded.TrendingDown
    RoadHazardType.GENERAL_WARNING -> Icons.Rounded.Warning
}

fun roadHazardAccentColor(type: RoadHazardType): Color = when (type) {
    RoadHazardType.SPEED_BUMP -> Color(0xFFF59E0B)
    RoadHazardType.POTHOLE -> Color(0xFFEA580C)
    RoadHazardType.RADAR -> Color(0xFFEF4444)
    RoadHazardType.CURVE_DANGER -> Color(0xFFE11D48)
    RoadHazardType.SAND_TRAP -> Color(0xFFD97706)
    RoadHazardType.CAMELS -> Color(0xFFB45309)
    RoadHazardType.FLOOD -> Color(0xFF0EA5E9)
    RoadHazardType.CHECKPOINT -> Color(0xFF3B82F6)
    RoadHazardType.STEEP_SLOPE -> Color(0xFFA855F7)
    RoadHazardType.GENERAL_WARNING -> Color(0xFFF59E0B)
}

@Composable
fun RoadHazardApproachingBanner(
    alert: ActiveRoadHazardAlert?,
    onDeleteFixed: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = alert != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(160)),
        modifier = modifier
    ) {
        val current = alert ?: return@AnimatedVisibility
        val isCalmRadar = current.isCalmRadarOnly
        val isCritical = current.isCriticalUrgent
        val hazardColor = if (isCalmRadar) Color(0xFF38BDF8) else roadHazardAccentColor(current.hazard.type)

        val pulseTransition = rememberInfiniteTransition(label = "hazardBannerPulse")
        val pulseAlpha by pulseTransition.animateFloat(
            initialValue = if (isCritical) 0.55f else 0.80f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isCritical) 480 else 950),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hazardPulseAlpha"
        )

        val containerColor = when {
            isCalmRadar -> Color(0xFF0C1D2E).copy(alpha = 0.94f)
            isCritical -> Color(0xFF310B10).copy(alpha = 0.96f)
            else -> Color(0xFF23170A).copy(alpha = 0.95f)
        }
        val borderColor = hazardColor.copy(alpha = if (isCritical) pulseAlpha else 0.85f)

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = containerColor,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(if (isCritical) 2.2.dp else 1.5.dp, borderColor),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .testTag("road_hazard_approaching_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pulsing hazard badge
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(hazardColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = roadHazardIcon(current.hazard.type),
                            contentDescription = current.hazard.displayTitleAr,
                            tint = hazardColor.copy(alpha = pulseAlpha),
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    // Hazard label + speed context
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = current.hazard.displayTitleAr,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val radarLimit = current.hazard.radarSpeedLimitKmh
                            if (current.hazard.type == RoadHazardType.RADAR && radarLimit != null) {
                                Surface(
                                    color = if (current.radarSeverity == RadarAlertSeverity.OVERSPEED_CRITICAL) {
                                        StatusCritical
                                    } else {
                                        Color(0xFF0284C7)
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "حد $radarLimit",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = ChakraPetchFontFamily
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        val subtitle = when {
                            current.radarSeverity == RadarAlertSeverity.OVERSPEED_CRITICAL ->
                                "سرعتك ${current.currentSpeedKmh} كم/س — هدّئ السرعة الآن!"
                            isCalmRadar ->
                                "سرعتك ${current.currentSpeedKmh} كم/س ضمن الحد المسموح (تنبيه بصري هادئ)"
                            else ->
                                "أمامك على نفس المسار • يعمل بدون إنترنت"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCritical) Color(0xFFFCA5A5) else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Live countdown distance pill (400 م -> 250 م -> 100 م)
                    Surface(
                        color = hazardColor.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, hazardColor.copy(alpha = 0.85f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = current.formattedDistanceAr,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 20.sp
                                ),
                                color = if (isCalmRadar) Color(0xFF7DD3FC) else Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "متبقي",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = TextSecondary
                            )
                        }
                    }

                    // 1-Tap Delete / Fixed button
                    Surface(
                        color = CockpitCardElevated.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CockpitOutline),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDeleteFixed(current.hazard.id) }
                            .testTag("road_hazard_banner_delete_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف أو تم الإصلاح",
                                tint = StatusCaution,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "تم الإصلاح",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("road_hazard_banner_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إخفاء التنبيه",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RoadHazardQuickSaveOverlay(
    pending: PendingQuickHazardCapture?,
    onSelectType: (type: RoadHazardType, radarSpeedLimitKmh: Int?, bothDirections: Boolean) -> Unit,
    onRadarStepOpened: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = pending != null,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(150)),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(140)),
        modifier = modifier
    ) {
        val capture = pending ?: return@AnimatedVisibility
        var pickingRadarSpeed by remember(capture.captureId) { mutableStateOf(false) }
        var bothDirections by remember(capture.captureId) { mutableStateOf(capture.defaultBothDirections) }
        val totalWindowMs = if (pickingRadarSpeed) 6_000L else 5_000L
        var phaseStartedAt by remember(capture.captureId, pickingRadarSpeed) {
            mutableLongStateOf(System.currentTimeMillis())
        }
        var remainingMs by remember(capture.captureId, pickingRadarSpeed) {
            mutableLongStateOf(totalWindowMs)
        }

        LaunchedEffect(capture.captureId, pickingRadarSpeed) {
            phaseStartedAt = System.currentTimeMillis()
            while (true) {
                val elapsed = System.currentTimeMillis() - phaseStartedAt
                val rem = (totalWindowMs - elapsed).coerceAtLeast(0L)
                remainingMs = rem
                if (rem <= 0L) break
                delay(80L)
            }
        }

        val progress = (remainingMs.toFloat() / totalWindowMs.toFloat()).coerceIn(0f, 1f)
        val remainingSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = CockpitCard.copy(alpha = 0.96f),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.8.dp, StatusCaution.copy(alpha = 0.90f)),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .testTag("road_hazard_quick_save_overlay")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header row + live countdown + cancel
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (pickingRadarSpeed) {
                                    "اختر حد سرعة الكاميرا / ساهر"
                                } else {
                                    "حفظ نقطة تحذير سريعة (أوفلاين)"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextPrimary
                            )
                            val subtitle = buildString {
                                append(
                                    if (pickingRadarSpeed) {
                                        "يُحفظ تلقائياً كـ «ساهر» خلال $remainingSec ث"
                                    } else {
                                        "يُحفظ تلقائياً كـ «نقطة تحذير» خلال $remainingSec ث بدون تشتيت"
                                    }
                                )
                                if (!pickingRadarSpeed && capture.appliedBackOffsetMeters >= 15) {
                                    append(" • تعويض -${capture.appliedBackOffsetMeters} م")
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusCaution,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Direction quick toggle (Same heading vs Both directions)
                        Surface(
                            color = if (bothDirections) Color(0xFF0EA5E9).copy(alpha = 0.22f) else CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (bothDirections) Color(0xFF38BDF8) else CockpitOutline
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { bothDirections = !bothDirections }
                                .testTag("road_hazard_quick_direction_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "تبديل اتجاه التنبيه",
                                    tint = if (bothDirections) Color(0xFF38BDF8) else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (bothDirections) "كلا الاتجاهين" else "اتجاهك فقط",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("road_hazard_quick_cancel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إلغاء حفظ النقطة",
                                tint = TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (pickingRadarSpeed) StatusCritical else StatusCaution,
                        trackColor = CockpitOutline.copy(alpha = 0.4f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )

                    if (!pickingRadarSpeed) {
                        // 4 large zero-distraction primary hazard buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoadHazardType.quickPrimaryTypes.forEach { hazardType ->
                                val tint = roadHazardAccentColor(hazardType)
                                Surface(
                                    color = tint.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.5.dp, tint.copy(alpha = 0.85f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 78.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            if (hazardType == RoadHazardType.RADAR) {
                                                pickingRadarSpeed = true
                                                bothDirections = false
                                                onRadarStepOpened()
                                            } else {
                                                onSelectType(hazardType, null, bothDirections)
                                            }
                                        }
                                        .testTag("road_hazard_quick_type_${hazardType.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = roadHazardIcon(hazardType),
                                            contentDescription = hazardType.labelAr,
                                            tint = tint,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = hazardType.labelAr,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            ),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Quick Radar Speed Limit Picker (60 / 80 / 100 / 120 / 140 / بدون حد)
                        val limits: List<Int?> = listOf(60, 80, 100, 120, 140, null)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            limits.forEach { limit ->
                                Surface(
                                    color = StatusCritical.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.4.dp, StatusCritical.copy(alpha = 0.80f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 60.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onSelectType(RoadHazardType.RADAR, limit, bothDirections)
                                        }
                                        .testTag("road_hazard_radar_limit_${limit ?: "none"}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = limit?.toString() ?: "بدون حد",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = if (limit != null) ChakraPetchFontFamily else MaterialTheme.typography.titleMedium.fontFamily,
                                                fontWeight = FontWeight.Black,
                                                fontSize = if (limit != null) 18.sp else 12.sp
                                            ),
                                            color = TextPrimary,
                                            maxLines = 1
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
fun RoadShockAutoPromptBanner(
    prompt: RoadShockPromptState?,
    onSaveType: (RoadHazardType) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = prompt != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(150)),
        modifier = modifier
    ) {
        val current = prompt ?: return@AnimatedVisibility
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = Color(0xFF26170A).copy(alpha = 0.96f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.6.dp, Color(0xFFEA580C)),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .testTag("road_shock_auto_prompt_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReportProblem,
                        contentDescription = "رصد مطب أو حفرة قوية",
                        tint = Color(0xFFF97316),
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تم رصد مطب/حفرة قوية — هل تحفظها؟",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "شدة الصدمة ${String.format(Locale.US, "%.1f", current.peakGForce)}G • السرعة ${current.speedKmh} كم/س",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                    Surface(
                        color = Color(0xFFF59E0B),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSaveType(RoadHazardType.SPEED_BUMP) }
                            .testTag("road_shock_save_bump_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "حفظ مطب",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ObsidianBlack
                            )
                        }
                    }
                    Surface(
                        color = Color(0xFFEA580C),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSaveType(RoadHazardType.POTHOLE) }
                            .testTag("road_shock_save_pothole_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "حفظ حفرة",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("road_shock_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "تجاهل",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RoadHazardStatusToastBanner(
    messageAr: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !messageAr.isNullOrBlank(),
        enter = fadeIn(tween(160)) + slideInVertically(initialOffsetY = { -it / 2 }),
        exit = fadeOut(tween(150)) + slideOutVertically(targetOffsetY = { -it / 2 }),
        modifier = modifier
    ) {
        val text = messageAr ?: return@AnimatedVisibility
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = Color(0xFF0D1F1A).copy(alpha = 0.94f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, StatusOptimal.copy(alpha = 0.85f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onDismiss)
                    .testTag("road_hazard_status_toast")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StatusOptimal,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
            }
        }
    }
}
