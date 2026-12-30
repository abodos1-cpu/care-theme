package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.advisor.PrimaryDocumentType
import com.example.data.local.MaintenanceItemEntity
import com.example.data.local.ServiceHistoryEntity
import com.example.ui.MaintenanceCardModel
import com.example.ui.MaintenanceStatusLevel
import com.example.ui.components.VehicleDocumentsSection
import com.example.ui.theme.ChakraPetchFontFamily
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val reminderSuggestions = listOf(
    "تبديل البواجي" to 40_000,
    "فحص وتغيير الفحمات" to 30_000,
    "تغيير فلتر الهواء" to 20_000,
    "تدوير وترصيص الإطارات" to 10_000,
    "تغيير ماء الرديتر" to 60_000
)

private val quickKmChoices = listOf(5_000, 10_000, 20_000, 30_000, 40_000, 60_000, 80_000)

@Composable
fun MaintenanceDashboardScreen(
    odometerKm: Double,
    tripKm: Double,
    cards: List<MaintenanceCardModel>,
    history: List<ServiceHistoryEntity>,
    onUpdateOdometer: (Double) -> Unit,
    onAddDemoMileage: (Double) -> Unit,
    onResetTrip: () -> Unit,
    onResetItem: (MaintenanceItemEntity, String) -> Unit,
    onUpdateInterval: (MaintenanceItemEntity, Int) -> Unit,
    onAddCustomReminder: (String, String, Int) -> Unit,
    onUpdateCustomReminder: (MaintenanceItemEntity, String, String, Int) -> Unit,
    onDeleteCustomReminder: (String) -> Unit,
    istimaraExpiryDate: String = "",
    insuranceExpiryDate: String = "",
    licenseExpiryDate: String = "",
    customDocumentRemindersJson: String = "",
    onUpdatePrimaryDocumentDate: (PrimaryDocumentType, String) -> Unit = { _, _ -> },
    onAddCustomDocumentReminder: (String, String, String) -> Unit = { _, _, _ -> },
    onUpdateCustomDocumentReminder: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onDeleteCustomDocumentReminder: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    var showOdometerDialog by remember { mutableStateOf(false) }
    var showAddReminderDialog by remember { mutableStateOf(false) }
    var editingCustomItem by remember { mutableStateOf<MaintenanceItemEntity?>(null) }
    var editingIntervalItem by remember { mutableStateOf<MaintenanceItemEntity?>(null) }
    var pendingResetItem by remember { mutableStateOf<MaintenanceCardModel?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("maintenance_dashboard_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Mileage Tracking Hero Banner
        item(key = "maintenance_hero_banner") {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "نظام تتبع المسافات والصيانة",
                            style = MaterialTheme.typography.titleLarge,
                            color = LocalCockpitTextColors.current.heading
                        )
                        Text(
                            text = "حساب المسافات المقطوعة، نسب الاستهلاك، وإضافة تذكيرات مخصصة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalCockpitTextColors.current.secondary
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showOdometerDialog = true }
                            .testTag("edit_odometer_button"),
                        color = accent.primary,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(18.dp))
                            Text("تعديل العداد", color = ObsidianBlack, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("عداد المسافات الكلي (ODO)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${String.format("%,.0f", odometerKm)} كم",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = ChakraPetchFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accent.primary
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("مسافة الرحلة (TRIP)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${String.format("%.1f", tripKm)} كم",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = ChakraPetchFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TextPrimary
                                )
                            }
                            TextButton(onClick = onResetTrip) {
                                Text("تصفير", color = accent.primary)
                            }
                        }
                    }
                }

                // Quick mileage test buttons + Add Optional Custom Reminder button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAddDemoMileage(100.0) },
                        border = BorderStroke(1.dp, CockpitOutline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("+100 كم", color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = { onAddDemoMileage(500.0) },
                        border = BorderStroke(1.dp, CockpitOutline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("+500 كم", color = TextPrimary)
                    }
                    Button(
                        onClick = { showAddReminderDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.primarySoft,
                            contentColor = accent.primary
                        ),
                        border = BorderStroke(1.dp, accent.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("add_custom_reminder_button")
                    ) {
                        Icon(Icons.Rounded.AddAlert, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("إضافة تذكير مخصص", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        }

        // Primary Vehicle Documents & Optional Date Reminders
        item(key = "vehicle_documents_reminder_section") {
            VehicleDocumentsSection(
                istimaraExpiryDate = istimaraExpiryDate,
                insuranceExpiryDate = insuranceExpiryDate,
                licenseExpiryDate = licenseExpiryDate,
                customDocumentRemindersJson = customDocumentRemindersJson,
                onUpdatePrimaryDocumentDate = onUpdatePrimaryDocumentDate,
                onAddCustomDocumentReminder = onAddCustomDocumentReminder,
                onUpdateCustomDocumentReminder = onUpdateCustomDocumentReminder,
                onDeleteCustomDocumentReminder = onDeleteCustomDocumentReminder
            )
        }

        // Maintenance Item Cards (Oil, Gearbox, Fuel Filter + Any Custom Reminders)
        items(cards, key = { it.entity.id }) { card ->
            MaintenanceDetailedCard(
                card = card,
                accentColor = accent.primary,
                onResetClick = { pendingResetItem = card },
                onEditClick = {
                    if (card.entity.isCustom) {
                        editingCustomItem = card.entity
                    } else {
                        editingIntervalItem = card.entity
                    }
                },
                onDeleteClick = if (card.entity.isCustom) {
                    { onDeleteCustomReminder(card.entity.id) }
                } else null
            )
        }

        // Service History Log Header
        item(key = "maintenance_history_header") {
            Surface(
                color = CockpitCard,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = accent.primary)
                        Text("سجل الصيانات السابقة", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }

                    if (history.isEmpty()) {
                        Text(
                            text = "لم يتم تسجيل عمليات إعادة تعيين بعد. اضغط «إعادة تعيين» بعد إتمام أي صيانة لتوثيقها هنا.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            itemsIndexed(history, key = { idx, entry -> "${entry.id}_$idx" }) { _, entry ->
                Surface(
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CockpitOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(entry.itemTitleAr, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text(entry.notes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${String.format("%,.0f", entry.odometerKm)} كم",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = accent.primary
                            )
                            Text(
                                text = formatArabicDate(entry.serviceDateMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    pendingResetItem?.let { item ->
        ConfirmResetDialog(
            item = item.entity,
            odometerKm = odometerKm,
            onDismiss = { pendingResetItem = null },
            onConfirm = {
                onResetItem(item.entity, "تمت الصيانة عند ${String.format("%,.0f", odometerKm)} كم")
                pendingResetItem = null
            }
        )
    }

    if (showOdometerDialog) {
        EditNumberDialog(
            titleAr = "تحديث عداد المسافات (كم)",
            initialValue = odometerKm.toInt().toString(),
            onDismiss = { showOdometerDialog = false },
            onSave = { value ->
                value.toDoubleOrNull()?.let { onUpdateOdometer(it) }
                showOdometerDialog = false
            }
        )
    }

    editingIntervalItem?.let { item ->
        EditNumberDialog(
            titleAr = "تعديل دورة صيانة: ${item.titleAr} (كم)",
            initialValue = item.intervalKm.toString(),
            onDismiss = { editingIntervalItem = null },
            onSave = { value ->
                value.toIntOrNull()?.let { onUpdateInterval(item, it) }
                editingIntervalItem = null
            }
        )
    }

    if (showAddReminderDialog) {
        CustomReminderDialog(
            dialogTitleAr = "إضافة تذكير صيانة اختياري",
            initialTitle = "",
            initialSubtitle = "",
            initialIntervalKm = 10_000,
            onDismiss = { showAddReminderDialog = false },
            onSave = { title, subtitle, km ->
                onAddCustomReminder(title, subtitle, km)
                showAddReminderDialog = false
            }
        )
    }

    editingCustomItem?.let { item ->
        CustomReminderDialog(
            dialogTitleAr = "تعديل تذكير الصيانة",
            initialTitle = item.titleAr,
            initialSubtitle = item.subtitleAr,
            initialIntervalKm = item.intervalKm,
            onDismiss = { editingCustomItem = null },
            onSave = { title, subtitle, km ->
                onUpdateCustomReminder(item, title, subtitle, km)
                editingCustomItem = null
            }
        )
    }
}

@Composable
private fun MaintenanceDetailedCard(
    card: MaintenanceCardModel,
    accentColor: Color,
    onResetClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null
) {
    val statusColor = statusColorFor(card.statusLevel)
    val statusIcon = when (card.statusLevel) {
        MaintenanceStatusLevel.OPTIMAL -> Icons.Rounded.CheckCircle
        MaintenanceStatusLevel.WARNING -> Icons.Rounded.Warning
        MaintenanceStatusLevel.CRITICAL -> Icons.Rounded.Warning
    }
    val statusText = when (card.statusLevel) {
        MaintenanceStatusLevel.OPTIMAL -> "حالة ممتازة"
        MaintenanceStatusLevel.WARNING -> "اقترب موعد الصيانة"
        MaintenanceStatusLevel.CRITICAL -> "يجب التغيير فوراً"
    }

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (card.statusLevel == MaintenanceStatusLevel.CRITICAL) StatusCritical else CockpitOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("maintenance_card_${card.entity.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(90.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 8.dp.toPx()
                    drawArc(
                        color = CockpitOutline,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        color = statusColor,
                        startAngle = -90f,
                        sweepAngle = (card.consumedPercent / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${card.consumedPercent}%",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = statusColor
                    )
                    Text(
                        text = "استهلاك",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        Icon(
                            iconForMaintenance(card.entity.id, card.entity.isCustom),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(card.entity.titleAr, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    if (onDeleteClick != null) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_reminder_${card.entity.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف التذكير",
                                tint = StatusCritical
                            )
                        }
                    }
                }
                Text(card.entity.subtitleAr, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
                    Text(
                        text = "$statusText • متبقي ${card.remainingPercent}% (${String.format("%,.0f", card.remainingKm)} كم)",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor
                    )
                }

                Text(
                    text = "المقطوع: ${String.format("%,.0f", card.distanceDrivenKm)} من ${String.format("%,d", card.entity.intervalKm)} كم",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onResetClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_button_${card.entity.id}")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("إعادة تعيين", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onEditClick,
                        border = BorderStroke(1.dp, CockpitOutline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (card.entity.isCustom) "تعديل" else "الدورة", color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomReminderDialog(
    dialogTitleAr: String,
    initialTitle: String,
    initialSubtitle: String,
    initialIntervalKm: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, Int) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var subtitle by remember { mutableStateOf(initialSubtitle) }
    var kmInput by remember { mutableStateOf(initialIntervalKm.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CockpitCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(dialogTitleAr, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اختر سريعاً أو اكتب التذكير المناسب:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reminderSuggestions.forEach { (label, km) ->
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    title = label
                                    kmInput = km.toString()
                                },
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CockpitOutline)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    label = { Text("اسم التذكير (مثال: تبديل البواجي)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    singleLine = true,
                    label = { Text("ملاحظة اختيارية") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = kmInput,
                    onValueChange = { if (it.all { ch -> ch.isDigit() }) kmInput = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("الكيلومتر المناسب للتذكير (كم)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickKmChoices.forEach { km ->
                        val active = kmInput == km.toString()
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { kmInput = km.toString() },
                            color = if (active) LocalCockpitAccent.current.primarySoft else CockpitCardElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) LocalCockpitAccent.current.primary else CockpitOutline)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${String.format("%,d", km)} كم", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val ctx = LocalContext.current
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val km = kmInput.toIntOrNull()?.coerceIn(500, 200_000) ?: 10_000
                    if (cleanTitle.isNotEmpty()) {
                        Toast.makeText(ctx, "تم حفظ التذكير ✓", Toast.LENGTH_SHORT).show()
                        onSave(cleanTitle, subtitle.trim(), km)
                    }
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalCockpitAccent.current.primary,
                    contentColor = ObsidianBlack
                )
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "حفظ", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("حفظ التذكير", fontWeight = FontWeight.Bold)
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
private fun ConfirmResetDialog(
    item: MaintenanceItemEntity,
    odometerKm: Double,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CockpitCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("تأكيد إعادة تعيين الصيانة") },
        text = {
            Text("هل تمت صيانة «${item.titleAr}»؟ سيتم تصفير عداد الاستهلاك عند القراءة الحالية (${String.format("%,.0f", odometerKm)} كم) وحفظ العملية في السجل.")
        },
        confirmButton = {
            val ctx = LocalContext.current
            Button(
                onClick = {
                    Toast.makeText(ctx, "تم حفظ وإعادة تعيين الصيانة ✓", Toast.LENGTH_SHORT).show()
                    onConfirm()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalCockpitAccent.current.primary,
                    contentColor = ObsidianBlack
                )
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "حفظ", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("حفظ وتأكيد", fontWeight = FontWeight.Bold)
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
private fun EditNumberDialog(
    titleAr: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var input by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CockpitCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(titleAr) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { if (it.all { ch -> ch.isDigit() }) input = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                label = { Text("القيمة بالكيلومتر") }
            )
        },
        confirmButton = {
            val ctx = LocalContext.current
            Button(
                onClick = {
                    Toast.makeText(ctx, "تم الحفظ ✓", Toast.LENGTH_SHORT).show()
                    onSave(input)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalCockpitAccent.current.primary,
                    contentColor = ObsidianBlack
                )
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "حفظ", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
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

private fun statusColorFor(level: MaintenanceStatusLevel): Color = when (level) {
    MaintenanceStatusLevel.OPTIMAL -> StatusOptimal
    MaintenanceStatusLevel.WARNING -> StatusCaution
    MaintenanceStatusLevel.CRITICAL -> StatusCritical
}

private fun iconForMaintenance(id: String, isCustom: Boolean): ImageVector = when {
    id == "engine_oil" -> Icons.Rounded.OilBarrel
    id == "gearbox_oil" -> Icons.Rounded.Settings
    id == "fuel_filter" -> Icons.Rounded.LocalGasStation
    isCustom -> Icons.Rounded.NotificationsActive
    else -> Icons.Rounded.Build
}

private val arabicDateFmtThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.US)
}

private fun formatArabicDate(millis: Long): String {
    val fmt = arabicDateFmtThreadLocal.get() ?: SimpleDateFormat("dd/MM/yyyy", Locale.US)
    return fmt.format(Date(millis))
}
