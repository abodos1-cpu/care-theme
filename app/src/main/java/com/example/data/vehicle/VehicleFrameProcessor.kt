package com.example.data.vehicle

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import com.example.data.preferences.VehicleColorOption
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Free 100% offline studio image post-processor for 360° turntable car packs:
 * 1) Memory-safe pre-downscaling (<= 1024px) to prevent OOM on low-RAM Android car head-units.
 * 2) Robust 4-corner median backdrop detection + gradient-aware flood-fill background removal.
 * 3) 2-pass soft edge feathering + background fringe color decontamination (eliminates white/grey halos).
 * 4) Connected-component speckle purification (strips stray shadow fragments, dust, and corner artifacts).
 * 5) Tire contact-patch baseline locking + per-angle height normalization onto a 768x480 ARGB canvas
 *    so the vehicle spins smoothly at 60fps without vertical hopping or front/side zoom jumps.
 */
object VehicleFrameProcessor {

    const val CANVAS_WIDTH = 768
    const val CANVAS_HEIGHT = 480
    private const val MAX_PROCESSING_DIM = 1024
    private const val MAX_REFERENCE_DIM = 768
    private const val HORIZONTAL_MARGIN_PX = 34
    private const val TOP_MARGIN_PX = 28
    private const val WHEEL_BASELINE_RATIO = 0.915f

