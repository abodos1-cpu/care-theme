package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.preferences.CockpitSettings
import com.example.data.preferences.DEFAULT_DOCK_TABS_ORDER
import com.example.data.preferences.DEFAULT_HOME_BOTTOM_TILES_ORDER
import com.example.data.preferences.DEFAULT_HOME_MIDDLE_WIDGETS_ORDER
import com.example.data.preferences.DEFAULT_TOP_BAR_ICONS_ORDER
import com.example.data.preferences.normalizeOrderedKeys
import com.example.ui.CockpitDestination
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class LayoutEditorSection(val id: String, val labelAr: String) {
    QUICK_NAV("quick_nav", "التنقل السريع"),
    DOCK_TABS("dock_tabs", "التبويبات السفلية"),
    HOME_WIDGETS("home_widgets", "أيقونات الواجهة"),
    TOP_ICONS("top_icons", "الشريط العلوي")
}

private data class LayoutTabMeta(
    val route: String,
    val destination: CockpitDestination,
    val titleAr: String,
    val icon: ImageVector
)

private val layoutTabsMeta = listOf(
    LayoutTabMeta("apps", CockpitDestination.APPS, "التطبيقات", Icons.Rounded.Apps),
    LayoutTabMeta("navigation", CockpitDestination.NAVIGATION, "الخرائط", Icons.Rounded.Map),
    LayoutTabMeta("media", CockpitDestination.MEDIA, "القرآن", Icons.Rounded.MenuBook),
    LayoutTabMeta("maintenance", CockpitDestination.MAINTENANCE, "الصيانة", Icons.Rounded.Build),
    LayoutTabMeta("vehicle", CockpitDestination.VEHICLE, "السيارة", Icons.Rounded.DirectionsCar),
    LayoutTabMeta("customize", CockpitDestination.CUSTOMIZE, "الإعدادات", Icons.Rounded.Settings),
    LayoutTabMeta("phone", CockpitDestination.PHONE, "الاتصال", Icons.Rounded.Call)
)

