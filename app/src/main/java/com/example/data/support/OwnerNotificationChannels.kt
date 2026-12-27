package com.example.data.support

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.example.data.security.OWNER_ADMIN_EMAIL
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
    val telegramBotToken: String = "",
    val telegramChatId: String = "",
    val tiktokHandle: String = ""
) {
    val isTelegramConfigured: Boolean
        get() = OwnerNotificationChannels.isValidTelegramBotToken(telegramBotToken) &&
            OwnerNotificationChannels.isValidTelegramChatId(telegramChatId)
}

/**
 * Owner-only notification channel settings & real outbound dispatchers:
 * - Email (`mailto:` intent pre-filled to owner email `abo.d.o.s1@gmail.com`)
 * - Telegram Bot API (`https://api.telegram.org/bot<token>/sendMessage`, future-ready and live as soon as owner enters Bot Token + Chat ID)
 * - TikTok / Social post formatter (privacy-safe announcement copy)
 */
object OwnerNotificationChannels {

    private const val PREFS_NAME = "owner_secretary_channels_v1"
    private const val KEY_EMAIL = "owner_email"
    private const val KEY_TG_TOKEN = "tg_bot_token"
    private const val KEY_TG_CHAT_ID = "tg_chat_id"
    private const val KEY_TIKTOK_HANDLE = "tiktok_handle"

    private val TG_TOKEN_REGEX = Regex("^\\d{6,14}:[A-Za-z0-9_\\-]{20,80}$")
    private val TG_CHAT_ID_REGEX = Regex("^(?:-?\\d{5,20}|@[A-Za-z][A-Za-z0-9_]{3,31})$")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun isValidTelegramBotToken(raw: String): Boolean =
        TG_TOKEN_REGEX.matches(raw.trim())

    fun isValidTelegramChatId(raw: String): Boolean =
        TG_CHAT_ID_REGEX.matches(raw.trim())

    fun loadConfig(context: Context): OwnerChannelsConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return OwnerChannelsConfig(
            ownerEmail = prefs.getString(KEY_EMAIL, OWNER_ADMIN_EMAIL)?.trim().orEmpty()
                .ifBlank { OWNER_ADMIN_EMAIL },
            telegramBotToken = prefs.getString(KEY_TG_TOKEN, "")?.trim().orEmpty(),
            telegramChatId = prefs.getString(KEY_TG_CHAT_ID, "")?.trim().orEmpty(),
            tiktokHandle = prefs.getString(KEY_TIKTOK_HANDLE, "")?.trim().orEmpty()
        )
    }

    fun saveConfig(context: Context, config: OwnerChannelsConfig): OwnerChannelsConfig {
        val sanitized = OwnerChannelsConfig(
            ownerEmail = config.ownerEmail.trim().ifBlank { OWNER_ADMIN_EMAIL }.take(128),
            telegramBotToken = config.telegramBotToken.trim().take(120),
            telegramChatId = config.telegramChatId.trim().take(64),
            tiktokHandle = config.tiktokHandle.trim().take(48)
        )
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_EMAIL, sanitized.ownerEmail)
            .putString(KEY_TG_TOKEN, sanitized.telegramBotToken)
            .putString(KEY_TG_CHAT_ID, sanitized.telegramChatId)
            .putString(KEY_TIKTOK_HANDLE, sanitized.tiktokHandle)
            .apply()
        return sanitized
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
