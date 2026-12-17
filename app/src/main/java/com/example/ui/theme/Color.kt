package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.preferences.CockpitFontFamilyPreset
import com.example.data.preferences.CockpitTextColorPreset
import com.example.data.preferences.HudBackgroundStyle
import com.example.data.preferences.SpeedometerBarColorPreset
import com.example.data.preferences.SpeedometerStyle

// Deep eye-comfortable obsidian & navy-carbon surfaces
val ObsidianBlack = Color(0xFF06090F)
val CockpitSurface = Color(0xFF0B1018)
val CockpitCard = Color(0xFF0F1622)
val CockpitCardElevated = Color(0xFF151F2E)
val CockpitOutline = Color(0xFF223044)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

// Semantic status colors
val StatusOptimal = Color(0xFF34D399)
val StatusCaution = Color(0xFFFBBF24)
val StatusCritical = Color(0xFFEF4444)
val StatusCool = Color(0xFF38BDF8)

enum class CockpitBackgroundScene(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val skyTop: Color,
    val skyBottom: Color,
    val horizonGlow: Color,
    val terrainDark: Color,
    val terrainMid: Color
) {
    RIYADH_TOWERS(
        id = "riyadh_towers",
        titleAr = "الرياض • المملكة والفيصلية",
        subtitleAr = "برج المملكة والفيصلية معاً مطلان على طريق الملك فهد بألوان مسائية هادئة",
        skyTop = Color(0xFF060E1F),
        skyBottom = Color(0xFF13223B),
        horizonGlow = Color(0xFFE5B84B),
        terrainDark = Color(0xFF090D16),
        terrainMid = Color(0xFF1D2434)
    ),
    ALULA_ELEPHANT(
        id = "alula_elephant",
        titleAr = "العلا • صخرة الفيل",
        subtitleAr = "صخرة الفيل بالعلا تحت سماء ليلية مرصعة بالنجوم بألوان هادئة",
        skyTop = Color(0xFF050B18),
        skyBottom = Color(0xFF1A2238),
        horizonGlow = Color(0xFFD99455),
        terrainDark = Color(0xFF0C0A09),
        terrainMid = Color(0xFF281D15)
    ),
    DUBAI_KHALIFA(
        id = "dubai_khalifa",
        titleAr = "دبي • برج خليفة",
        subtitleAr = "أفق دبي وبرج خليفة وانعكاسه الهادئ على البحيرة وقت المساء",
        skyTop = Color(0xFF050D1E),
        skyBottom = Color(0xFF12233C),
        horizonGlow = Color(0xFF93C5FD),
        terrainDark = Color(0xFF050A14),
        terrainMid = Color(0xFF15253B)
    ),
    ISTANBUL_BOSPHORUS(
        id = "istanbul_bosphorus",
        titleAr = "إسطنبول • البوسفور",
        subtitleAr = "جسر البوسفور ومآذن إسطنبول بانعكاس مسائي مريح للعين",
        skyTop = Color(0xFF0B1524),
        skyBottom = Color(0xFF243042),
        horizonGlow = Color(0xFFE0A06B),
        terrainDark = Color(0xFF0A121E),
        terrainMid = Color(0xFF1B2B3F)
    ),
    PARIS_EIFFEL(
        id = "paris_eiffel",
        titleAr = "باريس • برج إيفل",
        subtitleAr = "برج إيفل ونهر السين بإضاءة ذهبية مسائية هادئة",
        skyTop = Color(0xFF051126),
        skyBottom = Color(0xFF132747),
        horizonGlow = Color(0xFFE8C170),
        terrainDark = Color(0xFF060B16),
        terrainMid = Color(0xFF12223A)
    ),
    SANDS(
        id = "sands",
        titleAr = "الرمال",
        subtitleAr = "كثبان رملية ذهبية هادئة",
        skyTop = Color(0xFF090A0F),
        skyBottom = Color(0xFF1F170E),
        horizonGlow = Color(0xFFD4A044),
        terrainDark = Color(0xFF120C06),
        terrainMid = Color(0xFF2E2012)
    ),
    DESERT(
        id = "desert",
        titleAr = "الصحراء",
        subtitleAr = "صحراء ليلية مرصعة بالنجوم",
        skyTop = Color(0xFF060812),
        skyBottom = Color(0xFF1E1310),
        horizonGlow = Color(0xFFC26D3A),
        terrainDark = Color(0xFF100A08),
        terrainMid = Color(0xFF2B1912)
    ),
    VELVET_DUNES(
        id = "velvet_dunes",
        titleAr = "كثبان الغسق",
        subtitleAr = "رمال ليلية هادئة ومجرة صافية مريحة للعين",
        skyTop = Color(0xFF060814),
        skyBottom = Color(0xFF1D1512),
        horizonGlow = Color(0xFFE09F5A),
        terrainDark = Color(0xFF0C0A10),
        terrainMid = Color(0xFF241B19)
    ),
    EMERALD_VALLEY(
        id = "emerald_valley",
        titleAr = "الوادي الزمردي",
        subtitleAr = "بحيرة جبلية هادئة وضباب أخضر مريح ليلاً",
        skyTop = Color(0xFF040A0D),
        skyBottom = Color(0xFF0C1F1D),
        horizonGlow = Color(0xFF6EE7B7),
        terrainDark = Color(0xFF050D0D),
        terrainMid = Color(0xFF112A27)
    ),
    OBSIDIAN_SKY(
        id = "obsidian_sky",
        titleAr = "سماء الأوبسيديان",
        subtitleAr = "طريق ليلي هادئ تحت مجرة صافية بدون توهج",
        skyTop = Color(0xFF04070F),
        skyBottom = Color(0xFF101928),
        horizonGlow = Color(0xFF93C5FD),
        terrainDark = Color(0xFF060910),
        terrainMid = Color(0xFF162030)
    ),
    CEDAR_MIST(
        id = "cedar_mist",
        titleAr = "ضباب الأرز",
        subtitleAr = "غابات صنوبر داكنة وضباب فضي هادئ للعين",
        skyTop = Color(0xFF070D14),
        skyBottom = Color(0xFF142229),
        horizonGlow = Color(0xFF5EEAD4),
        terrainDark = Color(0xFF081014),
        terrainMid = Color(0xFF182C33)
    ),
    SAPPHIRE_FJORD(
        id = "sapphire_fjord",
        titleAr = "مضيق الياقوت",
        subtitleAr = "مياه زرقاء عميقة وانعكاس هادئ للقيادة الليلية",
        skyTop = Color(0xFF050C1A),
        skyBottom = Color(0xFF0D213B),
        horizonGlow = Color(0xFF60A5FA),
        terrainDark = Color(0xFF06101F),
        terrainMid = Color(0xFF122C4A)
    ),
    MOONLIT_OASIS(
        id = "moonlit_oasis",
        titleAr = "واحة القمر",
        subtitleAr = "واحة نخيل هادئة وانعكاس هلال تحت سماء صافية",
        skyTop = Color(0xFF060A18),
        skyBottom = Color(0xFF111C33),
        horizonGlow = Color(0xFFBAE6FD),
        terrainDark = Color(0xFF080E1A),
        terrainMid = Color(0xFF17253B)
    ),
    CRIMSON_CANYON(
        id = "crimson_canyon",
        titleAr = "أخدود الشفق",
        subtitleAr = "جبال رملية دافئة بغسق ناعم غير مجهد للعين",
        skyTop = Color(0xFF0B0812),
        skyBottom = Color(0xFF261519),
        horizonGlow = Color(0xFFFB923C),
        terrainDark = Color(0xFF120B0E),
        terrainMid = Color(0xFF2E1A1E)
    ),
    ALPINE_TWILIGHT(
        id = "alpine_twilight",
        titleAr = "قمم الألب الهادئة",
        subtitleAr = "قمم ثلجية وسحب فولاذية بدرجات ناعمة مريحة",
        skyTop = Color(0xFF080D16),
        skyBottom = Color(0xFF1A2533),
        horizonGlow = Color(0xFFCBD5E1),
        terrainDark = Color(0xFF0B111A),
        terrainMid = Color(0xFF202D3D)
    ),
    OCEAN_HORIZON(
        id = "ocean_horizon",
        titleAr = "أفق المحيط",
        subtitleAr = "أمواج مسائية داكنة وتوهج فيروزي لطيف للعين",
        skyTop = Color(0xFF040A14),
        skyBottom = Color(0xFF0A2433),
        horizonGlow = Color(0xFF2DD4BF),
        terrainDark = Color(0xFF05101B),
        terrainMid = Color(0xFF0E2F3F)
    ),
    AMBER_RIDGE(
        id = "amber_ridge",
        titleAr = "تلال العنبر",
        subtitleAr = "قمم جبلية داكنة مع ضباب ذهبي عنبري دافئ",
        skyTop = Color(0xFF08090F),
        skyBottom = Color(0xFF211A12),
        horizonGlow = Color(0xFFFBBF24),
        terrainDark = Color(0xFF0D0C10),
        terrainMid = Color(0xFF2A2117)
    ),
    ROYAL_NIGHT_ROAD(
        id = "royal_night_road",
        titleAr = "الطريق الليلي الملكي",
        subtitleAr = "طريق صحراوي ليلي هادئ تحت مجرة السماء الصافية",
        skyTop = Color(0xFF050A18),
        skyBottom = Color(0xFF141B2D),
        horizonGlow = Color(0xFFA78BFA),
        terrainDark = Color(0xFF070A12),
        terrainMid = Color(0xFF1A2236)
    ),
    MISTY_HIGHLANDS(
        id = "misty_highlands",
        titleAr = "مرتفعات الضباب",
        subtitleAr = "وديان خضراء هادئة مع ضباب الغسق المريح للعين",
        skyTop = Color(0xFF060E10),
        skyBottom = Color(0xFF132528),
        horizonGlow = Color(0xFF34D399),
        terrainDark = Color(0xFF071113),
        terrainMid = Color(0xFF162C2E)
    ),
    GOLDEN_HORIZON(
        id = "golden_horizon",
        titleAr = "الأفق الذهبي",
        subtitleAr = "طريق البازلت الأسود نحو شفق ذهبي برونزي ناعم",
        skyTop = Color(0xFF0B090D),
        skyBottom = Color(0xFF271A12),
        horizonGlow = Color(0xFFF59E0B),
        terrainDark = Color(0xFF0D0A0C),
        terrainMid = Color(0xFF2B1D14)
    );

    companion object {
        fun fromId(id: String): CockpitBackgroundScene =
            entries.firstOrNull { it.id == id } ?: SANDS
    }
}

