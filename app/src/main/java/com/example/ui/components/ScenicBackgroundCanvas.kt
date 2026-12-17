package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.ui.theme.CockpitBackgroundScene
import kotlin.math.sin

@DrawableRes
fun CockpitBackgroundScene.drawableResOrNull(): Int? = when (this) {
    CockpitBackgroundScene.RIYADH_TOWERS -> R.drawable.img_riyadh_towers_1797494431577
    CockpitBackgroundScene.ALULA_ELEPHANT -> R.drawable.img_alula_elephant_1797494430582
    CockpitBackgroundScene.DUBAI_KHALIFA -> R.drawable.img_dubai_khalifa_1797494432613
    CockpitBackgroundScene.ISTANBUL_BOSPHORUS -> R.drawable.img_istanbul_bosphorus_1797494434871
    CockpitBackgroundScene.PARIS_EIFFEL -> R.drawable.img_paris_eiffel_1797494433501
    CockpitBackgroundScene.SANDS -> R.drawable.bg_theme_sands
    CockpitBackgroundScene.DESERT -> R.drawable.bg_theme_desert
    CockpitBackgroundScene.VELVET_DUNES -> R.drawable.img_theme_velvet_dunes_1796527333463
    CockpitBackgroundScene.EMERALD_VALLEY -> R.drawable.img_theme_emerald_valley_1796527333533
    CockpitBackgroundScene.OBSIDIAN_SKY -> R.drawable.img_theme_obsidian_sky_1796527334686
    CockpitBackgroundScene.CEDAR_MIST -> R.drawable.img_theme_cedar_mist_1796527335254
    CockpitBackgroundScene.SAPPHIRE_FJORD -> R.drawable.img_theme_sapphire_fjord_1796527359336
    CockpitBackgroundScene.MOONLIT_OASIS -> R.drawable.img_theme_moonlit_oasis_1796527359735
    CockpitBackgroundScene.CRIMSON_CANYON -> R.drawable.img_theme_crimson_canyon_1796527360294
    CockpitBackgroundScene.ALPINE_TWILIGHT -> R.drawable.img_theme_alpine_twilight_1796527360970
    CockpitBackgroundScene.OCEAN_HORIZON -> R.drawable.img_theme_ocean_horizon_1796527361582
    CockpitBackgroundScene.AMBER_RIDGE -> R.drawable.img_theme_amber_ridge_1796527361753
    CockpitBackgroundScene.ROYAL_NIGHT_ROAD -> R.drawable.theme_royal_night_road_1796532747470
    CockpitBackgroundScene.MISTY_HIGHLANDS -> R.drawable.theme_misty_highlands_1796532746971
    CockpitBackgroundScene.GOLDEN_HORIZON -> R.drawable.theme_golden_horizon_1796532747311
}

@Composable
fun ScenicBackgroundCanvas(
    scene: CockpitBackgroundScene,
    modifier: Modifier = Modifier,
    subtleScrimAlpha: Float = 0.34f,
    isThumbnail: Boolean = false,
    enableImageLoad: Boolean = true
) {
    val drawableRes = scene.drawableResOrNull()
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    colors = listOf(scene.skyTop, scene.skyBottom, scene.terrainDark)
                )
            )
    ) {
        if (drawableRes != null) {
            if (enableImageLoad) {
                val imageRequest = remember(drawableRes, context, isThumbnail) {
                    ImageRequest.Builder(context)
                        .data(drawableRes)
                        .precision(Precision.INEXACT)
                        .allowRgb565(true)
                        .crossfade(false)
                        .apply {
                            if (isThumbnail) {
                                size(240, 150)
                            } else {
                                size(1280, 720)
                            }
                        }
                        .build()
                }
                val edgeFillScale = if (scene == CockpitBackgroundScene.ALULA_ELEPHANT) 1.19f else 1f
                AsyncImage(
                    model = imageRequest,
                    contentDescription = scene.titleAr,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = edgeFillScale
                            scaleY = edgeFillScale
                        }
                )
            }
        } else {
            ProceduralLuxurySceneCanvas(
                scene = scene,
                isThumbnail = isThumbnail,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle atmospheric vignette to keep dashboard HUD legible and eye-comfortable
        if (subtleScrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF05080F).copy(alpha = subtleScrimAlpha * 0.72f),
                                Color.Transparent,
                                Color(0xFF05080F).copy(alpha = subtleScrimAlpha)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun ProceduralLuxurySceneCanvas(
    scene: CockpitBackgroundScene,
    isThumbnail: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Deep eye-comfortable sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(scene.skyTop, scene.skyBottom, scene.terrainDark)
            )
        )

        // Soft horizon nebula / atmosphere bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    scene.horizonGlow.copy(alpha = 0.28f),
                    scene.horizonGlow.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(w * 0.50f, h * 0.56f),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(w * 0.50f, h * 0.56f)
        )

        drawHorizonRidges(w, h, scene)
    }
}

