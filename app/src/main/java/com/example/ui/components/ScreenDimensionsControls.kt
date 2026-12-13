package com.example.ui.components

import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.preferences.CockpitSettings
import com.example.data.preferences.ScreenDimensionMode
import com.example.data.preferences.TopIconsAlignment
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

data class ScreenMetricsInfo(
    val rawWidthDp: Int,
    val rawHeightDp: Int,
    val effectiveScale: Float,
    val isWideActive: Boolean
)

@Composable
fun ScreenDimensionsDialog(
    settings: CockpitSettings,
    metrics: ScreenMetricsInfo,
    onSelectMode: (ScreenDimensionMode) -> Unit,
    onToggleAutoScale: (Boolean) -> Unit,
    onManualScaleChange: (Float) -> Unit,
    onCarSplitChange: (Float) -> Unit,
    onMarginChange: (Int) -> Unit,
    onLeftDockSafePaddingChange: (Int) -> Unit = {},
    onToggleTopBarAutoMode: (Boolean) -> Unit = {},
    onSelectTopBarAlignment: (TopIconsAlignment) -> Unit = {},
    onTopBarScaleChange: (Float) -> Unit = {},
    onResetAuto: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CockpitCard,
            titleContentColor = textColors.heading,
            textContentColor = textColors.secondary,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = accent.primary)
                    Text("أبعاد الشاشة وأيقونات الشريط العلوي", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ScreenDimensionsControlsBody(
                        settings = settings,
                        metrics = metrics,
                        onSelectMode = onSelectMode,
                        onToggleAutoScale = onToggleAutoScale,
                        onManualScaleChange = onManualScaleChange,
                        onCarSplitChange = onCarSplitChange,
                        onMarginChange = onMarginChange,
                        onLeftDockSafePaddingChange = onLeftDockSafePaddingChange,
                        onToggleTopBarAutoMode = onToggleTopBarAutoMode,
                        onSelectTopBarAlignment = onSelectTopBarAlignment,
                        onTopBarScaleChange = onTopBarScaleChange,
                        onResetAuto = onResetAuto
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        Toast.makeText(context, "تم حفظ أبعاد الشاشة وموقع الأيقونات ✓", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "حفظ", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("حفظ وإغلاق", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        )
    }
}

@Composable
fun ScreenDimensionsControlsBody(
    settings: CockpitSettings,
    metrics: ScreenMetricsInfo,
    onSelectMode: (ScreenDimensionMode) -> Unit,
    onToggleAutoScale: (Boolean) -> Unit,
    onManualScaleChange: (Float) -> Unit,
    onCarSplitChange: (Float) -> Unit,
    onMarginChange: (Int) -> Unit,
    onLeftDockSafePaddingChange: (Int) -> Unit = {},
    onToggleTopBarAutoMode: (Boolean) -> Unit = {},
    onSelectTopBarAlignment: (TopIconsAlignment) -> Unit = {},
    onTopBarScaleChange: (Float) -> Unit = {},
    onResetAuto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Detected live screen resolution badge
        Surface(
            color = CockpitCardElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoMode, contentDescription = null, tint = accent.primary, modifier = Modifier.size(20.dp))
                    Column {
                        Text("مقاس الشاشة المكتشف تلقائياً", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                        Text(
                            text = "${metrics.rawWidthDp} × ${metrics.rawHeightDp} dp • تكبير ${(metrics.effectiveScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = ChakraPetchFontFamily),
                            color = textColors.primary
                        )
                    }
                }
                Text(
                    text = if (metrics.isWideActive) "وضع أفقي" else "وضع طولي",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent.primary
                )
            }
        }

        // Top Bar Icons Position, Size & Auto Mode Section
        Surface(
            color = CockpitCardElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.42f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                        Column {
                            Text("موقع وحجم أيقونات الشريط العلوي", style = MaterialTheme.typography.titleSmall, color = textColors.heading)
                            Text("الوضع التلقائي يضمن عدم اختفاء أي أيقونة في شاشات السيارات", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                        }
                    }
                    Switch(
                        checked = settings.topBarAutoMode,
                        onCheckedChange = onToggleTopBarAutoMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBlack,
                            checkedTrackColor = accent.primary
                        ),
                        modifier = Modifier.testTag("top_bar_auto_mode_switch")
                    )
                }

                Text("موقع الأيقونات:", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TopIconsAlignment.entries.forEach { alignOpt ->
                        val active = if (settings.topBarAutoMode) {
                            alignOpt == TopIconsAlignment.AUTO
                        } else {
                            alignOpt == settings.topBarIconsAlignment
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectTopBarAlignment(alignOpt) }
                                .testTag("top_align_${alignOpt.id}"),
                            color = if (active) accent.primary else CockpitCard,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = alignOpt.labelAr,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) ObsidianBlack else textColors.primary
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "حجم الأيقونات العلوية (الطقس / GPS / نت / الخريطة): ${(settings.topBarIconsScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = textColors.secondary
                )
                Slider(
                    value = settings.topBarIconsScale.coerceIn(0.75f, 1.45f),
                    onValueChange = onTopBarScaleChange,
                    valueRange = 0.75f..1.45f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent.primary,
                        activeTrackColor = accent.primary,
                        inactiveTrackColor = CockpitOutline
                    ),
                    modifier = Modifier.testTag("top_bar_icons_scale_slider")
                )
            }
        }

        // Layout Mode Chips
        Text("وضع تخطيط الشاشة:", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScreenDimensionMode.entries.forEach { mode ->
                val active = mode == settings.screenDimensionMode
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("screen_mode_${mode.id}"),
                    color = if (active) accent.primary else CockpitCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = mode.titleAr,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (active) ObsidianBlack else textColors.primary
                        )
                    }
                }
            }
        }

        // Auto vs Manual UI Zoom Scale
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("تحجيم تلقائي لجميع الشاشات", style = MaterialTheme.typography.titleMedium, color = textColors.heading)
                Text("يضبط حجم الأزرار والنصوص تلقائياً حسب أبعاد الشاشة", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
            }
            Switch(
                checked = settings.autoUiScale,
                onCheckedChange = onToggleAutoScale,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = accent.primary
                ),
                modifier = Modifier.testTag("auto_ui_scale_switch")
            )
        }

        val sliderScale = if (settings.autoUiScale) metrics.effectiveScale else settings.manualUiScale
        Text(
            text = "مقياس أبعاد الواجهة: ${(sliderScale * 100).roundToInt()}% ${if (settings.autoUiScale) "(تلقائي)" else "(يدوي)"}",
            style = MaterialTheme.typography.bodyMedium,
            color = textColors.secondary
        )
        Slider(
            value = sliderScale,
            onValueChange = onManualScaleChange,
            valueRange = 0.82f..1.20f,
            colors = SliderDefaults.colors(
                thumbColor = accent.primary,
                activeTrackColor = accent.primary,
                inactiveTrackColor = CockpitOutline
            ),
            modifier = Modifier.testTag("ui_scale_slider")
        )

        // Car Hero vs Telemetry Width Ratio
        Text(
            text = "توازن عرض السيارة مقابل العدادات: ${(settings.carSplitRatio * 100).roundToInt()}% / ${((1f - settings.carSplitRatio) * 100).roundToInt()}%",
            style = MaterialTheme.typography.bodyMedium,
            color = textColors.secondary
        )
        Slider(
            value = settings.carSplitRatio,
            onValueChange = onCarSplitChange,
            valueRange = 0.36f..0.64f,
            colors = SliderDefaults.colors(
                thumbColor = accent.primary,
                activeTrackColor = accent.primary,
                inactiveTrackColor = CockpitOutline
            ),
            modifier = Modifier.testTag("car_split_ratio_slider")
        )

        // Screen Edge Margin
        Text(
            text = "هوامش حواف الشاشة: ${settings.screenMarginDp} dp",
            style = MaterialTheme.typography.bodyMedium,
            color = textColors.secondary
        )
        Slider(
            value = settings.screenMarginDp.toFloat(),
            onValueChange = { onMarginChange(it.roundToInt()) },
            valueRange = 0f..28f,
            colors = SliderDefaults.colors(
                thumbColor = accent.primary,
                activeTrackColor = accent.primary,
                inactiveTrackColor = CockpitOutline
            ),
            modifier = Modifier.testTag("screen_margin_slider")
        )

        // Optional safe margin if OEM car head-unit ROM locks a permanent left dock
        Text(
            text = "تجنب شريط أندرويد الجانبي الثابت (يسار): ${settings.leftDockSafePaddingDp} dp",
            style = MaterialTheme.typography.bodyMedium,
            color = textColors.secondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ملء كامل (0)" to 0, "تجنب الشريط (72)" to 72).forEach { (label, dpVal) ->
                val active = settings.leftDockSafePaddingDp == dpVal
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onLeftDockSafePaddingChange(dpVal) },
                    color = if (active) accent.primary else CockpitCardElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (active) ObsidianBlack else textColors.primary
                        )
                    }
                }
            }
        }
        Slider(
            value = settings.leftDockSafePaddingDp.toFloat(),
            onValueChange = { onLeftDockSafePaddingChange(it.roundToInt()) },
            valueRange = 0f..110f,
            colors = SliderDefaults.colors(
                thumbColor = accent.primary,
                activeTrackColor = accent.primary,
                inactiveTrackColor = CockpitOutline
            ),
            modifier = Modifier.testTag("left_dock_safe_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onResetAuto,
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("reset_screen_dimensions_auto")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("استعادة التلقائي", color = accent.primary)
            }

            Button(
                onClick = {
                    Toast.makeText(context, "تم حفظ أبعاد الشاشة ✓", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = ObsidianBlack
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("save_screen_dimensions_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "حفظ", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("حفظ التعديل", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
