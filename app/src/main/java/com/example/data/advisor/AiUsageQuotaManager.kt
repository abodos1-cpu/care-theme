package com.example.data.advisor

import android.content.Context
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.aiUsageQuotaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cartheme_ai_usage_quota_v1"
)

/**
 * Thrown when a user reaches their daily AI quota or attempts an activated-only AI feature.
 */
class AiQuotaExceededException(
    val quotaMessageAr: String
) : IllegalStateException(quotaMessageAr)

@Keep
@Immutable
data class AiQuotaCheckResult(
    val allowed: Boolean,
    val usedToday: Int,
    val dailyLimit: Int,
    val remainingToday: Int,
    val messageAr: String = ""
)

@Keep
@Immutable
data class AiQuotaSnapshot(
    val dateKey: String,
    val advisorUsedToday: Int,
    val advisorDailyLimit: Int,
    val imageEnhancementsUsedToday: Int,
    val imageEnhancementsDailyLimit: Int
) {
    val advisorRemainingToday: Int
        get() = (advisorDailyLimit - advisorUsedToday).coerceAtLeast(0)

    val imageEnhancementsRemainingToday: Int
        get() = (imageEnhancementsDailyLimit - imageEnhancementsUsedToday).coerceAtLeast(0)
}

/**
 * Persists daily AI usage counts in Jetpack DataStore keyed by local calendar date (`yyyy-MM-dd`)
 * to protect Firebase AI Logic quotas before public release.
 *
 * Quotas:
 * - Unactivated users: max 5 Smart Advisor queries/day; AI image enhancement restricted to activated users.
 * - Activated subscribers: max 40 Smart Advisor queries/day and 10 AI image enhancements/day.
 */
