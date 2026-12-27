package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.support.SupportRequestCategory
import com.example.data.support.SupportRequestRecord
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Customer-facing Maintenance, Bug Report & Feature Suggestion card inside Settings.
 * Sends structured tickets directly to Firestore `/support_requests` for the Owner AI Secretary.
 */
@Composable
fun CustomerSupportMaintenanceCard(
    cardGlassColor: Color,
    accentColor: Color,
    isSignedIn: Boolean,
    deviceId: String,
    vehicleContext: String,
    appVersion: String,
    myRequests: List<SupportRequestRecord>,
    isSubmitting: Boolean,
    feedbackAr: String?,
    onSubmitRequest: (SupportRequestCategory, String, String) -> Unit,
    onDeleteRequest: (SupportRequestRecord) -> Unit,
    onClearFeedback: () -> Unit
) {
    var showSubmitDialog by remember { mutableStateOf(false) }

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_support_maintenance_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "بلاغات الصيانة والدعم الفني",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = TextPrimary
                    )
                    Text(
                        text = "ارفع بلاغ عطل، طلب صيانة، أو اقتراح ميزة ليصل مباشرة للمالك مع تفاصيل شاشتك وإصدارك.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            if (!feedbackAr.isNullOrBlank()) {
                val isSuccess = feedbackAr.contains("✓")
                val tint = if (isSuccess) StatusOptimal else StatusCritical
                Surface(
                    color = tint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackAr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tint,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    onClearFeedback()
                    showSubmitDialog = true
                },
                enabled = isSignedIn && !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = ObsidianBlack
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("open_support_request_dialog_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Build,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSignedIn) "رفع طلب صيانة أو بلاغ جديد" else "سجّل الدخول بحساب Google لرفع بلاغ",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
            }

            if (myRequests.isNotEmpty()) {
                Text(
                    text = "بلاغاتي السابقة (${myRequests.size})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    myRequests.take(6).forEach { ticket ->
                        MySupportRequestRow(
                            ticket = ticket,
                            accentColor = accentColor,
                            onDelete = { onDeleteRequest(ticket) }
                        )
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        SubmitSupportRequestDialog(
            accentColor = accentColor,
            deviceId = deviceId,
            vehicleContext = vehicleContext,
            appVersion = appVersion,
            isSubmitting = isSubmitting,
            onSubmit = { category, title, description ->
                onSubmitRequest(category, title, description)
                showSubmitDialog = false
            },
            onDismiss = { showSubmitDialog = false }
        )
    }
}

@Composable
private fun MySupportRequestRow(
    ticket: SupportRequestRecord,
    accentColor: Color,
    onDelete: () -> Unit
) {
    val (statusLabel, statusTint) = when {
        ticket.isResolved -> "تم الحل ✓" to StatusOptimal
        ticket.isInProgress -> "جاري العمل" to accentColor
        ticket.isRejected -> "مغلق" to StatusCritical
        else -> "قيد المراجعة" to StatusCaution
    }

    Surface(
        color = CockpitCard.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, statusTint.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("my_support_request_${ticket.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (ticket.isResolved) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = statusTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = ticket.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = statusTint.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (ticket.isPending) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_my_support_${ticket.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف البلاغ",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = "${ticket.categoryEnum.labelAr} • ${ticket.description}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!ticket.adminNote.isNullOrBlank()) {
                Surface(
                    color = StatusOptimal.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "رد المالك: ${ticket.adminNote}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = StatusOptimal,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubmitSupportRequestDialog(
    accentColor: Color,
    deviceId: String,
    vehicleContext: String,
    appVersion: String,
    isSubmitting: Boolean,
    onSubmit: (SupportRequestCategory, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by rememberSaveable { mutableStateOf(SupportRequestCategory.MAINTENANCE.id) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val categoryEnum = SupportRequestCategory.fromId(selectedCategory)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = CockpitCardElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 580.dp)
                .testTag("submit_support_request_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "رفع طلب صيانة أو بلاغ فني",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = TextPrimary
                        )
                        Text(
                            text = "الجهاز: ${deviceId.ifBlank { "غير متاح" }} • $vehicleContext • v$appVersion",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_support_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق",
                            tint = TextSecondary
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SupportRequestCategory.entries.forEach { cat ->
                        val selected = cat == categoryEnum
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat.id },
                            label = {
                                Text(
                                    text = cat.labelAr,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.22f),
                                selectedLabelColor = accentColor,
                                containerColor = CockpitCard,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("support_category_${cat.id}")
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(120)
                        validationError = null
                    },
                    label = { Text("عنوان مختصر") },
                    placeholder = { Text("مثال: مشكلة في عداد السرعة أو صورة السيارة") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = CockpitOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it.take(800)
                        validationError = null
                    },
                    label = { Text("تفاصيل المشكلة أو الطلب") },
                    placeholder = { Text(categoryEnum.hintAr) },
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = CockpitOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_description_input")
                )

                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StatusCritical
                    )
                }

                Button(
                    onClick = {
                        when {
                            title.trim().length < 3 -> {
                                validationError = "يرجى كتابة عنوان مختصر (3 أحرف على الأقل)."
                            }
                            description.trim().length < 5 -> {
                                validationError = "يرجى شرح التفاصيل بشكل واضح (5 أحرف على الأقل)."
                            }
                            else -> onSubmit(categoryEnum, title.trim(), description.trim())
                        }
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("submit_support_request_confirm")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianBlack
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "إرسال البلاغ للمالك",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }
            }
        }
    }
}
