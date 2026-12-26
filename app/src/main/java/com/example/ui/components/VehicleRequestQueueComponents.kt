package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.VehicleColorOption
import com.example.data.preferences.VehicleModelSpec
import com.example.data.vehicle.DeviceAssignedVehicleSpec
import com.example.data.vehicle.Vehicle360RequestRecord
import com.example.data.vehicle.VehicleRequestRepository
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
 * Prominent notification card when the owner has assigned a custom 360° vehicle pack directly
 * to this car screen's Device ID inside `cars_catalog.json` (`device_assignments`).
 */
@Composable
fun DeviceAssignedVehicleBanner(
    assignment: DeviceAssignedVehicleSpec,
    isWorking: Boolean,
    accentColor: Color,
    onInstallAssignedVehicle: () -> Unit
) {
    Surface(
        color = StatusOptimal.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.3.dp, StatusOptimal.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("device_assigned_vehicle_banner")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StatusOptimal,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سيارتك المخصصة جاهزة لشاشتك ✓",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = StatusOptimal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${assignment.titleAr} • ${VehicleColorOption.fromId(assignment.colorId).labelAr} (${assignment.deviceId})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = onInstallAssignedVehicle,
                enabled = !isWorking,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusOptimal,
                    contentColor = ObsidianBlack
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("install_device_assigned_vehicle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    tint = ObsidianBlack,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "تحميل وتطبيق سيارتي 360° مجاناً الآن",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ObsidianBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Customer card for requesting a free 360° vehicle pack linked to their Device ID when a car
 * is not yet available in the free GitHub 360° repository.
 */
@Composable
fun CustomerVehicleRequestCard(
    model: VehicleModelSpec,
    color: VehicleColorOption,
    deviceId: String,
    existingRequests: List<Vehicle360RequestRecord>,
    isSubmitting: Boolean,
    feedbackMessageAr: String?,
    accentColor: Color,
    onSubmitRequest: () -> Unit,
    onCheckForReadyVehicle: () -> Unit
) {
    val matchingRequest = existingRequests.firstOrNull { req ->
        req.makeEn.equals(model.makeEn, ignoreCase = true) &&
            req.modelEn.equals(model.modelEn, ignoreCase = true) &&
            req.colorId.equals(color.id, ignoreCase = true)
    }

    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_vehicle_request_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (matchingRequest?.isFulfilled == true) {
                        Icons.Rounded.CheckCircle
                    } else if (matchingRequest?.isPending == true) {
                        Icons.Rounded.HourglassTop
                    } else {
                        Icons.AutoMirrored.Rounded.Send
                    },
                    contentDescription = null,
                    tint = if (matchingRequest?.isFulfilled == true) StatusOptimal else accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when {
                        matchingRequest?.isFulfilled == true -> "طلبك جاهز في المستودع المجاني ✓"
                        matchingRequest?.isPending == true -> "طلبك قيد التجهيز (360° مجاناً)"
                        else -> "اطلب تجهيز سيارتك 360° مجاناً للمستودع"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (matchingRequest?.isFulfilled == true) StatusOptimal else accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = when {
                    matchingRequest?.isFulfilled == true ->
                        "تم تجهيز ${model.shortTitleAr} (${color.labelAr}) وإضافتها للمستودع وتخصيصها لمعرّف شاشتك. اضغط «تحديث وتحميل الآن»."
                    matchingRequest?.isPending == true ->
                        "تم تسجيل طلبك لـ ${model.shortTitleAr} (${color.labelAr}) برقم شاشتك ($deviceId). ستصل سيارتك تلقائياً هنا فور إضافتها للمستودع بدون أي رسوم."
                    else ->
                        "إذا لم تكن ${model.shortTitleAr} (${color.labelAr}) متوفرة بعد في المستودع المجاني، أرسل طلبك بضغطة زر ليتم تجهيز صور 360° نظيفة وتنزيلها مباشرة على معرّف شاشتك ($deviceId)."
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (matchingRequest == null || matchingRequest.isRejected) {
                    Button(
                        onClick = onSubmitRequest,
                        enabled = !isSubmitting && deviceId.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("submit_vehicle_360_request_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ObsidianBlack
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                tint = ObsidianBlack,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSubmitting) "جاري إرسال الطلب..." else "طلب تجهيز سيارتي 360° مجاناً",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ObsidianBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onCheckForReadyVehicle,
                        border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("refresh_assigned_vehicle_status_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = StatusOptimal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تحديث وفحص جاهزية سيارتي الآن",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!feedbackMessageAr.isNullOrBlank()) {
                Text(
                    text = feedbackMessageAr,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = StatusOptimal
                )
            }
        }
    }
}

/**
 * Admin-only queue inside VehicleSelectorDialog allowing the owner to see all customer 360°
 * vehicle requests, copy them in 1 tap to fulfill in AI Studio, and mark requests fulfilled.
 */
@Composable
fun AdminVehicleRequestsPanel(
    requests: List<Vehicle360RequestRecord>,
    accentColor: Color,
    onMarkFulfilled: (Vehicle360RequestRecord) -> Unit,
    onDeleteRequest: (Vehicle360RequestRecord) -> Unit
) {
    val context = LocalContext.current
    val pendingRequests = requests.filter { it.isPending }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_vehicle_requests_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = CockpitCardElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inbox,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "طلبات تجهيز سيارات العملاء (${pendingRequests.size} قيد الانتظار)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = accentColor
                        )
                    }
                }
                Text(
                    text = "انسخ الطلبات بضغطة واحدة وألصقها ليتم تجهيز صور 360° للمستودع العام وتخصيصها لرقم شاشة كل عميل تلقائياً.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Button(
                    onClick = {
                        val formatted = VehicleRequestRepository.formatPendingRequestsForAssistant(requests)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("VehicleRequestsBatch", formatted))
                        Toast.makeText(
                            context,
                            if (pendingRequests.isEmpty()) "لا توجد طلبات جديدة للنسخ" else "تم نسخ ${pendingRequests.size} طلبات للتجهيز ✓",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    enabled = pendingRequests.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_copy_all_vehicle_requests_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = ObsidianBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "نسخ جميع الطلبات الجديدة للتجهيز (${pendingRequests.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ObsidianBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (requests.isEmpty()) {
            Surface(
                color = CockpitCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "لا توجد طلبات عملاء مسجلة حتى الآن.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            requests.forEach { req ->
                val colorLabel = VehicleColorOption.fromId(req.colorId).labelAr
                val statusColor = when {
                    req.isFulfilled -> StatusOptimal
                    req.isRejected -> StatusCritical
                    else -> StatusCaution
                }
                val statusText = when {
                    req.isFulfilled -> "مكتمل ✓"
                    req.isRejected -> "مرفوض"
                    else -> "قيد الانتظار"
                }
                Surface(
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (req.isPending) accentColor.copy(alpha = 0.5f) else CockpitOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${req.displayTitleAr} • $colorLabel",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = statusColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Device ID: ${req.deviceId}" + if (req.vin.isNotBlank()) "  •  VIN: ${req.vin}" else "",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp
                            ),
                            color = TextSecondary
                        )
                        Text(
                            text = "${req.makeEn} ${req.modelEn} ${req.year} • ${req.userEmail}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val singlePrompt = VehicleRequestRepository.formatPendingRequestsForAssistant(listOf(req))
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("VehicleRequestSingle", singlePrompt))
                                    Toast.makeText(context, "تم نسخ بيانات الطلب ✓", Toast.LENGTH_SHORT).show()
                                },
                                border = BorderStroke(1.dp, CockpitOutline),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "نسخ الطلب",
                                    tint = accentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "نسخ",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                            }
                            if (req.isPending) {
                                Button(
                                    onClick = { onMarkFulfilled(req) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StatusOptimal,
                                        contentColor = ObsidianBlack
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DoneAll,
                                        contentDescription = "تحديد كمكتمل",
                                        tint = ObsidianBlack,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "تم التجهيز ✓",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ObsidianBlack
                                    )
                                }
                            }
                            Surface(
                                color = CockpitCard,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CockpitOutline),
                                onClick = { onDeleteRequest(req) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "حذف الطلب",
                                        tint = StatusCritical,
                                        modifier = Modifier.size(18.dp)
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
