package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.CockpitSettings
import com.example.data.preferences.TirePressureUnit
import com.example.ui.components.Interactive3DHavalCarView
import com.example.ui.components.LauncherUtils
import com.example.ui.components.OBD_ACCURACY_DISCLAIMER_AR
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
internal fun SectionHeaderWithSave(
    icon: ImageVector,
    title: String,
    saveTag: String,
    toastText: String
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = accent.primary)
            Text(title, style = MaterialTheme.typography.titleMedium, color = textColors.heading)
        }
        Surface(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                }
                .testTag(saveTag),
            color = accent.primary,
            shape = RoundedCornerShape(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "حفظ", tint = ObsidianBlack, modifier = Modifier.size(16.dp))
                Text(
                    text = "حفظ",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ObsidianBlack
                )
            }
        }
    }
}

@Composable
internal fun VehicleIdentityHeroCard(
    settings: CockpitSettings,
    onEditNameClick: () -> Unit,
    onOpenVehicleSelector: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.primary.copy(alpha = 0.22f),
                            ObsidianBlack
                        ),
                        radius = 520f
                    )
                )
        ) {
            Interactive3DHavalCarView(
                yawDeg = settings.carYawDeg,
                pitchDeg = settings.carPitchDeg,
                accentColor = accent.middleIconColor,
                contentDescription = settings.vehicleName,
                vehicleModelId = settings.selectedVehicleModelId,
                vehicleColorId = settings.selectedVehicleColorId,
                enableDragRotation = false,
                showTurntableRing = true,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianBlack.copy(alpha = 0.88f),
                                ObsidianBlack.copy(alpha = 0.20f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onEditNameClick)
                            .testTag("settings_edit_vehicle_name"),
                        color = CockpitCardElevated.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = settings.vehicleName.ifBlank { "هافال H9 بلاك إيديشن" },
                                style = MaterialTheme.typography.titleLarge,
                                color = accent.primary
                            )
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "تعديل اسم السيارة",
                                tint = accent.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenVehicleSelector)
                            .testTag("settings_open_vehicle_selector"),
                        color = accent.primary.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.75f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = "تغيير السيارة واللون",
                                tint = accent.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "تغيير السيارة",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = textColors.primary
                            )
                        }
                    }
                }
                Text(
                    text = "اضغط ثانيتين على الشعار العلوي لتغيير الشركة والموديل واللون، أو عدّل بيانات سيارتك من هنا مباشرة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColors.primary
                )
            }
        }
    }
}

