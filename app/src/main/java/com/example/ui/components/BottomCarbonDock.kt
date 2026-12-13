package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.apps.DeviceAppsLoader
import com.example.data.apps.InstalledAppInfo
import com.example.data.apps.resolvePreferredNavigationDisplayName
import com.example.data.preferences.HudBackgroundStyle
import com.example.data.preferences.TabColorConfig
import com.example.data.preferences.parseDockAppPackage
import com.example.data.preferences.resolveHudGlassColor
import com.example.ui.CockpitDestination
import com.example.ui.theme.CockpitUiStylePreset
import com.example.ui.theme.DockBarMode
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.LocalCockpitUiStyle
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.ThemeDecoratedIcon
import com.example.ui.theme.themeSurfaceDecorator
import kotlinx.coroutines.launch

@Immutable
data class BottomDockRenderState(
    val tabColors: TabColorConfig,
    val bottomBarUnifiedColorArgb: Long?,
    val hudBackgroundStyle: HudBackgroundStyle,
    val tabBackgroundAlpha: Float,
    val bottomBarIconsScale: Float,
    val visibleDockTabs: List<String>,
    val deviceAppsCount: Int,
    val currentTrackTitle: String,
    val oilRemainingPercent: Int,
    val engineTempC: Int,
    val frontLeftTirePsi: Int,
    val isBluetoothConnected: Boolean,
    val deviceApps: List<InstalledAppInfo> = emptyList(),
    val preferredNavigationAppPackage: String = ""
)

private data class BottomDockTab(
    val key: String,
    val destination: CockpitDestination?,
    val shortcutPackage: String?,
    val titleAr: String,
    val icon: ImageVector,
    val appIconBitmap: ImageBitmap?,
    val badgeText: String,
    val tabColor: Color
)

