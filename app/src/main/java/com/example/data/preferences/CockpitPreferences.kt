package com.example.data.preferences

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.compose.ui.graphics.lerp
import com.example.data.advisor.CustomDocumentReminder
import com.example.data.advisor.PrimaryDocumentType
import com.example.data.advisor.VehicleDocumentsEvaluator
import com.example.data.telemetry.ObdAdapterType
import com.example.data.telemetry.isValidObdWifiHost
import com.example.ui.theme.CockpitAccentPalette
import com.example.ui.theme.CockpitAccentTheme
import com.example.ui.theme.CockpitBackgroundScene
import com.example.ui.theme.CockpitUiStylePreset
import com.example.ui.theme.ReadyThemePreset
import com.example.ui.theme.ReadyThemePresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

private fun finiteFloat(value: Float, fallback: Float): Float =
    if (value.isFinite()) value else fallback

private fun finiteDouble(value: Double, fallback: Double): Double =
    if (value.isFinite()) value else fallback

private val Context.cockpitDataStore by preferencesDataStore(
    name = "haval_h9_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

enum class SpeedometerStyle(val id: String, val titleAr: String, val subtitleAr: String, val shortLabelAr: String) {
    CLASSIC_ANALOG("classic_analog", "كلاسيكي بعقرب", "عداد دائري تقليدي مع RPM", "كلاسيكي"),
    DIGITAL_SPORT("digital_sport", "رقمي رياضي", "قوس مضيء وأرقام عريضة", "رقمي"),
    MINIMAL_HUD("minimal_hud", "بسيط مريح للعين", "عرض ليلي هادئ بدون تشتيت", "بسيط"),
    CYBER_TURBINE("cyber_turbine", "توربيني مستقبلي", "شفرات توربينية وحلقات مزدوجة", "توربيني"),
    STEALTH_HUD("stealth_hud", "HUD طيران ليلي", "خطوط طيران وتوجيه فائق الوضوح", "طيران"),
    GT_TWIN_RING("gt_twin_ring", "GT سباق مزدوج", "حلقتان للسرعة وعزم المحرك", "GT"),
    CHRONO_GOLD("chrono_gold", "كرونو فاخر", "مؤشر ساعات ميكانيكية فخمة", "كرونو"),
    NEON_ARC_PRO("neon_arc_pro", "نيون أرك برو", "أقواس متوهجة ثلاثية الطبقات", "نيون"),
    OFFROAD_4X4("offroad_4x4", "دفع رباعي H9", "بوصلة طرق وعرة وإطار مدرع", "4x4"),
    LINEAR_HORIZON("linear_horizon", "أفقي حديث", "مسار سرعة عريض سريع القراءة", "أفقي"),
    VECTOR_HEX("vector_hex", "سداسي تكنولوجي", "إطار سداسي هندسي وإضاءة مركزة", "سداسي"),
    RPM_SHIFT_PRO("rpm_shift_pro", "تبديل السرعات برو", "مؤشرات تصاعدية للسرعة والضغط", "برو"),
    RETRO_APEX("retro_apex", "كلاسيكي ريترو", "لمسة عدادات الثمانينات الرياضية", "ريترو"),
    APEX_CARBON_GT("apex_carbon_gt", "GT كاربون سبورت", "إطار سباقي مزدوج وأقواس عالية التباين", "كاربون GT"),
    F1_TELEMETRY_ARC("f1_telemetry_arc", "فورمولا F1 تليمترية", "مؤشر تبديل أيرو وشريط سباق احترافي", "فورمولا F1"),
    TWIN_TURBINE_SPORT("twin_turbine_sport", "توربو مزدوج سبورت", "حلقات توربو متقابلة وعقرب سباق حاد", "توربو سبورت"),
    TRACK_TACH_RS("track_tach_rs", "تراك RS حلبات", "عداد تاكوميتر رياضي مع منطقة الخطر الحمراء", "تراك RS"),
    HYPER_JET_HUD("hyper_jet_hud", "هايبر جيت رياضي", "أجنحة سرعة ديناميكية ومؤشرات هجومية", "هايبر جيت");

    companion object {
        fun fromId(id: String): SpeedometerStyle =
            entries.firstOrNull { it.id == id } ?: CLASSIC_ANALOG
    }
}

enum class SpeedometerSize(val id: String, val labelAr: String, val scale: Float) {
    SMALL("small", "صغير", 0.84f),
    MEDIUM("medium", "متوسط", 1.0f),
    LARGE("large", "كبير", 1.24f);

    companion object {
        fun fromId(id: String): SpeedometerSize =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class TirePressureUnit(val id: String, val label: String) {
    PSI("PSI", "PSI"),
    BAR("BAR", "BAR");

    companion object {
        fun fromId(id: String): TirePressureUnit =
            entries.firstOrNull { it.id == id } ?: PSI
    }
}

enum class ScreenDimensionMode(val id: String, val titleAr: String, val subtitleAr: String) {
    AUTO("auto", "تلقائي (جميع الشاشات)", "يتكيف آلياً مع عرض وارتفاع أي شاشة"),
    COMPACT("compact", "مضغوط / طولي", "مناسب للشاشات الصغيرة والعمودية"),
    WIDE("wide", "أفقي قياسي", "تقسيم أفقي متوازن لشاشات السيارات"),
    ULTRAWIDE("ultrawide", "عريض كبير", "توزيع موسع للشاشات العريضة 12.3+ بوصة");

    companion object {
        fun fromId(id: String): ScreenDimensionMode =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class HudBackgroundStyle(val id: String, val labelAr: String, val swatchColor: Color) {
    THEME_HARMONY("theme_harmony", "متناغم مع الثيم", Color(0xFF1A2433)),
    OBSIDIAN_GLASS("obsidian_glass", "زجاجي داكن", Color(0xFF0A0F18)),
    MIDNIGHT_BLUE("midnight_blue", "أزرق ليلي", Color(0xFF0B1C33)),
    WARM_AMBER("warm_amber", "عنبر دافئ", Color(0xFF24170B)),
    EMERALD_TINT("emerald_tint", "زمردي هادئ", Color(0xFF09211B)),
    PURE_CLEAR("pure_clear", "شفاف صافي", Color(0xFF000000));

    companion object {
        fun fromId(id: String): HudBackgroundStyle =
            entries.firstOrNull { it.id == id } ?: THEME_HARMONY
    }
}

enum class TopIconsAlignment(val id: String, val labelAr: String) {
    AUTO("auto", "تلقائي"),
    LEFT("left", "يسار"),
    CENTER("center", "منتصف"),
    RIGHT("right", "يمين");

    companion object {
        fun fromId(id: String): TopIconsAlignment =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class CockpitFontFamilyPreset(val id: String, val labelAr: String) {
    CAIRO("cairo", "القاهرة (Cairo)"),
    TAJAWAL("tajawal", "تجوال (Tajawal)"),
    ALMARAI("almarai", "المراعي (Almarai)"),
    READEX("readex", "ريدكس (Readex Pro)");

    companion object {
        fun fromId(id: String): CockpitFontFamilyPreset =
            entries.firstOrNull { it.id == id } ?: CAIRO
    }
}

enum class CockpitTextColorPreset(val id: String, val labelAr: String, val swatchColor: Color) {
    THEME_HARMONY("theme_harmony", "متناغم مع الثيم", Color(0xFFE5B84B)),
    PURE_WHITE("pure_white", "أبيض ناصع", Color(0xFFFFFFFF)),
    WARM_GOLD("warm_gold", "ذهبي دافئ", Color(0xFFFDE68A)),
    ICE_CYAN("ice_cyan", "أزرق ثلجي", Color(0xFFBAE6FD)),
    MINT_LIGHT("mint_light", "أخضر هادئ", Color(0xFFA7F3D0)),
    SOFT_ROSE("soft_rose", "وردي فاتح", Color(0xFFFECDD3));

    companion object {
        fun fromId(id: String): CockpitTextColorPreset =
            entries.firstOrNull { it.id == id } ?: THEME_HARMONY
    }
}

enum class SpeedometerBarColorPreset(val id: String, val labelAr: String, val swatchColor: Color) {
    THEME_AUTO("theme_auto", "حسب الثيم", Color(0xFFE5B84B)),
    ROYAL_GOLD("royal_gold", "ذهبي ملكي", Color(0xFFE5B84B)),
    NEON_CYAN("neon_cyan", "سماوي نيون", Color(0xFF38BDF8)),
    SPORT_RED("sport_red", "أحمر رياضي", Color(0xFFEF4444)),
    EMERALD("emerald", "أخضر زمردي", Color(0xFF10B981)),
    TURBO_ORANGE("turbo_orange", "برتقالي تيربو", Color(0xFFF97316)),
    ICE_WHITE("ice_white", "أبيض ثلجي", Color(0xFFF8FAFC)),
    ROYAL_PURPLE("royal_purple", "بنفسجي ملكي", Color(0xFFA855F7));

    fun resolveColor(themeAccent: Color): Color =
        if (this == THEME_AUTO) themeAccent else swatchColor

    companion object {
        fun fromId(id: String): SpeedometerBarColorPreset =
            entries.firstOrNull { it.id == id } ?: THEME_AUTO
    }
}

enum class WeatherIconStyle(val id: String, val titleAr: String, val subtitleAr: String) {
    VOLUMETRIC_3D("volumetric_3d", "مجسم 3D ذهبي", "شمس وسحب بارزة ثلاثية الأبعاد بوهج ذهبي"),
    MINIMAL_BORDERLESS("minimal_borderless", "مينيمال مضيء", "أيقونة وحرارة صافية عائمة بدون صندوق أو حدود"),
    MOTORSPORT_RADAR("motorsport_radar", "رادار رياضي", "حلقة اتجاه الرياح وعداد حرارة رقمي"),
    FROSTED_NEON_CAPSULE("frosted_neon_capsule", "كبسولة زجاجية", "إطار زجاجي داكن متوهج بإضاءة الطقس");

    companion object {
        fun fromId(id: String): WeatherIconStyle =
            entries.firstOrNull { it.id == id } ?: VOLUMETRIC_3D
    }
}

enum class WeatherScreenEffectStyle(val id: String, val titleAr: String, val subtitleAr: String) {
    DYNAMIC_AUTO("dynamic_auto", "تلقائي حسب الجو", "يتحول تلقائياً للمطر أو الغيوم أو الغبار أو الصحو"),
    NEON_RAIN_GLASS("neon_rain_glass", "مطر وقطرات زجاجية", "خيوط مطر متساقطة ولمعان قطرات على الزجاج"),
    VOLUMETRIC_CLOUDS("volumetric_clouds", "غيوم وضباب متحرك", "طبقات سحب ناعمة وضباب يتحرك في أعلى الشاشة"),
    DESERT_DUST_STORM("desert_dust_storm", "غبار وعاصفة رملية", "ذرات غبار ذهبية وتيارات رياح صحراوية متحركة"),
    MINIMAL_EDGE_AURA("minimal_edge_aura", "هالة حواف الشاشة", "مؤثرات خفيفة عند الأطراف لإبقاء السيارة واضحة"),
    OFF("off", "إيقاف المؤثرات", "إيقاف مؤثرات الطقس على الشاشة");

    companion object {
        fun fromId(id: String): WeatherScreenEffectStyle =
            entries.firstOrNull { it.id == id } ?: DYNAMIC_AUTO
    }
}

enum class WeatherEffectPreviewMode(
    val id: String,
    val labelAr: String,
    val overrideWeatherCode: Int?,
    val overrideWindKmh: Int?,
    val overrideConditionAr: String?
) {
    LIVE_AUTO("live_auto", "تلقائي (الطقس الحقيقي)", null, null, null),
    RAIN("rain", "مطر", 63, 22, "أمطار متوسطة"),
    THUNDERSTORM("storm", "عاصفة رعدية", 95, 34, "عاصفة رعدية"),
    CLOUDY("cloudy", "غيوم", 3, 16, "غائم"),
    DUST_SAND("dust", "غبار وعاصفة رملية", 45, 42, "غبار نشط"),
    CLEAR_SUN("clear", "صحو مشمس", 0, 10, "سماء صافية");

    companion object {
        fun fromId(id: String): WeatherEffectPreviewMode =
            entries.firstOrNull { it.id == id } ?: LIVE_AUTO
    }
}

fun resolveHudGlassColor(
    style: HudBackgroundStyle,
    accent: CockpitAccentTheme,
    alpha: Float
): Color {
    val safeAlpha = finiteFloat(alpha, 0.28f).coerceIn(0.03f, 0.92f)
    val base = when (style) {
        HudBackgroundStyle.THEME_HARMONY -> lerp(Color(0xFF070C14), accent.primary, 0.16f)
        else -> style.swatchColor
    }
    return base.copy(alpha = safeAlpha)
}

fun resolveHudGlassColor(
    style: HudBackgroundStyle,
    accent: CockpitAccentPalette,
    alpha: Float
): Color {
    val safeAlpha = finiteFloat(alpha, 0.28f).coerceIn(0.03f, 0.92f)
    val base = when (style) {
        HudBackgroundStyle.THEME_HARMONY -> lerp(Color(0xFF070C14), accent.primary, 0.16f)
        else -> style.swatchColor
    }
    return base.copy(alpha = safeAlpha)
}

data class TabColorConfig(
    val apps: Color = Color(0xFF38BDF8),
    val navigation: Color = Color(0xFFF59E0B),
    val media: Color = Color(0xFFFB923C),
    val maintenance: Color = Color(0xFFE5B84B),
    val vehicle: Color = Color(0xFFE5B84B),
    val customize: Color = Color(0xFFCBD5E1),
    val phone: Color = Color(0xFF34D399)
) {
    fun colorForRoute(route: String): Color = when (route) {
        "apps" -> apps
        "navigation" -> navigation
        "media" -> media
        "maintenance" -> maintenance
        "vehicle" -> vehicle
        "customize" -> customize
        "phone" -> phone
        else -> apps
    }
}

val DEFAULT_DOCK_TABS_ORDER = listOf(
    "apps",
    "navigation",
    "media",
    "maintenance",
    "vehicle",
    "customize",
    "phone"
)

val DEFAULT_HOME_BOTTOM_TILES_ORDER = listOf(
    "tile_engine_temp",
    "tile_gearbox_temp",
    "tile_tire_pressure",
    "trip_meter",
    "tile_maintenance"
)

val DEFAULT_HOME_MIDDLE_WIDGETS_ORDER = listOf(
    "vehicle_hero",
    "weather_widget",
    "prayer_qibla",
    "speedometer",
    "vehicle_badge",
    "themes_4k",
    "smart_advisor",
    "road_hazard_quick"
)

val DEFAULT_TOP_BAR_ICONS_ORDER = listOf(
    "layout_editor",
    "dimensions",
    "compass",
    "connectivity",
    "mini_map"
)

fun clampMiniMapWidthFraction(value: Float): Float =
    finiteFloat(value, 0.50f).coerceIn(0.32f, 0.96f)
fun clampMiniMapHeightFraction(value: Float): Float =
    finiteFloat(value, 0.78f).coerceIn(0.40f, 0.92f)
fun clampBarIconScale(value: Float): Float =
    finiteFloat(value, 1.08f).coerceIn(0.75f, 1.45f)
fun maxScaleForMiddleWidget(widgetKey: String): Float = when (widgetKey) {
    "speedometer", "vehicle_hero" -> 5.00f
    else -> 2.80f
}

fun clampMiddleWidgetScale(value: Float, widgetKey: String? = null): Float =
    finiteFloat(value, 1.0f).coerceIn(
        0.40f,
        if (widgetKey.isNullOrEmpty()) 5.00f else maxScaleForMiddleWidget(widgetKey)
    )
fun clampFreeWidgetOffsetFrac(value: Float): Float =
    finiteFloat(value, 0.50f).coerceIn(-0.65f, 1.65f)

fun resolveDefaultMiddleWidgetPosition(widgetKey: String, isWide: Boolean): Pair<Float, Float> {
    return if (isWide) {
        when (widgetKey) {
            "vehicle_badge" -> 0.11f to 0.08f
            "themes_4k" -> 0.10f to 0.25f
            "smart_advisor" -> 0.10f to 0.40f
            "road_hazard_quick" -> 0.10f to 0.54f
            "weather_widget" -> 0.46f to 0.16f
            "vehicle_hero" -> 0.45f to 0.60f
            "speedometer" -> 0.83f to 0.50f
            "prayer_qibla" -> 0.13f to 0.68f
            else -> 0.50f to 0.50f
        }
    } else {
        when (widgetKey) {
            "vehicle_badge" -> 0.21f to 0.06f
            "themes_4k" -> 0.19f to 0.16f
            "smart_advisor" -> 0.19f to 0.26f
            "road_hazard_quick" -> 0.19f to 0.36f
            "weather_widget" -> 0.68f to 0.11f
            "vehicle_hero" -> 0.50f to 0.46f
            "prayer_qibla" -> 0.25f to 0.81f
            "speedometer" -> 0.76f to 0.81f
            else -> 0.50f to 0.50f
        }
    }
}

fun bringKeyToEnd(currentList: List<String>, defaults: List<String>, key: String): List<String> {
    val current = normalizeOrderedKeys(currentList, defaults).toMutableList()
    if (key in current && current.lastOrNull() != key) {
        current.remove(key)
        current.add(key)
    }
    return current
}

fun normalizeOrderedKeys(rawList: List<String>, defaults: List<String>): List<String> {
    val parsed = rawList.filter { it in defaults }.distinct()
    return parsed + defaults.filterNot { it in parsed }
}

fun moveOrderedKey(currentList: List<String>, defaults: List<String>, key: String, delta: Int): List<String> {
    val current = normalizeOrderedKeys(currentList, defaults).toMutableList()
    val idx = current.indexOf(key)
    if (idx == -1) return current
    val targetIdx = (idx + delta).coerceIn(0, current.lastIndex)
    if (idx != targetIdx) {
        val item = current.removeAt(idx)
        current.add(targetIdx, item)
    }
    return current
}

fun swapOrderedKeys(currentList: List<String>, defaults: List<String>, keyA: String, keyB: String): List<String> {
    val current = normalizeOrderedKeys(currentList, defaults).toMutableList()
    if (keyA == keyB) return current
    val idxA = current.indexOf(keyA)
    val idxB = current.indexOf(keyB)
    if (idxA != -1 && idxB != -1) {
        current[idxA] = keyB
        current[idxB] = keyA
    }
    return current
}

const val NAV_APP_BUILTIN_MAP = "__builtin_map__"
const val DOCK_APP_KEY_PREFIX = "app:"
private val VALID_DOCK_PACKAGE_REGEX = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")

fun isDockAppShortcutKey(key: String): Boolean = key.startsWith(DOCK_APP_KEY_PREFIX)

fun isValidDockAppPackage(packageName: String): Boolean {
    val clean = packageName.trim()
    return clean.length in 3..128 &&
        ',' !in clean &&
        ':' !in clean &&
        VALID_DOCK_PACKAGE_REGEX.matches(clean)
}

fun dockAppKey(packageName: String): String? {
    val clean = packageName.trim()
    return if (isValidDockAppPackage(clean)) "$DOCK_APP_KEY_PREFIX$clean" else null
}

fun parseDockAppPackage(key: String): String? {
    if (!isDockAppShortcutKey(key)) return null
    val pkg = key.removePrefix(DOCK_APP_KEY_PREFIX).trim()
    return pkg.takeIf { isValidDockAppPackage(it) }
}

fun isValidDockEntryKey(key: String): Boolean =
    key in DEFAULT_DOCK_TABS_ORDER || parseDockAppPackage(key) != null

fun normalizeDockKeys(rawKeys: List<String>): List<String> =
    rawKeys.map { it.trim() }
        .filter { isValidDockEntryKey(it) }
        .distinct()

fun moveDockKeyToIndex(currentList: List<String>, key: String, targetIndex: Int): List<String> {
    val current = normalizeDockKeys(currentList).toMutableList()
    val idx = current.indexOf(key)
    if (idx == -1) return current
    val safeTarget = targetIndex.coerceIn(0, current.lastIndex)
    if (idx != safeTarget) {
        val item = current.removeAt(idx)
        current.add(safeTarget, item)
    }
    return current
}

fun swapDockKeys(currentList: List<String>, keyA: String, keyB: String): List<String> {
    val current = normalizeDockKeys(currentList).toMutableList()
    if (keyA == keyB) return current
    val idxA = current.indexOf(keyA)
    val idxB = current.indexOf(keyB)
    if (idxA != -1 && idxB != -1) {
        current[idxA] = keyB
        current[idxB] = keyA
    }
    return current
}

data class CockpitSettings(
    val odometerKm: Double = 42_500.0,
    val tripKm: Double = 148.4,
    val tripBKm: Double = 36.2,
    val tripElapsedSeconds: Long = 0L,
    val tripCustomScale: Float = 1.0f,
    val backgroundScene: CockpitBackgroundScene = CockpitBackgroundScene.SANDS,
    val uiStylePreset: CockpitUiStylePreset = CockpitUiStylePreset.CLASSIC_GOLD_PILL,
    val accentTheme: CockpitAccentTheme = CockpitAccentTheme.LUXURY_GOLD,
    val tabColors: TabColorConfig = TabColorConfig(),
    val speedometerStyle: SpeedometerStyle = SpeedometerStyle.CLASSIC_ANALOG,
    val speedometerSize: SpeedometerSize = SpeedometerSize.MEDIUM,
    val speedometerBarColorPreset: SpeedometerBarColorPreset = SpeedometerBarColorPreset.THEME_AUTO,
    val eyeComfortLevel: Float = 0.08f,
    val selectedCityId: String = "riyadh",
    val tirePressureUnit: TirePressureUnit = TirePressureUnit.PSI,
    val speedLimitKmh: Int = 80,
    val screenDimensionMode: ScreenDimensionMode = ScreenDimensionMode.AUTO,
    val autoUiScale: Boolean = true,
    val manualUiScale: Float = 1.0f,
    val carSplitRatio: Float = 0.50f,
    val screenMarginDp: Int = 0,
    val leftDockSafePaddingDp: Int = 0,
    val vehicleName: String = "ثيم سيارتك الذكي",
    val speedometerCustomScale: Float = 1.18f,
    val hudBackgroundStyle: HudBackgroundStyle = HudBackgroundStyle.THEME_HARMONY,
    val hudBackgroundAlpha: Float = 0.28f,
    val tabBackgroundAlpha: Float = 0.34f,
    val compassCustomScale: Float = 1.0f,
    val visibleDockTabs: List<String> = DEFAULT_DOCK_TABS_ORDER,
    val homeBottomTilesOrder: List<String> = DEFAULT_HOME_BOTTOM_TILES_ORDER,
    val homeMiddleWidgetsOrder: List<String> = DEFAULT_HOME_MIDDLE_WIDGETS_ORDER,
    val middleWidgetPositions: Map<String, Pair<Float, Float>> = emptyMap(),
    val topBarIconsOrder: List<String> = DEFAULT_TOP_BAR_ICONS_ORDER,
    val showHomeVehicleHero: Boolean = true,
    val showHomeSpeedometer: Boolean = true,
    val showHomePrayerWidget: Boolean = true,
    val showHomeWeatherWidget: Boolean = true,
    val showHomeVehicleBadge: Boolean = true,
    val showHomeThemesShortcut: Boolean = true,
    val showHomeSmartAdvisor: Boolean = true,
    val showHomeRoadHazardButton: Boolean = true,
    val showHomeTripMeter: Boolean = true,
    val homeCarScale: Float = 1.04f,
    val homePrayerScale: Float = 0.88f,
    val homeWeatherScale: Float = 1.0f,
    val homeVehicleBadgeScale: Float = 1.0f,
    val homeThemesShortcutScale: Float = 1.0f,
    val homeSmartAdvisorScale: Float = 0.90f,
    val homeRoadHazardScale: Float = 0.90f,
    val showTileEngineTemp: Boolean = true,
    val showTileGearboxTemp: Boolean = true,
    val showTileTirePressure: Boolean = true,
    val showTileMaintenance: Boolean = true,
    val showTileNavigation: Boolean = false,
    val showTopLayoutEditor: Boolean = true,
    val showTopCompass: Boolean = true,
    val showTopWeather: Boolean = true,
    val showTopDimensions: Boolean = true,
    val showTopConnectivity: Boolean = true,
    val showTopMiniMap: Boolean = true,
    val gpsAutoSpeedLimit: Boolean = true,
    val speedAlertSoundEnabled: Boolean = true,
    val topBarAutoMode: Boolean = true,
    val topBarIconsAlignment: TopIconsAlignment = TopIconsAlignment.LEFT,
    val topBarIconsScale: Float = 1.08f,
    val middleBarIconsScale: Float = 1.10f,
    val bottomBarIconsScale: Float = 1.12f,
    val fontFamilyPreset: CockpitFontFamilyPreset = CockpitFontFamilyPreset.CAIRO,
    val fontScaleMultiplier: Float = 1.12f,
    val boldTextEnabled: Boolean = true,
    val fontColorPreset: CockpitTextColorPreset = CockpitTextColorPreset.THEME_HARMONY,
    val obdAutoConnect: Boolean = true,
    val obdAdapterType: ObdAdapterType = ObdAdapterType.AUTO_SMART,
    val obdPreferredDeviceName: String = "",
    val obdPreferredDeviceAddress: String = "",
    val obdWifiHost: String = "192.168.0.10",
    val obdWifiPort: Int = 35000,
    val miniMapWidthFraction: Float = 0.50f,
    val miniMapHeightFraction: Float = 0.78f,
    val miniMapAutoLaunchGoogleMaps: Boolean = false,
    val tripBackgroundTrackingEnabled: Boolean = true,
    val engineTempWarningC: Int = 105,
    val gearboxTempWarningC: Int = 105,
    val tirePressureAlertPsi: Int = 25,
    val carYawDeg: Float = 135f,
    val carPitchDeg: Float = 0f,
    val customAccentColorArgb: Long? = null,
    val topIconsColorArgb: Long? = null,
    val middleIconsColorArgb: Long? = null,
    val bottomBarUnifiedColorArgb: Long? = null,
    val preferredPhoneAppPackage: String = "",
    val preferredNavigationAppPackage: String = "",
    val selectedVehicleBrandId: String = "haval",
    val selectedVehicleModelId: String = "haval_h9_2022",
    val selectedVehicleVariantAr: String = "بلاك إيديشن",
    val selectedVehicleColorId: String = "black",
    val weatherIconStyle: WeatherIconStyle = WeatherIconStyle.VOLUMETRIC_3D,
    val weatherScreenEffectStyle: WeatherScreenEffectStyle = WeatherScreenEffectStyle.DYNAMIC_AUTO,
    val weatherEffectPreviewMode: WeatherEffectPreviewMode = WeatherEffectPreviewMode.LIVE_AUTO,
    val activatedDeviceId: String = "",
    val activationProofDigest: String = "",
    val activationCertDigest: String = "",
    val failedActivationAttempts: Int = 0,
    val activationLockoutUntilMillis: Long = 0L,
    val cloudLicenseUid: String = "",
    val cloudLicenseEmail: String = "",
    val lastCloudVerifiedMillis: Long = 0L,
    val cloudLicenseStatus: String = "",
    val vehicleVin: String = "",
    val vehicleVinMake: String = "",
    val vehicleVinModel: String = "",
    val vehicleVinYear: String = "",
    val vehicleVinEngine: String = "",
    val vehicleVinVerifiedByObd: Boolean = false,
    val vinPromptInitialShown: Boolean = false,
    val vinLastReminderDayKey: String = "",
    val smartAdvisorCachedReportJson: String = "",
    val roadHazardAlertsEnabled: Boolean = true,
    val roadHazardVoiceEnabled: Boolean = true,
    val roadHazardBackOffsetEnabled: Boolean = true,
    val roadHazardShockDetectionEnabled: Boolean = false,
    val onboardingTourCompleted: Boolean = false,
    val interactiveHelpModeEnabled: Boolean = false,
    val istimaraExpiryDate: String = "",
    val insuranceExpiryDate: String = "",
    val licenseExpiryDate: String = "",
    val customDocumentRemindersJson: String = ""
)

class CockpitPreferencesRepository(private val context: Context) {

    private suspend inline fun updatePrefs(crossinline block: (MutablePreferences) -> Unit) {
        withContext(NonCancellable + Dispatchers.IO) {
            context.cockpitDataStore.edit { prefs -> block(prefs) }
        }
    }
    private object Keys {
        val ODOMETER_KM = doublePreferencesKey("odometer_km")
        val TRIP_KM = doublePreferencesKey("trip_km")
        val BACKGROUND_SCENE = stringPreferencesKey("background_scene")
        val UI_STYLE_PRESET = stringPreferencesKey("ui_style_preset")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val TAB_COLOR_APPS = longPreferencesKey("tab_color_apps")
        val TAB_COLOR_MAINT = longPreferencesKey("tab_color_maint")
        val TAB_COLOR_NAV = longPreferencesKey("tab_color_nav")
        val TAB_COLOR_MEDIA = longPreferencesKey("tab_color_media")
        val TAB_COLOR_VEHICLE = longPreferencesKey("tab_color_vehicle")
        val TAB_COLOR_CUSTOM = longPreferencesKey("tab_color_custom")
        val TAB_COLOR_PHONE = longPreferencesKey("tab_color_phone")
        val PHONE_TAB_MIGRATED = booleanPreferencesKey("phone_tab_migrated")
        val SPEEDOMETER_STYLE = stringPreferencesKey("speedometer_style")
        val SPEEDOMETER_SIZE = stringPreferencesKey("speedometer_size")
        val EYE_COMFORT_LEVEL = floatPreferencesKey("eye_comfort_level")
        val SELECTED_CITY_ID = stringPreferencesKey("selected_city_id")
        val TIRE_PRESSURE_UNIT = stringPreferencesKey("tire_pressure_unit")
        val SPEED_LIMIT_KMH = intPreferencesKey("speed_limit_kmh")
        val SCREEN_DIMENSION_MODE = stringPreferencesKey("screen_dimension_mode")
        val AUTO_UI_SCALE = booleanPreferencesKey("auto_ui_scale")
        val MANUAL_UI_SCALE = floatPreferencesKey("manual_ui_scale")
        val CAR_SPLIT_RATIO = floatPreferencesKey("car_split_ratio")
        val SCREEN_MARGIN_DP = intPreferencesKey("screen_margin_dp")
        val LEFT_DOCK_SAFE_PADDING_DP = intPreferencesKey("left_dock_safe_padding_dp")
        val VEHICLE_NAME = stringPreferencesKey("vehicle_name")
        val SPEEDOMETER_CUSTOM_SCALE = floatPreferencesKey("speedometer_custom_scale")
        val HUD_BG_STYLE = stringPreferencesKey("hud_bg_style")
        val HUD_BG_ALPHA = floatPreferencesKey("hud_bg_alpha")
        val TAB_BG_ALPHA = floatPreferencesKey("tab_bg_alpha")
        val COMPASS_CUSTOM_SCALE = floatPreferencesKey("compass_custom_scale")
        val TRIP_B_KM = doublePreferencesKey("trip_b_km")
        val TRIP_ELAPSED_SECONDS = longPreferencesKey("trip_elapsed_seconds")
        val TRIP_CUSTOM_SCALE = floatPreferencesKey("trip_custom_scale")
        val SPEEDOMETER_BAR_COLOR = stringPreferencesKey("speedometer_bar_color")
        val VISIBLE_DOCK_TABS = stringPreferencesKey("visible_dock_tabs")
        val HOME_BOTTOM_TILES_ORDER = stringPreferencesKey("home_bottom_tiles_order")
        val HOME_MIDDLE_WIDGETS_ORDER = stringPreferencesKey("home_middle_widgets_order")
        val TOP_BAR_ICONS_ORDER = stringPreferencesKey("top_bar_icons_order")
        val SHOW_HOME_VEHICLE_HERO = booleanPreferencesKey("show_home_vehicle_hero")
        val SHOW_HOME_SPEEDOMETER = booleanPreferencesKey("show_home_speedometer")
        val SHOW_HOME_PRAYER_WIDGET = booleanPreferencesKey("show_home_prayer_widget")
        val SHOW_HOME_WEATHER_WIDGET = booleanPreferencesKey("show_home_weather_widget")
        val SHOW_HOME_VEHICLE_BADGE = booleanPreferencesKey("show_home_vehicle_badge")
        val SHOW_HOME_THEMES_SHORTCUT = booleanPreferencesKey("show_home_themes_shortcut")
        val SHOW_HOME_SMART_ADVISOR = booleanPreferencesKey("show_home_smart_advisor")
        val SHOW_HOME_ROAD_HAZARD = booleanPreferencesKey("show_home_road_hazard")
        val SHOW_HOME_TRIP_METER = booleanPreferencesKey("show_home_trip_meter")
        val HOME_CAR_SCALE = floatPreferencesKey("home_car_scale")
        val HOME_PRAYER_SCALE = floatPreferencesKey("home_prayer_scale")
        val HOME_WEATHER_SCALE = floatPreferencesKey("home_weather_scale")
        val HOME_VEHICLE_BADGE_SCALE = floatPreferencesKey("home_vehicle_badge_scale")
        val HOME_THEMES_SHORTCUT_SCALE = floatPreferencesKey("home_themes_shortcut_scale")
        val HOME_SMART_ADVISOR_SCALE = floatPreferencesKey("home_smart_advisor_scale")
        val HOME_ROAD_HAZARD_SCALE = floatPreferencesKey("home_road_hazard_scale")
        val POS_CAR_X = floatPreferencesKey("pos_car_x")
        val POS_CAR_Y = floatPreferencesKey("pos_car_y")
        val POS_SPEED_X = floatPreferencesKey("pos_speed_x")
        val POS_SPEED_Y = floatPreferencesKey("pos_speed_y")
        val POS_PRAYER_X = floatPreferencesKey("pos_prayer_x")
        val POS_PRAYER_Y = floatPreferencesKey("pos_prayer_y")
        val POS_WEATHER_X = floatPreferencesKey("pos_weather_x")
        val POS_WEATHER_Y = floatPreferencesKey("pos_weather_y")
        val POS_VEHICLE_BADGE_X = floatPreferencesKey("pos_vehicle_badge_x")
        val POS_VEHICLE_BADGE_Y = floatPreferencesKey("pos_vehicle_badge_y")
        val POS_THEMES_4K_X = floatPreferencesKey("pos_themes_4k_x")
        val POS_THEMES_4K_Y = floatPreferencesKey("pos_themes_4k_y")
        val POS_SMART_ADVISOR_X = floatPreferencesKey("pos_smart_advisor_x")
        val POS_SMART_ADVISOR_Y = floatPreferencesKey("pos_smart_advisor_y")
        val POS_ROAD_HAZARD_X = floatPreferencesKey("pos_road_hazard_x")
        val POS_ROAD_HAZARD_Y = floatPreferencesKey("pos_road_hazard_y")
        val SHOW_TILE_ENGINE_TEMP = booleanPreferencesKey("show_tile_engine_temp")
        val SHOW_TILE_GEARBOX_TEMP = booleanPreferencesKey("show_tile_gearbox_temp")
        val SHOW_TILE_TIRE_PRESSURE = booleanPreferencesKey("show_tile_tire_pressure")
        val SHOW_TILE_MAINTENANCE = booleanPreferencesKey("show_tile_maintenance")
        val SHOW_TILE_NAVIGATION = booleanPreferencesKey("show_tile_navigation")
        val SHOW_TOP_LAYOUT_EDITOR = booleanPreferencesKey("show_top_layout_editor")
        val SHOW_TOP_COMPASS = booleanPreferencesKey("show_top_compass")
        val SHOW_TOP_WEATHER = booleanPreferencesKey("show_top_weather")
        val SHOW_TOP_DIMENSIONS = booleanPreferencesKey("show_top_dimensions")
        val SHOW_TOP_CONNECTIVITY = booleanPreferencesKey("show_top_connectivity")
        val SHOW_TOP_MINI_MAP = booleanPreferencesKey("show_top_mini_map")
        val GPS_AUTO_SPEED_LIMIT = booleanPreferencesKey("gps_auto_speed_limit")
        val SPEED_ALERT_SOUND_ENABLED = booleanPreferencesKey("speed_alert_sound_enabled")
        val TOP_BAR_AUTO_MODE = booleanPreferencesKey("top_bar_auto_mode")
        val TOP_BAR_ICONS_ALIGNMENT = stringPreferencesKey("top_bar_icons_alignment")
        val TOP_BAR_ICONS_SCALE = floatPreferencesKey("top_bar_icons_scale")
        val MIDDLE_BAR_ICONS_SCALE = floatPreferencesKey("middle_bar_icons_scale")
        val BOTTOM_BAR_ICONS_SCALE = floatPreferencesKey("bottom_bar_icons_scale")
        val FONT_FAMILY_PRESET = stringPreferencesKey("font_family_preset")
        val FONT_SCALE_MULTIPLIER = floatPreferencesKey("font_scale_multiplier")
        val BOLD_TEXT_ENABLED = booleanPreferencesKey("bold_text_enabled")
        val FONT_COLOR_PRESET = stringPreferencesKey("font_color_preset")
        val OBD_AUTO_CONNECT = booleanPreferencesKey("obd_auto_connect")
        val OBD_ADAPTER_TYPE = stringPreferencesKey("obd_adapter_type")
        val OBD_DEVICE_NAME = stringPreferencesKey("obd_device_name")
        val OBD_DEVICE_ADDRESS = stringPreferencesKey("obd_device_address")
        val OBD_WIFI_HOST = stringPreferencesKey("obd_wifi_host")
        val OBD_WIFI_PORT = intPreferencesKey("obd_wifi_port")
        val MINI_MAP_WIDTH_FRACTION = floatPreferencesKey("mini_map_width_fraction")
        val MINI_MAP_HEIGHT_FRACTION = floatPreferencesKey("mini_map_height_fraction")
        val MINI_MAP_AUTO_LAUNCH_GMAPS = booleanPreferencesKey("mini_map_auto_launch_gmaps")
        val TRIP_BACKGROUND_TRACKING_ENABLED = booleanPreferencesKey("trip_background_tracking_enabled")
        val ENGINE_TEMP_WARNING_C = intPreferencesKey("engine_temp_warning_c")
        val GEARBOX_TEMP_WARNING_C = intPreferencesKey("gearbox_temp_warning_c")
        val TIRE_PRESSURE_ALERT_PSI = intPreferencesKey("tire_pressure_alert_psi")
        val CAR_YAW_DEG = floatPreferencesKey("car_yaw_deg")
        val CAR_PITCH_DEG = floatPreferencesKey("car_pitch_deg")
        val CUSTOM_ACCENT_COLOR_ARGB = longPreferencesKey("custom_accent_color_argb")
        val TOP_ICONS_COLOR_ARGB = longPreferencesKey("top_icons_color_argb")
        val MIDDLE_ICONS_COLOR_ARGB = longPreferencesKey("middle_icons_color_argb")
        val BOTTOM_BAR_UNIFIED_COLOR_ARGB = longPreferencesKey("bottom_bar_unified_color_argb")
        val PREFERRED_PHONE_APP_PACKAGE = stringPreferencesKey("preferred_phone_app_package")
        val PREFERRED_NAVIGATION_APP_PACKAGE = stringPreferencesKey("preferred_navigation_app_package")
        val SELECTED_VEHICLE_BRAND_ID = stringPreferencesKey("selected_vehicle_brand_id")
        val SELECTED_VEHICLE_MODEL_ID = stringPreferencesKey("selected_vehicle_model_id")
        val SELECTED_VEHICLE_VARIANT_AR = stringPreferencesKey("selected_vehicle_variant_ar")
        val SELECTED_VEHICLE_COLOR_ID = stringPreferencesKey("selected_vehicle_color_id")
        val WEATHER_ICON_STYLE = stringPreferencesKey("weather_icon_style")
        val WEATHER_SCREEN_EFFECT_STYLE = stringPreferencesKey("weather_screen_effect_style")
        val WEATHER_EFFECT_PREVIEW_MODE = stringPreferencesKey("weather_effect_preview_mode")
        val ACTIVATED_DEVICE_ID = stringPreferencesKey("activated_device_id")
        val ACTIVATION_PROOF_DIGEST = stringPreferencesKey("activation_proof_digest")
        val ACTIVATION_CERT_DIGEST = stringPreferencesKey("activation_cert_digest")
        val FAILED_ACTIVATION_ATTEMPTS = intPreferencesKey("failed_activation_attempts")
        val ACTIVATION_LOCKOUT_UNTIL_MILLIS = longPreferencesKey("activation_lockout_until_millis")
        val CLOUD_LICENSE_UID = stringPreferencesKey("cloud_license_uid")
        val CLOUD_LICENSE_EMAIL = stringPreferencesKey("cloud_license_email")
        val LAST_CLOUD_VERIFIED_MILLIS = longPreferencesKey("last_cloud_verified_millis")
        val CLOUD_LICENSE_STATUS = stringPreferencesKey("cloud_license_status")
        val VEHICLE_VIN = stringPreferencesKey("vehicle_vin")
        val VEHICLE_VIN_MAKE = stringPreferencesKey("vehicle_vin_make")
        val VEHICLE_VIN_MODEL = stringPreferencesKey("vehicle_vin_model")
        val VEHICLE_VIN_YEAR = stringPreferencesKey("vehicle_vin_year")
        val VEHICLE_VIN_ENGINE = stringPreferencesKey("vehicle_vin_engine")
        val VEHICLE_VIN_VERIFIED_OBD = booleanPreferencesKey("vehicle_vin_verified_obd")
        val VIN_PROMPT_INITIAL_SHOWN = booleanPreferencesKey("vin_prompt_initial_shown")
        val VIN_LAST_REMINDER_DAY_KEY = stringPreferencesKey("vin_last_reminder_day_key")
        val SMART_ADVISOR_CACHED_REPORT_JSON = stringPreferencesKey("smart_advisor_cached_report_json")
        val ROAD_HAZARD_ALERTS_ENABLED = booleanPreferencesKey("road_hazard_alerts_enabled")
        val ROAD_HAZARD_VOICE_ENABLED = booleanPreferencesKey("road_hazard_voice_enabled")
        val ROAD_HAZARD_BACK_OFFSET_ENABLED = booleanPreferencesKey("road_hazard_back_offset_enabled")
        val ROAD_HAZARD_SHOCK_DETECTION_ENABLED = booleanPreferencesKey("road_hazard_shock_detection_enabled")
        val ONBOARDING_TOUR_COMPLETED = booleanPreferencesKey("onboarding_tour_completed")
        val INTERACTIVE_HELP_MODE_ENABLED = booleanPreferencesKey("interactive_help_mode_enabled")
        val ISTIMARA_EXPIRY_DATE = stringPreferencesKey("istimara_expiry_date")
        val INSURANCE_EXPIRY_DATE = stringPreferencesKey("insurance_expiry_date")
        val LICENSE_EXPIRY_DATE = stringPreferencesKey("license_expiry_date")
        val CUSTOM_DOCUMENT_REMINDERS_JSON = stringPreferencesKey("custom_document_reminders_json")
    }

    val settingsFlow: Flow<CockpitSettings> = context.cockpitDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
        val accent = CockpitAccentTheme.fromId(
            prefs[Keys.ACCENT_THEME] ?: CockpitAccentTheme.LUXURY_GOLD.id
        )
        val customAccentArgb = prefs[Keys.CUSTOM_ACCENT_COLOR_ARGB]
        val topIconsColorArgb = prefs[Keys.TOP_ICONS_COLOR_ARGB]
        val middleIconsColorArgb = prefs[Keys.MIDDLE_ICONS_COLOR_ARGB]
        val bottomUnifiedColorArgb = prefs[Keys.BOTTOM_BAR_UNIFIED_COLOR_ARGB]
        val effectiveDefaultPrimary = customAccentArgb?.let { Color(it.toInt()) } ?: accent.primary
        val effectiveDefaultSecondary = if (customAccentArgb != null) lerp(effectiveDefaultPrimary, Color.White, 0.26f) else accent.secondary
        val defaultTab = TabColorConfig(
            apps = effectiveDefaultSecondary,
            navigation = Color(0xFFF59E0B),
            media = Color(0xFFFB923C),
            maintenance = effectiveDefaultPrimary,
            vehicle = effectiveDefaultPrimary,
            customize = Color(0xFFCBD5E1),
            phone = Color(0xFF34D399)
        )
        val tabColors = TabColorConfig(
            apps = prefs[Keys.TAB_COLOR_APPS]?.let { Color(it.toInt()) } ?: defaultTab.apps,
            navigation = prefs[Keys.TAB_COLOR_NAV]?.let { Color(it.toInt()) } ?: defaultTab.navigation,
            media = prefs[Keys.TAB_COLOR_MEDIA]?.let { Color(it.toInt()) } ?: defaultTab.media,
            maintenance = prefs[Keys.TAB_COLOR_MAINT]?.let { Color(it.toInt()) } ?: defaultTab.maintenance,
            vehicle = prefs[Keys.TAB_COLOR_VEHICLE]?.let { Color(it.toInt()) } ?: defaultTab.vehicle,
            customize = prefs[Keys.TAB_COLOR_CUSTOM]?.let { Color(it.toInt()) } ?: defaultTab.customize,
            phone = prefs[Keys.TAB_COLOR_PHONE]?.let { Color(it.toInt()) } ?: defaultTab.phone
        )
        val phoneMigrated = prefs[Keys.PHONE_TAB_MIGRATED] ?: false
        val parsedTabs = prefs[Keys.VISIBLE_DOCK_TABS]?.let { raw ->
            if (raw.isEmpty()) emptyList()
            else normalizeDockKeys(raw.split(","))
        } ?: DEFAULT_DOCK_TABS_ORDER
        val visibleTabs = if (!phoneMigrated && "phone" !in parsedTabs) {
            parsedTabs + "phone"
        } else {
            parsedTabs
        }

        val homeTilesOrder = prefs[Keys.HOME_BOTTOM_TILES_ORDER]?.let { raw ->
            val parsed = raw.split(",").filter { it in DEFAULT_HOME_BOTTOM_TILES_ORDER }.distinct()
            parsed + DEFAULT_HOME_BOTTOM_TILES_ORDER.filterNot { it in parsed }
        } ?: DEFAULT_HOME_BOTTOM_TILES_ORDER

        val homeMiddleOrder = prefs[Keys.HOME_MIDDLE_WIDGETS_ORDER]?.let { raw ->
            normalizeOrderedKeys(raw.split(","), DEFAULT_HOME_MIDDLE_WIDGETS_ORDER)
        } ?: DEFAULT_HOME_MIDDLE_WIDGETS_ORDER

        val topIconsOrder = prefs[Keys.TOP_BAR_ICONS_ORDER]?.let { raw ->
            val parsed = raw.split(",").filter { it in DEFAULT_TOP_BAR_ICONS_ORDER }.distinct()
            parsed + DEFAULT_TOP_BAR_ICONS_ORDER.filterNot { it in parsed }
        } ?: DEFAULT_TOP_BAR_ICONS_ORDER

        val freePositions = buildMap {
            val carX = prefs[Keys.POS_CAR_X]
            val carY = prefs[Keys.POS_CAR_Y]
            if (carX != null && carY != null) {
                put("vehicle_hero", clampFreeWidgetOffsetFrac(carX) to clampFreeWidgetOffsetFrac(carY))
            }
            val spdX = prefs[Keys.POS_SPEED_X]
            val spdY = prefs[Keys.POS_SPEED_Y]
            if (spdX != null && spdY != null) {
                put("speedometer", clampFreeWidgetOffsetFrac(spdX) to clampFreeWidgetOffsetFrac(spdY))
            }
            val prayX = prefs[Keys.POS_PRAYER_X]
            val prayY = prefs[Keys.POS_PRAYER_Y]
            if (prayX != null && prayY != null) {
                put("prayer_qibla", clampFreeWidgetOffsetFrac(prayX) to clampFreeWidgetOffsetFrac(prayY))
            }
            val wX = prefs[Keys.POS_WEATHER_X]
            val wY = prefs[Keys.POS_WEATHER_Y]
            if (wX != null && wY != null) {
                put("weather_widget", clampFreeWidgetOffsetFrac(wX) to clampFreeWidgetOffsetFrac(wY))
            }
            val vbX = prefs[Keys.POS_VEHICLE_BADGE_X]
            val vbY = prefs[Keys.POS_VEHICLE_BADGE_Y]
            if (vbX != null && vbY != null) {
                put("vehicle_badge", clampFreeWidgetOffsetFrac(vbX) to clampFreeWidgetOffsetFrac(vbY))
            }
            val thX = prefs[Keys.POS_THEMES_4K_X]
            val thY = prefs[Keys.POS_THEMES_4K_Y]
            if (thX != null && thY != null) {
                put("themes_4k", clampFreeWidgetOffsetFrac(thX) to clampFreeWidgetOffsetFrac(thY))
            }
            val saX = prefs[Keys.POS_SMART_ADVISOR_X]
            val saY = prefs[Keys.POS_SMART_ADVISOR_Y]
            if (saX != null && saY != null) {
                put("smart_advisor", clampFreeWidgetOffsetFrac(saX) to clampFreeWidgetOffsetFrac(saY))
            }
            val rhX = prefs[Keys.POS_ROAD_HAZARD_X]
            val rhY = prefs[Keys.POS_ROAD_HAZARD_Y]
            if (rhX != null && rhY != null) {
                put("road_hazard_quick", clampFreeWidgetOffsetFrac(rhX) to clampFreeWidgetOffsetFrac(rhY))
            }
        }

        CockpitSettings(
            odometerKm = finiteDouble(prefs[Keys.ODOMETER_KM] ?: 42_500.0, 42_500.0).coerceAtLeast(0.0),
            tripKm = finiteDouble(prefs[Keys.TRIP_KM] ?: 148.4, 148.4).coerceAtLeast(0.0),
            tripBKm = finiteDouble(prefs[Keys.TRIP_B_KM] ?: 36.2, 36.2).coerceAtLeast(0.0),
            tripElapsedSeconds = (prefs[Keys.TRIP_ELAPSED_SECONDS] ?: 0L).coerceAtLeast(0L),
            tripCustomScale = finiteFloat(prefs[Keys.TRIP_CUSTOM_SCALE] ?: 1.0f, 1.0f).coerceIn(0.75f, 1.55f),
            backgroundScene = CockpitBackgroundScene.fromId(
                prefs[Keys.BACKGROUND_SCENE] ?: CockpitBackgroundScene.SANDS.id
            ),
            uiStylePreset = CockpitUiStylePreset.fromId(
                prefs[Keys.UI_STYLE_PRESET] ?: CockpitUiStylePreset.CLASSIC_GOLD_PILL.id
            ),
            accentTheme = accent,
            tabColors = tabColors,
            speedometerStyle = SpeedometerStyle.fromId(
                prefs[Keys.SPEEDOMETER_STYLE] ?: SpeedometerStyle.CLASSIC_ANALOG.id
            ),
            speedometerSize = SpeedometerSize.fromId(
                prefs[Keys.SPEEDOMETER_SIZE] ?: SpeedometerSize.MEDIUM.id
            ),
            speedometerBarColorPreset = SpeedometerBarColorPreset.fromId(
                prefs[Keys.SPEEDOMETER_BAR_COLOR] ?: SpeedometerBarColorPreset.THEME_AUTO.id
            ),
            eyeComfortLevel = finiteFloat(prefs[Keys.EYE_COMFORT_LEVEL] ?: 0.08f, 0.08f).coerceIn(0f, 0.5f),
            selectedCityId = prefs[Keys.SELECTED_CITY_ID] ?: "riyadh",
            tirePressureUnit = TirePressureUnit.fromId(
                prefs[Keys.TIRE_PRESSURE_UNIT] ?: TirePressureUnit.PSI.id
            ),
            speedLimitKmh = (prefs[Keys.SPEED_LIMIT_KMH] ?: 80).coerceIn(40, 200),
            screenDimensionMode = ScreenDimensionMode.fromId(
                prefs[Keys.SCREEN_DIMENSION_MODE] ?: ScreenDimensionMode.AUTO.id
            ),
            autoUiScale = prefs[Keys.AUTO_UI_SCALE] ?: true,
            manualUiScale = finiteFloat(prefs[Keys.MANUAL_UI_SCALE] ?: 1.0f, 1.0f).coerceIn(0.82f, 1.20f),
            carSplitRatio = finiteFloat(prefs[Keys.CAR_SPLIT_RATIO] ?: 0.50f, 0.50f).coerceIn(0.36f, 0.64f),
            screenMarginDp = (prefs[Keys.SCREEN_MARGIN_DP] ?: 0).coerceIn(0, 28),
            leftDockSafePaddingDp = (prefs[Keys.LEFT_DOCK_SAFE_PADDING_DP] ?: 0).coerceIn(0, 110),
            vehicleName = prefs[Keys.VEHICLE_NAME]?.trim()?.take(48)?.takeIf { it.isNotBlank() } ?: "ثيم سيارتك الذكي",
            speedometerCustomScale = clampMiddleWidgetScale(prefs[Keys.SPEEDOMETER_CUSTOM_SCALE] ?: 1.18f, "speedometer"),
            hudBackgroundStyle = HudBackgroundStyle.fromId(
                prefs[Keys.HUD_BG_STYLE] ?: HudBackgroundStyle.THEME_HARMONY.id
            ),
            hudBackgroundAlpha = finiteFloat(prefs[Keys.HUD_BG_ALPHA] ?: 0.28f, 0.28f).coerceIn(0.05f, 0.85f),
            tabBackgroundAlpha = finiteFloat(prefs[Keys.TAB_BG_ALPHA] ?: 0.34f, 0.34f).coerceIn(0.05f, 0.88f),
            compassCustomScale = finiteFloat(prefs[Keys.COMPASS_CUSTOM_SCALE] ?: 1.0f, 1.0f).coerceIn(0.78f, 1.45f),
            visibleDockTabs = visibleTabs,
            homeBottomTilesOrder = homeTilesOrder,
            homeMiddleWidgetsOrder = homeMiddleOrder,
            middleWidgetPositions = freePositions,
            topBarIconsOrder = topIconsOrder,
            showHomeVehicleHero = prefs[Keys.SHOW_HOME_VEHICLE_HERO] ?: true,
            showHomeSpeedometer = prefs[Keys.SHOW_HOME_SPEEDOMETER] ?: true,
            showHomePrayerWidget = prefs[Keys.SHOW_HOME_PRAYER_WIDGET] ?: true,
            showHomeWeatherWidget = prefs[Keys.SHOW_HOME_WEATHER_WIDGET] ?: true,
            showHomeVehicleBadge = prefs[Keys.SHOW_HOME_VEHICLE_BADGE] ?: true,
            showHomeThemesShortcut = prefs[Keys.SHOW_HOME_THEMES_SHORTCUT] ?: true,
            showHomeSmartAdvisor = prefs[Keys.SHOW_HOME_SMART_ADVISOR] ?: true,
            showHomeRoadHazardButton = prefs[Keys.SHOW_HOME_ROAD_HAZARD] ?: true,
            showHomeTripMeter = prefs[Keys.SHOW_HOME_TRIP_METER] ?: true,
            homeCarScale = clampMiddleWidgetScale(prefs[Keys.HOME_CAR_SCALE] ?: 1.04f, "vehicle_hero"),
            homePrayerScale = clampMiddleWidgetScale(prefs[Keys.HOME_PRAYER_SCALE] ?: 0.88f, "prayer_qibla"),
            homeWeatherScale = clampMiddleWidgetScale(prefs[Keys.HOME_WEATHER_SCALE] ?: 1.0f, "weather_widget"),
            homeVehicleBadgeScale = clampMiddleWidgetScale(prefs[Keys.HOME_VEHICLE_BADGE_SCALE] ?: 1.0f, "vehicle_badge"),
            homeThemesShortcutScale = clampMiddleWidgetScale(prefs[Keys.HOME_THEMES_SHORTCUT_SCALE] ?: 1.0f, "themes_4k"),
            homeSmartAdvisorScale = clampMiddleWidgetScale(prefs[Keys.HOME_SMART_ADVISOR_SCALE] ?: 0.90f, "smart_advisor"),
            homeRoadHazardScale = clampMiddleWidgetScale(prefs[Keys.HOME_ROAD_HAZARD_SCALE] ?: 0.90f, "road_hazard_quick"),
            showTileEngineTemp = prefs[Keys.SHOW_TILE_ENGINE_TEMP] ?: true,
            showTileGearboxTemp = prefs[Keys.SHOW_TILE_GEARBOX_TEMP] ?: true,
            showTileTirePressure = prefs[Keys.SHOW_TILE_TIRE_PRESSURE] ?: true,
            showTileMaintenance = prefs[Keys.SHOW_TILE_MAINTENANCE] ?: true,
            showTileNavigation = prefs[Keys.SHOW_TILE_NAVIGATION] ?: false,
            showTopLayoutEditor = prefs[Keys.SHOW_TOP_LAYOUT_EDITOR] ?: true,
            showTopCompass = prefs[Keys.SHOW_TOP_COMPASS] ?: true,
            showTopWeather = prefs[Keys.SHOW_TOP_WEATHER] ?: true,
            showTopDimensions = prefs[Keys.SHOW_TOP_DIMENSIONS] ?: true,
            showTopConnectivity = prefs[Keys.SHOW_TOP_CONNECTIVITY] ?: true,
            showTopMiniMap = prefs[Keys.SHOW_TOP_MINI_MAP] ?: true,
            gpsAutoSpeedLimit = prefs[Keys.GPS_AUTO_SPEED_LIMIT] ?: true,
            speedAlertSoundEnabled = prefs[Keys.SPEED_ALERT_SOUND_ENABLED] ?: true,
            topBarAutoMode = prefs[Keys.TOP_BAR_AUTO_MODE] ?: true,
            topBarIconsAlignment = TopIconsAlignment.fromId(
                prefs[Keys.TOP_BAR_ICONS_ALIGNMENT] ?: TopIconsAlignment.LEFT.id
            ),
            topBarIconsScale = clampBarIconScale(prefs[Keys.TOP_BAR_ICONS_SCALE] ?: 1.08f),
            middleBarIconsScale = clampBarIconScale(prefs[Keys.MIDDLE_BAR_ICONS_SCALE] ?: 1.10f),
            bottomBarIconsScale = clampBarIconScale(prefs[Keys.BOTTOM_BAR_ICONS_SCALE] ?: 1.12f),
            fontFamilyPreset = CockpitFontFamilyPreset.fromId(
                prefs[Keys.FONT_FAMILY_PRESET] ?: CockpitFontFamilyPreset.CAIRO.id
            ),
            fontScaleMultiplier = finiteFloat(prefs[Keys.FONT_SCALE_MULTIPLIER] ?: 1.12f, 1.12f).coerceIn(0.92f, 1.36f),
            boldTextEnabled = prefs[Keys.BOLD_TEXT_ENABLED] ?: true,
            fontColorPreset = CockpitTextColorPreset.fromId(
                prefs[Keys.FONT_COLOR_PRESET] ?: CockpitTextColorPreset.THEME_HARMONY.id
            ),
            obdAutoConnect = prefs[Keys.OBD_AUTO_CONNECT] ?: true,
            obdAdapterType = ObdAdapterType.fromId(
                prefs[Keys.OBD_ADAPTER_TYPE] ?: ObdAdapterType.AUTO_SMART.id
            ),
            obdPreferredDeviceName = prefs[Keys.OBD_DEVICE_NAME] ?: "",
            obdPreferredDeviceAddress = prefs[Keys.OBD_DEVICE_ADDRESS] ?: "",
            obdWifiHost = prefs[Keys.OBD_WIFI_HOST]?.trim()?.takeIf { isValidObdWifiHost(it) } ?: "192.168.0.10",
            obdWifiPort = (prefs[Keys.OBD_WIFI_PORT] ?: 35000).coerceIn(1, 65535),
            miniMapWidthFraction = clampMiniMapWidthFraction(prefs[Keys.MINI_MAP_WIDTH_FRACTION] ?: 0.50f),
            miniMapHeightFraction = clampMiniMapHeightFraction(prefs[Keys.MINI_MAP_HEIGHT_FRACTION] ?: 0.78f),
            miniMapAutoLaunchGoogleMaps = prefs[Keys.MINI_MAP_AUTO_LAUNCH_GMAPS] ?: false,
            tripBackgroundTrackingEnabled = prefs[Keys.TRIP_BACKGROUND_TRACKING_ENABLED] ?: true,
            engineTempWarningC = (prefs[Keys.ENGINE_TEMP_WARNING_C] ?: 105).coerceIn(80, 130),
            gearboxTempWarningC = (prefs[Keys.GEARBOX_TEMP_WARNING_C] ?: 105).coerceIn(80, 130),
            tirePressureAlertPsi = (prefs[Keys.TIRE_PRESSURE_ALERT_PSI] ?: 25).coerceIn(18, 29),
            carYawDeg = (((finiteFloat(prefs[Keys.CAR_YAW_DEG] ?: 135f, 135f)) % 360f) + 360f) % 360f,
            carPitchDeg = finiteFloat(prefs[Keys.CAR_PITCH_DEG] ?: 0f, 0f).coerceIn(-12f, 14f),
            customAccentColorArgb = customAccentArgb,
            topIconsColorArgb = topIconsColorArgb,
            middleIconsColorArgb = middleIconsColorArgb,
            bottomBarUnifiedColorArgb = bottomUnifiedColorArgb,
            preferredPhoneAppPackage = prefs[Keys.PREFERRED_PHONE_APP_PACKAGE].orEmpty().trim().take(128),
            preferredNavigationAppPackage = prefs[Keys.PREFERRED_NAVIGATION_APP_PACKAGE].orEmpty().trim().take(128),
            selectedVehicleBrandId = VehicleBrand.fromId(prefs[Keys.SELECTED_VEHICLE_BRAND_ID] ?: "haval").id,
            selectedVehicleModelId = run {
                CustomVehicleRegistry.loadFromDisk(context)
                val rawId = prefs[Keys.SELECTED_VEHICLE_MODEL_ID] ?: "haval_h9_2022"
                if (rawId.startsWith("vin_")) rawId else resolveVehicleModel(rawId).id
            },
            selectedVehicleVariantAr = prefs[Keys.SELECTED_VEHICLE_VARIANT_AR]?.trim()?.take(48)?.takeIf { it.isNotBlank() } ?: "بلاك إيديشن",
            selectedVehicleColorId = VehicleColorOption.fromId(prefs[Keys.SELECTED_VEHICLE_COLOR_ID] ?: "black").id,
            weatherIconStyle = WeatherIconStyle.fromId(
                prefs[Keys.WEATHER_ICON_STYLE] ?: WeatherIconStyle.VOLUMETRIC_3D.id
            ),
            weatherScreenEffectStyle = WeatherScreenEffectStyle.fromId(
                prefs[Keys.WEATHER_SCREEN_EFFECT_STYLE] ?: WeatherScreenEffectStyle.DYNAMIC_AUTO.id
            ),
            weatherEffectPreviewMode = WeatherEffectPreviewMode.fromId(
                prefs[Keys.WEATHER_EFFECT_PREVIEW_MODE] ?: WeatherEffectPreviewMode.LIVE_AUTO.id
            ),
            activatedDeviceId = prefs[Keys.ACTIVATED_DEVICE_ID].orEmpty().trim().take(64),
            activationProofDigest = prefs[Keys.ACTIVATION_PROOF_DIGEST].orEmpty().trim().take(128),
            activationCertDigest = prefs[Keys.ACTIVATION_CERT_DIGEST].orEmpty().trim().take(128),
            failedActivationAttempts = (prefs[Keys.FAILED_ACTIVATION_ATTEMPTS] ?: 0).coerceIn(0, 100),
            activationLockoutUntilMillis = (prefs[Keys.ACTIVATION_LOCKOUT_UNTIL_MILLIS] ?: 0L).coerceAtLeast(0L),
            cloudLicenseUid = prefs[Keys.CLOUD_LICENSE_UID].orEmpty().trim().take(128),
            cloudLicenseEmail = prefs[Keys.CLOUD_LICENSE_EMAIL].orEmpty().trim().take(160),
            lastCloudVerifiedMillis = (prefs[Keys.LAST_CLOUD_VERIFIED_MILLIS] ?: 0L).coerceAtLeast(0L),
            cloudLicenseStatus = prefs[Keys.CLOUD_LICENSE_STATUS].orEmpty().trim().take(32),
            vehicleVin = prefs[Keys.VEHICLE_VIN].orEmpty().trim().take(17),
            vehicleVinMake = prefs[Keys.VEHICLE_VIN_MAKE].orEmpty().trim().take(64),
            vehicleVinModel = prefs[Keys.VEHICLE_VIN_MODEL].orEmpty().trim().take(64),
            vehicleVinYear = prefs[Keys.VEHICLE_VIN_YEAR].orEmpty().trim().take(8),
            vehicleVinEngine = prefs[Keys.VEHICLE_VIN_ENGINE].orEmpty().trim().take(64),
            vehicleVinVerifiedByObd = prefs[Keys.VEHICLE_VIN_VERIFIED_OBD] ?: false,
            vinPromptInitialShown = prefs[Keys.VIN_PROMPT_INITIAL_SHOWN] ?: false,
            vinLastReminderDayKey = prefs[Keys.VIN_LAST_REMINDER_DAY_KEY].orEmpty().trim().take(16),
            smartAdvisorCachedReportJson = prefs[Keys.SMART_ADVISOR_CACHED_REPORT_JSON].orEmpty().take(32_768),
            roadHazardAlertsEnabled = prefs[Keys.ROAD_HAZARD_ALERTS_ENABLED] ?: true,
            roadHazardVoiceEnabled = prefs[Keys.ROAD_HAZARD_VOICE_ENABLED] ?: true,
            roadHazardBackOffsetEnabled = prefs[Keys.ROAD_HAZARD_BACK_OFFSET_ENABLED] ?: true,
            roadHazardShockDetectionEnabled = prefs[Keys.ROAD_HAZARD_SHOCK_DETECTION_ENABLED] ?: false,
            onboardingTourCompleted = prefs[Keys.ONBOARDING_TOUR_COMPLETED] ?: false,
            interactiveHelpModeEnabled = prefs[Keys.INTERACTIVE_HELP_MODE_ENABLED] ?: false,
            istimaraExpiryDate = VehicleDocumentsEvaluator.normalizeIsoDateOrEmpty(prefs[Keys.ISTIMARA_EXPIRY_DATE]),
            insuranceExpiryDate = VehicleDocumentsEvaluator.normalizeIsoDateOrEmpty(prefs[Keys.INSURANCE_EXPIRY_DATE]),
            licenseExpiryDate = VehicleDocumentsEvaluator.normalizeIsoDateOrEmpty(prefs[Keys.LICENSE_EXPIRY_DATE]),
            customDocumentRemindersJson = prefs[Keys.CUSTOM_DOCUMENT_REMINDERS_JSON].orEmpty().take(16_384)
        )
    }

    suspend fun setOdometerKm(value: Double) {
        if (!value.isFinite()) return
        updatePrefs { it[Keys.ODOMETER_KM] = value.coerceAtLeast(0.0) }
    }

    suspend fun addDistanceKm(deltaKm: Double) {
        if (!deltaKm.isFinite() || deltaKm <= 0.0) return
        updatePrefs { prefs ->
            val currentOdo = finiteDouble(prefs[Keys.ODOMETER_KM] ?: 42_500.0, 42_500.0).coerceAtLeast(0.0)
            val currentTrip = finiteDouble(prefs[Keys.TRIP_KM] ?: 148.4, 148.4).coerceAtLeast(0.0)
            val currentTripB = finiteDouble(prefs[Keys.TRIP_B_KM] ?: 36.2, 36.2).coerceAtLeast(0.0)
            prefs[Keys.ODOMETER_KM] = currentOdo + deltaKm
            prefs[Keys.TRIP_KM] = currentTrip + deltaKm
            prefs[Keys.TRIP_B_KM] = currentTripB + deltaKm
        }
    }

    suspend fun resetTrip() {
        updatePrefs {
            it[Keys.TRIP_KM] = 0.0
            it[Keys.TRIP_ELAPSED_SECONDS] = 0L
        }
    }

    suspend fun resetTripB() {
        updatePrefs { it[Keys.TRIP_B_KM] = 0.0 }
    }

    suspend fun resetAllTripMeters() {
        updatePrefs {
            it[Keys.TRIP_KM] = 0.0
            it[Keys.TRIP_B_KM] = 0.0
            it[Keys.TRIP_ELAPSED_SECONDS] = 0L
        }
    }

    suspend fun resetAllMetersIncludingOdometer() {
        updatePrefs {
            it[Keys.TRIP_KM] = 0.0
            it[Keys.TRIP_B_KM] = 0.0
            it[Keys.TRIP_ELAPSED_SECONDS] = 0L
            it[Keys.ODOMETER_KM] = 0.0
        }
    }

    suspend fun addTripElapsedSeconds(deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        updatePrefs { prefs ->
            val current = prefs[Keys.TRIP_ELAPSED_SECONDS] ?: 0L
            prefs[Keys.TRIP_ELAPSED_SECONDS] = current + deltaSeconds
        }
    }

    suspend fun setTripCustomScale(scale: Float) {
        updatePrefs { it[Keys.TRIP_CUSTOM_SCALE] = finiteFloat(scale, 1.0f).coerceIn(0.75f, 1.55f) }
    }

    private fun resolveCurrentDockTabs(prefs: MutablePreferences): MutableList<String> {
        val migrated = prefs[Keys.PHONE_TAB_MIGRATED] ?: false
        val current = prefs[Keys.VISIBLE_DOCK_TABS]?.let { raw ->
            if (raw.isEmpty()) emptyList() else normalizeDockKeys(raw.split(","))
        } ?: DEFAULT_DOCK_TABS_ORDER
        val resolved = if (!migrated && "phone" !in current) current + "phone" else current
        return resolved.toMutableList()
    }

    suspend fun setDockTabVisible(route: String, visible: Boolean) {
        if (!isValidDockEntryKey(route)) return
        updatePrefs { prefs ->
            prefs[Keys.PHONE_TAB_MIGRATED] = true
            val current = resolveCurrentDockTabs(prefs)
            val updated = if (visible) {
                if (route in current) current else current + route
            } else {
                current.filterNot { it == route }
            }
            prefs[Keys.VISIBLE_DOCK_TABS] = updated.joinToString(",")
        }
    }

    suspend fun moveDockTab(route: String, delta: Int) {
        updatePrefs { prefs ->
            prefs[Keys.PHONE_TAB_MIGRATED] = true
            val current = resolveCurrentDockTabs(prefs)
            val idx = current.indexOf(route)
            if (idx == -1) return@updatePrefs
            val targetIdx = (idx + delta).coerceIn(0, current.lastIndex)
            if (idx != targetIdx) {
                val item = current.removeAt(idx)
                current.add(targetIdx, item)
                prefs[Keys.VISIBLE_DOCK_TABS] = current.joinToString(",")
            }
        }
    }

    suspend fun moveDockTabToIndex(key: String, targetIndex: Int) {
        if (!isValidDockEntryKey(key)) return
        updatePrefs { prefs ->
            prefs[Keys.PHONE_TAB_MIGRATED] = true
            val updated = moveDockKeyToIndex(resolveCurrentDockTabs(prefs), key, targetIndex)
            prefs[Keys.VISIBLE_DOCK_TABS] = updated.joinToString(",")
        }
    }

    suspend fun swapDockTabs(routeA: String, routeB: String) {
        if (routeA == routeB) return
        updatePrefs { prefs ->
            prefs[Keys.PHONE_TAB_MIGRATED] = true
            val updated = swapDockKeys(resolveCurrentDockTabs(prefs), routeA, routeB)
            prefs[Keys.VISIBLE_DOCK_TABS] = updated.joinToString(",")
        }
    }

    suspend fun addDockAppShortcut(packageName: String, targetIndex: Int? = null) {
        val key = dockAppKey(packageName) ?: return
        updatePrefs { prefs ->
            prefs[Keys.PHONE_TAB_MIGRATED] = true
            val current = resolveCurrentDockTabs(prefs)
            if (key in current) {
                if (targetIndex != null) {
                    val moved = moveDockKeyToIndex(current, key, targetIndex)
                    prefs[Keys.VISIBLE_DOCK_TABS] = moved.joinToString(",")
                }
                return@updatePrefs
            }
            val safeIndex = (targetIndex ?: current.size).coerceIn(0, current.size)
            current.add(safeIndex, key)
            prefs[Keys.VISIBLE_DOCK_TABS] = current.joinToString(",")
        }
    }

    suspend fun replaceDockItemWithApp(oldKey: String, packageName: String) {
        val newKey = dockAppKey(packageName) ?: return
        updatePrefs { prefs ->
            prefs[Keys.PHONE_TAB_MIGRATED] = true
            val current = resolveCurrentDockTabs(prefs)
            val oldIdx = current.indexOf(oldKey)
            if (oldIdx == -1) {
                if (newKey !in current) {
                    current.add(newKey)
                }
            } else {
                val existingNewIdx = current.indexOf(newKey)
                if (existingNewIdx != -1) {
                    current[oldIdx] = newKey
                    current[existingNewIdx] = oldKey
                } else {
                    current[oldIdx] = newKey
                }
            }
            prefs[Keys.VISIBLE_DOCK_TABS] = current.joinToString(",")
        }
    }

    suspend fun moveHomeBottomTile(tileKey: String, delta: Int) {
        updatePrefs { prefs ->
            val parsed = prefs[Keys.HOME_BOTTOM_TILES_ORDER]?.let { raw ->
                val list = raw.split(",").filter { it in DEFAULT_HOME_BOTTOM_TILES_ORDER }.distinct()
                list + DEFAULT_HOME_BOTTOM_TILES_ORDER.filterNot { it in list }
            } ?: DEFAULT_HOME_BOTTOM_TILES_ORDER
            val current = parsed.toMutableList()
            val idx = current.indexOf(tileKey)
            if (idx == -1) return@updatePrefs
            val targetIdx = (idx + delta).coerceIn(0, current.lastIndex)
            if (idx != targetIdx) {
                val item = current.removeAt(idx)
                current.add(targetIdx, item)
                prefs[Keys.HOME_BOTTOM_TILES_ORDER] = current.joinToString(",")
            }
        }
    }

    suspend fun swapHomeBottomTiles(keyA: String, keyB: String) {
        if (keyA == keyB) return
        updatePrefs { prefs ->
            val parsed = prefs[Keys.HOME_BOTTOM_TILES_ORDER]?.let { raw ->
                val list = raw.split(",").filter { it in DEFAULT_HOME_BOTTOM_TILES_ORDER }.distinct()
                list + DEFAULT_HOME_BOTTOM_TILES_ORDER.filterNot { it in list }
            } ?: DEFAULT_HOME_BOTTOM_TILES_ORDER
            val current = parsed.toMutableList()
            val idxA = current.indexOf(keyA)
            val idxB = current.indexOf(keyB)
            if (idxA != -1 && idxB != -1) {
                current[idxA] = keyB
                current[idxB] = keyA
                prefs[Keys.HOME_BOTTOM_TILES_ORDER] = current.joinToString(",")
            }
        }
    }

    suspend fun moveTopIcon(iconKey: String, delta: Int) {
        updatePrefs { prefs ->
            val parsed = prefs[Keys.TOP_BAR_ICONS_ORDER]?.let { raw ->
                val list = raw.split(",").filter { it in DEFAULT_TOP_BAR_ICONS_ORDER }.distinct()
                list + DEFAULT_TOP_BAR_ICONS_ORDER.filterNot { it in list }
            } ?: DEFAULT_TOP_BAR_ICONS_ORDER
            val current = parsed.toMutableList()
            val idx = current.indexOf(iconKey)
            if (idx == -1) return@updatePrefs
            val targetIdx = (idx + delta).coerceIn(0, current.lastIndex)
            if (idx != targetIdx) {
                val item = current.removeAt(idx)
                current.add(targetIdx, item)
                prefs[Keys.TOP_BAR_ICONS_ORDER] = current.joinToString(",")
            }
        }
    }

    suspend fun swapTopIcons(keyA: String, keyB: String) {
        if (keyA == keyB) return
        updatePrefs { prefs ->
            val parsed = prefs[Keys.TOP_BAR_ICONS_ORDER]?.let { raw ->
                val list = raw.split(",").filter { it in DEFAULT_TOP_BAR_ICONS_ORDER }.distinct()
                list + DEFAULT_TOP_BAR_ICONS_ORDER.filterNot { it in list }
            } ?: DEFAULT_TOP_BAR_ICONS_ORDER
            val current = parsed.toMutableList()
            val idxA = current.indexOf(keyA)
            val idxB = current.indexOf(keyB)
            if (idxA != -1 && idxB != -1) {
                current[idxA] = keyB
                current[idxB] = keyA
                prefs[Keys.TOP_BAR_ICONS_ORDER] = current.joinToString(",")
            }
        }
    }

    suspend fun moveHomeMiddleWidget(widgetKey: String, delta: Int) {
        updatePrefs { prefs ->
            val current = prefs[Keys.HOME_MIDDLE_WIDGETS_ORDER]?.split(",") ?: DEFAULT_HOME_MIDDLE_WIDGETS_ORDER
            val updated = moveOrderedKey(current, DEFAULT_HOME_MIDDLE_WIDGETS_ORDER, widgetKey, delta)
            prefs[Keys.HOME_MIDDLE_WIDGETS_ORDER] = updated.joinToString(",")
        }
    }

    suspend fun swapHomeMiddleWidgets(keyA: String, keyB: String) {
        if (keyA == keyB) return
        updatePrefs { prefs ->
            val current = prefs[Keys.HOME_MIDDLE_WIDGETS_ORDER]?.split(",") ?: DEFAULT_HOME_MIDDLE_WIDGETS_ORDER
            val updated = swapOrderedKeys(current, DEFAULT_HOME_MIDDLE_WIDGETS_ORDER, keyA, keyB)
            prefs[Keys.HOME_MIDDLE_WIDGETS_ORDER] = updated.joinToString(",")
        }
    }

    suspend fun setHomeMiddleWidgetScale(widgetKey: String, scale: Float) {
        when (widgetKey) {
            "speedometer" -> setSpeedometerCustomScale(scale)
            "vehicle_hero" -> updatePrefs { it[Keys.HOME_CAR_SCALE] = clampMiddleWidgetScale(scale, "vehicle_hero") }
            "prayer_qibla" -> updatePrefs { it[Keys.HOME_PRAYER_SCALE] = clampMiddleWidgetScale(scale, "prayer_qibla") }
            "weather_widget" -> updatePrefs { it[Keys.HOME_WEATHER_SCALE] = clampMiddleWidgetScale(scale, "weather_widget") }
            "vehicle_badge" -> updatePrefs { it[Keys.HOME_VEHICLE_BADGE_SCALE] = clampMiddleWidgetScale(scale, "vehicle_badge") }
            "themes_4k" -> updatePrefs { it[Keys.HOME_THEMES_SHORTCUT_SCALE] = clampMiddleWidgetScale(scale, "themes_4k") }
            "smart_advisor" -> updatePrefs { it[Keys.HOME_SMART_ADVISOR_SCALE] = clampMiddleWidgetScale(scale, "smart_advisor") }
            "road_hazard_quick" -> updatePrefs { it[Keys.HOME_ROAD_HAZARD_SCALE] = clampMiddleWidgetScale(scale, "road_hazard_quick") }
        }
    }

    suspend fun setMiddleWidgetPosition(widgetKey: String, xFrac: Float, yFrac: Float) {
        val sx = clampFreeWidgetOffsetFrac(xFrac)
        val sy = clampFreeWidgetOffsetFrac(yFrac)
        updatePrefs { prefs ->
            when (widgetKey) {
                "vehicle_hero" -> {
                    prefs[Keys.POS_CAR_X] = sx
                    prefs[Keys.POS_CAR_Y] = sy
                }
                "speedometer" -> {
                    prefs[Keys.POS_SPEED_X] = sx
                    prefs[Keys.POS_SPEED_Y] = sy
                }
                "prayer_qibla" -> {
                    prefs[Keys.POS_PRAYER_X] = sx
                    prefs[Keys.POS_PRAYER_Y] = sy
                }
                "weather_widget" -> {
                    prefs[Keys.POS_WEATHER_X] = sx
                    prefs[Keys.POS_WEATHER_Y] = sy
                }
                "vehicle_badge" -> {
                    prefs[Keys.POS_VEHICLE_BADGE_X] = sx
                    prefs[Keys.POS_VEHICLE_BADGE_Y] = sy
                }
                "themes_4k" -> {
                    prefs[Keys.POS_THEMES_4K_X] = sx
                    prefs[Keys.POS_THEMES_4K_Y] = sy
                }
                "smart_advisor" -> {
                    prefs[Keys.POS_SMART_ADVISOR_X] = sx
                    prefs[Keys.POS_SMART_ADVISOR_Y] = sy
                }
                "road_hazard_quick" -> {
                    prefs[Keys.POS_ROAD_HAZARD_X] = sx
                    prefs[Keys.POS_ROAD_HAZARD_Y] = sy
                }
            }
            val current = prefs[Keys.HOME_MIDDLE_WIDGETS_ORDER]?.split(",") ?: DEFAULT_HOME_MIDDLE_WIDGETS_ORDER
            prefs[Keys.HOME_MIDDLE_WIDGETS_ORDER] = bringKeyToEnd(current, DEFAULT_HOME_MIDDLE_WIDGETS_ORDER, widgetKey).joinToString(",")
        }
    }

    suspend fun resetMiddleWidgetPosition(widgetKey: String) {
        updatePrefs { prefs ->
            when (widgetKey) {
                "vehicle_hero" -> {
                    prefs.remove(Keys.POS_CAR_X)
                    prefs.remove(Keys.POS_CAR_Y)
                }
                "speedometer" -> {
                    prefs.remove(Keys.POS_SPEED_X)
                    prefs.remove(Keys.POS_SPEED_Y)
                }
                "prayer_qibla" -> {
                    prefs.remove(Keys.POS_PRAYER_X)
                    prefs.remove(Keys.POS_PRAYER_Y)
                }
                "weather_widget" -> {
                    prefs.remove(Keys.POS_WEATHER_X)
                    prefs.remove(Keys.POS_WEATHER_Y)
                }
                "vehicle_badge" -> {
                    prefs.remove(Keys.POS_VEHICLE_BADGE_X)
                    prefs.remove(Keys.POS_VEHICLE_BADGE_Y)
                }
                "themes_4k" -> {
                    prefs.remove(Keys.POS_THEMES_4K_X)
                    prefs.remove(Keys.POS_THEMES_4K_Y)
                }
                "smart_advisor" -> {
                    prefs.remove(Keys.POS_SMART_ADVISOR_X)
                    prefs.remove(Keys.POS_SMART_ADVISOR_Y)
                    prefs[Keys.HOME_SMART_ADVISOR_SCALE] = 0.90f
                }
                "road_hazard_quick" -> {
                    prefs.remove(Keys.POS_ROAD_HAZARD_X)
                    prefs.remove(Keys.POS_ROAD_HAZARD_Y)
                    prefs[Keys.HOME_ROAD_HAZARD_SCALE] = 0.90f
                }
            }
        }
    }

    suspend fun bringMiddleWidgetToFront(widgetKey: String) {
        updatePrefs { prefs ->
            val current = prefs[Keys.HOME_MIDDLE_WIDGETS_ORDER]?.split(",") ?: DEFAULT_HOME_MIDDLE_WIDGETS_ORDER
            prefs[Keys.HOME_MIDDLE_WIDGETS_ORDER] = bringKeyToEnd(current, DEFAULT_HOME_MIDDLE_WIDGETS_ORDER, widgetKey).joinToString(",")
        }
    }

    suspend fun setHomeWidgetVisible(widgetKey: String, visible: Boolean) {
        updatePrefs { prefs ->
            when (widgetKey) {
                "vehicle_hero" -> prefs[Keys.SHOW_HOME_VEHICLE_HERO] = visible
                "speedometer" -> prefs[Keys.SHOW_HOME_SPEEDOMETER] = visible
                "prayer_qibla" -> prefs[Keys.SHOW_HOME_PRAYER_WIDGET] = visible
                "weather_widget" -> prefs[Keys.SHOW_HOME_WEATHER_WIDGET] = visible
                "vehicle_badge" -> prefs[Keys.SHOW_HOME_VEHICLE_BADGE] = visible
                "themes_4k" -> prefs[Keys.SHOW_HOME_THEMES_SHORTCUT] = visible
                "smart_advisor" -> prefs[Keys.SHOW_HOME_SMART_ADVISOR] = visible
                "road_hazard_quick" -> prefs[Keys.SHOW_HOME_ROAD_HAZARD] = visible
                "trip_meter" -> prefs[Keys.SHOW_HOME_TRIP_METER] = visible
                "tile_engine_temp" -> prefs[Keys.SHOW_TILE_ENGINE_TEMP] = visible
                "tile_gearbox_temp" -> prefs[Keys.SHOW_TILE_GEARBOX_TEMP] = visible
                "tile_tire_pressure" -> prefs[Keys.SHOW_TILE_TIRE_PRESSURE] = visible
                "tile_maintenance" -> prefs[Keys.SHOW_TILE_MAINTENANCE] = visible
                "tile_navigation" -> prefs[Keys.SHOW_TILE_NAVIGATION] = visible
            }
        }
    }

    suspend fun setTopIconVisible(iconKey: String, visible: Boolean) {
        updatePrefs { prefs ->
            when (iconKey) {
                "layout_editor" -> prefs[Keys.SHOW_TOP_LAYOUT_EDITOR] = visible
                "compass" -> prefs[Keys.SHOW_TOP_COMPASS] = visible
                "weather" -> prefs[Keys.SHOW_TOP_WEATHER] = visible
                "dimensions" -> prefs[Keys.SHOW_TOP_DIMENSIONS] = visible
                "connectivity" -> prefs[Keys.SHOW_TOP_CONNECTIVITY] = visible
                "mini_map" -> prefs[Keys.SHOW_TOP_MINI_MAP] = visible
            }
        }
    }

    suspend fun resetLayoutToDefault() {
        updatePrefs { prefs ->
            prefs[Keys.PHONE_TAB_MIGRATED] = true
            prefs[Keys.VISIBLE_DOCK_TABS] = DEFAULT_DOCK_TABS_ORDER.joinToString(",")
            prefs[Keys.HOME_BOTTOM_TILES_ORDER] = DEFAULT_HOME_BOTTOM_TILES_ORDER.joinToString(",")
            prefs[Keys.HOME_MIDDLE_WIDGETS_ORDER] = DEFAULT_HOME_MIDDLE_WIDGETS_ORDER.joinToString(",")
            prefs[Keys.TOP_BAR_ICONS_ORDER] = DEFAULT_TOP_BAR_ICONS_ORDER.joinToString(",")
            prefs.remove(Keys.POS_CAR_X)
            prefs.remove(Keys.POS_CAR_Y)
            prefs.remove(Keys.POS_SPEED_X)
            prefs.remove(Keys.POS_SPEED_Y)
            prefs.remove(Keys.POS_PRAYER_X)
            prefs.remove(Keys.POS_PRAYER_Y)
            prefs.remove(Keys.POS_WEATHER_X)
            prefs.remove(Keys.POS_WEATHER_Y)
            prefs.remove(Keys.POS_VEHICLE_BADGE_X)
            prefs.remove(Keys.POS_VEHICLE_BADGE_Y)
            prefs.remove(Keys.POS_THEMES_4K_X)
            prefs.remove(Keys.POS_THEMES_4K_Y)
            prefs.remove(Keys.POS_SMART_ADVISOR_X)
            prefs.remove(Keys.POS_SMART_ADVISOR_Y)
            prefs.remove(Keys.POS_ROAD_HAZARD_X)
            prefs.remove(Keys.POS_ROAD_HAZARD_Y)
            prefs[Keys.SHOW_HOME_VEHICLE_HERO] = true
            prefs[Keys.SHOW_HOME_SPEEDOMETER] = true
            prefs[Keys.SHOW_HOME_PRAYER_WIDGET] = true
            prefs[Keys.SHOW_HOME_WEATHER_WIDGET] = true
            prefs[Keys.SHOW_HOME_VEHICLE_BADGE] = true
            prefs[Keys.SHOW_HOME_THEMES_SHORTCUT] = true
            prefs[Keys.SHOW_HOME_SMART_ADVISOR] = true
            prefs[Keys.SHOW_HOME_ROAD_HAZARD] = true
            prefs[Keys.SHOW_HOME_TRIP_METER] = true
            prefs[Keys.HOME_CAR_SCALE] = 1.04f
            prefs[Keys.HOME_PRAYER_SCALE] = 0.88f
            prefs[Keys.HOME_WEATHER_SCALE] = 1.0f
            prefs[Keys.HOME_VEHICLE_BADGE_SCALE] = 1.0f
            prefs[Keys.HOME_THEMES_SHORTCUT_SCALE] = 1.0f
            prefs[Keys.HOME_SMART_ADVISOR_SCALE] = 0.90f
            prefs[Keys.HOME_ROAD_HAZARD_SCALE] = 0.90f
            prefs[Keys.SPEEDOMETER_CUSTOM_SCALE] = 1.18f
            prefs[Keys.SHOW_TILE_ENGINE_TEMP] = true
            prefs[Keys.SHOW_TILE_GEARBOX_TEMP] = true
            prefs[Keys.SHOW_TILE_TIRE_PRESSURE] = true
            prefs[Keys.SHOW_TILE_MAINTENANCE] = true
            prefs[Keys.SHOW_TILE_NAVIGATION] = false
            prefs[Keys.SHOW_TOP_LAYOUT_EDITOR] = true
            prefs[Keys.SHOW_TOP_COMPASS] = true
            prefs[Keys.SHOW_TOP_WEATHER] = true
            prefs[Keys.SHOW_TOP_DIMENSIONS] = true
            prefs[Keys.SHOW_TOP_CONNECTIVITY] = true
            prefs[Keys.SHOW_TOP_MINI_MAP] = true
        }
    }

    suspend fun setBackgroundScene(scene: CockpitBackgroundScene) {
        updatePrefs { it[Keys.BACKGROUND_SCENE] = scene.id }
    }

    suspend fun setAccentTheme(theme: CockpitAccentTheme) {
        updatePrefs {
            it[Keys.ACCENT_THEME] = theme.id
            it.remove(Keys.CUSTOM_ACCENT_COLOR_ARGB)
        }
    }

    suspend fun applyReadyThemePreset(preset: ReadyThemePreset) {
        updatePrefs { prefs ->
            prefs[Keys.UI_STYLE_PRESET] = preset.uiStylePreset.id
            prefs[Keys.ACCENT_THEME] = preset.accent.id
            prefs[Keys.SPEEDOMETER_STYLE] = preset.speedometerStyle.id
            prefs[Keys.HUD_BG_STYLE] = preset.hudBackgroundStyle.id
            prefs[Keys.HUD_BG_ALPHA] = preset.hudBackgroundAlpha.coerceIn(0.05f, 0.85f)
            prefs[Keys.TAB_BG_ALPHA] = (preset.hudBackgroundAlpha + 0.06f).coerceIn(0.05f, 0.88f)
            prefs[Keys.SPEEDOMETER_BAR_COLOR] = preset.barColorPreset.id
            prefs[Keys.FONT_FAMILY_PRESET] = preset.fontFamilyPreset.id
            prefs[Keys.FONT_COLOR_PRESET] = preset.fontColorPreset.id
            prefs.remove(Keys.CUSTOM_ACCENT_COLOR_ARGB)
            prefs.remove(Keys.TOP_ICONS_COLOR_ARGB)
            prefs.remove(Keys.MIDDLE_ICONS_COLOR_ARGB)
            prefs.remove(Keys.BOTTOM_BAR_UNIFIED_COLOR_ARGB)
            if (preset.tabColors.size >= 5) {
                prefs[Keys.TAB_COLOR_APPS] = preset.tabColors[0].toArgb().toLong()
                prefs[Keys.TAB_COLOR_NAV] = preset.tabColors[1].toArgb().toLong()
                prefs[Keys.TAB_COLOR_MEDIA] = preset.tabColors[2].toArgb().toLong()
                prefs[Keys.TAB_COLOR_MAINT] = preset.tabColors[0].toArgb().toLong()
                prefs[Keys.TAB_COLOR_VEHICLE] = preset.tabColors[3].toArgb().toLong()
                prefs[Keys.TAB_COLOR_CUSTOM] = preset.tabColors[4].toArgb().toLong()
                prefs[Keys.TAB_COLOR_PHONE] = preset.tabColors[2].toArgb().toLong()
            }
        }
    }

    suspend fun setTabColor(route: String, color: Color) {
        val argb = color.toArgb().toLong()
        updatePrefs { prefs ->
            prefs.remove(Keys.BOTTOM_BAR_UNIFIED_COLOR_ARGB)
            when (route) {
                "apps" -> prefs[Keys.TAB_COLOR_APPS] = argb
                "navigation" -> prefs[Keys.TAB_COLOR_NAV] = argb
                "media" -> prefs[Keys.TAB_COLOR_MEDIA] = argb
                "maintenance" -> prefs[Keys.TAB_COLOR_MAINT] = argb
                "vehicle" -> prefs[Keys.TAB_COLOR_VEHICLE] = argb
                "customize" -> prefs[Keys.TAB_COLOR_CUSTOM] = argb
                "phone" -> prefs[Keys.TAB_COLOR_PHONE] = argb
            }
        }
    }

    suspend fun setAllTabsColor(color: Color) {
        val argb = color.toArgb().toLong()
        updatePrefs { prefs ->
            prefs[Keys.BOTTOM_BAR_UNIFIED_COLOR_ARGB] = argb
            prefs[Keys.TAB_COLOR_APPS] = argb
            prefs[Keys.TAB_COLOR_NAV] = argb
            prefs[Keys.TAB_COLOR_MEDIA] = argb
            prefs[Keys.TAB_COLOR_MAINT] = argb
            prefs[Keys.TAB_COLOR_VEHICLE] = argb
            prefs[Keys.TAB_COLOR_CUSTOM] = argb
            prefs[Keys.TAB_COLOR_PHONE] = argb
        }
    }

    suspend fun setCarOrientation(yawDeg: Float, pitchDeg: Float) {
        val safeYaw = finiteFloat(yawDeg, 135f)
        val normYaw = ((safeYaw % 360f) + 360f) % 360f
        val clampedPitch = finiteFloat(pitchDeg, 0f).coerceIn(-12f, 14f)
        updatePrefs {
            it[Keys.CAR_YAW_DEG] = normYaw
            it[Keys.CAR_PITCH_DEG] = clampedPitch
        }
    }

    suspend fun setCustomAccentColor(color: Color?) {
        updatePrefs { prefs ->
            if (color == null) {
                prefs.remove(Keys.CUSTOM_ACCENT_COLOR_ARGB)
            } else {
                prefs[Keys.CUSTOM_ACCENT_COLOR_ARGB] = color.toArgb().toLong()
                prefs[Keys.SPEEDOMETER_BAR_COLOR] = SpeedometerBarColorPreset.THEME_AUTO.id
            }
        }
    }

    suspend fun setTopIconsColor(color: Color?) {
        updatePrefs { prefs ->
            if (color == null) prefs.remove(Keys.TOP_ICONS_COLOR_ARGB)
            else prefs[Keys.TOP_ICONS_COLOR_ARGB] = color.toArgb().toLong()
        }
    }

    suspend fun setMiddleIconsColor(color: Color?) {
        updatePrefs { prefs ->
            if (color == null) {
                prefs.remove(Keys.MIDDLE_ICONS_COLOR_ARGB)
            } else {
                prefs[Keys.MIDDLE_ICONS_COLOR_ARGB] = color.toArgb().toLong()
                prefs[Keys.SPEEDOMETER_BAR_COLOR] = SpeedometerBarColorPreset.THEME_AUTO.id
            }
        }
    }

    suspend fun setBottomBarUnifiedColor(color: Color?) {
        updatePrefs { prefs ->
            if (color == null) {
                prefs.remove(Keys.BOTTOM_BAR_UNIFIED_COLOR_ARGB)
            } else {
                val argb = color.toArgb().toLong()
                prefs[Keys.BOTTOM_BAR_UNIFIED_COLOR_ARGB] = argb
                prefs[Keys.TAB_COLOR_APPS] = argb
                prefs[Keys.TAB_COLOR_NAV] = argb
                prefs[Keys.TAB_COLOR_MEDIA] = argb
                prefs[Keys.TAB_COLOR_MAINT] = argb
                prefs[Keys.TAB_COLOR_VEHICLE] = argb
                prefs[Keys.TAB_COLOR_CUSTOM] = argb
                prefs[Keys.TAB_COLOR_PHONE] = argb
            }
        }
    }

    suspend fun setUnifiedAllColors(color: Color) {
        val argb = color.toArgb().toLong()
        updatePrefs { prefs ->
            prefs[Keys.CUSTOM_ACCENT_COLOR_ARGB] = argb
            prefs[Keys.TOP_ICONS_COLOR_ARGB] = argb
            prefs[Keys.MIDDLE_ICONS_COLOR_ARGB] = argb
            prefs[Keys.BOTTOM_BAR_UNIFIED_COLOR_ARGB] = argb
            prefs[Keys.SPEEDOMETER_BAR_COLOR] = SpeedometerBarColorPreset.THEME_AUTO.id
            prefs[Keys.TAB_COLOR_APPS] = argb
            prefs[Keys.TAB_COLOR_NAV] = argb
            prefs[Keys.TAB_COLOR_MEDIA] = argb
            prefs[Keys.TAB_COLOR_MAINT] = argb
            prefs[Keys.TAB_COLOR_VEHICLE] = argb
            prefs[Keys.TAB_COLOR_CUSTOM] = argb
            prefs[Keys.TAB_COLOR_PHONE] = argb
        }
    }

    suspend fun resetCustomColorsToThemeDefault() {
        updatePrefs { prefs ->
            prefs.remove(Keys.CUSTOM_ACCENT_COLOR_ARGB)
            prefs.remove(Keys.TOP_ICONS_COLOR_ARGB)
            prefs.remove(Keys.MIDDLE_ICONS_COLOR_ARGB)
            prefs.remove(Keys.BOTTOM_BAR_UNIFIED_COLOR_ARGB)
            val uiStyle = CockpitUiStylePreset.fromId(
                prefs[Keys.UI_STYLE_PRESET] ?: CockpitUiStylePreset.CLASSIC_GOLD_PILL.id
            )
            val matchingPreset = ReadyThemePresets.presets.firstOrNull { it.uiStylePreset == uiStyle }
            if (matchingPreset != null) {
                prefs[Keys.SPEEDOMETER_BAR_COLOR] = matchingPreset.barColorPreset.id
                if (matchingPreset.tabColors.size >= 5) {
                    prefs[Keys.TAB_COLOR_APPS] = matchingPreset.tabColors[0].toArgb().toLong()
                    prefs[Keys.TAB_COLOR_NAV] = matchingPreset.tabColors[1].toArgb().toLong()
                    prefs[Keys.TAB_COLOR_MEDIA] = matchingPreset.tabColors[2].toArgb().toLong()
                    prefs[Keys.TAB_COLOR_MAINT] = matchingPreset.tabColors[0].toArgb().toLong()
                    prefs[Keys.TAB_COLOR_VEHICLE] = matchingPreset.tabColors[3].toArgb().toLong()
                    prefs[Keys.TAB_COLOR_CUSTOM] = matchingPreset.tabColors[4].toArgb().toLong()
                    prefs[Keys.TAB_COLOR_PHONE] = matchingPreset.tabColors[2].toArgb().toLong()
                }
            } else {
                prefs[Keys.SPEEDOMETER_BAR_COLOR] = SpeedometerBarColorPreset.THEME_AUTO.id
                prefs.remove(Keys.TAB_COLOR_APPS)
                prefs.remove(Keys.TAB_COLOR_NAV)
                prefs.remove(Keys.TAB_COLOR_MEDIA)
                prefs.remove(Keys.TAB_COLOR_MAINT)
                prefs.remove(Keys.TAB_COLOR_VEHICLE)
                prefs.remove(Keys.TAB_COLOR_CUSTOM)
                prefs.remove(Keys.TAB_COLOR_PHONE)
            }
        }
    }

    suspend fun setSpeedometerStyle(style: SpeedometerStyle) {
        updatePrefs { it[Keys.SPEEDOMETER_STYLE] = style.id }
    }

    suspend fun setSpeedometerBarColorPreset(preset: SpeedometerBarColorPreset) {
        updatePrefs { it[Keys.SPEEDOMETER_BAR_COLOR] = preset.id }
    }

    suspend fun setSpeedometerSize(size: SpeedometerSize) {
        val mappedScale = when (size) {
            SpeedometerSize.SMALL -> 0.90f
            SpeedometerSize.MEDIUM -> 1.25f
            SpeedometerSize.LARGE -> 1.55f
        }
        updatePrefs {
            it[Keys.SPEEDOMETER_SIZE] = size.id
            it[Keys.SPEEDOMETER_CUSTOM_SCALE] = mappedScale
        }
    }

    suspend fun setSpeedometerCustomScale(scale: Float) {
        val clamped = clampMiddleWidgetScale(scale, "speedometer")
        val nearestSize = when {
            clamped < 1.05f -> SpeedometerSize.SMALL
            clamped > 1.38f -> SpeedometerSize.LARGE
            else -> SpeedometerSize.MEDIUM
        }
        updatePrefs {
            it[Keys.SPEEDOMETER_CUSTOM_SCALE] = clamped
            it[Keys.SPEEDOMETER_SIZE] = nearestSize.id
        }
    }

    suspend fun setVehicleName(name: String) {
        val cleaned = name.trim().take(48).ifEmpty { "ثيم سيارتك الذكي" }
        updatePrefs { it[Keys.VEHICLE_NAME] = cleaned }
    }

    suspend fun setHudBackgroundStyle(style: HudBackgroundStyle) {
        updatePrefs { it[Keys.HUD_BG_STYLE] = style.id }
    }

    suspend fun setHudBackgroundAlpha(alpha: Float) {
        updatePrefs { it[Keys.HUD_BG_ALPHA] = finiteFloat(alpha, 0.28f).coerceIn(0.05f, 0.85f) }
    }

    suspend fun setTabBackgroundAlpha(alpha: Float) {
        updatePrefs { it[Keys.TAB_BG_ALPHA] = finiteFloat(alpha, 0.34f).coerceIn(0.05f, 0.88f) }
    }

    suspend fun setAllTransparency(alpha: Float) {
        val clamped = finiteFloat(alpha, 0.28f).coerceIn(0.05f, 0.85f)
        updatePrefs {
            it[Keys.HUD_BG_ALPHA] = clamped
            it[Keys.TAB_BG_ALPHA] = clamped
        }
    }

    suspend fun setCompassCustomScale(scale: Float) {
        updatePrefs { it[Keys.COMPASS_CUSTOM_SCALE] = finiteFloat(scale, 1.0f).coerceIn(0.78f, 1.45f) }
    }

    suspend fun setEyeComfortLevel(level: Float) {
        updatePrefs { it[Keys.EYE_COMFORT_LEVEL] = finiteFloat(level, 0.08f).coerceIn(0f, 0.5f) }
    }

    suspend fun setSelectedCityId(cityId: String) {
        updatePrefs { it[Keys.SELECTED_CITY_ID] = cityId }
    }

    suspend fun setTirePressureUnit(unit: TirePressureUnit) {
        updatePrefs { it[Keys.TIRE_PRESSURE_UNIT] = unit.id }
    }

    suspend fun setSpeedLimitKmh(limit: Int) {
        updatePrefs { it[Keys.SPEED_LIMIT_KMH] = limit.coerceIn(40, 200) }
    }

    suspend fun setGpsAutoSpeedLimit(enabled: Boolean) {
        updatePrefs { it[Keys.GPS_AUTO_SPEED_LIMIT] = enabled }
    }

    suspend fun setSpeedAlertSoundEnabled(enabled: Boolean) {
        updatePrefs { it[Keys.SPEED_ALERT_SOUND_ENABLED] = enabled }
    }

    suspend fun setScreenDimensionMode(mode: ScreenDimensionMode) {
        updatePrefs { it[Keys.SCREEN_DIMENSION_MODE] = mode.id }
    }

    suspend fun setAutoUiScale(auto: Boolean) {
        updatePrefs { it[Keys.AUTO_UI_SCALE] = auto }
    }

    suspend fun setManualUiScale(scale: Float) {
        updatePrefs {
            it[Keys.AUTO_UI_SCALE] = false
            it[Keys.MANUAL_UI_SCALE] = finiteFloat(scale, 1.0f).coerceIn(0.82f, 1.20f)
        }
    }

    suspend fun setCarSplitRatio(ratio: Float) {
        updatePrefs { it[Keys.CAR_SPLIT_RATIO] = finiteFloat(ratio, 0.50f).coerceIn(0.36f, 0.64f) }
    }

    suspend fun setScreenMarginDp(marginDp: Int) {
        updatePrefs { it[Keys.SCREEN_MARGIN_DP] = marginDp.coerceIn(0, 28) }
    }

    suspend fun setLeftDockSafePaddingDp(paddingDp: Int) {
        updatePrefs { it[Keys.LEFT_DOCK_SAFE_PADDING_DP] = paddingDp.coerceIn(0, 110) }
    }

    suspend fun setTopBarAutoMode(auto: Boolean) {
        updatePrefs { it[Keys.TOP_BAR_AUTO_MODE] = auto }
    }

    suspend fun setTopBarIconsAlignment(alignment: TopIconsAlignment) {
        updatePrefs {
            it[Keys.TOP_BAR_ICONS_ALIGNMENT] = alignment.id
            if (alignment != TopIconsAlignment.AUTO) {
                it[Keys.TOP_BAR_AUTO_MODE] = false
            } else {
                it[Keys.TOP_BAR_AUTO_MODE] = true
            }
        }
    }

    suspend fun setTopBarIconsScale(scale: Float) {
        updatePrefs {
            it[Keys.TOP_BAR_AUTO_MODE] = false
            it[Keys.TOP_BAR_ICONS_SCALE] = clampBarIconScale(scale)
        }
    }

    suspend fun setMiddleBarIconsScale(scale: Float) {
        updatePrefs {
            it[Keys.MIDDLE_BAR_ICONS_SCALE] = clampBarIconScale(scale)
        }
    }

    suspend fun setBottomBarIconsScale(scale: Float) {
        updatePrefs {
            it[Keys.BOTTOM_BAR_ICONS_SCALE] = clampBarIconScale(scale)
        }
    }

    suspend fun setAllBarsIconsScale(scale: Float) {
        val clamped = clampBarIconScale(scale)
        updatePrefs {
            it[Keys.TOP_BAR_AUTO_MODE] = false
            it[Keys.TOP_BAR_ICONS_SCALE] = clamped
            it[Keys.MIDDLE_BAR_ICONS_SCALE] = clamped
            it[Keys.BOTTOM_BAR_ICONS_SCALE] = clamped
        }
    }

    suspend fun resetBarsIconsScaleToDefault() {
        updatePrefs {
            it[Keys.TOP_BAR_AUTO_MODE] = true
            it[Keys.TOP_BAR_ICONS_SCALE] = 1.08f
            it[Keys.MIDDLE_BAR_ICONS_SCALE] = 1.10f
            it[Keys.BOTTOM_BAR_ICONS_SCALE] = 1.12f
        }
    }

    suspend fun setFontFamilyPreset(preset: CockpitFontFamilyPreset) {
        updatePrefs { it[Keys.FONT_FAMILY_PRESET] = preset.id }
    }

    suspend fun setFontScaleMultiplier(scale: Float) {
        updatePrefs { it[Keys.FONT_SCALE_MULTIPLIER] = finiteFloat(scale, 1.12f).coerceIn(0.92f, 1.36f) }
    }

    suspend fun setBoldTextEnabled(enabled: Boolean) {
        updatePrefs { it[Keys.BOLD_TEXT_ENABLED] = enabled }
    }

    suspend fun setFontColorPreset(preset: CockpitTextColorPreset) {
        updatePrefs { it[Keys.FONT_COLOR_PRESET] = preset.id }
    }

    suspend fun setObdAutoConnect(enabled: Boolean) {
        updatePrefs { it[Keys.OBD_AUTO_CONNECT] = enabled }
    }

    suspend fun setObdAdapterType(type: ObdAdapterType) {
        updatePrefs { it[Keys.OBD_ADAPTER_TYPE] = type.id }
    }

    suspend fun setObdPreferredDevice(name: String, address: String) {
        updatePrefs {
            it[Keys.OBD_DEVICE_NAME] = name.trim().take(64)
            it[Keys.OBD_DEVICE_ADDRESS] = address.trim().take(64)
        }
    }

    suspend fun setObdWifiEndpoint(host: String, port: Int) {
        val safeHost = host.trim().takeIf { isValidObdWifiHost(it) } ?: "192.168.0.10"
        updatePrefs {
            it[Keys.OBD_WIFI_HOST] = safeHost
            it[Keys.OBD_WIFI_PORT] = port.coerceIn(1, 65535)
        }
    }

    suspend fun resetScreenDimensionsToAuto() {
        updatePrefs {
            it[Keys.SCREEN_DIMENSION_MODE] = ScreenDimensionMode.AUTO.id
            it[Keys.AUTO_UI_SCALE] = true
            it[Keys.MANUAL_UI_SCALE] = 1.0f
            it[Keys.CAR_SPLIT_RATIO] = 0.50f
            it[Keys.SCREEN_MARGIN_DP] = 0
            it[Keys.LEFT_DOCK_SAFE_PADDING_DP] = 0
            it[Keys.TOP_BAR_AUTO_MODE] = true
            it[Keys.TOP_BAR_ICONS_ALIGNMENT] = TopIconsAlignment.LEFT.id
            it[Keys.TOP_BAR_ICONS_SCALE] = 1.08f
            it[Keys.MIDDLE_BAR_ICONS_SCALE] = 1.10f
            it[Keys.BOTTOM_BAR_ICONS_SCALE] = 1.12f
        }
    }

    suspend fun setMiniMapSizeFractions(widthFraction: Float, heightFraction: Float) {
        updatePrefs {
            it[Keys.MINI_MAP_WIDTH_FRACTION] = clampMiniMapWidthFraction(widthFraction)
            it[Keys.MINI_MAP_HEIGHT_FRACTION] = clampMiniMapHeightFraction(heightFraction)
        }
    }

    suspend fun setMiniMapAutoLaunchGoogleMaps(enabled: Boolean) {
        updatePrefs { it[Keys.MINI_MAP_AUTO_LAUNCH_GMAPS] = enabled }
    }

    suspend fun setTripBackgroundTrackingEnabled(enabled: Boolean) {
        updatePrefs { it[Keys.TRIP_BACKGROUND_TRACKING_ENABLED] = enabled }
    }

    suspend fun setEngineTempWarningC(tempC: Int) {
        updatePrefs { it[Keys.ENGINE_TEMP_WARNING_C] = tempC.coerceIn(80, 130) }
    }

    suspend fun setGearboxTempWarningC(tempC: Int) {
        updatePrefs { it[Keys.GEARBOX_TEMP_WARNING_C] = tempC.coerceIn(80, 130) }
    }

    suspend fun setTirePressureAlertPsi(psi: Int) {
        updatePrefs { it[Keys.TIRE_PRESSURE_ALERT_PSI] = psi.coerceIn(18, 29) }
    }

    suspend fun setPreferredPhoneAppPackage(packageName: String) {
        updatePrefs { it[Keys.PREFERRED_PHONE_APP_PACKAGE] = packageName.trim().take(128) }
    }

    suspend fun setPreferredNavigationAppPackage(packageName: String) {
        val clean = packageName.trim().take(128)
        if (clean.isEmpty() || clean == NAV_APP_BUILTIN_MAP || isValidDockAppPackage(clean)) {
            updatePrefs { it[Keys.PREFERRED_NAVIGATION_APP_PACKAGE] = clean }
        }
    }

    suspend fun setSelectedVehicleProfile(
        brandId: String,
        modelId: String,
        variantAr: String,
        colorId: String,
        displayName: String
    ) {
        val brand = VehicleBrand.fromId(brandId)
        val model = resolveVehicleModel(modelId)
        val color = VehicleColorOption.fromId(colorId)
        val safeVariant = variantAr.trim().take(48).ifBlank { model.variantsAr.firstOrNull() ?: "بلاك إيديشن" }
        val safeDisplayName = displayName.trim().take(48).ifBlank { buildVehicleDisplayName(model, safeVariant, color) }
        updatePrefs {
            it[Keys.SELECTED_VEHICLE_BRAND_ID] = brand.id
            it[Keys.SELECTED_VEHICLE_MODEL_ID] = model.id
            it[Keys.SELECTED_VEHICLE_VARIANT_AR] = safeVariant
            it[Keys.SELECTED_VEHICLE_COLOR_ID] = color.id
            it[Keys.VEHICLE_NAME] = safeDisplayName
        }
    }

    suspend fun setWeatherIconStyle(style: WeatherIconStyle) {
        updatePrefs { it[Keys.WEATHER_ICON_STYLE] = style.id }
    }

    suspend fun setWeatherScreenEffectStyle(style: WeatherScreenEffectStyle) {
        updatePrefs { it[Keys.WEATHER_SCREEN_EFFECT_STYLE] = style.id }
    }

    suspend fun setWeatherEffectPreviewMode(mode: WeatherEffectPreviewMode) {
        updatePrefs { it[Keys.WEATHER_EFFECT_PREVIEW_MODE] = mode.id }
    }

    suspend fun saveDeviceActivationBinding(
        deviceId: String,
        proofDigest: String,
        certDigest: String
    ) {
        updatePrefs {
            it[Keys.ACTIVATED_DEVICE_ID] = deviceId.trim().take(64)
            it[Keys.ACTIVATION_PROOF_DIGEST] = proofDigest.trim().take(128)
            it[Keys.ACTIVATION_CERT_DIGEST] = certDigest.trim().take(128)
            it[Keys.FAILED_ACTIVATION_ATTEMPTS] = 0
            it[Keys.ACTIVATION_LOCKOUT_UNTIL_MILLIS] = 0L
        }
    }

    suspend fun clearDeviceActivationBinding() {
        updatePrefs {
            it.remove(Keys.ACTIVATED_DEVICE_ID)
            it.remove(Keys.ACTIVATION_PROOF_DIGEST)
            it.remove(Keys.ACTIVATION_CERT_DIGEST)
        }
    }

    suspend fun recordFailedActivationAttempt(attempts: Int, lockoutUntilMillis: Long) {
        updatePrefs {
            it[Keys.FAILED_ACTIVATION_ATTEMPTS] = attempts.coerceIn(0, 100)
            it[Keys.ACTIVATION_LOCKOUT_UNTIL_MILLIS] = lockoutUntilMillis.coerceAtLeast(0L)
        }
    }

    suspend fun clearActivationFailures() {
        updatePrefs {
            it[Keys.FAILED_ACTIVATION_ATTEMPTS] = 0
            it[Keys.ACTIVATION_LOCKOUT_UNTIL_MILLIS] = 0L
        }
    }

    suspend fun saveCloudLicenseCache(
        uid: String,
        email: String = "",
        deviceId: String,
        proofDigest: String,
        certDigest: String,
        verifiedMillis: Long,
        status: String
    ) {
        updatePrefs {
            it[Keys.CLOUD_LICENSE_UID] = uid.trim().take(128)
            if (email.isNotBlank()) {
                it[Keys.CLOUD_LICENSE_EMAIL] = email.trim().take(160)
            }
            it[Keys.ACTIVATED_DEVICE_ID] = deviceId.trim().take(64)
            it[Keys.ACTIVATION_PROOF_DIGEST] = proofDigest.trim().take(128)
            it[Keys.ACTIVATION_CERT_DIGEST] = certDigest.trim().take(128)
            it[Keys.LAST_CLOUD_VERIFIED_MILLIS] = verifiedMillis.coerceAtLeast(0L)
            it[Keys.CLOUD_LICENSE_STATUS] = status.trim().take(32)
            it[Keys.FAILED_ACTIVATION_ATTEMPTS] = 0
            it[Keys.ACTIVATION_LOCKOUT_UNTIL_MILLIS] = 0L
        }
    }

    suspend fun clearCloudLicenseCache() {
        updatePrefs {
            it.remove(Keys.CLOUD_LICENSE_UID)
            it.remove(Keys.CLOUD_LICENSE_EMAIL)
            it.remove(Keys.LAST_CLOUD_VERIFIED_MILLIS)
            it.remove(Keys.CLOUD_LICENSE_STATUS)
            it.remove(Keys.ACTIVATED_DEVICE_ID)
            it.remove(Keys.ACTIVATION_PROOF_DIGEST)
            it.remove(Keys.ACTIVATION_CERT_DIGEST)
        }
    }

    suspend fun saveVehicleVinProfile(
        vin: String,
        make: String,
        model: String,
        year: String,
        engine: String,
        verifiedByObd: Boolean,
        todayKey: String
    ) {
        updatePrefs {
            it[Keys.VEHICLE_VIN] = vin.trim().uppercase().take(17)
            it[Keys.VEHICLE_VIN_MAKE] = make.trim().take(64)
            it[Keys.VEHICLE_VIN_MODEL] = model.trim().take(64)
            it[Keys.VEHICLE_VIN_YEAR] = year.trim().take(8)
            it[Keys.VEHICLE_VIN_ENGINE] = engine.trim().take(64)
            it[Keys.VEHICLE_VIN_VERIFIED_OBD] = verifiedByObd
            it[Keys.VIN_PROMPT_INITIAL_SHOWN] = true
            it[Keys.VIN_LAST_REMINDER_DAY_KEY] = todayKey.trim().take(16)
        }
    }

    suspend fun markVinInitialPromptDismissed(todayKey: String) {
        updatePrefs {
            it[Keys.VIN_PROMPT_INITIAL_SHOWN] = true
            it[Keys.VIN_LAST_REMINDER_DAY_KEY] = todayKey.trim().take(16)
        }
    }

    suspend fun markVinDailyReminderShown(todayKey: String) {
        updatePrefs {
            it[Keys.VIN_LAST_REMINDER_DAY_KEY] = todayKey.trim().take(16)
        }
    }

    suspend fun saveSmartAdvisorCachedReportJson(rawJson: String) {
        updatePrefs {
            it[Keys.SMART_ADVISOR_CACHED_REPORT_JSON] = rawJson.take(16_000)
        }
    }

    suspend fun setRoadHazardAlertsEnabled(enabled: Boolean) {
        updatePrefs { it[Keys.ROAD_HAZARD_ALERTS_ENABLED] = enabled }
    }

    suspend fun setRoadHazardVoiceEnabled(enabled: Boolean) {
        updatePrefs { it[Keys.ROAD_HAZARD_VOICE_ENABLED] = enabled }
    }

    suspend fun setRoadHazardBackOffsetEnabled(enabled: Boolean) {
        updatePrefs { it[Keys.ROAD_HAZARD_BACK_OFFSET_ENABLED] = enabled }
    }

    suspend fun setRoadHazardShockDetectionEnabled(enabled: Boolean) {
        updatePrefs { it[Keys.ROAD_HAZARD_SHOCK_DETECTION_ENABLED] = enabled }
    }

    suspend fun setOnboardingTourCompleted(completed: Boolean) {
        updatePrefs { it[Keys.ONBOARDING_TOUR_COMPLETED] = completed }
    }

    suspend fun setInteractiveHelpModeEnabled(enabled: Boolean) {
        updatePrefs { it[Keys.INTERACTIVE_HELP_MODE_ENABLED] = enabled }
    }

    suspend fun setPrimaryDocumentExpiryDate(type: PrimaryDocumentType, isoDate: String) {
        val normalized = VehicleDocumentsEvaluator.normalizeIsoDateOrEmpty(isoDate)
        val key = when (type) {
            PrimaryDocumentType.ISTIMARA -> Keys.ISTIMARA_EXPIRY_DATE
            PrimaryDocumentType.INSURANCE -> Keys.INSURANCE_EXPIRY_DATE
            PrimaryDocumentType.LICENSE -> Keys.LICENSE_EXPIRY_DATE
        }
        updatePrefs { prefs ->
            if (normalized.isEmpty()) {
                prefs.remove(key)
            } else {
                prefs[key] = normalized
            }
        }
    }

    suspend fun addCustomDocumentReminder(
        titleAr: String,
        expiryIsoDate: String,
        note: String = ""
    ) {
        val cleanTitle = titleAr.trim().take(64)
        val cleanDate = VehicleDocumentsEvaluator.normalizeIsoDateOrEmpty(expiryIsoDate)
        if (cleanTitle.isEmpty() || cleanDate.isEmpty()) return
        val newItem = CustomDocumentReminder(
            id = VehicleDocumentsEvaluator.newReminderId(),
            titleAr = cleanTitle,
            expiryIsoDate = cleanDate,
            note = note.trim().take(120)
        )
        updatePrefs { prefs ->
            val current = VehicleDocumentsEvaluator.parseCustomRemindersJson(
                prefs[Keys.CUSTOM_DOCUMENT_REMINDERS_JSON]
            )
            prefs[Keys.CUSTOM_DOCUMENT_REMINDERS_JSON] =
                VehicleDocumentsEvaluator.serializeCustomRemindersJson(current + newItem)
        }
    }

    suspend fun updateCustomDocumentReminder(
        id: String,
        titleAr: String,
        expiryIsoDate: String,
        note: String = ""
    ) {
        val cleanId = id.trim()
        val cleanTitle = titleAr.trim().take(64)
        val cleanDate = VehicleDocumentsEvaluator.normalizeIsoDateOrEmpty(expiryIsoDate)
        if (cleanId.isEmpty() || cleanTitle.isEmpty() || cleanDate.isEmpty()) return
        updatePrefs { prefs ->
            val current = VehicleDocumentsEvaluator.parseCustomRemindersJson(
                prefs[Keys.CUSTOM_DOCUMENT_REMINDERS_JSON]
            )
            val updated = current.map { item ->
                if (item.id == cleanId) {
                    item.copy(
                        titleAr = cleanTitle,
                        expiryIsoDate = cleanDate,
                        note = note.trim().take(120)
                    )
                } else {
                    item
                }
            }
            prefs[Keys.CUSTOM_DOCUMENT_REMINDERS_JSON] =
                VehicleDocumentsEvaluator.serializeCustomRemindersJson(updated)
        }
    }

    suspend fun deleteCustomDocumentReminder(id: String) {
        val cleanId = id.trim()
        if (cleanId.isEmpty()) return
        updatePrefs { prefs ->
            val current = VehicleDocumentsEvaluator.parseCustomRemindersJson(
                prefs[Keys.CUSTOM_DOCUMENT_REMINDERS_JSON]
            )
            val remaining = current.filterNot { it.id == cleanId }
            if (remaining.isEmpty()) {
                prefs.remove(Keys.CUSTOM_DOCUMENT_REMINDERS_JSON)
            } else {
                prefs[Keys.CUSTOM_DOCUMENT_REMINDERS_JSON] =
                    VehicleDocumentsEvaluator.serializeCustomRemindersJson(remaining)
            }
        }
    }
}
