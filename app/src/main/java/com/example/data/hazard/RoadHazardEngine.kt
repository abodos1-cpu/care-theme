package com.example.data.hazard

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class GpsBreadCrumb(
    val latitude: Double,
    val longitude: Double,
    val headingDeg: Float?,
    val speedKmh: Int,
    val timestampMillis: Long
)

data class BackOffsetResolution(
    val latitude: Double,
    val longitude: Double,
    val headingDeg: Float?,
    val appliedOffsetMeters: Int
)

class RoadHazardEngine {

    private data class CooldownRecord(
        val firstAlertMillis: Long,
        val lastSeenMillis: Long,
        val alertRadiusMeters: Int,
        val audioPlayed: Boolean,
        val passedOrCleared: Boolean
    )

    private val lock = Any()
    private val breadCrumbs = ArrayDeque<GpsBreadCrumb>()
    private val lastDistanceByHazardId = mutableMapOf<String, Double>()
    private val cooldowns = mutableMapOf<String, CooldownRecord>()

    fun recordBreadCrumb(
        latitude: Double,
        longitude: Double,
        headingDeg: Float?,
        speedKmh: Int,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        if (!RoadHazardRepository.isValidCoordinate(latitude, longitude)) return
        synchronized(lock) {
            val safeHeading = headingDeg?.takeIf { it.isFinite() }?.let(::normalizeDegrees)
            val last = breadCrumbs.lastOrNull()
            if (last != null) {
                val movedM = distanceMeters(last.latitude, last.longitude, latitude, longitude)
                val dtMs = timestampMillis - last.timestampMillis
                if (movedM < 1.5 && dtMs < 700L) return
            }
            breadCrumbs.addLast(
                GpsBreadCrumb(
                    latitude = latitude,
                    longitude = longitude,
                    headingDeg = safeHeading,
                    speedKmh = speedKmh.coerceAtLeast(0),
                    timestampMillis = timestampMillis
                )
            )
            val cutoff = timestampMillis - BREADCRUMB_WINDOW_MS
            while (breadCrumbs.size > MAX_BREADCRUMBS ||
                (breadCrumbs.size > 2 && breadCrumbs.first().timestampMillis < cutoff)
            ) {
                breadCrumbs.removeFirst()
            }
        }
    }

    /**
     * Smart Back-Offset: when the driver taps Save 2-3 seconds after hitting a speed bump
     * or pothole, walks backward 25-40m along the last 10s GPS track buffer so the pin lands
     * directly on the true hazard spot.
     */
    fun resolveBackOffsetPoint(
        currentLat: Double,
        currentLon: Double,
        currentHeadingDeg: Float?,
        currentSpeedKmh: Int,
        backOffsetEnabled: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): BackOffsetResolution {
        val safeHeading = currentHeadingDeg?.takeIf { it.isFinite() }?.let(::normalizeDegrees)
        if (!backOffsetEnabled || currentSpeedKmh < MIN_SPEED_FOR_BACK_OFFSET_KMH) {
            return BackOffsetResolution(
                latitude = currentLat,
                longitude = currentLon,
                headingDeg = safeHeading,
                appliedOffsetMeters = 0
            )
        }

        val targetOffsetM = targetBackOffsetMeters(currentSpeedKmh)
        val trail = synchronized(lock) {
            val cutoff = nowMillis - BREADCRUMB_WINDOW_MS
            breadCrumbs.filter { it.timestampMillis >= cutoff }
        }

        if (trail.size >= 2) {
            var prevLat = currentLat
            var prevLon = currentLon
            var prevHeading = safeHeading
            var accumulated = 0.0

            for (i in trail.lastIndex downTo 0) {
                val sample = trail[i]
                val seg = distanceMeters(prevLat, prevLon, sample.latitude, sample.longitude)
                if (seg < 0.2) {
                    prevHeading = sample.headingDeg ?: prevHeading
                    continue
                }
                if (accumulated + seg >= targetOffsetM) {
                    val remaining = (targetOffsetM - accumulated).coerceIn(0.0, seg)
                    val fraction = (remaining / seg).coerceIn(0.0, 1.0)
                    val interpLat = prevLat + (sample.latitude - prevLat) * fraction
                    val interpLon = prevLon + (sample.longitude - prevLon) * fraction
                    val resolvedHeading = sample.headingDeg
                        ?: bearingDegrees(sample.latitude, sample.longitude, prevLat, prevLon)
                    return BackOffsetResolution(
                        latitude = interpLat,
                        longitude = interpLon,
                        headingDeg = resolvedHeading,
                        appliedOffsetMeters = targetOffsetM.roundToInt()
                    )
                }
                accumulated += seg
                prevLat = sample.latitude
                prevLon = sample.longitude
                prevHeading = sample.headingDeg ?: prevHeading
            }

            if (accumulated >= 8.0) {
                return BackOffsetResolution(
                    latitude = prevLat,
                    longitude = prevLon,
                    headingDeg = prevHeading,
                    appliedOffsetMeters = accumulated.roundToInt()
                )
            }
        }

        // Fallback if trail has only 1 sample yet: project backward along reverse bearing
        if (safeHeading != null) {
            val reverseBearing = normalizeDegrees(safeHeading + 180f)
            val (projLat, projLon) = projectPoint(currentLat, currentLon, reverseBearing, targetOffsetM)
            return BackOffsetResolution(
                latitude = projLat,
                longitude = projLon,
                headingDeg = safeHeading,
                appliedOffsetMeters = targetOffsetM.roundToInt()
            )
        }

        return BackOffsetResolution(
            latitude = currentLat,
            longitude = currentLon,
            headingDeg = safeHeading,
            appliedOffsetMeters = 0
        )
    }

