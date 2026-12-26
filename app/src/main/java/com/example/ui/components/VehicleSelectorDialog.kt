package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.advisor.activateUserAppCheckDebugToken
import com.example.data.advisor.getFirebaseAppCheckAppsConsoleUrl
import com.example.data.advisor.getOrCreateLocalDeviceDebugToken
import com.example.data.advisor.hasUserActivatedAppCheckDebugToken
import com.example.data.advisor.resetToAutomaticRecaptchaAppCheck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.data.preferences.createDynamicVinVehicleSpec
import com.example.data.preferences.matchVehicleModelFromVin
import com.example.data.preferences.resolveModelsForBrand
import com.example.data.preferences.resolveVehicleModel
import com.example.data.preferences.searchVehicleCatalog
import com.example.data.vehicle.CachedVehiclePackFiles
import com.example.data.vehicle.DeviceAssignedVehicleSpec
import com.example.data.vehicle.Vehicle360PackManager
import com.example.data.vehicle.Vehicle360RequestRecord
import com.example.data.vehicle.VehiclePackUiState
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class SelectorTabMode {
    VIN_STUDIO,
    CATALOG,
    ADMIN_REQUESTS
}

private data class QuickAngleOption(
    val labelAr: String,
    val yawDeg: Float
)

private val QUICK_PREVIEW_ANGLES = listOf(
    QuickAngleOption("أمامي", 0f),
    QuickAngleOption("أمامي مائل", 315f),
    QuickAngleOption("جانب", 90f),
    QuickAngleOption("خلفي مائل", 135f),
    QuickAngleOption("خلفي", 180f)
)

