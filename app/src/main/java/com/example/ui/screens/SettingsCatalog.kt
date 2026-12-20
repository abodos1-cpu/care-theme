package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

enum class SettingsMainTab(
    val id: String,
    val titleAr: String,
    val icon: ImageVector
) {
    VEHICLE_SMART(
        id = "vehicle_smart",
        titleAr = "السيارة والذكي",
        icon = Icons.Rounded.DirectionsCar
    ),
    LAUNCHER_UPDATES(
        id = "launcher_updates",
        titleAr = "اللانشر والتحديثات",
        icon = Icons.Rounded.SystemUpdate
    ),
    THEMES_WALLPAPERS(
        id = "themes_wallpapers",
        titleAr = "الثيمات والخلفيات",
        icon = Icons.Rounded.AutoAwesome
    ),
    COLORS_TYPOGRAPHY(
        id = "colors_typography",
        titleAr = "الألوان والخطوط",
        icon = Icons.Rounded.Palette
    ),
    GAUGES_WEATHER(
        id = "gauges_weather",
        titleAr = "العدادات والطقس",
        icon = Icons.Rounded.Speed
    ),
    SCREEN_LAYOUT(
        id = "screen_layout",
        titleAr = "الشاشة والترتيب",
        icon = Icons.Rounded.DashboardCustomize
    ),
    ALERTS_SYSTEM(
        id = "alerts_system",
        titleAr = "التنبيهات والنظام",
        icon = Icons.Rounded.NotificationsActive
    );

    fun subTabs(): List<SettingsSubTab> = SettingsSubTab.entries.filter { it.parent == this }
}

enum class SettingsSubTab(
    val id: String,
    val parent: SettingsMainTab,
    val titleAr: String,
    val icon: ImageVector
) {
    // 1. السيارة والذكي
    VEHICLE_IDENTITY(
        id = "vehicle_identity",
        parent = SettingsMainTab.VEHICLE_SMART,
        titleAr = "هوية السيارة",
        icon = Icons.Rounded.DirectionsCar
    ),
    SMART_ADVISOR_VIN(
        id = "smart_advisor_vin",
        parent = SettingsMainTab.VEHICLE_SMART,
        titleAr = "المستشار والشاصي",
        icon = Icons.Rounded.Psychology
    ),
    OBD2_CONNECTION(
        id = "obd2_connection",
        parent = SettingsMainTab.VEHICLE_SMART,
        titleAr = "قطعة OBD2",
        icon = Icons.Rounded.BluetoothConnected
    ),

    // 2. الثيمات والخلفيات
    THEMES_PACKS(
        id = "themes_packs",
        parent = SettingsMainTab.THEMES_WALLPAPERS,
        titleAr = "الثيمات الجاهزة",
        icon = Icons.Rounded.AutoAwesome
    ),
    WALLPAPERS(
        id = "wallpapers",
        parent = SettingsMainTab.THEMES_WALLPAPERS,
        titleAr = "صور الخلفية",
        icon = Icons.Rounded.Wallpaper
    ),
    GLASS_ACCENT(
        id = "glass_accent",
        parent = SettingsMainTab.THEMES_WALLPAPERS,
        titleAr = "الشفافية والإضاءة",
        icon = Icons.Rounded.Layers
    ),

    // 3. الألوان والخطوط
    BARS_COLORS(
        id = "bars_colors",
        parent = SettingsMainTab.COLORS_TYPOGRAPHY,
        titleAr = "ألوان الأشرطة",
        icon = Icons.Rounded.ColorLens
    ),
    TAB_COLORS(
        id = "tab_colors",
        parent = SettingsMainTab.COLORS_TYPOGRAPHY,
        titleAr = "ألوان التبويبات",
        icon = Icons.Rounded.Tab
    ),
    FONTS_TEXT(
        id = "fonts_text",
        parent = SettingsMainTab.COLORS_TYPOGRAPHY,
        titleAr = "الخطوط والنصوص",
        icon = Icons.Rounded.TextFormat
    ),

    // 4. العدادات والطقس
    SPEEDOMETER(
        id = "speedometer",
        parent = SettingsMainTab.GAUGES_WEATHER,
        titleAr = "عداد السرعة",
        icon = Icons.Rounded.Speed
    ),
    COMPASS_TRIP(
        id = "compass_trip",
        parent = SettingsMainTab.GAUGES_WEATHER,
        titleAr = "البوصلة والرحلات",
        icon = Icons.Rounded.Explore
    ),
    WEATHER_FX(
        id = "weather_fx",
        parent = SettingsMainTab.GAUGES_WEATHER,
        titleAr = "الطقس والمؤثرات",
        icon = Icons.Rounded.WbSunny
    ),

    // 5. الشاشة والترتيب
    SCREEN_DIMENSIONS(
        id = "screen_dimensions",
        parent = SettingsMainTab.SCREEN_LAYOUT,
        titleAr = "أبعاد الشاشة",
        icon = Icons.Rounded.AspectRatio
    ),
    ICON_SIZES(
        id = "icon_sizes",
        parent = SettingsMainTab.SCREEN_LAYOUT,
        titleAr = "أحجام الأيقونات",
        icon = Icons.Rounded.FormatSize
    ),
    LAYOUT_TABS(
        id = "layout_tabs",
        parent = SettingsMainTab.SCREEN_LAYOUT,
        titleAr = "ترتيب التبويبات",
        icon = Icons.Rounded.Tune
    ),

    // 6. التنبيهات والنظام
    ROAD_HAZARDS(
        id = "road_hazards",
        parent = SettingsMainTab.ALERTS_SYSTEM,
        titleAr = "نقاط التحذير",
        icon = Icons.Rounded.Warning
    ),
    SPEED_EYE_UNITS(
        id = "speed_eye_units",
        parent = SettingsMainTab.ALERTS_SYSTEM,
        titleAr = "السرعة والراحة",
        icon = Icons.Rounded.Brightness4
    ),
    SAFETY_LIMITS(
        id = "safety_limits",
        parent = SettingsMainTab.ALERTS_SYSTEM,
        titleAr = "الحرارة والإطارات",
        icon = Icons.Rounded.Warning
    ),
    LAUNCHER_UPDATES(
        id = "launcher_updates",
        parent = SettingsMainTab.LAUNCHER_UPDATES,
        titleAr = "اللانشر والتحديثات",
        icon = Icons.Rounded.SystemUpdate
    ),
    PROTECTION_LICENSE(
        id = "protection_license",
        parent = SettingsMainTab.ALERTS_SYSTEM,
        titleAr = "الحماية والترخيص",
        icon = Icons.Rounded.Security
    )
}

