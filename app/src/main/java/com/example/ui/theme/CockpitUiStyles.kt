package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AltRoute
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.BuildCircle
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.HomeRepairService
import androidx.compose.material.icons.outlined.ImportContacts
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsBluetooth
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.TimeToLeave
import androidx.compose.material.icons.outlined.TireRepair
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AssistantDirection
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BuildCircle
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContactPhone
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsCarFilled
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.HomeRepairService
import androidx.compose.material.icons.rounded.ImportContacts
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TimeToLeave
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.annotation.DrawableRes
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

enum class TabShapeMode(val labelAr: String) {
    LUXURY_SOFT("حواف كلاسيكية ناعمة"),
    ARMORED_CUT("زوايا مشطوفة متوازنة"),
    FULL_CAPSULE("كبسولة بيضاوية مريحة"),
    LEAF_DIAGONAL("ورقة قطرية ناعمة"),
    REVERSE_WAVE("موجة انسيابية هادئة"),
    STEALTH_SLASH("حواف مائلة متناغمة"),
    ULTRA_MINIMAL("مربع زجاجي كلاسيكي"),
    HEX_CHAMFER("شطف هندسي متزن"),
    RACING_GT("قص رياضي متناسق"),
    DOME_ARCH("قوس علوي كلاسيكي"),
    OCEAN_BOAT("قوس سفلي ناعم"),
    BUBBLE_PILL("استدارة ناعمة مريحة"),
    COSMIC_BEVEL("شطف كلاسيكي مزدوج"),
    SPORT_CHASSIS("إطار عصري متناظر"),
    EXECUTIVE_TICKET("بطاقة تنفيذية أنيقة");

    fun cardShape(compact: Boolean = false): CornerBasedShape = when (this) {
        LUXURY_SOFT -> RoundedCornerShape(if (compact) 11.dp else 15.dp)
        ARMORED_CUT -> CutCornerShape(if (compact) 6.dp else 9.dp)
        FULL_CAPSULE -> RoundedCornerShape(if (compact) 16.dp else 24.dp)
        LEAF_DIAGONAL -> RoundedCornerShape(
            topStart = if (compact) 14.dp else 20.dp,
            topEnd = if (compact) 7.dp else 9.dp,
            bottomEnd = if (compact) 14.dp else 20.dp,
            bottomStart = if (compact) 7.dp else 9.dp
        )
        REVERSE_WAVE -> RoundedCornerShape(
            topStart = if (compact) 7.dp else 9.dp,
            topEnd = if (compact) 14.dp else 20.dp,
            bottomEnd = if (compact) 7.dp else 9.dp,
            bottomStart = if (compact) 14.dp else 20.dp
        )
        STEALTH_SLASH -> CutCornerShape(
            topStart = if (compact) 5.dp else 7.dp,
            topEnd = if (compact) 9.dp else 13.dp,
            bottomEnd = if (compact) 5.dp else 7.dp,
            bottomStart = if (compact) 9.dp else 13.dp
        )
        ULTRA_MINIMAL -> RoundedCornerShape(if (compact) 8.dp else 11.dp)
        HEX_CHAMFER -> CutCornerShape(
            topStart = if (compact) 7.dp else 11.dp,
            topEnd = if (compact) 7.dp else 11.dp,
            bottomEnd = if (compact) 5.dp else 7.dp,
            bottomStart = if (compact) 5.dp else 7.dp
        )
        RACING_GT -> CutCornerShape(
            topStart = if (compact) 8.dp else 12.dp,
            topEnd = if (compact) 5.dp else 7.dp,
            bottomEnd = if (compact) 8.dp else 12.dp,
            bottomStart = if (compact) 5.dp else 7.dp
        )
        DOME_ARCH -> RoundedCornerShape(
            topStart = if (compact) 14.dp else 21.dp,
            topEnd = if (compact) 14.dp else 21.dp,
            bottomEnd = if (compact) 7.dp else 9.dp,
            bottomStart = if (compact) 7.dp else 9.dp
        )
        OCEAN_BOAT -> RoundedCornerShape(
            topStart = if (compact) 7.dp else 9.dp,
            topEnd = if (compact) 7.dp else 9.dp,
            bottomEnd = if (compact) 14.dp else 21.dp,
            bottomStart = if (compact) 14.dp else 21.dp
        )
        BUBBLE_PILL -> RoundedCornerShape(if (compact) 14.dp else 20.dp)
        COSMIC_BEVEL -> CutCornerShape(
            topStart = if (compact) 5.dp else 8.dp,
            topEnd = if (compact) 8.dp else 12.dp,
            bottomEnd = if (compact) 5.dp else 8.dp,
            bottomStart = if (compact) 8.dp else 12.dp
        )
        SPORT_CHASSIS -> RoundedCornerShape(
            topStart = if (compact) 6.dp else 8.dp,
            topEnd = if (compact) 13.dp else 18.dp,
            bottomEnd = if (compact) 13.dp else 18.dp,
            bottomStart = if (compact) 6.dp else 8.dp
        )
        EXECUTIVE_TICKET -> CutCornerShape(
            topStart = if (compact) 8.dp else 12.dp,
            topEnd = if (compact) 5.dp else 7.dp,
            bottomEnd = if (compact) 8.dp else 12.dp,
            bottomStart = if (compact) 5.dp else 7.dp
        )
    }
}