enum class CockpitAccentTheme(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val primary: Color,
    val primarySoft: Color,
    val secondary: Color,
    val glow: Color
) {
    LUXURY_GOLD(
        id = "luxury_gold",
        titleAr = "ذهبي رملي فاخر",
        subtitleAr = "ذهب دافئ متناسق مع الرمال",
        primary = Color(0xFFE5B84B),
        primarySoft = Color(0x33E5B84B),
        secondary = Color(0xFFD99B4E),
        glow = Color(0xFFD4AF37)
    ),
    CYAN_CARBON(
        id = "cyan_carbon",
        titleAr = "أزرق كربوني ليلي",
        subtitleAr = "إضاءة سيان ثلجية مع كربون",
        primary = Color(0xFF22D3EE),
        primarySoft = Color(0x2E22D3EE),
        secondary = Color(0xFF38BDF8),
        glow = Color(0xFF06B6D4)
    ),
    COPPER_DESERT(
        id = "copper_desert",
        titleAr = "نحاسي صحراوي",
        subtitleAr = "برونزي دافئ لرحلات البر",
        primary = Color(0xFFF59E0B),
        primarySoft = Color(0x33F59E0B),
        secondary = Color(0xFFFB923C),
        glow = Color(0xFFD97706)
    ),
    ARCTIC_FROST(
        id = "arctic_frost",
        titleAr = "أزرق ثلجي صافي",
        subtitleAr = "أزرق جليدي هادئ للعين",
        primary = Color(0xFF7DD3FC),
        primarySoft = Color(0x337DD3FC),
        secondary = Color(0xFF93C5FD),
        glow = Color(0xFF38BDF8)
    ),
    EMERALD_COMFORT(
        id = "emerald_comfort",
        titleAr = "زمردي الغابات",
        subtitleAr = "أخضر طبيعي مريح للعين",
        primary = Color(0xFF34D399),
        primarySoft = Color(0x3334D399),
        secondary = Color(0xFF6EE7B7),
        glow = Color(0xFF10B981)
    ),
    OCEAN_TEAL(
        id = "ocean_teal",
        titleAr = "فيروزي ساحلي",
        subtitleAr = "تدرج بحري أنيق وهادئ",
        primary = Color(0xFF2DD4BF),
        primarySoft = Color(0x332DD4BF),
        secondary = Color(0xFF5EEAD4),
        glow = Color(0xFF14B8A6)
    ),
    CRIMSON_SPORT(
        id = "crimson_sport",
        titleAr = "قرمزي رياضي",
        subtitleAr = "طابع دفع رباعي جريء",
        primary = Color(0xFFFB7185),
        primarySoft = Color(0x33FB7185),
        secondary = Color(0xFFFDA4AF),
        glow = Color(0xFFE11D48)
    ),
    TITANIUM_SILVER(
        id = "titanium_silver",
        titleAr = "تيتانيوم فضي",
        subtitleAr = "رمادي معدني فخم",
        primary = Color(0xFFCBD5E1),
        primarySoft = Color(0x33CBD5E1),
        secondary = Color(0xFF94A3B8),
        glow = Color(0xFFE2E8F0)
    ),
    AURORA_MINT(
        id = "aurora_mint",
        titleAr = "نعناعي قطبي",
        subtitleAr = "أخضر شفق مضيء مريح للقيادة",
        primary = Color(0xFF34E8B6),
        primarySoft = Color(0x3334E8B6),
        secondary = Color(0xFF22D3EE),
        glow = Color(0xFF10B981)
    ),
    SAPPHIRE_MIST(
        id = "sapphire_mist",
        titleAr = "ياقوتي ضبابي",
        subtitleAr = "أزرق سماوي هادئ للرحلات الليلية",
        primary = Color(0xFF60A5FA),
        primarySoft = Color(0x3360A5FA),
        secondary = Color(0xFF38BDF8),
        glow = Color(0xFF3B82F6)
    ),
    AMETHYST_DUSK(
        id = "amethyst_dusk",
        titleAr = "أرجواني كوني",
        subtitleAr = "بنفسجي ناعم متوازن التباين",
        primary = Color(0xFFC084FC),
        primarySoft = Color(0x33C084FC),
        secondary = Color(0xFF818CF8),
        glow = Color(0xFFA855F7)
    ),
    SUNSET_BRONZE(
        id = "sunset_bronze",
        titleAr = "برونزي الغسق",
        subtitleAr = "عنبر دافئ مريح للعين ليلاً",
        primary = Color(0xFFFBBF24),
        primarySoft = Color(0x33FBBF24),
        secondary = Color(0xFFFB923C),
        glow = Color(0xFFF59E0B)
    ),
    SAGE_FOREST(
        id = "sage_forest",
        titleAr = "أخضر ضبابي",
        subtitleAr = "درجة هادئة مستوحاة من الطبيعة",
        primary = Color(0xFF6EE7B7),
        primarySoft = Color(0x336EE7B7),
        secondary = Color(0xFF2DD4BF),
        glow = Color(0xFF34D399)
    ),
    CHAMPAGNE_SILK(
        id = "champagne_silk",
        titleAr = "شامبانيا حريري",
        subtitleAr = "فخامة هادئة بدرجات ذهبية ناعمة",
        primary = Color(0xFFF3D58D),
        primarySoft = Color(0x33F3D58D),
        secondary = Color(0xFFCBD5E1),
        glow = Color(0xFFE5B84B)
    ),
    ELECTRIC_COBALT(
        id = "electric_cobalt",
        titleAr = "كوبالت ليلي",
        subtitleAr = "أزرق ساطع متناغم مع البنفسجي",
        primary = Color(0xFF38BDF8),
        primarySoft = Color(0x3338BDF8),
        secondary = Color(0xFFA78BFA),
        glow = Color(0xFF0EA5E9)
    ),
    PEARL_AQUA(
        id = "pearl_aqua",
        titleAr = "أكوا لؤلؤي",
        subtitleAr = "سماوي مائي بارد ومريح",
        primary = Color(0xFF67E8F9),
        primarySoft = Color(0x3367E8F9),
        secondary = Color(0xFF93C5FD),
        glow = Color(0xFF22D3EE)
    ),
    WARM_RUBY(
        id = "warm_ruby",
        titleAr = "ياقوت دافئ",
        subtitleAr = "أحمر مخملي ناعم لا يجهد العين",
        primary = Color(0xFFF87171),
        primarySoft = Color(0x33F87171),
        secondary = Color(0xFFFB923C),
        glow = Color(0xFFEF4444)
    ),
    SAKURA_ROSE(
        id = "sakura_rose",
        titleAr = "وردي ساكورا",
        subtitleAr = "درجة وردية هادئة أنيقة",
        primary = Color(0xFFF9A8D4),
        primarySoft = Color(0x33F9A8D4),
        secondary = Color(0xFFC4B5FD),
        glow = Color(0xFFF472B6)
    );

    companion object {
        fun fromId(id: String): CockpitAccentTheme =
            entries.firstOrNull { it.id == id } ?: LUXURY_GOLD
    }
}

