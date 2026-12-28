package com.example.data.preferences

import android.content.Context
import androidx.annotation.DrawableRes
import com.example.R
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray
import org.json.JSONObject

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
        logoRes = R.drawable.ic_brand_haval
    ),
    TOYOTA(
        id = "toyota",
        nameEn = "TOYOTA",
        nameAr = "تويوتا",
        logoRes = R.drawable.ic_brand_toyota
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
        logoRes = R.drawable.img_brand_tank_logo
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
    ),
    LEXUS(
        id = "lexus",
        nameEn = "LEXUS",
        nameAr = "لكزس",
        logoRes = R.drawable.ic_brand_lexus
    ),
    KIA(
        id = "kia",
        nameEn = "KIA",
        nameAr = "كيا",
        logoRes = R.drawable.ic_brand_kia
    ),
    GMC(
        id = "gmc",
        nameEn = "GMC",
        nameAr = "جي إم سي",
        logoRes = R.drawable.ic_brand_gmc
    ),
    CHEVROLET(
        id = "chevrolet",
        nameEn = "CHEVROLET",
        nameAr = "شفروليه",
        logoRes = R.drawable.ic_brand_chevrolet
    ),
    CHANGAN(
        id = "changan",
        nameEn = "CHANGAN",
        nameAr = "شانجان",
        logoRes = R.drawable.ic_brand_changan
    ),
    MG(
        id = "mg",
        nameEn = "MG",
        nameAr = "إم جي",
        logoRes = R.drawable.ic_brand_mg
    ),
    GEELY(
        id = "geely",
        nameEn = "GEELY",
        nameAr = "جيلي",
        logoRes = R.drawable.ic_brand_geely
    ),
    MAZDA(
        id = "mazda",
        nameEn = "MAZDA",
        nameAr = "مازدا",
        logoRes = R.drawable.ic_brand_mazda
    ),
    MITSUBISHI(
        id = "mitsubishi",
        nameEn = "MITSUBISHI",
        nameAr = "ميتسوبيشي",
        logoRes = R.drawable.ic_brand_mitsubishi
    ),
    MERCEDES(
        id = "mercedes",
        nameEn = "MERCEDES",
        nameAr = "مرسيدس",
        logoRes = R.drawable.ic_brand_mercedes
    ),
    BYD(
        id = "byd",
        nameEn = "BYD",
        nameAr = "بي واي دي",
        logoRes = R.drawable.ic_brand_byd
    ),
    JETOUR(
        id = "jetour",
        nameEn = "JETOUR",
        nameAr = "جيتور",
        logoRes = R.drawable.ic_brand_jetour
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
    val searchKeywords: List<String> = emptyList(),
    val isDynamicVinModel: Boolean = false,
    val customBrandNameAr: String = ""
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
    VehicleModelSpec(
        id = "toyota_yaris_2025",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2023–2026",
        shortTitleAr = "تويوتا يارس (Yaris)",
        subtitleAr = "سيدان اقتصادية • تحميل 360° عند الطلب",
        variantsAr = listOf("Y", "Y Plus", "Y X"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2014,
        nativeColor = VehicleColorOption.WHITE,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Toyota",
        modelEn = "Yaris",
        studioYear = 2025,
        bodyStyleEn = "compact 4-door sedan",
        searchKeywords = listOf("toyota", "yaris", "vios", "ativ", "تويوتا", "يارس", "ياريس")
    ),
    VehicleModelSpec(
        id = "toyota_corolla_2025",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2021–2026",
        shortTitleAr = "تويوتا كورولا (Corolla)",
        subtitleAr = "سيدان عائلية • تحميل 360° عند الطلب",
        variantsAr = listOf("XLI", "GLI", "هايبرد HEV"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2014,
        nativeColor = VehicleColorOption.SILVER,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Toyota",
        modelEn = "Corolla",
        studioYear = 2025,
        bodyStyleEn = "compact 4-door sedan",
        searchKeywords = listOf("toyota", "corolla", "تويوتا", "كورولا")
    ),
    VehicleModelSpec(
        id = "toyota_rav4_2025",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2021–2026",
        shortTitleAr = "تويوتا راف فور (RAV4)",
        subtitleAr = "كروس أوفر دفع رباعي • تحميل 360° عند الطلب",
        variantsAr = listOf("LE", "XLE هايبرد", "أدفنشر"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2014,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = "Toyota",
        modelEn = "RAV4",
        studioYear = 2025,
        bodyStyleEn = "compact modern crossover SUV",
        searchKeywords = listOf("toyota", "rav4", "rav 4", "تويوتا", "راف فور", "راف4")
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
) + EXTENDED_SAUDI_VEHICLE_MODELS

/**
 * Persistent in-memory + disk registry for dynamic customer vehicles created directly from any
 * decoded VIN (e.g. "Toyota Yaris 2008", "Kia K5 2024", "Lexus ES 350 2021") so they work
 * seamlessly across the 360° turntable, dashboard, and app restarts without bloating the APK.
 */
object CustomVehicleRegistry {
    private const val PACKS_ROOT_DIR = "vehicle_packs"
    private const val REGISTRY_FILE_NAME = "custom_models.json"
    private val models = ConcurrentHashMap<String, VehicleModelSpec>()

    @Volatile
    private var loadedFromDisk = false

    fun registerInMemory(spec: VehicleModelSpec) {
        models[spec.id] = spec
    }

    fun get(modelId: String): VehicleModelSpec? = models[modelId]

    fun allCustomModels(): List<VehicleModelSpec> = models.values.toList()

    fun loadFromDisk(context: Context) {
        if (loadedFromDisk) return
        synchronized(this) {
            if (loadedFromDisk) return
            val file = File(File(context.applicationContext.filesDir, PACKS_ROOT_DIR), REGISTRY_FILE_NAME)
            if (file.isFile && file.length() in 2..262_144) {
                runCatching {
                    val arr = JSONArray(file.readText())
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").trim()
                        if (id.isBlank()) continue
                        val brand = VehicleBrand.fromId(obj.optString("brandId", "toyota"))
                        val spec = VehicleModelSpec(
                            id = id,
                            brand = brand,
                            modelYearLabel = obj.optString("modelYearLabel", ""),
                            shortTitleAr = obj.optString("shortTitleAr", id),
                            subtitleAr = obj.optString("subtitleAr", "مجسم 360° مخصص عبر رقم الشاصي"),
                            variantsAr = listOf(obj.optString("variantAr", "قياسي").ifBlank { "قياسي" }),
                            primaryDrawableRes = when (brand) {
                                VehicleBrand.TOYOTA -> R.drawable.img_toyota_prado_2014
                                else -> R.drawable.img_h9_2026
                            },
                            nativeColor = VehicleColorOption.fromId(obj.optString("nativeColorId", "white")),
                            supports360Turntable = true,
                            isBundledOffline = false,
                            makeEn = obj.optString("makeEn", brand.nameEn),
                            modelEn = obj.optString("modelEn", ""),
                            studioYear = obj.optInt("studioYear", 2024),
                            bodyStyleEn = obj.optString("bodyStyleEn", "modern passenger car"),
                            searchKeywords = listOf(
                                obj.optString("makeEn", ""),
                                obj.optString("modelEn", ""),
                                obj.optString("shortTitleAr", "")
                            ).filter { it.isNotBlank() },
                            isDynamicVinModel = true,
                            customBrandNameAr = obj.optString("customBrandNameAr", "")
                        )
                        models[spec.id] = spec
                    }
                }
            }
            loadedFromDisk = true
        }
    }

    fun registerAndPersist(context: Context, spec: VehicleModelSpec) {
        loadFromDisk(context)
        models[spec.id] = spec
        synchronized(this) {
            runCatching {
                val root = File(context.applicationContext.filesDir, PACKS_ROOT_DIR).apply { mkdirs() }
                val file = File(root, REGISTRY_FILE_NAME)
                val arr = JSONArray()
                models.values.forEach { m ->
                    arr.put(
                        JSONObject().apply {
                            put("id", m.id)
                            put("brandId", m.brand.id)
                            put("modelYearLabel", m.modelYearLabel)
                            put("shortTitleAr", m.shortTitleAr)
                            put("subtitleAr", m.subtitleAr)
                            put("variantAr", m.variantsAr.firstOrNull().orEmpty())
                            put("nativeColorId", m.nativeColor.id)
                            put("makeEn", m.makeEn)
                            put("modelEn", m.modelEn)
                            put("studioYear", m.studioYear)
                            put("bodyStyleEn", m.bodyStyleEn)
                            put("customBrandNameAr", m.customBrandNameAr)
                        }
                    )
                }
                file.writeText(arr.toString())
            }
        }
    }
}

fun resolveModelsForBrand(brand: VehicleBrand): List<VehicleModelSpec> =
    VEHICLE_CATALOG_MODELS.filter { it.brand == brand }

fun resolveVehicleModel(modelId: String): VehicleModelSpec =
    CustomVehicleRegistry.get(modelId)
        ?: VEHICLE_CATALOG_MODELS.firstOrNull { it.id == modelId }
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

private val MODEL_ARABIC_NAMES: Map<String, String> = mapOf(
    "yaris" to "يارس",
    "corolla" to "كورولا",
    "camry" to "كامري",
    "avalon" to "أفالون",
    "rav4" to "راف فور",
    "fortuner" to "فورتشنر",
    "hilux" to "هايلكس",
    "prado" to "برادو",
    "land cruiser" to "لاندكروزر",
    "fj cruiser" to "إف جي كروزر",
    "sequoia" to "سيكويا",
    "innova" to "إنوفا",
    "rush" to "راش",
    "veloz" to "فيلوز",
    "crown" to "كراون",
    "patrol" to "باترول",
    "altima" to "ألتيما",
    "sunny" to "صني",
    "sentra" to "سنترا",
    "maxima" to "ماكسيما",
    "x-trail" to "إكس تريل",
    "kicks" to "كيكس",
    "pathfinder" to "باثفايندر",
    "accent" to "أكسنت",
    "elantra" to "إلنترا",
    "sonata" to "سوناتا",
    "azera" to "أزيرا",
    "tucson" to "توسان",
    "santa fe" to "سانتافي",
    "palisade" to "باليسيد",
    "kona" to "كونا",
    "creta" to "كريتا",
    "staria" to "ستاريا",
    "accord" to "أكورد",
    "civic" to "سيفيك",
    "city" to "سيتي",
    "cr-v" to "CR-V",
    "pilot" to "بايلوت",
    "odyssey" to "أوديسي",
    "taurus" to "تورس",
    "territory" to "تيريتوري",
    "expedition" to "إكسبيديشن",
    "explorer" to "إكسبلورر",
    "edge" to "إيدج",
    "bronco" to "برونكو",
    "mustang" to "موستانج",
    "f-150" to "F-150",
    "ranger" to "رينجر",
    "tahoe" to "تاهو",
    "yukon" to "يوكن",
    "suburban" to "سوبربان",
    "silverado" to "سلفرادو",
    "sierra" to "سييرا",
    "caprice" to "كابريس",
    "malibu" to "ماليبو",
    "sportage" to "سبورتاج",
    "cerato" to "سيراتو",
    "k5" to "K5",
    "pegas" to "بيجاس",
    "sorento" to "سورينتو",
    "carnival" to "كرنفال",
    "telluride" to "تيلورايد",
    "cx-5" to "CX-5",
    "cx-9" to "CX-9",
    "mazda6" to "مازدا 6",
    "mazda3" to "مازدا 3",
    "es" to "ES",
    "ls" to "LS",
    "lx" to "LX",
    "rx" to "RX",
    "gx" to "GX",
    "is" to "IS",
    "han" to "هان",
    "seal" to "سيل",
    "song plus" to "سونج بلس",
    "atto 3" to "أتو 3",
    "starray" to "ستار راي",
    "preface" to "بريفيس",
    "tugella" to "توجيلا",
    "eado" to "إيدو بلس",
    "uni-t" to "UNI-T",
    "uni-v" to "UNI-V",
    "uni-k" to "UNI-K",
    "dashing" to "داشينج",
    "t2" to "T2"
)

private val MAKE_ARABIC_NAMES: Map<String, String> = mapOf(
    "toyota" to "تويوتا",
    "haval" to "هافال",
    "gwm" to "هافال",
    "tank" to "تانك",
    "nissan" to "نيسان",
    "hyundai" to "هيونداي",
    "ford" to "فورد",
    "honda" to "هوندا",
    "lexus" to "لكزس",
    "kia" to "كيا",
    "mazda" to "مازدا",
    "mitsubishi" to "ميتسوبيشي",
    "chevrolet" to "شفروليه",
    "gmc" to "جي إم سي",
    "cadillac" to "كاديلاك",
    "dodge" to "دودج",
    "jeep" to "جيب",
    "mercedes-benz" to "مرسيدس",
    "mercedes" to "مرسيدس",
    "bmw" to "بي إم دبليو",
    "audi" to "أودي",
    "volkswagen" to "فولكس فاجن",
    "land rover" to "لاند روفر",
    "porsche" to "بورشه",
    "changan" to "شانجان",
    "geely" to "جيلي",
    "mg" to "إم جي",
    "chery" to "شيري",
    "jetour" to "جيتور",
    "byd" to "بي واي دي",
    "suzuki" to "سوزوكي",
    "isuzu" to "إيسوزو",
    "subaru" to "سوبارو",
    "genesis" to "جينيسيس",
    "infiniti" to "إنفينيتي",
    "tesla" to "تسلا"
)

internal fun extractCleanEnglishMake(rawMake: String): String {
    val trimmed = rawMake.trim()
    if (trimmed.isEmpty()) return ""
    // Extract parenthesized English if bilingual e.g. "تويوتا (Toyota)" -> "Toyota"
    val paren = Regex("\\(([^)]+)\\)").find(trimmed)?.groupValues?.getOrNull(1)?.trim()
    val candidate = if (!paren.isNullOrBlank()) {
        paren.substringBefore("/").trim()
    } else {
        trimmed.substringBefore("/").trim()
    }
    val latinOnly = candidate.replace(Regex("[^A-Za-z0-9\\s\\-]"), "").trim()
    return if (latinOnly.isNotBlank()) {
        latinOnly.split(Regex("\\s+")).joinToString(" ") { word ->
            if (word.length <= 3 && word.all { it.isUpperCase() }) word
            else word.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
        }
    } else {
        trimmed
    }
}

internal fun inferBodyStyleEn(modelEn: String, bodyClass: String = ""): String {
    val combined = "${modelEn.lowercase(Locale.US)} ${bodyClass.lowercase(Locale.US)}"
    return when {
        combined.contains("pickup") || combined.contains("truck") || combined.contains("hilux") ||
            combined.contains("f-150") || combined.contains("f150") || combined.contains("silverado") ||
            combined.contains("sierra") || combined.contains("ranger") || combined.contains("navara") ->
            "4-door pickup truck"
        combined.contains("hatchback") || combined.contains("liftback") ->
            "compact 5-door hatchback car"
        combined.contains("coupe") || combined.contains("mustang") || combined.contains("camaro") ||
            combined.contains("challenger") || combined.contains("supra") ->
            "sporty 2-door coupe"
        combined.contains("van") || combined.contains("minivan") || combined.contains("odyssey") ||
            combined.contains("carnival") || combined.contains("staria") || combined.contains("innova") ->
            "family minivan MPV"
        combined.contains("sedan") || combined.contains("saloon") ||
            combined.contains("yaris") || combined.contains("corolla") || combined.contains("camry") ||
            combined.contains("avalon") || combined.contains("sunny") || combined.contains("altima") ||
            combined.contains("sentra") || combined.contains("maxima") || combined.contains("accent") ||
            combined.contains("elantra") || combined.contains("sonata") || combined.contains("azera") ||
            combined.contains("accord") || combined.contains("civic") || combined.contains("city") ||
            combined.contains("taurus") || combined.contains("cerato") || combined.contains("k5") ||
            combined.contains("pegas") || combined.contains("malibu") || combined.contains("caprice") ->
            "compact-to-midsize 4-door sedan"
        combined.contains("suv") || combined.contains("multipurpose") || combined.contains("crossover") ||
            combined.contains("prado") || combined.contains("land cruiser") || combined.contains("patrol") ||
            combined.contains("fortuner") || combined.contains("rav4") || combined.contains("tucson") ||
            combined.contains("santa fe") || combined.contains("palisade") || combined.contains("expedition") ||
            combined.contains("tahoe") || combined.contains("yukon") || combined.contains("tank") ||
            combined.contains("h9") || combined.contains("h6") ->
            "4-door SUV"
        else -> "modern 4-door passenger car"
    }
}

private fun slugSegment(raw: String): String =
    raw.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "car" }.take(28)

/**
 * Builds an exact dynamic [VehicleModelSpec] for ANY decoded vehicle (e.g. "Toyota Yaris 2008",
 * "Kia K5 2024", "Lexus LX600 2023") so the customer gets their real car in 360° instead of being
 * forced into a mismatched bundled model like Prado or Haval.
 */
fun createDynamicVinVehicleSpec(
    make: String,
    model: String,
    year: String,
    bodyClass: String = "",
    vin: String = "",
    preferredColor: VehicleColorOption = VehicleColorOption.WHITE
): VehicleModelSpec {
    val cleanMakeEn = extractCleanEnglishMake(make).ifBlank { "Vehicle" }
    val cleanModel = model.trim()
    val parsedYear = year.trim().toIntOrNull()?.coerceIn(1990, 2030)
    val makeLower = "${make.lowercase(Locale.ROOT)} ${cleanMakeEn.lowercase(Locale.US)}"
    val cleanVin = vin.trim().uppercase(Locale.US)

    val mappedBrand = when {
        makeLower.contains("tank") || makeLower.contains("تانك") || cleanModel.lowercase(Locale.ROOT).contains("tank") -> VehicleBrand.TANK
        makeLower.contains("haval") || makeLower.contains("gwm") || makeLower.contains("هافال") -> VehicleBrand.HAVAL
        makeLower.contains("lexus") || makeLower.contains("لكزس") || cleanVin.startsWith("JTH") || cleanVin.startsWith("JTJ") -> VehicleBrand.LEXUS
        makeLower.contains("toyota") || makeLower.contains("تويوتا") || cleanVin.startsWith("JT") || cleanVin.startsWith("MR0") || cleanVin.startsWith("MR2") -> VehicleBrand.TOYOTA
        makeLower.contains("nissan") || makeLower.contains("نيسان") || cleanVin.startsWith("JN") -> VehicleBrand.NISSAN
        makeLower.contains("hyundai") || makeLower.contains("هيونداي") || makeLower.contains("هونداي") || cleanVin.startsWith("KMH") -> VehicleBrand.HYUNDAI
        makeLower.contains("kia") || makeLower.contains("كيا") || cleanVin.startsWith("KNA") || cleanVin.startsWith("KND") -> VehicleBrand.KIA
        makeLower.contains("ford") || makeLower.contains("فورد") -> VehicleBrand.FORD
        makeLower.contains("honda") || makeLower.contains("هوندا") -> VehicleBrand.HONDA
        makeLower.contains("gmc") || makeLower.contains("جمس") || makeLower.contains("جي إم سي") -> VehicleBrand.GMC
        makeLower.contains("chevrolet") || makeLower.contains("chevy") || makeLower.contains("شفر") -> VehicleBrand.CHEVROLET
        makeLower.contains("changan") || makeLower.contains("شانجان") -> VehicleBrand.CHANGAN
        makeLower.contains("mg") || makeLower.contains("إم جي") || makeLower.contains("ام جي") -> VehicleBrand.MG
        makeLower.contains("geely") || makeLower.contains("جيلي") -> VehicleBrand.GEELY
        makeLower.contains("mazda") || makeLower.contains("مازدا") -> VehicleBrand.MAZDA
        makeLower.contains("mitsubishi") || makeLower.contains("ميتسوبيشي") -> VehicleBrand.MITSUBISHI
        makeLower.contains("mercedes") || makeLower.contains("مرسيدس") -> VehicleBrand.MERCEDES
        makeLower.contains("byd") || makeLower.contains("بي واي دي") || cleanVin.startsWith("LGX") || cleanVin.startsWith("LC0") -> VehicleBrand.BYD
        makeLower.contains("jetour") || makeLower.contains("جيتور") -> VehicleBrand.JETOUR
        else -> VehicleBrand.TOYOTA
    }

    val makeAr = MAKE_ARABIC_NAMES[cleanMakeEn.lowercase(Locale.US)]
        ?: make.substringBefore("(").trim().ifBlank { cleanMakeEn }
    val modelAr = MODEL_ARABIC_NAMES[cleanModel.lowercase(Locale.US)] ?: cleanModel
    val yearLabel = parsedYear?.toString().orEmpty()
    val shortTitleAr = listOf(makeAr, modelAr, yearLabel).filter { it.isNotBlank() }.joinToString(" ")
    val bodyStyleEn = inferBodyStyleEn(cleanModel, bodyClass)
    val modelId = "vin_${slugSegment(cleanMakeEn)}_${slugSegment(cleanModel)}_${parsedYear ?: "custom"}"

    val spec = VehicleModelSpec(
        id = modelId,
        brand = mappedBrand,
        modelYearLabel = yearLabel.ifBlank { "مخصص" },
        shortTitleAr = shortTitleAr.ifBlank { cleanModel },
        subtitleAr = "مجسم 360° مخصص لسيارتك عبر رقم الشاصي",
        variantsAr = listOf("قياسي", "فل كامل", "سبورت"),
        primaryDrawableRes = when (mappedBrand) {
            VehicleBrand.TOYOTA -> R.drawable.img_toyota_prado_2014
            else -> R.drawable.img_h9_2026
        },
        nativeColor = preferredColor,
        supports360Turntable = true,
        isBundledOffline = false,
        makeEn = cleanMakeEn,
        modelEn = cleanModel,
        studioYear = parsedYear ?: 2024,
        bodyStyleEn = bodyStyleEn,
        searchKeywords = listOf(cleanMakeEn, makeAr, cleanModel, modelAr, yearLabel).filter { it.isNotBlank() },
        isDynamicVinModel = true,
        customBrandNameAr = makeAr
    )
    CustomVehicleRegistry.registerInMemory(spec)
    return spec
}

/**
 * Matches decoded VIN metadata (Make, Model, Year, BodyClass) to either:
 * 1) An exact model + compatible generation in [VEHICLE_CATALOG_MODELS], OR
 * 2) A dedicated dynamic [VehicleModelSpec] for the exact car & year (e.g. Toyota Yaris 2008),
 * NEVER falling back to an unrelated bundled model (such as Prado for a Yaris).
 * Returns null only when the model name is completely unknown so the UI can ask/confirm cleanly.
 */
fun matchVehicleModelFromVin(
    make: String,
    model: String,
    year: String,
    vin: String = "",
    bodyClass: String = ""
): VinVehicleMatchResult? {
    val rawMake = make.trim().lowercase(Locale.ROOT)
    val rawModel = model.trim().lowercase(Locale.ROOT)
    val cleanVin = vin.trim().uppercase(Locale.US)
    val parsedYear = year.trim().toIntOrNull()

    // Never fabricate a fake catalog model (e.g. Prado) when the decoded model name is blank.
    if (rawModel.isBlank()) return null

    val detectedBrand: VehicleBrand? = when {
        rawMake.contains("tank") || rawMake.contains("تانك") || rawModel.contains("tank") || rawModel.contains("تانك") -> VehicleBrand.TANK
        rawMake.contains("haval") || rawMake.contains("gwm") || rawMake.contains("هافال") || rawMake.contains("جريت وول") -> VehicleBrand.HAVAL
        rawMake.contains("lexus") || rawMake.contains("لكزس") -> VehicleBrand.LEXUS
        rawMake.contains("toyota") || rawMake.contains("تويوتا") -> VehicleBrand.TOYOTA
        rawMake.contains("nissan") || rawMake.contains("نيسان") -> VehicleBrand.NISSAN
        rawMake.contains("hyundai") || rawMake.contains("هيونداي") || rawMake.contains("هونداي") -> VehicleBrand.HYUNDAI
        rawMake.contains("kia") || rawMake.contains("كيا") -> VehicleBrand.KIA
        rawMake.contains("ford") || rawMake.contains("فورد") -> VehicleBrand.FORD
        rawMake.contains("honda") || rawMake.contains("هوندا") -> VehicleBrand.HONDA
        rawMake.contains("gmc") || rawMake.contains("جمس") || rawMake.contains("جي إم سي") -> VehicleBrand.GMC
        rawMake.contains("chevrolet") || rawMake.contains("chevy") || rawMake.contains("شفر") -> VehicleBrand.CHEVROLET
        rawMake.contains("changan") || rawMake.contains("شانجان") -> VehicleBrand.CHANGAN
        rawMake.contains("mg") || rawMake.contains("إم جي") || rawMake.contains("ام جي") -> VehicleBrand.MG
        rawMake.contains("geely") || rawMake.contains("جيلي") -> VehicleBrand.GEELY
        rawMake.contains("mazda") || rawMake.contains("مازدا") -> VehicleBrand.MAZDA
        rawMake.contains("mitsubishi") || rawMake.contains("ميتسوبيشي") -> VehicleBrand.MITSUBISHI
        rawMake.contains("mercedes") || rawMake.contains("مرسيدس") -> VehicleBrand.MERCEDES
        rawMake.contains("byd") || rawMake.contains("بي واي دي") -> VehicleBrand.BYD
        rawMake.contains("jetour") || rawMake.contains("جيتور") -> VehicleBrand.JETOUR
        cleanVin.startsWith("LGW") -> VehicleBrand.HAVAL
        cleanVin.startsWith("LGX") || cleanVin.startsWith("LC0") -> VehicleBrand.BYD
        cleanVin.startsWith("JTH") || cleanVin.startsWith("JTJ") || cleanVin.startsWith("2T2") -> VehicleBrand.LEXUS
        cleanVin.startsWith("JT") || cleanVin.startsWith("MR0") || cleanVin.startsWith("MR2") ||
            cleanVin.startsWith("MHF") || cleanVin.startsWith("4T1") || cleanVin.startsWith("6T1") ||
            cleanVin.startsWith("NMT") || cleanVin.startsWith("VNK") || cleanVin.startsWith("3MY") -> VehicleBrand.TOYOTA
        cleanVin.startsWith("JN") || cleanVin.startsWith("1N4") || cleanVin.startsWith("5N1") || cleanVin.startsWith("3N1") -> VehicleBrand.NISSAN
        cleanVin.startsWith("KMH") || cleanVin.startsWith("KM8") || cleanVin.startsWith("5NM") -> VehicleBrand.HYUNDAI
        cleanVin.startsWith("KNA") || cleanVin.startsWith("KND") || cleanVin.startsWith("KNM") -> VehicleBrand.KIA
        cleanVin.startsWith("1FA") || cleanVin.startsWith("1FM") || cleanVin.startsWith("1FT") || cleanVin.startsWith("3FA") -> VehicleBrand.FORD
        cleanVin.startsWith("JHM") || cleanVin.startsWith("1HG") || cleanVin.startsWith("2HG") || cleanVin.startsWith("MRH") -> VehicleBrand.HONDA
        cleanVin.startsWith("1GK") || cleanVin.startsWith("1GT") -> VehicleBrand.GMC
        cleanVin.startsWith("1G1") || cleanVin.startsWith("1GN") || cleanVin.startsWith("1GC") -> VehicleBrand.CHEVROLET
        cleanVin.startsWith("LS4") || cleanVin.startsWith("LS5") -> VehicleBrand.CHANGAN
        cleanVin.startsWith("LSJ") -> VehicleBrand.MG
        cleanVin.startsWith("LB3") || cleanVin.startsWith("L6T") -> VehicleBrand.GEELY
        cleanVin.startsWith("LVV") || cleanVin.startsWith("LNN") -> VehicleBrand.JETOUR
        cleanVin.startsWith("JM1") || cleanVin.startsWith("JM3") || cleanVin.startsWith("JM7") -> VehicleBrand.MAZDA
        cleanVin.startsWith("JMB") || cleanVin.startsWith("MMB") -> VehicleBrand.MITSUBISHI
        cleanVin.startsWith("WDB") || cleanVin.startsWith("WDD") || cleanVin.startsWith("W1K") || cleanVin.startsWith("W1N") -> VehicleBrand.MERCEDES
        else -> null
    }

    val decodedLabel = listOf(make, model, year).filter { it.isNotBlank() }.joinToString(" • ")

    if (detectedBrand != null) {
        val brandModels = resolveModelsForBrand(detectedBrand)
        var bestModel: VehicleModelSpec? = null
        var bestScore = -1
        var bestKeywordHits = 0

        for (candidate in brandModels) {
            var score = 0
            val modelTokens = rawModel.split(Regex("[\\s\\-/]+")).filter { it.length >= 2 }
            val candidateModelOnly = (candidate.modelEn + " " + candidate.shortTitleAr).lowercase(Locale.ROOT)
            val candidateKeywords = candidate.searchKeywords
                .filterNot { kw ->
                    kw.equals(candidate.brand.nameEn, ignoreCase = true) ||
                        kw.equals(candidate.brand.nameAr, ignoreCase = true) ||
                        kw.all { it.isDigit() }
                }
                .joinToString(" ")
                .lowercase(Locale.ROOT)
            val candidateSearchSpace = "$candidateModelOnly $candidateKeywords"

            var keywordHits = 0
            if (candidate.modelEn.isNotBlank() && rawModel.contains(candidate.modelEn.lowercase(Locale.ROOT))) {
                score += 65
                keywordHits++
            }
            for (tok in modelTokens) {
                if (tok == "toyota" || tok == "nissan" || tok == "hyundai" || tok == "ford" || tok == "honda" || tok == "haval") {
                    continue
                }
                if (candidateSearchSpace.contains(tok)) {
                    score += 28
                    keywordHits++
                }
            }

            if (keywordHits == 0) continue

            // Explicit Land Cruiser vs Prado disambiguation
            val mentionsPrado = rawModel.contains("prado") || rawModel.contains("برادو")
            val mentionsLandCruiser = rawModel.contains("land cruiser") || rawModel.contains("landcruiser") || rawModel.contains("لاندكروزر")
            if (mentionsLandCruiser && !mentionsPrado) {
                if (candidate.id == "toyota_landcruiser_300") score += 45
                if (candidate.id.startsWith("toyota_prado")) score -= 35
            }
            if (mentionsPrado && candidate.id.startsWith("toyota_prado")) {
                score += 40
            }

            // Year generation preference
            if (parsedYear != null) {
                val yearDiff = kotlin.math.abs(candidate.studioYear - parsedYear)
                score += (20 - yearDiff * 3).coerceAtLeast(0)
                if (candidate.id == "haval_h9_2026" && parsedYear >= 2025) score += 25
                if (candidate.id == "haval_h9_2022" && parsedYear in 2018..2024) score += 25
                if (mentionsPrado && candidate.id == "toyota_prado_2025" && parsedYear >= 2024) score += 25
                if (mentionsPrado && candidate.id == "toyota_prado_2014" && parsedYear in 2014..2023) score += 25
                if (mentionsPrado && candidate.id == "toyota_prado_2012" && parsedYear <= 2013) score += 25
                if (candidate.id == "toyota_yaris_2008" && parsedYear in 2006..2013) score += 30
                if (candidate.id == "toyota_yaris_2025" && parsedYear >= 2020) score += 25
                if (candidate.id == "toyota_camry_2018" && parsedYear in 2018..2024) score += 25
                if (candidate.id == "toyota_camry_2025" && parsedYear >= 2025) score += 25
                if (candidate.id == "toyota_landcruiser_200" && parsedYear in 2008..2021) score += 25
                if (candidate.id == "toyota_landcruiser_300" && parsedYear >= 2022) score += 25
                if (candidate.id == "nissan_patrol_y63" && parsedYear >= 2025) score += 25
                if (candidate.id == "nissan_patrol_y62" && parsedYear in 2010..2024) score += 25
            }

            if (score > bestScore) {
                bestScore = score
                bestModel = candidate
                bestKeywordHits = keywordHits
            }
        }

        // Only bind to a static catalog model when BOTH model family AND generation year are compatible.
        // Example: Toyota Yaris 2008 has a 17-year gap from Yaris 2025, so it gets its own authentic 2008 dynamic spec!
        if (bestModel != null && bestKeywordHits > 0) {
            val yearCompatible = parsedYear == null || kotlin.math.abs(bestModel.studioYear - parsedYear) <= 4
            if (yearCompatible) {
                return VinVehicleMatchResult(
                    model = bestModel,
                    confidenceAr = "مطابقة دقيقة برقم الشاصي ✓",
                    isExactModelMatch = true,
                    decodedLabelAr = decodedLabel
                )
            }
        }
    }

    // Create a dedicated exact dynamic VehicleModelSpec for this specific car & year!
    val dynamicSpec = createDynamicVinVehicleSpec(
        make = make.ifBlank { detectedBrand?.nameEn ?: "" },
        model = model,
        year = year,
        bodyClass = bodyClass,
        vin = vin
    )
    return VinVehicleMatchResult(
        model = dynamicSpec,
        confidenceAr = "تعرّف دقيق برقم الشاصي (تجهيز 360° مخصص) ✓",
        isExactModelMatch = true,
        decodedLabelAr = decodedLabel.ifBlank { dynamicSpec.shortTitleAr }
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
