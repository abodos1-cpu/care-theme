package com.example.data.prayer

import com.example.data.telemetry.compassDirectionAr
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class PrayerId(val titleAr: String) {
    FAJR("الفجر"),
    SUNRISE("الشروق"),
    DHUHR("الظهر"),
    ASR("العصر"),
    MAGHRIB("المغرب"),
    ISHA("العشاء")
}

data class PrayerEntry(
    val id: PrayerId,
    val titleAr: String,
    val epochMillis: Long,
    val formattedTime: String,
    val periodAr: String,
    val isNext: Boolean = false
)

data class QiblaInfo(
    val bearingDeg: Float = 244f,
    val directionAr: String = "جنوب غرب",
    val distanceKm: Int = 870
)

data class PrayerTimesUiState(
    val locationNameAr: String = "الرياض",
    val entries: List<PrayerEntry> = emptyList(),
    val nextPrayer: PrayerEntry? = null,
    val remainingMinutes: Int = 0,
    val remainingTextAr: String = "--:--",
    val qibla: QiblaInfo = QiblaInfo(),
    val isRamadanIshaRule: Boolean = false,
    val isFromGps: Boolean = false,
    val methodNameAr: String = "أم القرى"
)

object PrayerTimesCalculator {
    // Official coordinates of the Holy Kaaba, Masjid al-Haram, Makkah
    private const val KAABA_LAT_DEG = 21.422487
    private const val KAABA_LON_DEG = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    fun timeZoneForPresetCity(cityId: String): TimeZone = when (cityId) {
        "riyadh", "jeddah", "dammam" -> TimeZone.getTimeZone("Asia/Riyadh")
        "kuwait" -> TimeZone.getTimeZone("Asia/Kuwait")
        "dubai" -> TimeZone.getTimeZone("Asia/Dubai")
        "cairo" -> TimeZone.getTimeZone("Africa/Cairo")
        else -> TimeZone.getDefault()
    }

    /**
     * Great-circle initial bearing from observer (latDeg, lonDeg) to the Kaaba in degrees [0, 360).
     */
    fun calculateQiblaBearingDeg(latDeg: Double, lonDeg: Double): Float {
        if (abs(latDeg - KAABA_LAT_DEG) < 1e-5 && abs(lonDeg - KAABA_LON_DEG) < 1e-5) {
            return 0f
        }
        val phiObs = Math.toRadians(latDeg)
        val phiKaaba = Math.toRadians(KAABA_LAT_DEG)
        val deltaLon = Math.toRadians(KAABA_LON_DEG - lonDeg)

        val y = sin(deltaLon)
        val x = cos(phiObs) * tan(phiKaaba) - sin(phiObs) * cos(deltaLon)
        val deg = Math.toDegrees(atan2(y, x))
        return (((deg % 360.0) + 360.0) % 360.0).toFloat()
    }

