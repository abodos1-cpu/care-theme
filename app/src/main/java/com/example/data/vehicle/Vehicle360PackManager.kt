package com.example.data.vehicle

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Immutable
import com.example.data.preferences.CustomVehicleRegistry
import com.example.data.preferences.VehicleColorOption
import com.example.data.preferences.VehicleModelSpec
import com.example.data.preferences.resolveVehicleModel
import com.example.data.preferences.resolveVehicleTurntableDrawables
import com.example.data.update.AppUpdateChecker
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

enum class VehicleAngleKey(
    val id: String,
    val fileName: String,
    val backupFileName: String,
    val labelAr: String,
    val studioCameraInstructionEn: String
) {
    FRONT(
        id = "front",
        fileName = "front.webp",
        backupFileName = "front.orig.webp",
        labelAr = "الواجهة الأمامية",
        studioCameraInstructionEn = "Direct straight-on front view (0 degrees yaw), perfectly symmetrical front grille, emblem area, bumper, and both headlights facing directly toward the camera."
    ),
    FRONT_SIDE(
        id = "front_side",
        fileName = "front_side.webp",
        backupFileName = "front_side.orig.webp",
        labelAr = "أمامي مائل",
        studioCameraInstructionEn = "Front three-quarter turntable view (45 degrees), front bumper and headlights pointing toward the bottom-left of the frame, showing the full front fascia and the full side profile receding toward the right."
    ),
    SIDE(
        id = "side",
        fileName = "side.webp",
        backupFileName = "side.orig.webp",
        labelAr = "الجانب الكامل",
        studioCameraInstructionEn = "Direct pure 90-degree flat side profile view, car nose facing toward the RIGHT edge of the frame, perfectly level showing both front and rear circular alloy wheels and full silhouette."
    ),
    REAR_SIDE(
        id = "rear_side",
        fileName = "rear_side.webp",
        backupFileName = "rear_side.orig.webp",
        labelAr = "خلفي مائل",
        studioCameraInstructionEn = "Rear three-quarter turntable view (135 degrees), rear bumper and taillights angled toward the bottom-LEFT of the frame while the car nose recedes toward the upper-RIGHT, clearly showing the right side profile and rear quarter."
    ),
    REAR(
        id = "rear",
        fileName = "rear.webp",
        backupFileName = "rear.orig.webp",
        labelAr = "الخلفية المباشرة",
        studioCameraInstructionEn = "Direct straight-on rear view (180 degrees yaw), perfectly symmetrical trunk/tailgate, both taillights, and rear bumper facing directly toward the camera."
    )
}

@Immutable
data class CachedVehiclePackFiles(
    val modelId: String,
    val colorId: String,
    val front: File,
    val frontSide: File,
    val side: File,
    val rearSide: File,
    val rear: File,
    val isAiEnhanced: Boolean,
    val hasOriginalBackup: Boolean
) {
    val allFiles: List<File>
        get() = listOf(front, frontSide, side, rearSide, rear)

    fun fileFor(angle: VehicleAngleKey): File = when (angle) {
        VehicleAngleKey.FRONT -> front
        VehicleAngleKey.FRONT_SIDE -> frontSide
        VehicleAngleKey.SIDE -> side
        VehicleAngleKey.REAR_SIDE -> rearSide
        VehicleAngleKey.REAR -> rear
    }
}

sealed interface VehiclePackUiState {
    data object Idle : VehiclePackUiState
    data class Working(
        val modelId: String,
        val colorId: String,
        val stepIndex: Int,
        val totalSteps: Int,
        val statusAr: String,
        val isAiTask: Boolean,
        val stageIndex: Int = 1,
        val completedAngles: Int = 0,
        val previewFilePath: String? = null
    ) : VehiclePackUiState {
        val progress: Float
            get() = if (totalSteps <= 0) 0f else (stepIndex.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
    }

    data class Success(
        val modelId: String,
        val colorId: String,
        val messageAr: String,
        val readyForPreviewSave: Boolean = false
    ) : VehiclePackUiState

    data class Error(
        val modelId: String,
        val colorId: String,
        val messageAr: String,
        val isAppCheckError: Boolean = false,
        val isNotInRepoYet: Boolean = false
    ) : VehiclePackUiState
}

@Immutable
data class DeviceAssignedVehicleSpec(
    val deviceId: String,
    val modelId: String,
    val colorId: String,
    val titleAr: String,
    val makeEn: String,
    val modelEn: String,
    val year: Int,
    val angleUrls: Map<VehicleAngleKey, String>
)

internal data class CatalogResolvedPack(
    val angleUrls: Map<VehicleAngleKey, String>,
    val sourceColor: VehicleColorOption,
    val isExactColorMatch: Boolean
)

/**
 * Hybrid On-Demand 360° Vehicle Pack Manager & Permanent Offline Cache.
 *
 * Storage layout:
 *   `<filesDir>/vehicle_packs/<safeModelId>/<safeColorId>/{front,front_side,side,rear_side,rear}.webp`
 *   plus optional `*.orig.webp` backups when the customer invokes AI enhancement so they can revert in 1 tap.
 *
 * Resolution layers when downloading an on-demand car:
 *   1) Permanent local offline cache (instant, 0 network).
 *   2) Cloud catalog JSON (`cars_catalog.json` hosted on the app's GitHub repository / CDN).
 *   3) On-demand AI 360° studio generation via Firebase AI Logic (`gemini-nano-banana-2.1`) + free offline
 *      `VehicleFrameProcessor` cutout & wheel-baseline alignment.
 */
object Vehicle360PackManager {

    const val DEFAULT_CLOUD_CATALOG_URL =
        "https://raw.githubusercontent.com/${AppUpdateChecker.GITHUB_OWNER}/${AppUpdateChecker.GITHUB_REPO}/main/cars_catalog.json"

    private const val PACKS_ROOT_DIR = "vehicle_packs"
    private const val AI_MARKER_FILE = ".ai_enhanced"
    internal const val PACK_FORMAT_MARKER = ".pack_v2"
    private const val ANCHOR_REF_FILE = ".anchor_ref.jpg"
    private const val MAX_IMAGE_BYTES = 12L * 1024L * 1024L
    private const val MAX_CATALOG_BYTES = 512L * 1024L

    private val SAFE_SEGMENT_REGEX = Regex("[^a-z0-9_\\-]")

    private val ALLOWED_REMOTE_HOSTS = setOf(
        "raw.githubusercontent.com",
        "github.com",
        "cdn.jsdelivr.net",
        "cdn.imagin.studio",
        "firebasestorage.googleapis.com",
        "storage.googleapis.com"
    )

    private const val MAX_SAFE_REDIRECTS = 4

