package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.preferences.VehicleColorOption
import com.example.data.preferences.resolveVehicleModel
import com.example.data.preferences.resolveVehicleTurntableDrawables
import com.example.data.vehicle.CachedVehiclePackFiles
import com.example.data.vehicle.Vehicle360PackManager
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class CarKeyframeFrame(
    @DrawableRes val drawableRes: Int,
    val flipX: Boolean,
    val blendAlpha: Float,
    val keyframeYawDeg: Float
)

private sealed interface CarFrameSource {
    val cacheKey: String

    data class Resource(@DrawableRes val resId: Int) : CarFrameSource {
        override val cacheKey: String get() = "res:$resId"
    }

    data class LocalFile(val path: String, val lastModified: Long) : CarFrameSource {
        override val cacheKey: String get() = "file:$path@$lastModified"
    }
}

private data class CarKeyframeSpec(
    val yawDeg: Float,
    @DrawableRes val drawableRes: Int,
    val source: CarFrameSource,
    val flipX: Boolean,
    val labelAr: String,
    val baseScale: Float
)

private fun buildKeyframesFor(
    modelId: String,
    color: VehicleColorOption,
    cachedPack: CachedVehiclePackFiles? = null
): List<CarKeyframeSpec> {
    val drawables = resolveVehicleTurntableDrawables(modelId, color)
    fun srcFor(file: File?, @DrawableRes fallbackRes: Int): CarFrameSource {
        return if (file != null && file.isFile && file.length() > 100) {
            CarFrameSource.LocalFile(file.absolutePath, file.lastModified())
        } else {
            CarFrameSource.Resource(fallbackRes)
        }
    }
    val frontSrc = srcFor(cachedPack?.front, drawables.front)
    val frontSideSrc = srcFor(cachedPack?.frontSide, drawables.frontSide)
    val sideSrc = srcFor(cachedPack?.side, drawables.side)
    val rearSideSrc = srcFor(cachedPack?.rearSide, drawables.rearSide)
    val rearSrc = srcFor(cachedPack?.rear, drawables.rear)

    return listOf(
        CarKeyframeSpec(0f, drawables.front, frontSrc, false, "أمامي مباشر", 0.90f),
        CarKeyframeSpec(45f, drawables.frontSide, frontSideSrc, true, "أمامي مائل يمين", 0.95f),
        CarKeyframeSpec(90f, drawables.side, sideSrc, false, "الجانب الأيمن", 0.98f),
        CarKeyframeSpec(135f, drawables.rearSide, rearSideSrc, false, "خلفي مائل يمين", 0.96f),
        CarKeyframeSpec(180f, drawables.rear, rearSrc, false, "خلفي مباشر", 0.90f),
        CarKeyframeSpec(225f, drawables.rearSide, rearSideSrc, true, "خلفي مائل يسار", 0.96f),
        CarKeyframeSpec(270f, drawables.side, sideSrc, true, "الجانب الأيسر", 0.98f),
        CarKeyframeSpec(315f, drawables.frontSide, frontSideSrc, false, "أمامي مائل يسار", 0.95f)
    )
}

private val DEFAULT_KEYFRAMES = buildKeyframesFor("haval_h9_2022", VehicleColorOption.BLACK)

/**
 * In-memory LRU-bounded pre-warmed GPU texture cache for multi-model 360° turntable keyframes.
 * Supports both bundled drawables and permanent offline cached WebP files on Dispatchers.IO so
 * drag/fling runs at native 60fps with zero disk latency or frame drops while bounding heap usage.
 */
private object CarTurntableBitmapCache {
    private const val MAX_CACHED_PAINTERS = 20
    private val lruMap = LinkedHashMap<String, BitmapPainter>(MAX_CACHED_PAINTERS + 4, 0.75f, true)
    private val painters = ConcurrentHashMap<String, BitmapPainter>()
    private val readyCount = mutableIntStateOf(0)
    private val mutex = Mutex()

