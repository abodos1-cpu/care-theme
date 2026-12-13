package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitUiStyle
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThemeDecoratedIcon
import com.example.ui.theme.themeSurfaceDecorator
import java.util.Locale
import kotlin.math.abs

fun formatTripElapsedDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

@Composable
fun HomeTripMeterWidget(
    tripKm: Double,
    tripElapsedSeconds: Long,
    odometerKm: Double,
    customScale: Float,
    tripBackgroundTrackingEnabled: Boolean = true,
    isBackgroundTripTrackerRunning: Boolean = false,
    accentColor: Color,
    secondaryAccentColor: Color,
    glassColor: Color,
    hudBackgroundAlpha: Float,
    onSetTripScale: (Float) -> Unit,
    onToggleBackgroundTracking: (Boolean) -> Unit = {},
    onResetTripA: () -> Unit,
    onResetAllTrips: () -> Unit,
    onResetAllIncludingOdometer: () -> Unit,
    compactStrip: Boolean = true,
    middleBarScale: Float = 1.10f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var dragScale by remember(customScale) { mutableFloatStateOf(customScale.coerceIn(0.75f, 1.40f)) }
    var isResizing by remember { mutableStateOf(false) }
    var showTuneDialog by remember { mutableStateOf(false) }
    var confirmOdoReset by remember { mutableStateOf(false) }

    val mScale = middleBarScale.coerceIn(0.75f, 1.45f)
    val textScale = mScale.coerceIn(0.84f, 1.26f)
    val activeScale = dragScale.coerceIn(0.75f, 1.40f)
    val valueSp = if (compactStrip) (12.8f * activeScale.coerceIn(0.85f, 1.15f) * textScale).sp else (15f * activeScale * textScale).sp
    val labelSp = ((if (compactStrip) 9.8f else 11f) * textScale).sp
    val elapsedFormatted = remember(tripElapsedSeconds) { formatTripElapsedDuration(tripElapsedSeconds) }
    val uiStyle = LocalCockpitUiStyle.current
    val tripShape = uiStyle.cardShape(compact = false)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .heightIn(min = ((if (compactStrip) 58f else 66f) * mScale).dp.coerceAtLeast(48.dp))
                .clip(tripShape)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        var pinched = false
                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } >= 2) {
                                val zoom = event.calculateZoom()
                                if (abs(zoom - 1f) > 0.004f) {
                                    pinched = true
                                    isResizing = true
                                    dragScale = (dragScale * zoom).coerceIn(0.75f, 1.40f)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                        if (pinched) {
                            isResizing = false
                            onSetTripScale(dragScale)
                        }
                    }
                }
                .clickable { showTuneDialog = true }
                .testTag("home_trip_meter_widget"),
            color = glassColor.copy(alpha = (hudBackgroundAlpha + 0.10f).coerceAtMost(0.86f)),
            shape = tripShape,
            border = BorderStroke(
                width = if (isResizing) 1.6.dp else uiStyle.borderWidthDp.dp,
                color = accentColor.copy(alpha = if (isResizing) 0.95f else 0.48f)
            )
        ) {
            Column(
                modifier = Modifier
                    .themeSurfaceDecorator(
                        mode = uiStyle.surfaceDecoratorMode,
                        highlightColor = accentColor,
                        isActive = isResizing
                    )
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        ThemeDecoratedIcon(
                            imageVector = uiStyle.iconSet.tripMeter,
                            contentDescription = "عداد الرحلة",
                            tint = accentColor,
                            badgeMode = uiStyle.iconBadgeMode,
                            iconSize = (18f * mScale).dp,
                            containerSize = (25f * mScale).dp
                        )
                        Text(
                            text = "الرحلة",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = (11f * textScale).sp
                            ),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isBackgroundTripTrackerRunning || tripBackgroundTrackingEnabled) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isBackgroundTripTrackerRunning) StatusOptimal else accentColor.copy(alpha = 0.7f))
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val actionShape = uiStyle.cardShape(compact = true)
                        Box(
                            modifier = Modifier
                                .size((26f * mScale).dp)
                                .clip(actionShape)
                                .background(accentColor.copy(alpha = 0.14f))
                                .clickable { showTuneDialog = true }
                                .testTag("trip_tune_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = uiStyle.iconSet.tripTune,
                                contentDescription = "تعديل وتصفير عداد الرحلة",
                                tint = accentColor,
                                modifier = Modifier.size((15f * mScale).dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size((26f * mScale).dp)
                                .clip(actionShape)
                                .background(secondaryAccentColor.copy(alpha = 0.14f))
                                .clickable {
                                    onResetAllTrips()
                                    Toast.makeText(context, "تم تصفير مسافة ووقت الرحلة", Toast.LENGTH_SHORT).show()
                                }
                                .testTag("trip_quick_reset_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = uiStyle.iconSet.tripReset,
                                contentDescription = "تصفير سريع للرحلة",
                                tint = accentColor,
                                modifier = Modifier.size((15f * mScale).dp)
                            )
                        }
                    }
                }

                // Clean 2-metric layout: Trip Distance (km) + Elapsed Trip Time (HH:MM:SS)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الكيلوات",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = labelSp),
                            color = TextSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", tripKm)} كم",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                fontSize = valueSp
                            ),
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(
                        modifier = Modifier
                            .size(width = 1.dp, height = 22.dp)
                            .background(CockpitOutline.copy(alpha = 0.65f))
                    )

                    Column(modifier = Modifier.weight(1.1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "وقت الرحلة",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = labelSp),
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = elapsedFormatted,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                fontSize = valueSp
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

    if (showTuneDialog) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AlertDialog(
                onDismissRequest = {
                    confirmOdoReset = false
                    showTuneDialog = false
                },
                containerColor = CockpitCard,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = {
                    Text(
                        text = "عداد الرحلة (${(activeScale * 100).toInt()}%)",
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("trip_meter_tune_panel")
                    ) {
                        Text(
                            text = "مسافة الرحلة: ${String.format(Locale.US, "%.1f", tripKm)} كم • وقت الرحلة: $elapsedFormatted • الممشى الكلي: ${String.format(Locale.US, "%,.0f", odometerKm)} كم",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextPrimary
                        )

                        Slider(
                            value = activeScale,
                            onValueChange = {
                                dragScale = it
                                onSetTripScale(it)
                            },
                            valueRange = 0.75f..1.40f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = CockpitOutline
                            ),
                            modifier = Modifier.testTag("trip_scale_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تشغيل عداد الرحلة في الخلفية",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (isBackgroundTripTrackerRunning) {
                                        "نشط الآن: يحسب المسافة والوقت عند تصغير أو إغلاق التطبيق"
                                    } else {
                                        "يحفظ المسافة والوقت تلقائياً حتى في الخلفية"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isBackgroundTripTrackerRunning) StatusOptimal else TextSecondary
                                )
                            }
                            Switch(
                                checked = tripBackgroundTrackingEnabled,
                                onCheckedChange = onToggleBackgroundTracking,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBlack,
                                    checkedTrackColor = accentColor
                                ),
                                modifier = Modifier.testTag("trip_background_tracking_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onResetTripA()
                                        Toast.makeText(context, "تم تصفير الرحلة والوقت", Toast.LENGTH_SHORT).show()
                                    }
                                    .testTag("reset_trip_a_button"),
                                color = accentColor.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f))
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        "تصفير الرحلة والوقت",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accentColor
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (!confirmOdoReset) {
                                            confirmOdoReset = true
                                        } else {
                                            onResetAllIncludingOdometer()
                                            confirmOdoReset = false
                                            Toast.makeText(context, "تم تصفير جميع العدادات والإجمالي", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .testTag("reset_odo_and_all_button"),
                                color = if (confirmOdoReset) StatusCritical else CockpitCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.65f))
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        text = if (confirmOdoReset) "تأكيد تصفير الكل؟" else "تصفير الإجمالي",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (confirmOdoReset) Color.White else StatusCritical
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            Toast.makeText(context, "تم حفظ إعدادات عداد الرحلة ✓", Toast.LENGTH_SHORT).show()
                            confirmOdoReset = false
                            showTuneDialog = false
                        }
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = "حفظ", tint = accentColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("حفظ", color = accentColor, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}