    private val validatedRedirectInterceptor = okhttp3.Interceptor { chain ->
        var currentRequest = chain.request()
        if (!isAllowedImageUrl(currentRequest.url.toString())) {
            throw java.io.IOException("Blocked vehicle asset request to untrusted host")
        }
        var response = chain.proceed(currentRequest)
        var redirectCount = 0
        while (response.isRedirect) {
            if (redirectCount >= MAX_SAFE_REDIRECTS) {
                response.close()
                throw java.io.IOException("Too many redirects while downloading vehicle asset")
            }
            val location = response.header("Location")
            if (location.isNullOrBlank()) {
                return@Interceptor response
            }
            val nextUrl = currentRequest.url.resolve(location)
            if (nextUrl == null || !isAllowedImageUrl(nextUrl.toString())) {
                response.close()
                throw java.io.IOException("Blocked vehicle asset redirect to untrusted destination")
            }
            response.close()
            currentRequest = currentRequest.newBuilder()
                .url(nextUrl)
                .removeHeader("Authorization")
                .build()
            response = chain.proceed(currentRequest)
            redirectCount++
        }
        response
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor(validatedRedirectInterceptor)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private val _packRevision = MutableStateFlow(0)
    val packRevisionFlow: StateFlow<Int> = _packRevision.asStateFlow()

    private val _catalogReadyModels = MutableStateFlow<Set<String>>(emptySet())
    val catalogReadyModelsFlow: StateFlow<Set<String>> = _catalogReadyModels.asStateFlow()

    private val _deviceAssignment = MutableStateFlow<DeviceAssignedVehicleSpec?>(null)
    val deviceAssignmentFlow: StateFlow<DeviceAssignedVehicleSpec?> = _deviceAssignment.asStateFlow()

    @Volatile
    private var cachedCatalogJson: String? = null

    @Volatile
    private var cachedCatalogFetchedAtMs: Long = 0L

    private const val CATALOG_CACHE_TTL_MS = 180_000L

    private fun bumpRevision() {
        _packRevision.value = _packRevision.value + 1
    }

    internal fun sanitizePathSegment(raw: String): String {
        val cleaned = raw.trim().lowercase(Locale.US).replace(SAFE_SEGMENT_REGEX, "_")
        return cleaned.trim('_').ifBlank { "default" }.take(64)
    }

    internal fun isAllowedImageUrl(rawUrl: String): Boolean {
        val parsed = rawUrl.trim().toHttpUrlOrNull() ?: return false
        if (parsed.scheme != "https") return false
        if (parsed.encodedUsername.isNotEmpty() || parsed.encodedPassword.isNotEmpty()) return false
        val host = parsed.host.lowercase(Locale.US)
        return host in ALLOWED_REMOTE_HOSTS || host.endsWith(".githubusercontent.com")
    }

    fun packDirectory(context: Context, modelId: String, colorId: String): File {
        val root = File(context.applicationContext.filesDir, PACKS_ROOT_DIR)
        return File(File(root, sanitizePathSegment(modelId)), sanitizePathSegment(colorId))
    }

    private fun markPackFormatCurrent(dir: File) {
        runCatching { File(dir, PACK_FORMAT_MARKER).writeText("v2") }
    }

    fun resolveCachedPack(
        context: Context,
        modelId: String,
        colorId: String
    ): CachedVehiclePackFiles? {
        val dir = packDirectory(context, modelId, colorId)
        if (!dir.isDirectory) return null
        // Require v2 transparent studio cutout marker so legacy v1 caches auto-refresh cleanly
        if (!File(dir, PACK_FORMAT_MARKER).isFile) return null
        val front = File(dir, VehicleAngleKey.FRONT.fileName)
        val frontSide = File(dir, VehicleAngleKey.FRONT_SIDE.fileName)
        val side = File(dir, VehicleAngleKey.SIDE.fileName)
        val rearSide = File(dir, VehicleAngleKey.REAR_SIDE.fileName)
        val rear = File(dir, VehicleAngleKey.REAR.fileName)
        if (front.isFile && front.length() > 100 &&
            frontSide.isFile && frontSide.length() > 100 &&
            side.isFile && side.length() > 100 &&
            rearSide.isFile && rearSide.length() > 100 &&
            rear.isFile && rear.length() > 100
        ) {
            val hasBackup = VehicleAngleKey.entries.all { angle ->
                File(dir, angle.backupFileName).let { it.isFile && it.length() > 100 }
            }
            return CachedVehiclePackFiles(
                modelId = modelId,
                colorId = colorId,
                front = front,
                frontSide = frontSide,
                side = side,
                rearSide = rearSide,
                rear = rear,
                isAiEnhanced = File(dir, AI_MARKER_FILE).isFile,
                hasOriginalBackup = hasBackup
            )
        }
        return null
    }

    fun isPackAvailableOffline(
        context: Context,
        model: VehicleModelSpec,
        color: VehicleColorOption
    ): Boolean {
        if (resolveCachedPack(context, model.id, color.id) != null) return true
        return model.isBundledOffline && color.isBundledCoreColor
    }

    fun getCachedPackSizeKb(context: Context, modelId: String, colorId: String): Int {
        val dir = packDirectory(context, modelId, colorId)
        if (!dir.isDirectory) return 0
        val bytes = dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
        return ((bytes + 1023L) / 1024L).toInt()
    }

    fun deleteCachedPack(context: Context, modelId: String, colorId: String): Boolean {
        val dir = packDirectory(context, modelId, colorId)
        if (!dir.exists()) return false
        val deleted = dir.deleteRecursively()
        if (deleted) bumpRevision()
        return deleted
    }

    fun restoreOriginalPack(context: Context, modelId: String, colorId: String): Boolean {
        val dir = packDirectory(context, modelId, colorId)
        if (!dir.isDirectory) return false
        val hasFullBackup = VehicleAngleKey.entries.all { angle ->
            File(dir, angle.backupFileName).let { it.isFile && it.length() > 100 }
        }
        if (!hasFullBackup) {
            // If this was an AI override of a bundled offline model, deleting the cache restores bundled drawables
            val model = resolveVehicleModel(modelId)
            val color = VehicleColorOption.fromId(colorId)
            if (model.isBundledOffline && color.isBundledCoreColor) {
                return deleteCachedPack(context, modelId, colorId)
            }
            return false
        }
        var restoredAll = true
        for (angle in VehicleAngleKey.entries) {
            val backup = File(dir, angle.backupFileName)
            val active = File(dir, angle.fileName)
            val copied = runCatching {
                backup.copyTo(active, overwrite = true)
                backup.delete()
                true
            }.getOrDefault(false)
            if (!copied) restoredAll = false
        }
        runCatching { File(dir, AI_MARKER_FILE).delete() }
        bumpRevision()
        return restoredAll
    }

    private fun isValidDecodedImageFile(file: File): Boolean {
        if (!file.isFile || file.length() <= 256L) return false
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            opts.outWidth >= 64 && opts.outHeight >= 64
        }.getOrDefault(false)
    }

