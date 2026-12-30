package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import java.util.Locale
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import kotlinx.coroutines.delay
import com.example.data.security.CloudActivationCode
import com.example.data.security.CloudDeviceLicense
import com.example.data.security.CloudGateMode
import com.example.data.security.CloudGateUiState
import com.example.data.security.CloudLicenseRules
import com.example.data.security.CloudUiState
import com.example.data.security.OFFLINE_GRACE_DAYS
import com.example.data.security.TRANSFER_COOLDOWN_DAYS
import com.example.data.security.attemptAutoSignIn
import com.example.data.security.createCredentialManagerOrNull
import com.example.data.security.onGoogleSignInClicked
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

private fun copyTextWithToast(context: Context, label: String, text: String, toastMsg: String) {
    if (text.isBlank()) return
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
}

@Composable
fun CloudAuthSignInGate(
    deviceId: String,
    hasValidSignature: Boolean,
    appUpdateState: UpdateCheckState,
    apkInstallState: ApkInstallUiState,
    onAuthSuccess: () -> Unit,
    onCheckAndInstallUpdate: () -> Unit,
    modifier: Modifier = Modifier,
    unconfiguredMessageAr: String = ""
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManagerLazy = remember(context) { lazy { createCredentialManagerOrNull(context) } }
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorAr by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        withFrameNanos { }
        delay(1_400L)
        if (hasValidSignature && unconfiguredMessageAr.isBlank()) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManagerLazy.value,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianBlack, CockpitCard, ObsidianBlack)))
            .padding(20.dp)
            .testTag("cloud_auth_sign_in_gate"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(
                1.5.dp,
                if (!hasValidSignature) StatusCritical.copy(alpha = 0.7f) else accent.primary.copy(alpha = 0.65f)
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
                    color = if (!hasValidSignature) StatusCritical.copy(alpha = 0.16f) else accent.primarySoft,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (!hasValidSignature) Icons.Rounded.Security else Icons.Rounded.VerifiedUser,
                            contentDescription = "حماية الترخيص السحابي",
                            tint = if (!hasValidSignature) StatusCritical else accent.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Text(
                    text = if (!hasValidSignature) "توقيع النسخة غير مطابق" else "تفعيل شاشة السيارة بحساب Google",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = textColors.heading,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (!hasValidSignature) {
                        "تم إيقاف هذه النسخة لعدم مطابقة التوقيع الرقمي الأصلي."
                    } else {
                        "سجّل الدخول بحساب Google وأدخل كود التفعيل؛ هذا التطبيق مخصّص لهذه الشاشة فقط ولا يمكن مشاركته أو تشغيله على أي شاشة أخرى."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColors.secondary,
                    textAlign = TextAlign.Center
                )

                DeviceIdSnippetCard(deviceId = deviceId)

                if (hasValidSignature) {
                    val displayedError = authErrorAr.ifBlank { unconfiguredMessageAr }
                    if (displayedError.isNotBlank()) {
                        Text(
                            text = displayedError,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = StatusCritical,
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = {
                            isSigningIn = true
                            authErrorAr = ""
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManagerLazy.value,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    authErrorAr = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                    authErrorAr = "تم إلغاء تسجيل الدخول — اختر حساب Google للمتابعة."
                                }
                            )
                        },
                        enabled = !isSigningIn,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.primary,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = ObsidianBlack
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "تسجيل الدخول بحساب Google",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تسجيل الدخول بحساب Google",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                OtaUpdateLockScreenButton(
                    appUpdateState = appUpdateState,
                    apkInstallState = apkInstallState,
                    onCheckAndInstallUpdate = onCheckAndInstallUpdate
                )
            }
        }
    }
}

