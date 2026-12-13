package com.example.ui.components

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.preferences.CockpitSettings
import com.example.data.telemetry.ObdAdapterType
import com.example.data.telemetry.ObdConnectionStatus
import com.example.data.telemetry.ObdDeviceCandidate
import com.example.data.telemetry.ObdLiveSnapshot
import com.example.data.telemetry.isLikelyObdDeviceName
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextSecondary

@Composable
fun Obd2ConnectionCard(
    settings: CockpitSettings,
    obdSnapshot: ObdLiveSnapshot,
    onToggleAutoConnect: (Boolean) -> Unit,
    onSelectAdapterType: (ObdAdapterType) -> Unit,
    onOpenDevicePicker: () -> Unit,
    onAutoConnectNow: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current

    val statusColor = when (obdSnapshot.status) {
        ObdConnectionStatus.CONNECTED -> StatusOptimal
        ObdConnectionStatus.CONNECTING, ObdConnectionStatus.SCANNING -> accent.primary
        ObdConnectionStatus.ERROR -> StatusCaution
        ObdConnectionStatus.DISCONNECTED -> textColors.secondary
    }

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            1.dp,
            if (obdSnapshot.isConnected) StatusOptimal.copy(alpha = 0.65f) else accent.primary.copy(alpha = 0.42f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("obd2_connection_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Column {
                        Text(
                            text = "اتصال كمبيوتر السيارة (OBD-II) — هافال H9",
                            style = MaterialTheme.typography.titleMedium,
                            color = textColors.heading
                        )
                        Text(
                            text = obdSnapshot.lastErrorAr ?: obdSnapshot.status.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            Toast.makeText(context, "تم حفظ إعدادات OBD-II ✓", Toast.LENGTH_SHORT).show()
                        }
                        .testTag("save_obd_settings_button"),
                    color = accent.primary,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = "حفظ", tint = ObsidianBlack, modifier = Modifier.size(16.dp))
                        Text("حفظ", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ObsidianBlack)
                    }
                }
            }

            // Live signals pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ObdLiveSignalChip("المحرك", obdSnapshot.hasFreshEngineTemp, accent.primary)
                ObdLiveSignalChip("القير", obdSnapshot.hasFreshGearboxTemp, accent.primary)
                ObdLiveSignalChip("الإطارات", obdSnapshot.hasFreshTpms, accent.primary)
                ObdLiveSignalChip("البطارية / RPM", obdSnapshot.isConnected && obdSnapshot.rpm != null, accent.primary)
            }

            if (!obdSnapshot.isConnected) {
                Text(
                    text = "يعمل التطبيق بشكل طبيعي تماماً بدون قطعة. عند تركيب قطعة OBD-II سيتصل تلقائياً لقراءة حرارة المحرك والقير والإطارات.",
                    style = MaterialTheme.typography.bodySmall,
                    color = textColors.secondary
                )
            } else {
                Text(
                    text = "متصل بـ: ${obdSnapshot.connectedDeviceName ?: "OBD-II"} ${obdSnapshot.chipIdentifier?.let { "• $it" }.orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusOptimal
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("اتصال تلقائي فور تركيب القطعة", style = MaterialTheme.typography.titleSmall, color = textColors.heading)
                    Text("يقرأ تلقائياً بمجرد تشغيل السيارة أو اقتران القطعة", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                }
                Switch(
                    checked = settings.obdAutoConnect,
                    onCheckedChange = onToggleAutoConnect,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianBlack,
                        checkedTrackColor = accent.primary
                    ),
                    modifier = Modifier.testTag("obd_auto_connect_switch")
                )
            }

            Text("نوع قطعة OBD-II المتوافقة:", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ObdAdapterType.entries.forEach { adapterType ->
                    val active = adapterType == settings.obdAdapterType
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectAdapterType(adapterType) }
                            .testTag("obd_type_${adapterType.id}"),
                        color = if (active) accent.primary else CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = adapterType.titleAr,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (active) ObsidianBlack else textColors.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenDevicePicker,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("obd_choose_adapter_button")
                ) {
                    Icon(Icons.Rounded.BluetoothSearching, contentDescription = "اختيار قطعة", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("اختيار قطعة OBD", fontWeight = FontWeight.Bold)
                }

                if (obdSnapshot.isConnected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("obd_disconnect_button")
                    ) {
                        Icon(Icons.Rounded.LinkOff, contentDescription = "قطع الاتصال", tint = StatusCritical, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("قطع الاتصال", color = StatusCritical)
                    }
                } else {
                    OutlinedButton(
                        onClick = onAutoConnectNow,
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("obd_connect_now_button")
                    ) {
                        Icon(Icons.Rounded.Sensors, contentDescription = "اتصال الآن", tint = accent.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اتصال الآن", color = accent.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ObdLiveSignalChip(
    label: String,
    active: Boolean,
    accentColor: Color
) {
    val c = if (active) StatusOptimal else TextSecondary
    Surface(
        color = if (active) StatusOptimal.copy(alpha = 0.14f) else CockpitCardElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (active) StatusOptimal.copy(alpha = 0.65f) else CockpitOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (active) StatusOptimal else accentColor.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (active) "$label مباشر" else "$label (افتراضي)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = c
            )
        }
    }
}

@Composable
fun Obd2DevicePickerDialog(
    settings: CockpitSettings,
    obdSnapshot: ObdLiveSnapshot,
    devices: List<ObdDeviceCandidate>,
    onScanDevices: () -> Unit,
    onSelectDevice: (ObdDeviceCandidate) -> Unit,
    onConnectWifi: (String, Int) -> Unit,
    onSelectAdapterType: (ObdAdapterType) -> Unit,
    onToggleAutoConnect: (Boolean) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val context = LocalContext.current
    var wifiHost by remember(settings.obdWifiHost) { mutableStateOf(settings.obdWifiHost) }
    var wifiPort by remember(settings.obdWifiPort) { mutableStateOf(settings.obdWifiPort.toString()) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CockpitCard,
            titleContentColor = textColors.heading,
            textContentColor = textColors.secondary,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = accent.primary)
                    Text("ربط قطعة OBD-II لكمبيوتر السيارة", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "يدعم ELM327 v1.5 و vLinker و OBDLink و Veepeak BLE وقطع Wi-Fi، ويعمل التطبيق عادي بدون أي قطعة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColors.secondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("اتصال تلقائي عند التركيب", style = MaterialTheme.typography.titleSmall, color = textColors.heading)
                        Switch(
                            checked = settings.obdAutoConnect,
                            onCheckedChange = onToggleAutoConnect,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = accent.primary
                            )
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ObdAdapterType.entries.forEach { adapterType ->
                            val active = adapterType == settings.obdAdapterType
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectAdapterType(adapterType) },
                                color = if (active) accent.primary else CockpitCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (active) accent.primary else CockpitOutline)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(adapterType.titleAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (active) ObsidianBlack else textColors.primary)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onScanDevices,
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = accent.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("بحث عن القطع", color = accent.primary)
                        }
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                } catch (_: Exception) {
                                }
                            },
                            border = BorderStroke(1.dp, CockpitOutline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.SettingsBluetooth, contentDescription = null, tint = textColors.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("البلوتوث", color = textColors.primary)
                        }
                    }

                    if (devices.isEmpty()) {
                        Surface(
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CockpitOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لا توجد أجهزة بلوتوث مقترنة حالياً. تأكد من اقتران قطعة OBD في إعدادات البلوتوث أو اضغط «بحث عن القطع» لأجهزة BLE.",
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.secondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        devices.forEach { dev ->
                            val isSaved = dev.address == settings.obdPreferredDeviceAddress
                            val isConnectedHere = obdSnapshot.isConnected && obdSnapshot.connectedAddress == dev.address
                            val recommended = isLikelyObdDeviceName(dev.name)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectDevice(dev)
                                        Toast.makeText(context, "جاري الاتصال بـ ${dev.name}...", Toast.LENGTH_SHORT).show()
                                    }
                                    .testTag("obd_device_${dev.address}"),
                                color = if (isConnectedHere) StatusOptimal.copy(alpha = 0.16f) else CockpitCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isConnectedHere -> StatusOptimal
                                        isSaved || recommended -> accent.primary
                                        else -> CockpitOutline
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dev.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = textColors.heading
                                        )
                                        Text(
                                            text = "${dev.adapterType.titleAr} • ${dev.address}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textColors.secondary
                                        )
                                    }
                                    Text(
                                        text = when {
                                            isConnectedHere -> "متصل"
                                            recommended -> "قطعة OBD"
                                            else -> "اتصال"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isConnectedHere) StatusOptimal else accent.primary
                                    )
                                }
                            }
                        }
                    }

                    // Wi-Fi OBD quick connect
                    Text("اتصال قطعة OBD Wi-Fi (اختياري):", style = MaterialTheme.typography.labelSmall, color = textColors.secondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = wifiHost,
                            onValueChange = { wifiHost = it },
                            singleLine = true,
                            label = { Text("IP") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.primary,
                                unfocusedBorderColor = CockpitOutline,
                                focusedTextColor = textColors.primary,
                                unfocusedTextColor = textColors.primary
                            ),
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = wifiPort,
                            onValueChange = { if (it.all { ch -> ch.isDigit() }) wifiPort = it },
                            singleLine = true,
                            label = { Text("Port") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent.primary,
                                unfocusedBorderColor = CockpitOutline,
                                focusedTextColor = textColors.primary,
                                unfocusedTextColor = textColors.primary
                            ),
                            modifier = Modifier.weight(0.9f)
                        )
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val portInt = wifiPort.toIntOrNull() ?: 35000
                                    onConnectWifi(wifiHost, portInt)
                                    Toast.makeText(context, "جاري الاتصال عبر Wi-Fi OBD...", Toast.LENGTH_SHORT).show()
                                },
                            color = accent.primarySoft,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent.primary)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Icon(Icons.Rounded.Wifi, contentDescription = "اتصال واي فاي", tint = accent.primary)
                            }
                        }
                    }

                    if (obdSnapshot.isConnected) {
                        OutlinedButton(
                            onClick = onDisconnect,
                            border = BorderStroke(1.dp, StatusCritical),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("قطع الاتصال والعودة للوضع القياسي", color = StatusCritical)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        Toast.makeText(context, "تم حفظ إعدادات القطعة ✓", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "حفظ", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ وإغلاق", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