    private fun decodeResampledPainter(appCtx: Context, source: CarFrameSource): BitmapPainter? {
        return runCatching {
            val targetW = 640
            val rawBmp: Bitmap? = when (source) {
                is CarFrameSource.Resource -> {
                    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeResource(appCtx.resources, source.resId, boundsOpts)
                    var sampleSize = 1
                    val rawWidth = boundsOpts.outWidth
                    if (rawWidth > 0) {
                        while ((rawWidth / (sampleSize * 2)) >= targetW) sampleSize *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                        inScaled = false
                        inSampleSize = sampleSize
                    }
                    BitmapFactory.decodeResource(appCtx.resources, source.resId, decodeOpts)
                }

                is CarFrameSource.LocalFile -> {
                    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(source.path, boundsOpts)
                    var sampleSize = 1
                    val rawWidth = boundsOpts.outWidth
                    if (rawWidth > 0) {
                        while ((rawWidth / (sampleSize * 2)) >= targetW) sampleSize *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                        inSampleSize = sampleSize
                    }
                    BitmapFactory.decodeFile(source.path, decodeOpts)
                }
            }
            rawBmp?.let { bmp ->
                val scaled = if (bmp.width > targetW) {
                    val targetH = ((bmp.height.toFloat() / bmp.width.toFloat()) * targetW)
                        .roundToInt()
                        .coerceAtLeast(1)
                    Bitmap.createScaledBitmap(bmp, targetW, targetH, true).also {
                        if (it !== bmp) bmp.recycle()
                    }
                } else {
                    bmp
                }
                runCatching { scaled.prepareToDraw() }
                BitmapPainter(
                    image = scaled.asImageBitmap(),
                    filterQuality = FilterQuality.Medium
                )
            }
        }.getOrNull()
    }

    suspend fun ensureModelColorPrewarmed(
        context: Context,
        sources: List<CarFrameSource>,
        prioritySource: CarFrameSource
    ) {
        val uniqueSources = sources.distinctBy { it.cacheKey }
        val ordered = buildList {
            if (uniqueSources.any { it.cacheKey == prioritySource.cacheKey }) add(prioritySource)
            uniqueSources.forEach { if (it.cacheKey != prioritySource.cacheKey) add(it) }
        }
        val activeKeys = ordered.map { it.cacheKey }.toSet()
        if (ordered.all { painters.containsKey(it.cacheKey) }) return
        val appCtx = context.applicationContext
        mutex.withLock {
            if (ordered.all { painters.containsKey(it.cacheKey) }) return
            var decodedSecondary = false
            for ((index, src) in ordered.withIndex()) {
                val key = src.cacheKey
                val existing = synchronized(lruMap) { lruMap[key] }
                if (existing != null) {
                    painters[key] = existing
                    continue
                }
                val decoded = withContext(Dispatchers.IO) {
                    decodeResampledPainter(appCtx, src)
                }
                if (decoded != null) {
                    synchronized(lruMap) {
                        lruMap[key] = decoded
                        painters[key] = decoded
                        while (lruMap.size > MAX_CACHED_PAINTERS) {
                            val evictKey = lruMap.keys.firstOrNull { it !in activeKeys } ?: break
                            lruMap.remove(evictKey)
                            painters.remove(evictKey)
                        }
                    }
                    if (index == 0) {
                        readyCount.intValue += 1
                    } else {
                        decodedSecondary = true
                    }
                }
                val isFastLocalFile = src is CarFrameSource.LocalFile
                if (index == 0) {
                    // Let initial SurfaceSyncGroup settle for heavy bundled drawables; local 360° WebP packs decode rapidly
                    delay(if (isFastLocalFile) 16L else 1400L)
                } else {
                    delay(if (isFastLocalFile) 16L else 140L)
                }
            }
            if (decodedSecondary) {
                readyCount.intValue += 1
            }
        }
    }

    @Composable
    fun painterFor(source: CarFrameSource, fallbackSources: List<CarFrameSource> = emptyList()): Painter? {
        val key = source.cacheKey
        val cachedSnapshot = if (painters.containsKey(key)) -1 else readyCount.intValue
        return remember(key, cachedSnapshot, fallbackSources) {
            painters[key] ?: fallbackSources.firstNotNullOfOrNull { painters[it.cacheKey] }
        }
    }
}

fun normalizeCarYawDeg(yawDeg: Float): Float {
    val mod = yawDeg % 360f
    return if (mod < 0f) mod + 360f else mod
}

