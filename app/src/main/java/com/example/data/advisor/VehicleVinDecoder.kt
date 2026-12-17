package com.example.data.advisor

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
        // Japanese makes
        "JT1" to "تويوتا (Toyota)",
        "JT2" to "تويوتا (Toyota)",
        "JT3" to "تويوتا (Toyota)",
        "JT4" to "تويوتا (Toyota)",
        "JTD" to "تويوتا (Toyota)",
        "JTE" to "تويوتا (Toyota)",
        "JTM" to "تويوتا (Toyota)",
        "JTN" to "تويوتا (Toyota)",
        "MR0" to "تويوتا (Toyota)",
        "MHF" to "تويوتا (Toyota)",
        "6T1" to "تويوتا (Toyota)",
        "4T1" to "تويوتا (Toyota)",
        "5TD" to "تويوتا (Toyota)",
        "SB1" to "تويوتا (Toyota)",
        "JTH" to "لكزس (Lexus)",
        "JTJ" to "لكزس (Lexus)",
        "JN1" to "نيسان (Nissan)",
        "JN8" to "نيسان (Nissan)",
        "1N4" to "نيسان (Nissan)",
        "5N1" to "نيسان (Nissan)",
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
        'A' to 2010, 'B' to 2011, 'C' to 2012, 'D' to 2013, 'E' to 2014,
        'F' to 2015, 'G' to 2016, 'H' to 2017, 'J' to 2018, 'K' to 2019,
        'L' to 2020, 'M' to 2021, 'N' to 2022, 'P' to 2023, 'R' to 2024,
        'S' to 2025, 'T' to 2026, 'V' to 2027, 'W' to 2028, 'X' to 2029,
        'Y' to 2030, '1' to 2031, '2' to 2032, '3' to 2033, '4' to 2034,
        '5' to 2035, '6' to 2036, '7' to 2037, '8' to 2038, '9' to 2039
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

                offline.copy(
                    make = mergedMake,
                    model = nhtsaModel,
                    modelYear = nhtsaYear.ifBlank { offline.modelYear },
                    engineSummary = engineParts.joinToString(" "),
                    bodyClass = bodyClass,
                    transmission = trans,
                    driveType = drive,
                    nhtsaMatchedModel = nhtsaMake.isNotBlank() && nhtsaModel.isNotBlank()
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            offline
        }
    }
}