data class ReadyThemePreset(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val uiStylePreset: CockpitUiStylePreset,
    val accent: CockpitAccentTheme,
    val tabColors: List<Color>,
    val speedometerStyle: SpeedometerStyle = SpeedometerStyle.CLASSIC_ANALOG,
    val hudBackgroundStyle: HudBackgroundStyle = HudBackgroundStyle.THEME_HARMONY,
    val hudBackgroundAlpha: Float = 0.28f,
    val barColorPreset: SpeedometerBarColorPreset = SpeedometerBarColorPreset.THEME_AUTO,
    val fontFamilyPreset: CockpitFontFamilyPreset = CockpitFontFamilyPreset.CAIRO,
    val fontColorPreset: CockpitTextColorPreset = CockpitTextColorPreset.THEME_HARMONY
)

object ReadyThemePresets {
    val presets = listOf(
        ReadyThemePreset(
            id = "golden_sands",
            titleAr = "1. الفخامة الذهبية الكلاسيكية",
            subtitleAr = "أيقونات كلاسيكية ناعمة وهالة دائرية • عداد عقرب فاخر",
            uiStylePreset = CockpitUiStylePreset.CLASSIC_GOLD_PILL,
            accent = CockpitAccentTheme.LUXURY_GOLD,
            tabColors = listOf(Color(0xFFE5B84B), Color(0xFFF59E0B), Color(0xFFFB923C), Color(0xFFE5B84B), Color(0xFFCBD5E1)),
            speedometerStyle = SpeedometerStyle.CLASSIC_ANALOG,
            hudBackgroundStyle = HudBackgroundStyle.WARM_AMBER,
            hudBackgroundAlpha = 0.28f,
            barColorPreset = SpeedometerBarColorPreset.ROYAL_GOLD,
            fontFamilyPreset = CockpitFontFamilyPreset.CAIRO,
            fontColorPreset = CockpitTextColorPreset.THEME_HARMONY
        ),
        ReadyThemePreset(
            id = "desert_safari",
            titleAr = "2. المدرّع 4x4 السفاري",
            subtitleAr = "أيقونات كلاسيكية واضحة وشارة مشطوفة متوازنة • عداد 4x4",
            uiStylePreset = CockpitUiStylePreset.SAFARI_ARMOR_4X4,
            accent = CockpitAccentTheme.COPPER_DESERT,
            tabColors = listOf(Color(0xFFF59E0B), Color(0xFFFB923C), Color(0xFFFB7185), Color(0xFFE5B84B), Color(0xFF94A3B8)),
            speedometerStyle = SpeedometerStyle.OFFROAD_4X4,
            hudBackgroundStyle = HudBackgroundStyle.THEME_HARMONY,
            hudBackgroundAlpha = 0.30f,
            barColorPreset = SpeedometerBarColorPreset.TURBO_ORANGE,
            fontFamilyPreset = CockpitFontFamilyPreset.TAJAWAL,
            fontColorPreset = CockpitTextColorPreset.WARM_GOLD
        ),
        ReadyThemePreset(
            id = "velvet_dunes_pro",
            titleAr = "3. الكبسولة الملكية أندرويد",
            subtitleAr = "أيقونات أندرويد ملونة • بار سفلي متصل ومقسم",
            uiStylePreset = CockpitUiStylePreset.ROYAL_CAPSULE_SILK,
            accent = CockpitAccentTheme.CHAMPAGNE_SILK,
            tabColors = listOf(Color(0xFFF3D58D), Color(0xFFE5B84B), Color(0xFFCBD5E1), Color(0xFFF3D58D), Color(0xFF94A3B8)),
            speedometerStyle = SpeedometerStyle.CHRONO_GOLD,
            hudBackgroundStyle = HudBackgroundStyle.OBSIDIAN_GLASS,
            hudBackgroundAlpha = 0.34f,
            barColorPreset = SpeedometerBarColorPreset.ROYAL_GOLD,
            fontFamilyPreset = CockpitFontFamilyPreset.ALMARAI,
            fontColorPreset = CockpitTextColorPreset.PURE_WHITE
        ),
        ReadyThemePreset(
            id = "emerald_valley_pro",
            titleAr = "4. الانسيابي الزمردي الهادئ",
            subtitleAr = "أيقونات ناعمة داخل كبسولة زجاجية مريحة • زجاج زمردي",
            uiStylePreset = CockpitUiStylePreset.EMERALD_LEAF_FLOW,
            accent = CockpitAccentTheme.SAGE_FOREST,
            tabColors = listOf(Color(0xFF6EE7B7), Color(0xFF2DD4BF), Color(0xFF34D399), Color(0xFF6EE7B7), Color(0xFFCBD5E1)),
            speedometerStyle = SpeedometerStyle.MINIMAL_HUD,
            hudBackgroundStyle = HudBackgroundStyle.EMERALD_TINT,
            hudBackgroundAlpha = 0.24f,
            barColorPreset = SpeedometerBarColorPreset.EMERALD,
            fontFamilyPreset = CockpitFontFamilyPreset.READEX,
            fontColorPreset = CockpitTextColorPreset.MINT_LIGHT
        ),
        ReadyThemePreset(
            id = "obsidian_sky_pro",
            titleAr = "5. الليلي الكلاسيكي أندرويد",
            subtitleAr = "أيقونات أندرويد صافية • كبسولة سفلية متصلة ومقسمة",
            uiStylePreset = CockpitUiStylePreset.AVIATION_STEALTH_HUD,
            accent = CockpitAccentTheme.SAPPHIRE_MIST,
            tabColors = listOf(Color(0xFF60A5FA), Color(0xFF38BDF8), Color(0xFF93C5FD), Color(0xFF60A5FA), Color(0xFFCBD5E1)),
            speedometerStyle = SpeedometerStyle.STEALTH_HUD,
            hudBackgroundStyle = HudBackgroundStyle.MIDNIGHT_BLUE,
            hudBackgroundAlpha = 0.26f,
            barColorPreset = SpeedometerBarColorPreset.NEON_CYAN,
            fontFamilyPreset = CockpitFontFamilyPreset.CAIRO,
            fontColorPreset = CockpitTextColorPreset.ICE_CYAN
        ),
        ReadyThemePreset(
            id = "cedar_mist_pro",
            titleAr = "6. الزمردي الكلاسيكي المتناغم",
            subtitleAr = "أيقونات واضحة داخل مربعات زجاجية هادئة • عداد رقمي",
            uiStylePreset = CockpitUiStylePreset.SPORT_DUOTONE_GRID,
            accent = CockpitAccentTheme.EMERALD_COMFORT,
            tabColors = listOf(Color(0xFF34D399), Color(0xFF2DD4BF), Color(0xFF6EE7B7), Color(0xFF34D399), Color(0xFF94A3B8)),
            speedometerStyle = SpeedometerStyle.DIGITAL_SPORT,
            hudBackgroundStyle = HudBackgroundStyle.EMERALD_TINT,
            hudBackgroundAlpha = 0.30f,
            barColorPreset = SpeedometerBarColorPreset.EMERALD,
            fontFamilyPreset = CockpitFontFamilyPreset.TAJAWAL,
            fontColorPreset = CockpitTextColorPreset.THEME_HARMONY
        ),
        ReadyThemePreset(
            id = "sapphire_fjord_pro",
            titleAr = "7. الكوبالت التوربيني الهادئ",
            subtitleAr = "أيقونات كلاسيكية بتوهج دائري ناعم • إطار عصري متناظر",
            uiStylePreset = CockpitUiStylePreset.TURBINE_COBALT_ORB,
            accent = CockpitAccentTheme.ELECTRIC_COBALT,
            tabColors = listOf(Color(0xFF38BDF8), Color(0xFF60A5FA), Color(0xFFA78BFA), Color(0xFF38BDF8), Color(0xFFE2E8F0)),
            speedometerStyle = SpeedometerStyle.CYBER_TURBINE,
            hudBackgroundStyle = HudBackgroundStyle.MIDNIGHT_BLUE,
            hudBackgroundAlpha = 0.32f,
            barColorPreset = SpeedometerBarColorPreset.NEON_CYAN,
            fontFamilyPreset = CockpitFontFamilyPreset.READEX,
            fontColorPreset = CockpitTextColorPreset.ICE_CYAN
        ),
        ReadyThemePreset(
            id = "moonlit_oasis_pro",
            titleAr = "8. الكريستال الهندسي الصافي",
            subtitleAr = "أيقونات Outlined كلاسيكية • إطار مشطوف ناعم مريح للعين",
            uiStylePreset = CockpitUiStylePreset.VECTOR_HEX_CRYSTAL,
            accent = CockpitAccentTheme.ARCTIC_FROST,
            tabColors = listOf(Color(0xFF7DD3FC), Color(0xFF93C5FD), Color(0xFFCBD5E1), Color(0xFF7DD3FC), Color(0xFFA78BFA)),
            speedometerStyle = SpeedometerStyle.VECTOR_HEX,
            hudBackgroundStyle = HudBackgroundStyle.PURE_CLEAR,
            hudBackgroundAlpha = 0.20f,
            barColorPreset = SpeedometerBarColorPreset.ICE_WHITE,
            fontFamilyPreset = CockpitFontFamilyPreset.CAIRO,
            fontColorPreset = CockpitTextColorPreset.PURE_WHITE
        ),
        ReadyThemePreset(
            id = "crimson_canyon_pro",
            titleAr = "9. الياقوت الرياضي المتوازن",
            subtitleAr = "أيقونات قيادة كلاسيكية بهالة دائرية • عداد GT مزدوج",
            uiStylePreset = CockpitUiStylePreset.GT_RACING_BLADE,
            accent = CockpitAccentTheme.WARM_RUBY,
            tabColors = listOf(Color(0xFFF87171), Color(0xFFFB923C), Color(0xFFFBBF24), Color(0xFFF87171), Color(0xFFCBD5E1)),
            speedometerStyle = SpeedometerStyle.GT_TWIN_RING,
            hudBackgroundStyle = HudBackgroundStyle.OBSIDIAN_GLASS,
            hudBackgroundAlpha = 0.34f,
            barColorPreset = SpeedometerBarColorPreset.SPORT_RED,
            fontFamilyPreset = CockpitFontFamilyPreset.TAJAWAL,
            fontColorPreset = CockpitTextColorPreset.PURE_WHITE
        ),
        ReadyThemePreset(
            id = "alpine_twilight_pro",
            titleAr = "10. التيتانيوم النقي أندرويد",
            subtitleAr = "أيقونات أندرويد مربعة ملونة • بار سفلي متصل ومقسم",
            uiStylePreset = CockpitUiStylePreset.TITANIUM_MINIMAL_PRO,
            accent = CockpitAccentTheme.TITANIUM_SILVER,
            tabColors = listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8), Color(0xFF7DD3FC), Color(0xFFCBD5E1), Color(0xFFE2E8F0)),
            speedometerStyle = SpeedometerStyle.LINEAR_HORIZON,
            hudBackgroundStyle = HudBackgroundStyle.PURE_CLEAR,
            hudBackgroundAlpha = 0.22f,
            barColorPreset = SpeedometerBarColorPreset.ICE_WHITE,
            fontFamilyPreset = CockpitFontFamilyPreset.ALMARAI,
            fontColorPreset = CockpitTextColorPreset.PURE_WHITE
        ),
        ReadyThemePreset(
            id = "ocean_horizon_pro",
            titleAr = "11. الفيروزي الكلاسيكي أندرويد",
            subtitleAr = "أيقونات أندرويد واضحة • بار سفلي متصل بفواصل",
            uiStylePreset = CockpitUiStylePreset.OCEAN_BOAT_GLOW,
            accent = CockpitAccentTheme.OCEAN_TEAL,
            tabColors = listOf(Color(0xFF2DD4BF), Color(0xFF67E8F9), Color(0xFF60A5FA), Color(0xFF2DD4BF), Color(0xFFCBD5E1)),
            speedometerStyle = SpeedometerStyle.NEON_ARC_PRO,
            hudBackgroundStyle = HudBackgroundStyle.MIDNIGHT_BLUE,
            hudBackgroundAlpha = 0.28f,
            barColorPreset = SpeedometerBarColorPreset.NEON_CYAN,
            fontFamilyPreset = CockpitFontFamilyPreset.READEX,
            fontColorPreset = CockpitTextColorPreset.ICE_CYAN
        ),
        ReadyThemePreset(
            id = "amber_ridge_pro",
            titleAr = "12. القوس البرونزي ريترو",
            subtitleAr = "أيقونات كلاسيكية متكاملة داخل بطاقة مستديرة • عنبر هادئ",
            uiStylePreset = CockpitUiStylePreset.RETRO_ARCH_BRASS,
            accent = CockpitAccentTheme.SUNSET_BRONZE,
            tabColors = listOf(Color(0xFFFBBF24), Color(0xFFFB923C), Color(0xFFE5B84B), Color(0xFFFBBF24), Color(0xFF94A3B8)),
            speedometerStyle = SpeedometerStyle.RETRO_APEX,
            hudBackgroundStyle = HudBackgroundStyle.WARM_AMBER,
            hudBackgroundAlpha = 0.30f,
            barColorPreset = SpeedometerBarColorPreset.TURBO_ORANGE,
            fontFamilyPreset = CockpitFontFamilyPreset.CAIRO,
            fontColorPreset = CockpitTextColorPreset.WARM_GOLD
        ),
        ReadyThemePreset(
            id = "royal_night_highway",
            titleAr = "13. المنشور الأرجواني الكوني",
            subtitleAr = "أيقونات مصممة بدقة مع هالة ليلية ناعمة • عداد RPM",
            uiStylePreset = CockpitUiStylePreset.COSMIC_BEVEL_PRISM,
            accent = CockpitAccentTheme.AMETHYST_DUSK,
            tabColors = listOf(Color(0xFFC084FC), Color(0xFF818CF8), Color(0xFF38BDF8), Color(0xFFC084FC), Color(0xFFE2E8F0)),
            speedometerStyle = SpeedometerStyle.RPM_SHIFT_PRO,
            hudBackgroundStyle = HudBackgroundStyle.OBSIDIAN_GLASS,
            hudBackgroundAlpha = 0.30f,
            barColorPreset = SpeedometerBarColorPreset.ROYAL_PURPLE,
            fontFamilyPreset = CockpitFontFamilyPreset.READEX,
            fontColorPreset = CockpitTextColorPreset.THEME_HARMONY
        ),
        ReadyThemePreset(
            id = "misty_highlands_sport",
            titleAr = "14. الزجاجي المريح أندرويد",
            subtitleAr = "أيقونات أندرويد ملونة • بار سفلي متصل ومقسم",
            uiStylePreset = CockpitUiStylePreset.AURORA_BUBBLE_FRESH,
            accent = CockpitAccentTheme.AURORA_MINT,
            tabColors = listOf(Color(0xFF34E8B6), Color(0xFF22D3EE), Color(0xFF6EE7B7), Color(0xFF34E8B6), Color(0xFFCBD5E1)),
            speedometerStyle = SpeedometerStyle.DIGITAL_SPORT,
            hudBackgroundStyle = HudBackgroundStyle.PURE_CLEAR,
            hudBackgroundAlpha = 0.19f,
            barColorPreset = SpeedometerBarColorPreset.EMERALD,
            fontFamilyPreset = CockpitFontFamilyPreset.TAJAWAL,
            fontColorPreset = CockpitTextColorPreset.MINT_LIGHT
        ),
        ReadyThemePreset(
            id = "golden_horizon_executive",
            titleAr = "15. التنفيذي الفاخر كربون",
            subtitleAr = "أيقونات تنفيذية كلاسيكية وشارة زجاجية فاخرة • كربون وذهبي",
            uiStylePreset = CockpitUiStylePreset.EXECUTIVE_TICKET_ELITE,
            accent = CockpitAccentTheme.CYAN_CARBON,
            tabColors = listOf(Color(0xFF22D3EE), Color(0xFFE5B84B), Color(0xFF38BDF8), Color(0xFFE5B84B), Color(0xFFCBD5E1)),
            speedometerStyle = SpeedometerStyle.GT_TWIN_RING,
            hudBackgroundStyle = HudBackgroundStyle.THEME_HARMONY,
            hudBackgroundAlpha = 0.25f,
            barColorPreset = SpeedometerBarColorPreset.ROYAL_GOLD,
            fontFamilyPreset = CockpitFontFamilyPreset.ALMARAI,
            fontColorPreset = CockpitTextColorPreset.PURE_WHITE
        )
    )
}

data class TabColorSwatch(val nameAr: String, val color: Color)

object TabColorSwatches {
    val swatches = listOf(
        TabColorSwatch("ذهبي", Color(0xFFE5B84B)),
        TabColorSwatch("سيان", Color(0xFF22D3EE)),
        TabColorSwatch("نحاسي", Color(0xFFF59E0B)),
        TabColorSwatch("أزرق", Color(0xFF60A5FA)),
        TabColorSwatch("زمردي", Color(0xFF34D399)),
        TabColorSwatch("فيروزي", Color(0xFF2DD4BF)),
        TabColorSwatch("قرمزي", Color(0xFFFB7185)),
        TabColorSwatch("بنفسجي", Color(0xFFA78BFA)),
        TabColorSwatch("فضي", Color(0xFFCBD5E1))
    )
}