@Composable
fun BottomCarbonDock(
    currentDestination: CockpitDestination,
    dockState: BottomDockRenderState,
    onSelect: (CockpitDestination) -> Unit,
    onLaunchExternalNavigation: (() -> Unit)? = null,
    onSelectPreferredNavApp: (String) -> Unit = {},
    onOpenLayoutEditor: () -> Unit = {},
    onMoveDockTab: (String, Int) -> Unit = { _, _ -> },
    onMoveDockTabToIndex: (String, Int) -> Unit = { _, _ -> },
    onSwapDockTabs: (String, String) -> Unit = { _, _ -> },
    onSetDockTabVisible: (String, Boolean) -> Unit = { _, _ -> },
    onAddDockAppShortcut: (String, Int?) -> Unit = { _, _ -> },
    onReplaceDockItemWithApp: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    isShortScreen: Boolean = false,
    isEditLayoutMode: Boolean = false,
    availableWidthDp: Dp = 900.dp
) {
    val context = LocalContext.current
    val accent = LocalCockpitAccent.current
    val uiStyle = LocalCockpitUiStyle.current
    val iconSet = uiStyle.iconSet
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val tabColors = dockState.tabColors
    val unifiedBottomColor = dockState.bottomBarUnifiedColorArgb?.let { Color(it.toInt()) }
    val hasCustomBottomColor = unifiedBottomColor != null
    val tabAlpha = dockState.tabBackgroundAlpha.coerceIn(0.05f, 0.88f)
    val glassBase = resolveHudGlassColor(
        style = dockState.hudBackgroundStyle,
        accent = accent,
        alpha = tabAlpha
    )
    val oilRemaining = dockState.oilRemainingPercent
    val bottomScale = dockState.bottomBarIconsScale.coerceIn(0.75f, 1.45f)

    var selectedSwapRoute by remember(isEditLayoutMode) { mutableStateOf<String?>(null) }
    var showNavAppPickerDialog by remember { mutableStateOf(false) }
    var pendingShortcutTargetIndex by remember { mutableStateOf<Int?>(null) }
    var replaceTargetItemKey by remember { mutableStateOf<String?>(null) }
    var managingDockItemKey by remember { mutableStateOf<String?>(null) }

    val preferredNavName = remember(dockState.preferredNavigationAppPackage, dockState.deviceApps) {
        resolvePreferredNavigationDisplayName(
            preferredPackage = dockState.preferredNavigationAppPackage,
            installedApps = dockState.deviceApps
        )
    }

    val deviceAppsByPackage = remember(dockState.deviceApps) {
        dockState.deviceApps.associateBy { it.packageName }
    }

    val tabs = remember(
        dockState,
        iconSet,
        unifiedBottomColor,
        preferredNavName,
        deviceAppsByPackage,
        accent.primary
    ) {
        val builtInByRoute = mapOf(
            CockpitDestination.APPS.route to BottomDockTab(
                key = CockpitDestination.APPS.route,
                destination = CockpitDestination.APPS,
                shortcutPackage = null,
                titleAr = "التطبيقات",
                icon = iconSet.apps,
                appIconBitmap = null,
                badgeText = "${dockState.deviceAppsCount} تطبيق",
                tabColor = unifiedBottomColor ?: tabColors.apps
            ),
            CockpitDestination.NAVIGATION.route to BottomDockTab(
                key = CockpitDestination.NAVIGATION.route,
                destination = CockpitDestination.NAVIGATION,
                shortcutPackage = null,
                titleAr = "الخرائط",
                icon = iconSet.navigation,
                appIconBitmap = null,
                badgeText = preferredNavName,
                tabColor = unifiedBottomColor ?: tabColors.navigation
            ),
            CockpitDestination.MEDIA.route to BottomDockTab(
                key = CockpitDestination.MEDIA.route,
                destination = CockpitDestination.MEDIA,
                shortcutPackage = null,
                titleAr = "القرآن",
                icon = iconSet.media,
                appIconBitmap = null,
                badgeText = dockState.currentTrackTitle,
                tabColor = unifiedBottomColor ?: tabColors.media
            ),
            CockpitDestination.MAINTENANCE.route to BottomDockTab(
                key = CockpitDestination.MAINTENANCE.route,
                destination = CockpitDestination.MAINTENANCE,
                shortcutPackage = null,
                titleAr = "الصيانة",
                icon = iconSet.maintenance,
                appIconBitmap = null,
                badgeText = "الزيت $oilRemaining%",
                tabColor = unifiedBottomColor ?: tabColors.maintenance
            ),
            CockpitDestination.VEHICLE.route to BottomDockTab(
                key = CockpitDestination.VEHICLE.route,
                destination = CockpitDestination.VEHICLE,
                shortcutPackage = null,
                titleAr = "السيارة",
                icon = iconSet.vehicle,
                appIconBitmap = null,
                badgeText = "${dockState.engineTempC}°C • ${dockState.frontLeftTirePsi} PSI",
                tabColor = unifiedBottomColor ?: tabColors.vehicle
            ),
            CockpitDestination.CUSTOMIZE.route to BottomDockTab(
                key = CockpitDestination.CUSTOMIZE.route,
                destination = CockpitDestination.CUSTOMIZE,
                shortcutPackage = null,
                titleAr = "الإعدادات",
                icon = iconSet.customize,
                appIconBitmap = null,
                badgeText = "الثيمات والشفافية",
                tabColor = unifiedBottomColor ?: tabColors.customize
            ),
            CockpitDestination.PHONE.route to BottomDockTab(
                key = CockpitDestination.PHONE.route,
                destination = CockpitDestination.PHONE,
                shortcutPackage = null,
                titleAr = "الاتصال",
                icon = iconSet.phone,
                appIconBitmap = null,
                badgeText = if (dockState.isBluetoothConnected) "جوال متصل" else "ربط الجوال",
                tabColor = unifiedBottomColor ?: tabColors.phone
            )
        )

        dockState.visibleDockTabs.mapNotNull { key ->
            builtInByRoute[key] ?: parseDockAppPackage(key)?.let { pkg ->
                val appInfo = deviceAppsByPackage[pkg]
                BottomDockTab(
                    key = key,
                    destination = null,
                    shortcutPackage = pkg,
                    titleAr = appInfo?.label ?: pkg.substringAfterLast('.'),
                    icon = Icons.Rounded.Apps,
                    appIconBitmap = appInfo?.icon,
                    badgeText = "اختصار سريع",
                    tabColor = unifiedBottomColor ?: accent.primary
                )
            }
        }
    }

    val pageSize = if (availableWidthDp >= 560.dp) 7 else 4
    val dataPages = maxOf(1, (tabs.size + pageSize - 1) / pageSize)
    // Always keep at least 2 pages, and add an empty trailing page whenever all pages are full
    val totalPages = when {
        tabs.size <= pageSize -> 2
        tabs.size % pageSize == 0 -> (dataPages + 1).coerceAtMost(5)
        else -> dataPages.coerceIn(2, 5)
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { totalPages })

    fun launchExternalNavigation() {
        if (onLaunchExternalNavigation != null) {
            onLaunchExternalNavigation()
        } else {
            DeviceAppsLoader.launchPreferredNavigationApp(
                context = context,
                preferredPackage = dockState.preferredNavigationAppPackage,
                adjacentSplit = false,
                onOpenBuiltinMap = { onSelect(CockpitDestination.NAVIGATION) }
            )
        }
    }

    fun handleTabTap(tab: BottomDockTab) {
        if (isEditLayoutMode) {
            val currentSwap = selectedSwapRoute
            if (currentSwap == null) {
                selectedSwapRoute = tab.key
            } else if (currentSwap == tab.key) {
                selectedSwapRoute = null
            } else {
                onSwapDockTabs(currentSwap, tab.key)
                selectedSwapRoute = null
            }
            return
        }

        if (tab.shortcutPackage != null) {
            if (!DeviceAppsLoader.launchApp(context, tab.shortcutPackage, adjacentSplit = false)) {
                managingDockItemKey = tab.key
            }
            return
        }

        val dest = tab.destination ?: return
        if (dest == CockpitDestination.NAVIGATION) {
            launchExternalNavigation()
        } else if (currentDestination == dest) {
            onSelect(CockpitDestination.COCKPIT)
        } else {
            onSelect(dest)
        }
    }

    fun handleTabLongPress(tab: BottomDockTab) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (tab.destination == CockpitDestination.NAVIGATION && !isEditLayoutMode) {
            showNavAppPickerDialog = true
        } else {
            managingDockItemKey = tab.key
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = if (isShortScreen) 2.dp else 3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isEditLayoutMode,
                beyondViewportPageCount = 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bottom_dock_pager")
            ) { pageIndex ->
                val pageStart = pageIndex * pageSize
                val pageIndices = pageStart until (pageStart + pageSize)

                if (uiStyle.isConnectedAndroidBar) {
                    ConnectedAndroidBottomBarPage(
                        pageIndices = pageIndices,
                        tabs = tabs,
                        uiStyle = uiStyle,
                        currentDestination = currentDestination,
                        isShortScreen = isShortScreen,
                        bottomScale = bottomScale,
                        glassBaseColor = glassBase,
                        tabAlpha = tabAlpha,
                        unifiedBottomColor = unifiedBottomColor,
                        hasCustomBottomColor = hasCustomBottomColor,
                        isEditLayoutMode = isEditLayoutMode,
                        selectedSwapRoute = selectedSwapRoute,
                        onClickTab = ::handleTabTap,
                        onLongClickTab = ::handleTabLongPress,
                        onClickEmptySlot = { slotIdx ->
                            replaceTargetItemKey = null
                            pendingShortcutTargetIndex = slotIdx.coerceAtMost(tabs.size)
                        },
                        onMoveDockTab = onMoveDockTab,
                        onSetDockTabVisible = onSetDockTabVisible
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pageIndices.forEach { globalIdx ->
                            val tab = tabs.getOrNull(globalIdx)
                            if (tab != null) {
                                DockTabItem(
                                    tab = tab,
                                    isSelected = tab.destination != null && currentDestination == tab.destination,
                                    isShortScreen = isShortScreen,
                                    bottomScale = bottomScale,
                                    glassBaseColor = glassBase,
                                    tabAlpha = tabAlpha,
                                    isEditLayoutMode = isEditLayoutMode,
                                    isSwapSource = isEditLayoutMode && selectedSwapRoute == tab.key,
                                    canMoveEarlier = globalIdx > 0,
                                    canMoveLater = globalIdx < tabs.lastIndex,
                                    onClick = { handleTabTap(tab) },
                                    onLongClick = { handleTabLongPress(tab) },
                                    onMoveEarlier = { onMoveDockTab(tab.key, -1) },
                                    onMoveLater = { onMoveDockTab(tab.key, 1) },
                                    onHideTab = { onSetDockTabVisible(tab.key, false) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                DockAddShortcutEmptySlot(
                                    globalIndex = globalIdx,
                                    isFirstEmptyOnPage = globalIdx == tabs.size || globalIdx == pageStart,
                                    isShortScreen = isShortScreen,
                                    bottomScale = bottomScale,
                                    glassBaseColor = glassBase,
                                    tabAlpha = tabAlpha,
                                    tabShape = uiStyle.cardShape(compact = false),
                                    accentColor = unifiedBottomColor ?: accent.primary,
                                    onClick = {
                                        replaceTargetItemKey = null
                                        pendingShortcutTargetIndex = globalIdx.coerceAtMost(tabs.size)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Sleek Page Indicator Strip (Swipe OR tap directly to jump between Main Dock & Shortcuts Page 2+)
            if (totalPages > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalPages) { pageIdx ->
                        val activePage = pagerState.currentPage == pageIdx
                        val indicatorWidth by animateDpAsState(
                            targetValue = if (activePage) 28.dp else 10.dp,
                            animationSpec = tween(durationMillis = 160),
                            label = "dock_page_width"
                        )
                        val indicatorColor by animateColorAsState(
                            targetValue = if (activePage) accent.primary else Color.White.copy(alpha = 0.28f),
                            animationSpec = tween(durationMillis = 160),
                            label = "dock_page_color"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(pageIdx) }
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("dock_page_indicator_$pageIdx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(indicatorWidth)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(indicatorColor)
                            )
                            Text(
                                text = when (pageIdx) {
                                    0 -> "الرئيسية"
                                    1 -> "الاختصارات +"
                                    else -> "صفحة ${pageIdx + 1}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = if (activePage) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (activePage) accent.primary else LocalCockpitTextColors.current.secondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNavAppPickerDialog) {
        NavigationAppPickerDialog(
            currentPreferredPackage = dockState.preferredNavigationAppPackage,
            deviceApps = dockState.deviceApps,
            onSelectNavigationApp = onSelectPreferredNavApp,
            onLaunchNow = ::launchExternalNavigation,
            onOpenDockReorderForNav = {
                showNavAppPickerDialog = false
                managingDockItemKey = CockpitDestination.NAVIGATION.route
            },
            onDismiss = { showNavAppPickerDialog = false }
        )
    }

    if (pendingShortcutTargetIndex != null || replaceTargetItemKey != null) {
        val pinnedSet = remember(tabs) {
            tabs.mapNotNull { it.shortcutPackage }.toSet()
        }
        val replaceTarget = replaceTargetItemKey
        val insertIndex = pendingShortcutTargetIndex
        DockAppShortcutPickerDialog(
            installedApps = dockState.deviceApps,
            alreadyPinnedPackages = pinnedSet,
            titleAr = if (replaceTarget != null) "استبدال التبويب باختصار برنامج" else "إضافة برنامج للشريط السفلي",
            subtitleAr = "اختر يوتيوب أو الخرائط أو أي تطبيق على الشاشة للتثبيت السريع",
            onSelectAppPackage = { pkg ->
                if (replaceTarget != null) {
                    onReplaceDockItemWithApp(replaceTarget, pkg)
                } else {
                    onAddDockAppShortcut(pkg, insertIndex)
                }
            },
            onDismiss = {
                pendingShortcutTargetIndex = null
                replaceTargetItemKey = null
            }
        )
    }

    managingDockItemKey?.let { activeKey ->
        val slotSummaries = remember(tabs) {
            tabs.map { tab ->
                DockManageSlotSummary(
                    key = tab.key,
                    titleAr = tab.titleAr,
                    icon = tab.icon,
                    appIconBitmap = tab.appIconBitmap,
                    accentColor = tab.tabColor
                )
            }
        }
        DockItemManageDialog(
            selectedKey = activeKey,
            dockItems = slotSummaries,
            pageSize = pageSize,
            onSwapItems = onSwapDockTabs,
            onMoveStep = onMoveDockTab,
            onMoveToEnd = { key -> onMoveDockTabToIndex(key, Int.MAX_VALUE) },
            onReplaceWithApp = { replaceTargetItemKey = activeKey },
            onOpenNavigationAppPicker = if (activeKey == CockpitDestination.NAVIGATION.route) {
                { showNavAppPickerDialog = true }
            } else {
                null
            },
            onRemoveOrHide = { key -> onSetDockTabVisible(key, false) },
            onOpenFullLayoutEditor = onOpenLayoutEditor,
            onDismiss = { managingDockItemKey = null }
        )
    }
}

@Composable
private fun ConnectedAndroidBottomBarPage(
    pageIndices: IntRange,
    tabs: List<BottomDockTab>,
    uiStyle: CockpitUiStylePreset,
    currentDestination: CockpitDestination,
    isShortScreen: Boolean,
    bottomScale: Float,
    glassBaseColor: Color,
    tabAlpha: Float,
    unifiedBottomColor: Color? = null,
    hasCustomBottomColor: Boolean = false,
    isEditLayoutMode: Boolean,
    selectedSwapRoute: String?,
    onClickTab: (BottomDockTab) -> Unit,
    onLongClickTab: (BottomDockTab) -> Unit,
    onClickEmptySlot: (Int) -> Unit,
    onMoveDockTab: (String, Int) -> Unit,
    onSetDockTabVisible: (String, Boolean) -> Unit
) {
    val accent = LocalCockpitAccent.current
    val barHighlightColor = unifiedBottomColor ?: accent.primary
    val barShape = if (uiStyle.dockBarMode == DockBarMode.CONNECTED_ANDROID_LINE) {
        RoundedCornerShape(26.dp)
    } else {
        RoundedCornerShape(18.dp)
    }
    val barAlpha = (tabAlpha + 0.16f).coerceIn(0.24f, 0.88f)
    val scale = bottomScale.coerceIn(0.75f, 1.45f)
    val barHeightMin = ((if (isShortScreen) 58f else 68f) * scale).dp.coerceAtLeast(48.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = barHeightMin)
            .clip(barShape),
        color = Color.Transparent,
        shape = barShape,
        border = BorderStroke(
            width = if (hasCustomBottomColor) 1.4.dp else 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    barHighlightColor.copy(alpha = 0.65f),
                    barHighlightColor.copy(alpha = if (hasCustomBottomColor) 0.45f else 0.20f),
                    barHighlightColor.copy(alpha = 0.65f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            glassBaseColor.copy(alpha = barAlpha),
                            glassBaseColor.copy(alpha = (barAlpha * 0.85f).coerceAtLeast(0.16f))
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = if (isShortScreen) 3.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pageIndices.forEachIndexed { localIdx, globalIdx ->
                    val tab = tabs.getOrNull(globalIdx)
                    if (tab != null) {
                        ConnectedAndroidTabSlot(
                            tab = tab,
                            uiStyle = uiStyle,
                            isSelected = tab.destination != null && currentDestination == tab.destination,
                            isShortScreen = isShortScreen,
                            bottomScale = scale,
                            hasCustomBottomColor = hasCustomBottomColor,
                            isEditLayoutMode = isEditLayoutMode,
                            isSwapSource = isEditLayoutMode && selectedSwapRoute == tab.key,
                            canMoveEarlier = globalIdx > 0,
                            canMoveLater = globalIdx < tabs.lastIndex,
                            onClick = { onClickTab(tab) },
                            onLongClick = { onLongClickTab(tab) },
                            onMoveEarlier = { onMoveDockTab(tab.key, -1) },
                            onMoveLater = { onMoveDockTab(tab.key, 1) },
                            onHideTab = { onSetDockTabVisible(tab.key, false) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        ConnectedAndroidEmptyAddSlot(
                            globalIndex = globalIdx,
                            isHighlighted = globalIdx == tabs.size || localIdx == 0,
                            isShortScreen = isShortScreen,
                            bottomScale = scale,
                            highlightColor = barHighlightColor,
                            onClick = { onClickEmptySlot(globalIdx) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (globalIdx < pageIndices.last) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(((if (isShortScreen) 32f else 40f) * scale).dp)
                                .background(
                                    if (hasCustomBottomColor) barHighlightColor.copy(alpha = 0.34f)
                                    else Color.White.copy(alpha = 0.16f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectedAndroidEmptyAddSlot(
    globalIndex: Int,
    isHighlighted: Boolean,
    isShortScreen: Boolean,
    bottomScale: Float,
    highlightColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = bottomScale.coerceIn(0.75f, 1.45f)
    val textScale = scale.coerceIn(0.84f, 1.25f)
    Box(
        modifier = modifier
            .heightIn(min = ((if (isShortScreen) 54f else 64f) * scale).dp.coerceAtLeast(48.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("dock_add_shortcut_slot_$globalIndex"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "إضافة اختصار برنامج",
                tint = if (isHighlighted) highlightColor else Color.White.copy(alpha = 0.62f),
                modifier = Modifier.size(((if (isShortScreen) 24f else 28f) * scale).dp)
            )
            Text(
                text = if (isHighlighted) "إضافة +" else "اختصار",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = ((if (isShortScreen) 10.5f else 11.5f) * textScale).sp
                ),
                color = if (isHighlighted) highlightColor else LocalCockpitTextColors.current.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConnectedAndroidTabSlot(
    tab: BottomDockTab,
    uiStyle: CockpitUiStylePreset,
    isSelected: Boolean,
    isShortScreen: Boolean,
    bottomScale: Float,
    hasCustomBottomColor: Boolean = false,
    isEditLayoutMode: Boolean,
    isSwapSource: Boolean,
    canMoveEarlier: Boolean,
    canMoveLater: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoveEarlier: () -> Unit,
    onMoveLater: () -> Unit,
    onHideTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val swapHighlightColor = Color(0xFFFBBF24)
    val slotShape = RoundedCornerShape(14.dp)
    var dragAccumulatedPx by remember(tab.key, isEditLayoutMode) { mutableFloatStateOf(0f) }

    val activeTint = tab.tabColor
    val drawableRes = tab.destination?.let { uiStyle.androidDockTileDrawableOrNull(it.route) }
    val scale = bottomScale.coerceIn(0.75f, 1.45f)
    val textScale = scale.coerceIn(0.84f, 1.28f)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = 60),
        label = "android_tab_press"
    )

    Box(
        modifier = modifier
            .heightIn(min = ((if (isShortScreen) 54f else 64f) * scale).dp.coerceAtLeast(48.dp))
            .graphicsLayer {
                translationX = if (isEditLayoutMode) (dragAccumulatedPx * 0.22f).coerceIn(-16f, 16f) else 0f
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(slotShape)
            .background(
                when {
                    isSwapSource -> swapHighlightColor.copy(alpha = 0.24f)
                    isEditLayoutMode -> accent.primary.copy(alpha = 0.08f)
                    isSelected -> activeTint.copy(alpha = 0.16f)
                    hasCustomBottomColor -> activeTint.copy(alpha = 0.07f)
                    else -> Color.Transparent
                }
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .then(
                if (isEditLayoutMode) {
                    Modifier.pointerInput(tab.key) {
                        detectHorizontalDragGestures(
                            onDragEnd = { dragAccumulatedPx = 0f },
                            onDragCancel = { dragAccumulatedPx = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumulatedPx += dragAmount
                                val stepThreshold = 46f
                                if (dragAccumulatedPx <= -stepThreshold) {
                                    onMoveLater()
                                    dragAccumulatedPx = 0f
                                } else if (dragAccumulatedPx >= stepThreshold) {
                                    onMoveEarlier()
                                    dragAccumulatedPx = 0f
                                }
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
            .drawBehind {
                if ((isSelected || hasCustomBottomColor) && !isEditLayoutMode) {
                    val lineW = size.width * if (isSelected) 0.44f else 0.26f
                    val startX = (size.width - lineW) / 2f
                    val y = size.height - 2.dp.toPx()
                    drawLine(
                        color = if (isSelected) activeTint else activeTint.copy(alpha = 0.58f),
                        start = Offset(startX, y),
                        end = Offset(startX + lineW, y),
                        strokeWidth = (if (isSelected) 2.4f else 1.5f).dp.toPx()
                    )
                }
            }
            .testTag("bottom_dock_${tab.key}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = if (isShortScreen) 4.dp else 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isShortScreen) 2.dp else 3.dp)
        ) {
            when {
                tab.appIconBitmap != null -> {
                    Image(
                        bitmap = tab.appIconBitmap,
                        contentDescription = tab.titleAr,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(((if (isShortScreen) 28f else 34f) * scale).dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
                drawableRes != null -> {
                    Box(
                        modifier = Modifier
                            .size(((if (isShortScreen) 34f else 40f) * scale).dp)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (hasCustomBottomColor || isSelected) {
                                    Modifier.background(activeTint.copy(alpha = if (isSelected) 0.24f else 0.14f))
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = drawableRes),
                            contentDescription = tab.titleAr,
                            modifier = Modifier.size(((if (isShortScreen) 30f else 36f) * scale).dp)
                        )
                    }
                }
                else -> {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.titleAr,
                        tint = if (isSelected || isSwapSource || hasCustomBottomColor) activeTint else Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.size(((if (isShortScreen) 26f else 31f) * scale).dp)
                    )
                }
            }
            Text(
                text = if (isEditLayoutMode) (if (isSwapSource) "اختر بديل" else "اسحب/بدّل") else tab.titleAr,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = ((if (isShortScreen) 11f else 12.2f) * textScale).sp
                ),
                color = when {
                    isSwapSource -> swapHighlightColor
                    isEditLayoutMode -> accent.primary
                    isSelected || hasCustomBottomColor -> activeTint
                    else -> textColors.heading
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isEditLayoutMode) {
            if (canMoveEarlier) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(2.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMoveEarlier),
                    color = accent.primary,
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "تقديم التبويب",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            if (canMoveLater) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(2.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMoveLater),
                    color = accent.primary,
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "تأخير التبويب",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onHideTab),
                color = StatusCritical,
                shape = CircleShape
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إخفاء التبويب",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DockAddShortcutEmptySlot(
    globalIndex: Int,
    isFirstEmptyOnPage: Boolean,
    isShortScreen: Boolean,
    bottomScale: Float,
    glassBaseColor: Color,
    tabAlpha: Float,
    tabShape: Shape,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = bottomScale.coerceIn(0.75f, 1.45f)
    val textScale = scale.coerceIn(0.84f, 1.25f)
    Surface(
        modifier = modifier
            .heightIn(min = ((if (isShortScreen) 58f else 68f) * scale).dp.coerceAtLeast(48.dp))
            .clip(tabShape)
            .clickable(onClick = onClick)
            .testTag("dock_add_shortcut_slot_$globalIndex"),
        color = glassBaseColor.copy(alpha = (tabAlpha * 0.55f).coerceAtLeast(0.10f)),
        shape = tabShape,
        border = BorderStroke(
            width = if (isFirstEmptyOnPage) 1.3.dp else 1.dp,
            color = if (isFirstEmptyOnPage) accentColor.copy(alpha = 0.65f) else accentColor.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = if (isShortScreen) 5.dp else 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(((if (isShortScreen) 26f else 30f) * scale).dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (isFirstEmptyOnPage) 0.18f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "إضافة اختصار برنامج",
                    tint = if (isFirstEmptyOnPage) accentColor else accentColor.copy(alpha = 0.78f),
                    modifier = Modifier.size(((if (isShortScreen) 18f else 20f) * scale).dp)
                )
            }
            Text(
                text = if (isFirstEmptyOnPage) "إضافة برنامج" else "اختصار",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = ((if (isShortScreen) 10.5f else 11.5f) * textScale).sp
                ),
                color = if (isFirstEmptyOnPage) accentColor else LocalCockpitTextColors.current.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockTabItem(
    tab: BottomDockTab,
    isSelected: Boolean,
    isShortScreen: Boolean,
    bottomScale: Float,
    glassBaseColor: Color,
    tabAlpha: Float,
    isEditLayoutMode: Boolean,
    isSwapSource: Boolean,
    canMoveEarlier: Boolean,
    canMoveLater: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoveEarlier: () -> Unit,
    onMoveLater: () -> Unit,
    onHideTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabColor = tab.tabColor
    val swapHighlightColor = Color(0xFFFBBF24)
    val accent = LocalCockpitAccent.current
    val uiStyle = LocalCockpitUiStyle.current
    val tabShape = uiStyle.cardShape(compact = false)
    val scale = bottomScale.coerceIn(0.75f, 1.45f)
    val textScale = scale.coerceIn(0.84f, 1.25f)
    var dragAccumulatedPx by remember(tab.key, isEditLayoutMode) { mutableFloatStateOf(0f) }

    val borderBrush = remember(isSwapSource, isEditLayoutMode, isSelected, tabColor, accent.primary) {
        Brush.verticalGradient(
            colors = when {
                isSwapSource -> listOf(swapHighlightColor, swapHighlightColor.copy(alpha = 0.65f))
                isEditLayoutMode -> listOf(accent.primary.copy(alpha = 0.85f), tabColor.copy(alpha = 0.35f))
                isSelected -> listOf(tabColor.copy(alpha = 0.92f), tabColor.copy(alpha = 0.28f))
                else -> listOf(tabColor.copy(alpha = 0.48f), Color.White.copy(alpha = 0.12f))
            }
        )
    }
    val bgBrush = remember(isSwapSource, isSelected, tabColor, glassBaseColor, tabAlpha) {
        Brush.verticalGradient(
            colors = when {
                isSwapSource -> listOf(
                    swapHighlightColor.copy(alpha = 0.28f),
                    glassBaseColor.copy(alpha = (tabAlpha + 0.18f).coerceAtMost(0.88f))
                )
                isSelected -> listOf(
                    tabColor.copy(alpha = (tabAlpha * 0.55f + 0.12f).coerceAtMost(0.45f)),
                    glassBaseColor.copy(alpha = (tabAlpha + 0.14f).coerceAtMost(0.88f))
                )
                else -> listOf(
                    glassBaseColor.copy(alpha = tabAlpha),
                    glassBaseColor.copy(alpha = (tabAlpha * 0.78f).coerceAtLeast(0.04f))
                )
            }
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 60),
        label = "dock_tab_press"
    )

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ((if (isShortScreen) 58f else 68f) * scale).dp.coerceAtLeast(48.dp))
                .graphicsLayer {
                    translationX = if (isEditLayoutMode) (dragAccumulatedPx * 0.22f).coerceIn(-16f, 16f) else 0f
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(tabShape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .then(
                    if (isEditLayoutMode) {
                        Modifier.pointerInput(tab.key) {
                            detectHorizontalDragGestures(
                                onDragEnd = { dragAccumulatedPx = 0f },
                                onDragCancel = { dragAccumulatedPx = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccumulatedPx += dragAmount
                                    // RTL layout: index 0 is on visual right; drag left (negative) = move later (+1), drag right (positive) = move earlier (-1)
                                    val stepThreshold = 46f
                                    if (dragAccumulatedPx <= -stepThreshold) {
                                        onMoveLater()
                                        dragAccumulatedPx = 0f
                                    } else if (dragAccumulatedPx >= stepThreshold) {
                                        onMoveEarlier()
                                        dragAccumulatedPx = 0f
                                    }
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .testTag("bottom_dock_${tab.key}"),
            color = Color.Transparent,
            shape = tabShape,
            border = BorderStroke(if (isSwapSource) 2.dp else uiStyle.borderWidthDp.dp, borderBrush)
        ) {
            Box(
                modifier = Modifier
                    .background(bgBrush)
                    .themeSurfaceDecorator(
                        mode = uiStyle.surfaceDecoratorMode,
                        highlightColor = if (isSwapSource) swapHighlightColor else tabColor,
                        isActive = isSelected || isSwapSource
                    )
                    .padding(horizontal = 5.dp, vertical = if (isShortScreen) 5.dp else 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (tab.appIconBitmap != null) {
                        Image(
                            bitmap = tab.appIconBitmap,
                            contentDescription = tab.titleAr,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(((if (isShortScreen) 28f else 32f) * scale).dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        ThemeDecoratedIcon(
                            imageVector = tab.icon,
                            contentDescription = tab.titleAr,
                            tint = if (isSelected || isSwapSource) tabColor else tabColor.copy(alpha = 0.92f),
                            badgeMode = uiStyle.iconBadgeMode,
                            iconSize = ((if (isShortScreen) 22f else 25f) * scale).dp,
                            containerSize = ((if (isShortScreen) 30f else 34f) * scale).dp
                        )
                    }
                    Text(
                        text = tab.titleAr,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = ((if (isShortScreen) 12.5f else 13.5f) * textScale).sp
                        ),
                        color = if (isSelected) tabColor else LocalCockpitTextColors.current.heading,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isEditLayoutMode) {
                        Text(
                            text = if (isSwapSource) "اختر بديل" else "اسحب/بدّل",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (9.5f * scale.coerceIn(0.85f, 1.18f)).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isSwapSource) swapHighlightColor else accent.primary,
                            maxLines = 1
                        )
                    } else if (!isShortScreen) {
                        Text(
                            text = tab.badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (10.5f * scale.coerceIn(0.84f, 1.20f)).sp
                            ),
                            color = LocalCockpitTextColors.current.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (isEditLayoutMode) {
            if (canMoveEarlier) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(2.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMoveEarlier),
                    color = accent.primary,
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "تقديم التبويب",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            if (canMoveLater) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(2.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMoveLater),
                    color = accent.primary,
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "تأخير التبويب",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onHideTab),
                color = StatusCritical,
                shape = CircleShape
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إخفاء التبويب",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
