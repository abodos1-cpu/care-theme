package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.security.DeviceLicenseUiState
import com.example.data.security.LicenseLockReason
import com.example.data.security.LicenseProtectionMode
import com.example.data.update.ApkInstallUiState
import com.example.data.update.UpdateCheckState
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

private fun copyDeviceIdToClipboard(context: Context, deviceId: String) {
    if (deviceId.isBlank()) return
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Device ID", deviceId))
    Toast.makeText(context, "تم نسخ معرّف الجهاز: $deviceId", Toast.LENGTH_SHORT).show()
}

@Composable
fun DeviceActivationGateOverlay(
    licenseState: DeviceLicenseUiState,
    appUpdateState: UpdateCheckState,
    apkInstallState: ApkInstallUiState,
    feedbackErrorAr: String,
    onSubmitActivationCode: (String) -> Unit,
    onCheckAndInstallUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    var codeInput by rememberSaveable { mutableStateOf("") }

    val isTampered = licenseState.lockReason == LicenseLockReason.TAMPERED_SIGNATURE
    val canEnterCode = !isTampered && licenseState.hasSecretCodeRule
    val isUpdating = appUpdateState is UpdateCheckState.Checking ||
        apkInstallState is ApkInstallUiState.Downloading ||
        apkInstallState is ApkInstallUiState.Installing

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ObsidianBlack,
                        CockpitCard,
                        ObsidianBlack
                    )
                )
            )
            .padding(20.dp)
            .testTag("device_activation_gate_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isTampered) StatusCritical.copy(alpha = 0.7f) else accent.primary.copy(alpha = 0.65f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = if (isTampered) StatusCritical.copy(alpha = 0.16f) else accent.primarySoft,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isTampered) Icons.Rounded.Security else Icons.Rounded.Lock,
                            contentDescription = "حماية الجهاز",
                            tint = if (isTampered) StatusCritical else accent.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Text(
                    text = if (isTampered) "تم إيقاف النسخة غير المطابقة" else "حماية الاستخدام لجهاز واحد فقط",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = textColors.heading,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = licenseState.statusMessageAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColors.secondary,
                    textAlign = TextAlign.Center
                )

                Surface(
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "معرّف هذه الشاشة (Device ID)",
                                style = MaterialTheme.typography.labelMedium,
                                color = textColors.secondary
                            )
                            Text(
                                text = licenseState.deviceId.ifBlank { "---" },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accent.primary,
                                modifier = Modifier.testTag("lock_screen_device_id")
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { copyDeviceIdToClipboard(context, licenseState.deviceId) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("copy_lock_device_id_button"),
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "نسخ معرّف الجهاز",
                                tint = accent.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("نسخ", color = textColors.primary)
                        }
                    }
                }

                if (canEnterCode) {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.uppercase().take(24) },
                        singleLine = true,
                        label = { Text("كود التفعيل الخاص بهذا الجهاز") },
                        placeholder = { Text("XXXX-XXXX-XXXX-XXXX") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = accent.primary
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = CockpitOutline,
                            focusedTextColor = textColors.primary,
                            unfocusedTextColor = textColors.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activation_code_input")
                    )

                    if (licenseState.lockoutRemainingSeconds > 0) {
                        Text(
                            text = "تم تقييد المحاولات مؤقتاً — انتظر ${licenseState.lockoutRemainingSeconds} ثانية.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = StatusCritical,
                            textAlign = TextAlign.Center
                        )
                    } else if (feedbackErrorAr.isNotBlank()) {
                        Text(
                            text = feedbackErrorAr,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = StatusCritical,
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = { onSubmitActivationCode(codeInput) },
                        enabled = licenseState.lockoutRemainingSeconds <= 0 && codeInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.primary,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("activate_device_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "تفعيل الشاشة",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تفعيل البرنامج على هذه الشاشة",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                } else if (!isTampered) {
                    Text(
                        text = "انسخ معرّف الجهاز أعلاه وأضفه إلى متغير AUTHORIZED_DEVICE_ID عند بناء النسخة المخصصة لشاشتك.",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColors.secondary,
                        textAlign = TextAlign.Center
                    )
                }

                // Direct OTA update remains accessible even from the lock screen
                if (apkInstallState is ApkInstallUiState.Downloading) {
                    OtaLiveDownloadProgressCard(downloading = apkInstallState)
                } else {
                    OutlinedButton(
                        onClick = onCheckAndInstallUpdate,
                        enabled = !isUpdating,
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lock_screen_ota_update_button")
                    ) {
                        if (isUpdating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = accent.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "التحقق من التحديث المباشر",
                                tint = accent.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (apkInstallState) {
                                is ApkInstallUiState.Installing -> "جاري تجهيز التثبيت..."
                                is ApkInstallUiState.Failed -> apkInstallState.messageAr
                                else -> when (appUpdateState) {
                                    is UpdateCheckState.UpdateAvailable -> "تحديث متاح (${appUpdateState.latestVersionName} • #${appUpdateState.latestVersionCode ?: ""}) — تثبيت مباشر"
                                    is UpdateCheckState.UpToDate -> "التطبيق محدّث (${appUpdateState.currentVersionName} • #${appUpdateState.currentVersionCode})"
                                    is UpdateCheckState.Error -> appUpdateState.messageAr
                                    else -> "التحقق من التحديث المباشر (OTA)"
                                }
                            },
                            color = textColors.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceProtectionCard(
    cardGlassColor: Color,
    licenseState: DeviceLicenseUiState,
    onClaimLocalBinding: () -> Unit,
    onResetLocalBinding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val statusColor = when {
        !licenseState.isLocked && (licenseState.hasPinnedDeviceRule || licenseState.isActivatedLocally) -> StatusOptimal
        licenseState.mode == LicenseProtectionMode.OPEN_OWNER_SETUP -> StatusCaution
        else -> StatusCritical
    }

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.50f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("device_protection_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = accent.primary
                    )
                    Text(
                        text = "حماية المستخدم الواحد (Device ID)",
                        style = MaterialTheme.typography.titleMedium,
                        color = textColors.heading
                    )
                }
                Surface(
                    color = statusColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = licenseState.mode.titleAr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor
                        )
                    }
                }
            }

            Text(
                text = licenseState.statusMessageAr,
                style = MaterialTheme.typography.bodySmall,
                color = textColors.secondary
            )

            Surface(
                color = CockpitCardElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CockpitOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "معرّف شاشة السيارة (ثابت مع التحديثات المباشرة)",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColors.secondary
                        )
                        Text(
                            text = licenseState.deviceId.ifBlank { "---" },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = accent.primary,
                            modifier = Modifier.testTag("settings_device_id_text")
                        )
                        if (licenseState.signingPrefix.isNotBlank()) {
                            Text(
                                text = "بصمة التوقيع: ${licenseState.signingPrefix}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = textColors.secondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = accent.primary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { copyDeviceIdToClipboard(context, licenseState.deviceId) }
                            .testTag("copy_settings_device_id_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "نسخ معرّف الجهاز",
                                tint = ObsidianBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "نسخ",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ObsidianBlack
                            )
                        }
                    }
                }
            }

            if (!licenseState.hasPinnedDeviceRule && !licenseState.hasSecretCodeRule) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onClaimLocalBinding,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.primary,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("claim_local_device_binding_button")
                    ) {
                        Text(
                            text = if (licenseState.isActivatedLocally) "تحديث ربط الشاشة" else "تثبيت الربط بهذه الشاشة",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    if (licenseState.isActivatedLocally) {
                        OutlinedButton(
                            onClick = onResetLocalBinding,
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reset_local_device_binding_button")
                        ) {
                            Text("فك الربط", color = textColors.primary)
                        }
                    }
                }
            }
        }
    }
}
