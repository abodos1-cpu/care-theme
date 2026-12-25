package com.example.data.advisor

import android.util.Log
import androidx.compose.runtime.Immutable
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Immutable
data class VinDecodedProfile(
    val vin: String = "",
    val make: String = "",
    val model: String = "",
    val modelYear: String = "",
    val engineSummary: String = "",
    val countryAr: String = "",
    val bodyClass: String = "",
    val transmission: String = "",
    val driveType: String = "",
    val nhtsaMatchedModel: Boolean = false,
    val verifiedByObd: Boolean = false
) {
    val hasConfirmedVehicleName: Boolean
        get() = make.isNotBlank() && model.isNotBlank()

    val displaySummaryAr: String
        get() = listOf(make, model, modelYear, engineSummary)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" • ")
}

object VehicleVinDecoder {
    private val VALID_VIN_REGEX = Regex("^[A-HJ-NPR-Z0-9]{17}$")
    private val CLEAN_VIN_REGEX = Regex("[^A-Z0-9]")

    private const val MAX_NHTSA_BODY_BYTES = 256L * 1024L

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .build()
    }

    private val WMI_MAKE_MAP: Map<String, String> = mapOf(
        // Chinese / GCC popular makes
        "LGW" to "هافال / جريت وول (HAVAL / GWM)",
        "LS4" to "شانجان (Changan)",
        "LS5" to "شانجان (Changan)",
        "LS6" to "شانجان (Changan)",
        "L6T" to "جيلي (Geely)",
        "LB3" to "جيلي (Geely)",
        "LVV" to "شيري / جيتور (Chery / Jetour)",
        "LVT" to "شيري / إكسيد (Chery / Exeed)",
        "LSJ" to "إم جي (MG / SAIC)",
        "LGX" to "بي واي دي (BYD)",
        "LMG" to "جي إيه سي (GAC)",
        "LNB" to "بايك (BAIC)",
        "LZW" to "إم جي / سايك (SAIC)",
        "LJ1" to "جاك (JAC)",
        "LVS" to "فورد (Ford)",
        "LBV" to "بي إم دبليو (BMW)",
        // Japanese & GCC-assembled Toyota/Nissan/Honda makes
        "JT1" to "تويوتا (Toyota)",
        "JT2" to "تويوتا (Toyota)",
        "JT3" to "تويوتا (Toyota)",
        "JT4" to "تويوتا (Toyota)",
        "JT7" to "تويوتا (Toyota)",
        "JT8" to "تويوتا (Toyota)",
        "JTD" to "تويوتا (Toyota)",
        "JTE" to "تويوتا (Toyota)",
        "JTK" to "تويوتا (Toyota)",
        "JTL" to "تويوتا (Toyota)",
        "JTM" to "تويوتا (Toyota)",
        "JTN" to "تويوتا (Toyota)",
        "MR0" to "تويوتا (Toyota)",
        "MR2" to "تويوتا (Toyota)",
        "MHF" to "تويوتا (Toyota)",
        "MH1" to "تويوتا (Toyota)",
        "NMT" to "تويوتا (Toyota)",
        "VNK" to "تويوتا (Toyota)",
        "3MY" to "تويوتا (Toyota)",
        "2T1" to "تويوتا (Toyota)",
        "2T3" to "تويوتا (Toyota)",
        "6T1" to "تويوتا (Toyota)",
        "4T1" to "تويوتا (Toyota)",
        "4T3" to "تويوتا (Toyota)",
        "4T4" to "تويوتا (Toyota)",
        "5TD" to "تويوتا (Toyota)",
        "5YF" to "تويوتا (Toyota)",
        "SB1" to "تويوتا (Toyota)",
        "JTH" to "لكزس (Lexus)",
        "JTJ" to "لكزس (Lexus)",
        "JN1" to "نيسان (Nissan)",
        "JN8" to "نيسان (Nissan)",
        "1N4" to "نيسان (Nissan)",
        "3N1" to "نيسان (Nissan)",
        "5N1" to "نيسان (Nissan)",
        "SJN" to "نيسان (Nissan)",
        "VSK" to "نيسان (Nissan)",
        "JHM" to "هوندا (Honda)",
        "1HG" to "هوندا (Honda)",
        "2HG" to "هوندا (Honda)",
        "MRH" to "هوندا (Honda)",
        "JM1" to "مازدا (Mazda)",
        "JM3" to "مازدا (Mazda)",
        "JMZ" to "مازدا (Mazda)",
        "JMB" to "ميتسوبيشي (Mitsubishi)",
        "JMY" to "ميتسوبيشي (Mitsubishi)",
        "MMB" to "ميتسوبيشي (Mitsubishi)",
        "JF1" to "سوبارو (Subaru)",
        "JF2" to "سوبارو (Subaru)",
        "MP1" to "إيسوزو (Isuzu)",
        "JAA" to "إيسوزو (Isuzu)",
        "JS2" to "سوزوكي (Suzuki)",
        // Korean makes
        "KMH" to "هيونداي (Hyundai)",
        "KM8" to "هيونداي (Hyundai)",
        "5NM" to "هيونداي (Hyundai)",
        "MAL" to "هيونداي (Hyundai)",
        "KMT" to "جينيسيس (Genesis)",
        "KNA" to "كيا (Kia)",
        "KND" to "كيا (Kia)",
        "KNM" to "كيا (Kia)",
        // American makes
        "1FA" to "فورد (Ford)",
        "1FM" to "فورد (Ford)",
        "1FT" to "فورد (Ford)",
        "2FM" to "فورد (Ford)",
        "3FA" to "فورد (Ford)",
        "MAJ" to "فورد (Ford)",
        "WF0" to "فورد (Ford)",
        "1G1" to "شفروليه (Chevrolet)",
        "1GC" to "شفروليه (Chevrolet)",
        "1GN" to "شفروليه (Chevrolet)",
        "KL1" to "شفروليه (Chevrolet)",
        "1GT" to "جي إم سي (GMC)",
        "1GK" to "جي إم سي (GMC)",
        "1G6" to "كاديلاك (Cadillac)",
        "1GY" to "كاديلاك (Cadillac)",
        "1C4" to "جيب (Jeep)",
        "1C6" to "رام (RAM)",
        "2C3" to "دودج / كرايسلر (Dodge / Chrysler)",
        "3C6" to "رام (RAM)",
        "5YJ" to "تسلا (Tesla)",
        // European makes
        "WDB" to "مرسيدس بنز (Mercedes-Benz)",
        "WDD" to "مرسيدس بنز (Mercedes-Benz)",
        "W1K" to "مرسيدس بنز (Mercedes-Benz)",
        "W1N" to "مرسيدس بنز (Mercedes-Benz)",
        "4JG" to "مرسيدس بنز (Mercedes-Benz)",
        "WBA" to "بي إم دبليو (BMW)",
        "WBS" to "بي إم دبليو (BMW)",
        "5UX" to "بي إم دبليو (BMW)",
        "WAU" to "أودي (Audi)",
        "WVW" to "فولكس فاجن (Volkswagen)",
        "SAL" to "لاند روفر (Land Rover)",
        "WP0" to "بورشه (Porsche)",
        "WP1" to "بورشه (Porsche)"
    )

    private val YEAR_CODE_MAP: Map<Char, Int> = mapOf(
        '1' to 2001, '2' to 2002, '3' to 2003, '4' to 2004, '5' to 2005,
        '6' to 2006, '7' to 2007, '8' to 2008, '9' to 2009,
        'A' to 2010, 'B' to 2011, 'C' to 2012, 'D' to 2013, 'E' to 2014,
        'F' to 2015, 'G' to 2016, 'H' to 2017, 'J' to 2018, 'K' to 2019,
        'L' to 2020, 'M' to 2021, 'N' to 2022, 'P' to 2023, 'R' to 2024,
        'S' to 2025, 'T' to 2026, 'V' to 2027, 'W' to 2028, 'X' to 2029,
        'Y' to 2030
    )

    fun normalizeVin(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(CLEAN_VIN_REGEX, "").take(17)

    fun isValidVinFormat(raw: String): Boolean {
        val clean = normalizeVin(raw)
        return VALID_VIN_REGEX.matches(clean)
    }

    fun todayDayKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun shouldShowDailyVinReminder(
        savedVin: String,
        initialPromptShown: Boolean,
        lastReminderDayKey: String,
        todayKey: String = todayDayKey()
    ): Boolean {
        if (savedVin.isNotBlank()) return false
        if (!initialPromptShown) return false
        return lastReminderDayKey != todayKey
    }

    fun decodeCountryAr(vin: String): String {
        val c1 = vin.firstOrNull() ?: return ""
        return when (c1) {
            '1', '4', '5' -> "الولايات المتحدة"
            '2' -> "كندا"
            '3' -> "المكسيك"
            'J' -> "اليابان"
            'K' -> "كوريا الجنوبية"
            'L' -> "الصين"
            'W' -> "ألمانيا"
            'S' -> "المملكة المتحدة"
            'V' -> "فرنسا / إسبانيا"
            'Z' -> "إيطاليا"
            'M' -> "تايلاند / الهند / إندونيسيا"
            '6' -> "أستراليا"
            '9' -> "البرازيل"
            else -> ""
        }
    }

    fun decodeYear(vin: String): String {
        if (vin.length < 10) return ""
        val yearChar = vin[9]
        val year = YEAR_CODE_MAP[yearChar] ?: return ""
        return year.toString()
    }

    fun decodeOffline(rawVin: String, verifiedByObd: Boolean = false): VinDecodedProfile {
        val vin = normalizeVin(rawVin)
        if (!isValidVinFormat(vin)) {
            return VinDecodedProfile(vin = vin, verifiedByObd = verifiedByObd)
        }
        val wmi = vin.substring(0, 3)
        val make = WMI_MAKE_MAP[wmi] ?: when {
            wmi.startsWith("JT") -> "تويوتا / لكزس (Toyota / Lexus)"
            wmi.startsWith("LGW") -> "هافال / جريت وول (HAVAL / GWM)"
            else -> ""
        }
        return VinDecodedProfile(
            vin = vin,
            make = make,
            model = "",
            modelYear = decodeYear(vin),
            countryAr = decodeCountryAr(vin),
            nhtsaMatchedModel = false,
            verifiedByObd = verifiedByObd
        )
    }

    suspend fun decodeWithOnlineNhtsa(
        rawVin: String,
        verifiedByObd: Boolean = false
    ): VinDecodedProfile = withContext(Dispatchers.IO) {
        val offline = decodeOffline(rawVin, verifiedByObd)
        if (!isValidVinFormat(offline.vin)) return@withContext offline

        try {
            val url = "https://vpic.nhtsa.dot.gov/api/vehicles/decodevinvaluesextended/${offline.vin}?format=json"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext offline
                val contentLength = resp.body?.contentLength() ?: -1L
                if (contentLength > MAX_NHTSA_BODY_BYTES) return@withContext offline
                val body = resp.peekBody(MAX_NHTSA_BODY_BYTES).string()
                if (body.isBlank()) return@withContext offline
                val results = JSONObject(body).optJSONArray("Results")
                val row = results?.optJSONObject(0) ?: return@withContext offline

                fun cleanField(key: String): String {
                    val v = row.optString(key, "").trim()
                    return if (v.equals("null", ignoreCase = true) || v.equals("Not Applicable", ignoreCase = true)) {
                        ""
                    } else {
                        v
                    }
                }

                val nhtsaMake = cleanField("Make")
                val nhtsaModel = cleanField("Model")
                val nhtsaYear = cleanField("ModelYear")
                val dispL = cleanField("DisplacementL")
                val cylinders = cleanField("EngineCylinders")
                val fuel = cleanField("FuelTypePrimary")
                val trans = cleanField("TransmissionStyle")
                val drive = cleanField("DriveType")
                val bodyClass = cleanField("BodyClass")

                val engineParts = buildList {
                    if (dispL.isNotBlank()) add("${dispL.take(4)}L")
                    if (cylinders.isNotBlank()) add("${cylinders} سلندر")
                    if (fuel.isNotBlank()) add(fuel)
                }

                val mergedMake = when {
                    offline.make.isNotBlank() && nhtsaMake.isNotBlank() &&
                        offline.make.contains(nhtsaMake, ignoreCase = true) -> offline.make
                    nhtsaMake.isNotBlank() -> nhtsaMake
                    else -> offline.make
                }

                val mergedProfile = offline.copy(
                    make = mergedMake,
                    model = nhtsaModel,
                    modelYear = nhtsaYear.ifBlank { offline.modelYear },
                    engineSummary = engineParts.joinToString(" "),
                    bodyClass = bodyClass,
                    transmission = trans,
                    driveType = drive,
                    nhtsaMatchedModel = nhtsaMake.isNotBlank() && nhtsaModel.isNotBlank()
                )
                return@withContext if (mergedProfile.model.isBlank() || mergedProfile.make.isBlank()) {
                    enrichVinWithAiFallback(mergedProfile)
                } else {
                    mergedProfile
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            enrichVinWithAiFallback(offline)
        }
    }

    private const val TAG = "VehicleVinDecoder"
    private const val AI_PRIMARY_TIMEOUT_MS = 25_000L
    private const val AI_FALLBACK_TIMEOUT_MS = 35_000L

    private val vinAiSchema = Schema.obj(
        properties = mapOf(
            "makeEn" to Schema.string(description = "Official vehicle manufacturer name in English, e.g. Toyota"),
            "modelEn" to Schema.string(description = "Exact vehicle model name in English, e.g. Yaris, Corolla, Land Cruiser Prado, H9. Empty string if uncertain."),
            "modelYear" to Schema.string(description = "4-digit model year, e.g. 2008 or 2025"),
            "bodyClass" to Schema.string(description = "Body style in English: Sedan, Hatchback, SUV, Pickup, Coupe, or Minivan"),
            "engineSummary" to Schema.string(description = "Short engine summary if determinable from VDS, else empty string"),
            "confidence" to Schema.enumeration(
                values = listOf("high", "medium", "low"),
                description = "Confidence level of exact model identification from the VIN WMI+VDS"
            )
        ),
        optionalProperties = listOf("engineSummary", "bodyClass")
    )

    private fun buildVinAiConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = vinAiSchema
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryVinAiModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildVinAiConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackVinAiModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildVinAiConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiError(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
                listOf("unavailable", "overloaded", "quota", "rate limit", "resource_exhausted").any { it in msg }
        }
        return false
    }

    /**
     * GCC / Asian / non-US VINs (such as Thailand-built GCC Toyota Yaris `MR2...`, Haval `LGW...`,
     * or Changan `LS4...`) often have blank Model fields in the US NHTSA database.
     * This structured JSON fallback resolves WMI + VDS model codes cleanly via Firebase AI Logic.
     */
    private suspend fun enrichVinWithAiFallback(base: VinDecodedProfile): VinDecodedProfile {
        if (!isValidVinFormat(base.vin)) return base
        if (runCatching { FirebaseApp.getInstance() }.isFailure) return base

        val prompt = """
            Decode this 17-character international / GCC / Middle-East automotive VIN using ISO 3779 WMI (chars 1-3), VDS model/chassis code (chars 4-8), and year code (char 10):
            VIN: ${base.vin}
            Known partial hints: make="${base.make}", year="${base.modelYear}", country="${base.countryAr}".
            Return the exact manufacturer (makeEn), exact model (modelEn), 4-digit year (modelYear), bodyClass, and engineSummary.
            If you cannot reliably determine the exact model from the VDS characters, set modelEn to "" and confidence to "low". Never guess randomly.
        """.trimIndent()

        suspend fun streamJson(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            return sb.toString()
        }

        val rawJson = try {
            try {
                withTimeout(AI_PRIMARY_TIMEOUT_MS) { streamJson(primaryVinAiModel) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary AI VIN decode timed out; falling back", e)
                withTimeout(AI_FALLBACK_TIMEOUT_MS) { streamJson(fallbackVinAiModel) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiError(e)) throw e
                Log.w(TAG, "Primary AI VIN decode transient failure; falling back", e)
                withTimeout(AI_FALLBACK_TIMEOUT_MS) { streamJson(fallbackVinAiModel) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "AI VIN fallback skipped: ${e.localizedMessage}")
            return base
        }

        if (rawJson.isBlank()) return base
        return runCatching {
            val obj = JSONObject(rawJson)
            val confidence = obj.optString("confidence", "low").lowercase(Locale.US)
            val aiMake = obj.optString("makeEn", "").trim()
            val aiModel = obj.optString("modelEn", "").trim()
            val aiYear = obj.optString("modelYear", "").trim().takeIf { it.length == 4 && it.all { c -> c.isDigit() } }.orEmpty()
            val aiBody = obj.optString("bodyClass", "").trim()
            val aiEngine = obj.optString("engineSummary", "").trim()

            val acceptedModel = if (confidence != "low" && aiModel.isNotBlank()) aiModel else ""
            val mergedMake = base.make.ifBlank { aiMake }
            base.copy(
                make = mergedMake,
                model = base.model.ifBlank { acceptedModel },
                modelYear = base.modelYear.ifBlank { aiYear },
                bodyClass = base.bodyClass.ifBlank { aiBody },
                engineSummary = base.engineSummary.ifBlank { aiEngine },
                nhtsaMatchedModel = base.nhtsaMatchedModel || (mergedMake.isNotBlank() && acceptedModel.isNotBlank())
            )
        }.getOrDefault(base)
    }
}
