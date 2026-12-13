package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.SpeedometerSize
import com.example.data.preferences.SpeedometerStyle
import com.example.data.telemetry.compassDirectionAr
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SpeedometerCard(
    speedKmh: Int,
    rpm: Int,
    speedLimitKmh: Int,
    odometerKm: Double,
    tripKm: Double,
    compassBearingDeg: Float,
    style: SpeedometerStyle,
    size: SpeedometerSize,
    barColor: Color = LocalCockpitAccent.current.primary,
    onSelectStyle: (SpeedometerStyle) -> Unit,
    onSelectSize: (SpeedometerSize) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    var showCustomizeControls by remember { mutableStateOf(false) }

    val animatedSpeed by animateFloatAsState(
        targetValue = speedKmh.toFloat().coerceIn(0f, 220f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "speed_anim"
    )
    val animatedRpm by animateFloatAsState(
        targetValue = rpm.toFloat().coerceIn(0f, 7000f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rpm_anim"
    )
    val widthFraction by animateFloatAsState(
        targetValue = when (size) {
            SpeedometerSize.SMALL -> 0.72f
            SpeedometerSize.MEDIUM -> 0.88f
            SpeedometerSize.LARGE -> 1.0f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "speedometer_card_scale"
    )
    val isOverLimit = speedKmh > speedLimitKmh
    val headingText = "${compassDirectionAr(compassBearingDeg)} ${compassBearingDeg.toInt() % 360}°"

    Surface(
        modifier = modifier,
        color = CockpitCard,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isOverLimit) StatusCritical.copy(alpha = 0.7f) else CockpitOutline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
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
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = "عداد السرعة",
                        tint = barColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = style.titleAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                // Direct interactive speedometer settings icon for changing both Size & Style
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showCustomizeControls = !showCustomizeControls }
                        .testTag("switch_speedometer_button"),
                    color = if (showCustomizeControls) accent.primary else CockpitCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (showCustomizeControls) accent.primary else CockpitOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "تخصيص حجم ونوع العداد",
                            tint = if (showCustomizeControls) ObsidianBlack else accent.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "الحجم والنوع",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (showCustomizeControls) ObsidianBlack else TextPrimary
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showCustomizeControls) {
                Surface(
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("حجم العداد:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SpeedometerSize.entries.forEach { sizeOpt ->
                                val active = sizeOpt == size
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectSize(sizeOpt) },
                                    color = if (active) accent.primary else CockpitCard,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                        Text(
                                            text = sizeOpt.labelAr,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (active) ObsidianBlack else TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        Text("نوع العداد (${SpeedometerStyle.entries.size} أشكال):", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SpeedometerStyle.entries.forEach { styleOpt ->
                                val active = styleOpt == style
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectStyle(styleOpt) }
                                        .testTag("vehicle_speed_style_${styleOpt.id}"),
                                    color = if (active) accent.primary else CockpitCard,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = styleOpt.shortLabelAr,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (active) ObsidianBlack else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val dialActiveColor = if (isOverLimit) StatusCritical else barColor
            val dialBrush = remember(dialActiveColor, accent.secondary, isOverLimit) {
                Brush.linearGradient(
                    colors = if (isOverLimit) {
                        listOf(StatusCritical, Color(0xFFFF8A65))
                    } else {
                        listOf(dialActiveColor, accent.secondary, dialActiveColor)
                    }
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(widthFraction)
                    .aspectRatio(1.12f)
                    .testTag("speedometer_canvas"),
                contentAlignment = Alignment.Center
            ) {
                MultiStyleSpeedometerDialCanvas(
                    style = style,
                    animatedSpeed = animatedSpeed,
                    rpm = animatedRpm,
                    gaugeBrush = dialBrush,
                    barColor = barColor,
                    accentColor = accent.primary,
                    secondaryColor = accent.secondary,
                    isOverLimit = isOverLimit
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (animatedRpm > 0f) {
                        Surface(
                            color = dialActiveColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "RPM ${animatedRpm.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = dialActiveColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${animatedSpeed.toInt()}",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp),
                        color = if (isOverLimit) StatusCritical else TextPrimary
                    )
                    Text(
                        text = "كم/س • $headingText • الحد $speedLimitKmh",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverLimit) StatusCritical else TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricChip(
                    label = "المسافة الكلية (ODO)",
                    value = "${String.format("%,.0f", odometerKm)} كم",
                    accentColor = accent.primary
                )
                MetricChip(
                    label = "الرحلة (TRIP)",
                    value = "${String.format("%.1f", tripKm)} كم",
                    accentColor = accent.secondary
                )
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String, accentColor: Color) {
    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CockpitOutline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor
            )
        }
    }
}
