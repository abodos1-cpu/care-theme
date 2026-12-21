package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusOptimal

@Composable
internal fun SettingsNavigationHeader(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    activeMainTab: SettingsMainTab,
    activeSubTab: SettingsSubTab,
    cardGlassColor: Color,
    hasUpdateAvailable: Boolean = false,
    isInteractiveHelpModeEnabled: Boolean = false,
    onOpenHelpCenter: () -> Unit = {},
    onSelectMainTab: (SettingsMainTab) -> Unit,
    onSelectSubTab: (SettingsSubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val subTabs = activeMainTab.subTabs()

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.42f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_navigation_header")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Fast Search Bar + Dedicated Interactive Help (?) Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "ابحث في الإعدادات... (شاصي، OBD2، ثيم، خط، حرارة)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColors.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "بحث في الإعدادات",
                            tint = accent.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("settings_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "مسح البحث",
                                    tint = textColors.secondary
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent.primary,
                        unfocusedBorderColor = CockpitOutline,
                        focusedContainerColor = CockpitCardElevated.copy(alpha = 0.85f),
                        unfocusedContainerColor = CockpitCardElevated.copy(alpha = 0.65f),
                        focusedTextColor = textColors.primary,
                        unfocusedTextColor = textColors.primary,
                        cursorColor = accent.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_search_input")
                )

                Surface(
                    color = if (isInteractiveHelpModeEnabled) accent.primary else accent.primarySoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = if (isInteractiveHelpModeEnabled) 1.5.dp else 1.2.dp,
                        color = accent.primary
                    ),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenHelpCenter)
                        .testTag("settings_interactive_help_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "الاستعلام وشرح التبويبات",
                            tint = if (isInteractiveHelpModeEnabled) ObsidianBlack else accent.primary,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = if (isInteractiveHelpModeEnabled) "الاستعلام مفعل" else "الاستعلام",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isInteractiveHelpModeEnabled) ObsidianBlack else accent.primary,
                            maxLines = 1
                        )
                        if (isInteractiveHelpModeEnabled) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(StatusOptimal)
                            )
                        }
                    }
                }
            }

            // 2. Level 1 — Main Category Tabs
            if (searchQuery.isBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_main_tabs_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsMainTab.entries.forEach { tab ->
                        val selected = tab == activeMainTab
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectMainTab(tab) }
                                .testTag("settings_main_tab_${tab.id}"),
                            color = if (selected) accent.primary else CockpitCardElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent.primary else CockpitOutline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.titleAr,
                                    tint = if (selected) ObsidianBlack else accent.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tab.titleAr,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
                                    ),
                                    color = if (selected) ObsidianBlack else textColors.heading,
                                    maxLines = 1
                                )
                                if (tab == SettingsMainTab.LAUNCHER_UPDATES && hasUpdateAvailable) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) ObsidianBlack else StatusOptimal)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Level 2 — Sub-Tabs inside the Selected Main Tab (only when > 1 sub-tab)
                if (subTabs.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("settings_sub_tabs_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        subTabs.forEach { subTab ->
                            val selected = subTab == activeSubTab
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectSubTab(subTab) }
                                    .testTag("settings_sub_tab_${subTab.id}"),
                                color = if (selected) accent.primarySoft else CockpitCardElevated.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent.primary else CockpitOutline.copy(alpha = 0.75f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = subTab.icon,
                                        contentDescription = subTab.titleAr,
                                        tint = if (selected) accent.primary else textColors.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = subTab.titleAr,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                        ),
                                        color = if (selected) accent.primary else textColors.primary,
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
}

@Composable
internal fun SettingsSearchResultCard(
    entry: SettingsSearchEntry,
    cardGlassColor: Color,
    onJumpToEntry: (SettingsSearchEntry) -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onJumpToEntry(entry) }
            .testTag("settings_search_result_${entry.id}"),
        color = cardGlassColor,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = accent.primarySoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = entry.titleAr,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = textColors.heading
                )
                Text(
                    text = entry.subtitleAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColors.secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, CockpitOutline)
                ) {
                    Text(
                        text = if (entry.mainTab.titleAr == entry.subTab.titleAr) {
                            entry.mainTab.titleAr
                        } else {
                            "${entry.mainTab.titleAr}  ‹  ${entry.subTab.titleAr}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "انتقال",
                tint = accent.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
internal fun SettingsSearchEmptyStateCard(
    query: String,
    cardGlassColor: Color,
    onClearSearch: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, CockpitOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_search_empty_state")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SearchOff,
                contentDescription = null,
                tint = accent.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "لا توجد نتائج مطابقة لـ «$query»",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = textColors.heading
            )
            Text(
                text = "جرّب كلمات مثل: ثيم، خلفية، خط، شاصي، OBD2، حرارة، إطارات، بوصلة، لانشر",
                style = MaterialTheme.typography.bodySmall,
                color = textColors.secondary
            )
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onClearSearch)
                    .testTag("settings_search_empty_clear"),
                color = accent.primarySoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "العودة لجميع التبويبات",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = accent.primary
                    )
                }
            }
        }
    }
}