fun clampCarPitchDeg(pitchDeg: Float): Float = pitchDeg.coerceIn(-12f, 14f)

fun resolveCarTurntableFrames(
    yawDeg: Float,
    modelId: String = "haval_h9_2022",
    colorId: String = "black"
): Pair<CarKeyframeFrame, CarKeyframeFrame> {
    val keyframes = buildKeyframesFor(modelId, VehicleColorOption.fromId(colorId))
    val norm = normalizeCarYawDeg(yawDeg)
    val sectorIndex = ((norm / 45f).toInt()).coerceIn(0, 7)
    val nextIndex = (sectorIndex + 1) % 8
    val lower = keyframes[sectorIndex]
    val upper = keyframes[nextIndex]
    val t = ((norm - lower.yawDeg) / 45f).coerceIn(0f, 1f)
    return Pair(
        CarKeyframeFrame(
            drawableRes = lower.drawableRes,
            flipX = lower.flipX,
            blendAlpha = (1f - t).coerceIn(0f, 1f),
            keyframeYawDeg = lower.yawDeg
        ),
        CarKeyframeFrame(
            drawableRes = upper.drawableRes,
            flipX = upper.flipX,
            blendAlpha = t.coerceIn(0f, 1f),
            keyframeYawDeg = upper.yawDeg
        )
    )
}

fun resolveNearestCarKeyframe(
    yawDeg: Float,
    modelId: String = "haval_h9_2022",
    colorId: String = "black"
): CarKeyframeFrame {
    val keyframes = buildKeyframesFor(modelId, VehicleColorOption.fromId(colorId))
    val norm = normalizeCarYawDeg(yawDeg)
    val nearestIndex = (((norm + 22.5f) / 45f).toInt()) % keyframes.size
    val spec = keyframes[nearestIndex]
    return CarKeyframeFrame(
        drawableRes = spec.drawableRes,
        flipX = spec.flipX,
        blendAlpha = 1f,
        keyframeYawDeg = spec.yawDeg
    )
}

fun resolveCarDirectionLabelAr(yawDeg: Float): String {
    val norm = normalizeCarYawDeg(yawDeg)
    val nearest = DEFAULT_KEYFRAMES.minByOrNull { spec ->
        val diff = abs(norm - spec.yawDeg)
        minOf(diff, 360f - diff)
    }
    return nearest?.labelAr ?: "خلفي مائل يمين"
}

private fun shortestYawDelta(fromDeg: Float, toDeg: Float): Float {
    return ((toDeg - fromDeg + 540f) % 360f) - 180f
}