data class SettingsSearchEntry(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val mainTab: SettingsMainTab,
    val subTab: SettingsSubTab,
    val icon: ImageVector,
    val keywords: List<String>
)

object SettingsSearchCatalog {
    val entries: List<SettingsSearchEntry> = listOf(
        // 1. السيارة والذكي
        SettingsSearchEntry(
            id = "vehicle_name_model",
            titleAr = "اسم السيارة والموديل واللون ثلاثي الأبعاد",
            subtitleAr = "تعديل اسم السيارة واختيار الشركة والموديل ولون المجسم",
            mainTab = SettingsMainTab.VEHICLE_SMART,
            subTab = SettingsSubTab.VEHICLE_IDENTITY,
            icon = Icons.Rounded.DirectionsCar,
            keywords = listOf("السيارة", "اسم السيارة", "الموديل", "هافال", "تغيير السيارة", "الشعار", "المجسم", "لون السيارة", "car", "vehicle", "haval")
        ),
        SettingsSearchEntry(
            id = "smart_advisor_vin",
            titleAr = "المستشار الذكي ورقم الشاصي (VIN)",
            subtitleAr = "إدخال رقم الشاصي، حرارة المكينة والقير الطبيعية، ضغط الكفرات من الوكيل",
            mainTab = SettingsMainTab.VEHICLE_SMART,
            subTab = SettingsSubTab.SMART_ADVISOR_VIN,
            icon = Icons.Rounded.Psychology,
            keywords = listOf("المستشار", "الذكي", "الشاصي", "رقم الشاصي", "الشاص", "نصائح", "وكيل", "vin", "advisor", "ai", "شاص")
        ),
        SettingsSearchEntry(
            id = "obd2_adapter",
            titleAr = "ربط قطعة OBD2 والاتصال التلقائي",
            subtitleAr = "اختيار نوع القطعة والبلوتوث وقراءة بيانات المكينة والقير والشاصي",
            mainTab = SettingsMainTab.VEHICLE_SMART,
            subTab = SettingsSubTab.OBD2_CONNECTION,
            icon = Icons.Rounded.BluetoothConnected,
            keywords = listOf("obd", "obd2", "بلوتوث", "قطعة", "فحص", "اتصال تلقائي", "كمبيوتر", "حساسات", "bluetooth", "elm327")
        ),

        // 2. الثيمات والخلفيات
        SettingsSearchEntry(
            id = "ready_themes",
            titleAr = "الثيمات الجاهزة الكاملة (15 ثيماً)",
            subtitleAr = "تغيير شكل التبويبات والأيقونات والعداد والألوان بضغطة واحدة",
            mainTab = SettingsMainTab.THEMES_WALLPAPERS,
            subTab = SettingsSubTab.THEMES_PACKS,
            icon = Icons.Rounded.AutoAwesome,
            keywords = listOf("ثيم", "ثيمات", "الثيم", "مظهر", "شكل", "تصميم", "ستايل", "أندرويد", "theme", "style", "preset")
        ),
        SettingsSearchEntry(
            id = "background_wallpapers",
            titleAr = "صور الخلفية المستقلة (20 صورة)",
            subtitleAr = "تغيير صورة الخلفية فقط (الرياض، العلا، دبي، إسطنبول، باريس والمزيد) دون تغيير الثيم",
            mainTab = SettingsMainTab.THEMES_WALLPAPERS,
            subTab = SettingsSubTab.WALLPAPERS,
            icon = Icons.Rounded.Wallpaper,
            keywords = listOf(
                "خلفية", "خلفيات", "صورة", "صور", "منظر", "صحراء", "بر", "ليل",
                "الرياض", "المملكة", "الفيصلية", "الملك فهد", "العلا", "صخرة الفيل",
                "دبي", "برج خليفة", "إسطنبول", "البوسفور", "باريس", "برج إيفل",
                "wallpaper", "background", "scene", "riyadh", "alula", "dubai", "istanbul", "paris"
            )
        ),
        SettingsSearchEntry(
            id = "glass_transparency_accent",
            titleAr = "الشفافية والزجاج ولون الإضاءة العامة",
            subtitleAr = "ضبط شفافية الكل والعداد والتبويبات ونمط الخلفية الزجاجية ولون الإضاءة",
            mainTab = SettingsMainTab.THEMES_WALLPAPERS,
            subTab = SettingsSubTab.GLASS_ACCENT,
            icon = Icons.Rounded.Layers,
            keywords = listOf("شفافية", "زجاج", "زجاجي", "تعتيم", "إضاءة", "لون عام", "خلفية العداد", "transparency", "glass", "alpha", "accent")
        ),

        // 3. الألوان والخطوط
        SettingsSearchEntry(
            id = "bars_unified_colors",
            titleAr = "ألوان الأشرطة والأيقونات (علوي / وسطي / سفلي)",
            subtitleAr = "تلوين جميع الأشرطة معاً أو كل شريط على حدة مع تدرج لوني حر",
            mainTab = SettingsMainTab.COLORS_TYPOGRAPHY,
            subTab = SettingsSubTab.BARS_COLORS,
            icon = Icons.Rounded.ColorLens,
            keywords = listOf("ألوان", "لون", "أيقونات", "علوي", "وسطي", "سفلي", "تدرج", "تلوين", "توحيد", "color", "palette")
        ),
        SettingsSearchEntry(
            id = "individual_tab_colors",
            titleAr = "تعديل ألوان كل تبويب على حدة",
            subtitleAr = "تخصيص لون التطبيقات والخرائط والقرآن والصيانة والاتصال",
            mainTab = SettingsMainTab.COLORS_TYPOGRAPHY,
            subTab = SettingsSubTab.TAB_COLORS,
            icon = Icons.Rounded.Tab,
            keywords = listOf("لون التبويب", "تبويبات", "ألوان التبويبات", "الخرائط", "القرآن", "الصيانة", "الاتصال", "tab color")
        ),
        SettingsSearchEntry(
            id = "fonts_typography",
            titleAr = "نوع الخط وحجمه وتعريضه ولون الكتابة",
            subtitleAr = "اختيار نوع الخط وتكبير العناوين وتفعيل الخط العريض وتلوين النصوص",
            mainTab = SettingsMainTab.COLORS_TYPOGRAPHY,
            subTab = SettingsSubTab.FONTS_TEXT,
            icon = Icons.Rounded.TextFormat,
            keywords = listOf("خط", "خطوط", "الخط", "حجم الخط", "عريض", "كتابة", "نص", "نصوص", "لون الخط", "font", "typography", "bold")
        ),

        // 4. العدادات والطقس
        SettingsSearchEntry(
            id = "speedometer_settings",
            titleAr = "حجم ونمط ولون عداد السرعة",
            subtitleAr = "التحكم في مقاس العداد واختيار الشكل الاحترافي ولون شريط السرعة",
            mainTab = SettingsMainTab.GAUGES_WEATHER,
            subTab = SettingsSubTab.SPEEDOMETER,
            icon = Icons.Rounded.Speed,
            keywords = listOf("عداد", "السرعة", "عداد السرعة", "كيلو", "شريط السرعة", "حجم العداد", "speedometer", "speed", "gauge")
        ),
        SettingsSearchEntry(
            id = "compass_trip_meter",
            titleAr = "البوصلة وعداد الرحلات والتتبع بالخلفية",
            subtitleAr = "حجم البوصلة وحجم عداد الرحلات وتصفير الرحلات والحساب التلقائي",
            mainTab = SettingsMainTab.GAUGES_WEATHER,
            subTab = SettingsSubTab.COMPASS_TRIP,
            icon = Icons.Rounded.Explore,
            keywords = listOf("بوصلة", "البوصلة", "رحلات", "عداد الرحلات", "مسافة", "تصفير", "الخلفية", "compass", "trip", "odometer")
        ),
        SettingsSearchEntry(
            id = "weather_icons_effects",
            titleAr = "أشكال أيقونة الطقس ومؤثرات الأجواء",
            subtitleAr = "اختيار شكل أيقونة الطقس وتأثيرات المطر والغيوم والغبار ومعاينتها",
            mainTab = SettingsMainTab.GAUGES_WEATHER,
            subTab = SettingsSubTab.WEATHER_FX,
            icon = Icons.Rounded.WbSunny,
            keywords = listOf("طقس", "الطقس", "مطر", "غيوم", "غبار", "أجواء", "مؤثرات", "معاينة", "weather", "rain", "cloud")
        ),

        // 5. الشاشة والترتيب
        SettingsSearchEntry(
            id = "screen_dimensions",
            titleAr = "أبعاد الشاشة والمحاذاة والهوامش",
            subtitleAr = "توافق جميع شاشات السيارات والمقاس التلقائي واليدوي ومحاذاة الشريط العلوي",
            mainTab = SettingsMainTab.SCREEN_LAYOUT,
            subTab = SettingsSubTab.SCREEN_DIMENSIONS,
            icon = Icons.Rounded.AspectRatio,
            keywords = listOf("أبعاد", "الشاشة", "مقاس", "هوامش", "محاذاة", "تقسيم", "دوك", "عرض", "screen", "dimension", "scale", "margin")
        ),
        SettingsSearchEntry(
            id = "bars_icon_sizes",
            titleAr = "أحجام الأيقونات والتبويبات في جميع الأشرطة",
            subtitleAr = "تكبير وتصغير الشريط العلوي والوسطي والسفلي معاً أو بشكل منفصل",
            mainTab = SettingsMainTab.SCREEN_LAYOUT,
            subTab = SettingsSubTab.ICON_SIZES,
            icon = Icons.Rounded.FormatSize,
            keywords = listOf("حجم الأيقونات", "تكبير", "تصغير", "أحجام", "شريط علوي", "شريط سفلي", "شريط وسطي", "size", "icon size")
        ),
        SettingsSearchEntry(
            id = "layout_tabs_editor",
            titleAr = "إظهار وإخفاء وترتيب التبويبات والأيقونات",
            subtitleAr = "تخصيص عناصر الشاشة الرئيسية والشريط السفلي والعلوي والتنقل السريع",
            mainTab = SettingsMainTab.SCREEN_LAYOUT,
            subTab = SettingsSubTab.LAYOUT_TABS,
            icon = Icons.Rounded.Tune,
            keywords = listOf("ترتيب", "إخفاء", "إظهار", "تعديل", "تخطيط", "تبويبات", "ودجت", "layout", "reorder", "hide")
        ),

        // 6. التنبيهات والنظام
        SettingsSearchEntry(
            id = "road_hazards_personal",
            titleAr = "نقاط التحذير الشخصية على الطريق (أوفلاين 100%)",
            subtitleAr = "حفظ المطبات والحفر وكاميرات ساهر وتنبيهات البر مع الصوت العربي ومشاركة الحزم",
            mainTab = SettingsMainTab.ALERTS_SYSTEM,
            subTab = SettingsSubTab.ROAD_HAZARDS,
            icon = Icons.Rounded.Warning,
            keywords = listOf(
                "نقاط التحذير", "نقطة تحذير", "مطب", "مطبات", "حفرة", "حفر", "ردمية",
                "ساهر", "رادار", "كاميرا", "منعطف", "تغريز", "ابل", "سيل", "تفتيش",
                "اهتزاز", "تعويض", "مشاركة", "تصدير", "استيراد", "حزمة", "أوفلاين",
                "hazard", "bump", "pothole", "radar", "offline"
            )
        ),
        SettingsSearchEntry(
            id = "speed_eye_units",
            titleAr = "تنبيه السرعة GPS وراحة العين ووحدة الإطارات",
            subtitleAr = "السرعة التلقائية للشارع، المنبه الصوتي، التعتيم الليلي الدافئ، PSI / BAR",
            mainTab = SettingsMainTab.ALERTS_SYSTEM,
            subTab = SettingsSubTab.SPEED_EYE_UNITS,
            icon = Icons.Rounded.Brightness4,
            keywords = listOf("تنبيه السرعة", "منبه", "صوت", "gps", "شارع", "راحة العين", "ليلي", "ضوء أزرق", "وحدة", "psi", "bar", "kpa", "eye comfort")
        ),
        SettingsSearchEntry(
            id = "safety_thresholds",
            titleAr = "حدود تحذير حرارة المكينة والقير وضغط الإطارات",
            subtitleAr = "ضبط درجة تحذير المكينة والقير وإنذار انخفاض ضغط الكفرات واختباره",
            mainTab = SettingsMainTab.ALERTS_SYSTEM,
            subTab = SettingsSubTab.SAFETY_LIMITS,
            icon = Icons.Rounded.Warning,
            keywords = listOf("حرارة", "المكينة", "القير", "الكفرات", "الإطارات", "ضغط", "تحذير", "إنذار", "اختبار", "أمان", "temp", "tire", "tpms")
        ),
        SettingsSearchEntry(
            id = "launcher_and_updates",
            titleAr = "الشاشة الرئيسية (اللانشر) والتحديث المباشر",
            subtitleAr = "تعيين التطبيق كشاشة رئيسية للسيارة وتنزيل وتثبيت التحديثات مباشرة بضغطة زر",
            mainTab = SettingsMainTab.LAUNCHER_UPDATES,
            subTab = SettingsSubTab.LAUNCHER_UPDATES,
            icon = Icons.Rounded.SystemUpdate,
            keywords = listOf("لانشر", "رئيسية", "هوم", "أصلية", "تحديث", "تحديثات", "إصدار", "تنزيل", "تثبيت", "launcher", "home", "update", "apk")
        ),
        SettingsSearchEntry(
            id = "protection_and_license",
            titleAr = "الحماية السحابية وترخيص الشاشة ولوحة الإدارة",
            subtitleAr = "ربط الشاشة وحالة التفعيل وتسجيل الخروج وإدارة الأكواد للمالك",
            mainTab = SettingsMainTab.ALERTS_SYSTEM,
            subTab = SettingsSubTab.PROTECTION_LICENSE,
            icon = Icons.Rounded.Security,
            keywords = listOf("حماية", "ترخيص", "تفعيل", "كود", "أكواد", "جهاز", "سحابي", "خروج", "إدارة", "مالك", "license", "ota", "admin", "security")
        )
    )

