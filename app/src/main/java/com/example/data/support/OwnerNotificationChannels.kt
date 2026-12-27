package com.example.data.support

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.data.security.OWNER_ADMIN_EMAIL
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

@Immutable
data class OwnerChannelsConfig(
    val ownerEmail: String = OWNER_ADMIN_EMAIL,
    val autoEmailEnabled: Boolean = true,
    val telegramBotToken: String = "",
    val telegramChatId: String = "",
    val autoForwardTelegramOnOwnerDevice: Boolean = true,
    val cloudWebhookUrl: String = "",
    val tiktokHandle: String = ""
) {
    val isTelegramConfigured: Boolean
        get() = OwnerNotificationChannels.isValidTelegramBotToken(telegramBotToken) &&
            OwnerNotificationChannels.isValidTelegramChatId(telegramChatId)

    val isCloudWebhookConfigured: Boolean
        get() = OwnerNotificationChannels.isSafePublicHttpsWebhookUrl(cloudWebhookUrl)
}

@Immutable
data class CloudOwnerAlertRouting(
    val autoEmailEnabled: Boolean = true,
    val ownerEmail: String = OWNER_ADMIN_EMAIL,
    val webhookUrl: String = ""
)

/**
 * Owner notification channels & real automatic outbound dispatchers:
 * 1) Instant Auto-Email via FormSubmit HTTPS AJAX (`https://formsubmit.co/ajax/<ownerEmail>`, zero API keys in APK).
 * 2) Future-ready 24/7 Cloud Webhook Relay (owner-managed HTTPS URL stored in Firestore `/app_config/owner_alerts`,
 *    ready for Cloudflare Worker / Make / n8n -> Telegram / TikTok / WhatsApp with strict SSRF protection).
 * 3) Direct Owner-Device Telegram Bot API (`https://api.telegram.org/bot<token>/sendMessage`, Bot Token stays 100%
 *    local on the owner's device and NEVER enters the APK or Firestore).
 * 4) Manual Email intent (`mailto:`) + privacy-safe TikTok / Telegram social update copy.
 */
object OwnerNotificationChannels {

    private const val TAG = "OwnerAlerts"
    private const val PREFS_NAME = "owner_secretary_channels_v1"
    private const val KEY_EMAIL = "owner_email"
    private const val KEY_AUTO_EMAIL = "auto_email_enabled"
    private const val KEY_TG_TOKEN = "tg_bot_token"
    private const val KEY_TG_CHAT_ID = "tg_chat_id"
    private const val KEY_TG_AUTO_FWD = "tg_auto_forward"
    private const val KEY_CLOUD_WEBHOOK = "cloud_webhook_url"
    private const val KEY_TIKTOK_HANDLE = "tiktok_handle"
    private const val KEY_SEEN_REQUEST_IDS = "seen_owner_request_ids_v1"

    private const val APP_CONFIG_COLLECTION = "app_config"
    private const val OWNER_ALERTS_DOC_ID = "owner_alerts"

    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val TG_TOKEN_REGEX = Regex("^\\d{6,14}:[A-Za-z0-9_\\-]{20,80}$")
    private val TG_CHAT_ID_REGEX = Regex("^(?:-?\\d{5,20}|@[A-Za-z][A-Za-z0-9_]{3,31})$")
    private val IPV4_REGEX = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun isValidEmail(raw: String): Boolean {
        val clean = raw.trim()
        return clean.length in 5..128 && EMAIL_REGEX.matches(clean)
    }

    fun isValidTelegramBotToken(raw: String): Boolean =
        TG_TOKEN_REGEX.matches(raw.trim())

    fun isValidTelegramChatId(raw: String): Boolean =
        TG_CHAT_ID_REGEX.matches(raw.trim())

