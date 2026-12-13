package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.TirePressureUnit
import com.example.data.telemetry.TireInfo
import com.example.data.telemetry.VehicleTelemetryState
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TpmsCard(
    telemetry: VehicleTelemetryState,
    unit: TirePressureUnit,
    alertLowPsi: Int = 25,
    onToggleTireTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val tires = listOf(
        telemetry.frontLeftTire,
        telemetry.frontRightTire,
        telemetry.rearLeftTire,
        telemetry.rearRightTire
    )
    val anyCritical = tires.any { it.pressurePsi <= alertLowPsi }
    val anyWarning = tires.any { it.pressurePsi < 30 || it.isHigh }
    val headerBorder = when {
        anyCritical -> StatusCritical
        anyWarning -> StatusCaution
        else -> CockpitOutline
    }
    val headerTint = when {
        anyCritical -> StatusCritical
        anyWarning -> StatusCaution
        else -> accent.primary
    }

    Surface(
        modifier = modifier.testTag("tpms_card"),
        color = CockpitCard,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, headerBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Rounded.TireRepair,
                        contentDescription = "ضغط الإطارات",
                        tint = headerTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "ضغط الإطارات (المسموح 30+ PSI)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (telemetry.hasLiveTpms) {
                                "قراءة OBD-II مباشرة • تنبيه عند $alertLowPsi وأقل"
                            } else {
                                "افتراضي • تنبيه مستمر عند $alertLowPsi PSI فأقل"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (anyCritical) StatusCritical else if (telemetry.hasLiveTpms) StatusOptimal else TextSecondary
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleTireTest)
                        .testTag("tpms_test_alert_button"),
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CockpitOutline)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (anyWarning) "إعادة الضبط" else "اختبار تنبيه",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (anyCritical) StatusCritical else if (anyWarning) StatusCaution else accent.primary
                        )
                    }
                }
            }

            // Center vehicle diagram flanked by left & right tires
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Right column in RTL = Right side tires
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    TireReadoutTile(tire = telemetry.frontRightTire, unit = unit, alertLowPsi = alertLowPsi)
                    TireReadoutTile(tire = telemetry.rearRightTire, unit = unit, alertLowPsi = alertLowPsi)
                }

                // Overhead Black Haval H9 Silhouette Canvas
                HavalTopDownChassis(
                    accentColor = accent.primary,
                    flWarning = telemetry.frontLeftTire.pressurePsi < 30 || telemetry.frontLeftTire.isHigh,
                    frWarning = telemetry.frontRightTire.pressurePsi < 30 || telemetry.frontRightTire.isHigh,
                    rlWarning = telemetry.rearLeftTire.pressurePsi < 30 || telemetry.rearLeftTire.isHigh,
                    rrWarning = telemetry.rearRightTire.pressurePsi < 30 || telemetry.rearRightTire.isHigh,
                    modifier = Modifier
                        .width(108.dp)
                        .fillMaxHeight()
                        .padding(horizontal = 6.dp)
                )

                // Left column in RTL = Left side tires
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    TireReadoutTile(tire = telemetry.frontLeftTire, unit = unit, alertLowPsi = alertLowPsi)
                    TireReadoutTile(tire = telemetry.rearLeftTire, unit = unit, alertLowPsi = alertLowPsi)
                }
            }

            // Spare tire footer
            Surface(
                color = CockpitCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الإطار الاحتياطي الخلفي",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = formatPressure(telemetry.spareTirePsi, unit),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = ChakraPetchFontFamily),
                        color = StatusOptimal
                    )
                }
            }
        }
    }
}

@Composable
private fun TireReadoutTile(
    tire: TireInfo,
    unit: TirePressureUnit,
    alertLowPsi: Int
) {
    val statusColor = when {
        tire.pressurePsi <= alertLowPsi -> StatusCritical
        tire.pressurePsi < 30 || tire.isHigh -> StatusCaution
        else -> StatusOptimal
    }

    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (tire.pressurePsi < 30 || tire.isHigh) statusColor else CockpitOutline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = tire.labelAr,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatPressure(tire.pressurePsi, unit),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = statusColor
            )
            Text(
                text = "${tire.tempC}°C",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun HavalTopDownChassis(
    accentColor: Color,
    flWarning: Boolean,
    frWarning: Boolean,
    rlWarning: Boolean,
    rrWarning: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bodyW = w * 0.68f
        val bodyH = h * 0.86f
        val left = (w - bodyW) / 2f
        val top = (h - bodyH) / 2f

        // 4 Wheels
        val wheelW = w * 0.14f
        val wheelH = h * 0.16f
        val wheelPositions = listOf(
            Triple(Offset(left - wheelW * 0.45f, top + bodyH * 0.14f), flWarning, "FL"),
            Triple(Offset(left + bodyW - wheelW * 0.55f, top + bodyH * 0.14f), frWarning, "FR"),
            Triple(Offset(left - wheelW * 0.45f, top + bodyH * 0.68f), rlWarning, "RL"),
            Triple(Offset(left + bodyW - wheelW * 0.55f, top + bodyH * 0.68f), rrWarning, "RR")
        )
        wheelPositions.forEach { (pos, warn, _) ->
            val wheelColor = if (warn) StatusCritical else accentColor
            drawRoundRect(
                color = wheelColor.copy(alpha = 0.25f),
                topLeft = pos,
                size = Size(wheelW, wheelH),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            drawRoundRect(
                color = wheelColor,
                topLeft = pos,
                size = Size(wheelW, wheelH),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Black Haval H9 SUV Body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1F2633), Color(0xFF0B0E14), Color(0xFF1A202C))
            ),
            topLeft = Offset(left, top),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(18.dp.toPx())
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.65f),
            topLeft = Offset(left, top),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(18.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx())
        )

        // Windshield & Panoramic Sunroof
        drawRoundRect(
            color = Color(0xFF090C11),
            topLeft = Offset(left + bodyW * 0.14f, top + bodyH * 0.23f),
            size = Size(bodyW * 0.72f, bodyH * 0.50f),
            cornerRadius = CornerRadius(10.dp.toPx())
        )
        // Roof rails
        drawLine(
            color = Color(0xFF64748B),
            start = Offset(left + bodyW * 0.18f, top + bodyH * 0.30f),
            end = Offset(left + bodyW * 0.18f, top + bodyH * 0.85f),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = Color(0xFF64748B),
            start = Offset(left + bodyW * 0.82f, top + bodyH * 0.30f),
            end = Offset(left + bodyW * 0.82f, top + bodyH * 0.85f),
            strokeWidth = 2.dp.toPx()
        )

        // Front LED headlights glow
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(left + bodyW * 0.12f, top + 3.dp.toPx()),
            size = Size(bodyW * 0.22f, 3.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(left + bodyW * 0.66f, top + 3.dp.toPx()),
            size = Size(bodyW * 0.22f, 3.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx())
        )

        // Rear taillights
        drawRoundRect(
            color = StatusCritical.copy(alpha = 0.8f),
            topLeft = Offset(left + bodyW * 0.12f, top + bodyH - 6.dp.toPx()),
            size = Size(bodyW * 0.20f, 3.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
        drawRoundRect(
            color = StatusCritical.copy(alpha = 0.8f),
            topLeft = Offset(left + bodyW * 0.68f, top + bodyH - 6.dp.toPx()),
            size = Size(bodyW * 0.20f, 3.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
    }
}

private fun formatPressure(psi: Int, unit: TirePressureUnit): String = when (unit) {
    TirePressureUnit.PSI -> "$psi PSI"
    TirePressureUnit.BAR -> "${String.format("%.1f", psi * 0.0689476f)} BAR"
}
