package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.advisor.VehicleVinDecoder
import com.example.data.advisor.VinDecodedProfile
import com.example.data.preferences.CockpitSettings
import com.example.data.preferences.VehicleBrand
import com.example.data.preferences.VehicleColorOption
import com.example.data.preferences.VehicleModelSpec
import com.example.data.preferences.VinVehicleMatchResult
import com.example.data.preferences.buildVehicleDisplayName
import com.example.data.preferences.matchVehicleModelFromVin
import com.example.data.preferences.resolveModelsForBrand
import com.example.data.preferences.resolveVehicleModel
import com.example.data.preferences.searchVehicleCatalog
import com.example.data.vehicle.CachedVehiclePackFiles
import com.example.data.vehicle.Vehicle360PackManager
import com.example.data.vehicle.VehiclePackUiState
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VehicleSelectorDialog(
    settings: CockpitSettings,
    packUiState: VehiclePackUiState = VehiclePackUiState.Idle,
    onDownloadVehiclePack: (modelId: String, colorId: String, forceRedownload: Boolean) -> Unit = { _, _, _ -> },
    onEnhanceVehiclePackWithAi: (modelId: String, colorId: String) -> Unit = { _, _ -> },
    onRestoreOriginalPack: (modelId: String, colorId: String) -> Unit = { _, _ -> },
    onDeleteCachedPack: (modelId: String, colorId: String) -> Unit = { _, _ -> },
    onCancelPackTask: () -> Unit = {},
    onClearPackStatus: () -> Unit = {},
    onDecodeVinAndMatch: (rawVin: String, onResult: (VinDecodedProfile, VinVehicleMatchResult?) -> Unit) -> Unit = { _, _ -> },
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
    val packRevision by Vehicle360PackManager.packRevisionFlow.collectAsStateWithLifecycle()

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
    var searchQuery by remember { mutableStateOf("") }
    var showVinInputBox by remember { mutableStateOf(false) }
    var vinInput by remember(settings.vehicleVin) { mutableStateOf(settings.vehicleVin) }
    var isDecodingVin by remember { mutableStateOf(false) }
    var vinLookupFeedback by remember { mutableStateOf<String?>(null) }

    val savedVinMatch = remember(
        settings.vehicleVin,
        settings.vehicleVinMake,
        settings.vehicleVinModel,
        settings.vehicleVinYear
    ) {
        if (settings.vehicleVin.isNotBlank() || settings.vehicleVinMake.isNotBlank()) {
            matchVehicleModelFromVin(
                make = settings.vehicleVinMake,
                model = settings.vehicleVinModel,
                year = settings.vehicleVinYear,
                vin = settings.vehicleVin
            )
        } else {
            null
        }
    }

    val displayedModels = remember(selectedBrand, searchQuery) {
        if (searchQuery.isNotBlank()) {
            searchVehicleCatalog(query = searchQuery, brandFilter = null)
        } else {
            resolveModelsForBrand(selectedBrand)
        }
    }

    val previewDisplayName = remember(selectedModel, selectedVariant, selectedColor) {
        buildVehicleDisplayName(selectedModel, selectedVariant, selectedColor)
    }

    val cachedPack = remember(selectedModel.id, selectedColor.id, packRevision) {
        Vehicle360PackManager.resolveCachedPack(context, selectedModel.id, selectedColor.id)
    }
    val cachedSizeKb = remember(selectedModel.id, selectedColor.id, packRevision) {
        Vehicle360PackManager.getCachedPackSizeKb(context, selectedModel.id, selectedColor.id)
    }
    val isOfflineReady = remember(selectedModel, selectedColor, cachedPack) {
        cachedPack != null || (selectedModel.isBundledOffline && selectedColor.isBundledCoreColor)
    }
    val isWorkingOnSelected = packUiState is VehiclePackUiState.Working &&
        packUiState.modelId == selectedModel.id &&
        packUiState.colorId == selectedColor.id
    val isAnyTaskWorking = packUiState is VehiclePackUiState.Working

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                val isWideDialog = maxWidth >= 600.dp

                Surface(
                    color = CockpitCard,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.65f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isWideDialog) 860.dp else 480.dp)
                        .heightIn(max = 620.dp)
                        .testTag("vehicle_selector_dialog")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(accent.primarySoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        tint = accent.primary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "معرض السيارات 360° • تحميل حسب الطلب",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "7 شركات عالمية • تعرّف برقم الشاصي • تحسين الدقة بالذكاء الاصطناعي",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showVinInputBox = !showVinInputBox }
                                        .testTag("toggle_vin_auto_match_button"),
                                    color = if (showVinInputBox) accent.primary.copy(alpha = 0.22f) else CockpitCardElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (showVinInputBox) accent.primary else CockpitOutline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.QrCodeScanner,
                                            contentDescription = "التعرف برقم الشاصي",
                                            tint = accent.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "رقم الشاصي",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .size(48.dp)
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
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // VIN Auto-Match Banner / Inline VIN Entry
                        AnimatedVisibility(visible = showVinInputBox || (savedVinMatch != null && savedVinMatch.model.id != selectedModel.id)) {
                            VinQuickMatchCard(
                                savedVinMatch = savedVinMatch,
                                showInputBox = showVinInputBox,
                                vinInput = vinInput,
                                isDecoding = isDecodingVin,
                                feedbackText = vinLookupFeedback,
                                accentColor = accent.primary,
                                onVinInputChange = {
                                    vinInput = VehicleVinDecoder.normalizeVin(it)
                                    vinLookupFeedback = null
                                },
                                onApplyMatchedModel = { matchedModel ->
                                    selectedBrand = matchedModel.brand
                                    selectedModel = matchedModel
                                    selectedVariant = matchedModel.variantsAr.firstOrNull().orEmpty()
                                    selectedColor = matchedModel.nativeColor
                                    searchQuery = ""
                                    onClearPackStatus()
                                    val offline = Vehicle360PackManager.isPackAvailableOffline(
                                        context,
                                        matchedModel,
                                        matchedModel.nativeColor
                                    )
                                    if (!offline) {
                                        onDownloadVehiclePack(matchedModel.id, matchedModel.nativeColor.id, false)
                                    }
                                },
                                onDecodeNow = {
                                    if (!VehicleVinDecoder.isValidVinFormat(vinInput)) {
                                        vinLookupFeedback = "أدخل رقم شاصي صحيح مكوّن من 17 حرفاً ورقماً (بدون I أو O أو Q)."
                                    } else {
                                        isDecodingVin = true
                                        vinLookupFeedback = null
                                        onDecodeVinAndMatch(vinInput) { decoded, match ->
                                            isDecodingVin = false
                                            if (match != null) {
                                                selectedBrand = match.model.brand
                                                selectedModel = match.model
                                                selectedVariant = match.model.variantsAr.firstOrNull().orEmpty()
                                                selectedColor = match.model.nativeColor
                                                searchQuery = ""
                                                vinLookupFeedback = "${match.confidenceAr}: ${match.model.shortTitleAr}"
                                                val offline = Vehicle360PackManager.isPackAvailableOffline(
                                                    context,
                                                    match.model,
                                                    match.model.nativeColor
                                                )
                                                if (!offline) {
                                                    onDownloadVehiclePack(match.model.id, match.model.nativeColor.id, false)
                                                }
                                            } else {
                                                val summary = decoded.displaySummaryAr.ifBlank { decoded.vin }
                                                vinLookupFeedback = "تم حفظ الشاصي ($summary). اختر أقرب موديل من القائمة لتحميله."
                                            }
                                        }
                                    }
                                }
                            )
                        }

                        // Content Body
                        if (isWideDialog) {
                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    VehiclePreviewStageBox(
                                        brand = selectedBrand,
                                        model = selectedModel,
                                        color = selectedColor,
                                        displayName = previewDisplayName,
                                        cachedPack = cachedPack,
                                        isOfflineReady = isOfflineReady,
                                        yawDeg = settings.carYawDeg,
                                        pitchDeg = settings.carPitchDeg,
                                        accentColor = accent.primary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(225.dp)
                                    )
                                    VehiclePackActionPanel(
                                        model = selectedModel,
                                        color = selectedColor,
                                        cachedPack = cachedPack,
                                        cachedSizeKb = cachedSizeKb,
                                        isOfflineReady = isOfflineReady,
                                        packUiState = packUiState,
                                        accentColor = accent.primary,
                                        onDownload = {
                                            onDownloadVehiclePack(selectedModel.id, selectedColor.id, false)
                                        },
                                        onEnhanceWithAi = {
                                            onEnhanceVehiclePackWithAi(selectedModel.id, selectedColor.id)
                                        },
                                        onRestoreOriginal = {
                                            onRestoreOriginalPack(selectedModel.id, selectedColor.id)
                                        },
                                        onDeleteCache = {
                                            onDeleteCachedPack(selectedModel.id, selectedColor.id)
                                        },
                                        onCancelTask = onCancelPackTask
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1.22f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VehicleSelectorStepsColumn(
                                        selectedBrand = selectedBrand,
                                        displayedModels = displayedModels,
                                        selectedModelId = selectedModel.id,
                                        selectedVariant = selectedVariant,
                                        variants = selectedModel.variantsAr,
                                        selectedColor = selectedColor,
                                        searchQuery = searchQuery,
                                        packRevision = packRevision,
                                        accentColor = accent.primary,
                                        onSearchQueryChange = { searchQuery = it },
                                        onSelectBrand = { nextBrand ->
                                            selectedBrand = nextBrand
                                            searchQuery = ""
                                            val brandModels = resolveModelsForBrand(nextBrand)
                                            val nextModel = brandModels.first()
                                            selectedModel = nextModel
                                            selectedVariant = nextModel.variantsAr.firstOrNull().orEmpty()
                                            selectedColor = nextModel.nativeColor
                                            onClearPackStatus()
                                        },
                                        onSelectModel = { nextModel ->
                                            selectedBrand = nextModel.brand
                                            selectedModel = nextModel
                                            selectedVariant = nextModel.variantsAr.firstOrNull().orEmpty()
                                            selectedColor = nextModel.nativeColor
                                            onClearPackStatus()
                                        },
                                        onSelectVariant = { selectedVariant = it },
                                        onSelectColor = {
                                            selectedColor = it
                                            onClearPackStatus()
                                        }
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
                                    model = selectedModel,
                                    color = selectedColor,
                                    displayName = previewDisplayName,
                                    cachedPack = cachedPack,
                                    isOfflineReady = isOfflineReady,
                                    yawDeg = settings.carYawDeg,
                                    pitchDeg = settings.carPitchDeg,
                                    accentColor = accent.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(178.dp)
                                )
                                VehiclePackActionPanel(
                                    model = selectedModel,
                                    color = selectedColor,
                                    cachedPack = cachedPack,
                                    cachedSizeKb = cachedSizeKb,
                                    isOfflineReady = isOfflineReady,
                                    packUiState = packUiState,
                                    accentColor = accent.primary,
                                    onDownload = {
                                        onDownloadVehiclePack(selectedModel.id, selectedColor.id, false)
                                    },
                                    onEnhanceWithAi = {
                                        onEnhanceVehiclePackWithAi(selectedModel.id, selectedColor.id)
                                    },
                                    onRestoreOriginal = {
                                        onRestoreOriginalPack(selectedModel.id, selectedColor.id)
                                    },
                                    onDeleteCache = {
                                        onDeleteCachedPack(selectedModel.id, selectedColor.id)
                                    },
                                    onCancelTask = onCancelPackTask
                                )
                                VehicleSelectorStepsColumn(
                                    selectedBrand = selectedBrand,
                                    displayedModels = displayedModels,
                                    selectedModelId = selectedModel.id,
                                    selectedVariant = selectedVariant,
                                    variants = selectedModel.variantsAr,
                                    selectedColor = selectedColor,
                                    searchQuery = searchQuery,
                                    packRevision = packRevision,
                                    accentColor = accent.primary,
                                    onSearchQueryChange = { searchQuery = it },
                                    onSelectBrand = { nextBrand ->
                                        selectedBrand = nextBrand
                                        searchQuery = ""
                                        val brandModels = resolveModelsForBrand(nextBrand)
                                        val nextModel = brandModels.first()
                                        selectedModel = nextModel
                                        selectedVariant = nextModel.variantsAr.firstOrNull().orEmpty()
                                        selectedColor = nextModel.nativeColor
                                        onClearPackStatus()
                                    },
                                    onSelectModel = { nextModel ->
                                        selectedBrand = nextModel.brand
                                        selectedModel = nextModel
                                        selectedVariant = nextModel.variantsAr.firstOrNull().orEmpty()
                                        selectedColor = nextModel.nativeColor
                                        onClearPackStatus()
                                    },
                                    onSelectVariant = { selectedVariant = it },
                                    onSelectColor = {
                                        selectedColor = it
                                        onClearPackStatus()
                                    }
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
                                    .weight(0.72f)
                                    .heightIn(min = 48.dp)
                                    .testTag("cancel_vehicle_selection_button")
                            ) {
                                Text("إغلاق", color = TextSecondary, fontWeight = FontWeight.Bold)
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
                                    if (!isOfflineReady && !isAnyTaskWorking) {
                                        // Start background on-demand 360° pack download automatically when applying
                                        onDownloadVehiclePack(selectedModel.id, selectedColor.id, false)
                                        Toast.makeText(
                                            context,
                                            "تم اعتماد $previewDisplayName — جاري تحميل مجسم 360° في الخلفية...",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "تم اعتماد $previewDisplayName (${selectedColor.labelAr}) ✓",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    onDismiss()
                                },
                                enabled = !isWorkingOnSelected,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.primary,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.48f)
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
                                    text = if (isOfflineReady) {
                                        "اعتماد وتطبيق على الشاشة"
                                    } else {
                                        "اعتماد وتحميل مجسم 360°"
                                    },
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
private fun VinQuickMatchCard(
    savedVinMatch: VinVehicleMatchResult?,
    showInputBox: Boolean,
    vinInput: String,
    isDecoding: Boolean,
    feedbackText: String?,
    accentColor: Color,
    onVinInputChange: (String) -> Unit,
    onApplyMatchedModel: (VehicleModelSpec) -> Unit,
    onDecodeNow: () -> Unit
) {
    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vin_quick_match_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (savedVinMatch != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${savedVinMatch.confidenceAr}: ${savedVinMatch.model.shortTitleAr}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = StatusOptimal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "من الشاصي المحفوظ (${savedVinMatch.decodedLabelAr})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onApplyMatchedModel(savedVinMatch.model) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusOptimal,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("apply_vin_suggested_vehicle_button")
                    ) {
                        Text(
                            text = "اختيار وتجهيز",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }
            }

            if (showInputBox) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = vinInput,
                        onValueChange = onVinInputChange,
                        singleLine = true,
                        placeholder = {
                            Text(
                                "أدخل رقم الشاصي VIN (17 حرف ورقم)",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = CockpitOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vehicle_selector_vin_input")
                    )
                    Button(
                        onClick = onDecodeNow,
                        enabled = !isDecoding && vinInput.length >= 17,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("decode_vin_match_button")
                    ) {
                        if (isDecoding) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ObsidianBlack
                            )
                        } else {
                            Text(
                                text = "تعرّف تلقائي",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }
                }
                if (!feedbackText.isNullOrBlank()) {
                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun VehiclePreviewStageBox(
    brand: VehicleBrand,
    model: VehicleModelSpec,
    color: VehicleColorOption,
    displayName: String,
    cachedPack: CachedVehiclePackFiles?,
    isOfflineReady: Boolean,
    yawDeg: Float,
    pitchDeg: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianBlack.copy(alpha = 0.78f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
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
                vehicleModelId = model.id,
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
                    .size(width = 92.dp, height = 22.dp)
            )

            // Status Pill (Bundled / Cached / AI-Enhanced / Needs On-Demand Download)
            val badgeText = when {
                cachedPack?.isAiEnhanced == true -> "محسّن بالذكاء ✨"
                cachedPack != null -> "محمّل أوفلاين ✓"
                isOfflineReady -> "مدمج أوفلاين ✓"
                else -> "بانتظار تحميل 360° ⬇"
            }
            val badgeColor = when {
                cachedPack?.isAiEnhanced == true -> accentColor
                isOfflineReady -> StatusOptimal
                else -> StatusCaution
            }
            Surface(
                color = CockpitCardElevated.copy(alpha = 0.92f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }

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
private fun VehiclePackActionPanel(
    model: VehicleModelSpec,
    color: VehicleColorOption,
    cachedPack: CachedVehiclePackFiles?,
    cachedSizeKb: Int,
    isOfflineReady: Boolean,
    packUiState: VehiclePackUiState,
    accentColor: Color,
    onDownload: () -> Unit,
    onEnhanceWithAi: () -> Unit,
    onRestoreOriginal: () -> Unit,
    onDeleteCache: () -> Unit,
    onCancelTask: () -> Unit
) {
    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CockpitOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vehicle_pack_action_panel")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (packUiState) {
                is VehiclePackUiState.Working -> {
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
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.2.dp,
                                color = accentColor
                            )
                            Text(
                                text = packUiState.statusAr,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = onCancelTask,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cancel_vehicle_pack_task_button")
                        ) {
                            Text("إلغاء", color = StatusCritical, fontWeight = FontWeight.Bold)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { packUiState.progress.coerceAtLeast(0.08f) },
                        color = accentColor,
                        trackColor = CockpitCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Text(
                        text = if (packUiState.isAiTask) {
                            "يتم تجهيز 5 زوايا متناسقة ومحاذاة الكفرات تلقائياً (قد يستغرق 1-2 دقيقة مرة واحدة فقط ثم يعمل أوفلاين للأبد)."
                        } else {
                            "جاري تحميل الحزمة ومحاذاة الزوايا مجاناً للعمل بدون إنترنت..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                is VehiclePackUiState.Error -> {
                    if (packUiState.modelId == model.id && packUiState.colorId == color.id) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = StatusCritical,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = packUiState.messageAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusCritical,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is VehiclePackUiState.Success -> {
                    if (packUiState.modelId == model.id && packUiState.colorId == color.id) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadDone,
                                contentDescription = null,
                                tint = StatusOptimal,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = packUiState.messageAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = StatusOptimal
                            )
                        }
                    }
                }

                VehiclePackUiState.Idle -> Unit
            }

            if (packUiState !is VehiclePackUiState.Working) {
                if (!isOfflineReady) {
                    Button(
                        onClick = onDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("download_vehicle_360_pack_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تحميل مجسم 360° لهذه السيارة (${color.labelAr})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                    Text(
                        text = "يُحمّل مرة واحدة فقط ويُحفظ محلياً (مع محاذاة تلقائية للكفرات) لتبقى مساحة التطبيق خفيفة.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEnhanceWithAi,
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ai_enhance_vehicle_pack_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "تحسين الدقة والجنوط ✨",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (cachedPack?.isAiEnhanced == true || cachedPack?.hasOriginalBackup == true) {
                            OutlinedButton(
                                onClick = onRestoreOriginal,
                                border = BorderStroke(1.dp, StatusCaution.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("restore_original_vehicle_pack_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = "استعادة الأصلية",
                                    tint = StatusCaution,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "الأصلية",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StatusCaution
                                )
                            }
                        }

                        if (cachedPack != null) {
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onDeleteCache)
                                    .testTag("delete_cached_vehicle_pack_button"),
                                color = CockpitCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CockpitOutline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "حذف الحزمة المحمّلة (${cachedSizeKb} ك.ب)",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = if (cachedPack != null) {
                            "محفوظة محلياً (${cachedSizeKb} ك.ب) • يمكنك تحسين التشويه والجنوط بالذكاء الاصطناعي مع إمكانية الاستعادة."
                        } else {
                            "مدمجة أوفلاين جاهزة • يمكنك الضغط على «تحسين الدقة والجنوط ✨» في أي وقت."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleSelectorStepsColumn(
    selectedBrand: VehicleBrand,
    displayedModels: List<VehicleModelSpec>,
    selectedModelId: String,
    selectedVariant: String,
    variants: List<String>,
    selectedColor: VehicleColorOption,
    searchQuery: String,
    packRevision: Int,
    accentColor: Color,
    onSearchQueryChange: (String) -> Unit,
    onSelectBrand: (VehicleBrand) -> Unit,
    onSelectModel: (VehicleModelSpec) -> Unit,
    onSelectVariant: (String) -> Unit,
    onSelectColor: (VehicleColorOption) -> Unit
) {
    val context = LocalContext.current

    // Quick Search across all 7 brands
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        singleLine = true,
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSearchQueryChange("") },
                    color = Color.Transparent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "مسح البحث",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        },
        placeholder = {
            Text(
                text = "ابحث عن أي سيارة (مثلاً: لاندكروزر، باترول، سوناتا، تانك، أكورد...)",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accentColor,
            unfocusedBorderColor = CockpitOutline,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vehicle_catalog_search_input")
    )

    // 1. Company / Brand (7 Major Brands)
    Text(
        text = "1. اختر الشركة (${VehicleBrand.entries.size} شركات):",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = accentColor
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VehicleBrand.entries.forEach { brand ->
            val selected = brand == selectedBrand && searchQuery.isBlank()
            Surface(
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectBrand(brand) }
                    .testTag("brand_option_${brand.id}"),
                color = if (selected) accentColor.copy(alpha = 0.20f) else CockpitCardElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (selected) 1.8.dp else 1.dp,
                    color = if (selected) accentColor else CockpitOutline
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = brand.logoRes),
                        contentDescription = brand.nameEn,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(width = 62.dp, height = 20.dp)
                    )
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
    Text(
        text = if (searchQuery.isNotBlank()) {
            "2. نتائج البحث (${displayedModels.size}):"
        } else {
            "2. اختر موديل السيارة (${displayedModels.size}):"
        },
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = accentColor
    )
    if (displayedModels.isEmpty()) {
        Surface(
            color = CockpitCardElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CockpitOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "لا توجد نتائج مطابقة للبحث. جرّب كتابة اسم الشركة أو الموديل بالعربي أو الإنجليزي.",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier.padding(12.dp)
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            displayedModels.forEach { model ->
                val selected = model.id == selectedModelId
                val modelReadyOffline = remember(model.id, selectedColor.id, packRevision) {
                    Vehicle360PackManager.isPackAvailableOffline(context, model, model.nativeColor)
                }
                val isCachedOnDisk = remember(model.id, packRevision) {
                    VehicleColorOption.entries.any { c ->
                        Vehicle360PackManager.resolveCachedPack(context, model.id, c.id) != null
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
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
                                color = if (selected) accentColor else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = model.subtitleAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val tagColor = when {
                                model.isBundledOffline || isCachedOnDisk || modelReadyOffline -> StatusOptimal
                                else -> StatusCaution
                            }
                            val tagLabel = when {
                                isCachedOnDisk -> "محمّل ✓"
                                model.isBundledOffline -> "مدمج ✓"
                                else -> "360° ⬇"
                            }
                            Surface(
                                color = tagColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.8.dp, tagColor.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = tagLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp
                                    ),
                                    color = tagColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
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
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 3. Variant / Trim
    Text(
        text = "3. اختر الفئة / النوع:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = accentColor
    )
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
                    .heightIn(min = 48.dp)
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

    // 4. Expanded 7 Paint Colors
    Text(
        text = "4. اختر لون السيارة:",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = accentColor
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VehicleColorOption.entries.forEach { colorOpt ->
            val selected = colorOpt == selectedColor
            Surface(
                modifier = Modifier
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
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = Color(colorOpt.swatchArgb),
                        shape = CircleShape,
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)),
                        modifier = Modifier.size(18.dp)
                    ) {}
                    Text(
                        text = colorOpt.labelAr,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) accentColor else TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
