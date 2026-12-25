package com.example.data.vehicle

import android.graphics.Bitmap
import android.util.Log
import com.example.data.preferences.VehicleColorOption
import com.example.data.preferences.VehicleModelSpec
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Firebase AI Logic (gemini-nano-banana-2.1) runtime automotive studio generator & image enhancer.
 * - Uses Firebase AI Logic + App Check exclusively (no API key required).
 * - Realistic 60s timeout per image call; fails visibly without ever returning mock drawings.
 */
object VehicleAiImageEnhancer {

    private const val TAG = "VehicleAiImageEnhancer"
    private const val IMAGE_MODEL_NAME = "gemini-nano-banana-2.1"
    private const val PER_FRAME_TIMEOUT_MS = 60_000L

    private val imageModel: GenerativeModel by lazy {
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

    suspend fun generateStudioAngle(
        model: VehicleModelSpec,
        color: VehicleColorOption,
        angle: VehicleAngleKey,
        referenceBitmap: Bitmap? = null
    ): Bitmap = withContext(Dispatchers.IO) {
        ensureFirebaseReady()
        val prompt = buildStudioGenerationPrompt(
            model = model,
            color = color,
            angle = angle,
            hasReference = referenceBitmap != null
        )
        try {
            val bitmap = withTimeout(PER_FRAME_TIMEOUT_MS) {
                val response = if (referenceBitmap != null) {
                    imageModel.generateContent(
                        content {
                            image(referenceBitmap)
                            text(prompt)
                        }
                    )
                } else {
                    imageModel.generateContent(prompt)
                }
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                    ?.image
            }
            bitmap ?: throw IllegalStateException(
                "لم يعيد نموذج الذكاء الاصطناعي صورة لزاوية (${angle.labelAr}). حاول مجدداً."
            )
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException(
                "انتهى وقت توليد زاوية (${angle.labelAr}) بعد 60 ثانية. تحقق من سرعة الإنترنت وحاول مجدداً.",
                e
            )
        } catch (e: QuotaExceededException) {
            throw IllegalStateException(
                "تم تجاوز حد استخدام خدمة توليد الصور مؤقتاً. أعد المحاولة بعد قليل.",
                e
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI studio angle generation failed for ${model.id}/${angle.id}", e)
            throw IllegalStateException(
                formatAiErrorMessage("توليد صورة (${angle.labelAr})", e),
                e
            )
        }
    }

    suspend fun enhanceVehicleFrame(
        sourceBitmap: Bitmap,
        referenceAnchorBitmap: Bitmap?,
        model: VehicleModelSpec,
        color: VehicleColorOption,
        angle: VehicleAngleKey
    ): Bitmap = withContext(Dispatchers.IO) {
        ensureFirebaseReady()
        val prompt = buildEnhancementPrompt(
            model = model,
            color = color,
            angle = angle,
            hasReferenceAnchor = referenceAnchorBitmap != null && referenceAnchorBitmap !== sourceBitmap
        )
        try {
            val bitmap = withTimeout(PER_FRAME_TIMEOUT_MS) {
                val response = imageModel.generateContent(
                    content {
                        image(sourceBitmap)
                        if (referenceAnchorBitmap != null && referenceAnchorBitmap !== sourceBitmap) {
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
            bitmap ?: throw IllegalStateException(
                "لم يعيد نموذج الذكاء الاصطناعي صورة محسّنة لزاوية (${angle.labelAr})."
            )
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException(
                "انتهى وقت تحسين زاوية (${angle.labelAr}) بعد 60 ثانية. أعد المحاولة مع اتصال أسرع.",
                e
            )
        } catch (e: QuotaExceededException) {
            throw IllegalStateException(
                "تم تجاوز حد استخدام خدمة تحسين الصور مؤقتاً. أعد المحاولة بعد قليل.",
                e
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI frame enhancement failed for ${model.id}/${angle.id}", e)
            throw IllegalStateException(
                formatAiErrorMessage("تحسين زاوية (${angle.labelAr})", e),
                e
            )
        }
    }

    private fun formatAiErrorMessage(actionLabelAr: String, e: Exception): String {
        val raw = e.localizedMessage?.trim().orEmpty()
        val lower = raw.lowercase()
        return when {
            lower.contains("app check") || lower.contains("appcheck") || lower.contains("recaptcha") -> {
                "تعذر التحقق الأمني أثناء $actionLabelAr. تأكد من ضبط الوقت والتاريخ والاتصال بالإنترنت ثم أعد المحاولة."
            }
            else -> {
                "تعذر $actionLabelAr: ${raw.ifBlank { "خطأ غير متوقع في الاتصال" }}"
            }
        }
    }

    private fun buildStudioGenerationPrompt(
        model: VehicleModelSpec,
        color: VehicleColorOption,
        angle: VehicleAngleKey,
        hasReference: Boolean
    ): String {
        val backdropColor = if (color == VehicleColorOption.WHITE || color == VehicleColorOption.SILVER || color == VehicleColorOption.SAND) {
            "completely flat solid dark studio charcoal (#10141C) background with NO floor lines, NO shadows extending to edges, NO reflections on the ground"
        } else {
            "completely flat solid pure white (#FFFFFF) seamless studio background with NO floor lines, NO ground shadows, NO text, NO watermark"
        }

        val referenceClause = if (hasReference) {
            "CRITICAL CONSISTENCY: Use the attached vehicle image as the exact visual reference. Keep the IDENTICAL car model, IDENTICAL paint color (${color.paintNameEn}), IDENTICAL alloy wheel rim design, tire thickness, headlights, grille, chrome/black trim, and exact camera height/distance. Only rotate the camera to the requested angle."
        } else {
            "Render a factory-accurate, dealership catalog 3D studio photograph of the exact production vehicle."
        }

        return """
            Create a crisp, photorealistic dealership turntable photograph of a ${model.fullEnglishDescriptor} (${model.bodyStyleEn}) in ${color.paintNameEn} exterior paint.
            CAMERA ANGLE: ${angle.studioCameraInstructionEn}
            COMPOSITION: Center the entire vehicle horizontally with comfortable breathing margin on all sides (no cropped bumpers or tires), level horizon, eye-level slightly low automotive commercial angle (~8 degrees elevation).
            DETAILS: Sharp factory LED headlights and taillights, crisp circular alloy rims and dark rubber tire treads, accurate panel gaps, glossy automotive studio softbox lighting, clean dark tinted windows.
            BACKGROUND: Isolated on a $backdropColor. Do NOT include any text, logos, watermarks, license plate text, or extra objects.
            $referenceClause
        """.trimIndent()
    }

    private fun buildEnhancementPrompt(
        model: VehicleModelSpec,
        color: VehicleColorOption,
        angle: VehicleAngleKey,
        hasReferenceAnchor: Boolean
    ): String {
        val backdropColor = if (color == VehicleColorOption.WHITE || color == VehicleColorOption.SILVER || color == VehicleColorOption.SAND) {
            "completely uniform solid dark studio charcoal (#10141C) background"
        } else {
            "completely uniform solid pure white (#FFFFFF) background"
        }
        val anchorNote = if (hasReferenceAnchor) {
            "Match the exact alloy wheel design, paint tone, and trim styling shown in the second reference image."
        } else {
            ""
        }

        return """
            Restore and upscale this automotive 360-degree turntable image of a ${model.fullEnglishDescriptor} in ${color.paintNameEn} (${angle.studioCameraInstructionEn}).
            FIXES REQUIRED:
            - Remove any visual distortion, compression artifacts, jagged cutout edges, or blurriness.
            - Make both alloy wheel rims perfectly round, sharp, and symmetrical with clean dark rubber tires.
            - Refine the ${color.paintNameEn} paint finish with smooth, realistic studio reflections and sharp body lines.
            - Keep the exact camera angle, vehicle proportions, headlights, grille, and mirrors faithful to the original vehicle.
            - Isolate the vehicle cleanly on a $backdropColor with NO text, NO watermarks, and NO clutter.
            $anchorNote
        """.trimIndent()
    }
}
