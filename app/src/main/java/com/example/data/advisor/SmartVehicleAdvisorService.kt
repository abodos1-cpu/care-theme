package com.example.data.advisor

import android.util.Log
import androidx.compose.runtime.Immutable
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "SmartVehicleAdvisor"
private const val PRIMARY_TIMEOUT_MS = 22_000L
private const val FALLBACK_STREAM_TIMEOUT_MS = 20_000L
private const val FALLBACK_UNARY_TIMEOUT_MS = 15_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val NON_TRANSIENT_AUTH_PHRASES = listOf(
    "app check",
    "appcheck",
    "permission_denied",
    "permission denied",
    "unauthenticated",
    "api_key_invalid",
    "api key not valid",
    "firebase app check token is invalid"
)
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "timeout",
    "timed out"
)

@Immutable
data class SmartVehicleSpecsReport(
    val vin: String = "",
    val vehicleTitleAr: String = "",
    val engineTempNormalAr: String = "",
    val engineTempDangerAr: String = "",
    val gearboxTempNormalAr: String = "",
    val gearboxTempDangerAr: String = "",
    val tirePressureRecommendedAr: String = "",
    val tirePressureNoteAr: String = "",
    val engineOilSpecAr: String = "",
    val gearboxOilSpecAr: String = "",
    val liveHealthSummaryAr: String = "",
    val smartAdvice: List<String> = emptyList(),
    val sourcesSummaryAr: String = "",
    val accuracyNoteAr: String = "",
    val generatedAtMillis: Long = 0L
) {
    fun toCacheJson(): String {
        val obj = JSONObject()
        obj.put("vin", vin)
        obj.put("vehicleTitleAr", vehicleTitleAr)
        obj.put("engineTempNormalAr", engineTempNormalAr)
        obj.put("engineTempDangerAr", engineTempDangerAr)
        obj.put("gearboxTempNormalAr", gearboxTempNormalAr)
        obj.put("gearboxTempDangerAr", gearboxTempDangerAr)
        obj.put("tirePressureRecommendedAr", tirePressureRecommendedAr)
        obj.put("tirePressureNoteAr", tirePressureNoteAr)
        obj.put("engineOilSpecAr", engineOilSpecAr)
        obj.put("gearboxOilSpecAr", gearboxOilSpecAr)
        obj.put("liveHealthSummaryAr", liveHealthSummaryAr)
        obj.put("smartAdvice", JSONArray(smartAdvice))
        obj.put("sourcesSummaryAr", sourcesSummaryAr)
        obj.put("accuracyNoteAr", accuracyNoteAr)
        obj.put("generatedAtMillis", generatedAtMillis)
        return obj.toString()
    }

    companion object {
        fun fromJsonString(rawJson: String, fallbackVin: String = ""): SmartVehicleSpecsReport? {
            if (rawJson.isBlank()) return null
            return runCatching {
                val obj = JSONObject(rawJson)
                val adviceArr = obj.optJSONArray("smartAdvice")
                val advice = buildList {
                    if (adviceArr != null) {
                        for (i in 0 until adviceArr.length()) {
                            val item = adviceArr.optString(i).trim()
                            if (item.isNotBlank()) add(item)
                        }
                    }
                }
                val title = obj.optString("vehicleTitleAr", "").trim()
                if (title.isBlank() && advice.isEmpty()) return null
                SmartVehicleSpecsReport(
                    vin = obj.optString("vin", fallbackVin).trim().ifBlank { fallbackVin },
                    vehicleTitleAr = title,
                    engineTempNormalAr = obj.optString("engineTempNormalAr", "").trim(),
                    engineTempDangerAr = obj.optString("engineTempDangerAr", "").trim(),
                    gearboxTempNormalAr = obj.optString("gearboxTempNormalAr", "").trim(),
                    gearboxTempDangerAr = obj.optString("gearboxTempDangerAr", "").trim(),
                    tirePressureRecommendedAr = obj.optString("tirePressureRecommendedAr", "").trim(),
                    tirePressureNoteAr = obj.optString("tirePressureNoteAr", "").trim(),
                    engineOilSpecAr = obj.optString("engineOilSpecAr", "").trim(),
                    gearboxOilSpecAr = obj.optString("gearboxOilSpecAr", "").trim(),
                    liveHealthSummaryAr = obj.optString("liveHealthSummaryAr", "").trim(),
                    smartAdvice = advice,
                    sourcesSummaryAr = obj.optString("sourcesSummaryAr", "").trim(),
                    accuracyNoteAr = obj.optString("accuracyNoteAr", "").trim(),
                    generatedAtMillis = obj.optLong("generatedAtMillis", System.currentTimeMillis())
                )
            }.getOrNull()
        }
    }
}

