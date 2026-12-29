package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.hazard.RoadHazardEntity
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.ObsidianBlack
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request

internal data class MapTileCandidate(
    val url: String,
    val tier: Int,
    val providerLabel: String,
    val needsNightInvert: Boolean
)

internal fun clampMapLatitude(lat: Double): Double =
    if (lat.isFinite()) lat.coerceIn(-85.0511, 85.0511) else 24.7136

internal fun mapWorldSizePx(zoom: Int, tileSizePx: Double): Double =
    tileSizePx * 2.0.pow(zoom.coerceIn(3, 20))

internal fun lonToWorldPx(lon: Double, zoom: Int, tileSizePx: Double): Double {
    val cleanLon = if (lon.isFinite()) lon else 46.6753
    return ((cleanLon + 180.0) / 360.0) * mapWorldSizePx(zoom, tileSizePx)
}

internal fun latToWorldPx(lat: Double, zoom: Int, tileSizePx: Double): Double {
    val rad = clampMapLatitude(lat) * PI / 180.0
    val s = sin(rad)
    return (0.5 - ln((1.0 + s) / (1.0 - s)) / (4.0 * PI)) * mapWorldSizePx(zoom, tileSizePx)
}

internal fun worldPxToLon(worldX: Double, zoom: Int, tileSizePx: Double): Double =
    (worldX / mapWorldSizePx(zoom, tileSizePx)) * 360.0 - 180.0

internal fun worldPxToLat(worldY: Double, zoom: Int, tileSizePx: Double): Double {
    val n = PI - (2.0 * PI * worldY) / mapWorldSizePx(zoom, tileSizePx)
    return clampMapLatitude((180.0 / PI) * atan(0.5 * (exp(n) - exp(-n))))
}

internal fun buildLiveTileUrlsForStyle(
    x: Int,
    y: Int,
    z: Int,
    styleMode: LiveMapStyleMode
): List<MapTileCandidate> {
    val sub = abs(x + y) % 4
    val cartoSub = listOf("a", "b", "c", "d")[sub]
    return when (styleMode) {
        LiveMapStyleMode.NIGHT_TRAFFIC -> listOf(
            MapTileCandidate(
                url = "https://mt$sub.google.com/vt/lyrs=m,traffic&hl=ar&x=$x&y=$y&z=$z",
                tier = 0,
                providerLabel = "Google Maps Live",
                needsNightInvert = true
            ),
            MapTileCandidate(
                url = "https://mt$sub.google.com/vt/lyrs=m&hl=ar&x=$x&y=$y&z=$z",
                tier = 1,
                providerLabel = "Google Maps",
                needsNightInvert = true
            ),
            MapTileCandidate(
                url = "https://$cartoSub.basemaps.cartocdn.com/dark_all/$z/$x/$y.png",
                tier = 2,
                providerLabel = "Live Map Dark",
                needsNightInvert = false
            ),
            MapTileCandidate(
                url = "https://tile.openstreetmap.org/$z/$x/$y.png",
                tier = 3,
                providerLabel = "OpenStreetMap",
                needsNightInvert = true
            )
        )

        LiveMapStyleMode.DAY_TRAFFIC -> listOf(
            MapTileCandidate(
                url = "https://mt$sub.google.com/vt/lyrs=m,traffic&hl=ar&x=$x&y=$y&z=$z",
                tier = 0,
                providerLabel = "Google Maps Live",
                needsNightInvert = false
            ),
            MapTileCandidate(
                url = "https://mt$sub.google.com/vt/lyrs=m&hl=ar&x=$x&y=$y&z=$z",
                tier = 1,
                providerLabel = "Google Maps",
                needsNightInvert = false
            ),
            MapTileCandidate(
                url = "https://$cartoSub.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png",
                tier = 2,
                providerLabel = "Live Map HD",
                needsNightInvert = false
            ),
            MapTileCandidate(
                url = "https://tile.openstreetmap.org/$z/$x/$y.png",
                tier = 3,
                providerLabel = "OpenStreetMap",
                needsNightInvert = false
            )
        )

        LiveMapStyleMode.SATELLITE -> listOf(
            MapTileCandidate(
                url = "https://mt$sub.google.com/vt/lyrs=y&hl=ar&x=$x&y=$y&z=$z",
                tier = 0,
                providerLabel = "Google Satellite",
                needsNightInvert = false
            ),
            MapTileCandidate(
                url = "https://mt$sub.google.com/vt/lyrs=s&hl=ar&x=$x&y=$y&z=$z",
                tier = 1,
                providerLabel = "Google Satellite",
                needsNightInvert = false
            ),
            MapTileCandidate(
                url = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x",
                tier = 2,
                providerLabel = "Satellite HD",
                needsNightInvert = false
            )
        )
    }
}