    private fun studioBackdropFillArgb(color: VehicleColorOption): Int {
        return if (color == VehicleColorOption.WHITE || color == VehicleColorOption.SILVER || color == VehicleColorOption.SAND) {
            android.graphics.Color.rgb(20, 24, 33)
        } else {
            android.graphics.Color.WHITE
        }
    }

    /**
     * Downloads the 5-angle 360° pack from the cloud catalog if hosted, or generates a studio-grade
     * 5-angle 360° pack on-demand via Firebase AI Logic (`gemini-nano-banana-2.1`) with per-angle
     * checkpoint/resume, automatic retry, opaque studio anchor consistency, and offline purification.
     */
    suspend fun downloadOrGenerateVehiclePack(
        context: Context,
        model: VehicleModelSpec,
        color: VehicleColorOption,
        forceRedownload: Boolean = false,
        deviceId: String? = null,
        isActivatedUser: Boolean = false,
        onProgress: (VehiclePackUiState.Working) -> Unit
    ): CachedVehiclePackFiles = withContext(Dispatchers.IO) {
        if (model.isDynamicVinModel) {
            CustomVehicleRegistry.registerAndPersist(context, model)
        }
        if (!forceRedownload) {
            resolveCachedPack(context, model.id, color.id)?.let { return@withContext it }
        }

        val dir = packDirectory(context, model.id, color.id).apply { mkdirs() }
        val isLegacyUnmarkedCache = !File(dir, PACK_FORMAT_MARKER).isFile &&
            VehicleAngleKey.entries.any { File(dir, it.fileName).isFile }
        val shouldPurgeExisting = forceRedownload || isLegacyUnmarkedCache
        if (shouldPurgeExisting) {
            VehicleAngleKey.entries.forEach { angle ->
                runCatching { File(dir, angle.fileName).delete() }
            }
            runCatching { File(dir, ANCHOR_REF_FILE).delete() }
            runCatching { File(dir, PACK_FORMAT_MARKER).delete() }
        }

        // Step 0: For bundled offline models (Haval H9 & Prado) in any non-bundled color (silver/sand/blue/red),
        // synthesize a studio-clean 5-angle color pack locally in <1s from the bundled Pearl White master!
        if (model.isBundledOffline && !color.isBundledCoreColor) {
            val bundledRecolored = buildRecoloredPackFromBundledWhiteMaster(
                context = context,
                dir = dir,
                model = model,
                targetColor = color,
                onProgress = onProgress
            )
            if (bundledRecolored) {
                runCatching { File(dir, AI_MARKER_FILE).delete() }
                runCatching { File(dir, ANCHOR_REF_FILE).delete() }
                markPackFormatCurrent(dir)
                bumpRevision()
                resolveCachedPack(context, model.id, color.id)?.let { return@withContext it }
            }
        }

        // Step 1: Check free GitHub 360° repository (device assignment -> exact model+color -> smart generation/color + studio recolor)
        onProgress(
            VehiclePackUiState.Working(
                modelId = model.id,
                colorId = color.id,
                stepIndex = 0,
                totalSteps = 10,
                statusAr = "جاري فحص المستودع المجاني لـ ${model.shortTitleAr} (${color.labelAr})...",
                isAiTask = false,
                stageIndex = 1
            )
        )

        val resolvedCatalog = fetchCloudCatalogResolvedPack(
            model = model,
            colorId = color.id,
            deviceId = deviceId,
            forceRefresh = forceRedownload
        )
        if (resolvedCatalog != null && resolvedCatalog.angleUrls.size == 5) {
            val needsRecolor = !resolvedCatalog.isExactColorMatch && resolvedCatalog.sourceColor != color
            // Fast offline path: if the master studio color is already cached on disk, recolor locally (0 network!)
            val localMaster = if (needsRecolor && !forceRedownload) {
                resolveCachedPack(context, model.id, resolvedCatalog.sourceColor.id)
            } else {
                null
            }
            val preparedOk = if (localMaster != null) {
                buildRecoloredPackFromLocalMaster(
                    dir = dir,
                    model = model,
                    sourcePack = localMaster,
                    sourceColor = resolvedCatalog.sourceColor,
                    targetColor = color,
                    onProgress = onProgress
                )
            } else {
                downloadRemoteAnglesToCache(
                    dir = dir,
                    model = model,
                    color = color,
                    angleUrls = resolvedCatalog.angleUrls,
                    recolorFrom = if (needsRecolor) resolvedCatalog.sourceColor else null,
                    onProgress = onProgress
                )
            }
            if (preparedOk) {
                runCatching { File(dir, AI_MARKER_FILE).delete() }
                runCatching { File(dir, ANCHOR_REF_FILE).delete() }
                markPackFormatCurrent(dir)
                bumpRevision()
                resolveCachedPack(context, model.id, color.id)?.let { return@withContext it }
            }
        }

        // Offline fallback: if any color of this model was already downloaded previously (e.g. white),
        // allow instant offline recoloring to any of the 7 colors even without internet!
        val anyLocalMaster = if (!forceRedownload) {
            findBestLocalMasterPackForRecolor(context, model.id, excludeColor = color)
        } else {
            null
        }
        if (anyLocalMaster != null) {
            val (masterColor, masterPack) = anyLocalMaster
            val localOk = buildRecoloredPackFromLocalMaster(
                dir = dir,
                model = model,
                sourcePack = masterPack,
                sourceColor = masterColor,
                targetColor = color,
                onProgress = onProgress
            )
            if (localOk) {
                runCatching { File(dir, AI_MARKER_FILE).delete() }
                runCatching { File(dir, ANCHOR_REF_FILE).delete() }
                markPackFormatCurrent(dir)
                bumpRevision()
                resolveCachedPack(context, model.id, color.id)?.let { return@withContext it }
            }
        }

        // Step 2: Seamless On-Demand Studio 360° Generation via Firebase AI Logic (gemini-nano-banana-2.1)
        // Enforce daily AI image quota BEFORE dispatching any Gemini image generation request.
        VehicleAiImageEnhancer.verifyAndConsumeImageQuota(
            context = context,
            isActivatedUser = isActivatedUser
        )

        // Generate FRONT_SIDE first as clean opaque visual anchor, then remaining 4 angles referencing
        // that opaque anchor for exact paint/wheel consistency, with per-angle checkpoint/resume so
        // completed angles are never lost if connectivity drops mid-pack.
        val generationOrder = listOf(
            VehicleAngleKey.FRONT_SIDE,
            VehicleAngleKey.FRONT,
            VehicleAngleKey.SIDE,
            VehicleAngleKey.REAR_SIDE,
            VehicleAngleKey.REAR
        )
        val totalSubSteps = generationOrder.size * 2
        val anchorRefFile = File(dir, ANCHOR_REF_FILE)
        val backdropFill = studioBackdropFillArgb(color)
        var anchorBitmap: Bitmap? = null
        var latestPreviewPath: String? = null
        var completedCount = 0

        try {
            // Load persisted opaque anchor if resuming a partially completed run
            if (!forceRedownload && isValidDecodedImageFile(anchorRefFile)) {
                anchorBitmap = runCatching { BitmapFactory.decodeFile(anchorRefFile.absolutePath) }.getOrNull()
            } else if (!forceRedownload) {
                val existingAnchorWebp = File(dir, VehicleAngleKey.FRONT_SIDE.fileName)
                if (isValidDecodedImageFile(existingAnchorWebp)) {
                    runCatching { BitmapFactory.decodeFile(existingAnchorWebp.absolutePath) }.getOrNull()?.let { decoded ->
                        anchorBitmap = VehicleFrameProcessor.createOpaqueReferenceBitmap(decoded, backdropFill)
                        decoded.recycle()
                    }
                }
            }

            for ((index, angle) in generationOrder.withIndex()) {
                val targetFile = File(dir, angle.fileName)
                if (!forceRedownload && isValidDecodedImageFile(targetFile)) {
                    completedCount++
                    latestPreviewPath = targetFile.absolutePath
                    onProgress(
                        VehiclePackUiState.Working(
                            modelId = model.id,
                            colorId = color.id,
                            stepIndex = index * 2 + 2,
                            totalSteps = totalSubSteps,
                            statusAr = "تم استعادة زاوية محفوظة (${index + 1}/5): ${angle.labelAr} ✓",
                            isAiTask = true,
                            stageIndex = 2,
                            completedAngles = completedCount,
                            previewFilePath = latestPreviewPath
                        )
                    )
                    continue
                }

                onProgress(
                    VehiclePackUiState.Working(
                        modelId = model.id,
                        colorId = color.id,
                        stepIndex = index * 2,
                        totalSteps = totalSubSteps,
                        statusAr = "توليد صورة ${model.shortTitleAr} (${index + 1}/5): ${angle.labelAr} • ${color.labelAr}",
                        isAiTask = true,
                        stageIndex = 1,
                        completedAngles = completedCount,
                        previewFilePath = latestPreviewPath
                    )
                )

                val rawGenerated = VehicleAiImageEnhancer.generateStudioAngle(
                    model = model,
                    color = color,
                    angle = angle,
                    referenceBitmap = if (index == 0) null else anchorBitmap,
                    quotaContext = context,
                    isActivatedUser = isActivatedUser,
                    chargeQuota = false,
                    onAttemptRetry = { nextAttempt, maxAttempts ->
                        onProgress(
                            VehiclePackUiState.Working(
                                modelId = model.id,
                                colorId = color.id,
                                stepIndex = index * 2,
                                totalSteps = totalSubSteps,
                                statusAr = "إعادة محاولة (${nextAttempt}/$maxAttempts) لزاوية ${angle.labelAr}...",
                                isAiTask = true,
                                stageIndex = 1,
                                completedAngles = completedCount,
                                previewFilePath = latestPreviewPath
                            )
                        )
                    }
                )

                // Preserve clean opaque studio anchor BEFORE transparent cutout so Gemini gets sharp reference frames
                if (index == 0) {
                    anchorBitmap?.recycle()
                    val opaqueRef = VehicleFrameProcessor.createOpaqueReferenceBitmap(rawGenerated, backdropFill)
                    anchorBitmap = opaqueRef
                    VehicleFrameProcessor.saveBitmapAsJpeg(opaqueRef, anchorRefFile, quality = 88)
                }

                onProgress(
                    VehiclePackUiState.Working(
                        modelId = model.id,
                        colorId = color.id,
                        stepIndex = index * 2 + 1,
                        totalSteps = totalSubSteps,
                        statusAr = "تنقية الشوائب وإزالة الخلفية ومحاذاة الكفرات (${index + 1}/5): ${angle.labelAr}...",
                        isAiTask = true,
                        stageIndex = 2,
                        completedAngles = completedCount,
                        previewFilePath = latestPreviewPath
                    )
                )

                val normalized = VehicleFrameProcessor.normalizeStudioFrame(
                    source = rawGenerated,
                    applyClarityPolish = true,
                    angle = angle
                )
                val saved = VehicleFrameProcessor.saveBitmapAsWebP(
                    bitmap = normalized,
                    targetFile = targetFile,
                    quality = 90
                )
                if (rawGenerated !== normalized) {
                    rawGenerated.recycle()
                }
                normalized.recycle()
                if (!saved || !isValidDecodedImageFile(targetFile)) {
                    throw IllegalStateException("تعذر حفظ زاوية (${angle.labelAr}) في الذاكرة المحلية.")
                }
                completedCount++
                latestPreviewPath = targetFile.absolutePath
            }

            onProgress(
                VehiclePackUiState.Working(
                    modelId = model.id,
                    colorId = color.id,
                    stepIndex = totalSubSteps,
                    totalSteps = totalSubSteps,
                    statusAr = "تجهيز المعاينة التفاعلية 360° لـ ${model.shortTitleAr}...",
                    isAiTask = true,
                    stageIndex = 3,
                    completedAngles = completedCount,
                    previewFilePath = latestPreviewPath
                )
            )
            runCatching { anchorRefFile.delete() }
            runCatching { File(dir, AI_MARKER_FILE).delete() }
            markPackFormatCurrent(dir)
            bumpRevision()
            resolveCachedPack(context, model.id, color.id)
                ?: throw IllegalStateException("اكتمل التوليد ولكن تعذر التحقق من ملفات الـ 360°.")
        } finally {
            anchorBitmap?.recycle()
        }
    }

