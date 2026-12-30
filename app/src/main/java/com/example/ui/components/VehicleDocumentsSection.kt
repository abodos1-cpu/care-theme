package com.example.ui.components

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.advisor.CustomDocumentReminder
import com.example.data.advisor.DocumentEvaluation
import com.example.data.advisor.DocumentExpiryStatus
import com.example.data.advisor.PrimaryDocumentType
import com.example.data.advisor.UrgentDocumentAlert
import com.example.data.advisor.VehicleDocumentsEvaluator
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

private val customDocumentQuickExamples = listOf(
    "الفحص الدوري",
    "تفويض القيادة",
    "تجديد اشتراك",
    "ضمان الوكالة",
    "تجديد تظليل وحماية"
)

@Composable
fun VehicleDocumentsSection(
    istimaraExpiryDate: String,
    insuranceExpiryDate: String,
    licenseExpiryDate: String,
    customDocumentRemindersJson: String,
    onUpdatePrimaryDocumentDate: (PrimaryDocumentType, String) -> Unit,
    onAddCustomDocumentReminder: (titleAr: String, expiryIsoDate: String, note: String) -> Unit,
    onUpdateCustomDocumentReminder: (id: String, titleAr: String, expiryIsoDate: String, note: String) -> Unit,
    onDeleteCustomDocumentReminder: (id: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current

    val todayIso = remember(istimaraExpiryDate, insuranceExpiryDate, licenseExpiryDate, customDocumentRemindersJson) {
        VehicleDocumentsEvaluator.todayLocalIsoDate()
    }
    val customReminders = remember(customDocumentRemindersJson) {
        VehicleDocumentsEvaluator.parseCustomRemindersJson(customDocumentRemindersJson)
    }

    val istimaraEval = remember(istimaraExpiryDate, todayIso) {
        VehicleDocumentsEvaluator.evaluate(istimaraExpiryDate, todayIso)
    }
    val insuranceEval = remember(insuranceExpiryDate, todayIso) {
        VehicleDocumentsEvaluator.evaluate(insuranceExpiryDate, todayIso)
    }
    val licenseEval = remember(licenseExpiryDate, todayIso) {
        VehicleDocumentsEvaluator.evaluate(licenseExpiryDate, todayIso)
    }

    val urgentAlert = remember(istimaraExpiryDate, insuranceExpiryDate, licenseExpiryDate, customReminders, todayIso) {
        VehicleDocumentsEvaluator.findMostUrgentAlert(
            istimaraExpiryDate = istimaraExpiryDate,
            insuranceExpiryDate = insuranceExpiryDate,
            licenseExpiryDate = licenseExpiryDate,
            customReminders = customReminders,
            todayIsoDate = todayIso
        )
    }

    var editingPrimaryDoc by remember { mutableStateOf<Pair<PrimaryDocumentType, String>?>(null) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var editingCustomReminder by remember { mutableStateOf<CustomDocumentReminder?>(null) }

    val primaryEntries = listOf(
        Triple(PrimaryDocumentType.ISTIMARA, istimaraExpiryDate, istimaraEval),
        Triple(PrimaryDocumentType.INSURANCE, insuranceExpiryDate, insuranceEval),
        Triple(PrimaryDocumentType.LICENSE, licenseExpiryDate, licenseEval)
    )

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = when (urgentAlert?.status) {
                DocumentExpiryStatus.EXPIRED -> StatusCritical.copy(alpha = 0.75f)
                DocumentExpiryStatus.URGENT_30_DAYS -> StatusCaution.copy(alpha = 0.7f)
                else -> accent.primary.copy(alpha = 0.42f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("vehicle_documents_section")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.primarySoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = accent.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "المستندات الرئيسية والتذكيرات",
                            style = MaterialTheme.typography.titleLarge,
                            color = textColors.heading
                        )
                        Text(
                            text = "تتبّع انتهاء الاستمارة والتأمين والرخصة مع تذكيرات اختيارية مخصصة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColors.secondary
                        )
                    }
                }
            }

            // Proactive Alert Banner when any primary or custom reminder is EXPIRED or URGENT_30_DAYS
            AnimatedVisibility(
                visible = urgentAlert != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                urgentAlert?.let { alert ->
                    ProactiveDocumentAlertBanner(alert = alert)
                }
            }

            // Primary Documents (3 Cards: adaptive 3-column row on wide screens, stacked on narrow screens)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 680.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        primaryEntries.forEach { (docType, currentIso, eval) ->
                            PrimaryDocumentCard(
                                type = docType,
                                evaluation = eval,
                                accentColor = accent.primary,
                                onEditDateClick = { editingPrimaryDoc = docType to currentIso },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        primaryEntries.forEach { (docType, currentIso, eval) ->
                            PrimaryDocumentCard(
                                type = docType,
                                evaluation = eval,
                                accentColor = accent.primary,
                                onEditDateClick = { editingPrimaryDoc = docType to currentIso },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = CockpitOutline.copy(alpha = 0.65f))

            // Custom Optional Reminders Header + Prominent "+ إضافة تذكير اختياري" Button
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
                    Icon(
                        imageVector = Icons.Rounded.EventNote,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "تذكيرات اختيارية مخصصة",
                        style = MaterialTheme.typography.titleMedium,
                        color = textColors.heading
                    )
                }

                Button(
                    onClick = { showAddCustomDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("add_custom_document_reminder_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAlert,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+ إضافة تذكير اختياري",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            if (customReminders.isEmpty()) {
                Surface(
                    color = CockpitCardElevated.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CockpitOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "لا توجد تذكيرات اختيارية بعد. يمكنك إضافة تذكير للفحص الدوري، تفويض القيادة، أو أي اشتراك بموعد انتهاء محدد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    customReminders.forEach { reminder ->
                        val eval = remember(reminder.expiryIsoDate, todayIso) {
                            VehicleDocumentsEvaluator.evaluate(reminder.expiryIsoDate, todayIso)
                        }
                        CustomDocumentReminderCard(
                            reminder = reminder,
                            evaluation = eval,
                            accentColor = accent.primary,
                            onEditClick = { editingCustomReminder = reminder },
                            onDeleteClick = {
                                onDeleteCustomDocumentReminder(reminder.id)
                                Toast.makeText(context, "تم حذف التذكير ✓", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    // Primary Document Date Picker Dialog
    editingPrimaryDoc?.let { (docType, currentIso) ->
        CarFriendlyDatePickerDialog(
            titleAr = docType.titleAr,
            initialIsoDate = currentIso,
            allowClear = currentIso.isNotBlank(),
            onDismiss = { editingPrimaryDoc = null },
            onClear = {
                onUpdatePrimaryDocumentDate(docType, "")
                Toast.makeText(context, "تم مسح تاريخ ${docType.titleAr}", Toast.LENGTH_SHORT).show()
                editingPrimaryDoc = null
            },
            onConfirmDate = { selectedIso ->
                onUpdatePrimaryDocumentDate(docType, selectedIso)
                Toast.makeText(context, "تم حفظ التاريخ ($selectedIso) ✓", Toast.LENGTH_SHORT).show()
                editingPrimaryDoc = null
            }
        )
    }

    // Add Custom Optional Document Reminder Dialog
    if (showAddCustomDialog) {
        CustomDocumentReminderDialog(
            dialogTitleAr = "إضافة تذكير اختياري جديد",
            initialTitle = "",
            initialIsoDate = VehicleDocumentsEvaluator.addMonthsToTodayIso(12),
            initialNote = "",
            onDismiss = { showAddCustomDialog = false },
            onSave = { title, isoDate, note ->
                onAddCustomDocumentReminder(title, isoDate, note)
                Toast.makeText(context, "تم حفظ التذكير الاختياري ✓", Toast.LENGTH_SHORT).show()
                showAddCustomDialog = false
            }
        )
    }

    // Edit Custom Optional Document Reminder Dialog
    editingCustomReminder?.let { reminder ->
        CustomDocumentReminderDialog(
            dialogTitleAr = "تعديل التذكير الاختياري",
            initialTitle = reminder.titleAr,
            initialIsoDate = reminder.expiryIsoDate,
            initialNote = reminder.note,
            onDismiss = { editingCustomReminder = null },
            onSave = { title, isoDate, note ->
                onUpdateCustomDocumentReminder(reminder.id, title, isoDate, note)
                Toast.makeText(context, "تم تحديث التذكير ✓", Toast.LENGTH_SHORT).show()
                editingCustomReminder = null
            }
        )
    }
}

@Composable
private fun ProactiveDocumentAlertBanner(
    alert: UrgentDocumentAlert
) {
    val isExpired = alert.status == DocumentExpiryStatus.EXPIRED
    val alertColor = if (isExpired) StatusCritical else StatusCaution
    val remainingText = VehicleDocumentsEvaluator.formatRemainingLabelAr(alert.status, alert.remainingDays)
    val headline = if (isExpired) {
        "تنبيه عاجل: «${alert.titleAr}» منتهية!"
    } else {
        "تنبيه قرب الانتهاء: «${alert.titleAr}»"
    }
    val subtext = buildString {
        append(remainingText)
        append(" • ينتهي بتاريخ ")
        append(alert.expiryIsoDate)
        if (alert.totalAttentionCount > 1) {
            append(" (وإجمالي ${alert.totalAttentionCount} مستندات تحتاج متابعة)")
        }
    }

    Surface(
        color = alertColor.copy(alpha = 0.16f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, alertColor.copy(alpha = 0.78f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("proactive_document_alert_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(alertColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "تنبيه مستند",
                    tint = alertColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = alertColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun PrimaryDocumentCard(
    type: PrimaryDocumentType,
    evaluation: DocumentEvaluation,
    accentColor: Color,
    onEditDateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = documentStatusColor(evaluation.status)
    val docIcon = when (type) {
        PrimaryDocumentType.ISTIMARA -> Icons.Rounded.Badge
        PrimaryDocumentType.INSURANCE -> Icons.Rounded.VerifiedUser
        PrimaryDocumentType.LICENSE -> Icons.Rounded.CreditCard
    }

    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = when (evaluation.status) {
                DocumentExpiryStatus.EXPIRED -> StatusCritical.copy(alpha = 0.8f)
                DocumentExpiryStatus.URGENT_30_DAYS -> StatusCaution.copy(alpha = 0.72f)
                DocumentExpiryStatus.OK -> StatusOptimal.copy(alpha = 0.45f)
                DocumentExpiryStatus.UNSET -> CockpitOutline
            }
        ),
        modifier = modifier.testTag("primary_doc_card_${type.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    Icon(
                        imageVector = docIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = type.titleAr,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                DocumentStatusChip(status = evaluation.status)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (evaluation.normalizedIsoDate.isNotEmpty()) {
                        "تاريخ الانتهاء: ${evaluation.normalizedIsoDate}"
                    } else {
                        "تاريخ الانتهاء: غير محدد"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TextSecondary
                )
                Text(
                    text = evaluation.remainingLabelAr,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = statusColor
                )
            }

            OutlinedButton(
                onClick = onEditDateClick,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("edit_primary_doc_${type.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (evaluation.status == DocumentExpiryStatus.UNSET) "تحديد التاريخ" else "تعديل التاريخ",
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun CustomDocumentReminderCard(
    reminder: CustomDocumentReminder,
    evaluation: DocumentEvaluation,
    accentColor: Color,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val statusColor = documentStatusColor(evaluation.status)

    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = when (evaluation.status) {
                DocumentExpiryStatus.EXPIRED -> StatusCritical.copy(alpha = 0.78f)
                DocumentExpiryStatus.URGENT_30_DAYS -> StatusCaution.copy(alpha = 0.68f)
                else -> CockpitOutline
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_doc_card_${reminder.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = reminder.titleAr,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    DocumentStatusChip(status = evaluation.status)
                }

                if (reminder.note.isNotBlank()) {
                    Text(
                        text = reminder.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = evaluation.normalizedIsoDate,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = TextSecondary
                    )
                    Text(
                        text = "• ${evaluation.remainingLabelAr}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = statusColor
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_custom_doc_${reminder.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "تعديل ${reminder.titleAr}",
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_custom_doc_${reminder.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف ${reminder.titleAr}",
                        tint = StatusCritical,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentStatusChip(status: DocumentExpiryStatus) {
    val color = documentStatusColor(status)
    val icon: ImageVector = when (status) {
        DocumentExpiryStatus.OK -> Icons.Rounded.CheckCircle
        DocumentExpiryStatus.URGENT_30_DAYS -> Icons.Rounded.Warning
        DocumentExpiryStatus.EXPIRED -> Icons.Rounded.Warning
        DocumentExpiryStatus.UNSET -> Icons.Rounded.Schedule
    }
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.labelAr,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
    }
}

@Composable
private fun CarFriendlyDatePickerDialog(
    titleAr: String,
    initialIsoDate: String,
    allowClear: Boolean,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onConfirmDate: (String) -> Unit
) {
    val accent = LocalCockpitAccent.current
    val defaultTriple = remember(initialIsoDate) {
        VehicleDocumentsEvaluator.parseIsoDateTriple(initialIsoDate)
            ?: VehicleDocumentsEvaluator.parseIsoDateTriple(VehicleDocumentsEvaluator.addMonthsToTodayIso(12))!!
    }
    var year by remember { mutableIntStateOf(defaultTriple.first) }
    var month by remember { mutableIntStateOf(defaultTriple.second) }
    var day by remember { mutableIntStateOf(defaultTriple.third) }

    val selectedIso = VehicleDocumentsEvaluator.formatIsoDate(year, month, day)
    val previewEval = remember(selectedIso) { VehicleDocumentsEvaluator.evaluate(selectedIso) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CockpitCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = titleAr,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InlineCarDateSelector(
                    year = year,
                    month = month,
                    day = day,
                    onDateChange = { y, m, d ->
                        year = y
                        month = m
                        day = d
                    }
                )

                // Live Preview Badge
                Surface(
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, documentStatusColor(previewEval.status).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = selectedIso,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accent.primary
                            )
                            Text(
                                text = previewEval.remainingLabelAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = documentStatusColor(previewEval.status)
                            )
                        }
                        DocumentStatusChip(status = previewEval.status)
                    }
                }

                if (allowClear) {
                    TextButton(
                        onClick = onClear,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("مسح التاريخ المحفوظ", color = StatusCritical)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmDate(selectedIso) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = ObsidianBlack
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_document_date_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("حفظ التاريخ", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun CustomDocumentReminderDialog(
    dialogTitleAr: String,
    initialTitle: String,
    initialIsoDate: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (titleAr: String, expiryIsoDate: String, note: String) -> Unit
) {
    val accent = LocalCockpitAccent.current
    val initialTriple = remember(initialIsoDate) {
        VehicleDocumentsEvaluator.parseIsoDateTriple(initialIsoDate)
            ?: VehicleDocumentsEvaluator.parseIsoDateTriple(VehicleDocumentsEvaluator.addMonthsToTodayIso(12))!!
    }
    var title by remember { mutableStateOf(initialTitle) }
    var note by remember { mutableStateOf(initialNote) }
    var year by remember { mutableIntStateOf(initialTriple.first) }
    var month by remember { mutableIntStateOf(initialTriple.second) }
    var day by remember { mutableIntStateOf(initialTriple.third) }

    val selectedIso = VehicleDocumentsEvaluator.formatIsoDate(year, month, day)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CockpitCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(dialogTitleAr, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "أمثلة سريعة اختيارية:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    customDocumentQuickExamples.forEach { example ->
                        val selected = title.trim() == example
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { title = example },
                            color = if (selected) accent.primarySoft else CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = example,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) accent.primary else TextPrimary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 64) title = it },
                    singleLine = true,
                    label = { Text("اسم التذكير (مثال: الفحص الدوري)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_doc_title_input")
                )

                Text(
                    text = "تاريخ الانتهاء ($selectedIso):",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = accent.primary
                )

                InlineCarDateSelector(
                    year = year,
                    month = month,
                    day = day,
                    onDateChange = { y, m, d ->
                        year = y
                        month = m
                        day = d
                    }
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 120) note = it },
                    singleLine = true,
                    label = { Text("ملاحظة اختيارية (رقم البوليصة / المركز / إلخ)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_doc_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty()) {
                        onSave(cleanTitle, selectedIso, note.trim())
                    }
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = ObsidianBlack
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_custom_document_reminder_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("حفظ التذكير", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء", color = TextSecondary)
            }
        }
    )
}

/**
 * Car head-unit friendly Year/Month/Day stepper selector + quick duration presets + native Android
 * DatePickerDialog trigger. Every control meets 48.dp minimum touch target guidelines.
 */
@Composable
private fun InlineCarDateSelector(
    year: Int,
    month: Int,
    day: Int,
    onDateChange: (year: Int, month: Int, day: Int) -> Unit
) {
    val context = LocalContext.current
    val accent = LocalCockpitAccent.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Quick future shortcuts for 1-tap selection on car screens
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "+6 أشهر" to 6,
                "+سنة" to 12,
                "+3 سنوات" to 36
            ).forEach { (label, months) ->
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val triple = VehicleDocumentsEvaluator.parseIsoDateTriple(
                                VehicleDocumentsEvaluator.addMonthsToTodayIso(months)
                            )
                            if (triple != null) {
                                onDateChange(triple.first, triple.second, triple.third)
                            }
                        },
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CockpitOutline)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = accent.primary)
                    }
                }
            }

            // Native Android Calendar DatePickerDialog shortcut
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        runCatching {
                            DatePickerDialog(
                                context,
                                { _, pickedYear, pickedMonthZeroBased, pickedDay ->
                                    onDateChange(pickedYear, pickedMonthZeroBased + 1, pickedDay)
                                },
                                year,
                                (month - 1).coerceIn(0, 11),
                                day.coerceIn(1, VehicleDocumentsEvaluator.daysInMonth(year, month))
                            ).show()
                        }
                    },
                color = accent.primarySoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "فتح التقويم",
                        tint = accent.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("التقويم", style = MaterialTheme.typography.labelMedium, color = accent.primary)
                }
            }
        }

        // Tactile Year / Month / Day steppers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DatePartStepper(
                labelAr = "السنة",
                valueText = year.toString(),
                onDecrement = {
                    val nextY = (year - 1).coerceAtLeast(2020)
                    val clampedD = day.coerceAtMost(VehicleDocumentsEvaluator.daysInMonth(nextY, month))
                    onDateChange(nextY, month, clampedD)
                },
                onIncrement = {
                    val nextY = (year + 1).coerceAtMost(2050)
                    val clampedD = day.coerceAtMost(VehicleDocumentsEvaluator.daysInMonth(nextY, month))
                    onDateChange(nextY, month, clampedD)
                },
                modifier = Modifier.weight(1.15f)
            )
            DatePartStepper(
                labelAr = "الشهر",
                valueText = "%02d".format(month),
                onDecrement = {
                    val nextM = if (month <= 1) 12 else month - 1
                    val clampedD = day.coerceAtMost(VehicleDocumentsEvaluator.daysInMonth(year, nextM))
                    onDateChange(year, nextM, clampedD)
                },
                onIncrement = {
                    val nextM = if (month >= 12) 1 else month + 1
                    val clampedD = day.coerceAtMost(VehicleDocumentsEvaluator.daysInMonth(year, nextM))
                    onDateChange(year, nextM, clampedD)
                },
                modifier = Modifier.weight(1f)
            )
            DatePartStepper(
                labelAr = "اليوم",
                valueText = "%02d".format(day),
                onDecrement = {
                    val maxD = VehicleDocumentsEvaluator.daysInMonth(year, month)
                    val nextD = if (day <= 1) maxD else day - 1
                    onDateChange(year, month, nextD)
                },
                onIncrement = {
                    val maxD = VehicleDocumentsEvaluator.daysInMonth(year, month)
                    val nextD = if (day >= maxD) 1 else day + 1
                    onDateChange(year, month, nextD)
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DatePartStepper(
    labelAr: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CockpitOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = labelAr,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            IconButton(onClick = onIncrement) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "زيادة $labelAr",
                    tint = accent.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = TextPrimary
            )
            IconButton(onClick = onDecrement) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "تقليل $labelAr",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun documentStatusColor(status: DocumentExpiryStatus): Color = when (status) {
    DocumentExpiryStatus.EXPIRED -> StatusCritical
    DocumentExpiryStatus.URGENT_30_DAYS -> StatusCaution
    DocumentExpiryStatus.OK -> StatusOptimal
    DocumentExpiryStatus.UNSET -> TextSecondary
}