enum class IconBadgeMode {
    PLAIN,
    CIRCLE_TINT,
    CHAMFER_BADGE,
    OUTLINE_RING,
    GRADIENT_ORB,
    ROUNDED_CHIP,
    CAPSULE_PILL
}

enum class DockBarMode {
    SEPARATE_CARDS,
    CONNECTED_ANDROID_COLOR,
    CONNECTED_ANDROID_LINE
}

enum class SurfaceDecoratorMode {
    TOP_NEON,
    BOTTOM_LASER,
    SIDE_STRIPE,
    DOUBLE_FRAME,
    DIAGONAL_SHEEN,
    MINIMAL_HAIRLINE
}

@Immutable
data class CockpitThemeIconSet(
    val apps: ImageVector,
    val navigation: ImageVector,
    val media: ImageVector,
    val maintenance: ImageVector,
    val vehicle: ImageVector,
    val customize: ImageVector,
    val phone: ImageVector,
    val layoutEditor: ImageVector,
    val dimensions: ImageVector,
    val obd: ImageVector,
    val gps: ImageVector,
    val internet: ImageVector,
    val bluetooth: ImageVector,
    val engineTemp: ImageVector,
    val gearboxTemp: ImageVector,
    val tirePressure: ImageVector,
    val tripMeter: ImageVector,
    val tripTune: ImageVector,
    val tripReset: ImageVector
)

