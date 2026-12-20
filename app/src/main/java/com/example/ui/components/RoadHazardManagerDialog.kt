package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.hazard.RoadHazardEntity
import com.example.data.hazard.RoadHazardType
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

private enum class HazardFilterGroup(val labelAr: String) {
    ALL("الكل"),
    BUMP_POTHOLE("مطبات وحفر"),
    RADAR("ساهر / رادار"),
    OFFROAD("بر وطرق")
}

@Composable
fun RoadHazardManagerDialog(
    hazards: List<RoadHazardEntity>,
    onQuickSaveNow: () -> Unit,
    onUpdateHazard: (
        existing: RoadHazardEntity,
        newType: RoadHazardType,
        newTitleAr: String,
        bothDirections: Boolean,
        radarSpeedLimitKmh: Int?
    ) -> Unit,
    onDeleteHazard: (String) -> Unit,
    onExportSharePack: () -> Unit,
    onImportPack: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    var activeFilter by remember { mutableStateOf(HazardFilterGroup.ALL) }
    var editingHazard by remember { mutableStateOf<RoadHazardEntity?>(null) }

    val filtered = remember(hazards, activeFilter) {
        when (activeFilter) {
            HazardFilterGroup.ALL -> hazards
            HazardFilterGroup.BUMP_POTHOLE -> hazards.filter {
                it.type == RoadHazardType.SPEED_BUMP || it.type == RoadHazardType.POTHOLE
            }
            HazardFilterGroup.RADAR -> hazards.filter { it.type == RoadHazardType.RADAR }
            HazardFilterGroup.OFFROAD -> hazards.filter {
                it.type in setOf(
                    RoadHazardType.SAND_TRAP,
                    RoadHazardType.CAMELS,
                    RoadHazardType.FLOOD,
                    RoadHazardType.CHECKPOINT,
                    RoadHazardType.STEEP_SLOPE,
                    RoadHazardType.CURVE_DANGER,
                    RoadHazardType.GENERAL_WARNING
                )
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CockpitCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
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
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = StatusCaution
                        )
                        Text(
                            text = "نقاط التحذير الشخصية (${hazards.size})",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = StatusCaution.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StatusCaution.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onDismiss()
                                onQuickSaveNow()
                            }
                            .testTag("hazard_manager_save_current_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddLocationAlt,
                                contentDescription = "حفظ موقعي الحالي",
                                tint = StatusCaution,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "حفظ موقعي",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Export / Share & Import Pack row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = accent.primary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onExportSharePack)
                                .testTag("hazard_manager_export_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "تصدير ومشاركة النقاط",
                                    tint = accent.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تصدير ومشاركة",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CockpitOutline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onImportPack)
                                .testTag("hazard_manager_import_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileDownload,
                                    contentDescription = "استيراد حزمة نقاط",
                                    tint = StatusOptimal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "استيراد حزمة",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Filter chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HazardFilterGroup.entries.forEach { group ->
                            val selected = activeFilter == group
                            Surface(
                                color = if (selected) accent.primary else CockpitCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) accent.primary else CockpitOutline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { activeFilter = group }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = group.labelAr,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) ObsidianBlack else TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        Surface(
                            color = CockpitCardElevated,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CockpitOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = StatusCaution,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = if (hazards.isEmpty()) {
                                        "لا توجد نقاط تحذير محفوظة بعد"
                                    } else {
                                        "لا توجد نقاط مطابقة لهذا التصنيف"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "اضغط زر «نقطة تحذير» في الشاشة الرئيسية أثناء القيادة لحفظ أي مطب أو حفرة أو ساهر فوراً بدون إنترنت.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.id }) { item ->
                                val tint = roadHazardAccentColor(item.type)
                                Surface(
                                    color = CockpitCardElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, tint.copy(alpha = 0.40f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hazard_list_item_${item.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(tint.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = roadHazardIcon(item.type),
                                                contentDescription = item.displayTitleAr,
                                                tint = tint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = item.displayTitleAr,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (item.radarSpeedLimitKmh != null) {
                                                    Surface(
                                                        color = StatusCritical.copy(alpha = 0.22f),
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "${item.radarSpeedLimitKmh}",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFamily = ChakraPetchFontFamily,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = Color(0xFFFCA5A5),
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            val dirText = if (item.bothDirections) "كلا الاتجاهين" else "اتجاه المسار"
                                            val coordText = String.format(Locale.US, "%.4f, %.4f", item.latitude, item.longitude)
                                            Text(
                                                text = "$dirText • $coordText",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.sp
                                                ),
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        IconButton(
                                            onClick = { editingHazard = item },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("hazard_edit_btn_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "تعديل نقطة التحذير",
                                                tint = accent.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onDeleteHazard(item.id) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("hazard_delete_btn_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "حذف نقطة التحذير",
                                                tint = StatusCritical,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("إغلاق", color = accent.primary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val targetEdit = editingHazard
    if (targetEdit != null) {
        EditRoadHazardDialog(
            hazard = targetEdit,
            onSave = { newType, newTitle, bothDirs, radarLimit ->
                onUpdateHazard(targetEdit, newType, newTitle, bothDirs, radarLimit)
                editingHazard = null
            },
            onDismiss = { editingHazard = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditRoadHazardDialog(
    hazard: RoadHazardEntity,
    onSave: (
        newType: RoadHazardType,
        newTitleAr: String,
        bothDirections: Boolean,
        radarSpeedLimitKmh: Int?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    var selectedType by remember(hazard.id) { mutableStateOf(hazard.type) }
    var titleDraft by remember(hazard.id) { mutableStateOf(hazard.displayTitleAr) }
    var bothDirections by remember(hazard.id) { mutableStateOf(hazard.bothDirections) }
    var radarLimit by remember(hazard.id) { mutableStateOf(hazard.radarSpeedLimitKmh) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CockpitCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text("تعديل نقطة التحذير", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it.take(80) },
                        singleLine = true,
                        label = { Text("اسم النقطة") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent.primary,
                            unfocusedBorderColor = CockpitOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "نوع التحذير (بما فيها نقاط البر والخطوط):",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RoadHazardType.entries.forEach { t ->
                            val active = t == selectedType
                            val tint = roadHazardAccentColor(t)
                            Surface(
                                color = if (active) tint.copy(alpha = 0.28f) else CockpitCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, if (active) tint else CockpitOutline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val wasDefaultLabel = titleDraft.trim() == selectedType.labelAr
                                        selectedType = t
                                        if (wasDefaultLabel) {
                                            titleDraft = t.labelAr
                                        }
                                        if (t != RoadHazardType.RADAR) {
                                            radarLimit = null
                                        } else if (radarLimit == null) {
                                            radarLimit = 100
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = roadHazardIcon(t),
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = t.labelAr,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (selectedType == RoadHazardType.RADAR) {
                        Text(
                            text = "حد سرعة الرادار (تنبيه صوتي فقط عند التجاوز):",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        val limits: List<Int?> = listOf(60, 80, 100, 120, 140, null)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            limits.forEach { lim ->
                                val active = radarLimit == lim
                                Surface(
                                    color = if (active) StatusCritical else CockpitCardElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (active) StatusCritical else CockpitOutline),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { radarLimit = lim }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = lim?.let { "$it كم/س" } ?: "بدون حد",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) Color.White else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CockpitOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "التنبيه في كلا الاتجاهين",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "فعّله للشوارع الضيقة والأحياء، وأغلقه للخطوط السريعة المزدوجة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = bothDirections,
                                onCheckedChange = { bothDirections = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBlack,
                                    checkedTrackColor = accent.primary
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSave(selectedType, titleDraft, bothDirections, radarLimit)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = ObsidianBlack
                    )
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ التعديل", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }
}