@Composable
fun CockpitLayoutEditorDialog(
    settings: CockpitSettings,
    isEditLayoutMode: Boolean,
    onToggleEditLayoutMode: (Boolean) -> Unit,
    onSetDockTabVisible: (String, Boolean) -> Unit,
    onMoveDockTab: (String, Int) -> Unit,
    onSetHomeWidgetVisible: (String, Boolean) -> Unit,
    onMoveHomeMiddleWidget: (String, Int) -> Unit = { _, _ -> },
    onMoveHomeBottomTile: (String, Int) -> Unit = { _, _ -> },
    onSetTopIconVisible: (String, Boolean) -> Unit,
    onMoveTopIcon: (String, Int) -> Unit = { _, _ -> },
    onNavigate: (CockpitDestination) -> Unit,
    onResetLayout: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalCockpitAccent.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CockpitCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = accent.primary)
                    Text("إدارة التبويبات وأيقونات الشاشة", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CockpitLayoutEditorContent(
                        settings = settings,
                        isEditLayoutMode = isEditLayoutMode,
                        onToggleEditLayoutMode = {
                            onToggleEditLayoutMode(it)
                            if (it) onDismiss()
                        },
                        onSetDockTabVisible = onSetDockTabVisible,
                        onMoveDockTab = onMoveDockTab,
                        onSetHomeWidgetVisible = onSetHomeWidgetVisible,
                        onMoveHomeMiddleWidget = onMoveHomeMiddleWidget,
                        onMoveHomeBottomTile = onMoveHomeBottomTile,
                        onSetTopIconVisible = onSetTopIconVisible,
                        onMoveTopIcon = onMoveTopIcon,
                        onNavigate = {
                            onNavigate(it)
                            onDismiss()
                        },
                        onResetLayout = onResetLayout
                    )
                }
            },
            confirmButton = {
                val dialogCtx = LocalContext.current
                TextButton(
                    onClick = {
                        android.widget.Toast.makeText(dialogCtx, "تم حفظ تخطيط الواجهة ✓", android.widget.Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "حفظ", tint = accent.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ وإغلاق", color = accent.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = onResetLayout) {
                    Text("إظهار الكل", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun CockpitLayoutEditorContent(
    settings: CockpitSettings,
    isEditLayoutMode: Boolean,
    onToggleEditLayoutMode: (Boolean) -> Unit,
    onSetDockTabVisible: (String, Boolean) -> Unit,
    onMoveDockTab: (String, Int) -> Unit,
    onSetHomeWidgetVisible: (String, Boolean) -> Unit,
    onMoveHomeMiddleWidget: (String, Int) -> Unit = { _, _ -> },
    onMoveHomeBottomTile: (String, Int) -> Unit = { _, _ -> },
    onSetTopIconVisible: (String, Boolean) -> Unit,
    onMoveTopIcon: (String, Int) -> Unit = { _, _ -> },
    onNavigate: (CockpitDestination) -> Unit,
    onResetLayout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val context = LocalContext.current
    val isDefaultLauncher by produceState(initialValue = false, key1 = context) {
        value = withContext(Dispatchers.IO) { LauncherUtils.isDefaultHomeLauncher(context) }
    }
    var activeSection by remember { mutableStateOf(LayoutEditorSection.DOCK_TABS) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Direct Screen Edit Mode Switch
        Surface(
            color = if (isEditLayoutMode) accent.primarySoft else CockpitCardElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (isEditLayoutMode) accent.primary else CockpitOutline),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onToggleEditLayoutMode(!isEditLayoutMode) }
                .testTag("toggle_direct_edit_mode")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                    Column {
                        Text("التعديل المباشر بالسحب والتبديل", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("حرّك أو بدّل مواقع الأيقونات مباشرة على الشاشة الرئيسية والشريط السفلي والعلوي", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
                Switch(
                    checked = isEditLayoutMode,
                    onCheckedChange = onToggleEditLayoutMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBlack,
                        checkedTrackColor = accent.primary
                    )
                )
            }
        }

        // Smooth Section Selector Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LayoutEditorSection.entries.forEach { section ->
                val selected = section == activeSection
                Surface(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { activeSection = section }
                        .testTag("layout_section_${section.id}"),
                    color = if (selected) accent.primary else CockpitCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = section.labelAr,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ObsidianBlack else TextPrimary
                        )
                    }
                }
            }
        }

        when (activeSection) {
            LayoutEditorSection.QUICK_NAV -> {
                Text(
                    text = if (isDefaultLauncher) "الحالة: التطبيق يعمل الآن كشاشة رئيسية بديلة" else "الشاشة الرئيسية للنظام (Launcher):",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDefaultLauncher) accent.primary else TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { LauncherUtils.openHomeLauncherSettings(context) }
                            .testTag("layout_set_home_launcher_button"),
                        color = accent.primarySoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = "تعيين كشاشة رئيسية", tint = accent.primary, modifier = Modifier.size(18.dp))
                            Text("تعيين / تبديل الرئيسية", style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { LauncherUtils.returnToStockHomeLauncher(context) }
                            .testTag("layout_return_stock_home_button"),
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = "العودة للشاشة الأصلية", tint = accent.primary, modifier = Modifier.size(18.dp))
                            Text("العودة للشاشة الأصلية", style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Text("انتقال سريع وسلس إلى أي شاشة:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                val quickDestinations = listOf(
                    Triple(CockpitDestination.COCKPIT, "الشاشة الرئيسية", Icons.Rounded.Home),
                    Triple(CockpitDestination.PHONE, "الاتصال", Icons.Rounded.Call),
                    Triple(CockpitDestination.APPS, "التطبيقات", Icons.Rounded.Apps),
                    Triple(CockpitDestination.NAVIGATION, "الخرائط", Icons.Rounded.Map),
                    Triple(CockpitDestination.MEDIA, "القرآن", Icons.Rounded.MenuBook),
                    Triple(CockpitDestination.MAINTENANCE, "الصيانة", Icons.Rounded.Build),
                    Triple(CockpitDestination.VEHICLE, "السيارة", Icons.Rounded.DirectionsCar),
                    Triple(CockpitDestination.CUSTOMIZE, "الإعدادات", Icons.Rounded.Settings)
                )
                quickDestinations.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (dest, label, icon) ->
                            val tintColor = if (dest == CockpitDestination.COCKPIT) accent.primary else settings.tabColors.colorForRoute(dest.route)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onNavigate(dest) }
                                    .testTag("quick_nav_${dest.route}"),
                                color = CockpitCardElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, tintColor.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(icon, contentDescription = label, tint = tintColor, modifier = Modifier.size(20.dp))
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            LayoutEditorSection.DOCK_TABS -> {
                Text("إظهار أو إخفاء وترتيب تبويبات واختصارات الشريط السفلي:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                val orderedRoutes = settings.visibleDockTabs + DEFAULT_DOCK_TABS_ORDER.filterNot { it in settings.visibleDockTabs }
                orderedRoutes.forEach { route ->
                    val shortcutPkg = com.example.data.preferences.parseDockAppPackage(route)
                    val meta = layoutTabsMeta.firstOrNull { it.route == route }
                    if (meta == null && shortcutPkg == null) return@forEach
                    val isVisible = route in settings.visibleDockTabs
                    val tabColor = if (meta != null) settings.tabColors.colorForRoute(route) else accent.primary
                    val visibleIndex = settings.visibleDockTabs.indexOf(route)
                    val displayTitle = meta?.titleAr ?: shortcutPkg?.substringAfterLast('.') ?: route
                    val subtitleText = if (meta != null) "اضغط للفتح السريع" else "اختصار تطبيق: $shortcutPkg"

                    Surface(
                        color = if (isVisible) CockpitCardElevated else CockpitCard.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isVisible) tabColor.copy(alpha = 0.45f) else CockpitOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = meta != null) {
                                        meta?.let { onNavigate(it.destination) }
                                    }
                                    .padding(vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = meta?.icon ?: Icons.Rounded.Apps,
                                    contentDescription = displayTitle,
                                    tint = tabColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(displayTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(subtitleText, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isVisible) {
                                    Surface(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = visibleIndex > 0) { onMoveDockTab(route, -1) },
                                        color = CockpitCard,
                                        shape = CircleShape
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = "تقديم التبويب",
                                                tint = if (visibleIndex > 0) TextPrimary else TextSecondary.copy(alpha = 0.3f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = visibleIndex < settings.visibleDockTabs.lastIndex) { onMoveDockTab(route, 1) },
                                        color = CockpitCard,
                                        shape = CircleShape
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                contentDescription = "تأخير التبويب",
                                                tint = if (visibleIndex < settings.visibleDockTabs.lastIndex) TextPrimary else TextSecondary.copy(alpha = 0.3f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Switch(
                                    checked = isVisible,
                                    onCheckedChange = { onSetDockTabVisible(route, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianBlack,
                                        checkedTrackColor = tabColor
                                    ),
                                    modifier = Modifier.testTag("toggle_dock_tab_$route")
                                )
                            }
                        }
                    }
                }
            }

            LayoutEditorSection.HOME_WIDGETS -> {
                Text("تبويبات المنطقة الوسطى (اسحبها بحرية كاملة في الشاشة مع السماح بالتداخل والتكبير المباشر):", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                val middleMeta = mapOf(
                    "vehicle_badge" to Triple("أيقونة اسم السيارة (هافال H9)", Icons.Rounded.Edit, settings.showHomeVehicleBadge),
                    "themes_4k" to Triple("أيقونة الثيمات 4K", Icons.Rounded.Wallpaper, settings.showHomeThemesShortcut),
                    "smart_advisor" to Triple("أيقونة المستشار الذكي", Icons.Rounded.AutoAwesome, settings.showHomeSmartAdvisor),
                    "road_hazard_quick" to Triple("زر حفظ نقاط التحذير السريع", Icons.Rounded.Warning, settings.showHomeRoadHazardButton),
                    "speedometer" to Triple("عداد السرعة وحد الطريق", Icons.Rounded.Speed, settings.showHomeSpeedometer),
                    "prayer_qibla" to Triple("الصلاة القادمة واتجاه القبلة", Icons.Rounded.Mosque, settings.showHomePrayerWidget),
                    "weather_widget" to Triple("الطقس ودرجة الحرارة", Icons.Rounded.WbSunny, settings.showHomeWeatherWidget),
                    "vehicle_hero" to Triple("السيارة التفاعلية 3D", Icons.Rounded.DirectionsCar, settings.showHomeVehicleHero)
                )
                val orderedMiddle = normalizeOrderedKeys(settings.homeMiddleWidgetsOrder, DEFAULT_HOME_MIDDLE_WIDGETS_ORDER)
                orderedMiddle.forEachIndexed { idx, key ->
                    val meta = middleMeta[key] ?: return@forEachIndexed
                    LayoutToggleRow(
                        title = meta.first,
                        icon = meta.second,
                        checked = meta.third,
                        accentColor = accent.primary,
                        testTag = "toggle_home_widget_$key",
                        onCheckedChange = { onSetHomeWidgetVisible(key, it) },
                        canMoveEarlier = idx > 0,
                        canMoveLater = idx < orderedMiddle.lastIndex,
                        onMoveEarlier = { onMoveHomeMiddleWidget(key, -1) },
                        onMoveLater = { onMoveHomeMiddleWidget(key, 1) }
                    )
                }

                Text("ترتيب وإظهار أيقونات الشريط السفلي السريع:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                val bottomMeta = mapOf(
                    "trip_meter" to Triple("عداد الرحلة والوقت", Icons.Rounded.Route, settings.showHomeTripMeter),
                    "tile_engine_temp" to Triple("أيقونة حرارة المحرك", Icons.Rounded.DeviceThermostat, settings.showTileEngineTemp),
                    "tile_gearbox_temp" to Triple("أيقونة حرارة القير", Icons.Rounded.Settings, settings.showTileGearboxTemp),
                    "tile_tire_pressure" to Triple("أيقونة ضغط الإطارات", Icons.Rounded.TireRepair, settings.showTileTirePressure),
                    "tile_maintenance" to Triple("أيقونة تذكير الصيانة", Icons.Rounded.Build, settings.showTileMaintenance)
                )
                val orderedBottom = (settings.homeBottomTilesOrder + DEFAULT_HOME_BOTTOM_TILES_ORDER.filterNot { it in settings.homeBottomTilesOrder }).distinct()
                orderedBottom.forEachIndexed { idx, key ->
                    val meta = bottomMeta[key] ?: return@forEachIndexed
                    LayoutToggleRow(
                        title = meta.first,
                        icon = meta.second,
                        checked = meta.third,
                        accentColor = accent.primary,
                        testTag = "toggle_home_widget_$key",
                        onCheckedChange = { onSetHomeWidgetVisible(key, it) },
                        canMoveEarlier = idx > 0,
                        canMoveLater = idx < orderedBottom.lastIndex,
                        onMoveEarlier = { onMoveHomeBottomTile(key, -1) },
                        onMoveLater = { onMoveHomeBottomTile(key, 1) }
                    )
                }
            }

            LayoutEditorSection.TOP_ICONS -> {
                Text("ترتيب وإظهار أيقونات الشريط العلوي (بما فيها زر الواجهة):", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                LayoutToggleRow(
                    title = "أيقونة الطقس ودرجة الحرارة",
                    icon = Icons.Rounded.WbSunny,
                    checked = settings.showTopWeather,
                    accentColor = accent.primary,
                    testTag = "toggle_top_icon_weather",
                    onCheckedChange = { onSetTopIconVisible("weather", it) }
                )
                val topMeta = mapOf(
                    "layout_editor" to Triple("زر الواجهة في الشريط العلوي", Icons.Rounded.DashboardCustomize, settings.showTopLayoutEditor),
                    "dimensions" to Triple("زر أبعاد الشاشة", Icons.Rounded.AspectRatio, settings.showTopDimensions),
                    "compass" to Triple("البوصلة المباشرة", Icons.Rounded.Explore, settings.showTopCompass),
                    "connectivity" to Triple("GPS والإنترنت والبلوتوث", Icons.Rounded.GpsFixed, settings.showTopConnectivity),
                    "mini_map" to Triple("أيقونة الخريطة المصغرة العائمة", Icons.Rounded.Navigation, settings.showTopMiniMap)
                )
                val orderedTop = (settings.topBarIconsOrder + DEFAULT_TOP_BAR_ICONS_ORDER.filterNot { it in settings.topBarIconsOrder }).distinct()
                orderedTop.forEachIndexed { idx, key ->
                    val meta = topMeta[key] ?: return@forEachIndexed
                    LayoutToggleRow(
                        title = meta.first,
                        icon = meta.second,
                        checked = meta.third,
                        accentColor = accent.primary,
                        testTag = "toggle_top_icon_$key",
                        onCheckedChange = { onSetTopIconVisible(key, it) },
                        canMoveEarlier = idx > 0,
                        canMoveLater = idx < orderedTop.lastIndex,
                        onMoveEarlier = { onMoveTopIcon(key, -1) },
                        onMoveLater = { onMoveTopIcon(key, 1) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onResetLayout)
                    .testTag("reset_layout_default_button"),
                color = CockpitCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CockpitOutline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إظهار الكل", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        android.widget.Toast.makeText(context, "تم حفظ إعدادات التبويبات والأيقونات ✓", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    .testTag("save_layout_editor_button"),
                color = accent.primary,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "حفظ", tint = ObsidianBlack, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ التعديل", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = ObsidianBlack)
                }
            }
        }
    }
}

@Composable
private fun LayoutToggleRow(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    accentColor: Color,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
    canMoveEarlier: Boolean = false,
    canMoveLater: Boolean = false,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null
) {
    Surface(
        color = if (checked) CockpitCardElevated else CockpitCard.copy(alpha = 0.7f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (checked) accentColor.copy(alpha = 0.42f) else CockpitOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = title, tint = if (checked) accentColor else TextSecondary, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = if (checked) TextPrimary else TextSecondary)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (onMoveEarlier != null && onMoveLater != null) {
                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canMoveEarlier, onClick = onMoveEarlier),
                        color = CockpitCard,
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "تقديم",
                                tint = if (canMoveEarlier) TextPrimary else TextSecondary.copy(alpha = 0.3f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canMoveLater, onClick = onMoveLater),
                        color = CockpitCard,
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "تأخير",
                                tint = if (canMoveLater) TextPrimary else TextSecondary.copy(alpha = 0.3f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBlack,
                        checkedTrackColor = accentColor
                    ),
                    modifier = Modifier.testTag(testTag)
                )
            }
        }
    }
}