enum class CockpitUiStylePreset(
    val id: String,
    val styleLabelAr: String,
    val shapeMode: TabShapeMode,
    val iconBadgeMode: IconBadgeMode,
    val surfaceDecoratorMode: SurfaceDecoratorMode,
    val borderWidthDp: Float,
    val iconSet: CockpitThemeIconSet,
    val dockBarMode: DockBarMode = DockBarMode.SEPARATE_CARDS
) {
    CLASSIC_GOLD_PILL(
        id = "classic_gold_pill",
        styleLabelAr = "أيقونات كلاسيكية ناعمة • هالة دائرية مريحة",
        shapeMode = TabShapeMode.LUXURY_SOFT,
        iconBadgeMode = IconBadgeMode.CIRCLE_TINT,
        surfaceDecoratorMode = SurfaceDecoratorMode.TOP_NEON,
        borderWidthDp = 1.0f,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.Apps,
            navigation = Icons.Rounded.Map,
            media = Icons.Rounded.MenuBook,
            maintenance = Icons.Rounded.Build,
            vehicle = Icons.Rounded.DirectionsCar,
            customize = Icons.Rounded.Settings,
            phone = Icons.Rounded.Call,
            layoutEditor = Icons.Rounded.DashboardCustomize,
            dimensions = Icons.Rounded.AspectRatio,
            obd = Icons.Rounded.DirectionsCar,
            gps = Icons.Rounded.GpsFixed,
            internet = Icons.Rounded.Language,
            bluetooth = Icons.Rounded.Bluetooth,
            engineTemp = Icons.Rounded.DeviceThermostat,
            gearboxTemp = Icons.Rounded.Settings,
            tirePressure = Icons.Rounded.TireRepair,
            tripMeter = Icons.Rounded.Route,
            tripTune = Icons.Rounded.Tune,
            tripReset = Icons.Rounded.RestartAlt
        )
    ),
    SAFARI_ARMOR_4X4(
        id = "safari_armor_4x4",
        styleLabelAr = "أيقونات كلاسيكية واضحة • شارة مشطوفة متوازنة",
        shapeMode = TabShapeMode.ARMORED_CUT,
        iconBadgeMode = IconBadgeMode.CHAMFER_BADGE,
        surfaceDecoratorMode = SurfaceDecoratorMode.DOUBLE_FRAME,
        borderWidthDp = 1.15f,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.Widgets,
            navigation = Icons.Rounded.Explore,
            media = Icons.Rounded.AutoStories,
            maintenance = Icons.Rounded.Handyman,
            vehicle = Icons.Rounded.TimeToLeave,
            customize = Icons.Rounded.Tune,
            phone = Icons.Rounded.PhoneInTalk,
            layoutEditor = Icons.Rounded.AutoAwesomeMosaic,
            dimensions = Icons.Rounded.FitScreen,
            obd = Icons.Rounded.TimeToLeave,
            gps = Icons.Rounded.Explore,
            internet = Icons.Rounded.Wifi,
            bluetooth = Icons.Rounded.BluetoothConnected,
            engineTemp = Icons.Rounded.Thermostat,
            gearboxTemp = Icons.Rounded.Engineering,
            tirePressure = Icons.Rounded.Adjust,
            tripMeter = Icons.Rounded.AltRoute,
            tripTune = Icons.Rounded.DisplaySettings,
            tripReset = Icons.Rounded.RestartAlt
        )
    ),
    ROYAL_CAPSULE_SILK(
        id = "royal_capsule_silk",
        styleLabelAr = "أيقونات أندرويد ملونة • بار سفلي متصل ومقسم",
        shapeMode = TabShapeMode.FULL_CAPSULE,
        iconBadgeMode = IconBadgeMode.PLAIN,
        surfaceDecoratorMode = SurfaceDecoratorMode.MINIMAL_HAIRLINE,
        borderWidthDp = 1.0f,
        dockBarMode = DockBarMode.CONNECTED_ANDROID_COLOR,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.GridView,
            navigation = Icons.Outlined.LocationOn,
            media = Icons.Outlined.MenuBook,
            maintenance = Icons.Outlined.Build,
            vehicle = Icons.Outlined.DirectionsCar,
            customize = Icons.Outlined.Settings,
            phone = Icons.Rounded.Call,
            layoutEditor = Icons.Outlined.Settings,
            dimensions = Icons.Outlined.AspectRatio,
            obd = Icons.Outlined.DirectionsCar,
            gps = Icons.Outlined.LocationOn,
            internet = Icons.Rounded.Wifi,
            bluetooth = Icons.Rounded.Bluetooth,
            engineTemp = Icons.Outlined.DeviceThermostat,
            gearboxTemp = Icons.Outlined.Settings,
            tirePressure = Icons.Outlined.TireRepair,
            tripMeter = Icons.Outlined.LocationOn,
            tripTune = Icons.Outlined.Tune,
            tripReset = Icons.Outlined.RestartAlt
        )
    ),
    EMERALD_LEAF_FLOW(
        id = "emerald_leaf_flow",
        styleLabelAr = "أيقونات ناعمة • كبسولة زجاجية مريحة للعين",
        shapeMode = TabShapeMode.LEAF_DIAGONAL,
        iconBadgeMode = IconBadgeMode.CAPSULE_PILL,
        surfaceDecoratorMode = SurfaceDecoratorMode.SIDE_STRIPE,
        borderWidthDp = 1.0f,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.GridView,
            navigation = Icons.Rounded.Navigation,
            media = Icons.Rounded.LibraryBooks,
            maintenance = Icons.Rounded.BuildCircle,
            vehicle = Icons.Rounded.DirectionsCarFilled,
            customize = Icons.Rounded.DisplaySettings,
            phone = Icons.Rounded.Phone,
            layoutEditor = Icons.Rounded.Dashboard,
            dimensions = Icons.Rounded.CropFree,
            obd = Icons.Rounded.DirectionsCarFilled,
            gps = Icons.Rounded.MyLocation,
            internet = Icons.Rounded.Public,
            bluetooth = Icons.Rounded.SettingsBluetooth,
            engineTemp = Icons.Rounded.DeviceThermostat,
            gearboxTemp = Icons.Rounded.BuildCircle,
            tirePressure = Icons.Rounded.TireRepair,
            tripMeter = Icons.Rounded.Route,
            tripTune = Icons.Rounded.Tune,
            tripReset = Icons.Rounded.RestartAlt
        )
    ),
    AVIATION_STEALTH_HUD(
        id = "aviation_stealth_hud",
        styleLabelAr = "أيقونات أندرويد صافية • كبسولة سفلية متصلة ومقسمة",
        shapeMode = TabShapeMode.STEALTH_SLASH,
        iconBadgeMode = IconBadgeMode.PLAIN,
        surfaceDecoratorMode = SurfaceDecoratorMode.MINIMAL_HAIRLINE,
        borderWidthDp = 1.0f,
        dockBarMode = DockBarMode.CONNECTED_ANDROID_LINE,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.GridView,
            navigation = Icons.Outlined.LocationOn,
            media = Icons.Outlined.MenuBook,
            maintenance = Icons.Outlined.Build,
            vehicle = Icons.Outlined.DirectionsCar,
            customize = Icons.Outlined.Settings,
            phone = Icons.Outlined.Call,
            layoutEditor = Icons.Outlined.Settings,
            dimensions = Icons.Outlined.AspectRatio,
            obd = Icons.Outlined.DirectionsCar,
            gps = Icons.Outlined.LocationOn,
            internet = Icons.Rounded.Wifi,
            bluetooth = Icons.Rounded.Bluetooth,
            engineTemp = Icons.Outlined.Thermostat,
            gearboxTemp = Icons.Outlined.Settings,
            tirePressure = Icons.Outlined.TireRepair,
            tripMeter = Icons.Outlined.LocationOn,
            tripTune = Icons.Outlined.Tune,
            tripReset = Icons.Outlined.RestartAlt
        )
    ),
    SPORT_DUOTONE_GRID(
        id = "sport_duotone_grid",
        styleLabelAr = "أيقونات كلاسيكية واضحة داخل مربعات زجاجية هادئة",
        shapeMode = TabShapeMode.REVERSE_WAVE,
        iconBadgeMode = IconBadgeMode.ROUNDED_CHIP,
        surfaceDecoratorMode = SurfaceDecoratorMode.TOP_NEON,
        borderWidthDp = 1.05f,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.Dashboard,
            navigation = Icons.Rounded.NearMe,
            media = Icons.Rounded.AutoStories,
            maintenance = Icons.Rounded.HomeRepairService,
            vehicle = Icons.Rounded.TimeToLeave,
            customize = Icons.Rounded.Palette,
            phone = Icons.Rounded.PhoneInTalk,
            layoutEditor = Icons.Rounded.AutoAwesomeMosaic,
            dimensions = Icons.Rounded.FitScreen,
            obd = Icons.Rounded.DirectionsCar,
            gps = Icons.Rounded.GpsFixed,
            internet = Icons.Rounded.Language,
            bluetooth = Icons.Rounded.BluetoothConnected,
            engineTemp = Icons.Rounded.DeviceThermostat,
            gearboxTemp = Icons.Rounded.Tune,
            tirePressure = Icons.Rounded.TireRepair,
            tripMeter = Icons.Rounded.Route,
            tripTune = Icons.Rounded.DisplaySettings,
            tripReset = Icons.Rounded.RestartAlt
        )
    ),
    TURBINE_COBALT_ORB(
        id = "turbine_cobalt_orb",
        styleLabelAr = "أيقونات واضحة • توهج دائري هادئ ومريح",
        shapeMode = TabShapeMode.SPORT_CHASSIS,
        iconBadgeMode = IconBadgeMode.GRADIENT_ORB,
        surfaceDecoratorMode = SurfaceDecoratorMode.BOTTOM_LASER,
        borderWidthDp = 1.1f,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.Widgets,
            navigation = Icons.Rounded.AssistantDirection,
            media = Icons.Rounded.ImportContacts,
            maintenance = Icons.Rounded.Build,
            vehicle = Icons.Rounded.DirectionsCarFilled,
            customize = Icons.Rounded.Tune,
            phone = Icons.Rounded.ContactPhone,
            layoutEditor = Icons.Rounded.Dashboard,
            dimensions = Icons.Rounded.AspectRatio,
            obd = Icons.Rounded.Speed,
            gps = Icons.Rounded.MyLocation,
            internet = Icons.Rounded.Public,
            bluetooth = Icons.Rounded.Bluetooth,
            engineTemp = Icons.Rounded.Thermostat,
            gearboxTemp = Icons.Rounded.Speed,
            tirePressure = Icons.Rounded.TireRepair,
            tripMeter = Icons.Rounded.Route,
            tripTune = Icons.Rounded.Tune,
            tripReset = Icons.Rounded.RestartAlt
        )
    ),
    VECTOR_HEX_CRYSTAL(
        id = "vector_hex_crystal",
        styleLabelAr = "أيقونات Outlined كلاسيكية • إطار مشطوف ناعم",
        shapeMode = TabShapeMode.HEX_CHAMFER,
        iconBadgeMode = IconBadgeMode.CHAMFER_BADGE,
        surfaceDecoratorMode = SurfaceDecoratorMode.MINIMAL_HAIRLINE,
        borderWidthDp = 0.95f,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Outlined.Apps,
            navigation = Icons.Outlined.Explore,
            media = Icons.Outlined.AutoStories,
            maintenance = Icons.Outlined.Build,
            vehicle = Icons.Outlined.TimeToLeave,
            customize = Icons.Outlined.Tune,
            phone = Icons.Outlined.PhoneInTalk,
            layoutEditor = Icons.Outlined.DashboardCustomize,
            dimensions = Icons.Outlined.CropFree,
            obd = Icons.Outlined.Speed,
            gps = Icons.Outlined.MyLocation,
            internet = Icons.Outlined.Wifi,
            bluetooth = Icons.Outlined.SettingsBluetooth,
            engineTemp = Icons.Outlined.DeviceThermostat,
            gearboxTemp = Icons.Outlined.Settings,
            tirePressure = Icons.Outlined.TireRepair,
            tripMeter = Icons.Outlined.AltRoute,
            tripTune = Icons.Outlined.DisplaySettings,
            tripReset = Icons.Outlined.RestartAlt
        )
    ),
    GT_RACING_BLADE(
        id = "gt_racing_blade",
        styleLabelAr = "أيقونات قيادة كلاسيكية • هالة دائرية متزنة",
        shapeMode = TabShapeMode.RACING_GT,
        iconBadgeMode = IconBadgeMode.CIRCLE_TINT,
        surfaceDecoratorMode = SurfaceDecoratorMode.DOUBLE_FRAME,
        borderWidthDp = 1.15f,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.AutoAwesomeMosaic,
            navigation = Icons.Rounded.PinDrop,
            media = Icons.Rounded.MenuBook,
            maintenance = Icons.Rounded.BuildCircle,
            vehicle = Icons.Rounded.DirectionsCar,
            customize = Icons.Rounded.DisplaySettings,
            phone = Icons.Rounded.Call,
            layoutEditor = Icons.Rounded.DashboardCustomize,
            dimensions = Icons.Rounded.FitScreen,
            obd = Icons.Rounded.DirectionsCarFilled,
            gps = Icons.Rounded.GpsFixed,
            internet = Icons.Rounded.Language,
            bluetooth = Icons.Rounded.Bluetooth,
            engineTemp = Icons.Rounded.DeviceThermostat,
            gearboxTemp = Icons.Rounded.Speed,
            tirePressure = Icons.Rounded.Adjust,
            tripMeter = Icons.Rounded.Route,
            tripTune = Icons.Rounded.Tune,
            tripReset = Icons.Rounded.RestartAlt
        )
    ),
    TITANIUM_MINIMAL_PRO(
        id = "titanium_minimal_pro",
        styleLabelAr = "أيقونات أندرويد مربعة ملونة • بار سفلي متصل ومقسم",
        shapeMode = TabShapeMode.ULTRA_MINIMAL,
        iconBadgeMode = IconBadgeMode.PLAIN,
        surfaceDecoratorMode = SurfaceDecoratorMode.MINIMAL_HAIRLINE,
        borderWidthDp = 0.95f,
        dockBarMode = DockBarMode.CONNECTED_ANDROID_COLOR,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Outlined.GridView,
            navigation = Icons.Outlined.LocationOn,
            media = Icons.Outlined.MenuBook,
            maintenance = Icons.Outlined.Build,
            vehicle = Icons.Outlined.DirectionsCar,
            customize = Icons.Outlined.Settings,
            phone = Icons.Outlined.Call,
            layoutEditor = Icons.Outlined.Settings,
            dimensions = Icons.Outlined.AspectRatio,
            obd = Icons.Outlined.DirectionsCar,
            gps = Icons.Outlined.LocationOn,
            internet = Icons.Rounded.Wifi,
            bluetooth = Icons.Rounded.Bluetooth,
            engineTemp = Icons.Outlined.Thermostat,
            gearboxTemp = Icons.Outlined.Settings,
            tirePressure = Icons.Outlined.TireRepair,
            tripMeter = Icons.Outlined.LocationOn,
            tripTune = Icons.Outlined.Tune,
            tripReset = Icons.Outlined.RestartAlt
        )
    ),
    OCEAN_BOAT_GLOW(
        id = "ocean_boat_glow",
        styleLabelAr = "أيقونات أندرويد ناعمة • بار سفلي متصل بفواصل",
        shapeMode = TabShapeMode.OCEAN_BOAT,
        iconBadgeMode = IconBadgeMode.PLAIN,
        surfaceDecoratorMode = SurfaceDecoratorMode.MINIMAL_HAIRLINE,
        borderWidthDp = 1.0f,
        dockBarMode = DockBarMode.CONNECTED_ANDROID_LINE,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.GridView,
            navigation = Icons.Outlined.LocationOn,
            media = Icons.Outlined.MenuBook,
            maintenance = Icons.Outlined.Build,
            vehicle = Icons.Outlined.DirectionsCar,
            customize = Icons.Outlined.Settings,
            phone = Icons.Outlined.Call,
            layoutEditor = Icons.Outlined.Settings,
            dimensions = Icons.Outlined.AspectRatio,
            obd = Icons.Outlined.DirectionsCar,
            gps = Icons.Outlined.LocationOn,
            internet = Icons.Rounded.Wifi,
            bluetooth = Icons.Rounded.Bluetooth,
            engineTemp = Icons.Outlined.Thermostat,
            gearboxTemp = Icons.Outlined.Tune,
            tirePressure = Icons.Outlined.TireRepair,
            tripMeter = Icons.Outlined.LocationOn,
            tripTune = Icons.Outlined.Tune,
            tripReset = Icons.Outlined.RestartAlt
        )
    ),
    RETRO_ARCH_BRASS(
        id = "retro_arch_brass",
        styleLabelAr = "أيقونات كلاسيكية متكاملة داخل بطاقة مستديرة هادئة",
        shapeMode = TabShapeMode.DOME_ARCH,
        iconBadgeMode = IconBadgeMode.ROUNDED_CHIP,
        surfaceDecoratorMode = SurfaceDecoratorMode.SIDE_STRIPE,
        borderWidthDp = 1.1f,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.Apps,
            navigation = Icons.Rounded.Explore,
            media = Icons.Rounded.MenuBook,
            maintenance = Icons.Rounded.Build,
            vehicle = Icons.Rounded.DirectionsCar,
            customize = Icons.Rounded.Tune,
            phone = Icons.Rounded.PhoneInTalk,
            layoutEditor = Icons.Rounded.DashboardCustomize,
            dimensions = Icons.Rounded.AspectRatio,
            obd = Icons.Rounded.DirectionsCar,
            gps = Icons.Rounded.Explore,
            internet = Icons.Rounded.Language,
            bluetooth = Icons.Rounded.Bluetooth,
            engineTemp = Icons.Rounded.DeviceThermostat,
            gearboxTemp = Icons.Rounded.Settings,
            tirePressure = Icons.Rounded.TireRepair,
            tripMeter = Icons.Rounded.Route,
            tripTune = Icons.Rounded.Tune,
            tripReset = Icons.Rounded.RestartAlt
        )
    ),
    COSMIC_BEVEL_PRISM(
        id = "cosmic_bevel_prism",
        styleLabelAr = "أيقونات مصممة بدقة • هالة إضاءة ليلية ناعمة",
        shapeMode = TabShapeMode.COSMIC_BEVEL,
        iconBadgeMode = IconBadgeMode.GRADIENT_ORB,
        surfaceDecoratorMode = SurfaceDecoratorMode.DIAGONAL_SHEEN,
        borderWidthDp = 1.05f,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.ViewModule,
            navigation = Icons.Rounded.Map,
            media = Icons.Rounded.LibraryBooks,
            maintenance = Icons.Rounded.Engineering,
            vehicle = Icons.Rounded.DirectionsCarFilled,
            customize = Icons.Rounded.Palette,
            phone = Icons.Rounded.Call,
            layoutEditor = Icons.Rounded.AutoAwesomeMosaic,
            dimensions = Icons.Rounded.FitScreen,
            obd = Icons.Rounded.Speed,
            gps = Icons.Rounded.MyLocation,
            internet = Icons.Rounded.Public,
            bluetooth = Icons.Rounded.SettingsBluetooth,
            engineTemp = Icons.Rounded.DeviceThermostat,
            gearboxTemp = Icons.Rounded.Engineering,
            tirePressure = Icons.Rounded.TireRepair,
            tripMeter = Icons.Rounded.Route,
            tripTune = Icons.Rounded.DisplaySettings,
            tripReset = Icons.Rounded.RestartAlt
        )
    ),
    AURORA_BUBBLE_FRESH(
        id = "aurora_bubble_fresh",
        styleLabelAr = "أيقونات أندرويد ملونة • بار سفلي متصل ومقسم",
        shapeMode = TabShapeMode.BUBBLE_PILL,
        iconBadgeMode = IconBadgeMode.PLAIN,
        surfaceDecoratorMode = SurfaceDecoratorMode.MINIMAL_HAIRLINE,
        borderWidthDp = 0.95f,
        dockBarMode = DockBarMode.CONNECTED_ANDROID_COLOR,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.GridView,
            navigation = Icons.Outlined.LocationOn,
            media = Icons.Outlined.MenuBook,
            maintenance = Icons.Outlined.Build,
            vehicle = Icons.Outlined.DirectionsCar,
            customize = Icons.Outlined.Settings,
            phone = Icons.Rounded.Call,
            layoutEditor = Icons.Outlined.Settings,
            dimensions = Icons.Outlined.AspectRatio,
            obd = Icons.Outlined.DirectionsCar,
            gps = Icons.Outlined.LocationOn,
            internet = Icons.Rounded.Wifi,
            bluetooth = Icons.Rounded.Bluetooth,
            engineTemp = Icons.Outlined.DeviceThermostat,
            gearboxTemp = Icons.Outlined.Tune,
            tirePressure = Icons.Outlined.TireRepair,
            tripMeter = Icons.Outlined.LocationOn,
            tripTune = Icons.Outlined.Tune,
            tripReset = Icons.Outlined.RestartAlt
        )
    ),
    EXECUTIVE_TICKET_ELITE(
        id = "executive_ticket_elite",
        styleLabelAr = "أيقونات تنفيذية كلاسيكية • شارة زجاجية فاخرة",
        shapeMode = TabShapeMode.EXECUTIVE_TICKET,
        iconBadgeMode = IconBadgeMode.ROUNDED_CHIP,
        surfaceDecoratorMode = SurfaceDecoratorMode.DOUBLE_FRAME,
        borderWidthDp = 1.1f,
        iconSet = CockpitThemeIconSet(
            apps = Icons.Rounded.Widgets,
            navigation = Icons.Rounded.Map,
            media = Icons.Rounded.ImportContacts,
            maintenance = Icons.Rounded.BuildCircle,
            vehicle = Icons.Rounded.DirectionsCar,
            customize = Icons.Rounded.ColorLens,
            phone = Icons.Rounded.Phone,
            layoutEditor = Icons.Rounded.DashboardCustomize,
            dimensions = Icons.Rounded.AspectRatio,
            obd = Icons.Rounded.DirectionsCar,
            gps = Icons.Rounded.GpsFixed,
            internet = Icons.Rounded.Wifi,
            bluetooth = Icons.Rounded.BluetoothConnected,
            engineTemp = Icons.Rounded.DeviceThermostat,
            gearboxTemp = Icons.Rounded.Settings,
            tirePressure = Icons.Rounded.TireRepair,
            tripMeter = Icons.Rounded.Route,
            tripTune = Icons.Rounded.Tune,
            tripReset = Icons.Rounded.RestartAlt
        )
    );

    fun cardShape(compact: Boolean = false): CornerBasedShape = shapeMode.cardShape(compact)

    val isConnectedAndroidBar: Boolean
        get() = dockBarMode != DockBarMode.SEPARATE_CARDS

    @DrawableRes
    fun androidDockTileDrawableOrNull(route: String): Int? {
        if (dockBarMode != DockBarMode.CONNECTED_ANDROID_COLOR) return null
        return when (route) {
            "apps" -> R.drawable.ic_android_tile_apps
            "navigation" -> R.drawable.ic_android_tile_maps
            "media" -> R.drawable.ic_android_tile_quran
            "maintenance" -> R.drawable.ic_android_tile_maintenance
            "vehicle" -> R.drawable.ic_android_tile_vehicle
            "customize" -> R.drawable.ic_android_tile_settings
            "phone" -> R.drawable.ic_android_tile_phone
            else -> null
        }
    }

    companion object {
        fun fromId(id: String): CockpitUiStylePreset =
            entries.firstOrNull { it.id == id } ?: CLASSIC_GOLD_PILL
    }
}