    fun normalizeQuery(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace(Regex("[\u064B-\u065F\u0670]"), "")
            .replace(Regex("\\s+"), " ")
    }

    fun search(query: String): List<SettingsSearchEntry> {
        val normalized = normalizeQuery(query)
        if (normalized.isBlank()) return emptyList()
        val tokens = normalized.split(" ").filter { it.isNotBlank() }
        return entries.mapNotNull { entry ->
            val titleNorm = normalizeQuery(entry.titleAr)
            val subtitleNorm = normalizeQuery(entry.subtitleAr)
            val mainNorm = normalizeQuery(entry.mainTab.titleAr)
            val subNorm = normalizeQuery(entry.subTab.titleAr)
            val keywordsNorm = entry.keywords.map(::normalizeQuery)
            val combined = buildString {
                append(titleNorm).append(' ')
                append(subtitleNorm).append(' ')
                append(mainNorm).append(' ')
                append(subNorm).append(' ')
                keywordsNorm.forEach { append(it).append(' ') }
            }
            if (!tokens.all { token -> combined.contains(token) }) return@mapNotNull null
            val score = when {
                titleNorm.contains(normalized) -> 100
                keywordsNorm.any { it == normalized } -> 95
                subNorm.contains(normalized) -> 85
                keywordsNorm.any { it.contains(normalized) } -> 75
                mainNorm.contains(normalized) -> 60
                else -> 40
            }
            entry to score
        }.sortedByDescending { it.second }.map { it.first }
    }
}
