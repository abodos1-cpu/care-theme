package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.apps.DeviceAppCategory
import com.example.data.apps.DeviceAppsLoader
import com.example.data.apps.InstalledAppInfo
import com.example.data.apps.resolvePreferredNavigationDisplayName
import com.example.data.preferences.NAV_APP_BUILTIN_MAP
import com.example.data.preferences.parseDockAppPackage
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun NavigationAppPickerDialog(
    currentPreferredPackage: String,
    deviceApps: List<InstalledAppInfo>,
    onSelectNavigationApp: (String) -> Unit,
    onLaunchNow: (() -> Unit)? = null,
    onOpenDockReorderForNav: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accent = LocalCockpitAccent.current
    var navCandidates by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoadingNavApps by remember { mutableStateOf(true) }
    var showAllInstalledApps by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(deviceApps) {
        isLoadingNavApps = true
        navCandidates = DeviceAppsLoader.loadNavigationAppCandidates(context, deviceApps)
        isLoadingNavApps = false
    }

    val displayedApps = remember(navCandidates, deviceApps, showAllInstalledApps, searchQuery) {
        val base = if (showAllInstalledApps && deviceApps.isNotEmpty()) {
            val navPkgSet = navCandidates.map { it.packageName }.toSet()
            navCandidates + deviceApps.filterNot { it.packageName in navPkgSet }
        } else {
            navCandidates
        }
        val cleanQuery = searchQuery.trim()
        if (cleanQuery.isEmpty()) {
            base
        } else {
            base.filter {
                it.label.contains(cleanQuery, ignoreCase = true) ||
                    it.packageName.contains(cleanQuery, ignoreCase = true)
            }
        }
    }

    val activeDisplayName = remember(currentPreferredPackage, deviceApps, navCandidates) {
        resolvePreferredNavigationDisplayName(
            preferredPackage = currentPreferredPackage,
            installedApps = (navCandidates + deviceApps).distinctBy { it.packageName }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 620.dp)
                    .heightIn(max = 560.dp)
                    .testTag("navigation_app_picker_dialog"),
                color = CockpitCard,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "اختيار برنامج الخرائط الدائم",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "الحالي: $activeDisplayName • يُفتح تلقائياً عند لمس تبويبة الخرائط",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("nav_picker_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = TextPrimary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectNavigationApp("") }
                                .testTag("nav_picker_auto_default"),
                            color = if (currentPreferredPackage.isBlank()) accent.primarySoft else CockpitCardElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (currentPreferredPackage.isBlank()) accent.primary else CockpitOutline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(
                                        text = "تلقائي (قوقل ماب)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "الافتراضي الذكي",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectNavigationApp(NAV_APP_BUILTIN_MAP) }
                                .testTag("nav_picker_builtin_map"),
                            color = if (currentPreferredPackage == NAV_APP_BUILTIN_MAP) accent.primarySoft else CockpitCardElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (currentPreferredPackage == NAV_APP_BUILTIN_MAP) accent.primary else CockpitOutline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Explore, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(
                                        text = "خريطة الشاشة الداخلية",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "داخل اللانشر مباشرة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("ابحث: Google Maps, OsmAnd, Waze...", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.primary,
                                unfocusedBorderColor = CockpitOutline,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showAllInstalledApps = !showAllInstalledApps }
                                .testTag("nav_picker_show_all_toggle"),
                            color = if (showAllInstalledApps) accent.primary else CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (showAllInstalledApps) accent.primary else CockpitOutline)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (showAllInstalledApps) "كل التطبيقات ✓" else "كل التطبيقات",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (showAllInstalledApps) ObsidianBlack else TextPrimary
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(min = 140.dp, max = 260.dp)
                            .fillMaxWidth()
                    ) {
                        when {
                            isLoadingNavApps && displayedApps.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = accent.primary)
                                }
                            }
                            displayedApps.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (showAllInstalledApps) {
                                            "لا توجد تطبيقات مطابقة للبحث"
                                        } else {
                                            "لم يتم العثور على برامج خرائط خارجية — اضغط «كل التطبيقات» لاختيار أي برنامج يدوي"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            else -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(displayedApps, key = { it.packageName }) { app ->
                                        val isSelected = currentPreferredPackage == app.packageName
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onSelectNavigationApp(app.packageName) }
                                                .testTag("nav_picker_app_${app.packageName}"),
                                            color = if (isSelected) accent.primarySoft else CockpitCardElevated,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) accent.primary else CockpitOutline
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                if (app.icon != null) {
                                                    Image(
                                                        bitmap = app.icon,
                                                        contentDescription = app.label,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Map,
                                                        contentDescription = app.label,
                                                        tint = accent.primary,
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }

                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = app.label,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = app.packageName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                if (isSelected) {
                                                    Surface(
                                                        color = StatusOptimal.copy(alpha = 0.16f),
                                                        shape = RoundedCornerShape(999.dp),
                                                        border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.55f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.CheckCircle,
                                                                contentDescription = "مفعل",
                                                                tint = StatusOptimal,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = "مفعل دائم",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = StatusOptimal
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Text(
                                                        text = "تعيين دائم",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = accent.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onOpenDockReorderForNav != null) {
                            TextButton(
                                onClick = onOpenDockReorderForNav,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("نقل مكان التبويب")
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (onLaunchNow != null) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onLaunchNow()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.primary,
                                    contentColor = ObsidianBlack
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("nav_picker_launch_now")
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("فتح الآن", fontWeight = FontWeight.Bold)
                            }
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("حفظ وإغلاق")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DockAppShortcutPickerDialog(
    installedApps: List<InstalledAppInfo>,
    alreadyPinnedPackages: Set<String>,
    titleAr: String = "إضافة اختصار للشريط السفلي",
    subtitleAr: String = "اختر أي برنامج مثل يوتيوب أو الخرائط لإضافته فوراً للشريط",
    onSelectAppPackage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DeviceAppCategory.ALL) }

    val filteredApps = remember(installedApps, searchQuery, selectedCategory) {
        val q = searchQuery.trim()
        installedApps.filter { app ->
            val catOk = selectedCategory == DeviceAppCategory.ALL || app.category == selectedCategory
            val qOk = q.isEmpty() ||
                app.label.contains(q, ignoreCase = true) ||
                app.packageName.contains(q, ignoreCase = true)
            catOk && qOk
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 640.dp)
                    .heightIn(max = 580.dp)
                    .testTag("dock_app_shortcut_picker_dialog"),
                color = CockpitCard,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = titleAr,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = subtitleAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = TextPrimary)
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث عن برنامج (YouTube، خرائط، كروم...)", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = CockpitOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dock_shortcut_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DeviceAppCategory.entries.forEach { category ->
                            val isSelected = selectedCategory == category
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { selectedCategory = category },
                                color = if (isSelected) accent.primary else CockpitCardElevated,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, if (isSelected) accent.primary else CockpitOutline)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = category.labelAr,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) ObsidianBlack else TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(min = 160.dp, max = 320.dp)
                            .fillMaxWidth()
                    ) {
                        if (filteredApps.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "لا توجد برامج مطابقة — جرّب تغيير التصنيف أو البحث",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredApps, key = { it.packageName }) { app ->
                                    val isPinned = app.packageName in alreadyPinnedPackages
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                onSelectAppPackage(app.packageName)
                                                onDismiss()
                                            }
                                            .testTag("dock_shortcut_candidate_${app.packageName}"),
                                        color = if (isPinned) accent.primarySoft else CockpitCardElevated,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, if (isPinned) accent.primary else CockpitOutline)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (app.icon != null) {
                                                Image(
                                                    bitmap = app.icon,
                                                    contentDescription = app.label,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Rounded.Apps,
                                                    contentDescription = app.label,
                                                    tint = accent.primary,
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = app.label,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = app.packageName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Surface(
                                                color = if (isPinned) StatusOptimal.copy(alpha = 0.16f) else accent.primary.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = if (isPinned) "مضاف" else "+ إضافة",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isPinned) StatusOptimal else accent.primary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class DockManageSlotSummary(
    val key: String,
    val titleAr: String,
    val icon: ImageVector,
    val appIconBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    val accentColor: Color
)

@Composable
fun DockItemManageDialog(
    selectedKey: String,
    dockItems: List<DockManageSlotSummary>,
    pageSize: Int,
    onSwapItems: (String, String) -> Unit,
    onMoveStep: (String, Int) -> Unit,
    onMoveToEnd: (String) -> Unit,
    onReplaceWithApp: () -> Unit,
    onOpenNavigationAppPicker: (() -> Unit)? = null,
    onRemoveOrHide: (String) -> Unit,
    onOpenFullLayoutEditor: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val selectedItem = dockItems.firstOrNull { it.key == selectedKey }
    val selectedIdx = dockItems.indexOfFirst { it.key == selectedKey }
    val isAppShortcut = parseDockAppPackage(selectedKey) != null
    val totalPages = maxOf(2, ((dockItems.size + pageSize - 1) / pageSize) + if (dockItems.size % pageSize == 0) 1 else 0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 680.dp)
                    .heightIn(max = 580.dp)
                    .testTag("dock_item_manage_dialog"),
                color = CockpitCard,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تبديل وترتيب: ${selectedItem?.titleAr ?: selectedKey}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "اضغط على أي مكان أو تبويب آخر في الصفحة 1 أو 2 للتبديل الفوري",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.primary
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = TextPrimary)
                        }
                    }

                    // Visual multi-page dock preview: tap any slot to swap cleanly across pages!
                    for (page in 0 until totalPages.coerceAtMost(3)) {
                        val pageStart = page * pageSize
                        val pageEnd = pageStart + pageSize
                        Surface(
                            color = CockpitCardElevated.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CockpitOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (page == 0) "الصفحة الرئيسية للشريط (1)" else "صفحة الاختصارات (${page + 1})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (slotIndex in pageStart until pageEnd) {
                                        val slotItem = dockItems.getOrNull(slotIndex)
                                        if (slotItem != null) {
                                            val isSelectedSlot = slotItem.key == selectedKey
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        if (!isSelectedSlot) {
                                                            onSwapItems(selectedKey, slotItem.key)
                                                        }
                                                    }
                                                    .testTag("dock_manage_slot_${slotItem.key}"),
                                                color = if (isSelectedSlot) accent.primarySoft else CockpitCard,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(
                                                    width = if (isSelectedSlot) 2.dp else 1.dp,
                                                    color = if (isSelectedSlot) accent.primary else CockpitOutline
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    if (slotItem.appIconBitmap != null) {
                                                        Image(
                                                            bitmap = slotItem.appIconBitmap,
                                                            contentDescription = slotItem.titleAr,
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .clip(RoundedCornerShape(6.dp))
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = slotItem.icon,
                                                            contentDescription = slotItem.titleAr,
                                                            tint = slotItem.accentColor,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = slotItem.titleAr,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = if (isSelectedSlot) FontWeight.ExtraBold else FontWeight.SemiBold
                                                        ),
                                                        color = if (isSelectedSlot) accent.primary else TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        } else {
                                            val isFirstTrailingEmpty = slotIndex == dockItems.size
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        if (selectedIdx != -1) {
                                                            onMoveToEnd(selectedKey)
                                                        }
                                                    }
                                                    .testTag("dock_manage_empty_slot_$slotIndex"),
                                                color = Color.Transparent,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isFirstTrailingEmpty) accent.primary.copy(alpha = 0.55f) else CockpitOutline.copy(alpha = 0.5f)
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Add,
                                                        contentDescription = "نقل هنا",
                                                        tint = if (isFirstTrailingEmpty) accent.primary else TextSecondary.copy(alpha = 0.6f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = if (isFirstTrailingEmpty) "نقل هنا" else "فارغ",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                        color = if (isFirstTrailingEmpty) accent.primary else TextSecondary.copy(alpha = 0.6f),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Step controls + replace/remove
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = selectedIdx > 0) { onMoveStep(selectedKey, -1) }
                                .testTag("dock_manage_move_earlier"),
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CockpitOutline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = if (selectedIdx > 0) accent.primary else TextSecondary.copy(alpha = 0.4f)
                                )
                                Text(
                                    text = "تقديم خطوة",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selectedIdx > 0) TextPrimary else TextSecondary.copy(alpha = 0.4f)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = selectedIdx in 0 until dockItems.lastIndex) { onMoveStep(selectedKey, 1) }
                                .testTag("dock_manage_move_later"),
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CockpitOutline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تأخير خطوة",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selectedIdx in 0 until dockItems.lastIndex) TextPrimary else TextSecondary.copy(alpha = 0.4f)
                                )
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = if (selectedIdx in 0 until dockItems.lastIndex) accent.primary else TextSecondary.copy(alpha = 0.4f)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onDismiss()
                                    onReplaceWithApp()
                                }
                                .testTag("dock_manage_replace_with_app"),
                            color = accent.primarySoft,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Apps, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "استبدال ببرنامج آخر",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onRemoveOrHide(selectedKey)
                                    onDismiss()
                                }
                                .testTag("dock_manage_remove_button"),
                            color = StatusCritical.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusCritical, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isAppShortcut) "حذف الاختصار" else "إخفاء التبويب",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StatusCritical
                                )
                            }
                        }

                        if (onOpenNavigationAppPicker != null) {
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onDismiss()
                                        onOpenNavigationAppPicker()
                                    },
                                color = CockpitCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CockpitOutline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Map, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                    Text("اختيار برنامج الخرائط", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        TextButton(
                            onClick = {
                                onDismiss()
                                onOpenFullLayoutEditor()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("المحرر الكامل")
                        }

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = ObsidianBlack),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("تم", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