    fun calculateQiblaDistanceKm(latDeg: Double, lonDeg: Double): Int {
        val phi1 = Math.toRadians(latDeg)
        val phi2 = Math.toRadians(KAABA_LAT_DEG)
        val dPhi = Math.toRadians(KAABA_LAT_DEG - latDeg)
        val dLambda = Math.toRadians(KAABA_LON_DEG - lonDeg)
        val a = sin(dPhi / 2.0) * sin(dPhi / 2.0) +
            cos(phi1) * cos(phi2) * sin(dLambda / 2.0) * sin(dLambda / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return (EARTH_RADIUS_KM * c).roundToInt()
    }

    private val ramadanDayCache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    fun isUmmAlQuraRamadan(timeMillis: Long, timeZone: TimeZone): Boolean {
        val gregCal = Calendar.getInstance(timeZone).apply { timeInMillis = timeMillis }
        val key = "${gregCal.get(Calendar.YEAR)}-${gregCal.get(Calendar.MONTH) + 1}-${gregCal.get(Calendar.DAY_OF_MONTH)}|${timeZone.id}"
        ramadanDayCache[key]?.let { return it }
        val result = try {
            val icuCalendar = android.icu.util.IslamicCalendar(
                android.icu.util.TimeZone.getTimeZone(timeZone.id),
                android.icu.util.ULocale("ar@calendar=islamic-umalqura")
            )
            icuCalendar.timeInMillis = timeMillis
            icuCalendar.get(android.icu.util.Calendar.MONTH) == android.icu.util.IslamicCalendar.RAMADAN
        } catch (_: Throwable) {
            false
        }
        ramadanDayCache[key] = result
        return result
    }

    /**
     * Computes Umm al-Qura prayer times in whole minutes from local midnight [0..1439+]
     * using two-pass Jean Meeus solar ephemeris refinement:
     * - Fajr: -18.5° solar depression
     * - Sunrise / Maghrib: -0.8333° (apparent horizon + solar semi-diameter)
     * - Dhuhr: true solar transit (+0.5 min safety rounding)
     * - Asr: Shafi'i shadow factor 1 (arccot(1 + tan(|lat - decl|)))
     * - Isha: Maghrib + 90 minutes (+120 minutes during Ramadan per official Umm al-Qura rule)
     */
    fun calculateUmmAlQuraPrayerMinutes(
        year: Int,
        month: Int,
        day: Int,
        latDeg: Double,
        lonDeg: Double,
        tzOffsetHours: Double,
        isRamadan: Boolean = false
    ): Map<PrayerId, Int> {
        val jdMidnightLocal = julianDayZeroUtc(year, month, day) - tzOffsetHours / 24.0
        val latRad = Math.toRadians(latDeg.coerceIn(-65.0, 65.0))

        // Pass 1 around local solar noon
        val noonEph = solarEphemeris(jdMidnightLocal + 0.5)
        var dhuhrHours = 12.0 + tzOffsetHours - lonDeg / 15.0 - noonEph.eqTimeHours

        // Refine Dhuhr at its estimated UTC instant
        val dhuhrEph = solarEphemeris(jdMidnightLocal + dhuhrHours / 24.0)
        dhuhrHours = 12.0 + tzOffsetHours - lonDeg / 15.0 - dhuhrEph.eqTimeHours

        fun solveSunAngleHour(targetAltDeg: Double, initialHours: Double, afterNoon: Boolean): Double {
            var h = initialHours
            repeat(2) {
                val eph = solarEphemeris(jdMidnightLocal + h / 24.0)
                val localNoon = 12.0 + tzOffsetHours - lonDeg / 15.0 - eph.eqTimeHours
                val haHours = hourAngleHours(Math.toRadians(targetAltDeg), latRad, eph.declRad)
                h = if (afterNoon) localNoon + haHours else localNoon - haHours
            }
            return h
        }

        fun solveAsrHour(initialHours: Double): Double {
            var h = initialHours
            repeat(2) {
                val eph = solarEphemeris(jdMidnightLocal + h / 24.0)
                val localNoon = 12.0 + tzOffsetHours - lonDeg / 15.0 - eph.eqTimeHours
                val shadowAngleRad = atan(1.0 / (1.0 + tan(abs(latRad - eph.declRad))))
                val haHours = hourAngleHours(shadowAngleRad, latRad, eph.declRad)
                h = localNoon + haHours
            }
            return h
        }

        val fajrH = solveSunAngleHour(-18.5, (dhuhrHours - 6.0).coerceAtLeast(1.0), afterNoon = false)
        val sunriseH = solveSunAngleHour(-0.8333, (dhuhrHours - 5.0).coerceAtLeast(2.0), afterNoon = false)
        val asrH = solveAsrHour((dhuhrHours + 3.2).coerceAtMost(21.0))
        val maghribH = solveSunAngleHour(-0.8333, (dhuhrHours + 5.5).coerceAtMost(22.5), afterNoon = true)

        val fajrMin = (fajrH * 60.0).roundToInt()
        val sunriseMin = (sunriseH * 60.0).roundToInt()
        // Umm al-Qura Dhuhr adds a slight zenith precaution (+0.5 min)
        val dhuhrMin = (dhuhrHours * 60.0 + 0.5).roundToInt()
        val asrMin = (asrH * 60.0).roundToInt()
        val maghribMin = (maghribH * 60.0).roundToInt()
        val ishaOffsetMin = if (isRamadan) 120 else 90
        val ishaMin = maghribMin + ishaOffsetMin

        return mapOf(
            PrayerId.FAJR to fajrMin,
            PrayerId.SUNRISE to sunriseMin,
            PrayerId.DHUHR to dhuhrMin,
            PrayerId.ASR to asrMin,
            PrayerId.MAGHRIB to maghribMin,
            PrayerId.ISHA to ishaMin
        )
    }

    fun computePrayerTimesUiState(
        nowMillis: Long,
        latDeg: Double,
        lonDeg: Double,
        timeZone: TimeZone,
        locationNameAr: String,
        isFromGps: Boolean,
        isRamadanOverride: Boolean? = null
    ): PrayerTimesUiState {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val isRamadanToday = isRamadanOverride ?: isUmmAlQuraRamadan(nowMillis, timeZone)

        val todaySchedule = buildDayEntries(
            cal = cal,
            latDeg = latDeg,
            lonDeg = lonDeg,
            timeZone = timeZone,
            isRamadan = isRamadanToday
        )

        val nextToday = todaySchedule.firstOrNull { it.epochMillis > nowMillis }
        val (displayEntries, nextEntry) = if (nextToday != null) {
            todaySchedule.map { it.copy(isNext = it.id == nextToday.id) } to nextToday
        } else {
            // Past today's Isha -> compute tomorrow's Fajr for accurate countdown
            val tomorrowCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            val isRamadanTomorrow = isRamadanOverride ?: isUmmAlQuraRamadan(tomorrowCal.timeInMillis, timeZone)
            val tomorrowEntries = buildDayEntries(
                cal = tomorrowCal,
                latDeg = latDeg,
                lonDeg = lonDeg,
                timeZone = timeZone,
                isRamadan = isRamadanTomorrow
            )
            val tomorrowFajr = tomorrowEntries.first()
            val updatedToday = todaySchedule.map { it.copy(isNext = it.id == PrayerId.FAJR) }
            updatedToday to tomorrowFajr
        }

        val diffMillis = (nextEntry.epochMillis - nowMillis).coerceAtLeast(0L)
        val totalRemainingMinutes = ((diffMillis + 59_999L) / 60_000L).toInt().coerceAtLeast(0)
        val remHours = totalRemainingMinutes / 60
        val remMins = totalRemainingMinutes % 60
        val remainingTextAr = if (totalRemainingMinutes == 0) {
            "الآن"
        } else {
            String.format(Locale.US, "بعد %d:%02d", remHours, remMins)
        }

        val qiblaBearing = calculateQiblaBearingDeg(latDeg, lonDeg)
        val qiblaDistance = calculateQiblaDistanceKm(latDeg, lonDeg)
        val qiblaInfo = QiblaInfo(
            bearingDeg = qiblaBearing,
            directionAr = compassDirectionAr(qiblaBearing),
            distanceKm = qiblaDistance
        )

        return PrayerTimesUiState(
            locationNameAr = locationNameAr,
            entries = displayEntries,
            nextPrayer = nextEntry.copy(isNext = true),
            remainingMinutes = totalRemainingMinutes,
            remainingTextAr = remainingTextAr,
            qibla = qiblaInfo,
            isRamadanIshaRule = isRamadanToday,
            isFromGps = isFromGps
        )
    }

    private fun buildDayEntries(
        cal: Calendar,
        latDeg: Double,
        lonDeg: Double,
        timeZone: TimeZone,
        isRamadan: Boolean
    ): List<PrayerEntry> {
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)

        val dayMidday = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tzOffsetHours = timeZone.getOffset(dayMidday.timeInMillis) / 3_600_000.0

        val minuteMap = calculateUmmAlQuraPrayerMinutes(
            year = year,
            month = month,
            day = day,
            latDeg = latDeg,
            lonDeg = lonDeg,
            tzOffsetHours = tzOffsetHours,
            isRamadan = isRamadan
        )

        val dayStart = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        return PrayerId.entries.map { id ->
            val mins = minuteMap[id] ?: 0
            val entryCal = (dayStart.clone() as Calendar).apply {
                add(Calendar.MINUTE, mins)
            }
            val hour24 = entryCal.get(Calendar.HOUR_OF_DAY)
            val minute = entryCal.get(Calendar.MINUTE)
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            val periodAr = if (hour24 < 12) "ص" else "م"
            val formatted = String.format(Locale.US, "%d:%02d", hour12, minute)
            PrayerEntry(
                id = id,
                titleAr = id.titleAr,
                epochMillis = entryCal.timeInMillis,
                formattedTime = formatted,
                periodAr = periodAr
            )
        }
    }

