package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.support.OwnerAiSecretaryEngine
import com.example.data.support.OwnerChannelsConfig
import com.example.data.support.OwnerNotificationChannels
import com.example.data.support.OwnerSecretaryBrief
import com.example.data.support.OwnerSecretaryUiState
import com.example.data.support.SecretaryPrioritizedItem
import com.example.data.support.SecretaryPriorityLevel
import com.example.data.support.SupportRequestRecord
import com.example.data.vehicle.Vehicle360RequestRecord
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private enum class OwnerSecretaryTab(val labelAr: String) {
    AI_BRIEF("السكرتير الذكي"),
    VEHICLES("السيارات"),
    SUPPORT("الصيانة والدعم"),
    CHANNELS("قنوات الربط")
}

/**
 * Owner-only Gemini AI Secretary & Customer Inbox Command Center.
 */
@Composable
fun OwnerAiSecretaryDialog(
    accentColor: Color,
    vehicleRequests: List<Vehicle360RequestRecord>,
    supportRequests: List<SupportRequestRecord>,
    secretaryUiState: OwnerSecretaryUiState,
    channelsConfig: OwnerChannelsConfig,
    onAnalyzeWithGemini: () -> Unit,
    onMarkVehicleFulfilled: (Vehicle360RequestRecord) -> Unit,
    onDeleteVehicleRequest: (Vehicle360RequestRecord) -> Unit,
    onUpdateSupportStatus: (SupportRequestRecord, String, String?) -> Unit,
    onDeleteSupportRequest: (SupportRequestRecord) -> Unit,
    onSaveChannelsConfig: (OwnerChannelsConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by rememberSaveable { mutableStateOf(OwnerSecretaryTab.AI_BRIEF) }
    var isSendingTelegram by remember { mutableStateOf(false) }

    val pendingVehiclesCount = remember(vehicleRequests) { vehicleRequests.count { it.isPending } }
    val openSupportCount = remember(supportRequests) { supportRequests.count { it.isOpenForTriage } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = CockpitCardElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.3.dp, accentColor.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 940.dp)
                .fillMaxHeight(0.92f)
                .testTag("owner_ai_secretary_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = StatusCaution,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "السكرتير الذكي للمالك (Gemini AI)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "سيارات بانتظار التجهيز: $pendingVehiclesCount • بلاغات صيانة/دعم مفتوحة: $openSupportCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_owner_secretary_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق السكرتير الذكي",
                            tint = TextSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OwnerSecretaryTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val countBadge = when (tab) {
                            OwnerSecretaryTab.VEHICLES -> " ($pendingVehiclesCount)"
                            OwnerSecretaryTab.SUPPORT -> " ($openSupportCount)"
                            else -> ""
                        }
                        val icon = when (tab) {
                            OwnerSecretaryTab.AI_BRIEF -> Icons.Rounded.AutoAwesome
                            OwnerSecretaryTab.VEHICLES -> Icons.Rounded.DirectionsCar
                            OwnerSecretaryTab.SUPPORT -> Icons.Rounded.Build
                            OwnerSecretaryTab.CHANNELS -> Icons.Rounded.Tune
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { activeTab = tab },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "${tab.labelAr}$countBadge",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.22f),
                                selectedLabelColor = accentColor,
                                selectedLeadingIconColor = accentColor,
                                containerColor = CockpitCard,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("secretary_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        OwnerSecretaryTab.AI_BRIEF -> {
                            SecretaryAiBriefTabContent(
                                accentColor = accentColor,
                                pendingVehiclesCount = pendingVehiclesCount,
                                openSupportCount = openSupportCount,
                                vehicleRequests = vehicleRequests,
                                supportRequests = supportRequests,
                                secretaryUiState = secretaryUiState,
                                channelsConfig = channelsConfig,
                                isSendingTelegram = isSendingTelegram,
                                onAnalyzeWithGemini = onAnalyzeWithGemini,
                                onOpenChannelsTab = { activeTab = OwnerSecretaryTab.CHANNELS },
                                onSendToTelegram = { messageText ->
                                    if (!channelsConfig.isTelegramConfigured) {
                                        activeTab = OwnerSecretaryTab.CHANNELS
                                        Toast.makeText(
                                            context,
                                            "أدخل توكن البوت و Chat ID في تبويب قنوات الربط أولاً",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else if (!isSendingTelegram) {
                                        isSendingTelegram = true
                                        scope.launch {
                                            val result = OwnerNotificationChannels.sendTelegramMessage(
                                                botToken = channelsConfig.telegramBotToken,
                                                chatId = channelsConfig.telegramChatId,
                                                messageText = messageText
                                            )
                                            isSendingTelegram = false
                                            Toast.makeText(
                                                context,
                                                if (result.isSuccess) {
                                                    "تم إرسال التقرير إلى تيليجرام بنجاح ✓"
                                                } else {
                                                    result.exceptionOrNull()?.localizedMessage ?: "تعذر الإرسال لتيليجرام"
                                                },
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            )
                        }

                        OwnerSecretaryTab.VEHICLES -> {
                            AdminVehicleRequestsPanel(
                                requests = vehicleRequests,
                                accentColor = accentColor,
                                onMarkFulfilled = onMarkVehicleFulfilled,
                                onDeleteRequest = onDeleteVehicleRequest
                            )
                        }

                        OwnerSecretaryTab.SUPPORT -> {
                            AdminSupportTicketsTabContent(
                                tickets = supportRequests,
                                accentColor = accentColor,
                                onUpdateStatus = onUpdateSupportStatus,
                                onDelete = onDeleteSupportRequest
                            )
                        }

                        OwnerSecretaryTab.CHANNELS -> {
                            OwnerChannelsSettingsTabContent(
                                accentColor = accentColor,
                                initialConfig = channelsConfig,
                                onSaveConfig = onSaveChannelsConfig
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecretaryAiBriefTabContent(
    accentColor: Color,
    pendingVehiclesCount: Int,
    openSupportCount: Int,
    vehicleRequests: List<Vehicle360RequestRecord>,
    supportRequests: List<SupportRequestRecord>,
    secretaryUiState: OwnerSecretaryUiState,
    channelsConfig: OwnerChannelsConfig,
    isSendingTelegram: Boolean,
    onAnalyzeWithGemini: () -> Unit,
    onOpenChannelsTab: () -> Unit,
    onSendToTelegram: (String) -> Unit
) {
    val context = LocalContext.current
    val totalOpen = pendingVehiclesCount + openSupportCount

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "يقرأ السكرتير الذكي كل طلبات السيارات 360° وبلاغات الصيانة المفتوحة، يدمج المكرر، يفرزها (عاجل / مهم / عادي)، ويجهّز لك أمر تنفيذ واحد للنسخ واللصق ومنشوراً جاهزاً لـ تيك توك وتيليجرام.",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAnalyzeWithGemini,
                    enabled = totalOpen > 0 && secretaryUiState !is OwnerSecretaryUiState.Analyzing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusCaution,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("secretary_analyze_button")
                ) {
                    if (secretaryUiState is OwnerSecretaryUiState.Analyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianBlack
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "جاري الفرز بـ Gemini...",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (totalOpen > 0) "تحليل وفرز $totalOpen طلبات بـ Gemini" else "لا توجد طلبات مفتوحة",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        val quickText = OwnerAiSecretaryEngine.buildQuickCombinedBatchPrompt(
                            vehicleRequests = vehicleRequests,
                            supportRequests = supportRequests
                        )
                        copyToClipboard(context, "OwnerQuickBatch", quickText, "تم نسخ الطلبات المفتوحة ✓")
                    },
                    enabled = totalOpen > 0,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("secretary_quick_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ سريع", color = accentColor, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    when (secretaryUiState) {
        OwnerSecretaryUiState.Idle -> {
            Surface(
                color = CockpitCard.copy(alpha = 0.7f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (totalOpen > 0) {
                        "اضغط «تحليل وفرز الطلبات بـ Gemini» لتلخيص الطلبات وتوليد أمر التنفيذ الجاهز."
                    } else {
                        "صندوق الطلبات نظيف حالياً! فور وصول أي طلب سيارة أو بلاغ صيانة سيظهر لك الإشعار على الواجهة الرئيسية."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        is OwnerSecretaryUiState.Analyzing -> {
            Surface(
                color = StatusCaution.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StatusCaution.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.4.dp,
                        color = StatusCaution
                    )
                    Text(
                        text = secretaryUiState.statusAr,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = StatusCaution
                    )
                }
            }
        }

        is OwnerSecretaryUiState.Error -> {
            Surface(
                color = StatusCritical.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = secretaryUiState.messageAr,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = StatusCritical,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        is OwnerSecretaryUiState.Ready -> {
            SecretaryBriefResultCards(
                brief = secretaryUiState.brief,
                accentColor = accentColor,
                channelsConfig = channelsConfig,
                isSendingTelegram = isSendingTelegram,
                onOpenChannelsTab = onOpenChannelsTab,
                onSendToTelegram = onSendToTelegram
            )
        }
    }
}

@Composable
private fun SecretaryBriefResultCards(
    brief: OwnerSecretaryBrief,
    accentColor: Color,
    channelsConfig: OwnerChannelsConfig,
    isSendingTelegram: Boolean,
    onOpenChannelsTab: () -> Unit,
    onSendToTelegram: (String) -> Unit
) {
    val context = LocalContext.current

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, StatusOptimal.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("secretary_brief_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PriorityCountBadge("عاجل: ${brief.urgentCount}", StatusCritical, Modifier.weight(1f))
                PriorityCountBadge("مهم: ${brief.importantCount}", StatusCaution, Modifier.weight(1f))
                PriorityCountBadge("عادي: ${brief.normalCount}", StatusOptimal, Modifier.weight(1f))
            }
            Text(
                text = brief.executiveSummaryAr,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
        }
    }

    brief.prioritizedItems.forEachIndexed { idx, item ->
        PrioritizedTaskCard(item = item, index = idx)
    }

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("secretary_execution_command_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "أمر التنفيذ الجاهز (انسخه وألصقه مباشرة للتنفيذ)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accentColor
            )
            Surface(
                color = ObsidianBlack.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = brief.readyExecutionCommandAr,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = TextPrimary,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        copyToClipboard(
                            context,
                            "OwnerExecutionCommand",
                            brief.readyExecutionCommandAr,
                            "تم نسخ أمر التنفيذ الجاهز ✓"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("secretary_copy_command_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ الأمر", fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = {
                        val dispatchBody = OwnerNotificationChannels.formatBriefForDispatch(
                            brief = brief,
                            tiktokHandle = channelsConfig.tiktokHandle
                        )
                        val intent = OwnerNotificationChannels.buildOwnerEmailIntent(
                            toEmail = channelsConfig.ownerEmail,
                            subject = "تقرير السكرتير الذكي (car-theme): عاجل ${brief.urgentCount} • مهم ${brief.importantCount}",
                            body = dispatchBody
                        )
                        runCatching { context.startActivity(intent) }.onFailure {
                            copyToClipboard(context, "EmailFallback", dispatchBody, "لا يوجد تطبيق بريد — تم نسخ التقرير ✓")
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("secretary_send_email_button")
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إيميل", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        if (!channelsConfig.isTelegramConfigured) {
                            onOpenChannelsTab()
                        } else {
                            onSendToTelegram(
                                OwnerNotificationChannels.formatBriefForDispatch(
                                    brief = brief,
                                    tiktokHandle = channelsConfig.tiktokHandle
                                )
                            )
                        }
                    },
                    enabled = !isSendingTelegram,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("secretary_send_telegram_button")
                ) {
                    if (isSendingTelegram) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (channelsConfig.isTelegramConfigured) "تيليجرام" else "ربط تيليجرام",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (brief.socialAnnouncementAr.isNotBlank()) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, StatusCaution.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("secretary_social_announcement_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = StatusCaution,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "منشور جاهز لمتابعيك في تيك توك / تيليجرام (آمن بدون بيانات عملاء)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = StatusCaution
                    )
                }
                Text(
                    text = brief.socialAnnouncementAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                OutlinedButton(
                    onClick = {
                        val handleSuffix = channelsConfig.tiktokHandle.trim()
                            .takeIf { it.isNotEmpty() }
                            ?.let { "\n$it" }
                            .orEmpty()
                        copyToClipboard(
                            context,
                            "SocialAnnouncement",
                            brief.socialAnnouncementAr + handleSuffix,
                            "تم نسخ منشور تيك توك / تيليجرام ✓"
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("secretary_copy_social_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ منشور تيك توك / تيليجرام", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PriorityCountBadge(text: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        color = tint.copy(alpha = 0.16f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = tint,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PrioritizedTaskCard(item: SecretaryPrioritizedItem, index: Int) {
    val tint = when (item.priority) {
        SecretaryPriorityLevel.URGENT -> StatusCritical
        SecretaryPriorityLevel.IMPORTANT -> StatusCaution
        SecretaryPriorityLevel.NORMAL -> StatusOptimal
    }
    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("secretary_priority_item_$index")
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(color = tint, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = item.priority.labelAr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = ObsidianBlack,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    color = tint.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = item.typeLabelAr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tint,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = item.titleAr,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.reasonAr.isNotBlank()) {
                Text(
                    text = "السبب: ${item.reasonAr}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            if (item.actionPlanAr.isNotBlank()) {
                Text(
                    text = "الإجراء: ${item.actionPlanAr}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
            }
            if (item.relatedDeviceIds.isNotEmpty()) {
                Text(
                    text = "الأجهزة المتأثرة: ${item.relatedDeviceIds.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun AdminSupportTicketsTabContent(
    tickets: List<SupportRequestRecord>,
    accentColor: Color,
    onUpdateStatus: (SupportRequestRecord, String, String?) -> Unit,
    onDelete: (SupportRequestRecord) -> Unit
) {
    if (tickets.isEmpty()) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CockpitOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "لا توجد بلاغات صيانة أو دعم فني حالياً.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(14.dp)
            )
        }
        return
    }

    tickets.forEach { ticket ->
        val priorityEnum = ticket.aiPriority?.let { SecretaryPriorityLevel.fromId(it) }
        val statusTint = when {
            ticket.isResolved -> StatusOptimal
            ticket.isInProgress -> accentColor
            ticket.isRejected -> StatusCritical
            else -> StatusCaution
        }
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, statusTint.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_support_ticket_${ticket.id}")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        if (priorityEnum != null) {
                            val pTint = when (priorityEnum) {
                                SecretaryPriorityLevel.URGENT -> StatusCritical
                                SecretaryPriorityLevel.IMPORTANT -> StatusCaution
                                SecretaryPriorityLevel.NORMAL -> StatusOptimal
                            }
                            Surface(color = pTint, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = priorityEnum.labelAr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = ObsidianBlack,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${ticket.categoryEnum.labelAr}: ${ticket.title}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = statusTint.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = when {
                                ticket.isResolved -> "تم الحل ✓"
                                ticket.isInProgress -> "جاري العمل"
                                ticket.isRejected -> "مغلق"
                                else -> "جديد"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = ticket.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                Text(
                    text = "Device: ${ticket.deviceId} • ${ticket.vehicleContext.ifBlank { "—" }} • v${ticket.appVersion} • ${ticket.userEmail}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!ticket.isInProgress && !ticket.isResolved) {
                        OutlinedButton(
                            onClick = { onUpdateStatus(ticket, "in_progress", "جاري العمل على الصيانة") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("support_mark_in_progress_${ticket.id}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("جاري العمل", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (!ticket.isResolved) {
                        Button(
                            onClick = { onUpdateStatus(ticket, "resolved", "تمت الصيانة والتحديث ✓") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusOptimal,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("support_mark_resolved_${ticket.id}")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تم الحل ✓", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    IconButton(
                        onClick = { onDelete(ticket) },
                        modifier = Modifier.testTag("support_admin_delete_${ticket.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف البلاغ",
                            tint = StatusCritical
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerChannelsSettingsTabContent(
    accentColor: Color,
    initialConfig: OwnerChannelsConfig,
    onSaveConfig: (OwnerChannelsConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable(initialConfig.ownerEmail) { mutableStateOf(initialConfig.ownerEmail) }
    var tgToken by rememberSaveable(initialConfig.telegramBotToken) { mutableStateOf(initialConfig.telegramBotToken) }
    var tgChatId by rememberSaveable(initialConfig.telegramChatId) { mutableStateOf(initialConfig.telegramChatId) }
    var tiktokHandle by rememberSaveable(initialConfig.tiktokHandle) { mutableStateOf(initialConfig.tiktokHandle) }
    var showTokenPlain by remember { mutableStateOf(false) }
    var isTestingTelegram by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "قنوات استلام التقارير (الإيميل • تيليجرام • تيك توك)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = TextPrimary
            )
            Text(
                text = "تُحفظ الإعدادات محلياً على جهاز المالك فقط ولا تُشارك مع العملاء. للربط المباشر بتيليجرام مستقبلاً: أنشئ بوتاً من @BotFather ثم ضع التوكن و Chat ID هنا.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("بريد المالك الإلكتروني") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = CockpitOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("channel_email_input")
            )

            OutlinedTextField(
                value = tgToken,
                onValueChange = { tgToken = it },
                label = { Text("Telegram Bot Token (اختياري للربط المباشر)") },
                placeholder = { Text("123456789:AAH...") },
                singleLine = true,
                visualTransformation = if (showTokenPlain) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    OutlinedButton(
                        onClick = { showTokenPlain = !showTokenPlain },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text(if (showTokenPlain) "إخفاء" else "إظهار", style = MaterialTheme.typography.labelSmall)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = CockpitOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("channel_tg_token_input")
            )

            OutlinedTextField(
                value = tgChatId,
                onValueChange = { tgChatId = it },
                label = { Text("Telegram Chat ID أو @اسم_القناة") },
                placeholder = { Text("مثال: 512345678 أو @my_car_channel") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = CockpitOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("channel_tg_chat_input")
            )

            OutlinedTextField(
                value = tiktokHandle,
                onValueChange = { tiktokHandle = it },
                label = { Text("حساب تيك توك (يُضاف تلقائياً لمنشور التحديثات)") },
                placeholder = { Text("@your_tiktok_handle") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = CockpitOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("channel_tiktok_input")
            )

            statusMessage?.let { (ok, msg) ->
                val tint = if (ok) StatusOptimal else StatusCritical
                Surface(
                    color = tint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tint,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val updated = OwnerChannelsConfig(
                            ownerEmail = email,
                            telegramBotToken = tgToken,
                            telegramChatId = tgChatId,
                            tiktokHandle = tiktokHandle
                        )
                        onSaveConfig(updated)
                        statusMessage = true to "تم حفظ إعدادات القنوات بنجاح ✓"
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("channel_save_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ الإعدادات", fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = {
                        val updated = OwnerChannelsConfig(
                            ownerEmail = email,
                            telegramBotToken = tgToken,
                            telegramChatId = tgChatId,
                            tiktokHandle = tiktokHandle
                        )
                        onSaveConfig(updated)
                        isTestingTelegram = true
                        statusMessage = null
                        scope.launch {
                            val res = OwnerNotificationChannels.sendTelegramMessage(
                                botToken = updated.telegramBotToken,
                                chatId = updated.telegramChatId,
                                messageText = "✅ اختبار ربط السكرتير الذكي لتطبيق car-theme ناجح!"
                            )
                            isTestingTelegram = false
                            statusMessage = if (res.isSuccess) {
                                true to "تم إرسال رسالة الاختبار إلى تيليجرام بنجاح ✓"
                            } else {
                                false to (res.exceptionOrNull()?.localizedMessage ?: "فشل اختبار تيليجرام")
                            }
                        }
                    },
                    enabled = !isTestingTelegram && tgToken.isNotBlank() && tgChatId.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("channel_test_telegram_button")
                ) {
                    if (isTestingTelegram) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("اختبار تيليجرام", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String, toastMessage: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}
