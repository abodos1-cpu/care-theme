package com.example.data.vehicle

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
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
        angle: VehicleAngleKey? = null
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

        // Require at least 3 of 4 corners to be reasonably consistent studio tones
        val cornerDrifts = cornerIndices.map { idx ->
            val c = pixels[idx]
            abs(Color.red(c) - bgR) + abs(Color.green(c) - bgG) + abs(Color.blue(c) - bgB)
        }.sorted()
        if (cornerDrifts[2] > 165) {
            return
        }

        val hardThreshold = 64
        val extendedGradientThreshold = 112
        val localStepThreshold = 20
        val softThreshold = 128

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

        fun enqueueBorderSeed(idx: Int) {
            if (!visited[idx] && colorDistToBg(pixels[idx]) <= hardThreshold + 18) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        fun enqueueNeighbor(idx: Int, parentColor: Int) {
            if (visited[idx]) return
            val c = pixels[idx]
            val bgDist = colorDistToBg(c)
            val isBg = if (bgDist <= hardThreshold) {
                true
            } else if (bgDist <= extendedGradientThreshold) {
                colorDistBetween(c, parentColor) <= localStepThreshold &&
                    pixelSaturation(c) <= bgSat + 26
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
                // Decontaminate subtle background halo by nudging RGB away from backdrop color
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val decontamR = if (frac > 0.2f) ((r - bgR * (1f - frac)) / frac).roundToInt().coerceIn(0, 255) else r
                val decontamG = if (frac > 0.2f) ((g - bgG * (1f - frac)) / frac).roundToInt().coerceIn(0, 255) else g
                val decontamB = if (frac > 0.2f) ((b - bgB * (1f - frac)) / frac).roundToInt().coerceIn(0, 255) else b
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
}
