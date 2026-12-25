package com.example.data.preferences

import androidx.annotation.DrawableRes
import com.example.R
import java.util.Locale

enum class VehicleBrand(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    @DrawableRes val logoRes: Int
) {
    HAVAL(
        id = "haval",
        nameEn = "HAVAL",
        nameAr = "هافال",
        logoRes = R.drawable.img_haval_new_logo
    ),
    TOYOTA(
        id = "toyota",
        nameEn = "TOYOTA",
        nameAr = "تويوتا",
        logoRes = R.drawable.img_brand_toyota_logo
    ),
    NISSAN(
        id = "nissan",
        nameEn = "NISSAN",
        nameAr = "نيسان",
        logoRes = R.drawable.ic_brand_nissan
    ),
    HYUNDAI(
        id = "hyundai",
        nameEn = "HYUNDAI",
        nameAr = "هيونداي",
        logoRes = R.drawable.ic_brand_hyundai
    ),
    TANK(
        id = "tank",
        nameEn = "TANK",
        nameAr = "تانك",
        logoRes = R.drawable.ic_brand_tank
    ),
    FORD(
        id = "ford",
        nameEn = "FORD",
        nameAr = "فورد",
        logoRes = R.drawable.ic_brand_ford
    ),
    HONDA(
        id = "honda",
        nameEn = "HONDA",
        nameAr = "هوندا",
        logoRes = R.drawable.ic_brand_honda
    );

    companion object {
        fun fromId(id: String): VehicleBrand =
            entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) } ?: HAVAL
    }
}

enum class VehicleColorOption(
    val id: String,
    val labelAr: String,
    val swatchArgb: Long,
    val paintNameEn: String,
    val studioPaintCode: String
) {
    BLACK(
        id = "black",
        labelAr = "أسود",
        swatchArgb = 0xFF141820L,
        paintNameEn = "Gloss Jet Black Metallic",
        studioPaintCode = "black"
    ),
    WHITE(
        id = "white",
        labelAr = "أبيض لؤلؤي",
        swatchArgb = 0xFFF3F6FAL,
        paintNameEn = "Pearl Glacier White",
        studioPaintCode = "white"
    ),
    GREY(
        id = "grey",
        labelAr = "رصاصي",
        swatchArgb = 0xFF6B7482L,
        paintNameEn = "Magnetic Titanium Grey Metallic",
        studioPaintCode = "grey"
    ),
    SILVER(
        id = "silver",
        labelAr = "فضي",
        swatchArgb = 0xFFC5CCD6L,
        paintNameEn = "Liquid Silver Metallic",
        studioPaintCode = "silver"
    ),
    SAND(
        id = "sand",
        labelAr = "رملي / بيج",
        swatchArgb = 0xFFCBBBA0L,
        paintNameEn = "Desert Sand Beige Metallic",
        studioPaintCode = "beige"
    ),
    BLUE(
        id = "blue",
        labelAr = "أزرق كحلي",
        swatchArgb = 0xFF1E3A68L,
        paintNameEn = "Deep Sapphire Navy Blue Metallic",
        studioPaintCode = "blue"
    ),
    RED(
        id = "red",
        labelAr = "أحمر عنابي",
        swatchArgb = 0xFF8E1F28L,
        paintNameEn = "Crimson Burgundy Red Metallic",
        studioPaintCode = "red"
    );

    val isBundledCoreColor: Boolean
        get() = this == BLACK || this == WHITE || this == GREY

    companion object {
        fun fromId(id: String): VehicleColorOption =
            entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) } ?: BLACK
    }
}

data class VehicleTurntableDrawables(
    @DrawableRes val front: Int,
    @DrawableRes val frontSide: Int,
    @DrawableRes val side: Int,
    @DrawableRes val rearSide: Int,
    @DrawableRes val rear: Int
) {
    val uniqueDrawables: List<Int>
        get() = listOf(front, frontSide, side, rearSide, rear).distinct()
}

data class VehicleModelSpec(
    val id: String,
    val brand: VehicleBrand,
    val modelYearLabel: String,
    val shortTitleAr: String,
    val subtitleAr: String,
    val variantsAr: List<String>,
    @DrawableRes val primaryDrawableRes: Int,
    val nativeColor: VehicleColorOption,
    val supports360Turntable: Boolean,
    val isBundledOffline: Boolean = false,
    val makeEn: String = brand.nameEn,
    val modelEn: String = "",
    val studioYear: Int = 2025,
    val bodyStyleEn: String = "SUV",
    val searchKeywords: List<String> = emptyList()
) {
    val fullEnglishDescriptor: String
        get() = listOf(studioYear.toString(), makeEn, modelEn.ifBlank { shortTitleAr })
            .filter { it.isNotBlank() }
            .joinToString(" ")
}

data class VinVehicleMatchResult(
    val model: VehicleModelSpec,
    val confidenceAr: String,
    val isExactModelMatch: Boolean,
    val decodedLabelAr: String
)