private data class LoadedMapTile(
    val bitmap: ImageBitmap,
    val tier: Int,
    val providerLabel: String,
    val needsNightInvert: Boolean
)

private object LiveTileRepository {
    private const val TILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    private val memoryCache = object : LruCache<String, LoadedMapTile>(96) {}
    private val inFlightKeys = ConcurrentHashMap.newKeySet<String>()
    @Volatile
    private var preferredTier: Int = 0
    @Volatile
    private var client: OkHttpClient? = null

    private fun getClient(context: Context): OkHttpClient {
        client?.let { return it }
        return synchronized(this) {
            client ?: OkHttpClient.Builder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(6, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .apply {
                    runCatching {
                        val cacheDir = File(context.applicationContext.cacheDir, "live_map_tiles")
                        cache(Cache(cacheDir, 32L * 1024L * 1024L))
                    }
                }
                .build()
                .also { client = it }
        }
    }

    fun getCached(key: String): LoadedMapTile? = synchronized(memoryCache) { memoryCache.get(key) }

    fun resetProviderTier() {
        preferredTier = 0
    }

    suspend fun fetchTile(
        context: Context,
        key: String,
        x: Int,
        y: Int,
        z: Int,
        styleMode: LiveMapStyleMode
    ): LoadedMapTile? {
        getCached(key)?.let { return it }
        if (!inFlightKeys.add(key)) return null
        return try {
            withContext(Dispatchers.IO) {
                val httpClient = getClient(context)
                val allCandidates = buildLiveTileUrlsForStyle(x, y, z, styleMode)
                val startTier = preferredTier.coerceIn(0, (allCandidates.size - 1).coerceAtLeast(0))
                val orderedCandidates = buildList {
                    allCandidates.filter { it.tier >= startTier }.forEach(::add)
                    allCandidates.filter { it.tier < startTier }.forEach(::add)
                }

                for (candidate in orderedCandidates) {
                    val req = Request.Builder()
                        .url(candidate.url)
                        .header("User-Agent", TILE_USER_AGENT)
                        .header("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.8")
                        .build()
                    val decoded = runCatching {
                        httpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) return@use null
                            val bytes = resp.body?.bytes() ?: return@use null
                            if (bytes.size < 64) return@use null
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        }
                    }.getOrNull()

                    if (decoded != null) {
                        if (candidate.tier > preferredTier) {
                            preferredTier = candidate.tier
                        }
                        val loaded = LoadedMapTile(
                            bitmap = decoded,
                            tier = candidate.tier,
                            providerLabel = candidate.providerLabel,
                            needsNightInvert = candidate.needsNightInvert
                        )
                        synchronized(memoryCache) {
                            memoryCache.put(key, loaded)
                        }
                        return@withContext loaded
                    }
                }
                null
            }
        } finally {
            inFlightKeys.remove(key)
        }
    }
}

// Automotive Night ColorMatrix: HueRotate(180°) * Invert(92%) * Brightness(95%)
// Turns light daylight Google/OSM map tiles into deep dark slate while preserving green/red traffic & blue water.
private val AutomotiveNightTileColorFilter: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.4581f, -1.1411f, -0.1149f, 0f, 222.87f,
            -0.3399f, -0.3431f, -0.1149f, 0f, 222.87f,
            -0.3399f, -1.1411f, 0.6831f, 0f, 222.87f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

