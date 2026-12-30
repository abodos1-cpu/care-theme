package com.example.data.support

import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.data.preferences.VehicleColorOption
import com.example.data.security.CloudLicenseRules
import com.example.data.vehicle.Vehicle360RequestRecord
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

enum class SecretaryPriorityLevel(
    val id: String,
    val labelAr: String
) {
    URGENT("urgent", "عاجل"),
    IMPORTANT("important", "مهم"),
    NORMAL("normal", "عادي");

    companion object {
        fun fromId(raw: String?): SecretaryPriorityLevel =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: NORMAL
    }
}

@Immutable
data class SecretaryPrioritizedItem(
    val priority: SecretaryPriorityLevel,
    val typeLabelAr: String,
    val titleAr: String,
    val reasonAr: String,
    val actionPlanAr: String,
    val relatedRequestIds: List<String> = emptyList(),
    val relatedDeviceIds: List<String> = emptyList()
)

@Immutable
data class OwnerSecretaryBrief(
    val executiveSummaryAr: String,
    val urgentCount: Int,
    val importantCount: Int,
    val normalCount: Int,
    val prioritizedItems: List<SecretaryPrioritizedItem>,
    val readyExecutionCommandAr: String,
    val socialAnnouncementAr: String,
    val generatedAtMs: Long = System.currentTimeMillis()
)

sealed interface OwnerSecretaryUiState {
    data object Idle : OwnerSecretaryUiState
    data class Analyzing(val statusAr: String) : OwnerSecretaryUiState
    data class Ready(val brief: OwnerSecretaryBrief) : OwnerSecretaryUiState
    data class Error(val messageAr: String) : OwnerSecretaryUiState
}

/**
 * Gemini-powered Owner AI Secretary via Firebase AI Logic (`Firebase.ai`).
 * Analyzes all pending customer 360° car requests + maintenance/bug/feature tickets,
 * merges duplicates, assigns priorities (عاجل / مهم / عادي), and drafts a single
 * clean ready-to-paste execution command plus a ready social/TikTok/Telegram announcement.
 */
object OwnerAiSecretaryEngine {

    private const val TAG = "OwnerAiSecretary"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    /**
     * Verifies live against [FirebaseAuth] that the currently signed-in account is the
     * email-verified app owner account before allowing any owner-only secretary or inbox action.
     */
    fun isCurrentFirebaseUserVerifiedOwner(): Boolean {
        val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            ?: return false
        return CloudLicenseRules.isVerifiedAdmin(
            email = currentUser.email,
            isEmailVerified = currentUser.isEmailVerified
        )
    }

    internal fun requireVerifiedOwnerAuth(
        verifyOwnerAuth: () -> Boolean = ::isCurrentFirebaseUserVerifiedOwner
    ): Result<Unit> {
        return if (verifyOwnerAuth()) {
            Result.success(Unit)
        } else {
            Result.failure(
                SecurityException(
                    "أدوات المالك محمية: يجب تسجيل الدخول بحساب المالك الموثّق في FirebaseAuth أولاً."
                )
            )
        }
    }