    fun evaluateApproaching(
        hazards: List<RoadHazardEntity>,
        currentLat: Double,
        currentLon: Double,
        currentHeadingDeg: Float?,
        currentSpeedKmh: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): ActiveRoadHazardAlert? {
        if (hazards.isEmpty() || !RoadHazardRepository.isValidCoordinate(currentLat, currentLon)) {
            return null
        }

        val safeHeading = currentHeadingDeg?.takeIf { it.isFinite() }?.let(::normalizeDegrees)
        val alertRadiusM = adaptiveAlertRadiusMeters(currentSpeedKmh)
        val maxLateralM = if (currentSpeedKmh >= 80) MAX_LATERAL_HIGHWAY_M else MAX_LATERAL_CITY_M

        synchronized(lock) {
            // Release cooldowns only once the vehicle has genuinely moved far away AND cooldown window elapsed
            val hazardById = hazards.associateBy { it.id }
            val expiredIds = mutableListOf<String>()
            cooldowns.forEach { (id, record) ->
                val h = hazardById[id]
                if (h == null) {
                    expiredIds += id
                } else {
                    val dist = distanceMeters(currentLat, currentLon, h.latitude, h.longitude)
                    val farEnough = dist > (record.alertRadiusMeters + COOLDOWN_EXIT_MARGIN_M)
                    val timeElapsed = (nowMillis - record.firstAlertMillis) >= COOLDOWN_MIN_DURATION_MS
                    if (farEnough && timeElapsed) {
                        expiredIds += id
                    }
                }
            }
            expiredIds.forEach {
                cooldowns.remove(it)
                lastDistanceByHazardId.remove(it)
            }

            var bestCandidate: ActiveRoadHazardAlert? = null

            for (hazard in hazards) {
                val distM = distanceMeters(currentLat, currentLon, hazard.latitude, hazard.longitude)
                val prevDist = lastDistanceByHazardId[hazard.id]
                lastDistanceByHazardId[hazard.id] = distM

                val existingCooldown = cooldowns[hazard.id]

                // If we passed over the hazard (< 15m), lock it in passed/cleared cooldown so traffic jams never re-alert
                if (distM < PASSED_THRESHOLD_M) {
                    if (existingCooldown != null && !existingCooldown.passedOrCleared) {
                        cooldowns[hazard.id] = existingCooldown.copy(
                            lastSeenMillis = nowMillis,
                            passedOrCleared = true
                        )
                    }
                    continue
                }

                // Rule 4 (Cooldown): If already passed or cleared in this trip, skip until car leaves & returns later
                if (existingCooldown != null && existingCooldown.passedOrCleared) {
                    continue
                }

                // Rule 3 (Speed-adaptive alert distance)
                if (distM > alertRadiusM) {
                    continue
                }

                // Rule 1 (Heading / Bearing filter for directional highway hazards)
                if (!hazard.bothDirections && hazard.headingDeg != null && safeHeading != null) {
                    val headingDiff = angularDiffDegrees(safeHeading, hazard.headingDeg)
                    if (headingDiff > MAX_HEADING_DIFF_DEG) {
                        continue
                    }
                }

                // Rule 2 (Approaching & Ahead Check — rejects parallel streets and receding points)
                if (safeHeading != null) {
                    val bearingToHazard = bearingDegrees(currentLat, currentLon, hazard.latitude, hazard.longitude)
                    val forwardAngle = angularDiffDegrees(safeHeading, bearingToHazard)
                    if (forwardAngle > MAX_FORWARD_CONE_DEG) {
                        // Passed behind us
                        if (existingCooldown != null && forwardAngle > 105f) {
                            cooldowns[hazard.id] = existingCooldown.copy(
                                lastSeenMillis = nowMillis,
                                passedOrCleared = true
                            )
                        }
                        continue
                    }
                    val lateralOffsetM = distM * sin(Math.toRadians(forwardAngle.toDouble()))
                    if (lateralOffsetM > maxLateralM) {
                        continue
                    }
                }

                // Confirm distance is not increasing (allow 4m GPS jitter while braking/stopping at lights)
                if (prevDist != null && distM > prevDist + APPROACHING_JITTER_M) {
                    continue
                }

                // If completely stationary before ever entering alert, don't randomly alert while parked
                if (currentSpeedKmh < MIN_MOVING_SPEED_KMH && existingCooldown == null) {
                    continue
                }

                // Rule 5 (Speed-conditional radar severity)
                val radarSeverity = if (hazard.type == RoadHazardType.RADAR) {
                    val limit = hazard.radarSpeedLimitKmh
                    when {
                        limit == null -> RadarAlertSeverity.OVERSPEED_CRITICAL
                        currentSpeedKmh > limit -> RadarAlertSeverity.OVERSPEED_CRITICAL
                        else -> RadarAlertSeverity.CALM_VISUAL
                    }
                } else {
                    RadarAlertSeverity.NONE
                }

                val wantsAudio = when (radarSeverity) {
                    RadarAlertSeverity.CALM_VISUAL -> false
                    RadarAlertSeverity.OVERSPEED_CRITICAL -> true
                    RadarAlertSeverity.NONE -> true
                }

                val alreadyPlayedAudio = existingCooldown?.audioPlayed == true
                val shouldPlayAudioNow = wantsAudio && !alreadyPlayedAudio

                val candidate = ActiveRoadHazardAlert(
                    hazard = hazard,
                    distanceMeters = distM.roundToInt(),
                    alertRadiusMeters = alertRadiusM,
                    shouldPlayAudioNow = shouldPlayAudioNow,
                    radarSeverity = radarSeverity,
                    currentSpeedKmh = currentSpeedKmh
                )

                if (bestCandidate == null || candidate.distanceMeters < bestCandidate.distanceMeters) {
                    bestCandidate = candidate
                }
            }

            if (bestCandidate != null) {
                val id = bestCandidate.hazard.id
                val old = cooldowns[id]
                cooldowns[id] = CooldownRecord(
                    firstAlertMillis = old?.firstAlertMillis ?: nowMillis,
                    lastSeenMillis = nowMillis,
                    alertRadiusMeters = alertRadiusM,
                    audioPlayed = (old?.audioPlayed == true) || bestCandidate.shouldPlayAudioNow,
                    passedOrCleared = false
                )
            }

            return bestCandidate
        }
    }

