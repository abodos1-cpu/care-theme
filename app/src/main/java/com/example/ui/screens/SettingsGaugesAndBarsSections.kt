package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.CockpitSettings
import com.example.data.preferences.SpeedometerBarColorPreset
import com.example.data.preferences.SpeedometerSize
import com.example.data.preferences.SpeedometerStyle
import com.example.data.preferences.WeatherEffectPreviewMode
import com.example.data.preferences.WeatherIconStyle
import com.example.data.preferences.WeatherScreenEffectStyle
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun SpeedometerSettingsCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    onSpeedometerCustomScaleChange: (Float) -> Unit,
    onSelectSpeedometerSize: (SpeedometerSize) -> Unit,
    onSelectSpeedometerStyle: (SpeedometerStyle) -> Unit,
    onSelectSpeedometerBarColor: (SpeedometerBarColorPreset) -> Unit
) {
    val accent = LocalCockpitAccent.current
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
                icon = Icons.Rounded.Speed,
                title = "حجم ونمط ولون عداد السرعة",
                saveTag = "save_speedometer_settings_button",
                toastText = "تم حفظ إعدادات عداد السرعة ✓"
            )

            Text(
                text = "الحجم المرن لعداد السرعة: ${(settings.speedometerCustomScale * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            Slider(
                value = settings.speedometerCustomScale.coerceIn(0.40f, 5.00f),
                onValueChange = onSpeedometerCustomScaleChange,
                valueRange = 0.40f..5.00f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("settings_speed_custom_scale_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeedometerSize.entries.forEach { sizeOpt ->
                    val selected = sizeOpt == settings.speedometerSize
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectSpeedometerSize(sizeOpt) }
                            .testTag("speed_size_${sizeOpt.id}"),
                        color = if (selected) accent.primary else CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = sizeOpt.labelAr,
                                color = if (selected) ObsidianBlack else textColors.primary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Text(
                text = "نمط العداد (${SpeedometerStyle.entries.size} أشكال احترافية):",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            SpeedometerStyle.entries.forEach { style ->
                val active = style == settings.speedometerStyle
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectSpeedometerStyle(style) }
                        .testTag("speed_style_${style.id}"),
                    color = if (active) accent.primarySoft else CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style.titleAr, style = MaterialTheme.typography.titleMedium, color = textColors.heading)
                            Text(style.subtitleAr, style = MaterialTheme.typography.bodyMedium, color = textColors.secondary)
                        }
                        if (active) {
                            Icon(Icons.Rounded.Check, contentDescription = "مختار", tint = accent.primary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("لون شريط عداد السرعة:", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeedometerBarColorPreset.entries.forEach { preset ->
                    val active = preset == settings.speedometerBarColorPreset
                    val swatchColor = preset.resolveColor(accent.primary)
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectSpeedometerBarColor(preset) }
                            .testTag("settings_speed_bar_color_${preset.id}"),
                        color = if (active) swatchColor.copy(alpha = 0.22f) else CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, if (active) swatchColor else CockpitOutline)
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
                                    .background(swatchColor)
                            )
                            Text(preset.labelAr, style = MaterialTheme.typography.labelLarge, color = textColors.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompassAndTripSettingsCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    onCompassScaleChange: (Float) -> Unit,
    onTripScaleChange: (Float) -> Unit,
    onResetAllTrips: () -> Unit,
    onToggleTripBackgroundTracking: (Boolean) -> Unit
) {
    val accent = LocalCockpitAccent.current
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
                icon = Icons.Rounded.Explore,
                title = "البوصلة وعداد الرحلات والتتبع بالخلفية",
                saveTag = "save_compass_trip_button",
                toastText = "تم حفظ إعدادات البوصلة والرحلات ✓"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Explore, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "حجم البوصلة المباشرة: ${(settings.compassCustomScale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = textColors.primary
                )
            }
            Slider(
                value = settings.compassCustomScale.coerceIn(0.78f, 1.45f),
                onValueChange = onCompassScaleChange,
                valueRange = 0.78f..1.45f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("settings_compass_scale_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Route, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "حجم عداد الرحلات: ${(settings.tripCustomScale * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = textColors.primary
                    )
                }
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onResetAllTrips),
                    color = accent.primarySoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = accent.primary, modifier = Modifier.size(16.dp))
                        Text("تصفير الرحلات", style = MaterialTheme.typography.labelSmall, color = accent.primary)
                    }
                }
            }
            Slider(
                value = settings.tripCustomScale.coerceIn(0.75f, 1.55f),
                onValueChange = onTripScaleChange,
                valueRange = 0.75f..1.55f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("settings_trip_scale_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("حساب عداد الرحلات في الخلفية", style = MaterialTheme.typography.titleSmall, color = textColors.heading)
                    Text("يستمر بحساب المسافة والوقت تلقائياً حتى عند تصغير التطبيق أو إغلاقه", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                }
                Switch(
                    checked = settings.tripBackgroundTrackingEnabled,
                    onCheckedChange = onToggleTripBackgroundTracking,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBlack,
                        checkedTrackColor = accent.primary
                    ),
                    modifier = Modifier.testTag("settings_trip_bg_tracking_switch")
                )
            }
        }
    }
}

