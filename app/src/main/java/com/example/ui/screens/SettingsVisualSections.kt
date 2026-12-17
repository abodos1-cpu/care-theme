package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.CockpitFontFamilyPreset
import com.example.data.preferences.CockpitSettings
import com.example.data.preferences.CockpitTextColorPreset
import com.example.data.preferences.HudBackgroundStyle
import com.example.data.preferences.resolveHudGlassColor
import com.example.ui.CockpitDestination
import com.example.ui.components.ScenicBackgroundCanvas
import com.example.ui.theme.CockpitAccentTheme
import com.example.ui.theme.CockpitBackgroundScene
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.DockBarMode
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ReadyThemePreset
import com.example.ui.theme.ReadyThemePresets
import com.example.ui.theme.TabColorSwatches
import com.example.ui.theme.ThemeDecoratedIcon
import com.example.ui.theme.fontFamilyForPreset
import com.example.ui.theme.themeSurfaceDecorator
import kotlin.math.roundToInt

@Composable
internal fun ThemesPresetsHeaderCard(cardGlassColor: Color) {
    val textColors = LocalCockpitTextColors.current
    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, CockpitOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("themes_presets_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.AutoAwesome,
                title = "ثيمات كاملة بأشكال وتبويبات وأيقونات مختلفة (${ReadyThemePresets.presets.size} ثيماً)",
                saveTag = "save_themes_button",
                toastText = "تم حفظ الثيم المختار ✓"
            )
            Text(
                text = "يغيّر شكل التبويبات وحزمة الأيقونات والعداد والألوان والخط بالكامل — دون تغيير صورة الخلفية:",
                style = MaterialTheme.typography.bodySmall,
                color = textColors.secondary
            )
        }
    }
}

@Composable
internal fun ThemePresetItemRow(
    preset: ReadyThemePreset,
    settings: CockpitSettings,
    onApplyReadyThemePreset: (ReadyThemePreset) -> Unit
) {
    val textColors = LocalCockpitTextColors.current
    val active = preset.uiStylePreset == settings.uiStylePreset &&
        preset.accent == settings.accentTheme &&
        preset.speedometerStyle == settings.speedometerStyle &&
        preset.hudBackgroundStyle == settings.hudBackgroundStyle
    val presetCardShape = preset.uiStylePreset.cardShape(compact = false)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(presetCardShape)
            .clickable { onApplyReadyThemePreset(preset) }
            .testTag("preset_${preset.id}"),
        color = if (active) preset.accent.primarySoft else CockpitCardElevated,
        shape = presetCardShape,
        border = BorderStroke(
            if (active) 1.8.dp else preset.uiStylePreset.borderWidthDp.dp,
            if (active) preset.accent.primary else preset.accent.primary.copy(alpha = 0.28f)
        )
    ) {
        Row(
            modifier = Modifier
                .themeSurfaceDecorator(
                    mode = preset.uiStylePreset.surfaceDecoratorMode,
                    highlightColor = preset.accent.primary,
                    isActive = active
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                ThemeUiStyleMiniPreview(preset = preset)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = preset.titleAr,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamilyForPreset(preset.fontFamilyPreset)
                        ),
                        color = textColors.heading
                    )
                    Text(
                        text = "${preset.subtitleAr} • ${preset.uiStylePreset.shapeMode.labelAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColors.secondary
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                preset.tabColors.take(3).forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(c)
                    )
                }
                if (active) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.Rounded.Check, contentDescription = "مفعل", tint = preset.accent.primary)
                }
            }
        }
    }
}

@Composable
internal fun BackgroundWallpapersHeaderCard(cardGlassColor: Color) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("background_scenes_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.Wallpaper,
                title = "صور الخلفية فقط (${CockpitBackgroundScene.entries.size} صورة متنوعة)",
                saveTag = "save_background_scene_button",
                toastText = "تم حفظ صورة الخلفية ✓"
            )
            Text(
                text = "تغيّر صورة الخلفية فقط دون تغيير شكل التبويبات أو الأيقونات أو الألوان أو العداد:",
                style = MaterialTheme.typography.bodySmall,
                color = textColors.secondary
            )
        }
    }
}

