package com.example.data.vehicle

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.data.advisor.AiQuotaExceededException
import com.example.data.advisor.AiUsageQuotaManager
import com.example.data.advisor.getLastAppCheckDiagnostic
import com.example.data.advisor.warmOrRefreshAppCheckToken
import com.example.data.preferences.VehicleColorOption
import com.example.data.preferences.VehicleModelSpec
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Firebase AI Logic (gemini-nano-banana-2.1) runtime automotive studio generator & image enhancer.
 * - Uses Firebase AI Logic + App Check exclusively (no API key required).
 * - Uses 16:9 widescreen 1K studio framing so long side-profile vehicles never clip bumpers,
 *   with automatic fallback to the zero-config baseline model if imageConfig is rejected.
 * - Retries transient network/empty-image/App-Check-warmup errors automatically (never returns mocks).
 */
object VehicleAiImageEnhancer {

    private const val TAG = "VehicleAiImageEnhancer"
    private const val IMAGE_MODEL_NAME = "gemini-nano-banana-2.1"
    private const val PER_ATTEMPT_TIMEOUT_MS = 75_000L
    private const val MAX_ATTEMPTS_PER_ANGLE = 3

    private val widescreenImageModel: GenerativeModel by lazy {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_NAME,
            generationConfig = config
        )
    }

    private val baselineImageModel: GenerativeModel by lazy {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
        }
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL_NAME,
            generationConfig = config
        )
    }

    private fun ensureFirebaseReady() {
        val ok = runCatching { FirebaseApp.getInstance() }.isSuccess
        if (!ok) {
            throw IllegalStateException(
                "خدمة الذكاء الاصطناعي غير مهيأة في هذه الحزمة. تأكد من تفعيل إعدادات Firebase."
            )
        }
    }

    /**
     * Enforces daily AI image enhancement quota via [AiUsageQuotaManager] before any Gemini image
     * request is dispatched. Throws [AiQuotaExceededException] with an Arabic explanation if denied.
     */
    suspend fun verifyAndConsumeImageQuota(
        context: Context,
        isActivatedUser: Boolean
    ) {
        AiUsageQuotaManager.getInstance(context)
            .requireAndConsumeImageEnhancementQuota(isActivatedUser)
    }

    internal fun isBillingOrPlanError(e: Throwable): Boolean {
        val text = buildString {
            append(e.message.orEmpty())
            append(' ')
            append(e.localizedMessage.orEmpty())
            append(' ')
            append(e.cause?.message.orEmpty())
        }.lowercase()
        return text.contains("blaze") ||
            text.contains("billing") ||
            text.contains("upgrade") ||
            text.contains("to access this model") ||
            text.contains("limit: 0") ||
            text.contains("free_tier")
    }

    internal fun isAppCheckError(e: Throwable): Boolean {
        if (isBillingOrPlanError(e)) return false
        val text = buildString {
            append(e.message.orEmpty())
            append(' ')
            append(e.localizedMessage.orEmpty())
            append(' ')
            append(e.cause?.message.orEmpty())
        }.lowercase()
        return text.contains("app check") ||
            text.contains("appcheck") ||
            text.contains("recaptcha") ||
            text.contains("attestation")
    }

    internal fun isConfigUnsupportedError(e: Throwable): Boolean {
        val text = (e.message.orEmpty() + " " + e.cause?.message.orEmpty()).lowercase()
        return text.contains("image_config") ||
            text.contains("imageconfig") ||
            text.contains("aspect_ratio") ||
            text.contains("aspectratio") ||
            text.contains("unknown name") ||
            text.contains("invalid_argument")
    }

    internal fun isRetryableError(e: Throwable): Boolean {
        if (e is TimeoutCancellationException) return true
        val text = buildString {
            append(e.message.orEmpty())
            append(' ')
            append(e.localizedMessage.orEmpty())
            append(' ')
            append(e.cause?.message.orEmpty())
        }.lowercase()
        return text.contains("503") ||
            text.contains("504") ||
            text.contains("500") ||
            text.contains("429") ||
            text.contains("unavailable") ||
            text.contains("overloaded") ||
            text.contains("timeout") ||
            text.contains("timed out") ||
            text.contains("connection") ||
            text.contains("network") ||
            text.contains("reset") ||
            text.contains("eof") ||
            text.contains("no image") ||
            isAppCheckError(e)
    }

    suspend fun generateStudioAngle(
        model: VehicleModelSpec,
        color: VehicleColorOption,
        angle: VehicleAngleKey,
        referenceBitmap: Bitmap? = null,
        quotaContext: Context? = null,
        isActivatedUser: Boolean = false,
        chargeQuota: Boolean = true,
        onAttemptRetry: ((attempt: Int, maxAttempts: Int) -> Unit)? = null
    ): Bitmap = withContext(Dispatchers.IO) {
        if (quotaContext != null && chargeQuota) {
            verifyAndConsumeImageQuota(quotaContext, isActivatedUser)
        }
        ensureFirebaseReady()
        // Ensure App Check token is warmed before first AI call on cold start
        warmOrRefreshAppCheckToken(forceRefresh = false)

        var useBaselineModel = false
        var lastError: Exception? = null

        for (attempt in 1..MAX_ATTEMPTS_PER_ANGLE) {
            // If a multimodal reference request failed twice, drop the reference bitmap on the final attempt
            // and rely on strict textual vehicle/color/rim consistency so one multimodal glitch won't abort the pack.
            val attachReference = referenceBitmap != null && !referenceBitmap.isRecycled && attempt < MAX_ATTEMPTS_PER_ANGLE
            val prompt = buildStudioGenerationPrompt(
                model = model,
                color = color,
                angle = angle,
                hasReference = attachReference
            )
            val activeModel = if (useBaselineModel) baselineImageModel else widescreenImageModel

            try {
                val bitmap = withTimeout(PER_ATTEMPT_TIMEOUT_MS) {
                    val response = if (attachReference && referenceBitmap != null) {
                        activeModel.generateContent(
                            content {
                                image(referenceBitmap)
                                text(prompt)
                            }
                        )
                    } else {
                        activeModel.generateContent(prompt)
                    }
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()
                        ?.image
                }
                if (bitmap != null && bitmap.width >= 64 && bitmap.height >= 64) {
                    return@withContext bitmap
                }
                lastError = IllegalStateException("No image returned for ${angle.id} on attempt $attempt")
                Log.w(TAG, "Empty image returned for ${model.id}/${angle.id} (attempt $attempt/$MAX_ATTEMPTS_PER_ANGLE)")
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    lastError = e
                    Log.w(TAG, "Timeout generating ${model.id}/${angle.id} (attempt $attempt/$MAX_ATTEMPTS_PER_ANGLE)")
                } else {
                    throw e
                }
            } catch (e: QuotaExceededException) {
                lastError = e
                Log.w(TAG, "Quota exceeded generating ${model.id}/${angle.id} (attempt $attempt/$MAX_ATTEMPTS_PER_ANGLE)", e)
                if (isBillingOrPlanError(e) || attempt == MAX_ATTEMPTS_PER_ANGLE) {
                    throw IllegalStateException(
                        formatAiErrorMessage("توليد صورة (${angle.labelAr})", e),
                        e
                    )
                }
            } catch (e: Exception) {
                lastError = e
                Log.e(TAG, "AI studio angle generation failed for ${model.id}/${angle.id} (attempt $attempt/$MAX_ATTEMPTS_PER_ANGLE)", e)
                if (isConfigUnsupportedError(e) && !useBaselineModel) {
                    useBaselineModel = true
                    Log.w(TAG, "Falling back to zero-config baseline image model.")
                }
                if (isAppCheckError(e)) {
                    // Force refresh App Check token before retrying
                    warmOrRefreshAppCheckToken(forceRefresh = true)
                }
                if (isBillingOrPlanError(e) || (!isRetryableError(e) && !isConfigUnsupportedError(e) && !attachReference)) {
                    break
                }
            }

            if (attempt < MAX_ATTEMPTS_PER_ANGLE) {
                onAttemptRetry?.invoke(attempt + 1, MAX_ATTEMPTS_PER_ANGLE)
                delay(1_400L * attempt)
            }
        }

        val finalError = lastError
        when (finalError) {
            is TimeoutCancellationException -> throw IllegalStateException(
                "انتهى وقت توليد زاوية (${angle.labelAr}). تحقق من سرعة الإنترنت ثم أعد المحاولة (سيُستكمل من آخر زاوية).",
                finalError
            )
            null -> throw IllegalStateException(
                "لم يعيد نموذج الذكاء الاصطناعي صورة لزاوية (${angle.labelAr}). أعد المحاولة."
            )
            else -> throw IllegalStateException(
                formatAiErrorMessage("توليد صورة (${angle.labelAr})", finalError),
                finalError
            )
        }
    }

    suspend fun enhanceVehicleFrame(
        sourceBitmap: Bitmap,
        referenceAnchorBitmap: Bitmap?,
        model: VehicleModelSpec,
        color: VehicleColorOption,
        angle: VehicleAngleKey,
        quotaContext: Context? = null,
        isActivatedUser: Boolean = false,
        chargeQuota: Boolean = true,
        onAttemptRetry: ((attempt: Int, maxAttempts: Int) -> Unit)? = null
    ): Bitmap = withContext(Dispatchers.IO) {
        if (quotaContext != null && chargeQuota) {
            verifyAndConsumeImageQuota(quotaContext, isActivatedUser)
        }
        ensureFirebaseReady()
        warmOrRefreshAppCheckToken(forceRefresh = false)

        var useBaselineModel = false
        var lastError: Exception? = null

        for (attempt in 1..MAX_ATTEMPTS_PER_ANGLE) {
            val attachAnchor = referenceAnchorBitmap != null &&
                !referenceAnchorBitmap.isRecycled &&
                referenceAnchorBitmap !== sourceBitmap &&
                attempt < MAX_ATTEMPTS_PER_ANGLE
            val prompt = buildEnhancementPrompt(
                model = model,
                color = color,
                angle = angle,
                hasReferenceAnchor = attachAnchor
            )
            val activeModel = if (useBaselineModel) baselineImageModel else widescreenImageModel

            try {
                val bitmap = withTimeout(PER_ATTEMPT_TIMEOUT_MS) {
                    val response = activeModel.generateContent(
                        content {
                            image(sourceBitmap)
                            if (attachAnchor && referenceAnchorBitmap != null) {
                                image(referenceAnchorBitmap)
                            }
                            text(prompt)
                        }
                    )
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()
                        ?.image
                }
                if (bitmap != null && bitmap.width >= 64 && bitmap.height >= 64) {
                    return@withContext bitmap
                }
                lastError = IllegalStateException("No enhanced image returned for ${angle.id} on attempt $attempt")
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    lastError = e
                } else {
                    throw e
                }
            } catch (e: QuotaExceededException) {
                lastError = e
                if (isBillingOrPlanError(e) || attempt == MAX_ATTEMPTS_PER_ANGLE) {
                    throw IllegalStateException(
                        formatAiErrorMessage("تحسين زاوية (${angle.labelAr})", e),
                        e
                    )
                }
            } catch (e: Exception) {
                lastError = e
                Log.e(TAG, "AI frame enhancement failed for ${model.id}/${angle.id} (attempt $attempt)", e)
                if (isConfigUnsupportedError(e) && !useBaselineModel) {
                    useBaselineModel = true
                }
                if (isAppCheckError(e)) {
                    warmOrRefreshAppCheckToken(forceRefresh = true)
                }
                if (isBillingOrPlanError(e) || (!isRetryableError(e) && !isConfigUnsupportedError(e) && !attachAnchor)) {
                    break
                }
            }

            if (attempt < MAX_ATTEMPTS_PER_ANGLE) {
                onAttemptRetry?.invoke(attempt + 1, MAX_ATTEMPTS_PER_ANGLE)
                delay(1_400L * attempt)
            }
        }

        val finalError = lastError
        when (finalError) {
            is TimeoutCancellationException -> throw IllegalStateException(
                "انتهى وقت تحسين زاوية (${angle.labelAr}). أعد المحاولة مع اتصال أسرع.",
                finalError
            )
            null -> throw IllegalStateException(
                "لم يعيد نموذج الذكاء الاصطناعي صورة محسّنة لزاوية (${angle.labelAr})."
            )
            else -> throw IllegalStateException(
                formatAiErrorMessage("تحسين زاوية (${angle.labelAr})", finalError),
                finalError
            )
        }
    }

    internal fun formatAiErrorMessage(actionLabelAr: String, e: Throwable): String {
        val raw = e.localizedMessage?.trim().orEmpty()
        val lower = raw.lowercase()
        val shortDetail = raw.take(140)
        return when {
            isBillingOrPlanError(e) -> {
                val detailSuffix = if (shortDetail.isNotBlank()) " ($shortDetail)" else ""
                "توليد الصور بالذكاء الاصطناعي يتطلب تفعيل خطة Blaze (الدفع حسب الاستخدام) في مشروع Firebase$detailSuffix"
            }
            e is QuotaExceededException -> {
                val detailSuffix = if (shortDetail.isNotBlank()) " ($shortDetail)" else ""
                "تم تجاوز حد استخدام خدمة توليد الصور (تأكد من تفعيل خطة Firebase Blaze أو أعد المحاولة بعد دقيقة)$detailSuffix"
            }
            isAppCheckError(e) -> {
                val diag = getLastAppCheckDiagnostic()
                val techDetail = listOfNotNull(
                    diag?.takeIf { it.isNotBlank() },
                    shortDetail.takeIf { it.isNotBlank() }
                ).distinct().joinToString(" | ").take(140)
                val detailSuffix = if (techDetail.isNotBlank()) " ($techDetail)" else ""
                "تعذر التحقق الأمني (App Check) أثناء $actionLabelAr. تأكد من ضبط التاريخ والوقت تلقائياً وتفعيل reCAPTCHA Enterprise في Firebase ثم أعد المحاولة$detailSuffix"
            }
            lower.contains("no image") -> {
                "لم يُعد النموذج صورة صالحة لـ $actionLabelAr. اضغط إعادة المحاولة للاستكمال."
            }
            else -> {
                "تعذر $actionLabelAr: ${shortDetail.ifBlank { "خطأ غير متوقع في الاتصال" }}"
            }
        }
    }

    private fun buildStudioGenerationPrompt(
        model: VehicleModelSpec,
        color: VehicleColorOption,
        angle: VehicleAngleKey,
        hasReference: Boolean
    ): String {
        val backdropColor =
            "completely flat, uniform, solid neon chroma-key green screen (#00FF00) background from edge to edge with ZERO studio floor, ZERO horizon seam, ZERO cast shadows, ZERO ground reflections, and ZERO green color spill on the vehicle"

        val referenceClause = if (hasReference) {
            "CRITICAL CONSISTENCY: Use the attached studio vehicle photograph as the exact visual reference. Keep the IDENTICAL car generation and body shape, IDENTICAL ${color.paintNameEn} paint tone, IDENTICAL alloy wheel rim design, tire profile, headlights, grille, mirrors, and camera focal length. ONLY rotate the vehicle smoothly to the requested turntable angle."
        } else {
            "Render a factory-accurate, dealership showroom 3D turntable photograph of the exact production vehicle (${model.fullEnglishDescriptor})."
        }

        return """
            Create a crisp, photorealistic widescreen automotive dealership turntable photograph of a ${model.fullEnglishDescriptor} (${model.bodyStyleEn}) in ${color.paintNameEn} exterior paint.
            CAMERA ANGLE: ${angle.studioCameraInstructionEn}
            FRAMING & ALIGNMENT: Center the ENTIRE vehicle horizontally and vertically with generous empty margin (at least 12% padding) on left, right, top, and bottom so NO bumper, mirror, or tire is cropped. Level camera horizon at ~8 degrees slight elevation.
            VEHICLE DETAILS: Factory-accurate OEM body lines, sharp headlights and taillights, perfectly circular alloy wheels and completely intact dark black rubber tires, darkly tinted opaque charcoal glass windows (NO green showing through windows), glossy studio softbox highlights, blank clean license plate with no text.
            BACKGROUND: Isolated cleanly on a $backdropColor. Do NOT include any text, badges on the background, logos, watermarks, humans, or extra props.
            $referenceClause
        """.trimIndent()
    }

    private fun buildEnhancementPrompt(
        model: VehicleModelSpec,
        color: VehicleColorOption,
        angle: VehicleAngleKey,
        hasReferenceAnchor: Boolean
    ): String {
        val backdropColor =
            "completely flat uniform solid neon chroma-key green (#00FF00) background with ZERO floor shadows, ZERO ground reflections, and darkly tinted opaque charcoal windows"
        val anchorNote = if (hasReferenceAnchor) {
            "Match the exact alloy wheel rim design, paint tone, and trim styling shown in the second reference image."
        } else {
            ""
        }

        return """
            Restore, sharpen, and upscale this automotive 360-degree turntable image of a ${model.fullEnglishDescriptor} in ${color.paintNameEn} (${angle.studioCameraInstructionEn}).
            FIXES REQUIRED:
            - Remove any visual distortion, compression artifacts, jagged cutout edges, halo fringes, or blurriness.
            - Make alloy wheel rims perfectly circular, sharp, and symmetrical with completely intact dark black rubber tires.
            - Refine the ${color.paintNameEn} paint finish with smooth realistic studio softbox reflections and crisp body panel lines.
            - Keep the exact camera angle, proportions, bumpers, headlights, grille, and mirrors faithful to the original vehicle without cropping any edge.
            - Isolate the vehicle cleanly on a $backdropColor with ZERO text, ZERO watermarks, and ZERO ground clutter.
            $anchorNote
        """.trimIndent()
    }
}