fun Modifier.themeSurfaceDecorator(
    mode: SurfaceDecoratorMode,
    highlightColor: Color,
    isActive: Boolean = false
): Modifier = composed {
    val drawBlock: CacheDrawScope.() -> DrawResult = remember(mode, highlightColor, isActive) {
        {
            val alphaBoost = if (isActive) 0.72f else 0.34f
            when (mode) {
                SurfaceDecoratorMode.TOP_NEON -> {
                    val brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, highlightColor.copy(alpha = alphaBoost), Color.Transparent)
                    )
                    val y = 1.2.dp.toPx()
                    val stroke = if (isActive) 2.dp.toPx() else 1.4.dp.toPx()
                    val start = Offset(0f, y)
                    val end = Offset(size.width, y)
                    onDrawBehind {
                        drawLine(brush = brush, start = start, end = end, strokeWidth = stroke)
                    }
                }
                SurfaceDecoratorMode.BOTTOM_LASER -> {
                    val brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, highlightColor.copy(alpha = alphaBoost), Color.Transparent)
                    )
                    val y = size.height - 1.2.dp.toPx()
                    val stroke = if (isActive) 2.2.dp.toPx() else 1.5.dp.toPx()
                    val start = Offset(0f, y)
                    val end = Offset(size.width, y)
                    onDrawBehind {
                        drawLine(brush = brush, start = start, end = end, strokeWidth = stroke)
                    }
                }
                SurfaceDecoratorMode.SIDE_STRIPE -> {
                    val color = highlightColor.copy(alpha = alphaBoost)
                    val x = size.width - 2.dp.toPx()
                    val stroke = 2.4.dp.toPx()
                    val start = Offset(x, size.height * 0.22f)
                    val end = Offset(x, size.height * 0.78f)
                    onDrawBehind {
                        drawLine(color = color, start = start, end = end, strokeWidth = stroke)
                    }
                }
                SurfaceDecoratorMode.DOUBLE_FRAME -> {
                    val brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, highlightColor.copy(alpha = alphaBoost * 0.85f), Color.Transparent)
                    )
                    val topY = 1.dp.toPx()
                    val bottomY = size.height - 1.dp.toPx()
                    val stroke = 1.4.dp.toPx()
                    val topStart = Offset(0f, topY)
                    val topEnd = Offset(size.width, topY)
                    val bottomStart = Offset(0f, bottomY)
                    val bottomEnd = Offset(size.width, bottomY)
                    onDrawBehind {
                        drawLine(brush = brush, start = topStart, end = topEnd, strokeWidth = stroke)
                        drawLine(brush = brush, start = bottomStart, end = bottomEnd, strokeWidth = stroke)
                    }
                }
                SurfaceDecoratorMode.DIAGONAL_SHEEN -> {
                    val brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, highlightColor.copy(alpha = alphaBoost * 0.55f), Color.Transparent)
                    )
                    val start = Offset(0f, size.height * 0.22f)
                    val end = Offset(size.width, 0f)
                    val stroke = 1.5.dp.toPx()
                    onDrawBehind {
                        drawLine(brush = brush, start = start, end = end, strokeWidth = stroke)
                    }
                }
                SurfaceDecoratorMode.MINIMAL_HAIRLINE -> {
                    if (isActive) {
                        val color = highlightColor.copy(alpha = 0.65f)
                        val y = size.height - 1.5.dp.toPx()
                        val start = Offset(size.width * 0.30f, y)
                        val end = Offset(size.width * 0.70f, y)
                        val stroke = 1.6.dp.toPx()
                        onDrawBehind {
                            drawLine(color = color, start = start, end = end, strokeWidth = stroke)
                        }
                    } else {
                        onDrawBehind { }
                    }
                }
            }
        }
    }
    drawWithCache(drawBlock)
}