@Composable
fun Interactive3DHavalCarView(
    yawDeg: Float,
    pitchDeg: Float,
    accentColor: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    vehicleModelId: String = "haval_h9_2022",
    vehicleColorId: String = "black",
    enableDragRotation: Boolean = true,
    showTurntableRing: Boolean = true,
    autoSpinActive: Boolean = false,
    onLiveAnglePreview: ((Float, Float) -> Unit)? = null,
    onOrientationChanged: (Float, Float) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val packRevision by Vehicle360PackManager.packRevisionFlow.collectAsStateWithLifecycle()
    val modelSpec = remember(vehicleModelId) { resolveVehicleModel(vehicleModelId) }
    val targetColorOption = remember(vehicleColorId) { VehicleColorOption.fromId(vehicleColorId) }
    val cachedPack = remember(modelSpec.id, targetColorOption.id, packRevision) {
        Vehicle360PackManager.resolveCachedPack(context, modelSpec.id, targetColorOption.id)
    }
    val activeKeyframes = remember(modelSpec.id, targetColorOption, cachedPack, packRevision) {
        buildKeyframesFor(modelSpec.id, targetColorOption, cachedPack)
    }

    val initialPrioritySource = remember(yawDeg, activeKeyframes) {
        val norm = normalizeCarYawDeg(yawDeg)
        val idx = (((norm + 22.5f) / 45f).toInt()) % activeKeyframes.size
        activeKeyframes[idx].source
    }
    LaunchedEffect(activeKeyframes, initialPrioritySource) {
        CarTurntableBitmapCache.ensureModelColorPrewarmed(
            context = context,
            sources = activeKeyframes.map { it.source }.distinctBy { it.cacheKey },
            prioritySource = initialPrioritySource
        )
    }

    val yawState = remember { mutableFloatStateOf(normalizeCarYawDeg(yawDeg)) }
    val pitchState = remember { mutableFloatStateOf(clampCarPitchDeg(pitchDeg)) }
    val lastSyncedExternalYaw = remember { mutableFloatStateOf(normalizeCarYawDeg(yawDeg)) }
    var isDragging by remember { mutableStateOf(false) }
    var flingJob by remember { mutableStateOf<Job?>(null) }

    // Sync external angle updates only when yawDeg actually changed externally (chips, slider, reset)
    LaunchedEffect(yawDeg, autoSpinActive) {
        val target = normalizeCarYawDeg(yawDeg)
        val externalDelta = shortestYawDelta(lastSyncedExternalYaw.floatValue, target)
        if (abs(externalDelta) > 0.25f) {
            lastSyncedExternalYaw.floatValue = target
            if (!isDragging && !autoSpinActive && flingJob?.isActive != true) {
                val start = normalizeCarYawDeg(yawState.floatValue)
                val delta = shortestYawDelta(start, target)
                if (abs(delta) > 14f) {
                    animate(
                        initialValue = 0f,
                        targetValue = delta,
                        animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing)
                    ) { value, _ ->
                        yawState.floatValue = normalizeCarYawDeg(start + value)
                    }
                } else if (abs(delta) > 0.25f) {
                    yawState.floatValue = target
                }
            }
        }
    }

    LaunchedEffect(pitchDeg) {
        if (!isDragging) {
            val target = clampCarPitchDeg(pitchDeg)
            if (abs(pitchState.floatValue - target) > 0.2f) {
                pitchState.floatValue = target
            }
        }
    }

    // VSync-locked 60fps auto-spin with zero coroutine allocations per frame
    LaunchedEffect(autoSpinActive) {
        if (autoSpinActive) {
            flingJob?.cancel()
            var lastNanos = 0L
            while (true) {
                val nextYaw = withFrameNanos { frameNanos ->
                    val computed = if (lastNanos != 0L) {
                        val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        normalizeCarYawDeg(yawState.floatValue + dtSec * 48f)
                    } else {
                        yawState.floatValue
                    }
                    lastNanos = frameNanos
                    computed
                }
                yawState.floatValue = nextYaw
                onLiveAnglePreview?.invoke(nextYaw, pitchState.floatValue)
            }
        }
    }

    // Strictly ONE nearest crisp keyframe across all 8 angles & authentic color cutouts
    val nearestIndex by remember {
        derivedStateOf {
            (((normalizeCarYawDeg(yawState.floatValue) + 22.5f) / 45f).toInt()) % activeKeyframes.size
        }
    }
    val activeSpec = activeKeyframes[nearestIndex]
    val fallbackSources = remember(activeKeyframes) { activeKeyframes.map { it.source }.distinctBy { it.cacheKey } }
    val activePainter = CarTurntableBitmapCache.painterFor(activeSpec.source, fallbackSources)

    Box(
        modifier = modifier
            .then(
                if (enableDragRotation) {
                    Modifier.pointerInput(Unit) {
                        val velocityTracker = VelocityTracker()
                        detectHorizontalDragGestures(
                            onDragStart = {
                                flingJob?.cancel()
                                isDragging = true
                                velocityTracker.resetTracking()
                            },
                            onDragCancel = {
                                isDragging = false
                                val finalYaw = normalizeCarYawDeg(yawState.floatValue)
                                lastSyncedExternalYaw.floatValue = finalYaw
                                onOrientationChanged(finalYaw, pitchState.floatValue)
                            },
                            onDragEnd = {
                                isDragging = false
                                val vx = velocityTracker.calculateVelocity().x
                                val degPerSec = (vx * 0.26f).coerceIn(-560f, 560f)
                                if (abs(degPerSec) > 30f) {
                                    flingJob = scope.launch {
                                        val startYaw = normalizeCarYawDeg(yawState.floatValue)
                                        AnimationState(
                                            initialValue = startYaw,
                                            initialVelocity = degPerSec
                                        ).animateDecay(
                                            animationSpec = exponentialDecay(frictionMultiplier = 2.6f)
                                        ) {
                                            val wrapped = normalizeCarYawDeg(value)
                                            yawState.floatValue = wrapped
                                            onLiveAnglePreview?.invoke(wrapped, pitchState.floatValue)
                                        }
                                        val finalYaw = normalizeCarYawDeg(yawState.floatValue)
                                        lastSyncedExternalYaw.floatValue = finalYaw
                                        onOrientationChanged(finalYaw, pitchState.floatValue)
                                    }
                                } else {
                                    val finalYaw = normalizeCarYawDeg(yawState.floatValue)
                                    lastSyncedExternalYaw.floatValue = finalYaw
                                    onOrientationChanged(finalYaw, pitchState.floatValue)
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(
                                    change.uptimeMillis,
                                    change.position
                                )
                                // Swiping right rotates the front-facing car naturally toward the right
                                val nextYaw = normalizeCarYawDeg(yawState.floatValue + dragAmount * 0.48f)
                                yawState.floatValue = nextYaw
                                onLiveAnglePreview?.invoke(nextYaw, pitchState.floatValue)
                            }
                        )
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Cached static studio glow + turntable shadow oval (zero per-frame gradient allocations)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val glowCenter = Offset(size.width * 0.5f, size.height * 0.68f)
                    val glowRadius = (size.maxDimension * 0.48f).coerceAtLeast(1f)
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = glowRadius
                    )
                    val ringWidth = size.width * 0.84f
                    val ringHeight = (size.height * 0.22f).coerceIn(18.dp.toPx(), 48.dp.toPx())
                    val ringTopLeft = Offset((size.width - ringWidth) / 2f, size.height - ringHeight - 4.dp.toPx())
                    val ringShadowBrush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.72f),
                            Color.Black.copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, ringTopLeft.y + ringHeight * 0.5f),
                        radius = (ringWidth * 0.54f).coerceAtLeast(1f)
                    )
                    val ringColor = accentColor.copy(alpha = 0.45f)
                    val ringStroke = Stroke(width = 1.6.dp.toPx())

                    onDrawBehind {
                        drawRect(brush = glowBrush)
                        if (showTurntableRing) {
                            drawOval(
                                brush = ringShadowBrush,
                                topLeft = ringTopLeft,
                                size = Size(ringWidth, ringHeight)
                            )
                            drawOval(
                                color = ringColor,
                                topLeft = ringTopLeft,
                                size = Size(ringWidth, ringHeight),
                                style = ringStroke
                            )
                        }
                    }
                }
        )

        // Lightweight moving orbital dot only (zero Brush allocations per frame)
        if (showTurntableRing) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ringWidth = size.width * 0.84f
                val ringHeight = (size.height * 0.22f).coerceIn(18.dp.toPx(), 48.dp.toPx())
                val topY = size.height - ringHeight - 4.dp.toPx()
                val currentYaw = normalizeCarYawDeg(yawState.floatValue)
                val rad = (currentYaw - 90f) * (PI / 180.0)
                val cx = size.width / 2f
                val cy = topY + ringHeight / 2f
                val rx = ringWidth / 2f
                val ry = ringHeight / 2f
                val marker = Offset(
                    x = cx + (cos(rad) * rx).toFloat(),
                    y = cy + (sin(rad) * ry).toFloat()
                )
                drawCircle(
                    color = accentColor,
                    radius = 4.2.dp.toPx(),
                    center = marker
                )
            }
        }

        // Single crisp opaque vehicle frame with continuous 3D RenderNode perspective rotation
        if (activePainter != null) {
            Image(
                painter = activePainter,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .graphicsLayer {
                        val norm = normalizeCarYawDeg(yawState.floatValue)
                        cameraDistance = 14f * density
                        alpha = 1f
                        val delta = shortestYawDelta(activeSpec.yawDeg, norm).coerceIn(-22.5f, 22.5f)
                        val sectorFrac = (delta / 22.5f).coerceIn(-1f, 1f)
                        val foreshorten = 1f - 0.045f * abs(sectorFrac)
                        val sign = if (activeSpec.flipX) -1f else 1f
                        scaleX = sign * activeSpec.baseScale * foreshorten
                        scaleY = activeSpec.baseScale * (1f - 0.02f * abs(sectorFrac))
                        translationX = sectorFrac * size.width * 0.024f
                        rotationY = (-sectorFrac * 13.5f).coerceIn(-13.5f, 13.5f)
                        rotationX = (pitchState.floatValue * 0.75f).coerceIn(-10f, 10f)
                    }
            )
        }
    }
}