    /**
     * Customer-triggered AI Enhancement (`تحسين الدقة والألوان بالذكاء الاصطناعي ✨`).
     * Works on any downloaded pack or bundled vehicle, backs up the original frames for 1-tap undo,
     * enhances distortion/rims/tires/paint with Gemini, and runs free wheel-baseline alignment.
     */
    suspend fun enhanceVehiclePackWithAi(
        context: Context,
        model: VehicleModelSpec,
        color: VehicleColorOption,
        isActivatedUser: Boolean = false,
        onProgress: (VehiclePackUiState.Working) -> Unit
    ): CachedVehiclePackFiles = withContext(Dispatchers.IO) {
        // Enforce daily AI image enhancement quota BEFORE reading/modifying pack or calling Gemini.
        VehicleAiImageEnhancer.verifyAndConsumeImageQuota(
            context = context,
            isActivatedUser = isActivatedUser
        )
        val dir = packDirectory(context, model.id, color.id).apply { mkdirs() }
        val existingCached = resolveCachedPack(context, model.id, color.id)
        val bundledDrawables = resolveVehicleTurntableDrawables(model.id, color)

        val order = listOf(
            VehicleAngleKey.FRONT_SIDE,
            VehicleAngleKey.FRONT,
            VehicleAngleKey.SIDE,
            VehicleAngleKey.REAR_SIDE,
            VehicleAngleKey.REAR
        )

        // Ensure original backups exist before modifying active files
        for (angle in order) {
            val backupFile = File(dir, angle.backupFileName)
            if (!backupFile.isFile || backupFile.length() <= 100) {
                val activeFile = existingCached?.fileFor(angle)
                if (activeFile != null && activeFile.isFile) {
                    runCatching { activeFile.copyTo(backupFile, overwrite = true) }
                } else {
                    val resId = when (angle) {
                        VehicleAngleKey.FRONT -> bundledDrawables.front
                        VehicleAngleKey.FRONT_SIDE -> bundledDrawables.frontSide
                        VehicleAngleKey.SIDE -> bundledDrawables.side
                        VehicleAngleKey.REAR_SIDE -> bundledDrawables.rearSide
                        VehicleAngleKey.REAR -> bundledDrawables.rear
                    }
                    BitmapFactory.decodeResource(context.resources, resId)?.let { bmp ->
                        VehicleFrameProcessor.saveBitmapAsWebP(bmp, backupFile, quality = 92)
                        bmp.recycle()
                    }
                }
            }
        }

        var enhancedAnchor: Bitmap? = null
        try {
            for ((index, angle) in order.withIndex()) {
                onProgress(
                    VehiclePackUiState.Working(
                        modelId = model.id,
                        colorId = color.id,
                        stepIndex = index,
                        totalSteps = order.size,
                        statusAr = "جاري تحسين الدقة والجنوط والألوان (${index + 1}/5): ${angle.labelAr}...",
                        isAiTask = true
                    )
                )
                val sourceFile = File(dir, angle.backupFileName).takeIf { it.isFile }
                    ?: existingCached?.fileFor(angle)
                val sourceBitmap = if (sourceFile != null && sourceFile.isFile) {
                    BitmapFactory.decodeFile(sourceFile.absolutePath)
                } else {
                    val resId = when (angle) {
                        VehicleAngleKey.FRONT -> bundledDrawables.front
                        VehicleAngleKey.FRONT_SIDE -> bundledDrawables.frontSide
                        VehicleAngleKey.SIDE -> bundledDrawables.side
                        VehicleAngleKey.REAR_SIDE -> bundledDrawables.rearSide
                        VehicleAngleKey.REAR -> bundledDrawables.rear
                    }
                    BitmapFactory.decodeResource(context.resources, resId)
                } ?: throw IllegalStateException("تعذر قراءة الصورة الأصلية لزاوية (${angle.labelAr}).")

                try {
                    val backdropFill = studioBackdropFillArgb(color)
                    val opaqueSource = VehicleFrameProcessor.createOpaqueReferenceBitmap(sourceBitmap, backdropFill)
                    val enhancedRaw = try {
                        VehicleAiImageEnhancer.enhanceVehicleFrame(
                            sourceBitmap = opaqueSource,
                            referenceAnchorBitmap = enhancedAnchor,
                            model = model,
                            color = color,
                            angle = angle,
                            quotaContext = context,
                            isActivatedUser = isActivatedUser,
                            chargeQuota = false
                        )
                    } finally {
                        opaqueSource.recycle()
                    }
                    if (index == 0) {
                        enhancedAnchor?.recycle()
                        enhancedAnchor = VehicleFrameProcessor.createOpaqueReferenceBitmap(enhancedRaw, backdropFill)
                    }
                    val aligned = VehicleFrameProcessor.normalizeStudioFrame(
                        source = enhancedRaw,
                        applyClarityPolish = true,
                        angle = angle
                    )
                    val saved = VehicleFrameProcessor.saveBitmapAsWebP(
                        bitmap = aligned,
                        targetFile = File(dir, angle.fileName),
                        quality = 92
                    )
                    if (enhancedRaw !== aligned) enhancedRaw.recycle()
                    aligned.recycle()
                    if (!saved) {
                        throw IllegalStateException("تعذر حفظ الصورة المحسّنة لزاوية (${angle.labelAr}).")
                    }
                } finally {
                    sourceBitmap.recycle()
                }
            }
            runCatching { File(dir, AI_MARKER_FILE).writeText("ai_v1") }
            markPackFormatCurrent(dir)
            bumpRevision()
            resolveCachedPack(context, model.id, color.id)
                ?: throw IllegalStateException("اكتمل التحسين ولكن تعذر تحميل الحزمة المحسّنة.")
        } finally {
            enhancedAnchor?.recycle()
        }
    }