class AiUsageQuotaManager internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val todayKeyProvider: () -> String = ::currentLocalDateKey
) {
    private val mutex = Mutex()

    suspend fun getSnapshot(isActivated: Boolean): AiQuotaSnapshot = mutex.withLock {
        val today = todayKeyProvider()
        val prefs = dataStore.data.first()
        val storedDate = prefs[KEY_DATE]
        val advisorUsed = if (storedDate == today) (prefs[KEY_ADVISOR_COUNT] ?: 0).coerceAtLeast(0) else 0
        val imageUsed = if (storedDate == today) (prefs[KEY_IMAGE_ENHANCE_COUNT] ?: 0).coerceAtLeast(0) else 0
        AiQuotaSnapshot(
            dateKey = today,
            advisorUsedToday = advisorUsed,
            advisorDailyLimit = advisorDailyLimitFor(isActivated),
            imageEnhancementsUsedToday = imageUsed,
            imageEnhancementsDailyLimit = imageEnhancementDailyLimitFor(isActivated)
        )
    }

    suspend fun consumeAdvisorQuota(isActivated: Boolean): AiQuotaCheckResult = mutex.withLock {
        val today = todayKeyProvider()
        val limit = advisorDailyLimitFor(isActivated)
        var allowed = false
        var finalCount = 0

        dataStore.edit { prefs ->
            val currentCount = if (prefs[KEY_DATE] == today) {
                (prefs[KEY_ADVISOR_COUNT] ?: 0).coerceAtLeast(0)
            } else {
                prefs[KEY_DATE] = today
                prefs[KEY_ADVISOR_COUNT] = 0
                prefs[KEY_IMAGE_ENHANCE_COUNT] = 0
                0
            }

            if (currentCount < limit) {
                val updated = currentCount + 1
                prefs[KEY_ADVISOR_COUNT] = updated
                finalCount = updated
                allowed = true
            } else {
                finalCount = currentCount
                allowed = false
            }
        }

        val remaining = (limit - finalCount).coerceAtLeast(0)
        val message = if (allowed) {
            ""
        } else if (isActivated) {
            "لقد بلغت الحد اليومي للاستشارات الذكية ($ACTIVATED_DAILY_ADVISOR_LIMIT استشارة يومياً). يتجدد رصيدك تلقائياً مع بداية اليوم الجديد."
        } else {
            "لقد بلغت الحد اليومي للاستشارات الذكية ($UNACTIVATED_DAILY_ADVISOR_LIMIT استشارات يومياً للنسخة غير المفعّلة). فعّل التطبيق لرفع الحد إلى $ACTIVATED_DAILY_ADVISOR_LIMIT استشارة يومياً، أو حاول مجدداً غداً."
        }

        AiQuotaCheckResult(
            allowed = allowed,
            usedToday = finalCount,
            dailyLimit = limit,
            remainingToday = remaining,
            messageAr = message
        )
    }

    suspend fun consumeImageEnhancementQuota(isActivated: Boolean): AiQuotaCheckResult = mutex.withLock {
        val limit = imageEnhancementDailyLimitFor(isActivated)
        if (!isActivated || limit <= 0) {
            return@withLock AiQuotaCheckResult(
                allowed = false,
                usedToday = 0,
                dailyLimit = 0,
                remainingToday = 0,
                messageAr = "ميزة تحسين وتوليد صور السيارات بالذكاء الاصطناعي محصورة للمشتركين المفعّلين فقط. فعّل التطبيق للاستفادة من $ACTIVATED_DAILY_IMAGE_ENHANCE_LIMIT تحسينات صور يومياً."
            )
        }

        val today = todayKeyProvider()
        var allowed = false
        var finalCount = 0

        dataStore.edit { prefs ->
            val currentCount = if (prefs[KEY_DATE] == today) {
                (prefs[KEY_IMAGE_ENHANCE_COUNT] ?: 0).coerceAtLeast(0)
            } else {
                prefs[KEY_DATE] = today
                prefs[KEY_ADVISOR_COUNT] = 0
                prefs[KEY_IMAGE_ENHANCE_COUNT] = 0
                0
            }

            if (currentCount < limit) {
                val updated = currentCount + 1
                prefs[KEY_IMAGE_ENHANCE_COUNT] = updated
                finalCount = updated
                allowed = true
            } else {
                finalCount = currentCount
                allowed = false
            }
        }

        val remaining = (limit - finalCount).coerceAtLeast(0)
        val message = if (allowed) {
            ""
        } else {
            "لقد بلغت الحد اليومي لتحسين وتوليد صور السيارات بالذكاء الاصطناعي ($ACTIVATED_DAILY_IMAGE_ENHANCE_LIMIT تحسينات يومياً). يتجدد رصيدك تلقائياً مع بداية اليوم الجديد."
        }

        AiQuotaCheckResult(
            allowed = allowed,
            usedToday = finalCount,
            dailyLimit = limit,
            remainingToday = remaining,
            messageAr = message
        )
    }

    suspend fun requireAndConsumeAdvisorQuota(isActivated: Boolean): AiQuotaCheckResult {
        val result = consumeAdvisorQuota(isActivated)
        if (!result.allowed) {
            throw AiQuotaExceededException(result.messageAr)
        }
        return result
    }

    suspend fun requireAndConsumeImageEnhancementQuota(isActivated: Boolean): AiQuotaCheckResult {
        val result = consumeImageEnhancementQuota(isActivated)
        if (!result.allowed) {
            throw AiQuotaExceededException(result.messageAr)
        }
        return result
    }

    companion object {
        const val UNACTIVATED_DAILY_ADVISOR_LIMIT = 5
        const val ACTIVATED_DAILY_ADVISOR_LIMIT = 40
        const val UNACTIVATED_DAILY_IMAGE_ENHANCE_LIMIT = 0
        const val ACTIVATED_DAILY_IMAGE_ENHANCE_LIMIT = 10

        private val KEY_DATE = stringPreferencesKey("ai_quota_local_date")
        private val KEY_ADVISOR_COUNT = intPreferencesKey("ai_quota_advisor_count")
        private val KEY_IMAGE_ENHANCE_COUNT = intPreferencesKey("ai_quota_image_enhance_count")

        @Volatile
        private var instance: AiUsageQuotaManager? = null

        fun getInstance(context: Context): AiUsageQuotaManager {
            return instance ?: synchronized(this) {
                instance ?: AiUsageQuotaManager(
                    dataStore = context.applicationContext.aiUsageQuotaDataStore
                ).also { instance = it }
            }
        }

        fun advisorDailyLimitFor(isActivated: Boolean): Int =
            if (isActivated) ACTIVATED_DAILY_ADVISOR_LIMIT else UNACTIVATED_DAILY_ADVISOR_LIMIT

        fun imageEnhancementDailyLimitFor(isActivated: Boolean): Int =
            if (isActivated) ACTIVATED_DAILY_IMAGE_ENHANCE_LIMIT else UNACTIVATED_DAILY_IMAGE_ENHANCE_LIMIT

        internal fun currentLocalDateKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