@Composable
fun NativeLiveTileMap(
    latitude: Double,
    longitude: Double,
    bearingDeg: Float,
    speedKmh: Int,
    zoomLevel: Int,
    styleMode: LiveMapStyleMode,
    recenterToken: Int,
    isInternetConnected: Boolean = true,
    roadHazards: List<RoadHazardEntity> = emptyList(),
    onZoomChangedByUser: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val accent = LocalCockpitAccent.current
    val latestOnZoomChanged by rememberUpdatedState(onZoomChangedByUser)

    val safeLat = clampMapLatitude(latitude)
    val safeLon = if (longitude.isFinite()) longitude else 46.6753
    val safeZoom = zoomLevel.coerceIn(4, 20)
    val tileSizePx = remember(density) { with(density) { 256.dp.toPx() }.coerceAtLeast(256f) }

    var centerLat by remember { mutableDoubleStateOf(safeLat) }
    var centerLon by remember { mutableDoubleStateOf(safeLon) }
    var autoFollow by remember { mutableStateOf(true) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var tileRevision by remember { mutableIntStateOf(0) }
    var retryCounter by remember { mutableIntStateOf(0) }
    var loadedTileCount by remember { mutableIntStateOf(0) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var providerLabel by remember { mutableStateOf("Google Maps Live") }
    var pinchZoomAccumulator by remember { mutableFloatStateOf(1f) }

    val latestZoom by rememberUpdatedState(safeZoom)
    val latestCenterLat by rememberUpdatedState(centerLat)
    val latestCenterLon by rememberUpdatedState(centerLon)

    // Follow GPS position automatically unless the user panned away manually
    LaunchedEffect(safeLat, safeLon, autoFollow) {
        if (autoFollow) {
            centerLat = safeLat
            centerLon = safeLon
        }
    }

    // Recenter + retry tiles when recenter button tapped
    LaunchedEffect(recenterToken) {
        if (recenterToken > 0) {
            autoFollow = true
            centerLat = safeLat
            centerLon = safeLon
            LiveTileRepository.resetProviderTier()
            failedAttempts = 0
            retryCounter++
        }
    }

    // Auto-retry when internet comes back
    LaunchedEffect(isInternetConnected) {
        if (isInternetConnected && loadedTileCount == 0) {
            LiveTileRepository.resetProviderTier()
            failedAttempts = 0
            retryCounter++
        }
    }

    // Reset provider tier when switching styles so Satellite/Day/Night try optimal sources
    LaunchedEffect(styleMode) {
        LiveTileRepository.resetProviderTier()
        failedAttempts = 0
        tileRevision++
    }

    // Compute visible tile coordinates for current viewport
    val visibleTileKeys = remember(
        canvasSize,
        centerLat,
        centerLon,
        safeZoom,
        styleMode,
        tileSizePx,
        retryCounter
    ) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) {
            emptyList()
        } else {
            val z = safeZoom
            val maxTiles = 1 shl z
            val tSize = tileSizePx.toDouble()
            val cx = lonToWorldPx(centerLon, z, tSize)
            val cy = latToWorldPx(centerLat, z, tSize)
            val topLeftX = cx - canvasSize.width / 2.0
            val topLeftY = cy - canvasSize.height / 2.0

            val minTx = floor(topLeftX / tSize).toInt() - 1
            val maxTx = floor((topLeftX + canvasSize.width) / tSize).toInt() + 1
            val minTy = (floor(topLeftY / tSize).toInt() - 1).coerceAtLeast(0)
            val maxTy = (floor((topLeftY + canvasSize.height) / tSize).toInt() + 1).coerceAtMost(maxTiles - 1)

            buildList {
                for (tx in minTx..maxTx) {
                    val wrappedX = ((tx % maxTiles) + maxTiles) % maxTiles
                    for (ty in minTy..maxTy) {
                        val key = "${styleMode.id}_${z}_${wrappedX}_$ty"
                        add(Triple(key, wrappedX, ty))
                    }
                }
            }
        }
    }

    // Fetch missing tiles in parallel off the main thread
    LaunchedEffect(visibleTileKeys, safeZoom, styleMode, retryCounter) {
        if (visibleTileKeys.isEmpty()) return@LaunchedEffect
        var anyLoadedNow = false
        for ((key, wrappedX, ty) in visibleTileKeys) {
            val cached = LiveTileRepository.getCached(key)
            if (cached != null) {
                anyLoadedNow = true
                providerLabel = cached.providerLabel
            } else {
                launch {
                    val loaded = LiveTileRepository.fetchTile(
                        context = context,
                        key = key,
                        x = wrappedX,
                        y = ty,
                        z = safeZoom,
                        styleMode = styleMode
                    )
                    if (loaded != null) {
                        loadedTileCount++
                        failedAttempts = 0
                        providerLabel = loaded.providerLabel
                        tileRevision++
                    } else {
                        failedAttempts++
                    }
                }
            }
        }
        if (anyLoadedNow) {
            loadedTileCount = loadedTileCount.coerceAtLeast(1)
            tileRevision++
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "map_car_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val arrowPath = remember { Path() }

    Box(
        modifier = modifier
            .background(Color(0xFF0E1522))
            .onSizeChanged { canvasSize = it }
            .pointerInput(tileSizePx) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (pan != Offset.Zero) {
                        autoFollow = false
                        val z = latestZoom
                        val tSize = tileSizePx.toDouble()
                        val newCx = lonToWorldPx(latestCenterLon, z, tSize) - pan.x.toDouble()
                        val newCy = latToWorldPx(latestCenterLat, z, tSize) - pan.y.toDouble()
                        centerLon = worldPxToLon(newCx, z, tSize)
                        centerLat = worldPxToLat(newCy, z, tSize)
                    }
                    if (zoom != 1f && zoom.isFinite()) {
                        pinchZoomAccumulator *= zoom
                        if (pinchZoomAccumulator >= 1.32f) {
                            pinchZoomAccumulator = 1f
                            val nextZ = (latestZoom + 1).coerceAtMost(20)
                            if (nextZ != latestZoom) latestOnZoomChanged(nextZ)
                        } else if (pinchZoomAccumulator <= 0.74f) {
                            pinchZoomAccumulator = 1f
                            val nextZ = (latestZoom - 1).coerceAtLeast(4)
                            if (nextZ != latestZoom) latestOnZoomChanged(nextZ)
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        val nextZ = (latestZoom + 1).coerceAtMost(19)
                        if (nextZ != latestZoom) latestOnZoomChanged(nextZ)
                    }
                )
            }
            .testTag("native_live_tile_map")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read tileRevision so Compose redraws whenever a newly fetched tile finishes decoding
            @Suppress("UNUSED_EXPRESSION")
            tileRevision

            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // Dark automotive grid backdrop underneath tiles while loading or offline
            drawRect(color = Color(0xFF0E1522))
            val gridStep = 44.dp.toPx()
            val gridColor = Color(0xFF94A3B8).copy(alpha = 0.08f)
            var gx = 0f
            while (gx < w) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                gx += gridStep
            }
            var gy = 0f
            while (gy < h) {
                drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                gy += gridStep
            }

            val z = safeZoom
            val maxTiles = 1 shl z
            val tSize = tileSizePx.toDouble()
            val tSizeInt = tileSizePx.roundToInt()
            val cx = lonToWorldPx(centerLon, z, tSize)
            val cy = latToWorldPx(centerLat, z, tSize)
            val topLeftX = cx - w / 2.0
            val topLeftY = cy - h / 2.0

            val minTx = floor(topLeftX / tSize).toInt() - 1
            val maxTx = floor((topLeftX + w) / tSize).toInt() + 1
            val minTy = (floor(topLeftY / tSize).toInt() - 1).coerceAtLeast(0)
            val maxTy = (floor((topLeftY + h) / tSize).toInt() + 1).coerceAtMost(maxTiles - 1)

            for (tx in minTx..maxTx) {
                val wrappedX = ((tx % maxTiles) + maxTiles) % maxTiles
                val leftPx = (tx * tSize - topLeftX).roundToInt()
                for (ty in minTy..maxTy) {
                    val key = "${styleMode.id}_${z}_${wrappedX}_$ty"
                    val tile = LiveTileRepository.getCached(key) ?: continue
                    val topPx = (ty * tSize - topLeftY).roundToInt()
                    val filter = if (styleMode == LiveMapStyleMode.NIGHT_TRAFFIC && tile.needsNightInvert) {
                        AutomotiveNightTileColorFilter
                    } else {
                        null
                    }
                    drawImage(
                        image = tile.bitmap,
                        dstOffset = IntOffset(leftPx, topPx),
                        dstSize = IntSize(tSizeInt + 1, tSizeInt + 1),
                        colorFilter = filter
                    )
                }
            }

            // Road Hazard Pins (ساهر، مطبات، تفتيش)
            val pinRadius = 9.dp.toPx()
            val pinStroke = 2.dp.toPx()
            roadHazards.take(200).forEach { hazard ->
                if (!hazard.latitude.isFinite() || !hazard.longitude.isFinite()) return@forEach
                val hx = (lonToWorldPx(hazard.longitude, z, tSize) - topLeftX).toFloat()
                val hy = (latToWorldPx(hazard.latitude, z, tSize) - topLeftY).toFloat()
                if (hx < -32f || hx > w + 32f || hy < -32f || hy > h + 32f) return@forEach
                val pinColor = runCatching {
                    Color(android.graphics.Color.parseColor(hazard.type.mapColorHex))
                }.getOrDefault(Color(0xFFF59E0B))
                drawCircle(
                    color = pinColor.copy(alpha = 0.28f),
                    radius = pinRadius * 1.45f,
                    center = Offset(hx, hy)
                )
                drawCircle(
                    color = pinColor,
                    radius = pinRadius,
                    center = Offset(hx, hy)
                )
                drawCircle(
                    color = Color.White,
                    radius = pinRadius,
                    center = Offset(hx, hy),
                    style = Stroke(width = pinStroke)
                )
            }

            // Pulsing Live Vehicle GPS Arrow
            val carX = (lonToWorldPx(safeLon, z, tSize) - topLeftX).toFloat()
            val carY = (latToWorldPx(safeLat, z, tSize) - topLeftY).toFloat()
            if (carX in -40f..(w + 40f) && carY in -40f..(h + 40f)) {
                val haloRadius = 19.dp.toPx() * pulseScale
                drawCircle(
                    color = accent.primary.copy(alpha = (0.38f / pulseScale).coerceIn(0.08f, 0.36f)),
                    radius = haloRadius,
                    center = Offset(carX, carY)
                )
                drawCircle(
                    color = ObsidianBlack.copy(alpha = 0.88f),
                    radius = 15.dp.toPx(),
                    center = Offset(carX, carY)
                )
                drawCircle(
                    color = accent.primary,
                    radius = 15.dp.toPx(),
                    center = Offset(carX, carY),
                    style = Stroke(width = 2.dp.toPx())
                )
                rotate(degrees = if (bearingDeg.isFinite()) bearingDeg else 0f, pivot = Offset(carX, carY)) {
                    arrowPath.reset()
                    arrowPath.moveTo(carX, carY - 10.dp.toPx())
                    arrowPath.lineTo(carX + 7.5.dp.toPx(), carY + 8.dp.toPx())
                    arrowPath.lineTo(carX, carY + 3.5.dp.toPx())
                    arrowPath.lineTo(carX - 7.5.dp.toPx(), carY + 8.dp.toPx())
                    arrowPath.close()
                    drawPath(arrowPath, color = accent.primary)
                    drawPath(arrowPath, color = Color.White, style = Stroke(width = 1.dp.toPx()))
                }
            }
        }

        // Loading / Retry Pill (only shown when zero tiles are loaded yet)
        if (loadedTileCount == 0) {
            val allFailed = failedAttempts >= 4 || !isInternetConnected
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        LiveTileRepository.resetProviderTier()
                        failedAttempts = 0
                        retryCounter++
                    }
                    .testTag("live_map_status_pill"),
                color = ObsidianBlack.copy(alpha = 0.86f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!allFailed) {
                        CircularProgressIndicator(
                            color = accent.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = if (allFailed) {
                            "تعذر تحميل الخريطة — اضغط للتحديث"
                        } else {
                            "جاري تحميل الخريطة..."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = Color(0xFFF8FAFC)
                    )
                }
            }
        }

        // Subtle Map Provider Attribution Badge
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 6.dp),
            color = ObsidianBlack.copy(alpha = 0.66f),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = providerLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}
