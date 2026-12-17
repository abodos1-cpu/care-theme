package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.preferences.WeatherEffectPreviewMode
import com.example.data.preferences.WeatherScreenEffectStyle
import com.example.data.weather.WeatherUiState
import kotlin.math.PI
import kotlin.math.sin

enum class EffectiveWeatherCondition {
    CLEAR_DAY,
    CLEAR_NIGHT,
    CLOUDY,
    RAIN,
    STORM,
    DUST,
    SNOW
}

@Immutable
data class EffectiveWeatherVisual(
    val weatherCode: Int,
    val windKmh: Int,
    val isDay: Boolean,
    val conditionAr: String,
    val category: EffectiveWeatherCondition
)

fun resolveEffectiveWeatherVisual(
    weather: WeatherUiState,
    previewMode: WeatherEffectPreviewMode
): EffectiveWeatherVisual {
    val baseReady = weather as? WeatherUiState.Ready
    val baseIsDay = baseReady?.isDay ?: true
    if (previewMode != WeatherEffectPreviewMode.LIVE_AUTO) {
        val code = previewMode.overrideWeatherCode ?: 0
        val wind = previewMode.overrideWindKmh ?: 12
        val cond = previewMode.overrideConditionAr ?: "متغير"
        val isDay = when (previewMode) {
            WeatherEffectPreviewMode.THUNDERSTORM -> false
            WeatherEffectPreviewMode.CLEAR_SUN -> true
            else -> baseIsDay
        }
        return EffectiveWeatherVisual(
            weatherCode = code,
            windKmh = wind,
            isDay = isDay,
            conditionAr = cond,
            category = classifyWeatherCode(code, wind, isDay)
        )
    }
    return if (baseReady != null) {
        EffectiveWeatherVisual(
            weatherCode = baseReady.weatherCode,
            windKmh = baseReady.windKmh,
            isDay = baseReady.isDay,
            conditionAr = baseReady.conditionAr,
            category = classifyWeatherCode(baseReady.weatherCode, baseReady.windKmh, baseReady.isDay)
        )
    } else {
        EffectiveWeatherVisual(
            weatherCode = 0,
            windKmh = 10,
            isDay = true,
            conditionAr = "مستقر",
            category = EffectiveWeatherCondition.CLEAR_DAY
        )
    }
}

private fun classifyWeatherCode(weatherCode: Int, windKmh: Int, isDay: Boolean): EffectiveWeatherCondition {
    return when {
        weatherCode in listOf(95, 96, 99) -> EffectiveWeatherCondition.STORM
        weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82) -> EffectiveWeatherCondition.RAIN
        weatherCode in listOf(71, 73, 75) -> EffectiveWeatherCondition.SNOW
        weatherCode in listOf(45, 48) || windKmh >= 28 -> EffectiveWeatherCondition.DUST
        weatherCode in listOf(1, 2, 3) -> EffectiveWeatherCondition.CLOUDY
        isDay -> EffectiveWeatherCondition.CLEAR_DAY
        else -> EffectiveWeatherCondition.CLEAR_NIGHT
    }
}

@Immutable
private data class WeatherParticleSeed(
    val xFrac: Float,
    val yFrac: Float,
    val speedMul: Float,
    val sizeDp: Float,
    val alpha: Float,
    val phaseOffset: Float
)

