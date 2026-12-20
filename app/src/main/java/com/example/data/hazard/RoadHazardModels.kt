package com.example.data.hazard

import androidx.compose.runtime.Immutable

enum class RoadHazardType(
    val id: String,
    val labelAr: String,
    val voicePhraseAr: String,
    val mapSymbol: String,
    val mapColorHex: String,
    val isQuickPrimary: Boolean
) {
    SPEED_BUMP(
        id = "speed_bump",
        labelAr = "مطب قوي",
        voicePhraseAr = "انتبه، أمامك مطب قوي",
        mapSymbol = "▲",
        mapColorHex = "#F59E0B",
        isQuickPrimary = true
    ),
    POTHOLE(
        id = "pothole",
        labelAr = "حفرة / ردمية",
        voicePhraseAr = "انتبه، أمامك حفرة أو ردمية على الطريق",
        mapSymbol = "◉",
        mapColorHex = "#EA580C",
        isQuickPrimary = true
    ),
    RADAR(
        id = "radar",
        labelAr = "كاميرا / ساهر",
        voicePhraseAr = "انتبه، أمامك كاميرا ساهر",
        mapSymbol = "◎",
        mapColorHex = "#EF4444",
        isQuickPrimary = true
    ),
    CURVE_DANGER(
        id = "curve_danger",
        labelAr = "منعطف / خطر طريق",
        voicePhraseAr = "انتبه، أمامك منعطف أو خطر على الطريق",
        mapSymbol = "⚡",
        mapColorHex = "#E11D48",
        isQuickPrimary = true
    ),
    SAND_TRAP(
        id = "sand_trap",
        labelAr = "تغريز",
        voicePhraseAr = "انتبه، أمامك منطقة تغريز رملي",
        mapSymbol = "≈",
        mapColorHex = "#D97706",
        isQuickPrimary = false
    ),
    CAMELS(
        id = "camels",
        labelAr = "إبل / جمال",
        voicePhraseAr = "انتبه، منطقة عبور إبل أمامك",
        mapSymbol = "◈",
        mapColorHex = "#B45309",
        isQuickPrimary = false
    ),
    FLOOD(
        id = "flood",
        labelAr = "سيل / تجمع مياه",
        voicePhraseAr = "انتبه، أمامك تجمع مياه أو مجرى سيل",
        mapSymbol = "≋",
        mapColorHex = "#0284C7",
        isQuickPrimary = false
    ),
    CHECKPOINT(
        id = "checkpoint",
        labelAr = "نقطة تفتيش",
        voicePhraseAr = "انتبه، أمامك نقطة تفتيش",
        mapSymbol = "■",
        mapColorHex = "#2563EB",
        isQuickPrimary = false
    ),
    STEEP_SLOPE(
        id = "steep_slope",
        labelAr = "منحدر خطر",
        voicePhraseAr = "انتبه، أمامك منحدر خطر",
        mapSymbol = "▼",
        mapColorHex = "#9333EA",
        isQuickPrimary = false
    ),
    GENERAL_WARNING(
        id = "general_warning",
        labelAr = "نقطة تحذير",
        voicePhraseAr = "انتبه، أمامك نقطة تحذير مسجلة",
        mapSymbol = "!",
        mapColorHex = "#F59E0B",
        isQuickPrimary = false
    );

    companion object {
        val quickPrimaryTypes: List<RoadHazardType> = entries.filter { it.isQuickPrimary }

        fun fromId(raw: String?): RoadHazardType =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: GENERAL_WARNING
    }
}

@Immutable
data class RoadHazardEntity(
    val id: String,
    val typeId: String,
    val titleAr: String,
    val latitude: Double,
    val longitude: Double,
    val headingDeg: Float? = null,
    val bothDirections: Boolean = true,
    val radarSpeedLimitKmh: Int? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val hitCount: Int = 0
) {
    val type: RoadHazardType
        get() = RoadHazardType.fromId(typeId)

    val displayTitleAr: String
        get() = titleAr.trim().ifEmpty { type.labelAr }
}

enum class RadarAlertSeverity {
    NONE,
    CALM_VISUAL,
    OVERSPEED_CRITICAL
}

@Immutable
data class ActiveRoadHazardAlert(
    val hazard: RoadHazardEntity,
    val distanceMeters: Int,
    val alertRadiusMeters: Int,
    val shouldPlayAudioNow: Boolean,
    val radarSeverity: RadarAlertSeverity,
    val currentSpeedKmh: Int
) {
    val isCalmRadarOnly: Boolean
        get() = hazard.type == RoadHazardType.RADAR && radarSeverity == RadarAlertSeverity.CALM_VISUAL

    val isCriticalUrgent: Boolean
        get() = radarSeverity == RadarAlertSeverity.OVERSPEED_CRITICAL ||
            (hazard.type != RoadHazardType.RADAR && distanceMeters <= 160)

    val formattedDistanceAr: String
        get() = when {
            distanceMeters >= 1000 -> "${String.format(java.util.Locale.US, "%.1f", distanceMeters / 1000.0)} كم"
            else -> "${(distanceMeters / 10) * 10} م".let {
                if (distanceMeters < 15) "$distanceMeters م" else it
            }
        }
}

@Immutable
data class PendingQuickHazardCapture(
    val captureId: Long,
    val latitude: Double,
    val longitude: Double,
    val headingDeg: Float?,
    val speedKmh: Int,
    val defaultBothDirections: Boolean,
    val appliedBackOffsetMeters: Int,
    val capturedAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class RoadShockPromptState(
    val promptId: Long,
    val peakGForce: Float,
    val latitude: Double,
    val longitude: Double,
    val headingDeg: Float?,
    val speedKmh: Int,
    val appliedBackOffsetMeters: Int,
    val detectedAtMillis: Long = System.currentTimeMillis()
)
