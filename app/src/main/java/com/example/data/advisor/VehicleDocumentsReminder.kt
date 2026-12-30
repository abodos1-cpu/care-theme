package com.example.data.advisor

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

@Keep
enum class PrimaryDocumentType(
    val id: String,
    val titleAr: String
) {
    ISTIMARA("istimara", "انتهاء الاستمارة (رخصة السير)"),
    INSURANCE("insurance", "انتهاء التأمين"),
    LICENSE("license", "انتهاء رخصة القيادة");

    companion object {
        fun fromId(raw: String?): PrimaryDocumentType? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

@Keep
@Immutable
data class CustomDocumentReminder(
    val id: String,
    val titleAr: String,
    val expiryIsoDate: String,
    val note: String = ""
)

@Keep
enum class DocumentExpiryStatus(val labelAr: String) {
    UNSET("غير محدد"),
    OK("سارية"),
    URGENT_30_DAYS("تنتهي قريباً"),
    EXPIRED("منتهية!")
}

@Keep
@Immutable
data class DocumentEvaluation(
    val status: DocumentExpiryStatus,
    val remainingDays: Long?,
    val normalizedIsoDate: String,
    val remainingLabelAr: String
)

@Keep
@Immutable
data class UrgentDocumentAlert(
    val titleAr: String,
    val expiryIsoDate: String,
    val remainingDays: Long,
    val status: DocumentExpiryStatus,
    val isPrimary: Boolean,
    val totalAttentionCount: Int
)

/**
 * Pure, API 24-compatible evaluator and lightweight JSON codec for vehicle primary documents
 * (Istimara, Insurance, Driving License) and user-defined custom date reminders.
 */
object VehicleDocumentsEvaluator {

    const val URGENT_THRESHOLD_DAYS = 30L
    private const val MAX_CUSTOM_REMINDERS = 40
    private val ISO_DATE_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val UTC_TZ: TimeZone = TimeZone.getTimeZone("UTC")

    fun todayLocalIsoDate(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        return formatIsoDate(
            year = cal.get(Calendar.YEAR),
            month1Based = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatIsoDate(year: Int, month1Based: Int, day: Int): String {
        val safeYear = year.coerceIn(1990, 2100)
        val safeMonth = month1Based.coerceIn(1, 12)
        val maxDay = daysInMonth(safeYear, safeMonth)
        val safeDay = day.coerceIn(1, maxDay)
        return String.format(Locale.US, "%04d-%02d-%02d", safeYear, safeMonth, safeDay)
    }

    fun daysInMonth(year: Int, month1Based: Int): Int {
        val cal = GregorianCalendar(UTC_TZ).apply {
            isLenient = false
            clear()
            set(Calendar.YEAR, year.coerceIn(1990, 2100))
            set(Calendar.MONTH, (month1Based.coerceIn(1, 12)) - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun addMonthsToTodayIso(monthsToAdd: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        cal.add(Calendar.MONTH, monthsToAdd)
        return formatIsoDate(
            year = cal.get(Calendar.YEAR),
            month1Based = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /**
     * Parses and validates a strict `YYYY-MM-DD` date string.
     * Returns `(year, month1Based, day)` or `null` if blank or invalid (e.g., `2026-02-30`).
     */
    fun parseIsoDateTriple(raw: String?): Triple<Int, Int, Int>? {
        val trimmed = raw?.trim().orEmpty()
        val match = ISO_DATE_REGEX.matchEntire(trimmed) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        if (year !in 1990..2100 || month !in 1..12) return null
        val maxDay = daysInMonth(year, month)
        if (day !in 1..maxDay) return null
        return Triple(year, month, day)
    }

    fun isValidIsoDate(raw: String?): Boolean = parseIsoDateTriple(raw) != null

    fun normalizeIsoDateOrEmpty(raw: String?): String {
        val triple = parseIsoDateTriple(raw) ?: return ""
        return formatIsoDate(triple.first, triple.second, triple.third)
    }

    private fun toUtcEpochDays(year: Int, month1Based: Int, day: Int): Long {
        val cal = GregorianCalendar(UTC_TZ).apply {
            isLenient = false
            clear()
            set(year, month1Based - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis)
    }

    fun evaluate(
        expiryIsoDate: String?,
        todayIsoDate: String = todayLocalIsoDate()
    ): DocumentEvaluation {
        val cleanExpiry = expiryIsoDate?.trim().orEmpty()
        if (cleanExpiry.isEmpty()) {
            return DocumentEvaluation(
                status = DocumentExpiryStatus.UNSET,
                remainingDays = null,
                normalizedIsoDate = "",
                remainingLabelAr = "لم يتم تحديد التاريخ بعد"
            )
        }

        val expiryTriple = parseIsoDateTriple(cleanExpiry)
            ?: return DocumentEvaluation(
                status = DocumentExpiryStatus.UNSET,
                remainingDays = null,
                normalizedIsoDate = "",
                remainingLabelAr = "صيغة التاريخ غير صالحة"
            )

        val todayTriple = parseIsoDateTriple(todayIsoDate)
            ?: parseIsoDateTriple(todayLocalIsoDate())!!

        val expiryEpochDays = toUtcEpochDays(expiryTriple.first, expiryTriple.second, expiryTriple.third)
        val todayEpochDays = toUtcEpochDays(todayTriple.first, todayTriple.second, todayTriple.third)
        val remaining = expiryEpochDays - todayEpochDays

        val status = when {
            remaining < 0L -> DocumentExpiryStatus.EXPIRED
            remaining <= URGENT_THRESHOLD_DAYS -> DocumentExpiryStatus.URGENT_30_DAYS
            else -> DocumentExpiryStatus.OK
        }

        return DocumentEvaluation(
            status = status,
            remainingDays = remaining,
            normalizedIsoDate = formatIsoDate(expiryTriple.first, expiryTriple.second, expiryTriple.third),
            remainingLabelAr = formatRemainingLabelAr(status, remaining)
        )
    }

    fun formatRemainingLabelAr(status: DocumentExpiryStatus, remainingDays: Long?): String {
        if (status == DocumentExpiryStatus.UNSET || remainingDays == null) {
            return "لم يتم تحديد التاريخ بعد"
        }
        return when {
            remainingDays < 0L -> {
                val overdue = abs(remainingDays)
                when (overdue) {
                    1L -> "منتهية منذ يوم واحد"
                    2L -> "منتهية منذ يومين"
                    in 3L..10L -> "منتهية منذ $overdue أيام"
                    else -> "منتهية منذ $overdue يوماً"
                }
            }
            remainingDays == 0L -> "تنتهي اليوم!"
            remainingDays == 1L -> "متبقي يوم واحد"
            remainingDays == 2L -> "متبقي يومان"
            remainingDays in 3L..10L -> "متبقي $remainingDays أيام"
            else -> "متبقي $remainingDays يوماً"
        }
    }

    /**
     * Scans all 3 primary documents and all custom reminders, returning the closest urgent/expired
     * item (lowest remainingDays) to power the proactive alert banner.
     */
    fun findMostUrgentAlert(
        istimaraExpiryDate: String,
        insuranceExpiryDate: String,
        licenseExpiryDate: String,
        customReminders: List<CustomDocumentReminder>,
        todayIsoDate: String = todayLocalIsoDate()
    ): UrgentDocumentAlert? {
        data class Candidate(
            val titleAr: String,
            val expiryIsoDate: String,
            val remainingDays: Long,
            val status: DocumentExpiryStatus,
            val isPrimary: Boolean
        )

        val candidates = mutableListOf<Candidate>()

        val primaryPairs = listOf(
            PrimaryDocumentType.ISTIMARA to istimaraExpiryDate,
            PrimaryDocumentType.INSURANCE to insuranceExpiryDate,
            PrimaryDocumentType.LICENSE to licenseExpiryDate
        )
        for ((type, dateStr) in primaryPairs) {
            val eval = evaluate(dateStr, todayIsoDate)
            val days = eval.remainingDays ?: continue
            if (eval.status == DocumentExpiryStatus.EXPIRED || eval.status == DocumentExpiryStatus.URGENT_30_DAYS) {
                candidates += Candidate(
                    titleAr = type.titleAr,
                    expiryIsoDate = eval.normalizedIsoDate,
                    remainingDays = days,
                    status = eval.status,
                    isPrimary = true
                )
            }
        }

        for (item in customReminders) {
            val eval = evaluate(item.expiryIsoDate, todayIsoDate)
            val days = eval.remainingDays ?: continue
            if (eval.status == DocumentExpiryStatus.EXPIRED || eval.status == DocumentExpiryStatus.URGENT_30_DAYS) {
                candidates += Candidate(
                    titleAr = item.titleAr,
                    expiryIsoDate = eval.normalizedIsoDate,
                    remainingDays = days,
                    status = eval.status,
                    isPrimary = false
                )
            }
        }

        if (candidates.isEmpty()) return null
        val mostUrgent = candidates.minBy { it.remainingDays }
        return UrgentDocumentAlert(
            titleAr = mostUrgent.titleAr,
            expiryIsoDate = mostUrgent.expiryIsoDate,
            remainingDays = mostUrgent.remainingDays,
            status = mostUrgent.status,
            isPrimary = mostUrgent.isPrimary,
            totalAttentionCount = candidates.size
        )
    }

    fun newReminderId(): String = "doc_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    fun parseCustomRemindersJson(rawJson: String?): List<CustomDocumentReminder> {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            val arr = JSONArray(trimmed)
            buildList {
                for (i in 0 until minOf(arr.length(), MAX_CUSTOM_REMINDERS)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim().take(48)
                    val title = obj.optString("titleAr", "").trim().take(64)
                    val expiry = normalizeIsoDateOrEmpty(obj.optString("expiryIsoDate", ""))
                    val note = obj.optString("note", "").trim().take(120)
                    if (id.isNotEmpty() && title.isNotEmpty() && expiry.isNotEmpty()) {
                        add(
                            CustomDocumentReminder(
                                id = id,
                                titleAr = title,
                                expiryIsoDate = expiry,
                                note = note
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeCustomRemindersJson(reminders: List<CustomDocumentReminder>): String {
        val arr = JSONArray()
        reminders
            .take(MAX_CUSTOM_REMINDERS)
            .forEach { item ->
                val cleanTitle = item.titleAr.trim().take(64)
                val cleanDate = normalizeIsoDateOrEmpty(item.expiryIsoDate)
                val cleanId = item.id.trim().take(48).ifEmpty { newReminderId() }
                if (cleanTitle.isNotEmpty() && cleanDate.isNotEmpty()) {
                    arr.put(
                        JSONObject().apply {
                            put("id", cleanId)
                            put("titleAr", cleanTitle)
                            put("expiryIsoDate", cleanDate)
                            put("note", item.note.trim().take(120))
                        }
                    )
                }
            }
        return arr.toString()
    }
}