@Composable
fun WeatherAtmosphereOverlay(
    weather: WeatherUiState,
    effectStyle: WeatherScreenEffectStyle,
    previewMode: WeatherEffectPreviewMode,
    modifier: Modifier = Modifier
) {
    if (effectStyle == WeatherScreenEffectStyle.OFF) return

    val effective = remember(weather, previewMode) {
        resolveEffectiveWeatherVisual(weather, previewMode)
    }

    val renderCondition = remember(effective.category, effectStyle, previewMode) {
        if (previewMode != WeatherEffectPreviewMode.LIVE_AUTO || effectStyle == WeatherScreenEffectStyle.DYNAMIC_AUTO) {
            effective.category
        } else {
            when (effectStyle) {
                WeatherScreenEffectStyle.NEON_RAIN_GLASS ->
                    if (effective.category == EffectiveWeatherCondition.STORM) EffectiveWeatherCondition.STORM
                    else if (effective.category == EffectiveWeatherCondition.CLEAR_DAY ||
                        effective.category == EffectiveWeatherCondition.CLEAR_NIGHT
                    ) EffectiveWeatherCondition.RAIN
                    else effective.category

                WeatherScreenEffectStyle.VOLUMETRIC_CLOUDS ->
                    if (effective.category == EffectiveWeatherCondition.CLEAR_DAY ||
                        effective.category == EffectiveWeatherCondition.CLEAR_NIGHT
                    ) EffectiveWeatherCondition.CLOUDY
                    else effective.category

                WeatherScreenEffectStyle.DESERT_DUST_STORM ->
                    if (effective.category == EffectiveWeatherCondition.CLEAR_DAY ||
                        effective.category == EffectiveWeatherCondition.CLEAR_NIGHT ||
                        effective.category == EffectiveWeatherCondition.CLOUDY
                    ) EffectiveWeatherCondition.DUST
                    else effective.category

                WeatherScreenEffectStyle.MINIMAL_EDGE_AURA -> effective.category
                WeatherScreenEffectStyle.DYNAMIC_AUTO, WeatherScreenEffectStyle.OFF -> effective.category
            }
        }
    }

    val isAmbientActive = effectStyle != WeatherScreenEffectStyle.DYNAMIC_AUTO ||
        renderCondition != EffectiveWeatherCondition.CLEAR_DAY

    if (!isAmbientActive && weather !is WeatherUiState.Ready) return

    val rainSeeds = remember {
        List(34) { idx ->
            val h1 = ((idx * 37 + 13) % 97) / 97f
            val h2 = ((idx * 53 + 29) % 89) / 89f
            WeatherParticleSeed(
                xFrac = h1,
                yFrac = h2,
                speedMul = 0.85f + (idx % 4) * 0.16f,
                sizeDp = 12f + (idx % 5) * 4.5f,
                alpha = 0.22f + (idx % 4) * 0.09f,
                phaseOffset = (idx * 0.137f) % 1f
            )
        }
    }

    val dustSeeds = remember {
        List(32) { idx ->
            val h1 = ((idx * 41 + 19) % 101) / 101f
            val h2 = ((idx * 67 + 7) % 83) / 83f
            WeatherParticleSeed(
                xFrac = h1,
                yFrac = 0.14f + h2 * 0.78f,
                speedMul = 0.75f + (idx % 5) * 0.18f,
                sizeDp = 2.0f + (idx % 4) * 1.15f,
                alpha = 0.20f + (idx % 4) * 0.08f,
                phaseOffset = (idx * 0.173f) % 1f
            )
        }
    }

    val dropletSeeds = remember {
        List(14) { idx ->
            val leftSide = idx % 2 == 0
            val x = if (leftSide) 0.03f + ((idx * 19) % 14) / 100f else 0.83f + ((idx * 23) % 14) / 100f
            val y = 0.08f + ((idx * 31) % 72) / 100f
            WeatherParticleSeed(
                xFrac = x,
                yFrac = y,
                speedMul = 0.5f + (idx % 3) * 0.2f,
                sizeDp = 2.5f + (idx % 3) * 1.4f,
                alpha = 0.24f + (idx % 3) * 0.09f,
                phaseOffset = (idx * 0.21f) % 1f
            )
        }
    }

    val edgeOnly = effectStyle == WeatherScreenEffectStyle.MINIMAL_EDGE_AURA
    val needsFlowAnimation = when (renderCondition) {
        EffectiveWeatherCondition.RAIN,
        EffectiveWeatherCondition.STORM,
        EffectiveWeatherCondition.DUST,
        EffectiveWeatherCondition.SNOW -> true
        EffectiveWeatherCondition.CLEAR_NIGHT -> !edgeOnly
        EffectiveWeatherCondition.CLOUDY,
        EffectiveWeatherCondition.CLEAR_DAY -> false
    }
    val needsDriftAnimation = renderCondition == EffectiveWeatherCondition.CLOUDY && !edgeOnly

    val transition = if (needsFlowAnimation || needsDriftAnimation) {
        rememberInfiniteTransition(label = "weather_atmosphere_overlay")
    } else {
        null
    }
    val flowPhaseState = if (needsFlowAnimation && transition != null) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing)
            ),
            label = "weather_flow_phase"
        )
    } else {
        null
    }
    val driftPhaseState = if (needsDriftAnimation && transition != null) {
        transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "weather_cloud_drift_phase"
        )
    } else {
        null
    }

    val ribbonPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val flowPhase = flowPhaseState?.value ?: 0f
        val driftPhase = driftPhaseState?.value ?: 0f
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (renderCondition) {
            EffectiveWeatherCondition.RAIN, EffectiveWeatherCondition.STORM -> {
                val isStorm = renderCondition == EffectiveWeatherCondition.STORM
                val intensity = if (isStorm) 1.0f else 0.78f

                // Cool storm / rain sky tint
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0EA5E9).copy(alpha = if (edgeOnly) 0.14f else 0.11f * intensity),
                            Color.Transparent,
                            Color(0xFF0284C7).copy(alpha = if (edgeOnly) 0.10f else 0.05f)
                        )
                    )
                )

                // Subtle lightning shimmer in storm mode
                if (isStorm && !edgeOnly && (flowPhase in 0.18f..0.22f || flowPhase in 0.72f..0.75f)) {
                    drawRect(
                        color = Color(0xFFE0F2FE).copy(alpha = 0.08f)
                    )
                }

                // Diagonal falling rain streaks
                val count = if (edgeOnly) 14 else rainSeeds.size
                for (i in 0 until count) {
                    val seed = rainSeeds[i]
                    val x = if (edgeOnly) {
                        if (i % 2 == 0) seed.xFrac * 0.18f * w else (0.82f + seed.xFrac * 0.18f) * w
                    } else {
                        seed.xFrac * w
                    }
                    val progress = (flowPhase * seed.speedMul + seed.phaseOffset) % 1f
                    val y = -30.dp.toPx() + progress * (h + 60.dp.toPx())
                    val streakLen = seed.sizeDp.dp.toPx() * (if (isStorm) 1.35f else 1.0f)
                    val slant = streakLen * 0.24f
                    drawLine(
                        color = if (i % 3 == 0) {
                            Color(0xFF7DD3FC).copy(alpha = seed.alpha * intensity)
                        } else {
                            Color(0xFFBAE6FD).copy(alpha = seed.alpha * 0.85f * intensity)
                        },
                        start = Offset(x, y),
                        end = Offset(x - slant, y + streakLen),
                        strokeWidth = (if (isStorm) 1.8f else 1.4f).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Wet glass droplets at left/right edges when NEON_RAIN_GLASS or RAIN/STORM
                if (effectStyle == WeatherScreenEffectStyle.NEON_RAIN_GLASS ||
                    effectStyle == WeatherScreenEffectStyle.DYNAMIC_AUTO ||
                    edgeOnly
                ) {
                    drawEdgeGlassDroplets(dropletSeeds, flowPhase, w, h)
                }
            }

            EffectiveWeatherCondition.CLOUDY -> {
                // Soft sky cloud bank gradient at top + edge haze
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFCBD5E1).copy(alpha = if (edgeOnly) 0.16f else 0.14f),
                            Color(0xFF94A3B8).copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    )
                )

                val shiftX = driftPhase * w * 0.06f
                if (!edgeOnly) {
                    // Drifting translucent cloud puffs across upper band
                    val puffs = listOf(
                        Triple(0.14f, 0.14f, 0.15f),
                        Triple(0.32f, 0.10f, 0.19f),
                        Triple(0.56f, 0.13f, 0.17f),
                        Triple(0.82f, 0.11f, 0.16f),
                        Triple(0.92f, 0.18f, 0.13f)
                    )
                    puffs.forEachIndexed { idx, (xf, yf, rf) ->
                        val dir = if (idx % 2 == 0) 1f else -0.7f
                        val cx = xf * w + shiftX * dir
                        val cy = yf * h
                        val rad = rf * h.coerceAtLeast(320f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFF1F5F9).copy(alpha = 0.16f),
                                    Color(0xFFCBD5E1).copy(alpha = 0.07f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = rad
                            ),
                            radius = rad,
                            center = Offset(cx, cy)
                        )
                    }
                } else {
                    // Edge mist vignette for MINIMAL_EDGE_AURA
                    drawEdgeAuraGlow(Color(0xFF94A3B8), alpha = 0.22f, w = w, h = h)
                }
            }

            EffectiveWeatherCondition.DUST -> {
                // Warm desert amber haze
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFD97706).copy(alpha = if (edgeOnly) 0.16f else 0.12f),
                            Color(0xFFF59E0B).copy(alpha = if (edgeOnly) 0.04f else 0.09f),
                            Color(0xFFB45309).copy(alpha = 0.14f)
                        )
                    )
                )

                // Horizontal sweeping desert sand & dust particles
                val count = if (edgeOnly) 14 else dustSeeds.size
                for (i in 0 until count) {
                    val seed = dustSeeds[i]
                    val progress = (flowPhase * seed.speedMul + seed.phaseOffset) % 1f
                    val x = progress * (w + 40.dp.toPx()) - 20.dp.toPx()
                    val y = if (edgeOnly) {
                        if (i % 2 == 0) seed.yFrac * 0.22f * h else (0.76f + seed.yFrac * 0.22f) * h
                    } else {
                        seed.yFrac * h + sin(progress * PI * 2.0 + i).toFloat() * 8.dp.toPx()
                    }
                    drawCircle(
                        color = if (i % 3 == 0) {
                            Color(0xFFFDE68A).copy(alpha = seed.alpha)
                        } else {
                            Color(0xFFF59E0B).copy(alpha = seed.alpha * 0.82f)
                        },
                        radius = seed.sizeDp.dp.toPx(),
                        center = Offset(x, y)
                    )
                }

                // Sweeping horizontal wind streaks
                if (!edgeOnly) {
                    for (row in 0..3) {
                        val baseY = h * (0.22f + row * 0.19f)
                        val prog = (flowPhase * (0.85f + row * 0.15f) + row * 0.24f) % 1f
                        val startX = prog * (w + 180.dp.toPx()) - 140.dp.toPx()
                        val segLen = 95.dp.toPx()
                        ribbonPath.reset()
                        ribbonPath.moveTo(startX, baseY)
                        ribbonPath.cubicTo(
                            startX + segLen * 0.35f,
                            baseY - 6.dp.toPx(),
                            startX + segLen * 0.70f,
                            baseY + 6.dp.toPx(),
                            startX + segLen,
                            baseY - 2.dp.toPx()
                        )
                        drawPath(
                            path = ribbonPath,
                            color = Color(0xFFFDE68A).copy(alpha = 0.22f),
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            EffectiveWeatherCondition.SNOW -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFE0F2FE).copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    )
                )
                val count = if (edgeOnly) 12 else 26
                for (i in 0 until count) {
                    val seed = rainSeeds[i]
                    val progress = (flowPhase * 0.55f * seed.speedMul + seed.phaseOffset) % 1f
                    val sway = sin(progress * PI * 3.0 + i).toFloat() * 14.dp.toPx()
                    val x = (seed.xFrac * w + sway).coerceIn(0f, w)
                    val y = progress * (h + 24.dp.toPx()) - 12.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = seed.alpha + 0.15f),
                        radius = (2.2f + (i % 3) * 0.9f).dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }

            EffectiveWeatherCondition.CLEAR_DAY -> {
                if (edgeOnly) {
                    drawEdgeAuraGlow(Color(0xFFFBBF24), alpha = 0.14f, w = w, h = h)
                } else {
                    // Subtle warm golden sky sun-glow only at top corner
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFDE68A).copy(alpha = 0.11f),
                                Color(0xFFF59E0B).copy(alpha = 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.08f),
                            radius = w * 0.42f
                        ),
                        radius = w * 0.42f,
                        center = Offset(w * 0.5f, h * 0.08f)
                    )
                }
            }

            EffectiveWeatherCondition.CLEAR_NIGHT -> {
                if (edgeOnly) {
                    drawEdgeAuraGlow(Color(0xFF38BDF8), alpha = 0.15f, w = w, h = h)
                } else {
                    for (i in 0..11) {
                        val seed = rainSeeds[i]
                        val pulse = 0.25f + 0.55f * ((sin((flowPhase + seed.phaseOffset) * PI * 2.0) + 1.0) * 0.5).toFloat()
                        drawCircle(
                            color = Color(0xFFBAE6FD).copy(alpha = pulse * 0.55f),
                            radius = 1.6.dp.toPx(),
                            center = Offset(seed.xFrac * w, (0.06f + seed.yFrac * 0.28f) * h)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawEdgeGlassDroplets(
    seeds: List<WeatherParticleSeed>,
    flowPhase: Float,
    w: Float,
    h: Float
) {
    seeds.forEach { seed ->
        val slide = ((flowPhase * 0.35f + seed.phaseOffset) % 1f) * 28.dp.toPx()
        val x = seed.xFrac * w
        val y = (seed.yFrac * h + slide) % h
        val r = seed.sizeDp.dp.toPx()
        drawCircle(
            color = Color(0xFFE0F2FE).copy(alpha = seed.alpha * 0.65f),
            radius = r,
            center = Offset(x, y)
        )
        drawCircle(
            color = Color.White.copy(alpha = seed.alpha),
            radius = r * 0.35f,
            center = Offset(x - r * 0.28f, y - r * 0.28f)
        )
    }
}

private fun DrawScope.drawEdgeAuraGlow(
    color: Color,
    alpha: Float,
    w: Float,
    h: Float
) {
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                color.copy(alpha = alpha),
                Color.Transparent,
                Color.Transparent,
                color.copy(alpha = alpha)
            ),
            startX = 0f,
            endX = w
        )
    )
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                color.copy(alpha = alpha * 0.85f),
                Color.Transparent,
                Color.Transparent,
                color.copy(alpha = alpha * 0.55f)
            ),
            startY = 0f,
            endY = h
        )
    )
}