@Composable
fun ThemeDecoratedIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
    badgeMode: IconBadgeMode,
    iconSize: Dp = 20.dp,
    containerSize: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    when (badgeMode) {
        IconBadgeMode.PLAIN -> {
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = tint,
                modifier = modifier.size(iconSize)
            )
        }
        IconBadgeMode.CIRCLE_TINT -> {
            Box(
                modifier = modifier
                    .size(containerSize)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size((iconSize.value * 0.94f).dp)
                )
            }
        }
        IconBadgeMode.CAPSULE_PILL -> {
            Surface(
                modifier = modifier.size(width = containerSize + 6.dp, height = containerSize - 2.dp),
                shape = RoundedCornerShape(10.dp),
                color = tint.copy(alpha = 0.13f),
                border = BorderStroke(0.7.dp, tint.copy(alpha = 0.36f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = imageVector,
                        contentDescription = contentDescription,
                        tint = tint,
                        modifier = Modifier.size((iconSize.value * 0.92f).dp)
                    )
                }
            }
        }
        IconBadgeMode.CHAMFER_BADGE -> {
            Surface(
                modifier = modifier.size(containerSize),
                shape = CutCornerShape(5.dp),
                color = tint.copy(alpha = 0.13f),
                border = BorderStroke(0.75.dp, tint.copy(alpha = 0.44f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = imageVector,
                        contentDescription = contentDescription,
                        tint = tint,
                        modifier = Modifier.size((iconSize.value * 0.92f).dp)
                    )
                }
            }
        }
        IconBadgeMode.OUTLINE_RING -> {
            Surface(
                modifier = modifier.size(containerSize),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(0.95.dp, tint.copy(alpha = 0.50f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = imageVector,
                        contentDescription = contentDescription,
                        tint = tint,
                        modifier = Modifier.size((iconSize.value * 0.92f).dp)
                    )
                }
            }
        }
        IconBadgeMode.GRADIENT_ORB -> {
            Box(
                modifier = modifier
                    .size(containerSize)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(tint.copy(alpha = 0.25f), tint.copy(alpha = 0.04f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size((iconSize.value * 0.94f).dp)
                )
            }
        }
        IconBadgeMode.ROUNDED_CHIP -> {
            Surface(
                modifier = modifier.size(containerSize),
                shape = RoundedCornerShape(7.dp),
                color = tint.copy(alpha = 0.12f),
                border = BorderStroke(0.75.dp, tint.copy(alpha = 0.38f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = imageVector,
                        contentDescription = contentDescription,
                        tint = tint,
                        modifier = Modifier.size((iconSize.value * 0.92f).dp)
                    )
                }
            }
        }
    }
}