@Composable
fun VehicleSelectorDialog(
    settings: CockpitSettings,
    packUiState: VehiclePackUiState = VehiclePackUiState.Idle,
    autoStartVinPipeline: Boolean = false,
    currentDeviceId: String = "",
    isOwnerAdmin: Boolean = false,
    myVehicleRequests: List<Vehicle360RequestRecord> = emptyList(),
    adminVehicleRequests: List<Vehicle360RequestRecord> = emptyList(),
    isSubmittingVehicleRequest: Boolean = false,
    vehicleRequestFeedbackAr: String? = null,
    onRefreshFreeCatalogIndex: (forceRefresh: Boolean) -> Unit = {},
    onInstallDeviceAssignedVehicle: (
        assignment: DeviceAssignedVehicleSpec,
        onInstalled: (VehicleModelSpec, VehicleColorOption) -> Unit
    ) -> Unit = { _, _ -> },
    onSubmitVehicleRequest: (
        model: VehicleModelSpec,
        color: VehicleColorOption,
        vin: String
    ) -> Unit = { _, _, _ -> },
    onAdminMarkRequestFulfilled: (Vehicle360RequestRecord) -> Unit = {},
    onAdminDeleteRequest: (Vehicle360RequestRecord) -> Unit = {},
    onDownloadVehiclePack: (modelId: String, colorId: String, forceRedownload: Boolean) -> Unit = { _, _, _ -> },
    onDownloadVehiclePackForSpec: (model: VehicleModelSpec, colorId: String, forceRedownload: Boolean) -> Unit = { m, c, f ->
        onDownloadVehiclePack(m.id, c, f)
    },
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
    val catalogReadyModels by Vehicle360PackManager.catalogReadyModelsFlow.collectAsStateWithLifecycle()
    val deviceAssignment by Vehicle360PackManager.deviceAssignmentFlow.collectAsStateWithLifecycle()

    LaunchedEffect(currentDeviceId) {
        onRefreshFreeCatalogIndex(false)
    }

    val savedVinMatch = remember(
        settings.vehicleVin,
        settings.vehicleVinMake,
        settings.vehicleVinModel,
        settings.vehicleVinYear
    ) {
        if (settings.vehicleVin.isNotBlank() || settings.vehicleVinModel.isNotBlank()) {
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

    val shouldOpenVinTabInitially = remember(autoStartVinPipeline, savedVinMatch, settings.vehicleVin, settings.selectedVehicleModelId) {
        autoStartVinPipeline ||
            (savedVinMatch != null && savedVinMatch.model.id != settings.selectedVehicleModelId) ||
            (settings.vehicleVin.isNotBlank() && settings.vehicleVinModel.isBlank())
    }

    var activeTab by remember {
        mutableStateOf(if (shouldOpenVinTabInitially) SelectorTabMode.VIN_STUDIO else SelectorTabMode.CATALOG)
    }

    val initialModel = remember(settings.selectedVehicleModelId, savedVinMatch, shouldOpenVinTabInitially) {
        if (shouldOpenVinTabInitially && savedVinMatch != null) {
            savedVinMatch.model
        } else {
            resolveVehicleModel(settings.selectedVehicleModelId)
        }
    }

    var selectedBrand by remember(initialModel.id) { mutableStateOf(initialModel.brand) }
    var selectedModel by remember(initialModel.id) { mutableStateOf(initialModel) }
    var selectedVariant by remember(settings.selectedVehicleVariantAr, initialModel.id) {
        mutableStateOf(
            settings.selectedVehicleVariantAr.takeIf { it in initialModel.variantsAr }
                ?: initialModel.variantsAr.firstOrNull().orEmpty()
        )
    }
    var selectedColor by remember(settings.selectedVehicleColorId, initialModel.id) {
        mutableStateOf(
            if (shouldOpenVinTabInitially && savedVinMatch != null) {
                savedVinMatch.model.nativeColor
            } else {
                VehicleColorOption.fromId(settings.selectedVehicleColorId)
            }
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    var vinInput by remember(settings.vehicleVin) { mutableStateOf(settings.vehicleVin) }
    var isDecodingVin by remember { mutableStateOf(false) }
    var vinLookupFeedback by remember { mutableStateOf<String?>(null) }
    var customMakeInput by remember(settings.vehicleVinMake, savedVinMatch) {
        mutableStateOf(savedVinMatch?.model?.makeEn ?: settings.vehicleVinMake)
    }
    var customModelInput by remember(settings.vehicleVinModel, savedVinMatch) {
        mutableStateOf(savedVinMatch?.model?.modelEn ?: settings.vehicleVinModel)
    }
    var customYearInput by remember(settings.vehicleVinYear, savedVinMatch) {
        mutableStateOf(savedVinMatch?.model?.modelYearLabel?.take(4) ?: settings.vehicleVinYear)
    }
    var showManualCarOverride by remember { mutableStateOf(false) }

    // Interactive 360° preview rotation controls
    var previewYawDeg by remember { mutableFloatStateOf(settings.carYawDeg) }
    var autoSpinPreview by remember { mutableStateOf(false) }

    LaunchedEffect(autoSpinPreview) {
        if (!autoSpinPreview) return@LaunchedEffect
        while (autoSpinPreview) {
            previewYawDeg = (previewYawDeg + 2.4f) % 360f
            delay(32L)
        }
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

    // Turn on gentle 360° showcase auto-spin automatically right when a new 360° pack finishes generating
    LaunchedEffect(packUiState) {
        val success = packUiState as? VehiclePackUiState.Success
        if (success != null && success.readyForPreviewSave &&
            success.modelId == selectedModel.id && success.colorId == selectedColor.id
        ) {
            autoSpinPreview = true
        }
    }

    fun triggerVinDecodeAndAutoGenerate(rawVin: String, autoGenerateAfterMatch: Boolean) {
        val clean = VehicleVinDecoder.normalizeVin(rawVin)
        if (!VehicleVinDecoder.isValidVinFormat(clean)) {
            vinLookupFeedback = "أدخل رقم شاصي صحيح مكوّن من 17 حرفاً ورقماً (بدون I أو O أو Q)."
            return
        }
        isDecodingVin = true
        vinLookupFeedback = "جاري تحليل رقم الشاصي والتعرف على نوع سيارتك بدقة..."
        onDecodeVinAndMatch(clean) { decoded, match ->
            isDecodingVin = false
            customMakeInput = decoded.make
            customModelInput = decoded.model
            customYearInput = decoded.modelYear
            if (match != null) {
                selectedBrand = match.model.brand
                selectedModel = match.model
                selectedVariant = match.model.variantsAr.firstOrNull().orEmpty()
                showManualCarOverride = false
                vinLookupFeedback = "تم التعرّف بنجاح: ${match.model.shortTitleAr} ✓"
                val offline = Vehicle360PackManager.isPackAvailableOffline(
                    context,
                    match.model,
                    selectedColor
                )
                if (autoGenerateAfterMatch && !offline) {
                    onDownloadVehiclePackForSpec(match.model, selectedColor.id, false)
                }
            } else {
                showManualCarOverride = true
                val makeText = decoded.make.ifBlank { "السيارة" }
                val yearText = decoded.modelYear.ifBlank { "" }
                vinLookupFeedback = "تم التعرّف على ($makeText $yearText). اكتب اسم الموديل (مثلاً: يارس / كورولا) ثم اضغط «توليد وتنقية 360°»."
            }
        }
    }

    // Auto-start pipeline when launched from VIN dialog OR when a saved VIN had blank model from an older session
    var autoPipelineTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(autoStartVinPipeline, settings.vehicleVin, settings.vehicleVinModel) {
        if (autoPipelineTriggered) return@LaunchedEffect
        val cleanSavedVin = VehicleVinDecoder.normalizeVin(settings.vehicleVin)
        if (autoStartVinPipeline && VehicleVinDecoder.isValidVinFormat(cleanSavedVin)) {
            autoPipelineTriggered = true
            if (savedVinMatch != null) {
                selectedBrand = savedVinMatch.model.brand
                selectedModel = savedVinMatch.model
                selectedVariant = savedVinMatch.model.variantsAr.firstOrNull().orEmpty()
                vinLookupFeedback = "تم التعرّف بنجاح: ${savedVinMatch.model.shortTitleAr} ✓"
                val offline = Vehicle360PackManager.isPackAvailableOffline(
                    context,
                    savedVinMatch.model,
                    selectedColor
                )
                if (!offline && !isAnyTaskWorking) {
                    onDownloadVehiclePackForSpec(savedVinMatch.model, selectedColor.id, false)
                }
            } else {
                triggerVinDecodeAndAutoGenerate(cleanSavedVin, autoGenerateAfterMatch = true)
            }
        } else if (VehicleVinDecoder.isValidVinFormat(cleanSavedVin) && settings.vehicleVinModel.isBlank()) {
            autoPipelineTriggered = true
            triggerVinDecodeAndAutoGenerate(cleanSavedVin, autoGenerateAfterMatch = false)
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
        if (selectedModel.isDynamicVinModel) {
            selectedModel.shortTitleAr
        } else {
            buildVehicleDisplayName(selectedModel, selectedVariant, selectedColor)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                val isWideDialog = maxWidth >= 560.dp
                val isCompactHeight = maxHeight < 500.dp

                Surface(
                    color = CockpitCard,
                    shape = RoundedCornerShape(if (isCompactHeight) 18.dp else 24.dp),
                    border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.65f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isWideDialog) 920.dp else 500.dp)
                        .then(
                            if (isCompactHeight) Modifier.fillMaxHeight(0.98f)
                            else Modifier.heightIn(max = 660.dp)
                        )
                        .testTag("vehicle_selector_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isCompactHeight) 10.dp else 14.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 7.dp else 10.dp)
                    ) {
                        // Compact Header with integrated 2-mode switcher (fits landscape car head-units cleanly)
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
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(accent.primarySoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = null,
                                        tint = accent.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = "تجهيز سيارتك 360°",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ModeSwitcherChip(
                                    label = "برقم الشاصي 360°",
                                    icon = Icons.Rounded.QrCodeScanner,
                                    selected = activeTab == SelectorTabMode.VIN_STUDIO,
                                    accentColor = accent.primary,
                                    testTagName = "toggle_vin_auto_match_button",
                                    onClick = { activeTab = SelectorTabMode.VIN_STUDIO }
                                )
                                ModeSwitcherChip(
                                    label = "المعرض (${com.example.data.preferences.VEHICLE_CATALOG_MODELS.size})",
                                    icon = Icons.Rounded.DirectionsCar,
                                    selected = activeTab == SelectorTabMode.CATALOG,
                                    accentColor = accent.primary,
                                    testTagName = "toggle_manual_catalog_button",
                                    onClick = { activeTab = SelectorTabMode.CATALOG }
                                )
                                if (isOwnerAdmin) {
                                    val pendingCount = adminVehicleRequests.count { it.isPending }
                                    ModeSwitcherChip(
                                        label = if (pendingCount > 0) "الطلبات ($pendingCount)" else "الطلبات",
                                        icon = Icons.Rounded.Shield,
                                        selected = activeTab == SelectorTabMode.ADMIN_REQUESTS,
                                        accentColor = StatusOptimal,
                                        testTagName = "toggle_admin_requests_tab_button",
                                        onClick = { activeTab = SelectorTabMode.ADMIN_REQUESTS }
                                    )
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
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Main Content Area (Unobstructed full height in both landscape & portrait!)
                        val previewPanel: @Composable (Modifier) -> Unit = { stageModifier ->
                            Vehicle360PreviewAndPipelineStage(
                                brand = selectedBrand,
                                model = selectedModel,
                                color = selectedColor,
                                displayName = previewDisplayName,
                                cachedPack = cachedPack,
                                cachedSizeKb = cachedSizeKb,
                                isOfflineReady = isOfflineReady,
                                packUiState = packUiState,
                                previewYawDeg = previewYawDeg,
                                pitchDeg = settings.carPitchDeg,
                                autoSpinPreview = autoSpinPreview,
                                accentColor = accent.primary,
                                isCompactHeight = isCompactHeight,
                                fillAvailableHeight = isWideDialog,
                                onYawSelect = { yaw ->
                                    autoSpinPreview = false
                                    previewYawDeg = yaw
                                },
                                onToggleAutoSpin = { autoSpinPreview = !autoSpinPreview },
                                onGenerateNow = {
                                    onDownloadVehiclePackForSpec(selectedModel, selectedColor.id, false)
                                },
                                onRegenerateForce = {
                                    onDownloadVehiclePackForSpec(selectedModel, selectedColor.id, true)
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
                                onCancelTask = onCancelPackTask,
                                modifier = stageModifier
                            )
                        }

                        val controlsPanel: @Composable (Modifier) -> Unit = { ctrlModifier ->
                            Column(
                                modifier = ctrlModifier.verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (deviceAssignment != null) {
                                    val assigned = deviceAssignment!!
                                    DeviceAssignedVehicleBanner(
                                        assignment = assigned,
                                        isWorking = isAnyTaskWorking,
                                        accentColor = accent.primary,
                                        onInstallAssignedVehicle = {
                                            onInstallDeviceAssignedVehicle(assigned) { spec, col ->
                                                selectedBrand = spec.brand
                                                selectedModel = spec
                                                selectedColor = col
                                                selectedVariant = spec.variantsAr.firstOrNull().orEmpty()
                                            }
                                        }
                                    )
                                }
                                if (activeTab == SelectorTabMode.ADMIN_REQUESTS && isOwnerAdmin) {
                                    AdminVehicleRequestsPanel(
                                        requests = adminVehicleRequests,
                                        accentColor = accent.primary,
                                        onMarkFulfilled = onAdminMarkRequestFulfilled,
                                        onDeleteRequest = onAdminDeleteRequest
                                    )
                                } else if (activeTab == SelectorTabMode.VIN_STUDIO) {
                                    VinAuto360StudioPanel(
                                        vinInput = vinInput,
                                        isDecoding = isDecodingVin,
                                        feedbackText = vinLookupFeedback,
                                        savedVinMatch = savedVinMatch,
                                        selectedModel = selectedModel,
                                        selectedColor = selectedColor,
                                        isOfflineReady = isOfflineReady,
                                        isWorking = isAnyTaskWorking,
                                        customMakeInput = customMakeInput,
                                        customModelInput = customModelInput,
                                        customYearInput = customYearInput,
                                        showManualCarOverride = showManualCarOverride,
                                        accentColor = accent.primary,
                                        onVinInputChange = {
                                            vinInput = VehicleVinDecoder.normalizeVin(it)
                                            vinLookupFeedback = null
                                        },
                                        onDecodeAndBuildNow = {
                                            triggerVinDecodeAndAutoGenerate(vinInput, autoGenerateAfterMatch = true)
                                        },
                                        onApplySavedVinAndGenerate = { matched ->
                                            selectedBrand = matched.brand
                                            selectedModel = matched
                                            selectedVariant = matched.variantsAr.firstOrNull().orEmpty()
                                            onClearPackStatus()
                                            val offline = Vehicle360PackManager.isPackAvailableOffline(
                                                context,
                                                matched,
                                                selectedColor
                                            )
                                            if (!offline) {
                                                onDownloadVehiclePackForSpec(matched, selectedColor.id, false)
                                            }
                                        },
                                        onSelectColor = { nextColor ->
                                            selectedColor = nextColor
                                            onClearPackStatus()
                                        },
                                        onToggleManualOverride = { showManualCarOverride = !showManualCarOverride },
                                        onCustomMakeChange = { customMakeInput = it },
                                        onCustomModelChange = { customModelInput = it },
                                        onCustomYearChange = { customYearInput = it.filter { c -> c.isDigit() }.take(4) },
                                        onBuildCustomModelAndGenerate = {
                                            val makeVal = customMakeInput.trim().ifBlank { selectedModel.makeEn }
                                            val modelVal = customModelInput.trim()
                                            val yearVal = customYearInput.trim()
                                            if (modelVal.isBlank()) {
                                                vinLookupFeedback = "اكتب اسم موديل السيارة أولاً (مثلاً: Yaris أو يارس)."
                                            } else {
                                                val customSpec = createDynamicVinVehicleSpec(
                                                    make = makeVal,
                                                    model = modelVal,
                                                    year = yearVal,
                                                    vin = vinInput,
                                                    preferredColor = selectedColor
                                                )
                                                selectedBrand = customSpec.brand
                                                selectedModel = customSpec
                                                selectedVariant = customSpec.variantsAr.firstOrNull().orEmpty()
                                                showManualCarOverride = false
                                                vinLookupFeedback = "تم تحديد: ${customSpec.shortTitleAr} — جاري توليد وتنقية 360°..."
                                                onDownloadVehiclePackForSpec(customSpec, selectedColor.id, false)
                                            }
                                        },
                                        onGenerateForSelected = {
                                            onDownloadVehiclePackForSpec(selectedModel, selectedColor.id, false)
                                        }
                                    )
                                } else {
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
                                        },
                                        catalogReadyModels = catalogReadyModels
                                    )
                                }
                                if (!isOfflineReady && activeTab != SelectorTabMode.ADMIN_REQUESTS) {
                                    CustomerVehicleRequestCard(
                                        model = selectedModel,
                                        color = selectedColor,
                                        deviceId = currentDeviceId,
                                        existingRequests = myVehicleRequests,
                                        isSubmitting = isSubmittingVehicleRequest,
                                        feedbackMessageAr = vehicleRequestFeedbackAr,
                                        accentColor = accent.primary,
                                        onSubmitRequest = {
                                            onSubmitVehicleRequest(selectedModel, selectedColor, vinInput)
                                        },
                                        onCheckForReadyVehicle = {
                                            onRefreshFreeCatalogIndex(true)
                                            onDownloadVehiclePackForSpec(selectedModel, selectedColor.id, false)
                                        }
                                    )
                                }
                            }
                        }

                        if (isWideDialog) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                previewPanel(
                                    Modifier
                                        .weight(1.06f)
                                        .fillMaxHeight()
                                )
                                controlsPanel(
                                    Modifier
                                        .weight(1.12f)
                                        .fillMaxHeight()
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                previewPanel(
                                    Modifier
                                        .fillMaxWidth()
                                        .wrapContentHeight()
                                )
                                if (deviceAssignment != null) {
                                    val assigned = deviceAssignment!!
                                    DeviceAssignedVehicleBanner(
                                        assignment = assigned,
                                        isWorking = isAnyTaskWorking,
                                        accentColor = accent.primary,
                                        onInstallAssignedVehicle = {
                                            onInstallDeviceAssignedVehicle(assigned) { spec, col ->
                                                selectedBrand = spec.brand
                                                selectedModel = spec
                                                selectedColor = col
                                                selectedVariant = spec.variantsAr.firstOrNull().orEmpty()
                                            }
                                        }
                                    )
                                }
                                if (activeTab == SelectorTabMode.ADMIN_REQUESTS && isOwnerAdmin) {
                                    AdminVehicleRequestsPanel(
                                        requests = adminVehicleRequests,
                                        accentColor = accent.primary,
                                        onMarkFulfilled = onAdminMarkRequestFulfilled,
                                        onDeleteRequest = onAdminDeleteRequest
                                    )
                                } else if (activeTab == SelectorTabMode.VIN_STUDIO) {
                                    VinAuto360StudioPanel(
                                        vinInput = vinInput,
                                        isDecoding = isDecodingVin,
                                        feedbackText = vinLookupFeedback,
                                        savedVinMatch = savedVinMatch,
                                        selectedModel = selectedModel,
                                        selectedColor = selectedColor,
                                        isOfflineReady = isOfflineReady,
                                        isWorking = isAnyTaskWorking,
                                        customMakeInput = customMakeInput,
                                        customModelInput = customModelInput,
                                        customYearInput = customYearInput,
                                        showManualCarOverride = showManualCarOverride,
                                        accentColor = accent.primary,
                                        onVinInputChange = {
                                            vinInput = VehicleVinDecoder.normalizeVin(it)
                                            vinLookupFeedback = null
                                        },
                                        onDecodeAndBuildNow = {
                                            triggerVinDecodeAndAutoGenerate(vinInput, autoGenerateAfterMatch = true)
                                        },
                                        onApplySavedVinAndGenerate = { matched ->
                                            selectedBrand = matched.brand
                                            selectedModel = matched
                                            selectedVariant = matched.variantsAr.firstOrNull().orEmpty()
                                            onClearPackStatus()
                                            val offline = Vehicle360PackManager.isPackAvailableOffline(
                                                context,
                                                matched,
                                                selectedColor
                                            )
                                            if (!offline) {
                                                onDownloadVehiclePackForSpec(matched, selectedColor.id, false)
                                            }
                                        },
                                        onSelectColor = { nextColor ->
                                            selectedColor = nextColor
                                            onClearPackStatus()
                                        },
                                        onToggleManualOverride = { showManualCarOverride = !showManualCarOverride },
                                        onCustomMakeChange = { customMakeInput = it },
                                        onCustomModelChange = { customModelInput = it },
                                        onCustomYearChange = { customYearInput = it.filter { c -> c.isDigit() }.take(4) },
                                        onBuildCustomModelAndGenerate = {
                                            val makeVal = customMakeInput.trim().ifBlank { selectedModel.makeEn }
                                            val modelVal = customModelInput.trim()
                                            val yearVal = customYearInput.trim()
                                            if (modelVal.isBlank()) {
                                                vinLookupFeedback = "اكتب اسم موديل السيارة أولاً (مثلاً: Yaris أو يارس)."
                                            } else {
                                                val customSpec = createDynamicVinVehicleSpec(
                                                    make = makeVal,
                                                    model = modelVal,
                                                    year = yearVal,
                                                    vin = vinInput,
                                                    preferredColor = selectedColor
                                                )
                                                selectedBrand = customSpec.brand
                                                selectedModel = customSpec
                                                selectedVariant = customSpec.variantsAr.firstOrNull().orEmpty()
                                                showManualCarOverride = false
                                                vinLookupFeedback = "تم تحديد: ${customSpec.shortTitleAr} — جاري توليد وتنقية 360°..."
                                                onDownloadVehiclePackForSpec(customSpec, selectedColor.id, false)
                                            }
                                        },
                                        onGenerateForSelected = {
                                            onDownloadVehiclePackForSpec(selectedModel, selectedColor.id, false)
                                        }
                                    )
                                } else {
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
                                        },
                                        catalogReadyModels = catalogReadyModels
                                    )
                                }
                                if (!isOfflineReady && activeTab != SelectorTabMode.ADMIN_REQUESTS) {
                                    CustomerVehicleRequestCard(
                                        model = selectedModel,
                                        color = selectedColor,
                                        deviceId = currentDeviceId,
                                        existingRequests = myVehicleRequests,
                                        isSubmitting = isSubmittingVehicleRequest,
                                        feedbackMessageAr = vehicleRequestFeedbackAr,
                                        accentColor = accent.primary,
                                        onSubmitRequest = {
                                            onSubmitVehicleRequest(selectedModel, selectedColor, vinInput)
                                        },
                                        onCheckForReadyVehicle = {
                                            onRefreshFreeCatalogIndex(true)
                                            onDownloadVehiclePackForSpec(selectedModel, selectedColor.id, false)
                                        }
                                    )
                                }
                            }
                        }

                        // Compact Footer: Save & Apply ONLY after preview is ready (or trigger 360° generation first!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                border = BorderStroke(1.dp, CockpitOutline),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .widthIn(min = 84.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("cancel_vehicle_selection_button")
                            ) {
                                Text(
                                    text = "إغلاق",
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Button(
                                onClick = {
                                    if (!isOfflineReady) {
                                        // Generate + purify + preview FIRST so the customer inspects their 360° car before saving
                                        onDownloadVehiclePackForSpec(selectedModel, selectedColor.id, false)
                                    } else {
                                        onConfirmSelection(
                                            selectedBrand.id,
                                            selectedModel.id,
                                            selectedVariant,
                                            selectedColor.id,
                                            previewDisplayName
                                        )
                                        Toast.makeText(
                                            context,
                                            "تم حفظ واعتماد $previewDisplayName (${selectedColor.labelAr}) على الشاشة ✓",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        onDismiss()
                                    }
                                },
                                enabled = !isWorkingOnSelected,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isOfflineReady) StatusOptimal else accent.primary,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_vehicle_selection_button")
                            ) {
                                Icon(
                                    imageVector = if (isOfflineReady) Icons.Rounded.Check else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val isReadyInFreeRepo = remember(selectedModel.id, catalogReadyModels) {
                                    Vehicle360PackManager.isModelReadyInFreeRepo(selectedModel)
                                }
                                Text(
                                    text = when {
                                        isWorkingOnSelected -> "جاري تحميل وتنقية مجسم 360°..."
                                        isOfflineReady -> "حفظ واعتماد $previewDisplayName ✓"
                                        isReadyInFreeRepo -> "تحميل مجاني من المستودع 360° ✓"
                                        else -> "فحص المستودع / تجهيز 360°"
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
private fun ModeSwitcherChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color,
    testTagName: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName),
        color = if (selected) accentColor.copy(alpha = 0.22f) else CockpitCardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (selected) 1.4.dp else 1.dp, if (selected) accentColor else CockpitOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accentColor else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = if (selected) accentColor else TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Vehicle360PreviewAndPipelineStage(
    brand: VehicleBrand,
    model: VehicleModelSpec,
    color: VehicleColorOption,
    displayName: String,
    cachedPack: CachedVehiclePackFiles?,
    cachedSizeKb: Int,
    isOfflineReady: Boolean,
    packUiState: VehiclePackUiState,
    previewYawDeg: Float,
    pitchDeg: Float,
    autoSpinPreview: Boolean,
    accentColor: Color,
    isCompactHeight: Boolean,
    fillAvailableHeight: Boolean,
    onYawSelect: (Float) -> Unit,
    onToggleAutoSpin: () -> Unit,
    onGenerateNow: () -> Unit,
    onRegenerateForce: () -> Unit,
    onEnhanceWithAi: () -> Unit,
    onRestoreOriginal: () -> Unit,
    onDeleteCache: () -> Unit,
    onCancelTask: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWorkingOnThis = packUiState is VehiclePackUiState.Working &&
        packUiState.modelId == model.id &&
        packUiState.colorId == color.id
    val isErrorOnThis = packUiState is VehiclePackUiState.Error &&
        packUiState.modelId == model.id &&
        packUiState.colorId == color.id
    val isSuccessOnThis = packUiState is VehiclePackUiState.Success &&
        packUiState.modelId == model.id &&
        packUiState.colorId == color.id

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val isAppCheckErrorOnThis = isErrorOnThis && (packUiState as? VehiclePackUiState.Error)?.isAppCheckError == true
        val stageSurfaceModifier = when {
            fillAvailableHeight -> Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .heightIn(min = if (isCompactHeight) 160.dp else 210.dp)
            isOfflineReady && !isWorkingOnThis -> Modifier
                .fillMaxWidth()
                .height(236.dp)
            isAppCheckErrorOnThis -> Modifier
                .fillMaxWidth()
                .wrapContentHeight()
            else -> Modifier
                .fillMaxWidth()
                .heightIn(min = 196.dp)
                .wrapContentHeight()
        }
        val useBoundedBoxHeight = fillAvailableHeight || (isOfflineReady && !isWorkingOnThis)

        // Main 360° Preview Stage Box (expands cleanly without clipping CTA text on portrait phones)
        Surface(
            color = ObsidianBlack.copy(alpha = 0.85f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.2.dp,
                when {
                    isWorkingOnThis -> accentColor
                    isOfflineReady -> StatusOptimal.copy(alpha = 0.55f)
                    else -> accentColor.copy(alpha = 0.4f)
                }
            ),
            modifier = stageSurfaceModifier
        ) {
            Box(
                modifier = (if (useBoundedBoxHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth().wrapContentHeight())
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.16f),
                                ObsidianBlack
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isWorkingOnThis -> {
                        val working = packUiState as VehiclePackUiState.Working
                        val animatedProgress by animateFloatAsState(
                            targetValue = working.progress.coerceIn(0.06f, 1f),
                            animationSpec = tween(320),
                            label = "vin_360_build_progress"
                        )
                        val pct = (working.progress * 100f).roundToInt().coerceIn(0, 100)
                        val livePreviewBitmap by produceState<ImageBitmap?>(initialValue = null, working.previewFilePath) {
                            val path = working.previewFilePath
                            value = if (path.isNullOrBlank()) {
                                null
                            } else {
                                withContext(Dispatchers.IO) {
                                    runCatching {
                                        BitmapFactory.decodeFile(path)?.asImageBitmap()
                                    }.getOrNull()
                                }
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (livePreviewBitmap != null) {
                                Image(
                                    bitmap = livePreviewBitmap!!,
                                    contentDescription = "معاينة حية لـ $displayName",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(86.dp)
                                        .padding(bottom = 6.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.4.dp,
                                    color = accentColor
                                )
                                Text(
                                    text = "جاري تجهيز مجسم 360° لـ $displayName ($pct%)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                color = accentColor,
                                trackColor = CockpitCardElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = working.statusAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accentColor,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            // 4-step live pipeline indicator
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                PipelineStepPill("1. التعرّف", done = true, active = false, accentColor = accentColor)
                                PipelineStepPill("2. صور 360°", done = working.stageIndex > 1, active = working.stageIndex == 1, accentColor = accentColor)
                                PipelineStepPill("3. تنقية", done = working.stageIndex > 2, active = working.stageIndex == 2, accentColor = accentColor)
                                PipelineStepPill("4. معاينة", done = false, active = working.stageIndex >= 3, accentColor = accentColor)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                onClick = onCancelTask,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cancel_vehicle_pack_task_button")
                            ) {
                                Text("إلغاء التوليد", color = StatusCritical, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    isOfflineReady -> {
                        Interactive3DHavalCarView(
                            yawDeg = previewYawDeg,
                            pitchDeg = pitchDeg,
                            accentColor = accentColor,
                            contentDescription = displayName,
                            vehicleModelId = model.id,
                            vehicleColorId = color.id,
                            enableDragRotation = true,
                            showTurntableRing = true,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 24.dp, bottom = 32.dp, start = 6.dp, end = 6.dp)
                        )

                        // Status Pill (Top End)
                        val badgeText = when {
                            cachedPack?.isAiEnhanced == true -> "منقّى بالذكاء ✨"
                            cachedPack != null -> "جاهز للمعاينة 360° ✓"
                            else -> "مدمج أوفلاين ✓"
                        }
                        Surface(
                            color = CockpitCardElevated.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = StatusOptimal,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        // Auto-Spin 360° button (Top Start)
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(4.dp)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onToggleAutoSpin)
                                .testTag("toggle_auto_spin_360_button"),
                            color = if (autoSpinPreview) accentColor.copy(alpha = 0.24f) else CockpitCardElevated.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (autoSpinPreview) accentColor else CockpitOutline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RotateRight,
                                    contentDescription = "تدوير تلقائي 360",
                                    tint = if (autoSpinPreview) accentColor else TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (autoSpinPreview) "إيقاف" else "تدوير 360°",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (autoSpinPreview) accentColor else TextPrimary
                                )
                            }
                        }

                        // Car Name + Color Pill (Bottom Center)
                        Surface(
                            color = CockpitCardElevated.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 5.dp, start = 8.dp, end = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(color.swatchArgb))
                                )
                                Text(
                                    text = "$displayName • ${color.labelAr}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    else -> {
                        // Honest Studio Blueprint Placeholder (NEVER shows a wrong Haval/Prado photo for Yaris!)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 14.dp,
                                    vertical = if (isAppCheckErrorOnThis) 10.dp else 16.dp
                                ),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(color.swatchArgb))
                                )
                                Text(
                                    text = "$displayName • ${color.labelAr}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isAppCheckErrorOnThis) {
                                val readyModels by Vehicle360PackManager.catalogReadyModelsFlow.collectAsStateWithLifecycle()
                                val isReadyFreeColor = remember(model, readyModels) {
                                    model.isBundledOffline || Vehicle360PackManager.isModelReadyInFreeRepo(model)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isReadyFreeColor) {
                                        "جاهزة مجاناً بجميع الألوان الـ 7 الأساسية (أسود، أبيض، رصاصي، فضي، رملي، كحلي، عنابي). اضغط لتجهيز لون ${color.labelAr} بـ 5 زوايا 360° وحفظها للعمل بدون إنترنت."
                                    } else {
                                        "سيتم تجهيز 5 زوايا 360° مخصصة لسيارتك بلون ${color.labelAr} وتنقيتها ومحاذاة الكفرات تلقائياً ثم عرضها هنا للمعاينة قبل الحفظ."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onGenerateNow,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isReadyFreeColor) StatusOptimal else accentColor,
                                        contentColor = ObsidianBlack
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("download_vehicle_360_pack_button")
                                ) {
                                    Icon(
                                        imageVector = if (isReadyFreeColor) Icons.Rounded.CloudDownload else Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = ObsidianBlack,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isReadyFreeColor) {
                                            "تجهيز ${color.labelAr} 360° مجاناً ✓"
                                        } else {
                                            "توليد وتنقية 360° الآن ✨"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ObsidianBlack,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick 5-Angle Inspection Strip + AI Polish / Restore / Regenerate Controls (when ready)
        if (isOfflineReady && !isWorkingOnThis) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QUICK_PREVIEW_ANGLES.forEach { angleOpt ->
                    val isNearAngle = kotlin.math.abs(((previewYawDeg - angleOpt.yawDeg + 540f) % 360f) - 180f) < 23f
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onYawSelect(angleOpt.yawDeg) },
                        color = if (isNearAngle) accentColor.copy(alpha = 0.22f) else CockpitCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isNearAngle) accentColor else CockpitOutline)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = angleOpt.labelAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isNearAngle) accentColor else TextPrimary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEnhanceWithAi,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_enhance_vehicle_pack_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "تنقية وتحسين الجنوط ✨",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (cachedPack?.isAiEnhanced == true || cachedPack?.hasOriginalBackup == true) {
                    OutlinedButton(
                        onClick = onRestoreOriginal,
                        border = BorderStroke(1.dp, StatusCaution.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("restore_original_vehicle_pack_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = "استعادة الأصلية",
                            tint = StatusCaution,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (cachedPack != null) {
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onRegenerateForce)
                            .testTag("regenerate_vehicle_pack_button"),
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "إعادة توليد صور 360°",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onDeleteCache)
                            .testTag("delete_cached_vehicle_pack_button"),
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف الحزمة المحمّلة (${cachedSizeKb} ك.ب)",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Status Feedback Strip (Error + Sideload App Check Repair Helper, or Success)
        if (isErrorOnThis) {
            val err = packUiState as VehiclePackUiState.Error
            val stageContext = LocalContext.current
            Surface(
                color = StatusCritical.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = StatusCritical,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = err.messageAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusCritical,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = onGenerateNow,
                        border = BorderStroke(1.dp, StatusCritical.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("retry_vehicle_pack_generation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = StatusCritical,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "إعادة المحاولة والاستكمال من آخر زاوية",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (err.isAppCheckError) {
                var showDeveloperAppCheckTools by remember(model.id, color.id) { mutableStateOf(false) }
                TextButton(
                    onClick = { showDeveloperAppCheckTools = !showDeveloperAppCheckTools },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("toggle_developer_appcheck_tools_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showDeveloperAppCheckTools) {
                            "إخفاء خيارات المطور (رمز اختبار الجهاز)"
                        } else {
                            "خيارات المطور: تفعيل رمز اختبار لهذا الجهاز"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showDeveloperAppCheckTools) {
                    SideloadAppCheckRepairCard(
                        context = stageContext,
                        accentColor = accentColor,
                        onActivatedAndRetry = onGenerateNow
                    )
                }
            }
        } else if (isSuccessOnThis) {
            val ok = packUiState as VehiclePackUiState.Success
            Surface(
                color = StatusOptimal.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = null,
                        tint = StatusOptimal,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = ok.messageAr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StatusOptimal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SideloadAppCheckRepairCard(
    context: Context,
    accentColor: Color,
    onActivatedAndRetry: () -> Unit
) {
    val defaultDeviceToken = remember(context) { getOrCreateLocalDeviceDebugToken(context) }
    var tokenInput by remember(defaultDeviceToken) { mutableStateOf(defaultDeviceToken) }
    var alreadyActive by remember(context) { mutableStateOf(hasUserActivatedAppCheckDebugToken(context)) }
    var helperFeedback by remember { mutableStateOf<String?>(null) }

    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sideload_appcheck_repair_card")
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
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "تفعيل توليد الصور للأجهزة المثبّتة من خارج Google Play",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = accentColor
                )
            }
            Text(
                text = "١) انسخ الرمز وافتح Firebase ← اضغط التطبيق ← (⋮) ← Manage debug tokens ← أضفه واحفظه.\n٢) ارجع هنا واضغط «تفعيل وإعادة التوليد الآن»:",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = {
                        tokenInput = it.trim()
                        helperFeedback = null
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    placeholder = {
                        Text(
                            text = "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = TextSecondary
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = CockpitOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appcheck_debug_token_input")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("AppCheckDebugToken", tokenInput))
                        Toast.makeText(context, "تم نسخ رمز التحقق ✓", Toast.LENGTH_SHORT).show()
                    },
                    border = BorderStroke(1.dp, CockpitOutline),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("copy_appcheck_debug_token_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "نسخ الرمز",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "نسخ الرمز",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("AppCheckDebugToken", tokenInput))
                        val url = getFirebaseAppCheckAppsConsoleUrl()
                        runCatching {
                            val browseIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(browseIntent)
                            Toast.makeText(context, "تم نسخ الرمز وفتح صفحة Firebase App Check ✓", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(context, "افتح $url من المتصفح وألصق الرمز المنسوخ", Toast.LENGTH_LONG).show()
                        }
                    },
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("open_firebase_appcheck_console_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "فتح Firebase Console",
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "فتح Firebase",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Button(
                onClick = {
                    val ok = activateUserAppCheckDebugToken(context, tokenInput)
                    if (ok) {
                        alreadyActive = true
                        helperFeedback = null
                        Toast.makeText(context, "تم تفعيل الرمز — جاري توليد 360° الآن ✓", Toast.LENGTH_SHORT).show()
                        onActivatedAndRetry()
                    } else {
                        helperFeedback = "الرمز يجب أن يكون بصيغة UUID صحيحة (مثل: 12345678-1234-1234-1234-1234567890ab)."
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = ObsidianBlack
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("activate_appcheck_debug_token_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ObsidianBlack,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "تفعيل وإعادة التوليد الآن",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ObsidianBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!helperFeedback.isNullOrBlank()) {
                Text(
                    text = helperFeedback!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusCritical
                )
            }
            if (alreadyActive) {
                TextButton(
                    onClick = {
                        resetToAutomaticRecaptchaAppCheck(context)
                        alreadyActive = false
                        Toast.makeText(context, "تمت العودة للتحقق التلقائي (reCAPTCHA)", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "العودة للتحقق التلقائي (reCAPTCHA)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PipelineStepPill(
    label: String,
    done: Boolean,
    active: Boolean,
    accentColor: Color
) {
    val color = when {
        done -> StatusOptimal
        active -> accentColor
        else -> TextSecondary
    }
    Surface(
        color = color.copy(alpha = if (done || active) 0.18f else 0.08f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (done) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StatusOptimal,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (done || active) FontWeight.ExtraBold else FontWeight.Medium
                ),
                color = color
            )
        }
    }
}

@Composable
private fun VinAuto360StudioPanel(
    vinInput: String,
    isDecoding: Boolean,
    feedbackText: String?,
    savedVinMatch: VinVehicleMatchResult?,
    selectedModel: VehicleModelSpec,
    selectedColor: VehicleColorOption,
    isOfflineReady: Boolean,
    isWorking: Boolean,
    customMakeInput: String,
    customModelInput: String,
    customYearInput: String,
    showManualCarOverride: Boolean,
    accentColor: Color,
    onVinInputChange: (String) -> Unit,
    onDecodeAndBuildNow: () -> Unit,
    onApplySavedVinAndGenerate: (VehicleModelSpec) -> Unit,
    onSelectColor: (VehicleColorOption) -> Unit,
    onToggleManualOverride: () -> Unit,
    onCustomMakeChange: (String) -> Unit,
    onCustomModelChange: (String) -> Unit,
    onCustomYearChange: (String) -> Unit,
    onBuildCustomModelAndGenerate: () -> Unit,
    onGenerateForSelected: () -> Unit
) {
    // 1. VIN Entry Card
    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.48f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vin_quick_match_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "1. أدخل رقم الشاصي (VIN) للتعرف وتوليد 360° تلقائياً:",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accentColor
            )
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
                            "رقم الشاصي (17 حرف ورقم)",
                            style = MaterialTheme.typography.labelSmall,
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
                    onClick = onDecodeAndBuildNow,
                    enabled = !isDecoding && !isWorking && vinInput.length >= 17,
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
                            text = "تعرّف وتجهيز",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }
            }

            if (!feedbackText.isNullOrBlank()) {
                Text(
                    text = feedbackText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = StatusOptimal
                )
            }

            // Detected Vehicle Banner (shows exact model like "تويوتا يارس 2008" — NEVER Prado!)
            if (savedVinMatch != null) {
                Surface(
                    color = StatusOptimal.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${savedVinMatch.confidenceAr}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = StatusOptimal
                            )
                            Text(
                                text = savedVinMatch.model.shortTitleAr,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = savedVinMatch.decodedLabelAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onApplySavedVinAndGenerate(savedVinMatch.model) },
                            enabled = !isWorking,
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
                                text = "توليد 360°",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }
                }
            }

            // Toggle manual car name refinement (in case an obscure VIN didn't return a model or user wants custom year)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "السيارة المحددة: ${selectedModel.shortTitleAr}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(
                    onClick = onToggleManualOverride,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (showManualCarOverride) "إخفاء التعديل" else "تعديل الاسم / الموديل",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                }
            }

            if (showManualCarOverride) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = customMakeInput,
                        onValueChange = onCustomMakeChange,
                        singleLine = true,
                        label = { Text("الشركة", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = CockpitOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    OutlinedTextField(
                        value = customModelInput,
                        onValueChange = onCustomModelChange,
                        singleLine = true,
                        label = { Text("الموديل (مثلاً Yaris)", fontSize = 10.sp) },
                        modifier = Modifier.weight(1.1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = CockpitOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    OutlinedTextField(
                        value = customYearInput,
                        onValueChange = onCustomYearChange,
                        singleLine = true,
                        label = { Text("السنة", fontSize = 10.sp) },
                        modifier = Modifier.weight(0.75f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = CockpitOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
                Button(
                    onClick = onBuildCustomModelAndGenerate,
                    enabled = !isWorking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("build_custom_vin_vehicle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "توليد وتنقية مجسم 360° لهذه السيارة ✨",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    }

    // 2. Color Picker for the VIN vehicle
    Surface(
        color = CockpitCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CockpitOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "2. اختر لون سيارتك (جميع الألوان الـ 7 الأساسية متاحة 360°):",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VehicleColorOption.entries.forEach { colorOpt ->
                    val selected = colorOpt == selectedColor
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectColor(colorOpt) }
                            .testTag("vin_color_option_${colorOpt.id}"),
                        color = if (selected) accentColor.copy(alpha = 0.22f) else CockpitCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) accentColor else CockpitOutline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                color = Color(colorOpt.swatchArgb),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                                modifier = Modifier.size(16.dp)
                            ) {}
                            Text(
                                text = colorOpt.labelAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) accentColor else TextPrimary
                            )
                        }
                    }
                }
            }
            if (!isOfflineReady && !isWorking) {
                val readyModels by Vehicle360PackManager.catalogReadyModelsFlow.collectAsStateWithLifecycle()
                val isFreeReady = selectedModel.isBundledOffline ||
                    Vehicle360PackManager.isModelReadyInFreeRepo(selectedModel) ||
                    selectedModel.id in readyModels
                Button(
                    onClick = onGenerateForSelected,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFreeReady) StatusOptimal else accentColor,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("vin_generate_selected_color_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFreeReady) {
                            "تحميل وتجهيز ${selectedModel.shortTitleAr} (${selectedColor.labelAr}) 360° مجاناً ✓"
                        } else {
                            "توليد وتنقية ${selectedModel.shortTitleAr} (${selectedColor.labelAr}) 360°"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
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
    onSelectColor: (VehicleColorOption) -> Unit,
    catalogReadyModels: Set<String> = emptySet()
) {
    val context = LocalContext.current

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
                text = "ابحث عن أي سيارة (يارس، كورولا، لاندكروزر، باترول، سوناتا...)",
                style = MaterialTheme.typography.labelSmall,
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

    // 1. Company / Brand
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
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectBrand(brand) }
                    .testTag("brand_option_${brand.id}"),
                color = if (selected) accentColor.copy(alpha = 0.20f) else CockpitCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (selected) 1.6.dp else 1.dp,
                    color = if (selected) accentColor else CockpitOutline
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Image(
                        painter = painterResource(id = brand.logoRes),
                        contentDescription = brand.nameEn,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(width = 52.dp, height = 18.dp)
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
                text = "لا توجد نتائج في المعرض — استخدم تبويب «برقم الشاصي 360°» بالأعلى لتوليد أي سيارة وموديل في العالم تلقائياً.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(10.dp)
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
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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
                            val isReadyInRepo = model.id in catalogReadyModels ||
                                Vehicle360PackManager.isModelReadyInFreeRepo(model)
                            val tagColor = if (model.isBundledOffline || isCachedOnDisk || modelReadyOffline || isReadyInRepo) {
                                StatusOptimal
                            } else {
                                StatusCaution
                            }
                            val tagLabel = when {
                                isCachedOnDisk -> "محمّل ✓"
                                model.isBundledOffline -> "مدمج ✓"
                                isReadyInRepo -> "مجاني 360° ✓"
                                else -> "اطلب 360°"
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
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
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
        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) ObsidianBlack else TextPrimary
                    )
                }
            }
        }
    }

    // 4. Paint Color (All 7 primary colors unlocked across all bundled & free-repo vehicles)
    Text(
        text = "4. اختر لون السيارة (جميع الألوان الـ 7 الأساسية متاحة 360° ✓):",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = accentColor
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    width = if (selected) 1.6.dp else 1.dp,
                    color = if (selected) accentColor else CockpitOutline
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        color = Color(colorOpt.swatchArgb),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                        modifier = Modifier.size(16.dp)
                    ) {}
                    Text(
                        text = colorOpt.labelAr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) accentColor else TextPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