@Composable
internal fun WeatherVisualsSettingsCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    onSelectWeatherIconStyle: (WeatherIconStyle) -> Unit,
    onSelectWeatherScreenEffectStyle: (WeatherScreenEffectStyle) -> Unit,
    onSelectWeatherEffectPreviewMode: (WeatherEffectPreviewMode) -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_visuals_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.WbSunny,
                title = "أشكال أيقونة الطقس ومؤثرات الشاشة",
                saveTag = "save_weather_visuals_button",
                toastText = "تم حفظ شكل ومؤثرات الطقس ✓"
            )

            Text(
                text = "شكل أيقونة الطقس والحرارة (${WeatherIconStyle.entries.size} أشكال):",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            WeatherIconStyle.entries.forEach { style ->
                val active = style == settings.weatherIconStyle
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectWeatherIconStyle(style) }
                        .testTag("weather_icon_style_${style.id}"),
                    color = if (active) accent.primarySoft else CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style.titleAr, style = MaterialTheme.typography.titleMedium, color = textColors.heading)
                            Text(style.subtitleAr, style = MaterialTheme.typography.bodyMedium, color = textColors.secondary)
                        }
                        if (active) {
                            Icon(Icons.Rounded.Check, contentDescription = "مختار", tint = accent.primary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "مؤثرات الطقس المرئية على كامل الشاشة (مطر، غيوم، غبار):",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            WeatherScreenEffectStyle.entries.forEach { effect ->
                val active = effect == settings.weatherScreenEffectStyle
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectWeatherScreenEffectStyle(effect) }
                        .testTag("weather_effect_style_${effect.id}"),
                    color = if (active) accent.primarySoft else CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(effect.titleAr, style = MaterialTheme.typography.titleMedium, color = textColors.heading)
                            Text(effect.subtitleAr, style = MaterialTheme.typography.bodyMedium, color = textColors.secondary)
                        }
                        if (active) {
                            Icon(Icons.Rounded.Check, contentDescription = "مختار", tint = accent.primary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "تجربة ومعاينة الأجواء على الشاشة:",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeatherEffectPreviewMode.entries.forEach { mode ->
                    val active = mode == settings.weatherEffectPreviewMode
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectWeatherEffectPreviewMode(mode) }
                            .testTag("weather_preview_mode_${mode.id}"),
                        color = if (active) accent.primarySoft else CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, if (active) accent.primary else CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (active) {
                                Icon(Icons.Rounded.Check, contentDescription = "مختار", tint = accent.primary, modifier = Modifier.size(16.dp))
                            }
                            Text(mode.labelAr, style = MaterialTheme.typography.labelLarge, color = textColors.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun UnifiedBarsIconAndTabSizeCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    onTopBarScaleChange: (Float) -> Unit,
    onMiddleBarScaleChange: (Float) -> Unit,
    onBottomBarScaleChange: (Float) -> Unit,
    onAllBarsScaleChange: (Float) -> Unit,
    onResetBarsScaleToDefault: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current

    val topScale = settings.topBarIconsScale.coerceIn(0.75f, 1.45f)
    val middleScale = settings.middleBarIconsScale.coerceIn(0.75f, 1.45f)
    val bottomScale = settings.bottomBarIconsScale.coerceIn(0.75f, 1.45f)
    val avgScale = ((topScale + middleScale + bottomScale) / 3f).coerceIn(0.75f, 1.45f)

    val sizePresets = listOf(
        "صغير (85%)" to 0.85f,
        "متوسط (105%)" to 1.05f,
        "كبير (120%)" to 1.20f,
        "ضخم (135%)" to 1.35f
    )

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bars_icon_size_editor_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.FormatSize,
                title = "حجم الأيقونات والتبويبات لجميع الثيمات الـ 15",
                saveTag = "save_bars_size_button",
                toastText = "تم حفظ أحجام الأيقونات والتبويبات ✓"
            )

            Text(
                text = "تحكّم في تكبير أو تصغير أيقونات وتبويبات الشريط العلوي والوسطي والسفلي معاً أو كل شريط على حدة:",
                style = MaterialTheme.typography.bodySmall,
                color = textColors.secondary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sizePresets.forEachIndexed { idx, (label, presetValue) ->
                    val chosen = abs(topScale - presetValue) < 0.04f &&
                        abs(middleScale - presetValue) < 0.04f &&
                        abs(bottomScale - presetValue) < 0.04f
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onAllBarsScaleChange(presetValue)
                                Toast.makeText(context, "تم تطبيق حجم: $label ✓", Toast.LENGTH_SHORT).show()
                            }
                            .testTag("bars_size_preset_$idx"),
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

            Text(
                text = "التحكم العام لجميع الأشرطة معاً: ${(avgScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent.primary
            )
            Slider(
                value = avgScale,
                onValueChange = onAllBarsScaleChange,
                valueRange = 0.75f..1.45f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("all_bars_scale_slider")
            )

            Text(
                text = "الشريط العلوي (الساعة / GPS / الخريطة / الاتصال): ${(topScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            Slider(
                value = topScale,
                onValueChange = onTopBarScaleChange,
                valueRange = 0.75f..1.45f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.topIconColor,
                    activeTrackColor = accent.topIconColor,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("top_bar_scale_direct_slider")
            )

            Text(
                text = "الشريط الوسطي (الرحلة / الحرارة / الإطارات / الثيمات): ${(middleScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            Slider(
                value = middleScale,
                onValueChange = onMiddleBarScaleChange,
                valueRange = 0.75f..1.45f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.middleIconColor,
                    activeTrackColor = accent.middleIconColor,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("middle_bar_scale_slider")
            )

            Text(
                text = "الشريط السفلي (التطبيقات / الخرائط / القرآن / الاتصال): ${(bottomScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            Slider(
                value = bottomScale,
                onValueChange = onBottomBarScaleChange,
                valueRange = 0.75f..1.45f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag("bottom_bar_scale_slider")
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onResetBarsScaleToDefault()
                        Toast.makeText(context, "تمت استعادة الحجم الافتراضي المكبّر ✓", Toast.LENGTH_SHORT).show()
                    }
                    .testTag("reset_bars_size_button"),
                color = CockpitCardElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "استعادة الأحجام الافتراضية",
                        tint = accent.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "استعادة الحجم الافتراضي المكبّر",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = textColors.heading
                    )
                }
            }
        }
    }
}