private fun DrawScope.drawStarfield(w: Float, h: Float, count: Int, tint: Color) {
    for (i in 0 until count) {
        val xFrac = ((i * 37 + 13) % 100) / 100f
        val yFrac = ((i * 53 + 7) % 52) / 100f
        val radius = if (i % 5 == 0) 1.7f else if (i % 2 == 0) 1.15f else 0.75f
        val alpha = if (i % 4 == 0) 0.58f else 0.28f
        drawCircle(
            color = if (i % 6 == 0) tint.copy(alpha = alpha) else Color.White.copy(alpha = alpha),
            radius = radius,
            center = Offset(w * xFrac, h * yFrac)
        )
    }
}

private fun DrawScope.drawRoyalCarbonScene(
    w: Float,
    h: Float,
    scene: CockpitBackgroundScene,
    isThumbnail: Boolean
) {
    val step = if (isThumbnail) 12f else 22f
    var x = -h
    while (x < w + h) {
        drawLine(
            color = scene.horizonGlow.copy(alpha = 0.055f),
            start = Offset(x, 0f),
            end = Offset(x + h * 0.7f, h),
            strokeWidth = 1.2f
        )
        drawLine(
            color = Color.White.copy(alpha = 0.025f),
            start = Offset(x + 8f, h),
            end = Offset(x + h * 0.7f + 8f, 0f),
            strokeWidth = 1f
        )
        x += step
    }
    // Luxurious champagne light ribbon
    val ribbon = Path().apply {
        moveTo(0f, h * 0.62f)
        cubicTo(w * 0.30f, h * 0.48f, w * 0.68f, h * 0.72f, w, h * 0.54f)
    }
    drawPath(
        path = ribbon,
        color = scene.horizonGlow.copy(alpha = 0.32f),
        style = Stroke(width = if (isThumbnail) 3f else 6f, cap = StrokeCap.Round)
    )
    drawHorizonRidges(w, h, scene)
}

