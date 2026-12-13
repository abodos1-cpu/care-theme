package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCool
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ThermalGaugesCard(
    engineTempC: Int,
    gearboxTempC: Int,
    batteryVolts: Float,
    fuelPercent: Int,
    engineCriticalTemp: Int = 105,
    gearboxCriticalTemp: Int = 105,
    isObdLiveEngine: Boolean = false,
    isObdLiveGearbox: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current

    Surface(
        modifier = modifier.testTag("thermal_gauges_card"),
        color = CockpitCard,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, CockpitOutline)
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
                        imageVector = Icons.Rounded.DeviceThermostat,
                        contentDescription = "درجة حرارة المحرك والقير",
                        tint = accent.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "حرارة المحرك والقير",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = when {
                                isObdLiveEngine && isObdLiveGearbox -> "قراءة OBD-II مباشرة (المحرك + القير)"
                                isObdLiveEngine -> "قراءة المحرك OBD مباشر • القير افتراضي"
                                else -> "بدون قطعة OBD (قيم افتراضية)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isObdLiveEngine) StatusOptimal else TextSecondary
                        )
                    }
                }
                Text(
                    text = "${String.format("%.1f", batteryVolts)}V • وقود $fuelPercent%",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularThermalGauge(
                    titleAr = "حرارة المحرك",
                    subtitleAr = "حد التنبيه: ${engineCriticalTemp}°C",
                    tempC = engineTempC,
                    minTemp = 40,
                    maxTemp = 135,
                    warnTemp = (engineCriticalTemp - 6).coerceAtLeast(75),
                    criticalTemp = engineCriticalTemp,
                    accentColor = accent.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("engine_temp_gauge")
                )

                CircularThermalGauge(
                    titleAr = "حرارة القير",
                    subtitleAr = "حد التنبيه: ${gearboxCriticalTemp}°C",
                    tempC = gearboxTempC,
                    minTemp = 40,
                    maxTemp = 135,
                    warnTemp = (gearboxCriticalTemp - 6).coerceAtLeast(75),
                    criticalTemp = gearboxCriticalTemp,
                    accentColor = accent.secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gearbox_temp_gauge")
                )
            }
        }
    }
}

@Composable
fun CircularThermalGauge(
    titleAr: String,
    subtitleAr: String,
    tempC: Int,
    minTemp: Int,
    maxTemp: Int,
    warnTemp: Int,
    criticalTemp: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val fraction = ((tempC - minTemp).toFloat() / (maxTemp - minTemp).toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "thermal_gauge_anim"
    )

    val zoneColor = when {
        tempC >= criticalTemp -> StatusCritical
        tempC >= warnTemp -> StatusCaution
        tempC < 65 -> StatusCool
        else -> StatusOptimal
    }
    val statusLabel = when {
        tempC >= criticalTemp -> "حرارة عالية!"
        tempC >= warnTemp -> "مرتفع نسبياً"
        tempC < 65 -> "بارد"
        else -> "مثالي"
    }

    Surface(
        modifier = modifier,
        color = CockpitCardElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CockpitOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val diameter = size.minDimension * 0.88f
                    val radius = diameter / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val topLeft = Offset(center.x - radius, center.y - radius)
                    val arcSize = Size(diameter, diameter)

                    // Outer subtle glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(zoneColor.copy(alpha = 0.14f), Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    // Background track arc (240 degree sweep)
                    drawArc(
                        color = CockpitOutline,
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Active temperature arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(StatusCool, accentColor, zoneColor),
                            center = center
                        ),
                        startAngle = 150f,
                        sweepAngle = animatedFraction * 240f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Precision degree ticks
                    for (i in 0..12) {
                        val angleRad = (150f + (i / 12f) * 240f) * (PI / 180.0)
                        val rOut = radius - 13.dp.toPx()
                        val rIn = rOut - (if (i % 3 == 0) 6.dp.toPx() else 3.dp.toPx())
                        drawLine(
                            color = if (i / 12f <= animatedFraction) zoneColor else TextMuted.copy(alpha = 0.5f),
                            start = Offset(
                                center.x + (cos(angleRad) * rIn).toFloat(),
                                center.y + (sin(angleRad) * rIn).toFloat()
                            ),
                            end = Offset(
                                center.x + (cos(angleRad) * rOut).toFloat(),
                                center.y + (sin(angleRad) * rOut).toFloat()
                            ),
                            strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Pointer dot on arc tip
                    val tipRad = (150f + animatedFraction * 240f) * (PI / 180.0)
                    val tipCenter = Offset(
                        center.x + (cos(tipRad) * radius).toFloat(),
                        center.y + (sin(tipRad) * radius).toFloat()
                    )
                    drawCircle(color = zoneColor, radius = 6.dp.toPx(), center = tipCenter)
                    drawCircle(color = TextPrimary, radius = 2.5.dp.toPx(), center = tipCenter)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${tempC}°",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextPrimary
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = zoneColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = titleAr,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = subtitleAr,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
