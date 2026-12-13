package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.preferences.CockpitSettings
import com.example.data.preferences.VehicleBrand
import com.example.data.preferences.VehicleColorOption
import com.example.data.preferences.buildVehicleDisplayName
import com.example.data.preferences.resolveModelsForBrand
import com.example.data.preferences.resolveVehicleModel
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VehicleSelectorDialog(
    settings: CockpitSettings,
    onConfirmSelection: (
        brandId: String,
        modelId: String,
        variantAr: String,
        colorId: String,
        displayName: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val context = LocalContext.current

    var selectedBrand by remember(settings.selectedVehicleBrandId) {
        mutableStateOf(VehicleBrand.fromId(settings.selectedVehicleBrandId))
    }
    var selectedModel by remember(settings.selectedVehicleModelId) {
        mutableStateOf(resolveVehicleModel(settings.selectedVehicleModelId))
    }
    var selectedVariant by remember(settings.selectedVehicleVariantAr, selectedModel.id) {
        mutableStateOf(
            settings.selectedVehicleVariantAr.takeIf { it in selectedModel.variantsAr }
                ?: selectedModel.variantsAr.firstOrNull().orEmpty()
        )
    }
    var selectedColor by remember(settings.selectedVehicleColorId) {
        mutableStateOf(VehicleColorOption.fromId(settings.selectedVehicleColorId))
    }

    val modelsUnderBrand = remember(selectedBrand) { resolveModelsForBrand(selectedBrand) }
    val previewDisplayName = remember(selectedModel, selectedVariant, selectedColor) {
        buildVehicleDisplayName(selectedModel, selectedVariant, selectedColor)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val isWideDialog = maxWidth >= 560.dp

                Surface(
                    color = CockpitCard,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.65f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isWideDialog) 760.dp else 460.dp)
                        .heightIn(max = 560.dp)
                        .testTag("vehicle_selector_dialog")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header Row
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
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(accent.primarySoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        tint = accent.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "اختيار السيارة والشركة واللون",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "اختر الشركة ← الموديل ← النوع ← اللون بمعاينة فورية",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDismiss)
                                    .testTag("close_vehicle_selector_button"),
                                color = CockpitCardElevated,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, CockpitOutline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "إغلاق",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Content Body: Side-by-side on horizontal head units, stacked on vertical phones
                        if (isWideDialog) {
                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                VehiclePreviewStageBox(
                                    brand = selectedBrand,
                                    modelId = selectedModel.id,
                                    color = selectedColor,
                                    displayName = previewDisplayName,
                                    yawDeg = settings.carYawDeg,
                                    pitchDeg = settings.carPitchDeg,
                                    accentColor = accent.primary,
                                    modifier = Modifier
                                        .weight(0.92f)
                                        .height(280.dp)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VehicleSelectorStepsColumn(
                                        selectedBrand = selectedBrand,
                                        modelsUnderBrand = modelsUnderBrand,
                                        selectedModelId = selectedModel.id,
                                        selectedVariant = selectedVariant,
                                        variants = selectedModel.variantsAr,
                                        selectedColor = selectedColor,
                                        accentColor = accent.primary,
                                        onSelectBrand = { nextBrand ->
                                            selectedBrand = nextBrand
                                            val brandModels = resolveModelsForBrand(nextBrand)
                                            val nextModel = brandModels.first()
                                            selectedModel = nextModel
                                            selectedVariant = nextModel.variantsAr.firstOrNull().orEmpty()
                                            selectedColor = nextModel.nativeColor
                                        },
                                        onSelectModel = { nextModel ->
                                            selectedModel = nextModel
                                            selectedVariant = nextModel.variantsAr.firstOrNull().orEmpty()
                                            selectedColor = nextModel.nativeColor
                                        },
                                        onSelectVariant = { selectedVariant = it },
                                        onSelectColor = { selectedColor = it }
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VehiclePreviewStageBox(
                                    brand = selectedBrand,
                                    modelId = selectedModel.id,
                                    color = selectedColor,
                                    displayName = previewDisplayName,
                                    yawDeg = settings.carYawDeg,
                                    pitchDeg = settings.carPitchDeg,
                                    accentColor = accent.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(172.dp)
                                )
                                VehicleSelectorStepsColumn(
                                    selectedBrand = selectedBrand,
                                    modelsUnderBrand = modelsUnderBrand,
                                    selectedModelId = selectedModel.id,
                                    selectedVariant = selectedVariant,
                                    variants = selectedModel.variantsAr,
                                    selectedColor = selectedColor,
                                    accentColor = accent.primary,
                                    onSelectBrand = { nextBrand ->
                                        selectedBrand = nextBrand
                                        val brandModels = resolveModelsForBrand(nextBrand)
                                        val nextModel = brandModels.first()
                                        selectedModel = nextModel
                                        selectedVariant = nextModel.variantsAr.firstOrNull().orEmpty()
                                        selectedColor = nextModel.nativeColor
                                    },
                                    onSelectModel = { nextModel ->
                                        selectedModel = nextModel
                                        selectedVariant = nextModel.variantsAr.firstOrNull().orEmpty()
                                        selectedColor = nextModel.nativeColor
                                    },
                                    onSelectVariant = { selectedVariant = it },
                                    onSelectColor = { selectedColor = it }
                                )
                            }
                        }

                        // Action Footer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, CockpitOutline),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.75f)
                                    .heightIn(min = 48.dp)
                                    .testTag("cancel_vehicle_selection_button")
                            ) {
                                Text("إلغاء", color = TextSecondary, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    onConfirmSelection(
                                        selectedBrand.id,
                                        selectedModel.id,
                                        selectedVariant,
                                        selectedColor.id,
                                        previewDisplayName
                                    )
                                    Toast.makeText(
                                        context,
                                        "تم اعتماد $previewDisplayName (${selectedColor.labelAr}) ✓",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.primary,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.45f)
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_vehicle_selection_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "اعتماد وتطبيق على الشاشة",
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehiclePreviewStageBox(
    brand: VehicleBrand,
    modelId: String,
    color: VehicleColorOption,
    displayName: String,
    yawDeg: Float,
    pitchDeg: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianBlack.copy(alpha = 0.74f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.40f)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.16f),
                            ObsidianBlack
                        )
                    )
                )
        ) {
            Interactive3DHavalCarView(
                yawDeg = yawDeg,
                pitchDeg = pitchDeg,
                accentColor = accentColor,
                contentDescription = displayName,
                vehicleModelId = modelId,
                vehicleColorId = color.id,
                enableDragRotation = true,
                showTurntableRing = true,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 28.dp, bottom = 32.dp, start = 8.dp, end = 8.dp)
            )

            Image(
                painter = painterResource(id = brand.logoRes),
                contentDescription = brand.nameEn,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .size(width = 88.dp, height = 20.dp)
            )

            Surface(
                color = CockpitCardElevated.copy(alpha = 0.90f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp, start = 8.dp, end = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(Color(color.swatchArgb))
                    )
                    Text(
                        text = "$displayName • ${color.labelAr}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleSelectorStepsColumn(
    selectedBrand: VehicleBrand,
    modelsUnderBrand: List<com.example.data.preferences.VehicleModelSpec>,
    selectedModelId: String,
    selectedVariant: String,
    variants: List<String>,
    selectedColor: VehicleColorOption,
    accentColor: Color,
    onSelectBrand: (VehicleBrand) -> Unit,
    onSelectModel: (com.example.data.preferences.VehicleModelSpec) -> Unit,
    onSelectVariant: (String) -> Unit,
    onSelectColor: (VehicleColorOption) -> Unit
) {
    // 1. Company / Brand
    Text("1. اختر نوع الشركة:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accentColor)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VehicleBrand.entries.forEach { brand ->
            val selected = brand == selectedBrand
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectBrand(brand) }
                    .testTag("brand_option_${brand.id}"),
                color = if (selected) accentColor.copy(alpha = 0.18f) else CockpitCardElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (selected) 1.8.dp else 1.dp,
                    color = if (selected) accentColor else CockpitOutline
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = brand.logoRes),
                        contentDescription = brand.nameEn,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(width = 76.dp, height = 20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = brand.nameAr,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) accentColor else TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // 2. Model
    Text("2. اختر موديل السيارة:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accentColor)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        modelsUnderBrand.forEach { model ->
            val selected = model.id == selectedModelId
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectModel(model) }
                    .testTag("model_option_${model.id}"),
                color = if (selected) accentColor.copy(alpha = 0.16f) else CockpitCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (selected) 1.6.dp else 1.dp,
                    color = if (selected) accentColor else CockpitOutline
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = model.shortTitleAr,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (selected) accentColor else TextPrimary
                        )
                        Text(
                            text = model.subtitleAr,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextSecondary
                        )
                    }
                    Surface(
                        color = if (selected) accentColor else CockpitCard,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = model.modelYearLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (selected) ObsidianBlack else TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }

    // 3. Variant / Type
    Text("3. اختر النوع / الفئة:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accentColor)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        variants.forEach { variant ->
            val selected = variant == selectedVariant
            Surface(
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectVariant(variant) }
                    .testTag("variant_option_$variant"),
                color = if (selected) accentColor else CockpitCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (selected) accentColor else CockpitOutline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = if (selected) ObsidianBlack else accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = variant,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) ObsidianBlack else TextPrimary
                    )
                }
            }
        }
    }

    // 4. Primary Car Colors: Black, White, Grey
    Text("4. اختر لون السيارة:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accentColor)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VehicleColorOption.entries.forEach { colorOpt ->
            val selected = colorOpt == selectedColor
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectColor(colorOpt) }
                    .testTag("car_color_option_${colorOpt.id}"),
                color = if (selected) accentColor.copy(alpha = 0.20f) else CockpitCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (selected) 1.8.dp else 1.dp,
                    color = if (selected) accentColor else CockpitOutline
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        color = Color(colorOpt.swatchArgb),
                        shape = CircleShape,
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)),
                        modifier = Modifier.size(18.dp)
                    ) {}
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = colorOpt.labelAr,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) accentColor else TextPrimary
                    )
                }
            }
        }
    }
}