@Composable
internal fun SmartAdvisorAndVinSettingsCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    isObdConnected: Boolean,
    onOpenSmartAdvisor: () -> Unit,
    onOpenVinDialog: () -> Unit,
    onSmartAdvisorScaleChange: (Float) -> Unit = {},
    onToggleSmartAdvisorVisible: (Boolean) -> Unit = {},
    onResetSmartAdvisorPosition: () -> Unit = {}
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val hasVin = settings.vehicleVin.isNotBlank()
    val summaryVehicle = listOf(
        settings.vehicleVinMake,
        settings.vehicleVinModel,
        settings.vehicleVinYear
    ).filter { it.isNotBlank() }.joinToString(" ").ifBlank { settings.vehicleName }

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_smart_advisor_vin_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, tint = accent.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "المستشار الذكي ورقم الشاصي (VIN)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = textColors.heading
                    )
                    Text(
                        text = "حرارة المكينة والقير الطبيعية، ضغط الكفرات الموصى به من الوكيل، ونصائح مخصصة لسيارتك",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColors.secondary
                    )
                }
            }

            Surface(
                color = CockpitCardElevated.copy(alpha = 0.85f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (hasVin) StatusOptimal.copy(alpha = 0.45f) else CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hasVin) "رقم الشاصي المسجّل" else "رقم الشاصي (اختياري)",
                            style = MaterialTheme.typography.labelMedium,
                            color = textColors.secondary
                        )
                        if (settings.vehicleVinVerifiedByObd) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "موثق عبر OBD2",
                                    tint = StatusOptimal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "موثّق عبر OBD2",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatusOptimal
                                )
                            }
                        }
                    }
                    Text(
                        text = if (hasVin) settings.vehicleVin else "لم يتم إدخال رقم الشاصي بعد",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (hasVin) accent.primary else textColors.heading
                    )
                    if (summaryVehicle.isNotBlank()) {
                        Text(
                            text = buildString {
                                append("المركبة: ")
                                append(summaryVehicle)
                                if (settings.vehicleVinEngine.isNotBlank()) {
                                    append(" • ")
                                    append(settings.vehicleVinEngine)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = textColors.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenSmartAdvisor)
                        .testTag("settings_open_smart_advisor_button"),
                    color = accent.primary,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "فتح المستشار الذكي",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianBlack
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenVinDialog)
                        .testTag("settings_edit_vin_button"),
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasVin) "تعديل رقم الشاصي" else "إدخال رقم الشاصي",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = textColors.primary
                        )
                    }
                }
            }

            Text(
                text = if (isObdConnected) {
                    "قطعة OBD2 متصلة حالياً — بيانات المستشار الذكي مدعومة بالقراءات الحية للسيارة."
                } else {
                    OBD_ACCURACY_DISCLAIMER_AR
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isObdConnected) StatusOptimal else textColors.secondary
            )

            // Home screen Smart Advisor icon size, visibility & drag controls
            Surface(
                color = CockpitCardElevated.copy(alpha = 0.85f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "أيقونة المستشار الذكي على الشاشة الرئيسية",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = textColors.heading
                            )
                            Text(
                                text = "يمكنك سحبها مباشرة بإصبعك لأي مكان على الشاشة وتغيير حجمها باللمس بإصبعين",
                                style = MaterialTheme.typography.labelSmall,
                                color = textColors.secondary
                            )
                        }
                        Switch(
                            checked = settings.showHomeSmartAdvisor,
                            onCheckedChange = onToggleSmartAdvisorVisible,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = accent.primary
                            ),
                            modifier = Modifier.testTag("settings_toggle_smart_advisor_icon")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "حجم الأيقونة",
                            style = MaterialTheme.typography.labelMedium,
                            color = textColors.primary
                        )
                        Text(
                            text = "${(settings.homeSmartAdvisorScale * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.primary
                        )
                    }

                    Slider(
                        value = settings.homeSmartAdvisorScale.coerceIn(0.45f, 2.0f),
                        onValueChange = { onSmartAdvisorScaleChange(it.coerceIn(0.45f, 2.0f)) },
                        valueRange = 0.45f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent.primary,
                            activeTrackColor = accent.primary,
                            inactiveTrackColor = CockpitOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_smart_advisor_scale_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onResetSmartAdvisorPosition,
                            modifier = Modifier.testTag("settings_reset_smart_advisor_position")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "إعادة مكان وحجم أيقونة المستشار الذكي",
                                tint = accent.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "إعادة المكان الافتراضي (تحت الثيمات)",
                                color = accent.primary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeLauncherSettingsCard(
    cardGlassColor: Color,
    isDefaultLauncher: Boolean
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.52f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_launcher_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null, tint = accent.primary)
                Text("التشغيل كشاشة رئيسية بديلة للسيارة", style = MaterialTheme.typography.titleMedium, color = textColors.heading)
            }
            Text(
                text = if (isDefaultLauncher) {
                    "الحالة الحالية: هذا التطبيق معيّن الآن كالشاشة الرئيسية الافتراضية. يمكنك العودة للشاشة الأصلية في أي وقت."
                } else {
                    "يمكنك تعيين car-launcher كواجهة رئيسية عند الضغط على زر الهوم في شاشة السيارة، والعودة للشاشة الأصلية بضغطة زر."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDefaultLauncher) accent.primary else textColors.secondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { LauncherUtils.openHomeLauncherSettings(context) }
                        .testTag("set_default_launcher_button"),
                    color = accent.primary,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = "تعيين كشاشة رئيسية", tint = ObsidianBlack, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDefaultLauncher) "تغيير الشاشة الافتراضية" else "تعيين كشاشة رئيسية",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianBlack
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { LauncherUtils.returnToStockHomeLauncher(context) }
                        .testTag("return_stock_launcher_button"),
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = "العودة للشاشة الأصلية", tint = accent.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "العودة للشاشة الأصلية",
                            style = MaterialTheme.typography.labelLarge,
                            color = textColors.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SpeedEyeUnitsSettingsCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    onToggleGpsAutoSpeedLimit: (Boolean) -> Unit,
    onToggleSpeedAlertSound: (Boolean) -> Unit,
    onEyeComfortChange: (Float) -> Unit,
    onSpeedLimitChange: (Int) -> Unit,
    onPressureUnitChange: (TirePressureUnit) -> Unit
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
                icon = Icons.Rounded.Brightness4,
                title = "تنبيه السرعة GPS والمنبه وراحة العين",
                saveTag = "save_alerts_and_units_button",
                toastText = "تم حفظ إعدادات التنبيه والوحدات ✓"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("نطاق السرعة التلقائي من GPS الشارع", style = MaterialTheme.typography.titleSmall, color = textColors.heading)
                    Text("يقرأ سرعة الطريق واسم الشارع تلقائياً عند دخوله", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                }
                Switch(
                    checked = settings.gpsAutoSpeedLimit,
                    onCheckedChange = onToggleGpsAutoSpeedLimit,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBlack,
                        checkedTrackColor = accent.primary
                    ),
                    modifier = Modifier.testTag("settings_gps_auto_speed_switch")
                )
            }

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
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                    Column {
                        Text("منبه صوتي (5 ثوانٍ) عند تجاوز السرعة فقط", style = MaterialTheme.typography.titleSmall, color = textColors.heading)
                        Text("إشعار دخول الشارع يظهر بصمت بدون نغمة تنبيه، والتنبيه الصوتي مخصص للسرعة فقط", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                    }
                }
                Switch(
                    checked = settings.speedAlertSoundEnabled,
                    onCheckedChange = onToggleSpeedAlertSound,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBlack,
                        checkedTrackColor = accent.primary
                    ),
                    modifier = Modifier.testTag("settings_alert_sound_switch")
                )
            }

            Text(
                text = "تعتيم ليلي دافئ (تقليل الضوء الأزرق): ${(settings.eyeComfortLevel * 200).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = textColors.secondary
            )
            Slider(
                value = settings.eyeComfortLevel,
                onValueChange = onEyeComfortChange,
                valueRange = 0f..0.5f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                )
            )

            Text(
                text = "الحد اليدوي / الافتراضي لتجاوز السرعة: ${settings.speedLimitKmh} كم/س",
                style = MaterialTheme.typography.bodyMedium,
                color = textColors.secondary
            )
            Slider(
                value = settings.speedLimitKmh.toFloat(),
                onValueChange = { onSpeedLimitChange(it.toInt()) },
                valueRange = 40f..180f,
                colors = SliderDefaults.colors(
                    thumbColor = accent.primary,
                    activeTrackColor = accent.primary,
                    inactiveTrackColor = CockpitOutline
                )
            )

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("وحدة قياس ضغط الإطارات", style = MaterialTheme.typography.titleMedium, color = textColors.heading)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TirePressureUnit.entries.forEach { unit ->
                        val selected = unit == settings.tirePressureUnit
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPressureUnitChange(unit) },
                            color = if (selected) accent.primary else CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = unit.label,
                                    color = if (selected) ObsidianBlack else textColors.primary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SafetyThresholdsSettingsCard(
    settings: CockpitSettings,
    cardGlassColor: Color,
    onEngineTempWarningChange: (Int) -> Unit,
    onGearboxTempWarningChange: (Int) -> Unit,
    onTirePressureAlertPsiChange: (Int) -> Unit,
    onToggleTireTest: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("safety_alerts_thresholds_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.Warning,
                title = "تنبيهات حرارة المكينة والقير وضغط الإطارات",
                saveTag = "save_safety_thresholds_button",
                toastText = "تم حفظ حدود التنبيه والأمان ✓"
            )

            Text(
                text = "تنبيهات الحرارة والسرعة لمدة 5 ثوانٍ، بينما تنبيه ضغط الإطارات يستمر بالصوت والشاشة حتى الإغلاق اليدوي.",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )

            AlertThresholdStepperControl(
                icon = Icons.Rounded.Thermostat,
                title = "تحذير حرارة المكينة",
                subtitle = "تنبيه 5 ثوانٍ عند وصول الحرارة إلى ${settings.engineTempWarningC}°C",
                valueText = "${settings.engineTempWarningC}°C",
                value = settings.engineTempWarningC.toFloat(),
                valueRange = 85f..125f,
                accentColor = if (settings.engineTempWarningC <= 105) accent.primary else StatusCritical,
                sliderTag = "settings_engine_temp_warn_slider",
                minusTag = "settings_engine_temp_warn_minus",
                plusTag = "settings_engine_temp_warn_plus",
                onDecrement = { onEngineTempWarningChange((settings.engineTempWarningC - 1).coerceIn(85, 125)) },
                onIncrement = { onEngineTempWarningChange((settings.engineTempWarningC + 1).coerceIn(85, 125)) },
                onValueChange = { onEngineTempWarningChange(it.roundToInt().coerceIn(85, 125)) }
            )

            AlertThresholdStepperControl(
                icon = Icons.Rounded.Thermostat,
                title = "تحذير حرارة القير",
                subtitle = "تنبيه 5 ثوانٍ عند وصول حرارة القير إلى ${settings.gearboxTempWarningC}°C",
                valueText = "${settings.gearboxTempWarningC}°C",
                value = settings.gearboxTempWarningC.toFloat(),
                valueRange = 85f..125f,
                accentColor = if (settings.gearboxTempWarningC <= 105) accent.primary else StatusCritical,
                sliderTag = "settings_gearbox_temp_warn_slider",
                minusTag = "settings_gearbox_temp_warn_minus",
                plusTag = "settings_gearbox_temp_warn_plus",
                onDecrement = { onGearboxTempWarningChange((settings.gearboxTempWarningC - 1).coerceIn(85, 125)) },
                onIncrement = { onGearboxTempWarningChange((settings.gearboxTempWarningC + 1).coerceIn(85, 125)) },
                onValueChange = { onGearboxTempWarningChange(it.roundToInt().coerceIn(85, 125)) }
            )

            AlertThresholdStepperControl(
                icon = Icons.Rounded.TireRepair,
                title = "تحذير انخفاض ضغط الإطارات",
                subtitle = "المسموح 30+ PSI • ينبه عند ${settings.tirePressureAlertPsi} PSI فأقل (يستمر حتى الإغلاق اليدوي)",
                valueText = "${settings.tirePressureAlertPsi} PSI",
                value = settings.tirePressureAlertPsi.toFloat(),
                valueRange = 20f..29f,
                accentColor = StatusCritical,
                sliderTag = "settings_tire_alert_psi_slider",
                minusTag = "settings_tire_alert_psi_minus",
                plusTag = "settings_tire_alert_psi_plus",
                onDecrement = { onTirePressureAlertPsiChange((settings.tirePressureAlertPsi - 1).coerceIn(20, 29)) },
                onIncrement = { onTirePressureAlertPsiChange((settings.tirePressureAlertPsi + 1).coerceIn(20, 29)) },
                onValueChange = { onTirePressureAlertPsiChange(it.roundToInt().coerceIn(20, 29)) }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onEngineTempWarningChange(105)
                            onGearboxTempWarningChange(105)
                            onTirePressureAlertPsiChange(25)
                            Toast.makeText(context, "تم ضبط القيم الموصى بها (105°C / 25 PSI) ✓", Toast.LENGTH_SHORT).show()
                        }
                        .testTag("settings_reset_safety_thresholds_button"),
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.55f))
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                        Text(
                            text = "الافتراضي (105°C / 25 PSI)",
                            style = MaterialTheme.typography.labelLarge,
                            color = StatusOptimal
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleTireTest)
                        .testTag("settings_test_tire_alert_button"),
                    color = StatusCritical.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.65f))
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                        Text(
                            text = "اختبار تنبيه الإطارات",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = StatusCritical
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertThresholdStepperControl(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    sliderTag: String,
    minusTag: String,
    plusTag: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onValueChange: (Float) -> Unit
) {
    val textColors = LocalCockpitTextColors.current
    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = textColors.heading)
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onDecrement)
                            .testTag(minusTag),
                        color = CockpitCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Remove, contentDescription = "إنقاص $title", tint = textColors.primary)
                        }
                    }
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = accentColor
                    )
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onIncrement)
                            .testTag(plusTag),
                        color = CockpitCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "زيادة $title", tint = textColors.primary)
                        }
                    }
                }
            }

            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = CockpitOutline
                ),
                modifier = Modifier.testTag(sliderTag)
            )
        }
    }
}