    /**
     * Parses `cars_catalog.json` hosted free on GitHub:
     * {
     *   "version": 1,
     *   "models": {
     *     "toyota_yaris_2008": {
     *       "white": {
     *         "front": "https://raw.githubusercontent.com/...",
     *         "front_side": "https://...",
     *         "side": "https://...",
     *         "rear_side": "https://...",
     *         "rear": "https://..."
     *       }
     *     }
     *   },
     *   "device_assignments": {
     *     "HV9-XXXX-XXXX-XXXX": {
     *       "modelId": "toyota_yaris_2008",
     *       "colorId": "white",
     *       "titleAr": "تويوتا يارس 2008",
     *       "makeEn": "Toyota",
     *       "modelEn": "Yaris",
     *       "year": 2008
     *     }
     *   }
     * }
     */
    internal fun extractAngleMap(angleObj: JSONObject?): Map<VehicleAngleKey, String>? {
        if (angleObj == null) return null
        val result = mutableMapOf<VehicleAngleKey, String>()
        for (angle in VehicleAngleKey.entries) {
            val url = angleObj.optString(angle.id, "").trim()
            if (url.isNotBlank() && isAllowedImageUrl(url)) {
                result[angle] = url
            }
        }
        return result.takeIf { it.size == VehicleAngleKey.entries.size }
    }