    private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private val secretaryResponseSchema = Schema.obj(
        properties = mapOf(
            "executiveSummaryAr" to Schema.string(
                description = "Concise Arabic executive briefing for the app owner summarizing pending workload, duplicates merged, and top immediate action."
            ),
            "prioritizedItems" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "priority" to Schema.enumeration(
                            values = listOf("urgent", "important", "normal"),
                            description = "Priority level: urgent for crashes/bugs/broken images, important for popular car 360 requests or maintenance fixes, normal for enhancements/general."
                        ),
                        "typeLabelAr" to Schema.string(
                            description = "Short Arabic category tag such as 'عطل وصيانة' or 'سيارة 360°' or 'تطوير وميزة'."
                        ),
                        "titleAr" to Schema.string(
                            description = "Clear concise Arabic title of the prioritized task."
                        ),
                        "reasonAr" to Schema.string(
                            description = "One-sentence Arabic explanation of why it received this priority."
                        ),
                        "actionPlanAr" to Schema.string(
                            description = "Specific engineering or asset action required."
                        ),
                        "relatedRequestIds" to Schema.array(
                            items = Schema.string(),
                            description = "Matching Firestore request IDs grouped under this item."
                        ),
                        "relatedDeviceIds" to Schema.array(
                            items = Schema.string(),
                            description = "Customer Device IDs affected by this item."
                        )
                    ),
                    optionalProperties = listOf("relatedRequestIds", "relatedDeviceIds")
                ),
                description = "All pending requests sorted strictly from urgent -> important -> normal, with duplicates merged."
            ),
            "readyExecutionCommandAr" to Schema.string(
                description = "One clean, structured Arabic execution prompt ready for the owner to copy and paste directly into AI Studio Build to execute the top-priority fixes and 360 car packs (must include exact car Make/Model/Year/Color/Device ID/VIN and exact maintenance/bug details)."
            ),
            "socialAnnouncementAr" to Schema.string(
                description = "Short, engaging Arabic announcement ready for TikTok or Telegram followers highlighting upcoming cars/fixes without revealing customer private emails or Device IDs."
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are the dedicated executive AI Secretary for the owner of a Saudi/Gulf Android car head-unit infotainment launcher app ("car-theme").
            Your job:
            1. Review every pending customer 360° vehicle pack request and every customer maintenance/bug/feature ticket.
            2. Merge duplicate requests (for example, multiple customers asking for the same car or reporting the same bug) while keeping all related Device IDs and Request IDs.
            3. Prioritize strictly:
               - "urgent": App crashes, login/activation blockers, broken visuals/audio/GPS/OBD2 bugs, or safety-impacting maintenance issues.
               - "important": Customer 360° vehicle requests (especially with VIN/Device ID) and functional maintenance adjustments.
               - "normal": Cosmetic ideas, optional new features, and general inquiries.
            4. Produce a crystal-clear Arabic executive summary AND a single ready-to-paste execution command (`readyExecutionCommandAr`) that the owner can paste directly into their AI coding assistant to fulfill the work in one shot.
            5. Produce a short, privacy-safe Arabic update (`socialAnnouncementAr`) for TikTok/Telegram followers (NEVER include customer emails, VINs, or Device IDs in `socialAnnouncementAr`).
            Respond ONLY in valid JSON matching the exact schema.
            """.trimIndent()
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = secretaryResponseSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel: GenerativeModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun runStreamWithFallback(prompt: String): String {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                val buffer = StringBuilder()
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            val buffer = StringBuilder()
            fallbackModel.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }
    }

    suspend fun analyzePendingInbox(
        vehicleRequests: List<Vehicle360RequestRecord>,
        supportRequests: List<SupportRequestRecord>,
        verifyOwnerAuth: () -> Boolean = ::isCurrentFirebaseUserVerifiedOwner
    ): Result<OwnerSecretaryBrief> = withContext(Dispatchers.IO) {
        val authCheck = requireVerifiedOwnerAuth(verifyOwnerAuth)
        if (authCheck.isFailure) {
            return@withContext Result.failure(
                authCheck.exceptionOrNull()
                    ?: SecurityException("غير مصرح بتشغيل السكرتير الذكي لغير حساب المالك الموثّق.")
            )
        }

        val openVehicles = vehicleRequests.filter { it.isPending }
        val openSupport = supportRequests.filter { it.isOpenForTriage }

        if (openVehicles.isEmpty() && openSupport.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("لا توجد طلبات جديدة (سيارات أو صيانة) للتحليل حالياً.")
            )
        }

        val prompt = buildInboxPrompt(openVehicles, openSupport)
        try {
            val rawJson = runStreamWithFallback(prompt)
            if (rawJson.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("لم يُعد السكرتير الذكي نتيجة. أعد المحاولة.")
                )
            }
            val parsed = parseBriefFromJson(rawJson)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Secretary timed out after fallback", e)
            Result.failure(
                IllegalStateException("انتهت مهلة تحليل السكرتير الذكي. تحقق من سرعة الإنترنت وأعد المحاولة.", e)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Secretary analysis failed", e)
            Result.failure(e)
        }
    }

    internal fun buildInboxPrompt(
        openVehicles: List<Vehicle360RequestRecord>,
        openSupport: List<SupportRequestRecord>
    ): String = buildString {
        appendLine("Analyze the following open customer inbox and produce the structured executive triage JSON:")
        appendLine()
        appendLine("=== PENDING 360° VEHICLE REQUESTS (${openVehicles.size}) ===")
        if (openVehicles.isEmpty()) {
            appendLine("(None)")
        } else {
            openVehicles.forEachIndexed { i, req ->
                val colorLabel = VehicleColorOption.fromId(req.colorId).labelAr
                appendLine(
                    "${i + 1}. [ID=${req.id}] ${req.makeEn} ${req.modelEn} ${req.year} (${req.displayTitleAr}) | " +
                        "Color=${req.colorId} ($colorLabel) | DeviceID=${req.deviceId} | VIN=${req.vin.ifBlank { "N/A" }}"
                )
            }
        }
        appendLine()
        appendLine("=== OPEN MAINTENANCE / BUG / SUPPORT TICKETS (${openSupport.size}) ===")
        if (openSupport.isEmpty()) {
            appendLine("(None)")
        } else {
            openSupport.forEachIndexed { i, ticket ->
                appendLine(
                    "${i + 1}. [ID=${ticket.id}] Category=${ticket.category} (${ticket.categoryEnum.labelAr}) | " +
                        "Status=${ticket.status} | Title=${ticket.title} | Description=${ticket.description} | " +
                        "Vehicle=${ticket.vehicleContext.ifBlank { "N/A" }} | AppVersion=${ticket.appVersion} | " +
                        "DeviceID=${ticket.deviceId}"
                )
            }
        }
    }

    internal fun parseBriefFromJson(rawJson: String): OwnerSecretaryBrief {
        val json = JSONObject(rawJson)
        val summary = json.optString("executiveSummaryAr").trim()
            .ifBlank { "تم فرز الطلبات المفتوحة وتجهيز أمر التنفيذ." }
        val command = json.optString("readyExecutionCommandAr").trim()
        val social = json.optString("socialAnnouncementAr").trim()

        val itemsArray = json.optJSONArray("prioritizedItems")
        val items = mutableListOf<SecretaryPrioritizedItem>()
        if (itemsArray != null) {
            for (i in 0 until itemsArray.length()) {
                val obj = itemsArray.optJSONObject(i) ?: continue
                val reqIdsArray = obj.optJSONArray("relatedRequestIds")
                val reqIds = buildList {
                    if (reqIdsArray != null) {
                        for (j in 0 until reqIdsArray.length()) {
                            reqIdsArray.optString(j).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                        }
                    }
                }
                val devIdsArray = obj.optJSONArray("relatedDeviceIds")
                val devIds = buildList {
                    if (devIdsArray != null) {
                        for (j in 0 until devIdsArray.length()) {
                            devIdsArray.optString(j).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                        }
                    }
                }
                items.add(
                    SecretaryPrioritizedItem(
                        priority = SecretaryPriorityLevel.fromId(obj.optString("priority")),
                        typeLabelAr = obj.optString("typeLabelAr").trim().ifBlank { "طلب عميل" },
                        titleAr = obj.optString("titleAr").trim().ifBlank { "مهمة بدون عنوان" },
                        reasonAr = obj.optString("reasonAr").trim(),
                        actionPlanAr = obj.optString("actionPlanAr").trim(),
                        relatedRequestIds = reqIds,
                        relatedDeviceIds = devIds
                    )
                )
            }
        }

        val sortedItems = items.sortedBy {
            when (it.priority) {
                SecretaryPriorityLevel.URGENT -> 0
                SecretaryPriorityLevel.IMPORTANT -> 1
                SecretaryPriorityLevel.NORMAL -> 2
            }
        }
        return OwnerSecretaryBrief(
            executiveSummaryAr = summary,
            urgentCount = sortedItems.count { it.priority == SecretaryPriorityLevel.URGENT },
            importantCount = sortedItems.count { it.priority == SecretaryPriorityLevel.IMPORTANT },
            normalCount = sortedItems.count { it.priority == SecretaryPriorityLevel.NORMAL },
            prioritizedItems = sortedItems,
            readyExecutionCommandAr = command.ifBlank { summary },
            socialAnnouncementAr = social
        )
    }

    /**
     * Deterministic quick copy formatter when the owner taps "نسخ سريع" without running AI analysis.
     */
    fun buildQuickCombinedBatchPrompt(
        vehicleRequests: List<Vehicle360RequestRecord>,
        supportRequests: List<SupportRequestRecord>,
        verifyOwnerAuth: () -> Boolean = ::isCurrentFirebaseUserVerifiedOwner
    ): String {
        if (!verifyOwnerAuth()) {
            throw SecurityException("أدوات المالك محمية: يجب تسجيل الدخول بحساب المالك الموثّق في FirebaseAuth أولاً.")
        }
        val openVehicles = vehicleRequests.filter { it.isPending }
        val openSupport = supportRequests.filter { it.isOpenForTriage }
        if (openVehicles.isEmpty() && openSupport.isEmpty()) {
            return "لا توجد طلبات جديدة حالياً."
        }
        return buildString {
            appendLine("نفّذ لي طلبات العملاء التالية حسب الأولوية:")
            if (openSupport.isNotEmpty()) {
                appendLine()
                appendLine("أولاً — بلاغات الصيانة والأعطال (${openSupport.size}):")
                openSupport.forEachIndexed { i, t ->
                    appendLine("${i + 1}) [${t.categoryEnum.labelAr}] ${t.title} — ${t.description} (Device ID: ${t.deviceId} | v${t.appVersion})")
                }
            }
            if (openVehicles.isNotEmpty()) {
                appendLine()
                appendLine("ثانياً — طلبات تجهيز سيارات 360° للمستودع وتخصيصها لشاشتهم (${openVehicles.size}):")
                openVehicles.forEachIndexed { i, r ->
                    val colorLabel = VehicleColorOption.fromId(r.colorId).labelAr
                    append("${i + 1}) ${r.makeEn} ${r.modelEn} ${r.year} (${r.displayTitleAr}) | اللون: ${r.colorId} ($colorLabel) | Device ID: ${r.deviceId}")
                    if (r.vin.isNotBlank()) append(" | VIN: ${r.vin}")
                    appendLine()
                }
            }
        }.trim()
    }
}