@Composable
private fun LiveAngleSubtitle(
    yawProvider: () -> Float,
    pitchProvider: () -> Float,
    accentColor: Color
) {
    val roundedYaw by remember { derivedStateOf { yawProvider().roundToInt() } }
    val roundedPitch by remember { derivedStateOf { pitchProvider().roundToInt() } }
    val directionLabel by remember { derivedStateOf { resolveCarDirectionLabelAr(yawProvider()) } }

    Text(
        text = "الزاوية: $roundedYaw° ($directionLabel) • الميلان: $roundedPitch°",
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = ChakraPetchFontFamily,
            fontFeatureSettings = "tnum"
        ),
        color = accentColor
    )
}

@Composable
fun Car3DStudioCard(
    vehicleName: String,
    yawDeg: Float,
    pitchDeg: Float,
    isWide: Boolean,
    vehicleModelId: String = "haval_h9_2022",
    vehicleColorId: String = "black",
    onOrientationChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    // committedYaw/committedPitch drive chips & sliders; livePreviewYaw/Pitch update only the compact header subtitle at 60fps
    var committedYaw by remember(yawDeg) { mutableFloatStateOf(normalizeCarYawDeg(yawDeg)) }
    var committedPitch by remember(pitchDeg) { mutableFloatStateOf(clampCarPitchDeg(pitchDeg)) }
    val livePreviewYaw = remember(yawDeg) { mutableFloatStateOf(normalizeCarYawDeg(yawDeg)) }
    val livePreviewPitch = remember(pitchDeg) { mutableFloatStateOf(clampCarPitchDeg(pitchDeg)) }
    var autoSpinEnabled by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (autoSpinEnabled) {
                onOrientationChange(livePreviewYaw.floatValue, livePreviewPitch.floatValue)
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            color = CockpitCardElevated.copy(alpha = 0.88f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.50f)),
            modifier = modifier
                .fillMaxWidth()
                .testTag("car_3d_studio_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.primarySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RotateRight,
                                contentDescription = "معاينة ثلاثية الأبعاد 3D",
                                tint = accent.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "عرض السيارة ثلاثي الأبعاد 3D • $vehicleName",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = textColors.heading
                            )
                            LiveAngleSubtitle(
                                yawProvider = { livePreviewYaw.floatValue },
                                pitchProvider = { livePreviewPitch.floatValue },
                                accentColor = accent.primary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val nextSpin = !autoSpinEnabled
                                    autoSpinEnabled = nextSpin
                                    if (!nextSpin) {
                                        committedYaw = livePreviewYaw.floatValue
                                        committedPitch = livePreviewPitch.floatValue
                                        onOrientationChange(committedYaw, committedPitch)
                                    }
                                }
                                .testTag("car_3d_autospin_button"),
                            color = if (autoSpinEnabled) accent.primary else CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (autoSpinEnabled) accent.primary else CockpitOutline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RotateRight,
                                    contentDescription = "تدوير تلقائي",
                                    tint = if (autoSpinEnabled) ObsidianBlack else accent.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (autoSpinEnabled) "إيقاف الدوران" else "دوران 360°",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (autoSpinEnabled) ObsidianBlack else textColors.primary
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    autoSpinEnabled = false
                                    committedYaw = 135f
                                    committedPitch = 0f
                                    livePreviewYaw.floatValue = 135f
                                    livePreviewPitch.floatValue = 0f
                                    onOrientationChange(135f, 0f)
                                }
                                .testTag("car_3d_reset_button"),
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "استعادة الزاوية الافتراضية",
                                    tint = accent.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "الافتراضي",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = textColors.primary
                                )
                            }
                        }
                    }
                }

                // 3D Turntable Interactive Stage (VSync 60fps, zero disk writes or parent recompositions during swipe)
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.52f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWide) 248.dp else 210.dp)
                        .testTag("car_3d_interactive_stage")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Interactive3DHavalCarView(
                            yawDeg = committedYaw,
                            pitchDeg = committedPitch,
                            accentColor = accent.middleIconColor,
                            contentDescription = vehicleName,
                            vehicleModelId = vehicleModelId,
                            vehicleColorId = vehicleColorId,
                            enableDragRotation = true,
                            showTurntableRing = true,
                            autoSpinActive = autoSpinEnabled,
                            onLiveAnglePreview = { previewYaw, previewPitch ->
                                livePreviewYaw.floatValue = previewYaw
                                livePreviewPitch.floatValue = previewPitch
                            },
                            onOrientationChanged = { newYaw, newPitch ->
                                autoSpinEnabled = false
                                committedYaw = newYaw
                                committedPitch = newPitch
                                livePreviewYaw.floatValue = newYaw
                                livePreviewPitch.floatValue = newPitch
                                onOrientationChange(newYaw, newPitch)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )

                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = accent.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "اسحب يميناً أو يساراً بسلاسة لتدوير السيارة وحفظ الزاوية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColors.primary
                                )
                            }
                        }
                    }
                }

                // Quick 8 Directional Angle Presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0f to "واجهة أمامية",
                        45f to "أمامي يمين",
                        90f to "جنب يمين",
                        135f to "خلفي يمين",
                        180f to "خلفية مباشرة",
                        225f to "خلفي يسار",
                        270f to "جنب يسار",
                        315f to "أمامي يسار"
                    ).forEach { (presetAngle, label) ->
                        val diff = abs(normalizeCarYawDeg(committedYaw) - presetAngle)
                        val selected = minOf(diff, 360f - diff) < 12f
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    autoSpinEnabled = false
                                    committedYaw = presetAngle
                                    livePreviewYaw.floatValue = presetAngle
                                    onOrientationChange(presetAngle, committedPitch)
                                }
                                .testTag("car_3d_angle_chip_${presetAngle.toInt()}"),
                            color = if (selected) accent.primary else CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsCar,
                                    contentDescription = label,
                                    tint = if (selected) ObsidianBlack else accent.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$label (${presetAngle.toInt()}°)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) ObsidianBlack else textColors.primary
                                )
                            }
                        }
                    }
                }

                // Fine 360° Yaw + Pitch Tilt Sliders (saved cleanly onValueChangeFinished without disk hitching)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.35f)) {
                        Text(
                            text = "التدوير الأفقي 360° (${committedYaw.roundToInt()}°)",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColors.secondary
                        )
                        Slider(
                            value = committedYaw.coerceIn(0f, 359f),
                            onValueChange = {
                                autoSpinEnabled = false
                                val next = normalizeCarYawDeg(it)
                                committedYaw = next
                                livePreviewYaw.floatValue = next
                            },
                            onValueChangeFinished = {
                                onOrientationChange(committedYaw, committedPitch)
                            },
                            valueRange = 0f..359f,
                            colors = SliderDefaults.colors(
                                thumbColor = accent.primary,
                                activeTrackColor = accent.primary,
                                inactiveTrackColor = CockpitOutline
                            ),
                            modifier = Modifier.testTag("car_3d_yaw_slider")
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "زاوية الميلان (${committedPitch.roundToInt()}°)",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColors.secondary
                        )
                        Slider(
                            value = committedPitch.coerceIn(-12f, 14f),
                            onValueChange = {
                                val next = clampCarPitchDeg(it)
                                committedPitch = next
                                livePreviewPitch.floatValue = next
                            },
                            onValueChangeFinished = {
                                onOrientationChange(committedYaw, committedPitch)
                            },
                            valueRange = -12f..14f,
                            colors = SliderDefaults.colors(
                                thumbColor = accent.secondary,
                                activeTrackColor = accent.secondary,
                                inactiveTrackColor = CockpitOutline
                            ),
                            modifier = Modifier.testTag("car_3d_pitch_slider")
                        )
                    }
                }
            }
        }
    }
}