    internal fun parseCatalogReadyModelIds(rawJson: String): Set<String> {
        return runCatching {
            val root = JSONObject(rawJson)
            val modelsObj = root.optJSONObject("models") ?: return@runCatching emptySet()
            val ready = mutableSetOf<String>()
            val keys = modelsObj.keys()
            while (keys.hasNext()) {
                val modelKey = keys.next()
                val modelObj = modelsObj.optJSONObject(modelKey) ?: continue
                val colorKeys = modelObj.keys()
                var hasAnyCompleteColor = false
                while (colorKeys.hasNext()) {
                    val colorKey = colorKeys.next()
                    if (extractAngleMap(modelObj.optJSONObject(colorKey)) != null) {
                        hasAnyCompleteColor = true
                        break
                    }
                }
                if (hasAnyCompleteColor) {
                    ready.add(modelKey)
                }
            }
            ready
        }.getOrDefault(emptySet())
    }

    internal fun parseDeviceAssignment(
        rawJson: String,
        deviceId: String
    ): DeviceAssignedVehicleSpec? {
        val cleanDeviceId = deviceId.trim().uppercase(Locale.US)
        if (cleanDeviceId.isBlank()) return null
        return runCatching {
            val root = JSONObject(rawJson)
            val assignmentsObj = root.optJSONObject("device_assignments") ?: return@runCatching null
            var matchedObj: JSONObject? = assignmentsObj.optJSONObject(cleanDeviceId)
            if (matchedObj == null) {
                val iter = assignmentsObj.keys()
                while (iter.hasNext()) {
                    val key = iter.next()
                    if (key.trim().equals(cleanDeviceId, ignoreCase = true)) {
                        matchedObj = assignmentsObj.optJSONObject(key)
                        break
                    }
                }
            }
            val entry = matchedObj ?: return@runCatching null
            val modelId = entry.optString("modelId", "").trim()
            val colorId = entry.optString("colorId", "white").trim().lowercase(Locale.US)
            if (modelId.isBlank()) return@runCatching null

            // Prefer inline angles, otherwise resolve from models[modelId][colorId]
            val angles = extractAngleMap(entry.optJSONObject("angles"))
                ?: run {
                    val modelsObj = root.optJSONObject("models")
                    val modelObj = modelsObj?.optJSONObject(modelId)
                    extractAngleMap(modelObj?.optJSONObject(colorId))
                        ?: modelObj?.let { pickBestColorFromModelObj(it, colorId) }
                }
                ?: return@runCatching null

            DeviceAssignedVehicleSpec(
                deviceId = cleanDeviceId,
                modelId = modelId,
                colorId = colorId,
                titleAr = entry.optString("titleAr", modelId).trim(),
                makeEn = entry.optString("makeEn", "").trim(),
                modelEn = entry.optString("modelEn", "").trim(),
                year = entry.optInt("year", 2025),
                angleUrls = angles
            )
        }.getOrNull()
    }

    private fun pickBestColorFromModelObjWithKey(
        modelObj: JSONObject,
        requestedColorId: String
    ): Pair<String, Map<VehicleAngleKey, String>>? {
        extractAngleMap(modelObj.optJSONObject(requestedColorId))?.let {
            return requestedColorId to it
        }
        // Prefer Pearl White first because it produces the cleanest metallic recolor to all 7 colors
        val preferredOrder = listOf("white", "silver", "sand", "grey", "black", "blue", "red")
        for (fallbackColor in preferredOrder) {
            extractAngleMap(modelObj.optJSONObject(fallbackColor))?.let {
                return fallbackColor to it
            }
        }
        val keys = modelObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            extractAngleMap(modelObj.optJSONObject(k))?.let { return k to it }
        }
        return null
    }

    private fun pickBestColorFromModelObj(
        modelObj: JSONObject,
        requestedColorId: String
    ): Map<VehicleAngleKey, String>? =
        pickBestColorFromModelObjWithKey(modelObj, requestedColorId)?.second

    private fun normalizeCatalogSlug(raw: String): String =
        raw.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')

    internal fun parseCatalogAngleUrls(
        rawJson: String,
        modelId: String,
        colorId: String,
        makeEn: String = "",
        modelEn: String = "",
        studioYear: Int? = null,
        deviceId: String? = null
    ): Map<VehicleAngleKey, String>? = parseCatalogResolvedPack(
        rawJson = rawJson,
        modelId = modelId,
        colorId = colorId,
        makeEn = makeEn,
        modelEn = modelEn,
        studioYear = studioYear,
        deviceId = deviceId
    )?.angleUrls