@Composable
internal fun BackgroundWallpapersRow(
    rowScenes: List<CockpitBackgroundScene>,
    activeScene: CockpitBackgroundScene,
    onSelectBackgroundScene: (CockpitBackgroundScene) -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rowScenes.forEach { scene ->
            val selected = scene == activeScene
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectBackgroundScene(scene) }
                    .testTag("scene_option_${scene.id}"),
                color = if (selected) accent.primarySoft else CockpitCardElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent.primary else CockpitOutline)
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        ScenicBackgroundCanvas(
                            scene = scene,
                            subtleScrimAlpha = 0.05f,
                            isThumbnail = true
                        )
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(accent.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "مختارة",
                                    tint = ObsidianBlack,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = scene.titleAr,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) accent.primary else textColors.heading,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        repeat(3 - rowScenes.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
internal fun TransparencyAndGlassCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    onAllTransparencyChange: (Float) -> Unit,
    onHudBackgroundAlphaChange: (Float) -> Unit,
    onTabBackgroundAlphaChange: (Float) -> Unit,
    onHudBackgroundStyleChange: (HudBackgroundStyle) -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val combinedAlpha = ((settings.hudBackgroundAlpha + settings.tabBackgroundAlpha) / 2f).coerceIn(0.05f, 0.85f)

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transparency_and_backgrounds_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.Layers,
                title = "شفافية الكل وخلفيات العداد والأيقونات",
                saveTag = "save_transparency_button",
                toastText = "تم حفظ الشفافية والخلفيات ✓"
            )

            Text(
                text = "تعديل الشفافية للكل معاً: ${(combinedAlpha * 100).toInt()}% (قيمة أقل = شفافية أعلى للخلفية)",
                style = MaterialTheme.typography.bodyMedium,
                color = textColors.secondary
            )
            Slider(
                value = combinedAlpha,
                onValueChange = onAllTransparencyChange,
                valueRange = 0.05f..0.85f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("settings_all_transparency_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "شفاف جداً" to 0.14f,
                    "زجاجي متوازن" to 0.28f,
                    "واضح متوسط" to 0.48f
                ).forEach { (label, presetAlpha) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAllTransparencyChange(presetAlpha) },
                        color = CockpitCardElevated.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f))
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = textColors.primary)
                        }
                    }
                }
            }

            Text(
                text = "شفافية العداد والأيقونات والشريط العلوي: ${(settings.hudBackgroundAlpha * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            Slider(
                value = settings.hudBackgroundAlpha.coerceIn(0.05f, 0.85f),
                onValueChange = onHudBackgroundAlphaChange,
                valueRange = 0.05f..0.85f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("settings_hud_transparency_slider")
            )

            Text(
                text = "شفافية التبويبات السفلية: ${(settings.tabBackgroundAlpha * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            Slider(
                value = settings.tabBackgroundAlpha.coerceIn(0.05f, 0.88f),
                onValueChange = onTabBackgroundAlphaChange,
                valueRange = 0.05f..0.88f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("settings_tab_transparency_slider")
            )

            Text("لون ونمط الخلفية الزجاجية:", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudBackgroundStyle.entries.forEach { bgStyle ->
                    val active = bgStyle == settings.hudBackgroundStyle
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onHudBackgroundStyleChange(bgStyle) }
                            .testTag("settings_hud_bg_${bgStyle.id}"),
                        color = if (active) accent.primarySoft else bgStyle.swatchColor.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, if (active) accent.primary else CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (bgStyle == HudBackgroundStyle.THEME_HARMONY) accent.primary else bgStyle.swatchColor)
                            )
                            Text(bgStyle.labelAr, style = MaterialTheme.typography.labelLarge, color = textColors.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GeneralAccentThemeCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    onSelectAccentTheme: (CockpitAccentTheme) -> Unit
) {
    val textColors = LocalCockpitTextColors.current
    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, CockpitOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.ColorLens,
                title = "لون الإضاءة العامة للتطبيق",
                saveTag = "save_accent_theme_button",
                toastText = "تم حفظ لون الإضاءة ✓"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CockpitAccentTheme.entries.forEach { theme ->
                    val active = theme == settings.accentTheme
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectAccentTheme(theme) }
                            .testTag("theme_option_${theme.id}"),
                        color = if (active) theme.primarySoft else CockpitCardElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (active) theme.primary else CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(theme.primary)
                            )
                            Text(theme.titleAr, style = MaterialTheme.typography.labelLarge, color = textColors.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun IndividualTabColorsCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    selectedTabRoute: String,
    editableTabs: List<Pair<CockpitDestination, String>>,
    onSelectTabRoute: (String) -> Unit,
    onSetTabColor: (String, Color) -> Unit,
    onSetAllTabsColor: (Color) -> Unit
) {
    val textColors = LocalCockpitTextColors.current
    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, CockpitOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.Tab,
                title = "تعديل ألوان جميع التبويبات",
                saveTag = "save_tab_colors_button",
                toastText = "تم حفظ ألوان التبويبات ✓"
            )

            Text("اختر تبويباً لتعديل لونه أو وحّد لون الجميع:", style = MaterialTheme.typography.bodyMedium, color = textColors.secondary)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                editableTabs.forEach { (dest, label) ->
                    val isEditing = dest.route == selectedTabRoute
                    val currentTabColor = settings.tabColors.colorForRoute(dest.route)
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTabRoute(dest.route) }
                            .testTag("edit_tab_${dest.route}"),
                        color = if (isEditing) currentTabColor.copy(alpha = 0.22f) else CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, if (isEditing) currentTabColor else CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(currentTabColor)
                            )
                            Text(label, style = MaterialTheme.typography.labelLarge, color = textColors.primary)
                        }
                    }
                }
            }

            Text("لون التبويب المحدد:", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TabColorSwatches.swatches.forEach { swatch ->
                    val active = settings.tabColors.colorForRoute(selectedTabRoute) == swatch.color
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetTabColor(selectedTabRoute, swatch.color) }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(swatch.color),
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = ObsidianBlack)
                            }
                        }
                        Text(swatch.nameAr, style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                    }
                }
            }

            Text("توحيد لون جميع التبويبات معاً:", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TabColorSwatches.swatches.forEach { swatch ->
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSetAllTabsColor(swatch.color) },
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, swatch.color.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(swatch.color)
                            )
                            Text(swatch.nameAr, style = MaterialTheme.typography.labelSmall, color = textColors.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TypographySettingsCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    onSelectFontFamily: (CockpitFontFamilyPreset) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onToggleBoldText: (Boolean) -> Unit,
    onSelectFontColor: (CockpitTextColorPreset) -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("typography_customization_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.TextFormat,
                title = "الخطوط ووضوح العناوين وتلوين الخط",
                saveTag = "save_typography_button",
                toastText = "تم حفظ إعدادات الخطوط والألوان ✓"
            )

            Text("نوع الخط:", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CockpitFontFamilyPreset.entries.forEach { preset ->
                    val active = preset == settings.fontFamilyPreset
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectFontFamily(preset) }
                            .testTag("font_family_${preset.id}"),
                        color = if (active) accent.primary else CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.labelAr,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = fontFamilyForPreset(preset),
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (active) ObsidianBlack else textColors.primary
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "حجم الخطوط والعناوين: ${(settings.fontScaleMultiplier * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = textColors.primary
                )
            }
            Slider(
                value = settings.fontScaleMultiplier.coerceIn(0.95f, 1.40f),
                onValueChange = onFontScaleChange,
                valueRange = 0.95f..1.40f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("settings_font_scale_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("تعريض الخط وتوضيح التفاصيل", style = MaterialTheme.typography.titleSmall, color = textColors.heading)
                    Text("يجعل عناوين التبويبات والأزرار أسمك وأوضح أثناء القيادة", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                }
                Switch(
                    checked = settings.boldTextEnabled,
                    onCheckedChange = onToggleBoldText,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBlack,
                        checkedTrackColor = accent.primary
                    ),
                    modifier = Modifier.testTag("settings_bold_text_switch")
                )
            }

            Text("لون الكتابات والعناوين:", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CockpitTextColorPreset.entries.forEach { preset ->
                    val active = preset == settings.fontColorPreset
                    val previewColor = if (preset == CockpitTextColorPreset.THEME_HARMONY) accent.primary else preset.swatchColor
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectFontColor(preset) }
                            .padding(4.dp)
                            .testTag("font_color_${preset.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(previewColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(Icons.Rounded.Check, contentDescription = "مختار", tint = ObsidianBlack)
                            }
                        }
                        Text(
                            text = preset.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) accent.primary else textColors.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun UnifiedThemeAndBarsColorCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    onSetCustomAccentColor: (Color?) -> Unit,
    onSetTopIconsColor: (Color?) -> Unit,
    onSetMiddleIconsColor: (Color?) -> Unit,
    onSetBottomBarUnifiedColor: (Color?) -> Unit,
    onSetUnifiedAllColors: (Color) -> Unit,
    onResetCustomColorsToDefault: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current

    var targetZone by remember { mutableIntStateOf(0) }
    val activeZoneColor = when (targetZone) {
        1 -> accent.primary
        2 -> accent.topIconColor
        3 -> accent.middleIconColor
        4 -> settings.bottomBarUnifiedColorArgb?.let { Color(it.toInt()) } ?: accent.primary
        else -> accent.primary
    }

    val hsvArray = remember { FloatArray(3) }
    android.graphics.Color.colorToHSV(activeZoneColor.toArgb(), hsvArray)
    var hueDeg by remember(targetZone, activeZoneColor) { mutableFloatStateOf(hsvArray[0]) }
    var brightnessVal by remember(targetZone, activeZoneColor) {
        mutableFloatStateOf(hsvArray[2].coerceIn(0.40f, 0.96f))
    }

    val applyToTarget: (Color) -> Unit = { chosen ->
        when (targetZone) {
            0 -> onSetUnifiedAllColors(chosen)
            1 -> onSetCustomAccentColor(chosen)
            2 -> onSetTopIconsColor(chosen)
            3 -> onSetMiddleIconsColor(chosen)
            4 -> onSetBottomBarUnifiedColor(chosen)
        }
    }

    val richSwatches = remember {
        listOf(
            "ذهبي" to Color(0xFFE5B84B),
            "عسلي" to Color(0xFFF59E0B),
            "رمال" to Color(0xFFD4A373),
            "أبيض لؤلؤي" to Color(0xFFF8FAFC),
            "أحمر رياضي" to Color(0xFFEF4444),
            "وردي كرزي" to Color(0xFFF43F5E),
            "سماوي" to Color(0xFF38BDF8),
            "أزرق ملكي" to Color(0xFF3B82F6),
            "تركواز" to Color(0xFF00E5FF),
            "أخضر زمردي" to Color(0xFF10B981),
            "أخضر نعناعي" to Color(0xFF34D399),
            "بنفسجي" to Color(0xFFA855F7),
            "لافندر" to Color(0xFFC084FC),
            "نحاسي" to Color(0xFFEA580C),
            "تيتانيوم" to Color(0xFF94A3B8),
            "نيون ليموني" to Color(0xFFA3E635)
        )
    }

    val hasAnyOverride = settings.customAccentColorArgb != null ||
        settings.topIconsColorArgb != null ||
        settings.middleIconsColorArgb != null ||
        settings.bottomBarUnifiedColorArgb != null

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unified_color_editor_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.Palette,
                title = "تعديل ألوان الثيمات والأيقونات (السفلية والعلوية والوسطية)",
                saveTag = "save_unified_colors_button",
                toastText = "تم حفظ ألوان الثيم والأيقونات ✓"
            )

            Text(
                text = "عدّل لون جميع الثيمات الـ 15 ولون أيقونات الشريط العلوي والوسطي والسفلي معاً بضغطة واحدة أو كل قسم على حدة:",
                style = MaterialTheme.typography.bodySmall,
                color = textColors.secondary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "الكل معاً (الثيم + الأيقونات)",
                    1 to "لون الثيم العام",
                    2 to "الأيقونات العلوية",
                    3 to "الأيقونات الوسطية والعداد",
                    4 to "الأيقونات السفلية"
                ).forEach { (idx, label) ->
                    val chosen = targetZone == idx
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { targetZone = idx }
                            .testTag("color_target_$idx"),
                        color = if (chosen) accent.primary else CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (chosen) accent.primary else CockpitOutline)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (chosen) ObsidianBlack else textColors.heading
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val bottomSwatch = settings.bottomBarUnifiedColorArgb?.let { Color(it.toInt()) } ?: accent.primary
                listOf(
                    "العلوية" to accent.topIconColor,
                    "الوسطية" to accent.middleIconColor,
                    "السفلية" to bottomSwatch
                ).forEach { (zoneName, zoneColor) ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = CockpitCardElevated.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, zoneColor.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(zoneColor)
                            )
                            Text(
                                text = zoneName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = textColors.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                richSwatches.forEachIndexed { idx, (nameAr, swatchColor) ->
                    val isSelected = activeZoneColor.toArgb() == swatchColor.toArgb()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                applyToTarget(swatchColor)
                                Toast.makeText(context, "تم تطبيق اللون ($nameAr) ✓", Toast.LENGTH_SHORT).show()
                            }
                            .padding(4.dp)
                            .testTag("unified_swatch_$idx")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(swatchColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "مختار",
                                    tint = if (swatchColor.luminance() > 0.5f) ObsidianBlack else Color.White
                                )
                            }
                        }
                        Text(
                            text = nameAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) accent.primary else textColors.secondary
                        )
                    }
                }
            }

            val customPreviewColor = Color.hsv(
                hue = hueDeg.coerceIn(0f, 360f),
                saturation = 0.86f,
                value = brightnessVal.coerceIn(0.40f, 0.96f)
            )

            Text("تدرج لوني حر (اختر أي درجة لون تناسبك):", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
            Slider(
                value = hueDeg,
                onValueChange = { hueDeg = it },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = customPreviewColor,
                    activeTrackColor = customPreviewColor,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("unified_hue_slider")
            )

            Text("درجة السطوع: ${(brightnessVal * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
            Slider(
                value = brightnessVal,
                onValueChange = { brightnessVal = it },
                valueRange = 0.40f..0.96f,
                colors = SliderDefaults.colors(
                    thumbColor = customPreviewColor,
                    activeTrackColor = customPreviewColor,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("unified_value_slider")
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
                        .clickable {
                            applyToTarget(customPreviewColor)
                            Toast.makeText(context, "تم تطبيق اللون المخصص ✓", Toast.LENGTH_SHORT).show()
                        }
                        .testTag("apply_custom_hsv_color_button"),
                    color = customPreviewColor,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ColorLens,
                            contentDescription = "تطبيق اللون المخصص",
                            tint = if (customPreviewColor.luminance() > 0.5f) ObsidianBlack else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (targetZone == 0) "تطبيق على الكل معاً" else "تطبيق على القسم المحدد",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (customPreviewColor.luminance() > 0.5f) ObsidianBlack else Color.White
                        )
                    }
                }

                if (hasAnyOverride) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onResetCustomColorsToDefault()
                                Toast.makeText(context, "تمت استعادة ألوان الثيم الافتراضية ✓", Toast.LENGTH_SHORT).show()
                            }
                            .testTag("reset_custom_colors_button"),
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "استعادة ألوان الثيم الافتراضية",
                                tint = accent.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "الافتراضي",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = textColors.heading
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeUiStyleMiniPreview(preset: ReadyThemePreset) {
    val style = preset.uiStylePreset
    val glassBg = resolveHudGlassColor(
        style = preset.hudBackgroundStyle,
        accent = preset.accent,
        alpha = (preset.hudBackgroundAlpha + 0.36f).coerceIn(0.45f, 0.90f)
    )
    val outerShape = if (style.dockBarMode == DockBarMode.CONNECTED_ANDROID_LINE) {
        RoundedCornerShape(22.dp)
    } else if (style.isConnectedAndroidBar) {
        RoundedCornerShape(14.dp)
    } else {
        style.cardShape(compact = true)
    }

    if (style.isConnectedAndroidBar) {
        val sampleRoutes = listOf(
            "navigation" to style.iconSet.navigation,
            "phone" to style.iconSet.phone,
            "apps" to style.iconSet.apps
        )
        Surface(
            modifier = Modifier.size(width = 104.dp, height = 56.dp),
            color = glassBg,
            shape = outerShape,
            border = BorderStroke(1.dp, preset.accent.primary.copy(alpha = 0.58f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    color = Color.Black.copy(alpha = 0.32f),
                    shape = RoundedCornerShape(if (style.dockBarMode == DockBarMode.CONNECTED_ANDROID_LINE) 17.dp else 11.dp),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        sampleRoutes.forEachIndexed { idx, (route, iconVector) ->
                            val tileRes = style.androidDockTileDrawableOrNull(route)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (tileRes != null) {
                                    Image(
                                        painter = painterResource(id = tileRes),
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (idx < sampleRoutes.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(Color.White.copy(alpha = 0.22f))
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val miniTabShape = style.cardShape(compact = true)
    val sampleIcons = listOf(
        style.iconSet.apps to preset.tabColors.getOrElse(0) { preset.accent.primary },
        style.iconSet.navigation to preset.tabColors.getOrElse(1) { preset.accent.secondary },
        style.iconSet.phone to preset.tabColors.getOrElse(2) { preset.accent.primary }
    )

    Surface(
        modifier = Modifier.size(width = 104.dp, height = 56.dp),
        color = glassBg,
        shape = outerShape,
        border = BorderStroke(style.borderWidthDp.dp, preset.accent.primary.copy(alpha = 0.68f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .themeSurfaceDecorator(
                    mode = style.surfaceDecoratorMode,
                    highlightColor = preset.accent.primary,
                    isActive = true
                )
                .padding(horizontal = 5.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                sampleIcons.forEach { (iconVector, color) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        color = color.copy(alpha = 0.14f),
                        shape = miniTabShape,
                        border = BorderStroke(0.8.dp, color.copy(alpha = 0.55f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .themeSurfaceDecorator(
                                    mode = style.surfaceDecoratorMode,
                                    highlightColor = color,
                                    isActive = true
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            ThemeDecoratedIcon(
                                imageVector = iconVector,
                                contentDescription = null,
                                tint = color,
                                badgeMode = style.iconBadgeMode,
                                iconSize = 17.dp,
                                containerSize = 25.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