    /**
     * Produces a clean, opaque, downscaled studio reference bitmap (<= 768px) for Gemini multimodal
     * angle consistency so transparent pixels are never encoded as harsh black JPEG artifacts.
     */
    fun createOpaqueReferenceBitmap(
        source: Bitmap,
        fillArgb: Int = Color.rgb(20, 24, 33)
    ): Bitmap {
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        val maxDim = max(srcW, srcH)
        val scale = if (maxDim > MAX_REFERENCE_DIM) {
            MAX_REFERENCE_DIM.toFloat() / maxDim.toFloat()
        } else {
            1f
        }
        val dstW = (srcW * scale).roundToInt().coerceAtLeast(64)
        val dstH = (srcH * scale).roundToInt().coerceAtLeast(64)
        val output = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(fillArgb)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, Rect(0, 0, dstW, dstH), paint)
        return output
    }

    fun normalizeStudioFrame(
        source: Bitmap,
        applyClarityPolish: Boolean = true,
        angle: VehicleAngleKey? = null,
        recolorFrom: VehicleColorOption? = null,
        recolorTo: VehicleColorOption? = null
    ): Bitmap {
        val working = prepareBoundedMutableCopy(source)

        if (!hasTransparentPerimeter(working)) {
            removeUniformStudioBackground(working)
        } else {
            // Even when transparent, strip any detached floating speckles cleanly
            val w = working.width
            val h = working.height
            val pixels = IntArray(w * h)
            working.getPixels(pixels, 0, w, 0, 0, w, h)
            removeFloatingArtifactSpeckles(pixels, w, h)
            working.setPixels(pixels, 0, w, 0, 0, w, h)
        }

        if (recolorFrom != null && recolorTo != null && recolorFrom != recolorTo) {
            applyStudioBodyPaintRecolorInPlace(
                bitmap = working,
                sourceColor = recolorFrom,
                targetColor = recolorTo
            )
        }

        val bounds = findOpaqueSubjectBounds(working)
        val output = Bitmap.createBitmap(CANVAS_WIDTH, CANVAS_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            isDither = true
            if (applyClarityPolish) {
                colorFilter = ColorMatrixColorFilter(buildSubtlePolishMatrix())
            }
        }

        if (bounds == null || bounds.width() < 8 || bounds.height() < 8) {
            val fitRect = computeAlignedDestRect(working.width, working.height, angle)
            canvas.drawBitmap(working, null, fitRect, paint)
        } else {
            val destRect = computeAlignedDestRect(bounds.width(), bounds.height(), angle)
            canvas.drawBitmap(working, bounds, destRect, paint)
        }

        if (working !== source) {
            working.recycle()
        }
        return output
    }

    private fun prepareBoundedMutableCopy(source: Bitmap): Bitmap {
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)
        val maxDim = max(srcW, srcH)
        if (maxDim <= MAX_PROCESSING_DIM) {
            return source.copy(Bitmap.Config.ARGB_8888, true)
        }
        val scale = MAX_PROCESSING_DIM.toFloat() / maxDim.toFloat()
        val targetW = (srcW * scale).roundToInt().coerceAtLeast(1)
        val targetH = (srcH * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        return if (scaled.config == Bitmap.Config.ARGB_8888 && scaled.isMutable) {
            scaled
        } else {
            scaled.copy(Bitmap.Config.ARGB_8888, true).also {
                if (scaled !== source) scaled.recycle()
            }
        }
    }

    internal fun computeAlignedDestRect(
        subjectWidth: Int,
        subjectHeight: Int,
        angle: VehicleAngleKey? = null
    ): Rect {
        val safeW = subjectWidth.coerceAtLeast(1)
        val safeH = subjectHeight.coerceAtLeast(1)
        val maxDrawW = (CANVAS_WIDTH - HORIZONTAL_MARGIN_PX * 2).toFloat()
        val baselineY = (CANVAS_HEIGHT * WHEEL_BASELINE_RATIO).roundToInt()
        val fullMaxH = (baselineY - TOP_MARGIN_PX).toFloat()
        // Lock relative car height across turntable angles so front/rear don't visually jump taller than side profile
        val heightFactor = when (angle) {
            VehicleAngleKey.FRONT, VehicleAngleKey.REAR -> 0.78f
            VehicleAngleKey.FRONT_SIDE, VehicleAngleKey.REAR_SIDE -> 0.85f
            VehicleAngleKey.SIDE -> 0.88f
            null -> 1.0f
        }
        val maxDrawH = fullMaxH * heightFactor
        val scale = min(maxDrawW / safeW.toFloat(), maxDrawH / safeH.toFloat())
        val drawW = (safeW * scale).roundToInt().coerceAtLeast(1)
        val drawH = (safeH * scale).roundToInt().coerceAtLeast(1)
        val left = ((CANVAS_WIDTH - drawW) / 2f).roundToInt()
        val bottom = baselineY
        val top = (bottom - drawH).coerceAtLeast(0)
        return Rect(left, top, left + drawW, bottom)
    }

    private fun hasTransparentPerimeter(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 4 || h <= 4) return false
        var transparentCount = 0
        var sampleCount = 0
        val stepX = max(1, w / 24)
        val stepY = max(1, h / 24)

        var x = 0
        while (x < w) {
            if (Color.alpha(bitmap.getPixel(x, 0)) < 200) transparentCount++
            if (Color.alpha(bitmap.getPixel(x, h - 1)) < 200) transparentCount++
            sampleCount += 2
            x += stepX
        }
        var y = 0
        while (y < h) {
            if (Color.alpha(bitmap.getPixel(0, y)) < 200) transparentCount++
            if (Color.alpha(bitmap.getPixel(w - 1, y)) < 200) transparentCount++
            sampleCount += 2
            y += stepY
        }
        return sampleCount > 0 && (transparentCount.toFloat() / sampleCount.toFloat()) >= 0.45f
    }

    /**
     * Gradient-aware border flood-fill removal for studio backdrops (pure white, light grey,
     * dark charcoal, or subtle studio radial vignettes).
     * Never removes interior car highlights or body panels because traversal only starts from
     * the outer frame border and stops at sharp car silhouette edges.
     */
    private fun removeUniformStudioBackground(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val total = w * h
        if (total <= 0) return

        val pixels = IntArray(total)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        // Sample 4 inset corners (robust against edge compression artifacts and center shadows)
        val insetX = min(6, w / 16)
        val insetY = min(6, h / 16)
        val cornerIndices = intArrayOf(
            insetY * w + insetX,
            insetY * w + (w - 1 - insetX),
            (h - 1 - insetY) * w + insetX,
            (h - 1 - insetY) * w + (w - 1 - insetX)
        )
        val rVals = IntArray(cornerIndices.size) { Color.red(pixels[cornerIndices[it]]) }.sortedArray()
        val gVals = IntArray(cornerIndices.size) { Color.green(pixels[cornerIndices[it]]) }.sortedArray()
        val bVals = IntArray(cornerIndices.size) { Color.blue(pixels[cornerIndices[it]]) }.sortedArray()
        // Median of 4 corners resists a single shaded corner
        val bgR = (rVals[1] + rVals[2]) / 2
        val bgG = (gVals[1] + gVals[2]) / 2
        val bgB = (bVals[1] + bVals[2]) / 2
        val bgSat = max(bgR, max(bgG, bgB)) - min(bgR, min(bgG, bgB))
        val bgLum = (299 * bgR + 587 * bgG + 114 * bgB) / 1000
        val isChromaGreenBackdrop = bgG >= 150 && (bgG - max(bgR, bgB)) >= 65
        val isDarkBackdrop = !isChromaGreenBackdrop && bgLum < 60

        // Require at least 3 of 4 corners to be reasonably consistent studio tones
        val cornerDrifts = cornerIndices.map { idx ->
            val c = pixels[idx]
            abs(Color.red(c) - bgR) + abs(Color.green(c) - bgG) + abs(Color.blue(c) - bgB)
        }.sorted()
        if (cornerDrifts[2] > 165) {
            return
        }

        // Strict dark thresholds protect black rubber tires & dark alloy rims;
        // chroma-key green safely tolerates broader anti-aliased edge ranges.
        val hardThreshold = when {
            isChromaGreenBackdrop -> 108
            isDarkBackdrop -> 24
            else -> 54
        }
        val extendedGradientThreshold = when {
            isChromaGreenBackdrop -> 168
            isDarkBackdrop -> 40
            else -> 96
        }
        val localStepThreshold = when {
            isChromaGreenBackdrop -> 30
            isDarkBackdrop -> 9
            else -> 18
        }
        val softThreshold = when {
            isChromaGreenBackdrop -> 185
            isDarkBackdrop -> 52
            else -> 110
        }

        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun colorDistToBg(pixel: Int): Int {
            val dr = abs(((pixel shr 16) and 0xFF) - bgR)
            val dg = abs(((pixel shr 8) and 0xFF) - bgG)
            val db = abs((pixel and 0xFF) - bgB)
            return dr + dg + db
        }

        fun colorDistBetween(p1: Int, p2: Int): Int {
            val dr = abs(((p1 shr 16) and 0xFF) - ((p2 shr 16) and 0xFF))
            val dg = abs(((p1 shr 8) and 0xFF) - ((p2 shr 8) and 0xFF))
            val db = abs((p1 and 0xFF) - (p2 and 0xFF))
            return dr + dg + db
        }

        fun pixelSaturation(pixel: Int): Int {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            return max(r, max(g, b)) - min(r, min(g, b))
        }

        fun isChromaGreenPixel(pixel: Int): Boolean {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            return g >= 115 && (g - max(r, b)) >= 42
        }

        fun enqueueBorderSeed(idx: Int) {
            val c = pixels[idx]
            val matches = if (isChromaGreenBackdrop) {
                isChromaGreenPixel(c) || colorDistToBg(c) <= hardThreshold + 24
            } else {
                colorDistToBg(c) <= hardThreshold + 12
            }
            if (!visited[idx] && matches) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        fun enqueueNeighbor(idx: Int, parentColor: Int) {
            if (visited[idx]) return
            val c = pixels[idx]
            val bgDist = colorDistToBg(c)
            val isBg = if (isChromaGreenBackdrop) {
                isChromaGreenPixel(c) ||
                    (bgDist <= extendedGradientThreshold && colorDistBetween(c, parentColor) <= localStepThreshold)
            } else if (bgDist <= hardThreshold) {
                true
            } else if (bgDist <= extendedGradientThreshold) {
                colorDistBetween(c, parentColor) <= localStepThreshold &&
                    pixelSaturation(c) <= bgSat + 24
            } else {
                false
            }
            if (isBg) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            enqueueBorderSeed(x)
            enqueueBorderSeed((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueueBorderSeed(y * w)
            enqueueBorderSeed(y * w + (w - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            val parentColor = pixels[idx]
            val x = idx % w
            val y = idx / w
            if (x > 0) enqueueNeighbor(idx - 1, parentColor)
            if (x + 1 < w) enqueueNeighbor(idx + 1, parentColor)
            if (y > 0) enqueueNeighbor(idx - w, parentColor)
            if (y + 1 < h) enqueueNeighbor(idx + w, parentColor)
        }

        // Clear all background pixels to full alpha = 0
        for (i in 0 until total) {
            if (visited[i]) {
                pixels[i] = pixels[i] and 0x00FFFFFF
            }
        }

        // 2-pass soft edge feathering + fringe color decontamination around the vehicle boundary
        val edgeDistance = ByteArray(total)
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                if (visited[idx]) continue
                if (visited[idx - 1] || visited[idx + 1] || visited[idx - w] || visited[idx + w]) {
                    edgeDistance[idx] = 1
                }
            }
        }
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                if (visited[idx] || edgeDistance[idx].toInt() != 0) continue
                if (edgeDistance[idx - 1].toInt() == 1 ||
                    edgeDistance[idx + 1].toInt() == 1 ||
                    edgeDistance[idx - w].toInt() == 1 ||
                    edgeDistance[idx + w].toInt() == 1
                ) {
                    edgeDistance[idx] = 2
                }
            }
        }

        for (i in 0 until total) {
            val ring = edgeDistance[i].toInt()
            if (ring == 0) continue
            val c = pixels[i]
            val dist = colorDistToBg(c)
            val threshold = if (ring == 1) softThreshold else hardThreshold + 24
            if (dist <= threshold) {
                val lower = if (ring == 1) hardThreshold * 0.65f else hardThreshold * 0.8f
                val frac = ((dist - lower) / (threshold - lower).coerceAtLeast(1f)).coerceIn(0f, 1f)
                val oldAlpha = (c ushr 24) and 0xFF
                val newAlpha = (oldAlpha * frac * frac).roundToInt().coerceIn(0, 255)
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val decontamR: Int
                val decontamG: Int
                val decontamB: Int
                if (isChromaGreenBackdrop) {
                    // Clean green-spill suppression on boundary anti-aliased pixels
                    val maxRb = max(r, b)
                    decontamR = r
                    decontamG = if (g > maxRb) maxRb else g
                    decontamB = b
                } else {
                    decontamR = if (frac > 0.2f) ((r - bgR * (1f - frac)) / frac).roundToInt().coerceIn(0, 255) else r
                    decontamG = if (frac > 0.2f) ((g - bgG * (1f - frac)) / frac).roundToInt().coerceIn(0, 255) else g
                    decontamB = if (frac > 0.2f) ((b - bgB * (1f - frac)) / frac).roundToInt().coerceIn(0, 255) else b
                }
                pixels[i] = (newAlpha shl 24) or (decontamR shl 16) or (decontamG shl 8) or decontamB
            }
        }

        // Connected-component purification: keep only the main vehicle body & large attached parts
        removeFloatingArtifactSpeckles(pixels, w, h)

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    /**
     * Removes small detached opaque islands (e.g. stray studio floor dots, edge artifacts, corner marks)
     * by keeping only the largest connected foreground component(s) while clearing isolated speckles.
     */
    private fun removeFloatingArtifactSpeckles(pixels: IntArray, w: Int, h: Int) {
        val total = w * h
        if (total <= 0) return
        val minKeepPixels = max(48, (total * 0.0035f).roundToInt())
        val compId = IntArray(total)
        val queue = IntArray(total)
        val compSizes = ArrayList<Int>(32)
        compSizes.add(0) // 1-based indexing
        var currentComp = 0
        var largestCompSize = 0

        for (start in 0 until total) {
            if (compId[start] != 0) continue
            val alpha = (pixels[start] ushr 24) and 0xFF
            if (alpha <= 24) continue

            currentComp++
            var head = 0
            var tail = 0
            compId[start] = currentComp
            queue[tail++] = start

            while (head < tail) {
                val idx = queue[head++]
                val x = idx % w
                val y = idx / w
                if (x > 0) {
                    val n = idx - 1
                    if (compId[n] == 0 && ((pixels[n] ushr 24) and 0xFF) > 24) {
                        compId[n] = currentComp
                        queue[tail++] = n
                    }
                }
                if (x + 1 < w) {
                    val n = idx + 1
                    if (compId[n] == 0 && ((pixels[n] ushr 24) and 0xFF) > 24) {
                        compId[n] = currentComp
                        queue[tail++] = n
                    }
                }
                if (y > 0) {
                    val n = idx - w
                    if (compId[n] == 0 && ((pixels[n] ushr 24) and 0xFF) > 24) {
                        compId[n] = currentComp
                        queue[tail++] = n
                    }
                }
                if (y + 1 < h) {
                    val n = idx + w
                    if (compId[n] == 0 && ((pixels[n] ushr 24) and 0xFF) > 24) {
                        compId[n] = currentComp
                        queue[tail++] = n
                    }
                }
            }
            compSizes.add(tail)
            if (tail > largestCompSize) largestCompSize = tail
        }

        if (largestCompSize < minKeepPixels) return
        val keepThreshold = max(minKeepPixels, (largestCompSize * 0.06f).roundToInt())
        for (i in 0 until total) {
            val cid = compId[i]
            if (cid != 0 && compSizes[cid] < keepThreshold) {
                pixels[i] = pixels[i] and 0x00FFFFFF
            }
        }
    }

    /**
     * Finds tight vehicle subject bounds while ignoring faint bottom shadow wisps (< 2.5% width)
     * so the bottom edge locks accurately onto the real tire contact patch across all 5 angles.
     */
    private fun findOpaqueSubjectBounds(bitmap: Bitmap): Rect? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        val strongRowCounts = IntArray(h)

        for (y in 0 until h) {
            val row = y * w
            var strongCount = 0
            for (x in 0 until w) {
                val alpha = (pixels[row + x] ushr 24) and 0xFF
                if (alpha > 28) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
                if (alpha > 110) {
                    strongCount++
                }
            }
            strongRowCounts[y] = strongCount
        }
        if (maxX < minX || maxY < minY) return null

        val subjectWidth = (maxX - minX + 1).coerceAtLeast(1)
        val minTireRowPixels = max(6, (subjectWidth * 0.025f).roundToInt())
        var trimmedMaxY = maxY
        while (trimmedMaxY > minY && strongRowCounts[trimmedMaxY] < minTireRowPixels) {
            trimmedMaxY--
        }
        // Only trim bottom if it actually trims a shadow wisp (keep at least 80% height)
        if ((trimmedMaxY - minY) >= ((maxY - minY) * 0.80f)) {
            maxY = trimmedMaxY
        }

        return Rect(minX, minY, maxX + 1, maxY + 1)
    }

    private fun buildSubtlePolishMatrix(): ColorMatrix {
        // Gentle clarity boost (1.04x contrast, 1.04x saturation) without shifting paint hue
        val contrast = 1.04f
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val satMatrix = ColorMatrix().apply { setSaturation(1.04f) }
        contrastMatrix.postConcat(satMatrix)
        return contrastMatrix
    }

    @Suppress("DEPRECATION")
    fun saveBitmapAsWebP(bitmap: Bitmap, targetFile: File, quality: Int = 90): Boolean {
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
        val wrote = runCatching {
            FileOutputStream(tempFile).use { out ->
                bitmap.compress(format, quality.coerceIn(60, 100), out)
                out.flush()
            }
            if (targetFile.exists()) targetFile.delete()
            tempFile.renameTo(targetFile) || run {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
                true
            }
        }.getOrElse {
            runCatching { tempFile.delete() }
            false
        }
        return wrote
    }

    fun saveBitmapAsJpeg(bitmap: Bitmap, targetFile: File, quality: Int = 88): Boolean {
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        val wrote = runCatching {
            FileOutputStream(tempFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(65, 95), out)
                out.flush()
            }
            if (targetFile.exists()) targetFile.delete()
            tempFile.renameTo(targetFile) || run {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
                true
            }
        }.getOrElse {
            runCatching { tempFile.delete() }
            false
        }
        return wrote
    }

    /**
     * Produces a recolored studio copy of [source] preserving transparency, dark tires/trim/glass,
     * headlights, and saturated red/amber taillights while transforming body paint into [targetColor].
     */
    fun recolorVehicleBodyPaint(
        source: Bitmap,
        sourceColor: VehicleColorOption,
        targetColor: VehicleColorOption
    ): Bitmap {
        val copy = prepareBoundedMutableCopy(source)
        if (sourceColor != targetColor) {
            applyStudioBodyPaintRecolorInPlace(copy, sourceColor, targetColor)
        }
        return copy
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun applyStudioBodyPaintRecolorInPlace(
        bitmap: Bitmap,
        sourceColor: VehicleColorOption,
        targetColor: VehicleColorOption
    ) {
        val w = bitmap.width
        val h = bitmap.height
        val total = w * h
        if (total <= 0) return

        val pixels = IntArray(total)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        for (i in 0 until total) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a < 20) continue

            val rf = ((c shr 16) and 0xFF) / 255f
            val gf = ((c shr 8) and 0xFF) / 255f
            val bf = (c and 0xFF) / 255f

            val maxC = max(rf, max(gf, bf))
            val minC = min(rf, min(gf, bf))
            val chroma = maxC - minC
            val sat = if (maxC > 0.001f) chroma / maxC else 0f
            val lum = 0.299f * rf + 0.587f * gf + 0.114f * bf

            // Compute selective body-paint mask based on known master studio paint color
            val rawMask = when (sourceColor) {
                VehicleColorOption.WHITE -> {
                    val lumW = smoothstep(0.32f, 0.52f, lum)
                    val satW = 1f - smoothstep(0.14f, 0.26f, sat)
                    val chromaW = 1f - smoothstep(0.10f, 0.19f, chroma)
                    lumW * satW * chromaW
                }
                VehicleColorOption.SILVER -> {
                    val lumW = smoothstep(0.28f, 0.46f, lum)
                    val satW = 1f - smoothstep(0.14f, 0.26f, sat)
                    val chromaW = 1f - smoothstep(0.10f, 0.19f, chroma)
                    lumW * satW * chromaW
                }
                VehicleColorOption.GREY -> {
                    val lumW = smoothstep(0.21f, 0.37f, lum)
                    val satW = 1f - smoothstep(0.14f, 0.25f, sat)
                    val chromaW = 1f - smoothstep(0.10f, 0.18f, chroma)
                    lumW * satW * chromaW
                }
                VehicleColorOption.SAND -> {
                    val hue = computeHueDegrees(rf, gf, bf, maxC, chroma)
                    val hueDist = min(abs(hue - 38f), 360f - abs(hue - 38f))
                    val hueW = 1f - smoothstep(22f, 38f, hueDist)
                    val satW = smoothstep(0.04f, 0.10f, sat) * (1f - smoothstep(0.42f, 0.56f, sat))
                    val lumW = smoothstep(0.24f, 0.42f, lum)
                    lumW * hueW * satW
                }
                VehicleColorOption.BLUE -> {
                    val hue = computeHueDegrees(rf, gf, bf, maxC, chroma)
                    val hueDist = min(abs(hue - 215f), 360f - abs(hue - 215f))
                    val hueW = 1f - smoothstep(30f, 52f, hueDist)
                    val satW = smoothstep(0.14f, 0.24f, sat)
                    val lumW = smoothstep(0.10f, 0.26f, lum)
                    lumW * hueW * satW
                }
                VehicleColorOption.RED -> {
                    val hue = computeHueDegrees(rf, gf, bf, maxC, chroma)
                    val hueDist = min(abs(hue - 356f), min(abs(hue - 0f), 360f - abs(hue - 356f)))
                    val hueW = 1f - smoothstep(20f, 36f, hueDist)
                    val satW = smoothstep(0.18f, 0.30f, sat)
                    val lumW = smoothstep(0.10f, 0.26f, lum)
                    lumW * hueW * satW
                }
                VehicleColorOption.BLACK -> {
                    val lumW = smoothstep(0.06f, 0.18f, lum) * (1f - smoothstep(0.48f, 0.72f, lum))
                    val satW = 1f - smoothstep(0.14f, 0.25f, sat)
                    lumW * satW
                }
            }

            if (rawMask <= 0.005f) continue

            // Protect blazing white LED DRLs / headlights from turning dark/colored
            val ledProtect = 1f - smoothstep(0.955f, 0.995f, lum) * 0.78f
            val mask = (rawMask * ledProtect).coerceIn(0f, 1f)
            if (mask <= 0.005f) continue

            // Normalize panel shading luminance to [0..1] based on source paint tonal range
            val normL = when (sourceColor) {
                VehicleColorOption.WHITE -> ((lum - 0.30f) / 0.67f).coerceIn(0f, 1f)
                VehicleColorOption.SILVER -> ((lum - 0.26f) / 0.68f).coerceIn(0f, 1f)
                VehicleColorOption.GREY -> ((lum - 0.20f) / 0.62f).coerceIn(0f, 1f)
                VehicleColorOption.SAND -> ((lum - 0.24f) / 0.68f).coerceIn(0f, 1f)
                VehicleColorOption.BLACK -> ((lum - 0.05f) / 0.45f).coerceIn(0f, 1f)
                VehicleColorOption.BLUE, VehicleColorOption.RED -> ((lum - 0.10f) / 0.65f).coerceIn(0f, 1f)
            }

            // Physically-inspired glossy automotive clearcoat curve for each target paint
            var outR: Float
            var outG: Float
            var outB: Float
            when (targetColor) {
                VehicleColorOption.BLACK -> {
                    val base = 0.032f + 0.23f * normL.pow(2.15f)
                    val spec = 0.34f * smoothstep(0.70f, 0.98f, normL).pow(2.3f)
                    outR = base * 0.92f + spec * 0.96f
                    outG = base * 0.96f + spec * 0.98f
                    outB = base * 1.06f + spec * 1.02f
                }
                VehicleColorOption.WHITE -> {
                    val base = 0.40f + 0.56f * normL.pow(0.80f)
                    outR = base * 0.99f
                    outG = base * 0.995f
                    outB = base * 1.01f
                }
                VehicleColorOption.GREY -> {
                    val base = 0.14f + 0.43f * normL.pow(1.42f)
                    val spec = 0.18f * smoothstep(0.75f, 0.98f, normL).pow(2.0f)
                    outR = base * 0.93f + spec
                    outG = base * 0.97f + spec
                    outB = base * 1.05f + spec
                }
                VehicleColorOption.SILVER -> {
                    val base = 0.28f + 0.58f * normL.pow(1.14f)
                    val spec = 0.13f * smoothstep(0.78f, 0.98f, normL).pow(1.8f)
                    outR = base * 0.95f + spec
                    outG = base * 0.98f + spec
                    outB = base * 1.03f + spec
                }
                VehicleColorOption.SAND -> {
                    val base = 0.24f + 0.56f * normL.pow(1.12f)
                    val spec = 0.11f * smoothstep(0.80f, 0.98f, normL).pow(2.0f)
                    outR = base * 1.09f + spec
                    outG = base * 0.98f + spec
                    outB = base * 0.79f + spec
                }
                VehicleColorOption.BLUE -> {
                    val base = 0.08f + 0.49f * normL.pow(1.36f)
                    val spec = 0.27f * smoothstep(0.75f, 0.98f, normL).pow(2.1f)
                    outR = base * 0.22f + spec * 0.88f
                    outG = base * 0.44f + spec * 0.94f
                    outB = base * 0.94f + spec
                }
                VehicleColorOption.RED -> {
                    val base = 0.08f + 0.54f * normL.pow(1.34f)
                    val spec = 0.26f * smoothstep(0.75f, 0.98f, normL).pow(2.1f)
                    outR = base * 0.94f + spec
                    outG = base * 0.16f + spec * 0.86f
                    outB = base * 0.21f + spec * 0.88f
                }
            }

            val finalR = ((rf * (1f - mask) + outR.coerceIn(0f, 1f) * mask) * 255f).roundToInt().coerceIn(0, 255)
            val finalG = ((gf * (1f - mask) + outG.coerceIn(0f, 1f) * mask) * 255f).roundToInt().coerceIn(0, 255)
            val finalB = ((bf * (1f - mask) + outB.coerceIn(0f, 1f) * mask) * 255f).roundToInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or (finalR shl 16) or (finalG shl 8) or finalB
        }

        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun computeHueDegrees(r: Float, g: Float, b: Float, maxC: Float, chroma: Float): Float {
        if (chroma <= 0.0001f) return 0f
        val h = when (maxC) {
            r -> ((g - b) / chroma) % 6f
            g -> ((b - r) / chroma) + 2f
            else -> ((r - g) / chroma) + 4f
        } * 60f
        return if (h < 0f) h + 360f else h
    }
}