val VEHICLE_CATALOG_MODELS: List<VehicleModelSpec> = listOf(
    // ======================== HAVAL ========================
    VehicleModelSpec(
        id = "haval_h9_2026",
        brand = VehicleBrand.HAVAL,
        modelYearLabel = "2026",
        shortTitleAr = "هافال H9 — موديل 2026",
        subtitleAr = "الشكل الجديد كلياً • عرض 360°",
        variantsAr = listOf("بلاك إيديشن", "فل كامل", "ستاندرد"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true,
        isBundledOffline = true,
        makeEn = "Haval",
        modelEn = "H9",
        studioYear = 2026,
        bodyStyleEn = "boxy full-size 4x4 off-road SUV",
        searchKeywords = listOf("haval", "h9", "2026", "2025", "هافال", "اتش 9", "gwm")
    ),
    VehicleModelSpec(
        id = "haval_h9_2022",
        brand = VehicleBrand.HAVAL,
        modelYearLabel = "2022–2024",
        shortTitleAr = "هافال H9 — عرض 360°",
        subtitleAr = "دوران تفاعلي كامل من جميع الزوايا",
        variantsAr = listOf("بلاك إيديشن", "ديجنيتي", "سوبر"),
        primaryDrawableRes = R.drawable.img_user_haval_h9,
        nativeColor = VehicleColorOption.BLACK,
        supports360Turntable = true,
        isBundledOffline = true,
        makeEn = "Haval",
        modelEn = "H9",
        studioYear = 2023,
        bodyStyleEn = "full-size 4x4 SUV",
        searchKeywords = listOf("haval", "h9", "2022", "2023", "2024", "هافال", "اتش 9", "gwm")
    ),
    VehicleModelSpec(
        id = "haval_h6_2025",
        brand = VehicleBrand.HAVAL,
        modelYearLabel = "2024–2025",
        shortTitleAr = "هافال H6",
        subtitleAr = "كروس أوفر عائلية • تحميل 360° عند الطلب",
        variantsAr = listOf("بريميوم", "أكتيف بلس", "هايبرد HEV"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.WHITE,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Haval",
        modelEn = "H6",
        studioYear = 2025,
        bodyStyleEn = "modern compact crossover SUV",
        searchKeywords = listOf("haval", "h6", "هافال", "اتش 6", "hybrid")
    ),
    VehicleModelSpec(
        id = "haval_dargo_2025",
        brand = VehicleBrand.HAVAL,
        modelYearLabel = "2024–2025",
        shortTitleAr = "هافال دارجو (Dargo)",
        subtitleAr = "دفع رباعي عصري • تحميل 360° عند الطلب",
        variantsAr = listOf("أدفنشر", "سبورت", "فل كامل"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.SAND,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Haval",
        modelEn = "Dargo",
        studioYear = 2025,
        bodyStyleEn = "rugged round-headlight off-road crossover SUV",
        searchKeywords = listOf("haval", "dargo", "big dog", "هافال", "دارجو")
    ),

    // ======================== TOYOTA ========================
    VehicleModelSpec(
        id = "toyota_prado_2014",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2014–2018",
        shortTitleAr = "تويوتا برادو 2014–2018",
        subtitleAr = "دفع رباعي حديث • عرض 360° 3D",
        variantsAr = listOf("TXL", "VXL", "VX"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2014,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true,
        isBundledOffline = true,
        makeEn = "Toyota",
        modelEn = "Land Cruiser Prado",
        studioYear = 2016,
        bodyStyleEn = "mid-size 4x4 SUV",
        searchKeywords = listOf("toyota", "prado", "j150", "2014", "2015", "2016", "2017", "2018", "تويوتا", "برادو")
    ),
    VehicleModelSpec(
        id = "toyota_prado_2012",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2012",
        shortTitleAr = "تويوتا لاندكروزر برادو 2012",
        subtitleAr = "دفع رباعي كلاسيكي • عرض 360°",
        variantsAr = listOf("TXL", "VXL", "GX"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2012,
        nativeColor = VehicleColorOption.WHITE,
        supports360Turntable = true,
        isBundledOffline = true,
        makeEn = "Toyota",
        modelEn = "Land Cruiser Prado",
        studioYear = 2012,
        bodyStyleEn = "classic 4x4 SUV",
        searchKeywords = listOf("toyota", "prado", "2010", "2011", "2012", "2013", "تويوتا", "برادو")
    ),
    VehicleModelSpec(
        id = "toyota_landcruiser_300",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2022–2026",
        shortTitleAr = "تويوتا لاندكروزر 300",
        subtitleAr = "الجيل الجديد 300 • تحميل 360° عند الطلب",
        variantsAr = listOf("GXR", "VXR", "GR-Sport"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2014,
        nativeColor = VehicleColorOption.WHITE,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Toyota",
        modelEn = "Land Cruiser 300",
        studioYear = 2025,
        bodyStyleEn = "full-size luxury 4x4 SUV",
        searchKeywords = listOf("toyota", "land cruiser", "lc300", "300", "gxr", "vxr", "تويوتا", "لاندكروزر", "شاص")
    ),
    VehicleModelSpec(
        id = "toyota_prado_2025",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2024–2026",
        shortTitleAr = "تويوتا برادو الشكل الجديد 250",
        subtitleAr = "الجيل الجديد J250 • تحميل 360° عند الطلب",
        variantsAr = listOf("TXL", "أدفنشر", "فيست إيديشن"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2014,
        nativeColor = VehicleColorOption.SAND,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Toyota",
        modelEn = "Land Cruiser Prado 250",
        studioYear = 2025,
        bodyStyleEn = "boxy retro-modern 4x4 off-road SUV",
        searchKeywords = listOf("toyota", "prado", "250", "2024", "2025", "2026", "تويوتا", "برادو")
    ),
    VehicleModelSpec(
        id = "toyota_camry_2025",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2024–2025",
        shortTitleAr = "تويوتا كامري",
        subtitleAr = "سيدان عصرية • تحميل 360° عند الطلب",
        variantsAr = listOf("LE", "GLE", "Grande هايبرد"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2014,
        nativeColor = VehicleColorOption.SILVER,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Toyota",
        modelEn = "Camry",
        studioYear = 2025,
        bodyStyleEn = "sleek mid-size 4-door sedan",
        searchKeywords = listOf("toyota", "camry", "تويوتا", "كامري", "sedan")
    ),
    VehicleModelSpec(
        id = "toyota_hilux_2025",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2022–2025",
        shortTitleAr = "تويوتا هايلكس",
        subtitleAr = "بيك أب دفع رباعي • تحميل 360° عند الطلب",
        variantsAr = listOf("SGLX دبل", "أدفنشر", "GR-Sport"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2014,
        nativeColor = VehicleColorOption.WHITE,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Toyota",
        modelEn = "Hilux Double Cab",
        studioYear = 2025,
        bodyStyleEn = "4x4 crew-cab pickup truck",
        searchKeywords = listOf("toyota", "hilux", "pickup", "تويوتا", "هايلكس", "غمارتين")
    ),
    VehicleModelSpec(
        id = "toyota_fortuner_2025",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2021–2025",
        shortTitleAr = "تويوتا فورتشنر",
        subtitleAr = "دفع رباعي عائلي • تحميل 360° عند الطلب",
        variantsAr = listOf("GX2", "VX1", "VX3 دبل"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2014,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Toyota",
        modelEn = "Fortuner",
        studioYear = 2025,
        bodyStyleEn = "mid-size 7-seater 4x4 SUV",
        searchKeywords = listOf("toyota", "fortuner", "تويوتا", "فورتشنر")
    ),

    // ======================== NISSAN ========================
    VehicleModelSpec(
        id = "nissan_patrol_y63",
        brand = VehicleBrand.NISSAN,
        modelYearLabel = "2025–2026",
        shortTitleAr = "نيسان باترول Y63 الجديد",
        subtitleAr = "الجيل الجديد كلياً • تحميل 360° عند الطلب",
        variantsAr = listOf("بلاتينيوم", "LE تيتانيوم", "برو-4X"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.WHITE,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Nissan",
        modelEn = "Patrol Y63",
        studioYear = 2025,
        bodyStyleEn = "full-size luxury 4x4 SUV",
        searchKeywords = listOf("nissan", "patrol", "armada", "y63", "2025", "2026", "نيسان", "باترول", "فتك")
    ),
    VehicleModelSpec(
        id = "nissan_patrol_y62",
        brand = VehicleBrand.NISSAN,
        modelYearLabel = "2020–2024",
        shortTitleAr = "نيسان باترول Y62 (بطل الدروب)",
        subtitleAr = "دفع رباعي V8 • تحميل 360° عند الطلب",
        variantsAr = listOf("بلاتينيوم سيتي", "نيسمو NISMO", "SE تيتانيوم"),
        primaryDrawableRes = R.drawable.img_user_haval_h9,
        nativeColor = VehicleColorOption.BLACK,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Nissan",
        modelEn = "Patrol Y62",
        studioYear = 2023,
        bodyStyleEn = "full-size 4x4 SUV",
        searchKeywords = listOf("nissan", "patrol", "y62", "nismo", "2020", "2021", "2022", "2023", "2024", "نيسان", "باترول")
    ),
    VehicleModelSpec(
        id = "nissan_altima_2025",
        brand = VehicleBrand.NISSAN,
        modelYearLabel = "2023–2025",
        shortTitleAr = "نيسان ألتيما",
        subtitleAr = "سيدان رياضية • تحميل 360° عند الطلب",
        variantsAr = listOf("S", "SV", "SL تيربو"),
        primaryDrawableRes = R.drawable.img_user_haval_h9,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Nissan",
        modelEn = "Altima",
        studioYear = 2025,
        bodyStyleEn = "mid-size sporty 4-door sedan",
        searchKeywords = listOf("nissan", "altima", "نيسان", "التيما", "ألتيما")
    ),
    VehicleModelSpec(
        id = "nissan_xtrail_2025",
        brand = VehicleBrand.NISSAN,
        modelYearLabel = "2023–2025",
        shortTitleAr = "نيسان إكس تريل (X-Trail)",
        subtitleAr = "كروس أوفر عائلية • تحميل 360° عند الطلب",
        variantsAr = listOf("S", "SV+ دفع رباعي", "SL فل كامل"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.SILVER,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Nissan",
        modelEn = "X-Trail",
        studioYear = 2025,
        bodyStyleEn = "modern family crossover SUV",
        searchKeywords = listOf("nissan", "x-trail", "xtrail", "rogue", "نيسان", "اكس تريل", "إكس تريل")
    ),

    // ======================== HYUNDAI ========================
    VehicleModelSpec(
        id = "hyundai_palisade_2025",
        brand = VehicleBrand.HYUNDAI,
        modelYearLabel = "2023–2025",
        shortTitleAr = "هيونداي باليسيد (Palisade)",
        subtitleAr = "SUV فاخرة 3 صفوف • تحميل 360° عند الطلب",
        variantsAr = listOf("سمارت", "كاليغرافي", "بريميوم"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.BLACK,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Hyundai",
        modelEn = "Palisade",
        studioYear = 2025,
        bodyStyleEn = "flagship 3-row luxury SUV",
        searchKeywords = listOf("hyundai", "palisade", "هيونداي", "هونداي", "باليسيد")
    ),
    VehicleModelSpec(
        id = "hyundai_sonata_2025",
        brand = VehicleBrand.HYUNDAI,
        modelYearLabel = "2024–2025",
        shortTitleAr = "هيونداي سوناتا",
        subtitleAr = "الشكل الجديد LED • تحميل 360° عند الطلب",
        variantsAr = listOf("فليت", "سمارت بلس", "N-Line"),
        primaryDrawableRes = R.drawable.img_user_haval_h9,
        nativeColor = VehicleColorOption.WHITE,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Hyundai",
        modelEn = "Sonata",
        studioYear = 2025,
        bodyStyleEn = "futuristic mid-size 4-door sedan with lightbar",
        searchKeywords = listOf("hyundai", "sonata", "هيونداي", "هونداي", "سوناتا")
    ),
    VehicleModelSpec(
        id = "hyundai_elantra_2025",
        brand = VehicleBrand.HYUNDAI,
        modelYearLabel = "2024–2025",
        shortTitleAr = "هيونداي إلنترا",
        subtitleAr = "سيدان اقتصادية رياضية • تحميل 360° عند الطلب",
        variantsAr = listOf("فليت", "سمارت", "بريميوم"),
        primaryDrawableRes = R.drawable.img_user_haval_h9,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Hyundai",
        modelEn = "Elantra",
        studioYear = 2025,
        bodyStyleEn = "sharp compact 4-door sedan",
        searchKeywords = listOf("hyundai", "elantra", "avante", "هيونداي", "هونداي", "النترا", "إلنترا")
    ),
    VehicleModelSpec(
        id = "hyundai_tucson_2025",
        brand = VehicleBrand.HYUNDAI,
        modelYearLabel = "2024–2025",
        shortTitleAr = "هيونداي توسان (Tucson)",
        subtitleAr = "كروس أوفر رياضية • تحميل 360° عند الطلب",
        variantsAr = listOf("سمارت", "كمفورت", "بريميوم دفع رباعي"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.SILVER,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Hyundai",
        modelEn = "Tucson",
        studioYear = 2025,
        bodyStyleEn = "sculpted compact crossover SUV",
        searchKeywords = listOf("hyundai", "tucson", "هيونداي", "هونداي", "توسان")
    ),
    VehicleModelSpec(
        id = "hyundai_santafe_2025",
        brand = VehicleBrand.HYUNDAI,
        modelYearLabel = "2024–2025",
        shortTitleAr = "هيونداي سانتافي الشكل الجديد",
        subtitleAr = "تصميم صندوقي عصري • تحميل 360° عند الطلب",
        variantsAr = listOf("سمارت", "كاليغرافي", "هايبرد"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.SAND,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Hyundai",
        modelEn = "Santa Fe",
        studioYear = 2025,
        bodyStyleEn = "boxy modern 3-row family SUV",
        searchKeywords = listOf("hyundai", "santa fe", "santafe", "هيونداي", "هونداي", "سانتافي")
    ),

    // ======================== TANK ========================
    VehicleModelSpec(
        id = "tank_500_2025",
        brand = VehicleBrand.TANK,
        modelYearLabel = "2024–2026",
        shortTitleAr = "تانك 500 (TANK 500)",
        subtitleAr = "دفع رباعي فاخر V6 تيربو • تحميل 360° عند الطلب",
        variantsAr = listOf("بلاك إيديشن", "سيجنتشر", "هايبرد HEV"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.BLACK,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "GWM Tank",
        modelEn = "Tank 500",
        studioYear = 2025,
        bodyStyleEn = "full-size luxury chrome-grille 4x4 SUV",
        searchKeywords = listOf("tank", "500", "gwm", "تانك", "تانك 500")
    ),
    VehicleModelSpec(
        id = "tank_300_2025",
        brand = VehicleBrand.TANK,
        modelYearLabel = "2023–2026",
        shortTitleAr = "تانك 300 (TANK 300)",
        subtitleAr = "أوف رود احترافي • تحميل 360° عند الطلب",
        variantsAr = listOf("تشالنجر", "كونكرر", "هايبرد"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "GWM Tank",
        modelEn = "Tank 300",
        studioYear = 2025,
        bodyStyleEn = "rugged boxy round-headlight 4x4 off-road SUV",
        searchKeywords = listOf("tank", "300", "gwm", "تانك", "تانك 300")
    ),

    // ======================== FORD ========================
    VehicleModelSpec(
        id = "ford_expedition_2025",
        brand = VehicleBrand.FORD,
        modelYearLabel = "2023–2025",
        shortTitleAr = "فورد إكسبيديشن (Expedition)",
        subtitleAr = "SUV عائلية كبيرة • تحميل 360° عند الطلب",
        variantsAr = listOf("XLT", "تيمبرلاين", "بلاتينيوم"),
        primaryDrawableRes = R.drawable.img_user_haval_h9,
        nativeColor = VehicleColorOption.BLACK,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Ford",
        modelEn = "Expedition",
        studioYear = 2025,
        bodyStyleEn = "full-size American 3-row SUV",
        searchKeywords = listOf("ford", "expedition", "فورد", "اكسبديشن", "إكسبيديشن")
    ),
    VehicleModelSpec(
        id = "ford_taurus_2025",
        brand = VehicleBrand.FORD,
        modelYearLabel = "2023–2025",
        shortTitleAr = "فورد تورس (Taurus)",
        subtitleAr = "سيدان تنفيذية • تحميل 360° عند الطلب",
        variantsAr = listOf("أمبيانتي", "تريند", "تيتانيوم"),
        primaryDrawableRes = R.drawable.img_user_haval_h9,
        nativeColor = VehicleColorOption.WHITE,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Ford",
        modelEn = "Taurus",
        studioYear = 2025,
        bodyStyleEn = "executive modern 4-door sedan",
        searchKeywords = listOf("ford", "taurus", "mondeo", "فورد", "تورس", "توروس")
    ),
    VehicleModelSpec(
        id = "ford_territory_2025",
        brand = VehicleBrand.FORD,
        modelYearLabel = "2023–2025",
        shortTitleAr = "فورد تيريتوري (Territory)",
        subtitleAr = "كروس أوفر ذكية • تحميل 360° عند الطلب",
        variantsAr = listOf("أمبيانتي", "تريند", "تيتانيوم دارك"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.BLUE,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Ford",
        modelEn = "Territory",
        studioYear = 2025,
        bodyStyleEn = "modern compact crossover SUV",
        searchKeywords = listOf("ford", "territory", "فورد", "تيريتوري")
    ),
    VehicleModelSpec(
        id = "ford_f150_2025",
        brand = VehicleBrand.FORD,
        modelYearLabel = "2022–2025",
        shortTitleAr = "فورد F-150 / رابتور",
        subtitleAr = "بيك أب دفع رباعي • تحميل 360° عند الطلب",
        variantsAr = listOf("XLT", "لاريات", "رابتور Raptor"),
        primaryDrawableRes = R.drawable.img_user_haval_h9,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Ford",
        modelEn = "F-150",
        studioYear = 2025,
        bodyStyleEn = "full-size 4x4 crew-cab pickup truck",
        searchKeywords = listOf("ford", "f150", "f-150", "raptor", "فورد", "رابتور", "اف 150")
    ),

    // ======================== HONDA ========================
    VehicleModelSpec(
        id = "honda_accord_2025",
        brand = VehicleBrand.HONDA,
        modelYearLabel = "2023–2025",
        shortTitleAr = "هوندا أكورد (Accord)",
        subtitleAr = "سيدان فاخرة • تحميل 360° عند الطلب",
        variantsAr = listOf("LX", "EX", "سبورت هايبرد"),
        primaryDrawableRes = R.drawable.img_user_haval_h9,
        nativeColor = VehicleColorOption.WHITE,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Honda",
        modelEn = "Accord",
        studioYear = 2025,
        bodyStyleEn = "refined mid-size fastback 4-door sedan",
        searchKeywords = listOf("honda", "accord", "هوندا", "اكورد", "أكورد")
    ),
    VehicleModelSpec(
        id = "honda_pilot_2025",
        brand = VehicleBrand.HONDA,
        modelYearLabel = "2023–2025",
        shortTitleAr = "هوندا بايلوت (Pilot)",
        subtitleAr = "SUV عائلية 3 صفوف • تحميل 360° عند الطلب",
        variantsAr = listOf("EX-L", "تورينغ", "بلاك إيديشن"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Honda",
        modelEn = "Pilot",
        studioYear = 2025,
        bodyStyleEn = "rugged 3-row family SUV",
        searchKeywords = listOf("honda", "pilot", "هوندا", "بايلوت")
    ),
    VehicleModelSpec(
        id = "honda_crv_2025",
        brand = VehicleBrand.HONDA,
        modelYearLabel = "2023–2025",
        shortTitleAr = "هوندا CR-V",
        subtitleAr = "كروس أوفر اقتصادية • تحميل 360° عند الطلب",
        variantsAr = listOf("DX", "LX", "تورينغ دفع رباعي"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.SILVER,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Honda",
        modelEn = "CR-V",
        studioYear = 2025,
        bodyStyleEn = "compact modern crossover SUV",
        searchKeywords = listOf("honda", "cr-v", "crv", "هوندا", "سي ار في")
    )
)

fun resolveModelsForBrand(brand: VehicleBrand): List<VehicleModelSpec> =
    VEHICLE_CATALOG_MODELS.filter { it.brand == brand }

fun resolveVehicleModel(modelId: String): VehicleModelSpec =
    VEHICLE_CATALOG_MODELS.firstOrNull { it.id == modelId }
        ?: VEHICLE_CATALOG_MODELS.first { it.id == "haval_h9_2022" }

fun searchVehicleCatalog(
    query: String,
    brandFilter: VehicleBrand? = null
): List<VehicleModelSpec> {
    val cleanQuery = query.trim().lowercase(Locale.ROOT)
    val base = if (brandFilter != null) resolveModelsForBrand(brandFilter) else VEHICLE_CATALOG_MODELS
    if (cleanQuery.isEmpty()) return base
    val tokens = cleanQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
    return base.filter { spec ->
        val searchable = buildString {
            append(spec.brand.nameAr).append(' ')
            append(spec.brand.nameEn).append(' ')
            append(spec.shortTitleAr).append(' ')
            append(spec.modelEn).append(' ')
            append(spec.modelYearLabel).append(' ')
            append(spec.searchKeywords.joinToString(" "))
        }.lowercase(Locale.ROOT)
        tokens.all { token -> searchable.contains(token) }
    }
}

/**
 * Matches decoded VIN metadata (Make, Model, Year, and/or WMI prefix) to the closest vehicle
 * in the multi-brand catalog so customers can auto-detect & download their car in one tap.
 */
fun matchVehicleModelFromVin(
    make: String,
    model: String,
    year: String,
    vin: String = ""
): VinVehicleMatchResult? {
    val rawMake = make.trim().lowercase(Locale.ROOT)
    val rawModel = model.trim().lowercase(Locale.ROOT)
    val cleanVin = vin.trim().uppercase(Locale.US)
    val parsedYear = year.trim().toIntOrNull()

    val detectedBrand: VehicleBrand = when {
        rawMake.contains("tank") || rawMake.contains("تانك") || rawModel.contains("tank") || rawModel.contains("تانك") -> VehicleBrand.TANK
        rawMake.contains("haval") || rawMake.contains("gwm") || rawMake.contains("هافال") || rawMake.contains("جريت وول") -> VehicleBrand.HAVAL
        rawMake.contains("toyota") || rawMake.contains("تويوتا") -> VehicleBrand.TOYOTA
        rawMake.contains("nissan") || rawMake.contains("نيسان") -> VehicleBrand.NISSAN
        rawMake.contains("hyundai") || rawMake.contains("هيونداي") || rawMake.contains("هونداي") -> VehicleBrand.HYUNDAI
        rawMake.contains("ford") || rawMake.contains("فورد") -> VehicleBrand.FORD
        rawMake.contains("honda") || rawMake.contains("هوندا") -> VehicleBrand.HONDA
        cleanVin.startsWith("LGW") -> VehicleBrand.HAVAL
        cleanVin.startsWith("JT") || cleanVin.startsWith("MR0") || cleanVin.startsWith("4T1") || cleanVin.startsWith("6T1") -> VehicleBrand.TOYOTA
        cleanVin.startsWith("JN") || cleanVin.startsWith("1N4") || cleanVin.startsWith("5N1") -> VehicleBrand.NISSAN
        cleanVin.startsWith("KMH") || cleanVin.startsWith("KM8") || cleanVin.startsWith("5NM") -> VehicleBrand.HYUNDAI
        cleanVin.startsWith("1FA") || cleanVin.startsWith("1FM") || cleanVin.startsWith("1FT") || cleanVin.startsWith("3FA") -> VehicleBrand.FORD
        cleanVin.startsWith("JHM") || cleanVin.startsWith("1HG") || cleanVin.startsWith("2HG") || cleanVin.startsWith("MRH") -> VehicleBrand.HONDA
        else -> null
    } ?: return null

    val brandModels = resolveModelsForBrand(detectedBrand)
    if (brandModels.isEmpty()) return null

    // Specific model + generation scoring
    var bestModel: VehicleModelSpec? = null
    var bestScore = -1
    var matchedModelKeyword = false

    for (candidate in brandModels) {
        var score = 0
        val modelTokens = rawModel.split(Regex("[\\s\\-/]+")).filter { it.length >= 2 }
        val candidateText = (candidate.modelEn + " " + candidate.shortTitleAr + " " + candidate.searchKeywords.joinToString(" "))
            .lowercase(Locale.ROOT)

        var keywordHits = 0
        if (rawModel.isNotBlank()) {
            if (candidate.modelEn.isNotBlank() && rawModel.contains(candidate.modelEn.lowercase(Locale.ROOT))) {
                score += 60
                keywordHits++
            }
            for (tok in modelTokens) {
                if (candidateText.contains(tok)) {
                    score += 24
                    keywordHits++
                }
            }
        }

        // Explicit Land Cruiser vs Prado disambiguation
        val mentionsPrado = rawModel.contains("prado") || rawModel.contains("برادو")
        val mentionsLandCruiser = rawModel.contains("land cruiser") || rawModel.contains("landcruiser") || rawModel.contains("لاندكروزر")
        if (mentionsLandCruiser && !mentionsPrado) {
            if (candidate.id == "toyota_landcruiser_300") score += 45
            if (candidate.id.startsWith("toyota_prado")) score -= 25
        }
        if (mentionsPrado && candidate.id.startsWith("toyota_prado")) {
            score += 40
        }

        // Year generation preference for multi-generation models (only when relevant to matched family)
        if (parsedYear != null && (keywordHits > 0 || rawModel.isBlank())) {
            val yearDiff = kotlin.math.abs(candidate.studioYear - parsedYear)
            score += (20 - yearDiff * 3).coerceAtLeast(0)
            if (candidate.id == "haval_h9_2026" && parsedYear >= 2025) score += 25
            if (candidate.id == "haval_h9_2022" && parsedYear in 2018..2024) score += 25
            if (mentionsPrado && candidate.id == "toyota_prado_2025" && parsedYear >= 2024) score += 25
            if (mentionsPrado && candidate.id == "toyota_prado_2014" && parsedYear in 2014..2023) score += 25
            if (mentionsPrado && candidate.id == "toyota_prado_2012" && parsedYear <= 2013) score += 25
            if (candidate.id == "nissan_patrol_y63" && parsedYear >= 2025) score += 25
            if (candidate.id == "nissan_patrol_y62" && parsedYear in 2010..2024) score += 25
        }

        if (score > bestScore) {
            bestScore = score
            bestModel = candidate
            matchedModelKeyword = keywordHits > 0
        }
    }

    val chosen = bestModel ?: brandModels.first()
    val decodedLabel = listOf(make, model, year).filter { it.isNotBlank() }.joinToString(" • ")
        .ifBlank { "${detectedBrand.nameAr} ${year.ifBlank { "" }}".trim() }

    return VinVehicleMatchResult(
        model = chosen,
        confidenceAr = if (matchedModelKeyword) "مطابقة دقيقة برقم الشاصي ✓" else "تعرّف على الشركة (${detectedBrand.nameAr})",
        isExactModelMatch = matchedModelKeyword,
        decodedLabelAr = decodedLabel
    )
}

fun resolveVehicleTurntableDrawables(
    modelId: String,
    color: VehicleColorOption
): VehicleTurntableDrawables {
    // Map extended paint options to closest bundled fallback drawable (until on-demand pack is downloaded)
    val bundledColorFallback = when (color) {
        VehicleColorOption.BLACK, VehicleColorOption.BLUE, VehicleColorOption.RED -> VehicleColorOption.BLACK
        VehicleColorOption.WHITE, VehicleColorOption.SAND -> VehicleColorOption.WHITE
        VehicleColorOption.GREY, VehicleColorOption.SILVER -> VehicleColorOption.GREY
    }
    return when (modelId) {
        "haval_h9_2026" -> when (bundledColorFallback) {
            VehicleColorOption.BLACK -> VehicleTurntableDrawables(
                front = R.drawable.car_h9_2026_black_front,
                frontSide = R.drawable.car_h9_2026_black_front_side,
                side = R.drawable.car_h9_2026_black_side,
                rearSide = R.drawable.car_h9_2026_black_rear_side,
                rear = R.drawable.car_h9_2026_black_rear
            )
            VehicleColorOption.WHITE -> VehicleTurntableDrawables(
                front = R.drawable.car_h9_2026_white_front,
                frontSide = R.drawable.car_h9_2026_white_front_side,
                side = R.drawable.car_h9_2026_white_side,
                rearSide = R.drawable.car_h9_2026_white_rear_side,
                rear = R.drawable.car_h9_2026_white_rear
            )
            else -> VehicleTurntableDrawables(
                front = R.drawable.car_h9_2026_grey_front,
                frontSide = R.drawable.car_h9_2026_grey_front_side,
                side = R.drawable.car_h9_2026_grey_side,
                rearSide = R.drawable.car_h9_2026_grey_rear_side,
                rear = R.drawable.car_h9_2026_grey_rear
            )
        }

        "toyota_prado_2014" -> when (bundledColorFallback) {
            VehicleColorOption.BLACK -> VehicleTurntableDrawables(
                front = R.drawable.car_prado_2014_black_front,
                frontSide = R.drawable.car_prado_2014_black_front_side,
                side = R.drawable.car_prado_2014_black_side,
                rearSide = R.drawable.car_prado_2014_black_rear_side,
                rear = R.drawable.car_prado_2014_black_rear
            )
            VehicleColorOption.WHITE -> VehicleTurntableDrawables(
                front = R.drawable.car_prado_2014_white_front,
                frontSide = R.drawable.car_prado_2014_white_front_side,
                side = R.drawable.car_prado_2014_white_side,
                rearSide = R.drawable.car_prado_2014_white_rear_side,
                rear = R.drawable.car_prado_2014_white_rear
            )
            else -> VehicleTurntableDrawables(
                front = R.drawable.car_prado_2014_grey_front,
                frontSide = R.drawable.car_prado_2014_grey_front_side,
                side = R.drawable.car_prado_2014_grey_side,
                rearSide = R.drawable.car_prado_2014_grey_rear_side,
                rear = R.drawable.car_prado_2014_grey_rear
            )
        }

        "toyota_prado_2012" -> when (bundledColorFallback) {
            VehicleColorOption.BLACK -> VehicleTurntableDrawables(
                front = R.drawable.car_prado_2012_black_front,
                frontSide = R.drawable.car_prado_2012_black_front_side,
                side = R.drawable.car_prado_2012_black_side,
                rearSide = R.drawable.car_prado_2012_black_rear_side,
                rear = R.drawable.car_prado_2012_black_rear
            )
            VehicleColorOption.WHITE -> VehicleTurntableDrawables(
                front = R.drawable.car_prado_2012_white_front,
                frontSide = R.drawable.car_prado_2012_white_front_side,
                side = R.drawable.car_prado_2012_white_side,
                rearSide = R.drawable.car_prado_2012_white_rear_side,
                rear = R.drawable.car_prado_2012_white_rear
            )
            else -> VehicleTurntableDrawables(
                front = R.drawable.car_prado_2012_grey_front,
                frontSide = R.drawable.car_prado_2012_grey_front_side,
                side = R.drawable.car_prado_2012_grey_side,
                rearSide = R.drawable.car_prado_2012_grey_rear_side,
                rear = R.drawable.car_prado_2012_grey_rear
            )
        }

        else -> when (bundledColorFallback) {
            VehicleColorOption.BLACK -> VehicleTurntableDrawables(
                front = R.drawable.img_h9_angle_front,
                frontSide = R.drawable.img_h9_angle_front_side,
                side = R.drawable.img_h9_angle_side,
                rearSide = R.drawable.img_user_haval_h9,
                rear = R.drawable.img_h9_angle_rear
            )
            VehicleColorOption.WHITE -> VehicleTurntableDrawables(
                front = R.drawable.car_h9_2022_white_front,
                frontSide = R.drawable.car_h9_2022_white_front_side,
                side = R.drawable.car_h9_2022_white_side,
                rearSide = R.drawable.car_h9_2022_white_rear_side,
                rear = R.drawable.car_h9_2022_white_rear
            )
            else -> VehicleTurntableDrawables(
                front = R.drawable.car_h9_2022_grey_front,
                frontSide = R.drawable.car_h9_2022_grey_front_side,
                side = R.drawable.car_h9_2022_grey_side,
                rearSide = R.drawable.car_h9_2022_grey_rear_side,
                rear = R.drawable.car_h9_2022_grey_rear
            )
        }
    }
}

fun buildVehicleDisplayName(
    model: VehicleModelSpec,
    variantAr: String,
    color: VehicleColorOption
): String {
    val cleanVariant = variantAr.trim().ifBlank { model.variantsAr.firstOrNull().orEmpty() }
    return when (model.id) {
        "haval_h9_2026" -> "هافال H9 2026 $cleanVariant"
        "haval_h9_2022" -> "هافال H9 $cleanVariant"
        "toyota_prado_2014" -> "تويوتا برادو 2014–2018 $cleanVariant"
        "toyota_prado_2012" -> "تويوتا برادو 2012 $cleanVariant"
        else -> "${model.shortTitleAr} $cleanVariant"
    }.trim()
}