@Composable
internal fun EditVehicleNameDialog(
    draftVehicleName: String,
    onDraftChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CockpitCard,
        titleContentColor = textColors.heading,
        textContentColor = textColors.secondary,
        title = { Text("تعديل اسم السيارة", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draftVehicleName,
                    onValueChange = onDraftChange,
                    singleLine = true,
                    label = { Text("اسم السيارة") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent.primary,
                        unfocusedBorderColor = CockpitOutline,
                        focusedTextColor = textColors.primary,
                        unfocusedTextColor = textColors.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { onDraftChange("هافال H9 بلاك إيديشن") }) {
                    Text("استعادة الافتراضي", color = accent.primary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(draftVehicleName)
                    Toast.makeText(context, "تم حفظ اسم السيارة ✓", Toast.LENGTH_SHORT).show()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = ObsidianBlack
                )
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "حفظ", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("حفظ", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}

@Composable
internal fun RoadHazardsSettingsCard(
    settings: CockpitSettings,
    savedCount: Int,
    hasShockHardwareSensor: Boolean,
    cardGlassColor: Color,
    onToggleAlertsEnabled: (Boolean) -> Unit,
    onToggleVoiceEnabled: (Boolean) -> Unit,
    onToggleBackOffsetEnabled: (Boolean) -> Unit,
    onToggleShockDetectionEnabled: (Boolean) -> Unit,
    onToggleHomeButtonVisible: (Boolean) -> Unit,
    onHomeButtonScaleChange: (Float) -> Unit,
    onResetHomeButtonPosition: () -> Unit,
    onOpenHazardManager: () -> Unit,
    onExportSharePack: () -> Unit,
    onImportPack: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("road_hazards_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeaderWithSave(
                icon = Icons.Rounded.Warning,
                title = "نقاط التحذير الشخصية على الطريق ($savedCount)",
                saveTag = "save_road_hazards_settings_button",
                toastText = "تم حفظ إعدادات نقاط التحذير ✓"
            )

            Text(
                text = "تعمل 100% بدون إنترنت بـ 5 قواعد ذكية (اتجاه السير، التأكد من الاقتراب، مسافة تتكيف مع السرعة، ومنع التكرار عند الإشارات).",
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )

            RoadHazardSettingSwitchRow(
                title = "تفعيل التنبيهات التلقائية أثناء القيادة",
                subtitle = "شريط تحذير علوي مع عدّاد مسافة تنازلي مباشر قبل وصولك للنقطة",
                checked = settings.roadHazardAlertsEnabled,
                accentColor = accent.primary,
                testTag = "settings_road_hazard_alerts_switch",
                onCheckedChange = onToggleAlertsEnabled
            )

            RoadHazardSettingSwitchRow(
                title = "التنبيه الصوتي العربي مع خفض الإذاعة مؤقتاً",
                subtitle = "يخفض صوت الإذاعة بلطف أثناء التنبيه دون أن يقطع تلاوة القرآن أو الأذكار",
                checked = settings.roadHazardVoiceEnabled,
                accentColor = accent.primary,
                testTag = "settings_road_hazard_voice_switch",
                onCheckedChange = onToggleVoiceEnabled
            )

            RoadHazardSettingSwitchRow(
                title = "تعويض زمن رد الفعل تلقائياً (Smart Back-Offset)",
                subtitle = "يسجّل المطب أو الحفرة خلف موقعك بـ 25 إلى 40 متراً بدقة عند الضغط بعد المرور بها",
                checked = settings.roadHazardBackOffsetEnabled,
                accentColor = accent.primary,
                testTag = "settings_road_hazard_back_offset_switch",
                onCheckedChange = onToggleBackOffsetEnabled
            )

            RoadHazardSettingSwitchRow(
                title = "رصد المطبات والحفر تلقائياً بحساس الاهتزاز",
                subtitle = if (hasShockHardwareSensor) {
                    "عند صدمة قوية فوق 15 كم/س يقترح حفظها لمدة 6 ثوانٍ بضغطة واحدة"
                } else {
                    "هذا الجهاز لا يحتوي على حساس اهتزاز مدمج — يمكنك الحفظ دائماً بضغطة زر"
                },
                checked = settings.roadHazardShockDetectionEnabled && hasShockHardwareSensor,
                enabled = hasShockHardwareSensor,
                accentColor = accent.primary,
                testTag = "settings_road_hazard_shock_switch",
                onCheckedChange = onToggleShockDetectionEnabled
            )

            // Home shortcut button controls
            Surface(
                color = CockpitCardElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CockpitOutline),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "زر الحفظ السريع في الشاشة الرئيسية",
                                style = MaterialTheme.typography.titleSmall,
                                color = textColors.heading
                            )
                            Text(
                                text = "اسحبه مباشرة لتغيير مكانه على الشاشة أو تحكم في حجمه من هنا",
                                style = MaterialTheme.typography.labelSmall,
                                color = textColors.secondary
                            )
                        }
                        Switch(
                            checked = settings.showHomeRoadHazardButton,
                            onCheckedChange = onToggleHomeButtonVisible,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = accent.primary
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "حجم زر نقطة التحذير: ${(settings.homeRoadHazardScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = textColors.primary
                        )
                        TextButton(onClick = onResetHomeButtonPosition) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = accent.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("استعادة الموقع والحجم", color = accent.primary)
                        }
                    }

                    Slider(
                        value = settings.homeRoadHazardScale.coerceIn(0.60f, 1.80f),
                        onValueChange = onHomeButtonScaleChange,
                        valueRange = 0.60f..1.80f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent.primary,
                            activeTrackColor = accent.primary,
                            inactiveTrackColor = CockpitOutline
                        ),
                        modifier = Modifier.testTag("settings_road_hazard_scale_slider")
                    )
                }
            }

            // Manage / Export / Import actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = accent.primary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenHazardManager)
                        .testTag("settings_open_road_hazard_manager_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "إدارة النقاط ($savedCount)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianBlack
                        )
                    }
                }

                Surface(
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onExportSharePack)
                        .testTag("settings_export_road_hazards_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = accent.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مشاركة", style = MaterialTheme.typography.labelLarge, color = textColors.primary)
                    }
                }

                Surface(
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onImportPack)
                        .testTag("settings_import_road_hazards_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = StatusOptimal, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("استيراد", style = MaterialTheme.typography.labelLarge, color = textColors.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadHazardSettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    testTag: String,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val textColors = LocalCockpitTextColors.current
    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (checked) accentColor.copy(alpha = 0.45f) else CockpitOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) textColors.heading else textColors.secondary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColors.secondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = accentColor
                )
            )
        }
    }
}