@Composable
fun CloudLicenseGateOverlay(
    gateState: CloudGateUiState,
    deviceId: String,
    appUpdateState: UpdateCheckState,
    apkInstallState: ApkInstallUiState,
    onRedeemCode: (String) -> Unit,
    onClaimOwnerDirect: () -> Unit,
    onTransferToThisDevice: () -> Unit,
    onSignOut: () -> Unit,
    onCheckAndInstallUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    var codeInput by rememberSaveable { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianBlack, CockpitCard, ObsidianBlack)))
            .padding(20.dp)
            .testTag("cloud_license_gate_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(
                1.5.dp,
                if (gateState.mode == CloudGateMode.REVOKED || gateState.mode == CloudGateMode.SIGNATURE_TAMPERED) {
                    StatusCritical.copy(alpha = 0.7f)
                } else {
                    accent.primary.copy(alpha = 0.65f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = accent.primarySoft,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val icon = when (gateState.mode) {
                            CloudGateMode.DEVICE_CONFLICT_TRANSFER -> Icons.Rounded.SwapHoriz
                            CloudGateMode.OFFLINE_GRACE_EXPIRED -> Icons.Rounded.WifiOff
                            CloudGateMode.SIGNATURE_TAMPERED, CloudGateMode.REVOKED -> Icons.Rounded.Security
                            else -> Icons.Rounded.Lock
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "حالة الترخيص",
                            tint = accent.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Text(
                    text = when (gateState.mode) {
                        CloudGateMode.LOADING -> "جاري التحقق من ترخيص الشاشة..."
                        CloudGateMode.ACTIVATE_WITH_CODE -> "أدخل كود التفعيل"
                        CloudGateMode.DEVICE_CONFLICT_TRANSFER -> "الحساب مرتبط بشاشة أخرى"
                        CloudGateMode.REVOKED -> "تم إيقاف الترخيص"
                        CloudGateMode.OFFLINE_GRACE_EXPIRED -> "مطلوب اتصال للتحقق الدوري"
                        CloudGateMode.SIGNATURE_TAMPERED -> "توقيع التطبيق غير مطابق"
                        else -> "التحقق من الترخيص"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = textColors.heading,
                    textAlign = TextAlign.Center
                )

                if (gateState.userEmail.isNotBlank()) {
                    Text(
                        text = "الحساب المسجّل: ${gateState.userEmail}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.primary,
                        textAlign = TextAlign.Center
                    )
                }

                DeviceIdSnippetCard(deviceId = deviceId)

                when (gateState.mode) {
                    CloudGateMode.LOADING -> {
                        CircularProgressIndicator(
                            color = accent.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "يتم الآن مطابقة معرّف الشاشة مع السحابة...",
                            style = MaterialTheme.typography.bodySmall,
                            color = textColors.secondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    CloudGateMode.ACTIVATE_WITH_CODE -> {
                        Text(
                            text = "يُستخدم كود الشراء لمرة واحدة فقط لربط حسابك بهذه الشاشة بشكل دائم (بدون إعادة طلب الدخول عند إطفاء السيارة) مع نبضة تحقق صامتة عند توفر الإنترنت.",
                            style = MaterialTheme.typography.bodySmall,
                            color = textColors.secondary,
                            textAlign = TextAlign.Center
                        )

                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it.uppercase().take(24) },
                            singleLine = true,
                            label = { Text("كود التفعيل (مرة واحدة)") },
                            placeholder = { Text("HV9-XXXX-XXXX-XXXX") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = accent.primary)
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
                                .testTag("cloud_activation_code_input")
                        )

                        Button(
                            onClick = { onRedeemCode(codeInput) },
                            enabled = !gateState.isBusy && codeInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.primary,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("redeem_cloud_code_button")
                        ) {
                            if (gateState.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianBlack
                                )
                            } else {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("تفعيل وربط هذه الشاشة", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (gateState.isOwnerAdmin) {
                            OutlinedButton(
                                onClick = onClaimOwnerDirect,
                                enabled = !gateState.isBusy,
                                border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("owner_direct_activate_button")
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = StatusOptimal, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("تفعيل فوري للمالك وفتح لوحة الإدارة", color = StatusOptimal, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    CloudGateMode.DEVICE_CONFLICT_TRANSFER -> {
                        val boundMask = CloudLicenseRules.maskDeviceId(gateState.license?.boundDeviceId.orEmpty())
                        Text(
                            text = "هذا الحساب مربوط بشاشة سابقة ($boundMask). عند نقل الترخيص إلى هذه الشاشة، سيتوقف العمل تلقائياً على الشاشة القديمة عند أول نبضة اتصال.",
                            style = MaterialTheme.typography.bodySmall,
                            color = textColors.secondary,
                            textAlign = TextAlign.Center
                        )

                        if (gateState.canTransferNow) {
                            Button(
                                onClick = onTransferToThisDevice,
                                enabled = !gateState.isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.primary,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("transfer_license_button")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("نقل الترخيص إلى هذه الشاشة الآن", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Surface(
                                color = StatusCaution.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, StatusCaution.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "النقل الذاتي متاح مرة واحدة كل $TRANSFER_COOLDOWN_DAYS يوماً — المتبقي: ${gateState.remainingCooldownDays} يوم. في حال استبدال الشاشة بالضمان تواصل مع الدعم لفتح النقل الفوري.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatusCaution,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    CloudGateMode.OFFLINE_GRACE_EXPIRED -> {
                        Text(
                            text = "مضى أكثر من $OFFLINE_GRACE_DAYS يوماً دون اتصال بالإنترنت. يرجى توصيل الشاشة مؤقتاً بشبكة Wi-Fi لإتمام النبضة الصامتة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = textColors.secondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    CloudGateMode.REVOKED, CloudGateMode.SIGNATURE_TAMPERED, CloudGateMode.AUTH_REQUIRED, CloudGateMode.UNLOCKED -> Unit
                }

                if (gateState.errorMessageAr.isNotBlank()) {
                    Text(
                        text = gateState.errorMessageAr,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = StatusCritical,
                        textAlign = TextAlign.Center
                    )
                }

                OtaUpdateLockScreenButton(
                    appUpdateState = appUpdateState,
                    apkInstallState = apkInstallState,
                    onCheckAndInstallUpdate = onCheckAndInstallUpdate
                )

                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, CockpitOutline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cloud_gate_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "تبديل حساب Google", tint = textColors.secondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تسجيل الخروج / تبديل الحساب", color = textColors.primary)
                }
            }
        }
    }
}

@Composable
fun CloudProtectionSettingsCard(
    cardGlassColor: Color,
    deviceId: String,
    signingPrefix: String,
    gateState: CloudGateUiState,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_protection_settings_card")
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
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = StatusOptimal)
                    Text(
                        text = "الترخيص السحابي وحماية الجهاز الواحد",
                        style = MaterialTheme.typography.titleMedium,
                        color = textColors.heading
                    )
                }
                Surface(
                    color = StatusOptimal.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusOptimal, modifier = Modifier.size(14.dp))
                        Text("مفعّل", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StatusOptimal)
                    }
                }
            }

            val linkedEmailLabel = gateState.userEmail.ifBlank { "مرتبط محلياً بهذه الشاشة" }
            Text(
                text = if (gateState.isOwnerAdmin) {
                    "حساب المالك الرسمي ($linkedEmailLabel) • مفتوح بحرية على جميع الشاشات والأجهزة في نفس الوقت دون تقييد بجهاز واحد أو مدة انتظار."
                } else {
                    "الحساب المرتبط: $linkedEmailLabel • التفعيل دائم على هذه الشاشة (بدون طلب دخول عند إطفاء السيارة) مع نبضة صامتة عند توفر الإنترنت."
                },
                style = MaterialTheme.typography.bodySmall,
                color = textColors.secondary
            )

            DeviceIdSnippetCard(deviceId = deviceId, signingPrefix = signingPrefix)

            val transferHint = if (gateState.isOwnerAdmin) {
                "صلاحية المالك مفعّلة: يمكنك تسجيل الدخول بحسابك على أي شاشة أو جوال بحرية كاملة."
            } else if (gateState.canTransferNow) {
                "النقل الذاتي متاح الآن إذا قمت بتغيير السيارة أو الشاشة."
            } else {
                "النقل الذاتي لشاشة جديدة يتاح كل $TRANSFER_COOLDOWN_DAYS يوماً (المتبقي: ${gateState.remainingCooldownDays} يوم)."
            }
            Text(
                text = transferHint,
                style = MaterialTheme.typography.labelMedium,
                color = accent.primary
            )

            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CockpitOutline),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "تسجيل الخروج", tint = textColors.secondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("تسجيل الخروج من الحساب", color = textColors.primary)
            }
        }
    }
}

@Composable
fun AdminLicenseManagerCard(
    cardGlassColor: Color,
    gateState: CloudGateUiState,
    generatedCodes: List<String>,
    codesState: CloudUiState<List<CloudActivationCode>>,
    licensesState: CloudUiState<List<CloudDeviceLicense>>,
    onGenerateCodes: (count: Int, batchTag: String) -> Unit,
    onGrantImmediateTransfer: (targetUid: String) -> Unit,
    onToggleLicenseStatus: (targetUid: String, currentStatus: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!gateState.isOwnerAdmin) return
    val context = LocalContext.current
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    var batchTag by rememberSaveable { mutableStateOf("CT-2026") }

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_license_manager_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = accent.primary)
                Text(
                    text = "لوحة المالك: توليد الأكواد وإدارة العملاء",
                    style = MaterialTheme.typography.titleMedium,
                    color = textColors.heading
                )
            }

            if (gateState.statusBannerAr.isNotBlank()) {
                Text(
                    text = gateState.statusBannerAr,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = StatusOptimal
                )
            }
            if (gateState.errorMessageAr.isNotBlank()) {
                Text(
                    text = gateState.errorMessageAr,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = StatusCritical
                )
            }

            OutlinedTextField(
                value = batchTag,
                onValueChange = { batchTag = it.take(40) },
                singleLine = true,
                label = { Text("وسم الدفعة (اختياري)") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent.primary,
                    unfocusedBorderColor = CockpitOutline,
                    focusedTextColor = textColors.primary,
                    unfocusedTextColor = textColors.primary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1, 5, 20).forEach { count ->
                    Button(
                        onClick = { onGenerateCodes(count, batchTag) },
                        enabled = !gateState.isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.primary,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_generate_${count}_codes_button")
                    ) {
                        Text("+$count كود", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (generatedCodes.isNotEmpty()) {
                Surface(
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.5f)),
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
                            Text("أكواد جاهزة للإرسال:", style = MaterialTheme.typography.labelLarge, color = StatusOptimal)
                            OutlinedButton(
                                onClick = {
                                    copyTextWithToast(
                                        context,
                                        "Activation Codes",
                                        generatedCodes.joinToString("\n"),
                                        "تم نسخ ${generatedCodes.size} كود تفعيل"
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الأكواد", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("نسخ الكل")
                            }
                        }
                        Text(
                            text = generatedCodes.joinToString("\n"),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = textColors.primary
                        )
                    }
                }
            }

            HorizontalDivider(color = CockpitOutline)
            Text("أحدث الأكواد السحابية", style = MaterialTheme.typography.labelLarge, color = textColors.heading)
            when (codesState) {
                is CloudUiState.Loading -> Text("جاري التحميل...", style = MaterialTheme.typography.bodySmall, color = textColors.secondary)
                is CloudUiState.Error -> Text(codesState.message, style = MaterialTheme.typography.bodySmall, color = StatusCritical)
                is CloudUiState.Success -> {
                    val unused = codesState.data.count { it.status == "unused" }
                    val redeemed = codesState.data.count { it.status == "redeemed" }
                    Text(
                        text = "المتاح: $unused • المستخدم: $redeemed (آخر ${codesState.data.size} كود)",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColors.secondary
                    )
                    codesState.data.take(6).forEach { code ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = code.id,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (code.status == "unused") accent.primary else textColors.secondary
                            )
                            Text(
                                text = if (code.status == "unused") "جاهز" else "مستخدم",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (code.status == "unused") StatusOptimal else textColors.secondary
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = CockpitOutline)
            Text("أجهزة العملاء وفك القيد الفوري", style = MaterialTheme.typography.labelLarge, color = textColors.heading)
            when (licensesState) {
                is CloudUiState.Loading -> Text("جاري التحميل...", style = MaterialTheme.typography.bodySmall, color = textColors.secondary)
                is CloudUiState.Error -> Text(licensesState.message, style = MaterialTheme.typography.bodySmall, color = StatusCritical)
                is CloudUiState.Success -> {
                    licensesState.data.take(8).forEach { lic ->
                        Surface(
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CockpitOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = lic.ownerEmail,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = textColors.primary
                                    )
                                    Text(
                                        text = if (lic.status == "active") "نشط" else "موقوف",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (lic.status == "active") StatusOptimal else StatusCritical
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Devices, contentDescription = null, tint = accent.primary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${lic.boundDeviceId} • نقلات: ${lic.transferCount}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = textColors.secondary
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onGrantImmediateTransfer(lic.userId) },
                                        enabled = !gateState.isBusy && !lic.allowImmediateTransfer,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            if (lic.allowImmediateTransfer) "النقل مفتوح" else "فتح نقل فوري",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onToggleLicenseStatus(lic.userId, lic.status) },
                                        enabled = !gateState.isBusy,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            if (lic.status == "active") "إيقاف" else "تفعيل",
                                            color = if (lic.status == "active") StatusCritical else StatusOptimal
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
}

@Composable
private fun DeviceIdSnippetCard(
    deviceId: String,
    signingPrefix: String = ""
) {
    val context = LocalContext.current
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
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
                    text = "معرّف شاشة السيارة (Device ID)",
                    style = MaterialTheme.typography.labelMedium,
                    color = textColors.secondary
                )
                Text(
                    text = deviceId.ifBlank { "---" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accent.primary
                )
                if (signingPrefix.isNotBlank()) {
                    Text(
                        text = "بصمة التوقيع: $signingPrefix",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = textColors.secondary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = { copyTextWithToast(context, "Device ID", deviceId, "تم نسخ معرّف الجهاز: $deviceId") },
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f)),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ معرّف الجهاز", tint = accent.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("نسخ", color = textColors.primary)
            }
        }
    }
}

@Composable
internal fun OtaLiveDownloadProgressCard(
    downloading: ApkInstallUiState.Downloading,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val rawFraction = downloading.progressFraction
    val animatedProgress by animateFloatAsState(
        targetValue = rawFraction ?: 0f,
        animationSpec = tween(durationMillis = 180),
        label = "ota_download_progress"
    )
    val downloadedMb = downloading.downloadedBytes / (1024f * 1024f)
    val totalMb = if (downloading.totalBytes > 0L) downloading.totalBytes / (1024f * 1024f) else null
    val percentInt = rawFraction?.let { (it * 100f).toInt().coerceIn(0, 100) }
    val etaText = com.example.data.update.formatDownloadEtaAr(downloading.estimatedSecondsRemaining)
    val speedText = if (downloading.speedBytesPerSec > 0L) {
        val mbPerSec = downloading.speedBytesPerSec / (1024f * 1024f)
        if (mbPerSec >= 1f) {
            String.format(Locale.US, "%.1f MB/s", mbPerSec)
        } else {
            String.format(Locale.US, "%d KB/s", (downloading.speedBytesPerSec / 1024L).coerceAtLeast(1L))
        }
    } else {
        ""
    }

    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("lock_screen_ota_progress_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                        text = "جاري تنزيل التحديث المباشر...",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = textColors.heading
                    )
                }
                Text(
                    text = if (percentInt != null) "$percentInt%" else String.format(Locale.US, "%.1f MB", downloadedMb),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = accent.primary
                )
            }

            if (rawFraction != null) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = accent.primary,
                    trackColor = CockpitOutline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            } else {
                LinearProgressIndicator(
                    color = accent.primary,
                    trackColor = CockpitOutline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = etaText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent.primary
                )
                Text(
                    text = buildString {
                        if (totalMb != null) {
                            append(String.format(Locale.US, "%.1f / %.1f MB", downloadedMb, totalMb))
                        } else {
                            append(String.format(Locale.US, "%.1f MB", downloadedMb))
                        }
                        if (speedText.isNotEmpty()) {
                            append(" • ")
                            append(speedText)
                        }
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = textColors.secondary
                )
            }
        }
    }
}

@Composable
private fun OtaUpdateLockScreenButton(
    appUpdateState: UpdateCheckState,
    apkInstallState: ApkInstallUiState,
    onCheckAndInstallUpdate: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    if (apkInstallState is ApkInstallUiState.Downloading) {
        OtaLiveDownloadProgressCard(downloading = apkInstallState)
        return
    }
    val isUpdating = appUpdateState is UpdateCheckState.Checking ||
        apkInstallState is ApkInstallUiState.Installing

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
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accent.primary)
        } else {
            Icon(Icons.Rounded.SystemUpdate, contentDescription = "التحقق من التحديث المباشر", tint = accent.primary, modifier = Modifier.size(18.dp))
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