    fun dismissAndCooldown(hazardId: String, nowMillis: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            val old = cooldowns[hazardId]
            cooldowns[hazardId] = CooldownRecord(
                firstAlertMillis = old?.firstAlertMillis ?: nowMillis,
                lastSeenMillis = nowMillis,
                alertRadiusMeters = old?.alertRadiusMeters ?: 200,
                audioPlayed = true,
                passedOrCleared = true
            )
        }
    }

    fun clearHazardState(hazardId: String) {
        synchronized(lock) {
            cooldowns.remove(hazardId)
            lastDistanceByHazardId.remove(hazardId)
        }
    }

    companion object {
        private const val EARTH_RADIUS_M = 6_371_000.0
        private const val BREADCRUMB_WINDOW_MS = 10_000L
        private const val MAX_BREADCRUMBS = 40
        private const val MIN_SPEED_FOR_BACK_OFFSET_KMH = 8
        private const val MIN_MOVING_SPEED_KMH = 4
        private const val PASSED_THRESHOLD_M = 15.0
        private const val APPROACHING_JITTER_M = 4.0
        private const val MAX_HEADING_DIFF_DEG = 55f
        private const val MAX_FORWARD_CONE_DEG = 45f
        private const val MAX_LATERAL_CITY_M = 28.0
        private const val MAX_LATERAL_HIGHWAY_M = 36.0
        private const val COOLDOWN_EXIT_MARGIN_M = 90.0
        private const val COOLDOWN_MIN_DURATION_MS = 90_000L

        fun targetBackOffsetMeters(speedKmh: Int): Double = when {
            speedKmh < 55 -> 25.0
            speedKmh < 90 -> 32.0
            else -> 40.0
        }

        fun adaptiveAlertRadiusMeters(speedKmh: Int): Int = when {
            speedKmh <= 50 -> 135
            speedKmh < 100 -> {
                val ratio = (speedKmh - 50) / 50.0
                (140.0 + ratio * 280.0).roundToInt()
            }
            speedKmh < 120 -> 450
            else -> 500
        }

        fun normalizeDegrees(deg: Float): Float = ((deg % 360f) + 360f) % 360f

        fun angularDiffDegrees(a: Float, b: Float): Float {
            val diff = abs(normalizeDegrees(a) - normalizeDegrees(b))
            return if (diff > 180f) 360f - diff else diff
        }

        fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val rLat1 = Math.toRadians(lat1)
            val rLat2 = Math.toRadians(lat2)
            val h = sin(dLat / 2.0) * sin(dLat / 2.0) +
                cos(rLat1) * cos(rLat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
            val c = 2.0 * asin(sqrt(h.coerceIn(0.0, 1.0)))
            return EARTH_RADIUS_M * c
        }

        fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
            val rLat1 = Math.toRadians(lat1)
            val rLat2 = Math.toRadians(lat2)
            val dLon = Math.toRadians(lon2 - lon1)
            val y = sin(dLon) * cos(rLat2)
            val x = cos(rLat1) * sin(rLat2) - sin(rLat1) * cos(rLat2) * cos(dLon)
            return normalizeDegrees(Math.toDegrees(atan2(y, x)).toFloat())
        }

        fun projectPoint(lat: Double, lon: Double, bearingDeg: Float, distanceM: Double): Pair<Double, Double> {
            val angDist = distanceM / EARTH_RADIUS_M
            val brng = Math.toRadians(bearingDeg.toDouble())
            val rLat1 = Math.toRadians(lat)
            val rLon1 = Math.toRadians(lon)

            val rLat2 = asin(
                (sin(rLat1) * cos(angDist) + cos(rLat1) * sin(angDist) * cos(brng)).coerceIn(-1.0, 1.0)
            )
            val rLon2 = rLon1 + atan2(
                sin(brng) * sin(angDist) * cos(rLat1),
                cos(angDist) - sin(rLat1) * sin(rLat2)
            )
            return Math.toDegrees(rLat2) to Math.toDegrees(rLon2)
        }
    }
}
