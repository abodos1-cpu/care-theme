package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.preferences.SpeedometerStyle
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MultiStyleSpeedometerDialCanvas(
    style: SpeedometerStyle,
    animatedSpeed: Float,
    rpm: Float,
    gaugeBrush: Brush,
    barColor: Color,
    accentColor: Color,
    secondaryColor: Color,
    isOverLimit: Boolean,
    modifier: Modifier = Modifier
) {
    val activeColor = if (isOverLimit) StatusCritical else barColor
    val fraction = (animatedSpeed / 220f).coerceIn(0f, 1f)
    val rpmFraction = (rpm / 7000f).coerceIn(0f, 1f)
    val reusablePath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val d = size.minDimension * 0.92f
        val r = d / 2f
        val c = Offset(size.width / 2f, size.height * 0.50f)
        val tl = Offset(c.x - r, c.y - r)
        val arcSize = Size(d, d)

        when (style) {
            SpeedometerStyle.CLASSIC_ANALOG -> {
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 145f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 8.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 145f,
                    sweepAngle = fraction * 250f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 8.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawDialTicks(c, r - 11.dp.toPx(), 16, 145f, 250f, activeColor, fraction)
                drawPointerNeedle(c, r - 14.dp.toPx(), 145f + fraction * 250f, activeColor, 2.8.dp.toPx())
            }

            SpeedometerStyle.DIGITAL_SPORT -> {
                val segs = 22
                val activeSegs = (fraction * segs).toInt()
                for (i in 0 until segs) {
                    val startA = 145f + i * (250f / segs) + 1.4f
                    val sweepA = (250f / segs) - 2.8f
                    if (i < activeSegs) {
                        drawArc(
                            brush = gaugeBrush,
                            startAngle = startA,
                            sweepAngle = sweepA,
                            useCenter = false,
                            topLeft = tl,
                            size = arcSize,
                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Butt)
                        )
                    } else {
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = startA,
                            sweepAngle = sweepA,
                            useCenter = false,
                            topLeft = tl,
                            size = arcSize,
                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Butt)
                        )
                    }
                }
            }

            SpeedometerStyle.MINIMAL_HUD -> {
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 4.5.dp.toPx())
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = -90f,
                    sweepAngle = fraction * 360f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
                val tipRad = (-90f + fraction * 360f) * (PI / 180.0)
                val tip = Offset(c.x + (cos(tipRad) * r).toFloat(), c.y + (sin(tipRad) * r).toFloat())
                drawCircle(activeColor, 5.5.dp.toPx(), tip)
                drawCircle(Color.White, 2.2.dp.toPx(), tip)
            }

            SpeedometerStyle.CYBER_TURBINE -> {
                // Radial turbine blades inside ring + split neon arcs
                for (b in 0 until 12) {
                    val ang = (b * 30.0) * (PI / 180.0)
                    val pIn = Offset(c.x + (cos(ang) * (r * 0.56f)).toFloat(), c.y + (sin(ang) * (r * 0.56f)).toFloat())
                    val pOut = Offset(c.x + (cos(ang + 0.16) * (r * 0.80f)).toFloat(), c.y + (sin(ang + 0.16) * (r * 0.80f)).toFloat())
                    val lit = (b / 12f) <= fraction
                    drawLine(
                        color = if (lit) activeColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f),
                        start = pIn,
                        end = pOut,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 6.dp.toPx())
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 135f,
                    sweepAngle = fraction * 270f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            SpeedometerStyle.STEALTH_HUD -> {
                // Aviation tactical brackets + curved side wings
                val wingR = r * 0.94f
                val wingTl = Offset(c.x - wingR, c.y - wingR)
                val wingSize = Size(wingR * 2f, wingR * 2f)
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 128f,
                    sweepAngle = 104f,
                    useCenter = false,
                    topLeft = wingTl,
                    size = wingSize,
                    style = Stroke(width = 5.dp.toPx())
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = 308f,
                    sweepAngle = 104f,
                    useCenter = false,
                    topLeft = wingTl,
                    size = wingSize,
                    style = Stroke(width = 5.dp.toPx())
                )
                val halfSweep = (fraction * 104f).coerceIn(0f, 104f)
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 232f - halfSweep,
                    sweepAngle = halfSweep,
                    useCenter = false,
                    topLeft = wingTl,
                    size = wingSize,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Butt)
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 308f,
                    sweepAngle = halfSweep,
                    useCenter = false,
                    topLeft = wingTl,
                    size = wingSize,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Butt)
                )
                // Crosshair reticle ticks
                drawLine(activeColor.copy(alpha = 0.7f), Offset(c.x - r * 0.76f, c.y), Offset(c.x - r * 0.56f, c.y), 2.dp.toPx())
                drawLine(activeColor.copy(alpha = 0.7f), Offset(c.x + r * 0.56f, c.y), Offset(c.x + r * 0.76f, c.y), 2.dp.toPx())
                drawLine(secondaryColor.copy(alpha = 0.5f), Offset(c.x, c.y - r * 0.78f), Offset(c.x, c.y - r * 0.62f), 2.dp.toPx())
            }

            SpeedometerStyle.GT_TWIN_RING -> {
                // Outer speed ring
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 135f,
                    sweepAngle = fraction * 270f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                )
                // Inner racing RPM ring
                val ir = r * 0.78f
                val itl = Offset(c.x - ir, c.y - ir)
                val isize = Size(ir * 2f, ir * 2f)
                drawArc(
                    color = Color.White.copy(alpha = 0.10f),
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = itl,
                    size = isize,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (rpm > 5200f) StatusCaution else secondaryColor,
                    startAngle = 150f,
                    sweepAngle = rpmFraction * 240f,
                    useCenter = false,
                    topLeft = itl,
                    size = isize,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            SpeedometerStyle.CHRONO_GOLD -> {
                // Luxury stepped chronograph watch rings + 36 fine ticks + golden spear needle
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f),
                    radius = r,
                    center = c,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.30f),
                    radius = r - 6.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawDialTicks(c, r - 8.dp.toPx(), 28, 135f, 270f, activeColor, fraction)
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 135f,
                    sweepAngle = fraction * 270f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPointerNeedle(c, r - 12.dp.toPx(), 135f + fraction * 270f, activeColor, 3.2.dp.toPx())
            }

            SpeedometerStyle.NEON_ARC_PRO -> {
                // Triple glowing concentric neon arcs
                drawArc(
                    color = activeColor.copy(alpha = 0.16f),
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 140f,
                    sweepAngle = fraction * 260f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                val innerR = r * 0.82f
                drawArc(
                    color = secondaryColor.copy(alpha = 0.65f),
                    startAngle = 140f,
                    sweepAngle = fraction * 260f,
                    useCenter = false,
                    topLeft = Offset(c.x - innerR, c.y - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            SpeedometerStyle.OFFROAD_4X4 -> {
                // Rugged octagon armor frame + chunky 4x4 speed blocks
                drawPolygonFrame(reusablePath, c, r, 8, Color.White.copy(alpha = 0.22f), 2.5.dp.toPx())
                drawPolygonFrame(reusablePath, c, r * 0.90f, 8, activeColor.copy(alpha = 0.28f), 1.5.dp.toPx())
                val segs = 16
                val activeSegs = (fraction * segs).toInt()
                val ringR = r * 0.78f
                val rTl = Offset(c.x - ringR, c.y - ringR)
                val rSize = Size(ringR * 2f, ringR * 2f)
                for (i in 0 until segs) {
                    drawArc(
                        color = if (i < activeSegs) activeColor else Color.White.copy(alpha = 0.14f),
                        startAngle = 140f + i * (260f / segs) + 1.8f,
                        sweepAngle = (260f / segs) - 3.6f,
                        useCenter = false,
                        topLeft = rTl,
                        size = rSize,
                        style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }
            }

            SpeedometerStyle.LINEAR_HORIZON -> {
                // Futuristic twin horizontal horizon bars (top & bottom) + curved wing caps
                val barW = d * 0.86f
                val barLeft = c.x - barW / 2f
                val topBarY = c.y - r * 0.62f
                val botBarY = c.y + r * 0.56f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    topLeft = Offset(barLeft, topBarY),
                    size = Size(barW, 10.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )
                drawRoundRect(
                    brush = gaugeBrush,
                    topLeft = Offset(barLeft, topBarY),
                    size = Size((barW * fraction).coerceAtLeast(6.dp.toPx()), 10.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )
                // RPM horizon bar below
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.12f),
                    topLeft = Offset(barLeft + barW * 0.10f, botBarY),
                    size = Size(barW * 0.80f, 5.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                drawRoundRect(
                    color = secondaryColor,
                    topLeft = Offset(barLeft + barW * 0.10f, botBarY),
                    size = Size((barW * 0.80f * rpmFraction).coerceAtLeast(4.dp.toPx()), 5.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                // Side framing parentheses
                drawArc(
                    color = activeColor.copy(alpha = 0.45f),
                    startAngle = 145f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = activeColor.copy(alpha = 0.45f),
                    startAngle = -35f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            SpeedometerStyle.VECTOR_HEX -> {
                // Sleek double hexagon frame + sweeping core arc
                drawPolygonFrame(reusablePath, c, r, 6, Color.White.copy(alpha = 0.20f), 2.5.dp.toPx())
                drawPolygonFrame(reusablePath, c, r * 0.88f, 6, activeColor.copy(alpha = 0.72f * (0.35f + fraction * 0.65f)), 3.dp.toPx())
                val ir = r * 0.76f
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(c.x - ir, c.y - ir),
                    size = Size(ir * 2f, ir * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 135f,
                    sweepAngle = fraction * 270f,
                    useCenter = false,
                    topLeft = Offset(c.x - ir, c.y - ir),
                    size = Size(ir * 2f, ir * 2f),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            SpeedometerStyle.RPM_SHIFT_PRO -> {
                // Progressive F1-inspired top LED shift light blocks + lower speed arc
                val leds = 14
                val activeLeds = (fraction * leds).toInt()
                for (i in 0 until leds) {
                    val ledColor = when {
                        i >= activeLeds -> Color.White.copy(alpha = 0.15f)
                        i >= 11 -> StatusCritical
                        i >= 8 -> StatusCaution
                        else -> StatusOptimal
                    }
                    drawArc(
                        color = ledColor,
                        startAngle = 195f + i * (150f / leds) + 1.2f,
                        sweepAngle = (150f / leds) - 2.4f,
                        useCenter = false,
                        topLeft = tl,
                        size = arcSize,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }
                val ir = r * 0.84f
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 135f,
                    sweepAngle = fraction * 270f,
                    useCenter = false,
                    topLeft = Offset(c.x - ir, c.y - ir),
                    size = Size(ir * 2f, ir * 2f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            SpeedometerStyle.RETRO_APEX -> {
                // 80s Synthwedge top arch + glowing dashed horizon base
                val segs = 18
                val activeSegs = (fraction * segs).toInt()
                for (i in 0 until segs) {
                    val segRatio = i / segs.toFloat()
                    val strokeW = (5f + segRatio * 10f).dp.toPx()
                    drawArc(
                        color = if (i < activeSegs) {
                            if (i > 14) StatusCritical else activeColor
                        } else {
                            Color.White.copy(alpha = 0.13f)
                        },
                        startAngle = 165f + i * (210f / segs) + 1.4f,
                        sweepAngle = (210f / segs) - 2.8f,
                        useCenter = false,
                        topLeft = tl,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                    )
                }
                drawLine(
                    color = secondaryColor.copy(alpha = 0.55f),
                    start = Offset(c.x - r * 0.72f, c.y + r * 0.44f),
                    end = Offset(c.x + r * 0.72f, c.y + r * 0.44f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            SpeedometerStyle.APEX_CARBON_GT -> {
                // Motorsport Carbon GT: deep double carbon bezel, segmented track ribs, redline tip & razor needle
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = r,
                    center = c,
                    style = Stroke(width = 3.dp.toPx())
                )
                for (i in 0 until 24) {
                    val ang = (135f + i * (270f / 23f)) * (PI / 180.0)
                    val outR = r - 3.dp.toPx()
                    val inR = outR - if (i % 3 == 0) 8.dp.toPx() else 4.dp.toPx()
                    drawLine(
                        color = when {
                            i >= 19 -> StatusCritical.copy(alpha = 0.85f)
                            (i / 23f) <= fraction -> activeColor.copy(alpha = 0.92f)
                            else -> Color.White.copy(alpha = 0.22f)
                        },
                        start = Offset(c.x + (cos(ang) * inR).toFloat(), c.y + (sin(ang) * inR).toFloat()),
                        end = Offset(c.x + (cos(ang) * outR).toFloat(), c.y + (sin(ang) * outR).toFloat()),
                        strokeWidth = if (i % 3 == 0) 2.5.dp.toPx() else 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                val gtR = r * 0.82f
                val gtTl = Offset(c.x - gtR, c.y - gtR)
                val gtSize = Size(gtR * 2f, gtR * 2f)
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = gtTl,
                    size = gtSize,
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Butt)
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 135f,
                    sweepAngle = fraction * 270f,
                    useCenter = false,
                    topLeft = gtTl,
                    size = gtSize,
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Butt)
                )
                // Redline accent sector
                drawArc(
                    color = StatusCritical.copy(alpha = 0.72f),
                    startAngle = 351f,
                    sweepAngle = 54f,
                    useCenter = false,
                    topLeft = gtTl,
                    size = gtSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPointerNeedle(c, r * 0.76f, 135f + fraction * 270f, if (fraction >= 0.80f) StatusCritical else activeColor, 3.2.dp.toPx())
            }

            SpeedometerStyle.F1_TELEMETRY_ARC -> {
                // F1 Telemetry Aero Arc: multi-stage top shift LEDs + aggressive split side wings + RPM lower bar
                val stages = 16
                val lit = (fraction * stages).toInt()
                for (i in 0 until stages) {
                    val segColor = when {
                        i >= lit -> Color.White.copy(alpha = 0.14f)
                        i >= 12 -> StatusCritical
                        i >= 8 -> Color(0xFF38BDF8)
                        else -> StatusOptimal
                    }
                    drawArc(
                        color = segColor,
                        startAngle = 180f + i * (180f / stages) + 1.2f,
                        sweepAngle = (180f / stages) - 2.4f,
                        useCenter = false,
                        topLeft = tl,
                        size = arcSize,
                        style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }
                val innerR = r * 0.80f
                val iTl = Offset(c.x - innerR, c.y - innerR)
                val iSize = Size(innerR * 2f, innerR * 2f)
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = 155f,
                    sweepAngle = 230f,
                    useCenter = false,
                    topLeft = iTl,
                    size = iSize,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 155f,
                    sweepAngle = fraction * 230f,
                    useCenter = false,
                    topLeft = iTl,
                    size = iSize,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
                // Aero bottom RPM wing bar
                val rpmW = d * 0.64f
                val rpmLeft = c.x - rpmW / 2f
                val rpmY = c.y + r * 0.54f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f),
                    topLeft = Offset(rpmLeft, rpmY),
                    size = Size(rpmW, 6.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                drawRoundRect(
                    color = if (rpmFraction > 0.78f) StatusCritical else secondaryColor,
                    topLeft = Offset(rpmLeft, rpmY),
                    size = Size((rpmW * rpmFraction).coerceAtLeast(5.dp.toPx()), 6.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }

            SpeedometerStyle.TWIN_TURBINE_SPORT -> {
                // Twin-Turbine Motorsport: mirrored opposing speed & boost arcs + angled turbine blades
                val bladeCount = 12
                for (i in 0 until bladeCount) {
                    val ang = (i * (360.0 / bladeCount)) * (PI / 180.0)
                    val angTip = (i * (360.0 / bladeCount) + 10.0) * (PI / 180.0)
                    val inR = r * 0.87f
                    val outR = r * 0.99f
                    drawLine(
                        color = activeColor.copy(alpha = if ((i / bladeCount.toFloat()) <= fraction) 0.72f else 0.18f),
                        start = Offset(c.x + (cos(ang) * inR).toFloat(), c.y + (sin(ang) * inR).toFloat()),
                        end = Offset(c.x + (cos(angTip) * outR).toFloat(), c.y + (sin(angTip) * outR).toFloat()),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                val midR = r * 0.80f
                val mTl = Offset(c.x - midR, c.y - midR)
                val mSize = Size(midR * 2f, midR * 2f)
                // Primary speed sweep
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = mTl,
                    size = mSize,
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 140f,
                    sweepAngle = fraction * 260f,
                    useCenter = false,
                    topLeft = mTl,
                    size = mSize,
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                )
                // Inner opposing RPM ring
                val boostR = r * 0.67f
                drawArc(
                    color = secondaryColor.copy(alpha = 0.85f),
                    startAngle = 40f,
                    sweepAngle = -(rpmFraction * 200f),
                    useCenter = false,
                    topLeft = Offset(c.x - boostR, c.y - boostR),
                    size = Size(boostR * 2f, boostR * 2f),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPointerNeedle(c, midR - 6.dp.toPx(), 140f + fraction * 260f, activeColor, 3.dp.toPx())
            }

            SpeedometerStyle.TRACK_TACH_RS -> {
                // Track RS High-Contrast Tachometer: wide precision ring, deep redline zone, sharp RS pointer
                drawCircle(
                    color = activeColor.copy(alpha = 0.22f),
                    radius = r,
                    center = c,
                    style = Stroke(width = 1.8.dp.toPx())
                )
                val rsR = r * 0.88f
                val rsTl = Offset(c.x - rsR, c.y - rsR)
                val rsSize = Size(rsR * 2f, rsR * 2f)
                // Redline band (last 22%)
                drawArc(
                    color = StatusCritical.copy(alpha = 0.40f),
                    startAngle = 351f,
                    sweepAngle = 54f,
                    useCenter = false,
                    topLeft = rsTl,
                    size = rsSize,
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Butt)
                )
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 135f,
                    sweepAngle = fraction * 270f,
                    useCenter = false,
                    topLeft = rsTl,
                    size = rsSize,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawDialTicks(c, r - 4.dp.toPx(), 24, 135f, 270f, activeColor, fraction)
                drawPointerNeedle(c, r * 0.78f, 135f + fraction * 270f, Color.White, 3.2.dp.toPx())
            }

            SpeedometerStyle.HYPER_JET_HUD -> {
                // Hyper Jet Supercar HUD: aggressive side vector wings + stepped kinetic outer chevrons
                val segs = 20
                val activeSegs = (fraction * segs).toInt()
                for (i in 0 until segs) {
                    val isUpperHalf = i < segs / 2
                    val startAngle = if (isUpperHalf) 150f + i * 11f else 290f + (i - segs / 2) * 11f
                    drawArc(
                        color = if (i < activeSegs) {
                            if (i >= 16) StatusCritical else activeColor
                        } else {
                            Color.White.copy(alpha = 0.14f)
                        },
                        startAngle = startAngle,
                        sweepAngle = 7.5f,
                        useCenter = false,
                        topLeft = tl,
                        size = arcSize,
                        style = Stroke(width = 9.5.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }
                // Angled side HUD wings using reusable Path
                reusablePath.reset()
                reusablePath.moveTo(c.x - r * 0.92f, c.y - r * 0.25f)
                reusablePath.lineTo(c.x - r * 1.03f, c.y)
                reusablePath.lineTo(c.x - r * 0.92f, c.y + r * 0.25f)
                reusablePath.moveTo(c.x + r * 0.92f, c.y - r * 0.25f)
                reusablePath.lineTo(c.x + r * 1.03f, c.y)
                reusablePath.lineTo(c.x + r * 0.92f, c.y + r * 0.25f)
                drawPath(
                    path = reusablePath,
                    color = secondaryColor.copy(alpha = 0.85f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                val innerJetR = r * 0.76f
                drawArc(
                    brush = gaugeBrush,
                    startAngle = 140f,
                    sweepAngle = fraction * 260f,
                    useCenter = false,
                    topLeft = Offset(c.x - innerJetR, c.y - innerJetR),
                    size = Size(innerJetR * 2f, innerJetR * 2f),
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun DrawScope.drawDialTicks(
    c: Offset,
    outerR: Float,
    count: Int,
    startAngleDeg: Float,
    sweepAngleDeg: Float,
    activeColor: Color,
    fraction: Float
) {
    for (i in 0..count) {
        val ratio = i.toFloat() / count
        val rad = (startAngleDeg + ratio * sweepAngleDeg) * (PI / 180.0)
        val isMajor = i % 2 == 0
        val innerR = outerR - if (isMajor) 7.dp.toPx() else 4.dp.toPx()
        val tickColor = when {
            ratio >= 0.80f -> StatusCritical.copy(alpha = 0.90f)
            ratio <= fraction -> activeColor.copy(alpha = 0.95f)
            else -> Color.White.copy(alpha = 0.45f)
        }
        drawLine(
            color = tickColor,
            start = Offset(c.x + (cos(rad) * innerR).toFloat(), c.y + (sin(rad) * innerR).toFloat()),
            end = Offset(c.x + (cos(rad) * outerR).toFloat(), c.y + (sin(rad) * outerR).toFloat()),
            strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawPointerNeedle(
    c: Offset,
    needleR: Float,
    angleDeg: Float,
    color: Color,
    strokeW: Float
) {
    val rad = angleDeg * (PI / 180.0)
    val startR = needleR * 0.48f
    val start = Offset(c.x + (cos(rad) * startR).toFloat(), c.y + (sin(rad) * startR).toFloat())
    val end = Offset(c.x + (cos(rad) * needleR).toFloat(), c.y + (sin(rad) * needleR).toFloat())
    drawLine(color = color.copy(alpha = 0.90f), start = start, end = end, strokeWidth = strokeW, cap = StrokeCap.Round)
    drawCircle(color = color, radius = 3.5.dp.toPx(), center = end)
    drawCircle(color = ObsidianBlack, radius = 1.4.dp.toPx(), center = end)
}

private fun DrawScope.drawPolygonFrame(
    path: Path,
    c: Offset,
    radius: Float,
    sides: Int,
    color: Color,
    strokeW: Float
) {
    path.reset()
    for (i in 0 until sides) {
        val ang = (-90.0 + i * (360.0 / sides)) * (PI / 180.0)
        val px = c.x + (cos(ang) * radius).toFloat()
        val py = c.y + (sin(ang) * radius).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path = path, color = color, style = Stroke(width = strokeW))
}