    private data class SolarEphemeris(
        val declRad: Double,
        val eqTimeHours: Double
    )

    private fun solarEphemeris(jd: Double): SolarEphemeris {
        val d = jd - 2451545.0
        val gDeg = normalizeDegrees(357.529 + 0.98560028 * d)
        val qDeg = normalizeDegrees(280.459 + 0.98564736 * d)
        val gRad = Math.toRadians(gDeg)
        val lDeg = normalizeDegrees(qDeg + 1.915 * sin(gRad) + 0.020 * sin(2.0 * gRad))
        val lRad = Math.toRadians(lDeg)
        val eRad = Math.toRadians(23.439 - 0.00000036 * d)

        var raHours = Math.toDegrees(atan2(cos(eRad) * sin(lRad), cos(lRad))) / 15.0
        raHours = ((raHours % 24.0) + 24.0) % 24.0
        val declRad = asin(sin(eRad) * sin(lRad))
        var eqTimeHours = qDeg / 15.0 - raHours
        if (eqTimeHours > 12.0) eqTimeHours -= 24.0
        if (eqTimeHours < -12.0) eqTimeHours += 24.0
        return SolarEphemeris(declRad = declRad, eqTimeHours = eqTimeHours)
    }

    private fun hourAngleHours(targetAltRad: Double, latRad: Double, declRad: Double): Double {
        val denom = cos(latRad) * cos(declRad)
        if (abs(denom) < 1e-9) return 0.0
        val cosHa = ((sin(targetAltRad) - sin(latRad) * sin(declRad)) / denom).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cosHa)) / 15.0
    }

    private fun julianDayZeroUtc(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun normalizeDegrees(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0
}