private fun DrawScope.drawNightHighwayScene(
    w: Float,
    h: Float,
    scene: CockpitBackgroundScene,
    isThumbnail: Boolean
) {
    drawStarfield(w, h, if (isThumbnail) 18 else 55, scene.horizonGlow)
    drawHorizonRidges(w, h, scene)

    // Converging serene highway horizon lines
    val vp = Offset(w * 0.52f, h * 0.58f)
    val leftRoad = Path().apply {
        moveTo(vp.x, vp.y)
        lineTo(w * 0.08f, h)
        lineTo(w * 0.92f, h)
        close()
    }
    drawPath(
        path = leftRoad,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0A1426), Color(0xFF05080F)),
            startY = vp.y,
            endY = h
        )
    )
    drawLine(
        color = scene.horizonGlow.copy(alpha = 0.45f),
        start = vp,
        end = Offset(w * 0.14f, h),
        strokeWidth = if (isThumbnail) 1.5f else 2.5f
    )
    drawLine(
        color = scene.horizonGlow.copy(alpha = 0.45f),
        start = vp,
        end = Offset(w * 0.88f, h),
        strokeWidth = if (isThumbnail) 1.5f else 2.5f
    )
    for (seg in 1..6) {
        val t0 = seg / 7.5f
        val t1 = (seg + 0.45f) / 7.5f
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(vp.x, vp.y + (h - vp.y) * t0 * t0),
            end = Offset(vp.x, vp.y + (h - vp.y) * t1 * t1),
            strokeWidth = if (isThumbnail) 1.2f else 2.4f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSapphireHorizonScene(
    w: Float,
    h: Float,
    scene: CockpitBackgroundScene
) {
    drawStarfield(w, h, 45, scene.horizonGlow)
    // Crescent moon reflection above calm water
    drawCircle(
        color = Color(0xFFE0F2FE).copy(alpha = 0.72f),
        radius = h * 0.065f,
        center = Offset(w * 0.72f, h * 0.24f)
    )
    drawCircle(
        color = scene.skyTop,
        radius = h * 0.058f,
        center = Offset(w * 0.742f, h * 0.222f)
    )

    // Soft ocean wave bands
    for (band in 0..4) {
        val baseY = h * (0.58f + band * 0.085f)
        val wave = Path().apply {
            moveTo(0f, h)
            lineTo(0f, baseY)
            var px = 0f
            val steps = 16
            for (s in 1..steps) {
                val nx = w * (s / steps.toFloat())
                val ny = baseY + sin(s * 0.85 + band * 1.1).toFloat() * (h * 0.016f)
                lineTo(nx, ny)
                px = nx
            }
            lineTo(px, h)
            close()
        }
        val mix = if (band % 2 == 0) scene.terrainMid else scene.terrainDark
        drawPath(path = wave, color = mix.copy(alpha = 0.86f))
    }
}

private fun DrawScope.drawVolcanicEmberScene(
    w: Float,
    h: Float,
    scene: CockpitBackgroundScene
) {
    drawStarfield(w, h, 40, scene.horizonGlow)
    drawHorizonRidges(w, h, scene)
    for (i in 0 until 18) {
        val x = w * (((i * 29 + 11) % 94) / 100f + 0.03f)
        val y = h * (0.48f + ((i * 19) % 38) / 100f)
        drawCircle(
            color = scene.horizonGlow.copy(alpha = if (i % 3 == 0) 0.55f else 0.28f),
            radius = if (i % 4 == 0) 3.2f else 1.8f,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawSakuraNightScene(
    w: Float,
    h: Float,
    scene: CockpitBackgroundScene
) {
    drawStarfield(w, h, 42, scene.horizonGlow)
    drawHorizonRidges(w, h, scene)
    // Floating lantern / blossom bokeh particles
    for (i in 0 until 16) {
        val x = w * (((i * 43 + 17) % 92) / 100f + 0.04f)
        val y = h * (0.16f + ((i * 23) % 58) / 100f)
        val r = if (i % 3 == 0) 14f else 7f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(scene.horizonGlow.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(x, y),
                radius = r
            ),
            radius = r,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawHorizonRidges(
    w: Float,
    h: Float,
    scene: CockpitBackgroundScene
) {
    val farRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.62f)
        lineTo(w * 0.18f, h * 0.53f)
        lineTo(w * 0.38f, h * 0.60f)
        lineTo(w * 0.58f, h * 0.51f)
        lineTo(w * 0.78f, h * 0.59f)
        lineTo(w, h * 0.54f)
        lineTo(w, h)
        close()
    }
    drawPath(path = farRidge, color = scene.terrainMid.copy(alpha = 0.90f))

    val nearRidge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.74f)
        lineTo(w * 0.26f, h * 0.67f)
        lineTo(w * 0.52f, h * 0.75f)
        lineTo(w * 0.80f, h * 0.68f)
        lineTo(w, h * 0.73f)
        lineTo(w, h)
        close()
    }
    drawPath(path = nearRidge, color = scene.terrainDark.copy(alpha = 0.96f))
}
