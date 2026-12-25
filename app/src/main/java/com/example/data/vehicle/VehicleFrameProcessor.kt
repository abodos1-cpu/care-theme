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
 * 1) Cleans uniform studio backgrounds via border flood-fill with soft edge feathering
 *    (only when the source bitmap is opaque).
 * 2) Auto-crops excess margins and centers the vehicle horizontally.
 * 3) Locks the bottom wheel baseline uniformly onto a 768x480 transparent ARGB canvas
 *    so the vehicle spins smoothly at 60fps without vertical hopping between angles.
 * 4) Optionally applies subtle non-destructive contrast/clarity balance.
 */
object VehicleFrameProcessor {

    const val CANVAS_WIDTH = 768
    const val CANVAS_HEIGHT = 480
    private const val HORIZONTAL_MARGIN_PX = 34
    private const val TOP_MARGIN_PX = 32
    private const val WHEEL_BASELINE_RATIO = 0.915f

    fun normalizeStudioFrame(
        source: Bitmap,
        applyClarityPolish: Boolean = true
    ): Bitmap {
        val working = if (source.config == Bitmap.Config.ARGB_8888 && source.isMutable) {
            source.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        if (!hasTransparentPerimeter(working)) {
            removeUniformStudioBackground(working)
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
            val fitRect = computeFitDestRect(working.width, working.height)
            canvas.drawBitmap(working, null, fitRect, paint)
        } else {
            val destRect = computeAlignedDestRect(bounds.width(), bounds.height())
            canvas.drawBitmap(working, bounds, destRect, paint)
        }

        if (working !== source) {
            working.recycle()
        }
        return output
    }

    internal fun computeAlignedDestRect(subjectWidth: Int, subjectHeight: Int): Rect {
        val safeW = subjectWidth.coerceAtLeast(1)
        val safeH = subjectHeight.coerceAtLeast(1)
        val maxDrawW = (CANVAS_WIDTH - HORIZONTAL_MARGIN_PX * 2).toFloat()
        val baselineY = (CANVAS_HEIGHT * WHEEL_BASELINE_RATIO).roundToInt()
        val maxDrawH = (baselineY - TOP_MARGIN_PX).toFloat()
        val scale = min(maxDrawW / safeW.toFloat(), maxDrawH / safeH.toFloat())
        val drawW = (safeW * scale).roundToInt().coerceAtLeast(1)
        val drawH = (safeH * scale).roundToInt().coerceAtLeast(1)
        val left = ((CANVAS_WIDTH - drawW) / 2f).roundToInt()
        val bottom = baselineY
        val top = (bottom - drawH).coerceAtLeast(0)
        return Rect(left, top, left + drawW, bottom)
    }

    private fun computeFitDestRect(srcW: Int, srcH: Int): Rect =
        computeAlignedDestRect(srcW, srcH)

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
     * Border flood-fill removal for clean studio backdrops (white, light grey, black, or chroma).
     * Never removes interior car highlights or white body panels because it only traverses
     * pixels connected to the outer border.
     */
    private fun removeUniformStudioBackground(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val total = w * h
        if (total <= 0) return

        val pixels = IntArray(total)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        // Sample 4 corners to compute median/average studio background color
        val cornerIndices = intArrayOf(
            0,
            w - 1,
            (h - 1) * w,
            (h - 1) * w + (w - 1),
            w / 2,
            (h - 1) * w + (w / 2)
        )
        var sumR = 0
        var sumG = 0
        var sumB = 0
        for (idx in cornerIndices) {
            val c = pixels[idx]
            sumR += Color.red(c)
            sumG += Color.green(c)
            sumB += Color.blue(c)
        }
        val bgR = sumR / cornerIndices.size
        val bgG = sumG / cornerIndices.size
        val bgB = sumB / cornerIndices.size

        // Check if corners are actually uniform enough to be a studio background
        var cornerMaxDrift = 0
        for (idx in cornerIndices) {
            val c = pixels[idx]
            val drift = abs(Color.red(c) - bgR) + abs(Color.green(c) - bgG) + abs(Color.blue(c) - bgB)
            if (drift > cornerMaxDrift) cornerMaxDrift = drift
        }
        if (cornerMaxDrift > 150) {
            return
        }

        val hardThreshold = 58
        val softThreshold = 98
        val visited = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun colorDist(pixel: Int): Int {
            val dr = abs(Color.red(pixel) - bgR)
            val dg = abs(Color.green(pixel) - bgG)
            val db = abs(Color.blue(pixel) - bgB)
            return dr + dg + db
        }

        fun enqueueIfBg(idx: Int) {
            if (!visited[idx] && colorDist(pixels[idx]) <= hardThreshold) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            enqueueIfBg(x)
            enqueueIfBg((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueueIfBg(y * w)
            enqueueIfBg(y * w + (w - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            pixels[idx] = pixels[idx] and 0x00FFFFFF
            val x = idx % w
            val y = idx / w
            if (x > 0) enqueueIfBg(idx - 1)
            if (x + 1 < w) enqueueIfBg(idx + 1)
            if (y > 0) enqueueIfBg(idx - w)
            if (y + 1 < h) enqueueIfBg(idx + w)
        }

        // Single-pass soft edge feathering + background fringe decontamination on immediate border neighbors
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                if (visited[idx]) continue
                if (visited[idx - 1] || visited[idx + 1] || visited[idx - w] || visited[idx + w]) {
                    val dist = colorDist(pixels[idx])
                    if (dist <= softThreshold) {
                        val frac = ((dist - hardThreshold).toFloat() / (softThreshold - hardThreshold).toFloat())
                            .coerceIn(0f, 1f)
                        val oldAlpha = Color.alpha(pixels[idx])
                        val newAlpha = (oldAlpha * frac * frac).roundToInt().coerceIn(0, 255)
                        pixels[idx] = (newAlpha shl 24) or (pixels[idx] and 0x00FFFFFF)
                    }
                }
            }
        }

        // Connected-component purification: keep only the main vehicle body & large attached parts,
        // stripping tiny floating noise specks, stray shadow fragments, or detached watermarks (< 0.35% area).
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

    private fun findOpaqueSubjectBounds(bitmap: Bitmap): Rect? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val alpha = (pixels[row + x] ushr 24) and 0xFF
                if (alpha > 24) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        return if (maxX >= minX && maxY >= minY) {
            Rect(minX, minY, maxX + 1, maxY + 1)
        } else {
            null
        }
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
}