    /**
     * Strict HTTPS-only public webhook validator blocking localhost, private subnets,
     * link-local metadata endpoints, IP literals, userinfo credentials, and non-443 ports.
     */
    fun isSafePublicHttpsWebhookUrl(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty() || clean.length > 320 || clean.any { it.isWhitespace() }) return false
        val uri = runCatching { URI(clean) }.getOrNull() ?: return false
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        if (uri.port != -1 && uri.port != 443) return false
        val host = uri.host?.lowercase(Locale.US)?.trimEnd('.') ?: return false
        if (host.isEmpty() || !host.contains('.') || host.contains(':')) return false
        if (IPV4_REGEX.matches(host)) return false
        if (host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".internal") ||
            host.endsWith(".home.arpa")
        ) {
            return false
        }
        return true
    }

    fun loadConfig(context: Context): OwnerChannelsConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return OwnerChannelsConfig(
            ownerEmail = prefs.getString(KEY_EMAIL, OWNER_ADMIN_EMAIL)?.trim().orEmpty()
                .ifBlank { OWNER_ADMIN_EMAIL },
            autoEmailEnabled = prefs.getBoolean(KEY_AUTO_EMAIL, true),
            telegramBotToken = prefs.getString(KEY_TG_TOKEN, "")?.trim().orEmpty(),
            telegramChatId = prefs.getString(KEY_TG_CHAT_ID, "")?.trim().orEmpty(),
            autoForwardTelegramOnOwnerDevice = prefs.getBoolean(KEY_TG_AUTO_FWD, true),
            cloudWebhookUrl = prefs.getString(KEY_CLOUD_WEBHOOK, "")?.trim().orEmpty(),
            tiktokHandle = prefs.getString(KEY_TIKTOK_HANDLE, "")?.trim().orEmpty()
        )
    }

    fun saveConfig(context: Context, config: OwnerChannelsConfig): OwnerChannelsConfig {
        val safeEmail = config.ownerEmail.trim().takeIf { isValidEmail(it) } ?: OWNER_ADMIN_EMAIL
        val safeWebhook = config.cloudWebhookUrl.trim().takeIf { isSafePublicHttpsWebhookUrl(it) }.orEmpty()
        val sanitized = OwnerChannelsConfig(
            ownerEmail = safeEmail,
            autoEmailEnabled = config.autoEmailEnabled,
            telegramBotToken = config.telegramBotToken.trim().take(120),
            telegramChatId = config.telegramChatId.trim().take(64),
            autoForwardTelegramOnOwnerDevice = config.autoForwardTelegramOnOwnerDevice,
            cloudWebhookUrl = safeWebhook,
            tiktokHandle = config.tiktokHandle.trim().take(48)
        )
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_EMAIL, sanitized.ownerEmail)
            .putBoolean(KEY_AUTO_EMAIL, sanitized.autoEmailEnabled)
            .putString(KEY_TG_TOKEN, sanitized.telegramBotToken)
            .putString(KEY_TG_CHAT_ID, sanitized.telegramChatId)
            .putBoolean(KEY_TG_AUTO_FWD, sanitized.autoForwardTelegramOnOwnerDevice)
            .putString(KEY_CLOUD_WEBHOOK, sanitized.cloudWebhookUrl)
            .putString(KEY_TIKTOK_HANDLE, sanitized.tiktokHandle)
            .apply()
        return sanitized
    }

    /**
     * Tracks request IDs already notified on the owner's device so system notifications and
     * automatic Telegram forwards fire strictly once per newly arrived customer request.
     */
    fun recordAndReturnNewRequestIds(context: Context, incomingIds: Collection<String>): List<String> {
        if (incomingIds.isEmpty()) return emptyList()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_SEEN_REQUEST_IDS, emptySet()).orEmpty().toMutableSet()
        val newlyArrived = incomingIds.filter { id -> id.isNotBlank() && id !in seen }
        if (newlyArrived.isNotEmpty()) {
            seen.addAll(newlyArrived)
            val bounded = if (seen.size > 250) seen.toList().takeLast(250).toSet() else seen
            prefs.edit().putStringSet(KEY_SEEN_REQUEST_IDS, bounded).apply()
        }
        return newlyArrived
    }

    suspend fun fetchCloudAlertRouting(firestore: FirebaseFirestore): CloudOwnerAlertRouting =
        withContext(Dispatchers.IO) {
            try {
                val doc = firestore.collection(APP_CONFIG_COLLECTION)
                    .document(OWNER_ALERTS_DOC_ID)
                    .get()
                    .await()
                if (!doc.exists()) {
                    CloudOwnerAlertRouting()
                } else {
                    val rawEmail = doc.getString("ownerEmail")?.trim().orEmpty()
                    val rawWebhook = doc.getString("webhookUrl")?.trim().orEmpty()
                    CloudOwnerAlertRouting(
                        autoEmailEnabled = doc.getBoolean("autoEmailEnabled") ?: true,
                        ownerEmail = rawEmail.takeIf { isValidEmail(it) } ?: OWNER_ADMIN_EMAIL,
                        webhookUrl = rawWebhook.takeIf { isSafePublicHttpsWebhookUrl(it) }.orEmpty()
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Using default owner alert routing fallback", e)
                CloudOwnerAlertRouting()
            }
        }

    suspend fun saveCloudAlertRoutingAsOwner(
        firestore: FirebaseFirestore,
        routing: CloudOwnerAlertRouting
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val safeEmail = routing.ownerEmail.trim()
        if (!isValidEmail(safeEmail)) {
            return@withContext Result.failure(IllegalArgumentException("صيغة البريد الإلكتروني غير صحيحة."))
        }
        val cleanWebhook = routing.webhookUrl.trim()
        if (cleanWebhook.isNotEmpty() && !isSafePublicHttpsWebhookUrl(cleanWebhook)) {
            return@withContext Result.failure(
                IllegalArgumentException("رابط الويب هوك يجب أن يكون رابط https:// عام وآمن.")
            )
        }
        try {
            val payload = mapOf(
                "autoEmailEnabled" to routing.autoEmailEnabled,
                "ownerEmail" to safeEmail,
                "webhookUrl" to cleanWebhook,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection(APP_CONFIG_COLLECTION)
                .document(OWNER_ALERTS_DOC_ID)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Sends an automatic email notification directly to the owner's email address via
     * FormSubmit HTTPS AJAX API (`https://formsubmit.co/ajax/<email>`). Zero secrets stored in APK.
     */
    suspend fun sendAutoEmailViaFormSubmit(
        toEmail: String,
        subject: String,
        messageBody: String,
        customerEmail: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanEmail = toEmail.trim()
        if (!isValidEmail(cleanEmail)) {
            return@withContext Result.failure(IllegalArgumentException("بريد المالك الإلكتروني غير صالح."))
        }
        val safeSubject = subject.trim().ifBlank { "طلب عميل جديد — car-theme" }.take(140)
        val safeBody = messageBody.trim().take(3500)
        if (safeBody.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("محتوى الإيميل فارغ."))
        }

        val url = "https://formsubmit.co/ajax/$cleanEmail"
        val jsonBody = JSONObject().apply {
            put("_subject", safeSubject)
            put("_template", "box")
            put("_captcha", "false")
            put("app", "car-theme")
            if (isValidEmail(customerEmail)) {
                put("email", customerEmail.trim())
            }
            put("message", safeBody)
        }.toString()

        try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("Origin", "https://car-theme.app")
                .header("Referer", "https://car-theme.app/")
                .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else {
                    val bodyText = response.body?.string().orEmpty().take(180)
                    Result.failure(IllegalStateException("فشل إرسال الإيميل التلقائي (HTTP ${response.code}): $bodyText"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("تعذر الاتصال بخدمة البريد التلقائي: ${e.localizedMessage ?: "خطأ شبكة"}", e))
        }
    }

    /**
     * Posts a clean JSON event payload to an owner-configured public HTTPS relay webhook
     * (e.g., Cloudflare Worker / Make / Zapier / n8n forwarding to Telegram / TikTok / WhatsApp).
     */
    suspend fun sendWebhookRelay(
        webhookUrl: String,
        eventType: String,
        title: String,
        messageText: String,
        metadata: Map<String, String> = emptyMap()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanUrl = webhookUrl.trim()
        if (!isSafePublicHttpsWebhookUrl(cleanUrl)) {
            return@withContext Result.failure(IllegalArgumentException("رابط الويب هوك غير صالح أو غير آمن."))
        }
        val payload = JSONObject().apply {
            put("event", eventType.take(48))
            put("app", "car-theme")
            put("title", title.take(160))
            put("text", messageText.take(3500))
            put("message", messageText.take(3500))
            put("timestampMs", System.currentTimeMillis())
            if (metadata.isNotEmpty()) {
                val metaObj = JSONObject()
                metadata.entries.take(12).forEach { (k, v) ->
                    metaObj.put(k.take(40), v.take(240))
                }
                put("metadata", metaObj)
            }
        }.toString()

        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .header("Accept", "application/json")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("رفض الويب هوك الطلب (HTTP ${response.code})"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("تعذر الاتصال بالويب هوك: ${e.localizedMessage ?: "خطأ شبكة"}", e))
        }
    }

    /**
     * Best-effort instant alert fired right after ANY customer saves a vehicle or support request
     * to Firestore. Reads `/app_config/owner_alerts` and dispatches Auto-Email and/or Cloud Webhook.
     */
    suspend fun dispatchInstantCustomerRequestAlert(
        firestore: FirebaseFirestore,
        eventType: String,
        subject: String,
        messageAr: String,
        customerEmail: String,
        metadata: Map<String, String>
    ) = withContext(Dispatchers.IO) {
        val routing = fetchCloudAlertRouting(firestore)
        if (routing.autoEmailEnabled) {
            sendAutoEmailViaFormSubmit(
                toEmail = routing.ownerEmail,
                subject = subject,
                messageBody = messageAr,
                customerEmail = customerEmail
            ).onFailure { err ->
                Log.w(TAG, "Auto-email dispatch skipped/failed: ${err.message}")
            }
        }
        if (routing.webhookUrl.isNotBlank()) {
            sendWebhookRelay(
                webhookUrl = routing.webhookUrl,
                eventType = eventType,
                title = subject,
                messageText = messageAr,
                metadata = metadata
            ).onFailure { err ->
                Log.w(TAG, "Webhook relay dispatch skipped/failed: ${err.message}")
            }
        }
    }

    fun buildOwnerEmailIntent(
        toEmail: String,
        subject: String,
        body: String
    ): Intent {
        val target = toEmail.trim().ifBlank { OWNER_ADMIN_EMAIL }
        return Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(target))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
    }

    suspend fun sendTelegramMessage(
        botToken: String,
        chatId: String,
        messageText: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanToken = botToken.trim()
        val cleanChatId = chatId.trim()
        if (!isValidTelegramBotToken(cleanToken)) {
            return@withContext Result.failure(
                IllegalArgumentException("صيغة توكن بوت تيليجرام غير صحيحة (احصل عليها من @BotFather).")
            )
        }
        if (!isValidTelegramChatId(cleanChatId)) {
            return@withContext Result.failure(
                IllegalArgumentException("صيغة Chat ID غير صحيحة (رقم المحادثة أو @username القناة).")
            )
        }
        val safeText = messageText.trim().take(3900)
        if (safeText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("نص الرسالة فارغ."))
        }

        val url = "https://api.telegram.org/bot$cleanToken/sendMessage"
        val jsonBody = JSONObject().apply {
            put("chat_id", cleanChatId)
            put("text", safeText)
            put("disable_web_page_preview", true)
        }.toString()

        try {
            val request = Request.Builder()
                .url(url)
                .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            httpClient.newCall(request).execute().use { response ->
                val respBody = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else {
                    val desc = runCatching { JSONObject(respBody).optString("description") }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: "HTTP ${response.code}"
                    Result.failure(IllegalStateException("رفض تيليجرام الإرسال: $desc"))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("تعذر الاتصال بتيليجرام: ${e.localizedMessage ?: "خطأ شبكة"}", e))
        }
    }

    fun formatBriefForDispatch(
        brief: OwnerSecretaryBrief,
        tiktokHandle: String = ""
    ): String = buildString {
        appendLine("🤖 تقرير السكرتير الذكي (car-theme)")
        appendLine("عاجل: ${brief.urgentCount} • مهم: ${brief.importantCount} • عادي: ${brief.normalCount}")
        appendLine()
        appendLine("📌 الملخص:")
        appendLine(brief.executiveSummaryAr)
        appendLine()
        appendLine("⚡ أمر التنفيذ الجاهز للنسخ:")
        appendLine(brief.readyExecutionCommandAr)
        if (brief.socialAnnouncementAr.isNotBlank()) {
            appendLine()
            val handleTag = tiktokHandle.trim().takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
            appendLine("🎬 منشور جاهز لـ تيك توك / تيليجرام$handleTag:")
            appendLine(brief.socialAnnouncementAr)
        }
    }.trim()
}
