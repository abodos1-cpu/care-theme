package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.update.ApkDownloadResult
import com.example.data.update.ApkInstallUiState
import com.example.data.update.AppUpdateChecker
import com.example.data.update.AppUpdateInstaller
import com.example.data.update.UpdateCheckState
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import java.util.Locale

@Composable
fun AppUpdateCard(
    cardGlassColor: Color,
    updateState: UpdateCheckState = UpdateCheckState.Idle,
    installUiState: ApkInstallUiState = ApkInstallUiState.Idle,
    onCheckAndInstallOneTap: () -> Unit = {},
    onCheckOnly: () -> Unit = {},
    onDirectDownloadAndInstall: (String?) -> Unit = {},
    onInstallViaFallback: (ApkDownloadResult.ReadyToInstall) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    val installedSigPrefix = remember(context) { AppUpdateChecker.getInstalledSigningSha256Prefix(context) }
    val hasMatchingSignature = remember(installedSigPrefix) {
        AppUpdateChecker.isMatchingExpectedSignature(installedSigPrefix)
    }

    Surface(
        color = cardGlassColor,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.50f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_update_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = accent.primary
                    )
                    Text(
                        text = "التحديث التلقائي للتطبيق (بدون حذف)",
                        style = MaterialTheme.typography.titleMedium,
                        color = textColors.heading
                    )
                }

                Surface(
                    color = accent.primarySoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accent.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = "يفحص التحديثات الجديدة تلقائياً، ويحمّل حزمة التحديث ويثبّتها مباشرة بضغطة زر واحدة بدون حذف بياناتك أو إعداداتك.",
                style = MaterialTheme.typography.bodyMedium,
                color = textColors.secondary
            )

            Surface(
                color = if (hasMatchingSignature) StatusOptimal.copy(alpha = 0.12f) else StatusCaution.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (hasMatchingSignature) StatusOptimal.copy(alpha = 0.55f) else StatusCaution.copy(alpha = 0.70f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (hasMatchingSignature) {
                        "توقيع الحزمة متطابق (${installedSigPrefix}) — التحديثات القادمة تتثبت مباشرة بدون حذف ✓"
                    } else {
                        "تنبيه تعارض التوقيع (${installedSigPrefix ?: "غير معروف"} ≠ ${AppUpdateChecker.EXPECTED_SIGNING_SHA256_PREFIX}): إذا رفض النظام التحديث بسبب اختلاف التوقيع، احذف النسخة الحالية مرة واحدة وثبّت الجديدة، وبعدها كل التحديثات القادمة ستتثبت تلقائياً بدون حذف."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (hasMatchingSignature) StatusOptimal else StatusCaution,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Update check status banner
            when (val state = updateState) {
                UpdateCheckState.Idle -> Unit

                UpdateCheckState.Checking -> {
                    Surface(
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = accent.primary,
                                strokeWidth = 2.4.dp
                            )
                            Text(
                                text = "جارٍ التحقق من وجود تحديثات جديدة...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColors.primary
                            )
                        }
                    }
                }

                is UpdateCheckState.UpdateAvailable -> {
                    Surface(
                        color = StatusOptimal.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, StatusOptimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_available_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "يتوفر تحديث جديد: v${state.latestVersionName}" +
                                    (state.latestVersionCode?.let { " (#$it)" } ?: ""),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = StatusOptimal
                            )
                            if (state.releaseNotes.isNotBlank()) {
                                Text(
                                    text = state.releaseNotes,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = textColors.primary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = installUiState !is ApkInstallUiState.Downloading) {
                                        onDirectDownloadAndInstall(state.apkDownloadUrl)
                                    }
                                    .testTag("download_update_apk_button"),
                                color = StatusOptimal,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = "تنزيل وتثبيت التحديث الآن",
                                        tint = ObsidianBlack,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "تنزيل وتثبيت التحديث الآن",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ObsidianBlack
                                    )
                                }
                            }
                        }
                    }
                }

                is UpdateCheckState.UpToDate -> {
                    Surface(
                        color = accent.primarySoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_uptodate_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatusOptimal,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "لديك أحدث إصدار متاح (${state.latestTag}).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = textColors.primary
                            )
                        }
                    }
                }

                is UpdateCheckState.NoReleasesYet -> {
                    Surface(
                        color = StatusCaution.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusCaution),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "لا توجد إصدارات منشورة بعد. سيتم تنبيهك تلقائياً فور توفر أي تحديث جديد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = textColors.primary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                is UpdateCheckState.Error -> {
                    Surface(
                        color = StatusCritical.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusCritical),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.messageAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = textColors.primary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // In-app APK download & PackageInstaller feedback panel
            when (val dlState = installUiState) {
                ApkInstallUiState.Idle -> Unit

                is ApkInstallUiState.Downloading -> {
                    val fraction = if (dlState.totalBytes > 0L) {
                        (dlState.downloadedBytes.toFloat() / dlState.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else {
                        null
                    }
                    val downloadedMb = dlState.downloadedBytes / (1024f * 1024f)
                    val totalMb = if (dlState.totalBytes > 0L) dlState.totalBytes / (1024f * 1024f) else null

                    Surface(
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apk_download_progress_panel")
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
                                Text(
                                    text = "جارٍ تنزيل ملف التحديث والتحقق منه...",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = textColors.heading
                                )
                                Text(
                                    text = if (fraction != null && totalMb != null) {
                                        String.format(
                                            Locale.US,
                                            "%d%% (%.1f / %.1f MB)",
                                            (fraction * 100).toInt(),
                                            downloadedMb,
                                            totalMb
                                        )
                                    } else {
                                        String.format(Locale.US, "%.1f MB", downloadedMb)
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = accent.primary
                                )
                            }
                            if (fraction != null) {
                                LinearProgressIndicator(
                                    progress = { fraction },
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
                                    text = com.example.data.update.formatDownloadEtaAr(dlState.estimatedSecondsRemaining),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent.primary
                                )
                                if (dlState.speedBytesPerSec > 0L) {
                                    val mbps = dlState.speedBytesPerSec / (1024f * 1024f)
                                    val speedLabel = if (mbps >= 1f) {
                                        String.format(Locale.US, "%.1f MB/s", mbps)
                                    } else {
                                        String.format(Locale.US, "%d KB/s", (dlState.speedBytesPerSec / 1024L).coerceAtLeast(1L))
                                    }
                                    Text(
                                        text = speedLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = textColors.secondary
                                    )
                                }
                            }
                        }
                    }
                }

                is ApkInstallUiState.NeedsInstallPermission -> {
                    Surface(
                        color = StatusCaution.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, StatusCaution),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apk_install_permission_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "تم تنزيل التحديث بنجاح (v${dlState.readyApk.versionName} #${dlState.readyApk.versionCode}). فعّل إذن (تثبيت التطبيقات غير المعروفة) مرة واحدة أو جرّب المثبّت البديل مباشرة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.primary
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (!AppUpdateInstaller.openUnknownSourcesSettings(context)) {
                                            Toast.makeText(
                                                context,
                                                "تعذر فتح إعدادات التثبيت — جرّب المثبّت البديل أدناه",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                    .testTag("grant_install_permission_button"),
                                color = StatusCaution,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Security,
                                        contentDescription = "فتح إعدادات إذن التثبيت",
                                        tint = ObsidianBlack,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "منح إذن التثبيت من الإعدادات",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ObsidianBlack
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onInstallViaFallback(dlState.readyApk) }
                                    .testTag("fallback_install_from_permission_button"),
                                color = CockpitCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.InstallMobile,
                                        contentDescription = "تثبيت مباشر عبر مثبّت النظام",
                                        tint = accent.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "تثبيت مباشر عبر مثبّت النظام",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = accent.primary
                                    )
                                }
                            }
                        }
                    }
                }

                is ApkInstallUiState.Installing -> {
                    Surface(
                        color = accent.primarySoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = accent.primary,
                                    strokeWidth = 2.4.dp
                                )
                                Text(
                                    text = "تم التحقق من حزمة APK (v${dlState.readyApk.versionName} #${dlState.readyApk.versionCode}) — وافق على نافذة التثبيت الظاهرة...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColors.primary
                                )
                            }
                            if (!dlState.readyApk.isSignatureCompatible) {
                                Text(
                                    text = "ملاحظة: توقيع التحديث (${dlState.readyApk.archiveSigPrefix}) يختلف عن النسخة المثبتة (${dlState.readyApk.installedSigPrefix}).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusCaution
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onInstallViaFallback(dlState.readyApk) },
                                color = CockpitCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CockpitOutline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.InstallMobile,
                                        contentDescription = "فتح بالمثبّت البديل",
                                        tint = accent.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "لم تظهر نافذة التثبيت؟ اضغط لفتح المثبّت البديل",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = textColors.primary
                                    )
                                }
                            }
                        }
                    }
                }

                ApkInstallUiState.Success -> {
                    Surface(
                        color = StatusOptimal.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusOptimal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatusOptimal,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "تم تثبيت التحديث بنجاح ✓",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = StatusOptimal
                            )
                        }
                    }
                }

                is ApkInstallUiState.Failed -> {
                    Surface(
                        color = StatusCritical.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusCritical),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = dlState.messageAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.primary
                            )
                            if (dlState.isSignatureConflict) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { AppUpdateInstaller.requestAppUninstall(context) }
                                        .testTag("uninstall_for_clean_update_button"),
                                    color = StatusCaution,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "حذف النسخة القديمة",
                                            tint = ObsidianBlack,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "حذف النسخة الحالية (لتثبيت الجديدة من التنزيلات)",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = ObsidianBlack
                                        )
                                    }
                                }
                            }
                            if (dlState.readyApk != null) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onInstallViaFallback(dlState.readyApk) },
                                    color = CockpitCardElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.InstallMobile,
                                            contentDescription = "تثبيت بالمثبّت البديل",
                                            tint = accent.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (dlState.isSignatureConflict) {
                                                "محاولة التثبيت بالمثبّت البديل على أي حال"
                                            } else {
                                                "تثبيت عبر مثبّت النظام (FileProvider)"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent.primary
                                        )
                                    }
                                }
                            }
                        }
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
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            enabled = updateState !is UpdateCheckState.Checking &&
                                installUiState !is ApkInstallUiState.Downloading
                        ) {
                            onCheckAndInstallOneTap()
                        }
                        .testTag("direct_apk_download_button"),
                    color = accent.primary,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = "تحديث الآن بضغطة زر",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تحديث الآن بضغطة زر",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = updateState !is UpdateCheckState.Checking) {
                            onCheckOnly()
                        }
                        .testTag("check_updates_button"),
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "التحقق من التحديثات",
                            tint = accent.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "فحص التحديثات",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = textColors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