@Immutable
data class AdvisorLiveTelemetryContext(
    val vin: String,
    val make: String,
    val model: String,
    val modelYear: String,
    val engine: String,
    val fallbackVehicleName: String,
    val verifiedByObd: Boolean,
    val isObdConnected: Boolean,
    val odometerKm: Double,
    val engineTempC: Int?,
    val gearboxTempC: Int?,
    val batteryVolts: Float?,
    val frontLeftPsi: Int?,
    val frontRightPsi: Int?,
    val rearLeftPsi: Int?,
    val rearRightPsi: Int?,
    val ambientTempC: Int?,
    val maintenanceAlertsSummary: String
)

class SmartVehicleAdvisorService(
    private val quotaManager: AiUsageQuotaManager? = null
) {

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "vehicleTitleAr" to Schema.string(description = "اسم السيارة المؤكد بالعربية مع الموديل وسنة الصنع والمحرك"),
            "engineTempNormalAr" to Schema.string(description = "نطاق درجة حرارة المكينة الطبيعية بالدرجة المئوية مثل 85°C – 98°C"),
            "engineTempDangerAr" to Schema.string(description = "الدرجة التي تبدأ عندها الخطورة للمكينة وما الإجراء الفوري"),
            "gearboxTempNormalAr" to Schema.string(description = "نطاق درجة حرارة القير الطبيعية أثناء القيادة العادية والوعرة بالدرجة المئوية"),
            "gearboxTempDangerAr" to Schema.string(description = "الدرجة التي تبدأ عندها خطورة القير ومتى يجب التوقف للتبريد"),
            "tirePressureRecommendedAr" to Schema.string(description = "ضغط الكفرات الموصى به من الوكيل والكتيب بوحدة PSI للبارد"),
            "tirePressureNoteAr" to Schema.string(description = "ملاحظة حول الحمولة أو الرمل والتأكيد بمطابقة ملصق باب السائق"),
            "engineOilSpecAr" to Schema.string(description = "لزوجة ومواصفة زيت المكينة الموصى بها (مثلاً 5W-30 API SP) وفترة التغيير"),
            "gearboxOilSpecAr" to Schema.string(description = "نوع زيت القير الموصى به وفترة الفحص أو التغيير"),
            "liveHealthSummaryAr" to Schema.string(description = "تقييم سريع لحالة السيارة الحالية بناءً على العداد وقراءات OBD2 إن كانت متصلة"),
            "smartAdvice" to Schema.array(
                items = Schema.string(),
                description = "قائمة من 4 إلى 6 نصائح دقيقة ومخصصة لهذه السيارة وأجواء الخليج"
            ),
            "sourcesSummaryAr" to Schema.string(description = "ملخص المصادر المرجعية المعتمدة مثل كتيب المالك ومواصفات المصنّع وبيانات VIN/OBD2"),
            "accuracyNoteAr" to Schema.string(description = "تنبيه شفاف يوضح أن المعلومات شبه دقيقة وللتأكد أكثر يُنصح بربط قطعة OBD2 ومراجعة ملصق باب السائق وكتيب المالك")
        )
    )

    private val advisorSystemInstruction: Content = content {
        text(
            """
            أنت «المستشار الذكي للسيارات» مدمج داخل شاشة سيارة في منطقة الخليج العربي (السعودية والخليج).
            قواعدك الصارمة للدقة والمصداقية:
            1. التزم باللغة العربية الواضحة والمختصرة والمناسبة لقراءة السائق.
            2. اعتمد فقط على مواصفات المصنّع الرسمية وكتيبات المالك الموثوقة والمعلومات الهندسية المتعارف عليها من أكثر من مصدر (كتيب المالك، مواصفات المصنّع، قواعد NHTSA/ISO، وقراءات OBD2 إن وُجدت).
            3. لا تخمّن أرقاماً دقيقة غير مؤكدة؛ إذا كان هناك تفاوت بين فئات السيارة أو مقاسات الجنوط، اذكر النطاق الموصى به (مثل 32 – 36 PSI) ونبّه السائق لمطابقة ملصق باب السائق.
            4. إذا كانت قطعة OBD2 غير متصلة، وضّح بصدق أن التقييم يعتمد على بيانات المركبة والعداد وأن المعلومات شبه دقيقة، وللتأكد أكثر يُنصح بربط قطعة OBD2 لتأكيد التفاصيل والقراءات الحية بدقة أكبر.
            5. عند وجود حرارة مكينة أو قير مرتفعة أو ضغط إطارات منخفض في بيانات OBD2 الحية، اجعل التنبيه في مقدمة كلامك بشكل عملي وآمن.
            """.trimIndent()
        )
    }

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reportSchema
        // Arabic UTF-8 tokens + thinking tokens share maxOutputTokens; 6144 prevents premature stop.
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(ThinkingLevel.LOW),
            systemInstruction = advisorSystemInstruction
        )
    }

    private val fallbackReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL),
            systemInstruction = advisorSystemInstruction
        )
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = advisorSystemInstruction
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = advisorSystemInstruction
        )
    }

    private fun ensureFirebaseAiReady() {
        val ready = runCatching { FirebaseApp.getInstance() }.isSuccess
        if (!ready) {
            throw IllegalStateException(
                "خدمة المستشار الذكي غير مهيأة في هذه الحزمة. يرجى تثبيت النسخة المكتملة بإعدادات Firebase."
            )
        }
    }

    private fun fullCauseMessagesLower(t: Throwable): String =
        generateSequence(t) { it.cause }
            .take(8)
            .mapNotNull { it.message }
            .joinToString(" | ")
            .lowercase()

    private fun isNonTransientClientOrAuthError(t: Throwable): Boolean {
        val combined = fullCauseMessagesLower(t)
        return NON_TRANSIENT_AUTH_PHRASES.any { it in combined } ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combined)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (isNonTransientClientOrAuthError(e)) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = fullCauseMessagesLower(e)
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        // Firebase AI Logic wraps Ktor SSE socket drops, stream read timeouts, and transient
        // streaming frame/decoding errors inside UnknownException("Something unexpected happened.").
        if (e is UnknownException) {
            return true
        }
        return false
    }

    private suspend fun <T> runWithStreamingAndUnaryFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        streamBlock: suspend (GenerativeModel) -> T,
        unaryFallbackBlock: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { streamBlock(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(
                TAG,
                "Primary model failed (${e::class.simpleName}, cause=${e.cause?.javaClass?.simpleName}: ${e.cause?.message}); falling back to flash-lite",
                e
            )
        }

        try {
            return withTimeout(FALLBACK_STREAM_TIMEOUT_MS) { streamBlock(fallback) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Fallback streaming timed out; retrying unary request", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e !is UnknownException || isNonTransientClientOrAuthError(e)) {
                throw e
            }
            Log.w(
                TAG,
                "Fallback streaming hit UnknownException (cause=${e.cause?.javaClass?.simpleName}: ${e.cause?.message}); retrying unary request",
                e
            )
        }

        return withTimeout(FALLBACK_UNARY_TIMEOUT_MS) { unaryFallbackBlock(fallback) }
    }

    private fun buildVehicleContextBlock(ctx: AdvisorLiveTelemetryContext): String = buildString {
        appendLine("بيانات السيارة:")
        appendLine("- رقم الشاصي (VIN): ${ctx.vin.ifBlank { "غير مدخل بعد" }}")
        appendLine("- توثيق رقم الشاصي عبر OBD2: ${if (ctx.verifiedByObd) "نعم (مقروء من كمبيوتر السيارة)" else "لا (إدخال يدوي)"}")
        appendLine("- الشركة المصنّعة: ${ctx.make.ifBlank { "غير محددة" }}")
        appendLine("- الموديل: ${ctx.model.ifBlank { ctx.fallbackVehicleName }}")
        appendLine("- سنة الصنع: ${ctx.modelYear.ifBlank { "غير محددة" }}")
        appendLine("- المحرك / الفئة: ${ctx.engine.ifBlank { "غير محدد" }}")
        appendLine("- عداد المسافة (الكيلومترات): ${ctx.odometerKm.toInt()} كم")
        appendLine("- حالة اتصال OBD2 الآن: ${if (ctx.isObdConnected) "متصل بقراءات حية" else "غير متصل حالياً"}")
        if (ctx.isObdConnected) {
            ctx.engineTempC?.let { appendLine("- حرارة المكينة الحية (OBD2): $it °C") }
            ctx.gearboxTempC?.let { appendLine("- حرارة القير الحية (OBD2): $it °C") }
            ctx.batteryVolts?.let { appendLine("- جهد البطارية الحي: ${"%.1f".format(it)} V") }
            if (ctx.frontLeftPsi != null && ctx.frontRightPsi != null && ctx.rearLeftPsi != null && ctx.rearRightPsi != null) {
                appendLine("- ضغط الإطارات الحي (PSI): أمامي يسار ${ctx.frontLeftPsi} | أمامي يمين ${ctx.frontRightPsi} | خلفي يسار ${ctx.rearLeftPsi} | خلفي يمين ${ctx.rearRightPsi}")
            }
        }
        ctx.ambientTempC?.let { appendLine("- حرارة الجو الخارجية: $it °C") }
        if (ctx.maintenanceAlertsSummary.isNotBlank()) {
            appendLine("- حالة الصيانة المسجلة: ${ctx.maintenanceAlertsSummary}")
        }
    }

    suspend fun generateVehicleSpecsReport(
        ctx: AdvisorLiveTelemetryContext,
        isActivatedUser: Boolean = false
    ): SmartVehicleSpecsReport {
        quotaManager?.requireAndConsumeAdvisorQuota(isActivatedUser)
        ensureFirebaseAiReady()
        val prompt = buildString {
            appendLine("أعد تقريراً فنياً دقيقاً وموثوقاً لهذه السيارة باللغة العربية بصيغة JSON المطابقة للمخطط المحدد.")
            appendLine(buildVehicleContextBlock(ctx))
            appendLine()
            appendLine("تأكد من ذكر:")
            appendLine("1) درجة حرارة المكينة الطبيعية لسيارتك ودرجة الخطر.")
            appendLine("2) درجة حرارة القير الطبيعية لسيارتك ودرجة الخطر.")
            appendLine("3) ضغط الكفرات الموصى به من الوكيل (بوحدة PSI) مع التذكير بملصق باب السائق.")
            appendLine("4) لزوجة زيت المكينة وزيت القير الموصى بهما.")
            appendLine("5) نصائح عملية مخصصة لهذه السيارة في أجواء الخليج.")
            appendLine("6) عبارة شفافة بأن المعلومات شبه دقيقة وللتأكد أكثر يُنصح بربط قطعة OBD2 لتأكيد المعلومات وتفاصيل سيارتك بشكل أدق.")
        }

        val jsonText = runWithStreamingAndUnaryFallback(
            primary = primaryReportModel,
            fallback = fallbackReportModel,
            streamBlock = { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            },
            unaryFallbackBlock = { model ->
                model.generateContent(prompt).text.orEmpty()
            }
        )

        if (jsonText.isBlank()) {
            throw IllegalStateException("لم يُرجع المستشار الذكي بيانات كافية، يرجى المحاولة مرة أخرى.")
        }

        val parsed = SmartVehicleSpecsReport.fromJsonString(jsonText, fallbackVin = ctx.vin)
            ?: throw IllegalStateException("تعذر قراءة استجابة المستشار الذكي، يرجى المحاولة مرة أخرى.")
        return parsed.copy(
            vin = ctx.vin,
            generatedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun askAdvisorStream(
        ctx: AdvisorLiveTelemetryContext,
        history: List<Pair<Boolean, String>>,
        question: String,
        isActivatedUser: Boolean = false,
        onChunk: (String) -> Unit
    ): String {
        quotaManager?.requireAndConsumeAdvisorQuota(isActivatedUser)
        ensureFirebaseAiReady()
        val contextPrompt = buildString {
            appendLine(buildVehicleContextBlock(ctx))
            appendLine("سؤال السائق: $question")
            appendLine("أجب باختصار ودقة وعملية، مع التذكير عند الحاجة بأن ربط قطعة OBD2 يعطي تأكيداً أدق لتفاصيل السيارة.")
        }

        val sdkHistory = history.takeLast(8).map { (isUser, text) ->
            content(if (isUser) "user" else "model") { text(text) }
        }

        return runWithStreamingAndUnaryFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel,
            streamBlock = { model ->
                val chat = model.startChat(history = sdkHistory)
                val accumulated = StringBuilder()
                chat.sendMessageStream(contextPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            },
            unaryFallbackBlock = { model ->
                val chat = model.startChat(history = sdkHistory)
                val text = chat.sendMessage(contextPrompt).text.orEmpty()
                if (text.isNotBlank()) onChunk(text)
                text
            }
        )
    }
}
