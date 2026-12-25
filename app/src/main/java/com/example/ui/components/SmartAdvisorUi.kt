package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.advisor.AdvisorHealthEngine
import com.example.data.advisor.AdvisorHealthEvaluation
import com.example.data.advisor.AdvisorHealthLevel
import com.example.data.advisor.SmartVehicleSpecsReport
import com.example.data.advisor.VehicleVinDecoder
import com.example.data.advisor.VinDecodedProfile
import com.example.data.preferences.CockpitSettings
import com.example.data.telemetry.ObdLiveSnapshot
import com.example.ui.AdvisorChatMessage
import com.example.ui.AdvisorReportUiState
import com.example.ui.SmartAdvisorUiState
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal

const val OBD_ACCURACY_DISCLAIMER_AR =
    "تنبيه: المعلومات المعروضة شبه دقيقة وتسترشد بمواصفات المصنّع وكتيب المالك — للتأكد أكثر اربط قطعة OBD2 لتأكيد المعلومات وتفاصيل سيارتك بشكل أدق."

@Composable
fun DailyVinReminderBanner(
    onEnterVinClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            color = CockpitCard.copy(alpha = 0.96f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, accent.primary.copy(alpha = 0.80f)),
            shadowElevation = 12.dp,
            modifier = modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .testTag("daily_vin_reminder_banner")
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                accent.primary.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = accent.primarySoft,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "تذكير إدخال رقم الشاصي",
                            tint = accent.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "تذكير المستشار الذكي (اختياري)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent.primary
                    )
                    Text(
                        text = "لتفعيل المستشار الذكي وتقديم أفضل النصائح لك عن سيارتك أدخل رقم الشاصي (VIN)",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColors.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onEnterVinClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("daily_vin_enter_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "إدخال الشاصي",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("daily_vin_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إغلاق التذكير اليومي",
                        tint = textColors.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VinEntryOptionalDialog(
    settings: CockpitSettings,
    obdSnapshot: ObdLiveSnapshot,
    isDecodingVin: Boolean,
    decodedProfile: VinDecodedProfile?,
    isFirstTimePrompt: Boolean,
    onVinTextChanged: (String, Boolean) -> Unit,
    onOpenObdPicker: () -> Unit,
    onSaveProfile: (vin: String, make: String, model: String, year: String, engine: String, verifiedByObd: Boolean) -> Unit,
    onSaveAndBuild360: ((vin: String, make: String, model: String, year: String, engine: String, verifiedByObd: Boolean) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    var vinInput by rememberSaveable {
        mutableStateOf(
            settings.vehicleVin.ifBlank { obdSnapshot.vehicleVin.orEmpty() }
        )
    }
    var makeInput by rememberSaveable { mutableStateOf(settings.vehicleVinMake) }
    var modelInput by rememberSaveable {
        mutableStateOf(settings.vehicleVinModel.ifBlank { settings.vehicleName })
    }
    var yearInput by rememberSaveable { mutableStateOf(settings.vehicleVinYear) }
    var engineInput by rememberSaveable { mutableStateOf(settings.vehicleVinEngine) }
    var vinErrorAr by remember { mutableStateOf("") }

    val obdVin = obdSnapshot.vehicleVin.orEmpty()
    val isObdMatch = obdVin.isNotBlank() && vinInput.equals(obdVin, ignoreCase = true)

    LaunchedEffect(decodedProfile) {
        if (decodedProfile != null && decodedProfile.vin == vinInput) {
            if (decodedProfile.make.isNotBlank()) makeInput = decodedProfile.make
            if (decodedProfile.model.isNotBlank()) modelInput = decodedProfile.model
            if (decodedProfile.modelYear.isNotBlank()) yearInput = decodedProfile.modelYear
            if (decodedProfile.engineSummary.isNotBlank()) engineInput = decodedProfile.engineSummary
        }
    }

    LaunchedEffect(vinInput) {
        if (VehicleVinDecoder.isValidVinFormat(vinInput)) {
            onVinTextChanged(vinInput, isObdMatch)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = CockpitCard,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, accent.primary.copy(alpha = 0.72f)),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 640.dp)
                    .heightIn(max = 680.dp)
                    .testTag("vin_entry_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header with mandatory X close icon button (>=48dp touch target)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = accent.primarySoft,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "المستشار الذكي",
                                        tint = accent.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "تفعيل المستشار الذكي (اختياري)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = textColors.heading
                                )
                                Text(
                                    text = if (isFirstTimePrompt) {
                                        "يمكنك إدخاله الآن أو إغلاق النافذة بالضغط على (×)"
                                    } else {
                                        "أدخل رقم الشاصي (17 خانة) أو عدّل بيانات سيارتك"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColors.secondary
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("vin_dialog_close_x_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق نافذة رقم الشاصي",
                                tint = textColors.heading,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // User-requested prompt message
                    Surface(
                        color = accent.primary.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "لتفعيل المستشار الذكي وتقديم أفضل النصائح لك عن سيارتك أدخل رقم الشاصي (VIN)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = textColors.heading,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    // VIN Input Field with icon + paste action
                    OutlinedTextField(
                        value = vinInput,
                        onValueChange = { raw ->
                            val clean = VehicleVinDecoder.normalizeVin(raw)
                            vinInput = clean
                            vinErrorAr = ""
                            if (VehicleVinDecoder.isValidVinFormat(clean)) {
                                onVinTextChanged(clean, obdVin.isNotBlank() && clean.equals(obdVin, ignoreCase = true))
                            }
                        },
                        singleLine = true,
                        label = { Text("رقم الشاصي (17 حرفاً ورقماً)") },
                        placeholder = {
                            Text(
                                "مثال: LGWFF6A59NH123456",
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = "أيقونة إدخال رقم الشاصي",
                                tint = accent.primary
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val pasted = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                    val clean = VehicleVinDecoder.normalizeVin(pasted)
                                    if (clean.isNotEmpty()) {
                                        vinInput = clean
                                        vinErrorAr = ""
                                    }
                                },
                                modifier = Modifier.testTag("vin_paste_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentPaste,
                                    contentDescription = "لصق رقم الشاصي",
                                    tint = accent.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        supportingText = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = when {
                                        vinErrorAr.isNotBlank() -> vinErrorAr
                                        VehicleVinDecoder.isValidVinFormat(vinInput) -> "صيغة رقم الشاصي صحيحة ✓"
                                        else -> "يُمنع استخدام الحروف (I, O, Q)"
                                    },
                                    color = when {
                                        vinErrorAr.isNotBlank() -> StatusCritical
                                        VehicleVinDecoder.isValidVinFormat(vinInput) -> StatusOptimal
                                        else -> textColors.secondary
                                    }
                                )
                                Text(
                                    text = "${vinInput.length} / 17",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = accent.primary
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = CockpitOutline,
                            focusedTextColor = textColors.heading,
                            unfocusedTextColor = textColors.heading,
                            cursorColor = accent.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vin_input_field")
                    )

                    // Auto OBD2 VIN shortcut
                    if (obdVin.isNotBlank()) {
                        Surface(
                            color = StatusOptimal.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vinInput = obdVin
                                    vinErrorAr = ""
                                    onVinTextChanged(obdVin, true)
                                }
                                .testTag("vin_use_obd_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = StatusOptimal,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "تمت قراءة الشاصي من قطعة OBD2: $obdVin (اضغط للاعتماد)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StatusOptimal
                                )
                            }
                        }
                    }

                    // Instant decoded preview + quick confirmation fields
                    if (isDecodingVin) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = accent.primary
                            )
                            Text(
                                text = "جاري فحص رقم الشاصي عبر قاعدة البيانات...",
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.secondary
                            )
                        }
                    } else if (decodedProfile != null && VehicleVinDecoder.isValidVinFormat(vinInput)) {
                        Surface(
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (decodedProfile.nhtsaMatchedModel) StatusOptimal.copy(alpha = 0.55f) else StatusCaution.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (decodedProfile.nhtsaMatchedModel) {
                                        "تم التعرف التلقائي على السيارة ✓"
                                    } else {
                                        "تم استخراج الشركة وسنة الصنع — يرجى تأكيد الموديل الدقيق"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (decodedProfile.nhtsaMatchedModel) StatusOptimal else StatusCaution
                                )
                                val meta = listOf(
                                    decodedProfile.make.takeIf { it.isNotBlank() }?.let { "الشركة: $it" },
                                    decodedProfile.modelYear.takeIf { it.isNotBlank() }?.let { "السنة: $it" },
                                    decodedProfile.countryAr.takeIf { it.isNotBlank() }?.let { "بلد الصنع: $it" }
                                ).filterNotNull().joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textColors.primary
                                    )
                                }
                            }
                        }
                    }

                    // Vehicle confirmation row (Make + Model + Year + Engine)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = makeInput,
                            onValueChange = { makeInput = it.take(64) },
                            singleLine = true,
                            label = { Text("الشركة المصنّعة") },
                            placeholder = { Text("مثال: هافال / تويوتا") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.primary,
                                unfocusedBorderColor = CockpitOutline,
                                focusedTextColor = textColors.heading,
                                unfocusedTextColor = textColors.heading
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = modelInput,
                            onValueChange = { modelInput = it.take(64) },
                            singleLine = true,
                            label = { Text("الموديل الدقيق") },
                            placeholder = { Text("مثال: H9 / برادو") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.primary,
                                unfocusedBorderColor = CockpitOutline,
                                focusedTextColor = textColors.heading,
                                unfocusedTextColor = textColors.heading
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = yearInput,
                            onValueChange = { yearInput = it.filter { ch -> ch.isDigit() }.take(4) },
                            singleLine = true,
                            label = { Text("سنة الصنع") },
                            placeholder = { Text("2024") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.primary,
                                unfocusedBorderColor = CockpitOutline,
                                focusedTextColor = textColors.heading,
                                unfocusedTextColor = textColors.heading
                            ),
                            modifier = Modifier.weight(0.42f)
                        )
                        OutlinedTextField(
                            value = engineInput,
                            onValueChange = { engineInput = it.take(64) },
                            singleLine = true,
                            label = { Text("المحرك (اختياري)") },
                            placeholder = { Text("مثال: 2.0T بنزين أو ديزل") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.primary,
                                unfocusedBorderColor = CockpitOutline,
                                focusedTextColor = textColors.heading,
                                unfocusedTextColor = textColors.heading
                            ),
                            modifier = Modifier.weight(0.58f)
                        )
                    }

                    // Mandatory OBD2 accuracy disclaimer
                    ObdAccuracyDisclaimerCard(
                        isObdConnected = obdSnapshot.isConnected,
                        verifiedByObd = isObdMatch,
                        onConnectObdClick = onOpenObdPicker
                    )

                    // Primary 360° Vehicle Generation shortcut right from VIN dialog
                    if (onSaveAndBuild360 != null) {
                        Button(
                            onClick = {
                                val normalized = VehicleVinDecoder.normalizeVin(vinInput)
                                if (!VehicleVinDecoder.isValidVinFormat(normalized)) {
                                    vinErrorAr = "يرجى إدخال 17 خانة صحيحة لرقم الشاصي (بدون I, O, Q)"
                                    return@Button
                                }
                                onSaveAndBuild360(
                                    normalized,
                                    makeInput.trim(),
                                    modelInput.trim(),
                                    yearInput.trim(),
                                    engineInput.trim(),
                                    isObdMatch
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusOptimal,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("vin_save_and_build_360_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "حفظ وتوليد مجسم 360° لسيارتي ومعاينته ✨",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }

                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, CockpitOutline),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("vin_skip_button")
                        ) {
                            Text("تخطي الآن", color = textColors.secondary)
                        }

                        Button(
                            onClick = {
                                val normalized = VehicleVinDecoder.normalizeVin(vinInput)
                                if (!VehicleVinDecoder.isValidVinFormat(normalized)) {
                                    vinErrorAr = "يرجى إدخال 17 خانة صحيحة لرقم الشاصي (بدون I, O, Q)"
                                    return@Button
                                }
                                onSaveProfile(
                                    normalized,
                                    makeInput.trim(),
                                    modelInput.trim(),
                                    yearInput.trim(),
                                    engineInput.trim(),
                                    isObdMatch
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.primary,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("vin_save_activate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "حفظ وتفعيل المستشار الذكي",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ObdAccuracyDisclaimerCard(
    isObdConnected: Boolean,
    verifiedByObd: Boolean,
    onConnectObdClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColors = LocalCockpitTextColors.current
    val tint = if (isObdConnected) StatusOptimal else StatusCaution

    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("obd_accuracy_disclaimer_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isObdConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.Info,
                    contentDescription = "تنبيه دقة المعلومات وربط OBD2",
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isObdConnected) {
                            if (verifiedByObd) {
                                "متصل بقطعة OBD2 — الشاصي والقراءات موثقة من كمبيوتر السيارة"
                            } else {
                                "متصل بقطعة OBD2 — يتم تحليل القراءات الحية لسيارتك"
                            }
                        } else {
                            "المعلومات شبه دقيقة"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = tint
                    )
                    Text(
                        text = OBD_ACCURACY_DISCLAIMER_AR,
                        style = MaterialTheme.typography.bodySmall,
                        color = textColors.primary
                    )
                }
            }

            if (!isObdConnected) {
                OutlinedButton(
                    onClick = onConnectObdClick,
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("advisor_connect_obd_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SettingsInputComponent,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "ربط قطعة OBD2 لتأكيد التفاصيل بدقة",
                        color = tint,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun SmartVehicleAdvisorDialog(
    settings: CockpitSettings,
    obdSnapshot: ObdLiveSnapshot,
    advisorState: SmartAdvisorUiState,
    overdueMaintenanceCount: Int = 0,
    onEditVinClick: () -> Unit,
    onOpenObdPicker: () -> Unit,
    onRefreshSpecsReport: () -> Unit,
    onAskQuestion: (String) -> Unit,
    onClearChat: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    var questionInput by rememberSaveable { mutableStateOf("") }
    val dialogScrollState = rememberScrollState()

    val healthEval = remember(obdSnapshot, settings.vehicleVin, overdueMaintenanceCount) {
        AdvisorHealthEngine.evaluate(
            obd = obdSnapshot,
            hasVehicleVin = settings.vehicleVin.isNotBlank(),
            overdueMaintenanceCount = overdueMaintenanceCount
        )
    }
    val quickPrompts = healthEval.suggestedPromptsAr

    LaunchedEffect(advisorState.chatMessages.size, advisorState.streamingReplyText.length) {
        if (advisorState.chatMessages.isNotEmpty() || advisorState.streamingReplyText.isNotBlank()) {
            dialogScrollState.animateScrollTo(dialogScrollState.maxValue)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                color = CockpitCard,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, accent.primary.copy(alpha = 0.70f)),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 860.dp)
                    .fillMaxHeight(0.90f)
                    .testTag("smart_advisor_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = accent.primarySoft,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "المستشار الذكي",
                                        tint = accent.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "المستشار الذكي لسيارتك",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = textColors.heading
                                )
                                val subtitle = buildString {
                                    val carTitle = listOf(
                                        settings.vehicleVinMake,
                                        settings.vehicleVinModel.ifBlank { settings.vehicleName },
                                        settings.vehicleVinYear
                                    ).filter { it.isNotBlank() }.joinToString(" • ")
                                    append(carTitle)
                                    if (settings.vehicleVin.isNotBlank()) {
                                        append("  |  VIN: ${settings.vehicleVin}")
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColors.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = onEditVinClick,
                                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("advisor_edit_vin_button")
                            ) {
                                Icon(
                                    imageVector = if (settings.vehicleVin.isBlank()) Icons.Rounded.QrCode2 else Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = accent.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (settings.vehicleVin.isBlank()) "إدخال الشاصي" else "تعديل الشاصي",
                                    color = accent.primary,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("advisor_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "إغلاق المستشار الذكي",
                                    tint = textColors.heading,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // Scrollable content area
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(dialogScrollState),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Proactive Live OBD2 / Maintenance Health Strip
                        if (obdSnapshot.isConnected || healthEval.alertsAr.isNotEmpty()) {
                            AdvisorLiveHealthStrip(
                                obdSnapshot = obdSnapshot,
                                evaluation = healthEval
                            )
                        }

                        // Always-visible accuracy & OBD2 disclaimer card
                        ObdAccuracyDisclaimerCard(
                            isObdConnected = obdSnapshot.isConnected,
                            verifiedByObd = settings.vehicleVinVerifiedByObd,
                            onConnectObdClick = onOpenObdPicker
                        )

                        // Prompt to add VIN if still empty
                        if (settings.vehicleVin.isBlank()) {
                            Surface(
                                color = accent.primary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        tint = accent.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "لم يتم إدخال رقم الشاصي بعد",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = textColors.heading
                                        )
                                        Text(
                                            text = "أدخل رقم الشاصي (VIN) ليتعرف المستشار الذكي على سيارتك بدقة ويحسب القيم الطبيعية لها.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textColors.primary
                                        )
                                    }
                                    Button(
                                        onClick = onEditVinClick,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent.primary,
                                            contentColor = ObsidianBlack
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("إدخال الآن", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Structured Vehicle Specs Report Section
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "القيم الطبيعية والموصى بها لسيارتك",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = accent.primary
                            )
                            TextButton(
                                onClick = onRefreshSpecsReport,
                                enabled = advisorState.reportState !is AdvisorReportUiState.Loading,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("advisor_refresh_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "تحديث التحليل",
                                    tint = accent.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (advisorState.reportState is AdvisorReportUiState.Success) {
                                        "تحديث التحليل"
                                    } else {
                                        "تحليل سيارتي الآن"
                                    },
                                    color = accent.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        when (val reportState = advisorState.reportState) {
                            AdvisorReportUiState.Idle -> {
                                Surface(
                                    color = CockpitCardElevated,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, CockpitOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "اضغط «تحليل سيارتي الآن» للحصول على درجة حرارة المكينة الطبيعية، حرارة القير، ضغط الكفرات الموصى به من الوكيل، ونصائح مخصصة لسيارتك.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textColors.primary
                                        )
                                        Button(
                                            onClick = onRefreshSpecsReport,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent.primary,
                                                contentColor = ObsidianBlack
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("advisor_start_analysis_button")
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("تحليل مواصفات سيارتي الآن", fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }

                            AdvisorReportUiState.Loading -> {
                                Surface(
                                    color = CockpitCardElevated,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(26.dp),
                                            strokeWidth = 3.dp,
                                            color = accent.primary
                                        )
                                        Column {
                                            Text(
                                                text = "جاري التحقق من مواصفات سيارتك من المصادر المرجعية...",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = textColors.heading
                                            )
                                            Text(
                                                text = "يتم حساب حرارة المكينة والقير وضغط الكفرات والزيوت الموصى بها",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = textColors.secondary
                                            )
                                        }
                                    }
                                }
                            }

                            is AdvisorReportUiState.Error -> {
                                Surface(
                                    color = StatusCritical.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = StatusCritical)
                                            Text(
                                                text = reportState.messageAr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = textColors.heading
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = onRefreshSpecsReport,
                                            border = BorderStroke(1.dp, StatusCritical),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("إعادة المحاولة", color = StatusCritical, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            is AdvisorReportUiState.Success -> {
                                AdvisorSpecsReportCards(
                                    report = reportState.report,
                                    onCopyReport = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val formatted = AdvisorHealthEngine.formatReportForClipboard(reportState.report)
                                        cm?.setPrimaryClip(ClipData.newPlainText("SmartAdvisorReport", formatted))
                                        Toast.makeText(context, "تم نسخ تقرير المستشار الذكي ✓", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }

                        HorizontalDivider(color = CockpitOutline.copy(alpha = 0.6f))

                        // Interactive Smart Advisor Q&A Section
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "اسأل المستشار الذكي مباشرة",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = accent.primary
                            )
                            if (advisorState.chatMessages.isNotEmpty() && !advisorState.isChatLoading) {
                                TextButton(
                                    onClick = onClearChat,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("advisor_clear_chat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "مسح المحادثة",
                                        tint = textColors.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "مسح المحادثة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColors.secondary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickPrompts.forEach { prompt ->
                                Surface(
                                    color = CockpitCardElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable(enabled = !advisorState.isChatLoading) {
                                            onAskQuestion(prompt)
                                        }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = textColors.heading
                                        )
                                    }
                                }
                            }
                        }

                        advisorState.chatMessages.forEach { msg ->
                            AdvisorChatBubble(msg = msg)
                        }

                        if (advisorState.isChatLoading) {
                            Surface(
                                color = CockpitCardElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (advisorState.streamingReplyText.isNotBlank()) {
                                        Text(
                                            text = advisorState.streamingReplyText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = textColors.heading
                                        )
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = accent.primary
                                            )
                                            Text(
                                                text = "المستشار الذكي يجهز الإجابة...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = textColors.secondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        advisorState.chatErrorAr?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusCritical
                            )
                        }
                    }

                    // Bottom Question Input Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = questionInput,
                            onValueChange = { questionInput = it.take(280) },
                            singleLine = true,
                            placeholder = { Text("اكتب سؤالك عن المكينة، القير، الكفرات أو الصيانة...") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.primary,
                                unfocusedBorderColor = CockpitOutline,
                                focusedTextColor = textColors.heading,
                                unfocusedTextColor = textColors.heading
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("advisor_question_input")
                        )

                        Button(
                            onClick = {
                                val q = questionInput.trim()
                                if (q.isNotEmpty()) {
                                    questionInput = ""
                                    onAskQuestion(q)
                                }
                            },
                            enabled = !advisorState.isChatLoading && questionInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.primary,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("advisor_send_question_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "إرسال السؤال",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvisorLiveHealthStrip(
    obdSnapshot: ObdLiveSnapshot,
    evaluation: AdvisorHealthEvaluation
) {
    val textColors = LocalCockpitTextColors.current
    val statusColor = when (evaluation.level) {
        AdvisorHealthLevel.CRITICAL -> StatusCritical
        AdvisorHealthLevel.CAUTION, AdvisorHealthLevel.NEEDS_VIN -> StatusCaution
        AdvisorHealthLevel.OPTIMAL -> StatusOptimal
    }

    Surface(
        color = statusColor.copy(alpha = 0.12f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.48f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("advisor_live_health_strip")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (evaluation.level == AdvisorHealthLevel.OPTIMAL) {
                        Icons.Rounded.Verified
                    } else {
                        Icons.Rounded.Warning
                    },
                    contentDescription = "تقييم الحالة الحية للسيارة",
                    tint = statusColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = evaluation.headlineAr,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = statusColor
                )
            }

            if (obdSnapshot.isConnected) {
                val tpms = obdSnapshot.tpmsReading
                val minPsi = tpms?.let {
                    listOf(it.flPsi, it.frPsi, it.rlPsi, it.rrPsi).filter { p -> p > 0 }.minOrNull()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    obdSnapshot.engineTempC?.let { temp ->
                        LiveTelemetryChip(
                            label = "المكينة",
                            value = "$temp°C",
                            tint = when {
                                temp >= 105 -> StatusCritical
                                temp >= 99 -> StatusCaution
                                else -> StatusOptimal
                            }
                        )
                    }
                    obdSnapshot.gearboxTempC?.let { temp ->
                        LiveTelemetryChip(
                            label = "القير",
                            value = "$temp°C",
                            tint = when {
                                temp >= 115 -> StatusCritical
                                temp >= 102 -> StatusCaution
                                else -> StatusOptimal
                            }
                        )
                    }
                    obdSnapshot.batteryVolts?.takeIf { it > 0f }?.let { volts ->
                        LiveTelemetryChip(
                            label = "البطارية",
                            value = String.format(java.util.Locale.US, "%.1fV", volts),
                            tint = when {
                                volts < 11.8f || volts > 15.2f -> StatusCritical
                                volts < 12.2f -> StatusCaution
                                else -> StatusOptimal
                            }
                        )
                    }
                    minPsi?.let { psi ->
                        LiveTelemetryChip(
                            label = "أقل كفر",
                            value = "$psi PSI",
                            tint = when {
                                psi < 26 -> StatusCritical
                                psi < 30 -> StatusCaution
                                else -> StatusOptimal
                            }
                        )
                    }
                }
            }

            if (evaluation.alertsAr.size > 1) {
                evaluation.alertsAr.drop(1).forEach { alert ->
                    Text(
                        text = "• $alert",
                        style = MaterialTheme.typography.labelSmall,
                        color = textColors.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveTelemetryChip(
    label: String,
    value: String,
    tint: Color
) {
    val textColors = LocalCockpitTextColors.current
    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.50f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColors.secondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = tint
            )
        }
    }
}

@Composable
private fun AdvisorSpecsReportCards(
    report: SmartVehicleSpecsReport,
    onCopyReport: () -> Unit = {}
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (report.vehicleTitleAr.isNotBlank()) {
            Surface(
                color = accent.primary.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = accent.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = report.vehicleTitleAr,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = textColors.heading
                        )
                        if (report.liveHealthSummaryAr.isNotBlank()) {
                            Text(
                                text = report.liveHealthSummaryAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onCopyReport,
                        modifier = Modifier.testTag("advisor_copy_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "نسخ التقرير الفني",
                            tint = accent.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Core 2x2 automotive spec cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdvisorMetricCard(
                icon = Icons.Rounded.DeviceThermostat,
                title = "حرارة المكينة الطبيعية",
                primaryValue = report.engineTempNormalAr.ifBlank { "85°C – 98°C" },
                secondaryNote = report.engineTempDangerAr,
                tint = StatusOptimal,
                modifier = Modifier.weight(1f)
            )
            AdvisorMetricCard(
                icon = Icons.Rounded.SettingsInputComponent,
                title = "حرارة القير الطبيعية",
                primaryValue = report.gearboxTempNormalAr.ifBlank { "70°C – 95°C" },
                secondaryNote = report.gearboxTempDangerAr,
                tint = accent.primary,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AdvisorMetricCard(
                icon = Icons.Rounded.TireRepair,
                title = "ضغط الكفرات الموصى به",
                primaryValue = report.tirePressureRecommendedAr.ifBlank { "راجع ملصق باب السائق" },
                secondaryNote = report.tirePressureNoteAr,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.weight(1f)
            )
            AdvisorMetricCard(
                icon = Icons.Rounded.LocalGasStation,
                title = "زيوت المكينة والقير",
                primaryValue = report.engineOilSpecAr.ifBlank { "حسب كتيب المالك" },
                secondaryNote = report.gearboxOilSpecAr,
                tint = StatusCaution,
                modifier = Modifier.weight(1f)
            )
        }

        // Personalized smart advice bullets
        if (report.smartAdvice.isNotEmpty()) {
            Surface(
                color = CockpitCardElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "نصائح المستشار الذكي لسيارتك",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent.primary
                    )
                    report.smartAdvice.forEach { tip ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatusOptimal,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.primary
                            )
                        }
                    }
                    if (report.sourcesSummaryAr.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "المصادر المرجعية: ${report.sourcesSummaryAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColors.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvisorMetricCard(
    icon: ImageVector,
    title: String,
    primaryValue: String,
    secondaryNote: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val textColors = LocalCockpitTextColors.current
    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.40f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = tint
                )
            }
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = textColors.heading
            )
            if (secondaryNote.isNotBlank()) {
                Text(
                    text = secondaryNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColors.secondary
                )
            }
        }
    }
}

@Composable
private fun AdvisorChatBubble(msg: AdvisorChatMessage) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val bg = if (msg.isUser) accent.primary.copy(alpha = 0.16f) else CockpitCardElevated
    val border = if (msg.isUser) accent.primary.copy(alpha = 0.50f) else CockpitOutline

    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (msg.isUser) "أنت" else "المستشار الذكي",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (msg.isUser) accent.primary else StatusOptimal
            )
            Text(
                text = msg.text,
                style = MaterialTheme.typography.bodyMedium,
                color = textColors.heading
            )
        }
    }
}
