package com.example.data.preferences

import androidx.annotation.DrawableRes
import com.example.R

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
    );

    companion object {
        fun fromId(id: String): VehicleBrand =
            entries.firstOrNull { it.id == id } ?: HAVAL
    }
}

enum class VehicleColorOption(
    val id: String,
    val labelAr: String,
    val swatchArgb: Long
) {
    BLACK(id = "black", labelAr = "أسود", swatchArgb = 0xFF141820L),
    WHITE(id = "white", labelAr = "أبيض", swatchArgb = 0xFFF3F6FAL),
    GREY(id = "grey", labelAr = "رصاصي", swatchArgb = 0xFF6B7482L);

    companion object {
        fun fromId(id: String): VehicleColorOption =
            entries.firstOrNull { it.id == id } ?: BLACK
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
    val supports360Turntable: Boolean
)

val VEHICLE_CATALOG_MODELS: List<VehicleModelSpec> = listOf(
    VehicleModelSpec(
        id = "haval_h9_2026",
        brand = VehicleBrand.HAVAL,
        modelYearLabel = "2026",
        shortTitleAr = "هافال H9 — موديل 2026",
        subtitleAr = "الشكل الجديد كلياً • عرض 360°",
        variantsAr = listOf("بلاك إيديشن", "فل كامل", "ستاندرد"),
        primaryDrawableRes = R.drawable.img_h9_2026,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true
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
        supports360Turntable = true
    ),
    VehicleModelSpec(
        id = "toyota_prado_2014",
        brand = VehicleBrand.TOYOTA,
        modelYearLabel = "2014–2018",
        shortTitleAr = "تويوتا برادو 2014–2018",
        subtitleAr = "دفع رباعي حديث • عرض 360° 3D",
        variantsAr = listOf("TXL", "VXL", "VX"),
        primaryDrawableRes = R.drawable.img_toyota_prado_2014,
        nativeColor = VehicleColorOption.GREY,
        supports360Turntable = true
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
        supports360Turntable = true
    )
)

fun resolveModelsForBrand(brand: VehicleBrand): List<VehicleModelSpec> =
    VEHICLE_CATALOG_MODELS.filter { it.brand == brand }

fun resolveVehicleModel(modelId: String): VehicleModelSpec =
    VEHICLE_CATALOG_MODELS.firstOrNull { it.id == modelId }
        ?: VEHICLE_CATALOG_MODELS.first { it.id == "haval_h9_2022" }

fun resolveVehicleTurntableDrawables(
    modelId: String,
    color: VehicleColorOption
): VehicleTurntableDrawables = when (modelId) {
    "haval_h9_2026" -> when (color) {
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
        VehicleColorOption.GREY -> VehicleTurntableDrawables(
            front = R.drawable.car_h9_2026_grey_front,
            frontSide = R.drawable.car_h9_2026_grey_front_side,
            side = R.drawable.car_h9_2026_grey_side,
            rearSide = R.drawable.car_h9_2026_grey_rear_side,
            rear = R.drawable.car_h9_2026_grey_rear
        )
    }

    "toyota_prado_2014" -> when (color) {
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
        VehicleColorOption.GREY -> VehicleTurntableDrawables(
            front = R.drawable.car_prado_2014_grey_front,
            frontSide = R.drawable.car_prado_2014_grey_front_side,
            side = R.drawable.car_prado_2014_grey_side,
            rearSide = R.drawable.car_prado_2014_grey_rear_side,
            rear = R.drawable.car_prado_2014_grey_rear
        )
    }

    "toyota_prado_2012" -> when (color) {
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
        VehicleColorOption.GREY -> VehicleTurntableDrawables(
            front = R.drawable.car_prado_2012_grey_front,
            frontSide = R.drawable.car_prado_2012_grey_front_side,
            side = R.drawable.car_prado_2012_grey_side,
            rearSide = R.drawable.car_prado_2012_grey_rear_side,
            rear = R.drawable.car_prado_2012_grey_rear
        )
    }

    else -> when (color) {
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
        VehicleColorOption.GREY -> VehicleTurntableDrawables(
            front = R.drawable.car_h9_2022_grey_front,
            frontSide = R.drawable.car_h9_2022_grey_front_side,
            side = R.drawable.car_h9_2022_grey_side,
            rearSide = R.drawable.car_h9_2022_grey_rear_side,
            rear = R.drawable.car_h9_2022_grey_rear
        )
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
        else -> "${model.brand.nameAr} ${model.modelYearLabel} $cleanVariant"
    }.trim()
}