    internal fun parseCatalogResolvedPack(
        rawJson: String,
        modelId: String,
        colorId: String,
        makeEn: String = "",
        modelEn: String = "",
        studioYear: Int? = null,
        deviceId: String? = null
    ): CatalogResolvedPack? {
        return runCatching {
            val root = JSONObject(rawJson)
            val normalizedColor = colorId.trim().lowercase(Locale.US)

            // Tier 1: Explicit per-Device ID override when matching this model (or custom device pack)
            if (!deviceId.isNullOrBlank()) {
                val assignment = parseDeviceAssignment(rawJson, deviceId)
                if (assignment != null && (
                        assignment.modelId.equals(modelId, ignoreCase = true) ||
                            modelId.removePrefix("vin_").equals(assignment.modelId, ignoreCase = true)
                        )
                ) {
                    val assignedColor = VehicleColorOption.fromId(assignment.colorId)
                    return@runCatching CatalogResolvedPack(
                        angleUrls = assignment.angleUrls,
                        sourceColor = assignedColor,
                        isExactColorMatch = assignment.colorId.equals(normalizedColor, ignoreCase = true)
                    )
                }
            }

            val modelsObj = root.optJSONObject("models") ?: return@runCatching null

            // Build candidate keys from most specific to broader make+model slug
            val strippedId = modelId.removePrefix("vin_")
            val slugMake = normalizeCatalogSlug(makeEn)
            val slugModel = normalizeCatalogSlug(modelEn)
            val candidateKeys = buildList {
                add(modelId)
                if (strippedId != modelId) add(strippedId)
                if (slugMake.isNotBlank() && slugModel.isNotBlank()) {
                    if (studioYear != null && studioYear in 1990..2030) {
                        add("${slugMake}_${slugModel}_$studioYear")
                    }
                    add("${slugMake}_${slugModel}")
                }
            }.distinct()

            // Tier 2 & 3: Exact color match across candidate keys
            for (key in candidateKeys) {
                val modelObj = modelsObj.optJSONObject(key) ?: continue
                extractAngleMap(modelObj.optJSONObject(normalizedColor))?.let {
                    return@runCatching CatalogResolvedPack(
                        angleUrls = it,
                        sourceColor = VehicleColorOption.fromId(normalizedColor),
                        isExactColorMatch = true
                    )
                }
            }

            // Tier 4: Same model key with best studio master color (auto-recolored into requested color)
            for (key in candidateKeys) {
                val modelObj = modelsObj.optJSONObject(key) ?: continue
                pickBestColorFromModelObjWithKey(modelObj, normalizedColor)?.let { (matchedColorKey, urls) ->
                    return@runCatching CatalogResolvedPack(
                        angleUrls = urls,
                        sourceColor = VehicleColorOption.fromId(matchedColorKey),
                        isExactColorMatch = matchedColorKey.equals(normalizedColor, ignoreCase = true)
                    )
                }
            }

            // Tier 5: Same make+model prefix match in catalog (e.g. toyota_yaris_2009 -> toyota_yaris_2008)
            val basePrefix = if (slugMake.isNotBlank() && slugModel.isNotBlank()) {
                "${slugMake}_${slugModel}"
            } else {
                strippedId.replace(Regex("_\\d{4}$"), "")
            }
            if (basePrefix.length >= 4) {
                var bestKey: String? = null
                var bestYearDiff = Int.MAX_VALUE
                val keys = modelsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key == basePrefix || key.startsWith("${basePrefix}_")) {
                        val keyYear = Regex("(\\d{4})$").find(key)?.groupValues?.getOrNull(1)?.toIntOrNull()
                        val diff = if (studioYear != null && keyYear != null) {
                            kotlin.math.abs(studioYear - keyYear)
                        } else {
                            10
                        }
                        if (diff <= 6 && diff < bestYearDiff) {
                            bestYearDiff = diff
                            bestKey = key
                        }
                    }
                }
                if (bestKey != null) {
                    val matchedObj = modelsObj.optJSONObject(bestKey)
                    if (matchedObj != null) {
                        pickBestColorFromModelObjWithKey(matchedObj, normalizedColor)?.let { (matchedColorKey, urls) ->
                            return@runCatching CatalogResolvedPack(
                                angleUrls = urls,
                                sourceColor = VehicleColorOption.fromId(matchedColorKey),
                                isExactColorMatch = matchedColorKey.equals(normalizedColor, ignoreCase = true)
                            )
                        }
                    }
                }
            }
            null
        }.getOrNull()
    }

    private fun fetchRawCatalogJson(forceRefresh: Boolean = false): String? {
        val now = System.currentTimeMillis()
        val cached = cachedCatalogJson
        if (!forceRefresh && cached != null && (now - cachedCatalogFetchedAtMs) < CATALOG_CACHE_TTL_MS) {
            return cached
        }
        return runCatching {
            val req = Request.Builder()
                .url(DEFAULT_CLOUD_CATALOG_URL)
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache")
                .header("User-Agent", "care-theme-vehicle-catalog")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching cached
                val body = resp.peekBody(MAX_CATALOG_BYTES).string()
                if (body.isBlank()) return@runCatching cached
                cachedCatalogJson = body
                cachedCatalogFetchedAtMs = System.currentTimeMillis()
                _catalogReadyModels.value = parseCatalogReadyModelIds(body)
                body
            }
        }.getOrElse { cached }
    }

    suspend fun refreshCloudCatalogIndex(
        deviceId: String? = null,
        forceRefresh: Boolean = false
    ): DeviceAssignedVehicleSpec? = withContext(Dispatchers.IO) {
        val raw = fetchRawCatalogJson(forceRefresh = forceRefresh) ?: return@withContext null
        _catalogReadyModels.value = parseCatalogReadyModelIds(raw)
        val assignment = if (!deviceId.isNullOrBlank()) {
            parseDeviceAssignment(raw, deviceId)
        } else {
            null
        }
        _deviceAssignment.value = assignment
        assignment
    }

    fun isModelReadyInFreeRepo(model: VehicleModelSpec): Boolean {
        val ready = _catalogReadyModels.value
        if (ready.isEmpty()) return false
        if (model.id in ready) return true
        val stripped = model.id.removePrefix("vin_")
        if (stripped in ready) return true
        val slug = "${normalizeCatalogSlug(model.makeEn)}_${normalizeCatalogSlug(model.modelEn)}"
        if (slug.length >= 4 && ready.any { it == slug || it.startsWith("${slug}_${model.studioYear}") }) {
            return true
        }
        return false
    }

    private fun fetchCloudCatalogResolvedPack(
        model: VehicleModelSpec,
        colorId: String,
        deviceId: String? = null,
        forceRefresh: Boolean = false
    ): CatalogResolvedPack? {
        val raw = fetchRawCatalogJson(forceRefresh = forceRefresh) ?: return null
        return parseCatalogResolvedPack(
            rawJson = raw,
            modelId = model.id,
            colorId = colorId,
            makeEn = model.makeEn,
            modelEn = model.modelEn,
            studioYear = model.studioYear,
            deviceId = deviceId
        )
    }

    private fun findBestLocalMasterPackForRecolor(
        context: Context,
        modelId: String,
        excludeColor: VehicleColorOption
    ): Pair<VehicleColorOption, CachedVehiclePackFiles>? {
        val priority = listOf(
            VehicleColorOption.WHITE,
            VehicleColorOption.SILVER,
            VehicleColorOption.SAND,
            VehicleColorOption.GREY,
            VehicleColorOption.BLACK,
            VehicleColorOption.BLUE,
            VehicleColorOption.RED
        )
        for (candidate in priority) {
            if (candidate == excludeColor) continue
            val cached = resolveCachedPack(context, modelId, candidate.id)
            if (cached != null) return candidate to cached
        }
        return null
    }

    private fun buildRecoloredPackFromBundledWhiteMaster(
        context: Context,
        dir: File,
        model: VehicleModelSpec,
        targetColor: VehicleColorOption,
        onProgress: (VehiclePackUiState.Working) -> Unit
    ): Boolean {
        val drawables = resolveVehicleTurntableDrawables(model.id, VehicleColorOption.WHITE)
        val entries = VehicleAngleKey.entries
        for ((index, angle) in entries.withIndex()) {
            val resId = when (angle) {
                VehicleAngleKey.FRONT -> drawables.front
                VehicleAngleKey.FRONT_SIDE -> drawables.frontSide
                VehicleAngleKey.SIDE -> drawables.side
                VehicleAngleKey.REAR_SIDE -> drawables.rearSide
                VehicleAngleKey.REAR -> drawables.rear
            }
            onProgress(
                VehiclePackUiState.Working(
                    modelId = model.id,
                    colorId = targetColor.id,
                    stepIndex = index,
                    totalSteps = entries.size,
                    statusAr = "جاري تجهيز لون ${targetColor.labelAr} (${index + 1}/5): ${angle.labelAr}...",
                    isAiTask = false,
                    stageIndex = 2,
                    completedAngles = index
                )
            )
            val ok = runCatching {
                val rawBmp = BitmapFactory.decodeResource(context.resources, resId)
                    ?: return@runCatching false
                val recolored = VehicleFrameProcessor.recolorVehicleBodyPaint(
                    source = rawBmp,
                    sourceColor = VehicleColorOption.WHITE,
                    targetColor = targetColor
                )
                val saved = VehicleFrameProcessor.saveBitmapAsWebP(
                    bitmap = recolored,
                    targetFile = File(dir, angle.fileName),
                    quality = 90
                )
                if (rawBmp !== recolored) rawBmp.recycle()
                recolored.recycle()
                saved
            }.getOrDefault(false)
            if (!ok) return false
        }
        return true
    }

    private fun buildRecoloredPackFromLocalMaster(
        dir: File,
        model: VehicleModelSpec,
        sourcePack: CachedVehiclePackFiles,
        sourceColor: VehicleColorOption,
        targetColor: VehicleColorOption,
        onProgress: (VehiclePackUiState.Working) -> Unit
    ): Boolean {
        val entries = VehicleAngleKey.entries
        for ((index, angle) in entries.withIndex()) {
            onProgress(
                VehiclePackUiState.Working(
                    modelId = model.id,
                    colorId = targetColor.id,
                    stepIndex = index,
                    totalSteps = entries.size,
                    statusAr = "جاري تجهيز لون ${targetColor.labelAr} (${index + 1}/5): ${angle.labelAr}...",
                    isAiTask = false,
                    stageIndex = 2,
                    completedAngles = index
                )
            )
            val ok = runCatching {
                val rawBmp = BitmapFactory.decodeFile(sourcePack.fileFor(angle).absolutePath)
                    ?: return@runCatching false
                val recolored = VehicleFrameProcessor.recolorVehicleBodyPaint(
                    source = rawBmp,
                    sourceColor = sourceColor,
                    targetColor = targetColor
                )
                val saved = VehicleFrameProcessor.saveBitmapAsWebP(
                    bitmap = recolored,
                    targetFile = File(dir, angle.fileName),
                    quality = 90
                )
                if (rawBmp !== recolored) rawBmp.recycle()
                recolored.recycle()
                saved
            }.getOrDefault(false)
            if (!ok) return false
        }
        return true
    }

    suspend fun downloadDeviceAssignedVehiclePack(
        context: Context,
        assignment: DeviceAssignedVehicleSpec,
        onProgress: (VehiclePackUiState.Working) -> Unit
    ): Pair<VehicleModelSpec, CachedVehiclePackFiles> = withContext(Dispatchers.IO) {
        val resolvedCatalogModel = com.example.data.preferences.VEHICLE_CATALOG_MODELS
            .firstOrNull { it.id == assignment.modelId }
            ?: CustomVehicleRegistry.get(assignment.modelId)
            ?: com.example.data.preferences.createDynamicVinVehicleSpec(
                make = assignment.makeEn.ifBlank { "Vehicle" },
                model = assignment.modelEn.ifBlank { assignment.titleAr },
                year = assignment.year.toString(),
                preferredColor = VehicleColorOption.fromId(assignment.colorId)
            ).copy(id = assignment.modelId, shortTitleAr = assignment.titleAr)

        if (resolvedCatalogModel.isDynamicVinModel) {
            CustomVehicleRegistry.registerAndPersist(context, resolvedCatalogModel)
        }
        val color = VehicleColorOption.fromId(assignment.colorId)
        val dir = packDirectory(context, resolvedCatalogModel.id, color.id).apply { mkdirs() }
        val ok = downloadRemoteAnglesToCache(
            dir = dir,
            model = resolvedCatalogModel,
            color = color,
            angleUrls = assignment.angleUrls,
            recolorFrom = null,
            onProgress = onProgress
        )
        if (!ok) {
            throw IllegalStateException("تعذر تنزيل صور سيارتك المخصصة من المستودع. تحقق من الإنترنت وحاول مجدداً.")
        }
        runCatching { File(dir, AI_MARKER_FILE).delete() }
        markPackFormatCurrent(dir)
        bumpRevision()
        val cached = resolveCachedPack(context, resolvedCatalogModel.id, color.id)
            ?: throw IllegalStateException("اكتمل التنزيل ولكن تعذر التحقق من ملفات الـ 360°.")
        resolvedCatalogModel to cached
    }

    private fun downloadRemoteAnglesToCache(
        dir: File,
        model: VehicleModelSpec,
        color: VehicleColorOption,
        angleUrls: Map<VehicleAngleKey, String>,
        recolorFrom: VehicleColorOption? = null,
        onProgress: (VehiclePackUiState.Working) -> Unit
    ): Boolean {
        val entries = VehicleAngleKey.entries
        for ((index, angle) in entries.withIndex()) {
            val url = angleUrls[angle] ?: return false
            val actionLabel = if (recolorFrom != null && recolorFrom != color) {
                "جاري تحميل وتلوين ${color.labelAr} (${index + 1}/5): ${angle.labelAr}..."
            } else {
                "جاري تحميل صور الاستوديو (${index + 1}/5): ${angle.labelAr}..."
            }
            onProgress(
                VehiclePackUiState.Working(
                    modelId = model.id,
                    colorId = color.id,
                    stepIndex = index,
                    totalSteps = entries.size,
                    statusAr = actionLabel,
                    isAiTask = false,
                    stageIndex = if (recolorFrom != null) 2 else 1,
                    completedAngles = index
                )
            )
            val ok = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "care-theme-vehicle-catalog")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching false
                    val body = resp.body ?: return@runCatching false
                    if (body.contentLength() > MAX_IMAGE_BYTES) return@runCatching false
                    val bytes = readBoundedBytes(body.byteStream(), MAX_IMAGE_BYTES)
                        ?: return@runCatching false
                    val rawBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: return@runCatching false
                    val normalized = VehicleFrameProcessor.normalizeStudioFrame(
                        source = rawBmp,
                        applyClarityPolish = true,
                        angle = angle,
                        recolorFrom = recolorFrom,
                        recolorTo = if (recolorFrom != null) color else null
                    )
                    val saved = VehicleFrameProcessor.saveBitmapAsWebP(
                        bitmap = normalized,
                        targetFile = File(dir, angle.fileName),
                        quality = 90
                    )
                    if (rawBmp !== normalized) rawBmp.recycle()
                    normalized.recycle()
                    saved
                }
            }.getOrElse { e ->
                if (e is CancellationException) throw e
                false
            }
            if (!ok) return false
        }
        return true
    }

    internal fun readBoundedBytes(input: java.io.InputStream, maxBytes: Long): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
