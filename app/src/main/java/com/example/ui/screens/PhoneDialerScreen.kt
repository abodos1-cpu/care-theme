package com.example.ui.screens

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.phone.ActiveHfpCallInfo
import com.example.data.phone.BondedPhoneCandidate
import com.example.data.phone.HeadUnitBluetoothHfpClient
import com.example.data.phone.HeadUnitBtPhoneApp
import com.example.data.phone.HeadUnitCallBridge
import com.example.data.phone.HeadUnitCallEnvironment
import com.example.data.phone.HfpDialOutcome
import com.example.data.phone.cleanDialablePhoneNumber
import com.example.data.preferences.HudBackgroundStyle
import com.example.data.preferences.resolveHudGlassColor
import com.example.data.telemetry.SystemConnectivityState
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusOptimal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PhoneContactEntry(
    val id: String,
    val name: String,
    val number: String
)

private data class RecentDialEntry(
    val title: String,
    val number: String
)

private data class EmergencyShortcut(
    val title: String,
    val number: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
fun PhoneDialerScreen(
    connectivity: SystemConnectivityState,
    hudBackgroundStyle: HudBackgroundStyle,
    hudBackgroundAlpha: Float,
    preferredPhoneAppPackage: String = "",
    onSelectPreferredPhoneApp: (String) -> Unit = {},
    onRequestBluetoothPermission: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val glassColor = resolveHudGlassColor(
        style = hudBackgroundStyle,
        accent = accent,
        alpha = (hudBackgroundAlpha + 0.36f).coerceIn(0.32f, 0.88f)
    )

    var phoneNumber by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var pendingCallAfterGrant by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var showAppPickerDialog by remember { mutableStateOf(false) }
    var showAllLauncherAppsInPicker by remember { mutableStateOf(false) }
    var allAppCandidates by remember { mutableStateOf<List<HeadUnitBtPhoneApp>>(emptyList()) }

    var hasContactsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCallPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasBluetoothConnect by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    var callEnv by remember { mutableStateOf(HeadUnitCallEnvironment()) }
    var hfpConnectedNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeHfpCall by remember { mutableStateOf<ActiveHfpCallInfo?>(null) }
    var callFallbackNotice by remember { mutableStateOf<Pair<String, String>?>(null) }
    var contactsList by remember { mutableStateOf<List<PhoneContactEntry>>(emptyList()) }
    var isLoadingContacts by remember { mutableStateOf(false) }
    val recentCalls = remember { mutableStateListOf<RecentDialEntry>() }

    val hfpClient = remember(context) { HeadUnitBluetoothHfpClient(context) }
    DisposableEffect(hasBluetoothConnect) {
        if (hasBluetoothConnect) {
            hfpClient.bind()
        }
        onDispose {
            hfpClient.release()
        }
    }

    // Automatically refresh BT & bonded phone state whenever user returns from BT settings / pairing dialog
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasBluetoothConnect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
                refreshNonce++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasBluetoothConnect, connectivity.isBluetoothConnected, connectivity.isBluetoothEnabled, refreshNonce) {
        val env = withContext(Dispatchers.IO) {
            HeadUnitCallBridge.detectCallingEnvironment(context)
        }
        callEnv = env
        if (hasBluetoothConnect) {
            hfpClient.bind()
            hfpConnectedNames = hfpClient.getConnectedDeviceNames()
        } else {
            hfpConnectedNames = emptyList()
        }
    }

    LaunchedEffect(showAppPickerDialog, callEnv.hasSimOrTelecomAccount) {
        if (showAppPickerDialog) {
            allAppCandidates = withContext(Dispatchers.IO) {
                HeadUnitCallBridge.loadAllAppCandidatesForPhonePicker(
                    context = context,
                    hasSimAccount = callEnv.hasSimOrTelecomAccount
                )
            }
        }
    }

    val cachedAppFromList = remember(preferredPhoneAppPackage, callEnv.installedBtPhoneApps) {
        if (preferredPhoneAppPackage.isNotBlank()) {
            callEnv.installedBtPhoneApps.firstOrNull { it.packageName == preferredPhoneAppPackage }
        } else {
            callEnv.installedBtPhoneApps.firstOrNull()
        }
    }
    var resolvedExternalPreferredApp by remember { mutableStateOf<HeadUnitBtPhoneApp?>(null) }
    LaunchedEffect(preferredPhoneAppPackage, callEnv.hasSimOrTelecomAccount, cachedAppFromList) {
        resolvedExternalPreferredApp = if (preferredPhoneAppPackage.isNotBlank() && cachedAppFromList == null) {
            withContext(Dispatchers.IO) {
                HeadUnitCallBridge.findAppByPackage(context, preferredPhoneAppPackage, callEnv.hasSimOrTelecomAccount)
            }
        } else {
            null
        }
    }
    val preferredApp = cachedAppFromList ?: resolvedExternalPreferredApp ?: callEnv.installedBtPhoneApps.firstOrNull()

    val activeConnectedNames = remember(hfpConnectedNames, callEnv.connectedBtPhoneNames) {
        (hfpConnectedNames + callEnv.connectedBtPhoneNames).distinct()
    }
    val isPhoneActuallyLinked = activeConnectedNames.isNotEmpty() || connectivity.isBluetoothConnected

    fun openBluetoothSettings() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح إعدادات البلوتوث", Toast.LENGTH_SHORT).show()
        }
    }

    fun makeCarDiscoverableForPhone() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasBluetoothConnect) {
            onRequestBluetoothPermission()
            return
        }
        try {
            val adapterName = callEnv.adapterDisplayName.ifBlank { "شاشة السيارة" }
            val discoverIntent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(discoverIntent)
            Toast.makeText(
                context,
                "افتح بلوتوث جوالك واختر: $adapterName",
                Toast.LENGTH_LONG
            ).show()
        } catch (_: Exception) {
            openBluetoothSettings()
        }
    }

    fun enableBluetoothQuickly() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasBluetoothConnect) {
            onRequestBluetoothPermission()
            return
        }
        try {
            context.startActivity(
                Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            openBluetoothSettings()
        }
    }

    fun connectBondedPhoneNow(phone: BondedPhoneCandidate) {
        if (phone.isConnected) {
            Toast.makeText(context, "الجوال ${phone.name} متصل بالفعل ✓", Toast.LENGTH_SHORT).show()
            return
        }
        hfpClient.bind()
        val requested = hfpClient.connectPhoneByAddress(phone.address)
        refreshNonce++
        if (requested) {
            Toast.makeText(context, "جاري ربط الجوال ${phone.name} بالسيارة...", Toast.LENGTH_SHORT).show()
        } else {
            val btApp = preferredApp
            if (btApp != null) {
                HeadUnitCallBridge.launchInstalledBtPhoneApp(context, btApp, "")
                Toast.makeText(context, "اختر ${phone.name} من شاشة ${btApp.label}", Toast.LENGTH_SHORT).show()
            } else {
                openBluetoothSettings()
            }
        }
    }

    fun openDialerWithNumber(rawNumber: String, useDirectCallIfGranted: Boolean) {
        val cleaned = cleanDialablePhoneNumber(rawNumber)
        coroutineScope.launch {
            val (env, resolvedPreferred) = withContext(Dispatchers.IO) {
                val detected = HeadUnitCallBridge.detectCallingEnvironment(context)
                val pref = if (preferredPhoneAppPackage.isNotBlank()) {
                    detected.installedBtPhoneApps.firstOrNull { it.packageName == preferredPhoneAppPackage }
                        ?: HeadUnitCallBridge.findAppByPackage(context, preferredPhoneAppPackage, detected.hasSimOrTelecomAccount)
                } else {
                    detected.installedBtPhoneApps.firstOrNull()
                }
                detected to pref
            }
            callEnv = env

            if (cleaned.isBlank()) {
                when {
                    resolvedPreferred != null && HeadUnitCallBridge.launchInstalledBtPhoneApp(context, resolvedPreferred, "") -> Unit
                    env.hasSimOrTelecomAccount -> HeadUnitCallBridge.openSystemPhoneAppUnsafe(context, "", false)
                    !isPhoneActuallyLinked -> {
                        callFallbackNotice = "" to "اربط جوالك أولاً بالضغط على (إظهار للجوال) ثم اختر اسم السيارة من بلوتوث جوالك، أو اختر تطبيق بلوتوث السيارة من القائمة."
                        makeCarDiscoverableForPhone()
                    }
                    else -> showAppPickerDialog = true
                }
                return@launch
            }

            val label = contactsList.firstOrNull {
                it.number.filter { ch -> ch.isDigit() } == cleaned.filter { ch -> ch.isDigit() }
            }?.name ?: "مكالمة صادرة"
            recentCalls.removeAll { it.number == cleaned }
            recentCalls.add(0, RecentDialEntry(label, cleaned))
            if (recentCalls.size > 15) {
                recentCalls.removeAt(recentCalls.lastIndex)
            }

            HeadUnitCallBridge.copyNumberToClipboard(context, cleaned)

            // 1. Primary: Direct Bluetooth HFP Client dialing off main thread
            if (hasBluetoothConnect && !hfpClient.hfpBlockedByRom) {
                val attempt = withContext(Dispatchers.IO) {
                    hfpClient.bind()
                    hfpClient.dialNumber(cleaned)
                }
                if (attempt.outcome == HfpDialOutcome.PLACED && attempt.activeCall != null) {
                    activeHfpCall = attempt.activeCall
                    callFallbackNotice = null
                    Toast.makeText(context, "جاري الاتصال عبر بلوتوث (${attempt.activeCall.deviceName}): $cleaned", Toast.LENGTH_SHORT).show()
                    return@launch
                }
            }

            // 2. Selected or auto-detected Head-Unit Bluetooth Phone / CarPlay / ZLink / VoIP app
            if (resolvedPreferred != null && HeadUnitCallBridge.launchInstalledBtPhoneApp(context, resolvedPreferred, cleaned)) {
                callFallbackNotice = null
                Toast.makeText(context, "تم تحويل الرقم ($cleaned) إلى ${resolvedPreferred.label} ✓", Toast.LENGTH_SHORT).show()
                return@launch
            }

            // 3. Only invoke Android Telecom/Dialer if a real SIM or call-capable Telecom account exists
            if (env.hasSimOrTelecomAccount) {
                val ok = HeadUnitCallBridge.openSystemPhoneAppUnsafe(
                    context = context,
                    number = cleaned,
                    useDirectCall = useDirectCallIfGranted && hasCallPermission
                )
                if (ok) {
                    callFallbackNotice = null
                    return@launch
                }
            }

            // 4. Head unit has no SIM & no BT app bound yet -> clear one-tap solutions
            val reason = if (isPhoneActuallyLinked) {
                "تم نسخ الرقم ($cleaned). الشاشة لا تدعم الاتصال المباشر بدون اختيار تطبيق بلوتوث السيارة — اختر تطبيق الاتصال المثبت على شاشتك مرة واحدة أو اتصل عبر واتساب."
            } else {
                "تم نسخ الرقم ($cleaned). شاشة السيارة بدون شريحة SIM: اضغط (إظهار للجوال) لربط جوالك بالبلوتوث في ثوانٍ، أو اختر تطبيق بلوتوث السيارة / واتساب."
            }
            callFallbackNotice = cleaned to reason
            Toast.makeText(context, "تم نسخ $cleaned — اختر طريقة الاتصال من الشريط العلوي", Toast.LENGTH_LONG).show()
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        if (!granted) {
            Toast.makeText(context, "يمكنك الاتصال مباشرة دون صلاحية الأسماء", Toast.LENGTH_SHORT).show()
        }
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCallPermission = granted
        val queued = pendingCallAfterGrant
        pendingCallAfterGrant = null
        if (!queued.isNullOrBlank()) {
            openDialerWithNumber(queued, useDirectCallIfGranted = granted)
        }
    }

    val bluetoothPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasBluetoothConnect = granted
        if (granted) {
            hfpClient.bind()
            onRequestBluetoothPermission()
            refreshNonce++
        }
    }

    LaunchedEffect(hasContactsPermission) {
        if (hasContactsPermission) {
            isLoadingContacts = true
            contactsList = withContext(Dispatchers.IO) {
                loadDevicePhoneContacts(context)
            }
            isLoadingContacts = false
        }
    }

    fun triggerCallAction(targetNumber: String) {
        val clean = targetNumber.trim()
        if (clean.isBlank()) {
            openDialerWithNumber("", useDirectCallIfGranted = false)
            return
        }
        if (!callEnv.hasSimOrTelecomAccount || hasCallPermission) {
            openDialerWithNumber(clean, useDirectCallIfGranted = hasCallPermission)
        } else {
            pendingCallAfterGrant = clean
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    val filteredContacts = remember(contactsList, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) contactsList
        else contactsList.filter {
            it.name.lowercase().contains(q) || it.number.lowercase().contains(q)
        }
    }

    val emergencyList = remember {
        listOf(
            EmergencyShortcut("الطوارئ الموحد", "911", Icons.Rounded.Shield, StatusCritical),
            EmergencyShortcut("المرور", "993", Icons.Rounded.LocalPolice, Color(0xFF38BDF8)),
            EmergencyShortcut("أمن الطرق", "996", Icons.Rounded.PhoneAndroid, Color(0xFFF59E0B)),
            EmergencyShortcut("الهلال الأحمر", "997", Icons.Rounded.LocalHospital, StatusOptimal)
        )
    }

    if (showAppPickerDialog) {
        val detectedPackages = remember(callEnv.installedBtPhoneApps) {
            callEnv.installedBtPhoneApps.map { it.packageName }.toSet()
        }
        val listToShow = remember(allAppCandidates, callEnv.installedBtPhoneApps, showAllLauncherAppsInPicker) {
            if (showAllLauncherAppsInPicker) {
                allAppCandidates
            } else {
                val base = callEnv.installedBtPhoneApps
                if (base.isNotEmpty()) base else allAppCandidates.take(15)
            }
        }
        AlertDialog(
            onDismissRequest = { showAppPickerDialog = false },
            containerColor = CockpitCard,
            title = {
                Text(
                    text = "اختيار تطبيق اتصال السيارة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "بعض شاشات السيارات تستخدم تطبيق بلوتوث مدمج (أو ZLink / CarPlay / واتساب) للمكالمات. اختر التطبيق الذي يعمل على شاشتك ليتم فتحه تلقائياً عند الاتصال:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectPreferredPhoneApp("")
                                showAppPickerDialog = false
                                Toast.makeText(context, "تم التبديل للوضع التلقائي الذكي", Toast.LENGTH_SHORT).show()
                            }
                            .testTag("phone_app_auto_option"),
                        color = if (preferredPhoneAppPackage.isBlank()) accent.primarySoft else CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (preferredPhoneAppPackage.isBlank()) accent.primary else CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "تلقائي ذكي (HFP ثم تطبيق البلوتوث)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            if (preferredPhoneAppPackage.isBlank()) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 250.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(listToShow, key = { it.packageName }) { app ->
                            val isSelected = preferredPhoneAppPackage == app.packageName
                            val isRecommended = app.packageName in detectedPackages
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectPreferredPhoneApp(app.packageName)
                                        showAppPickerDialog = false
                                        Toast.makeText(context, "تم تثبيت (${app.label}) للاتصال ✓", Toast.LENGTH_SHORT).show()
                                    },
                                color = if (isSelected) accent.primarySoft else CockpitCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isSelected) accent.primary else CockpitOutline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isRecommended) "${app.category.titleAr} • ${app.packageName}" else app.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isRecommended) StatusOptimal else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showAllLauncherAppsInPicker = !showAllLauncherAppsInPicker },
                        color = CockpitCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CockpitOutline)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = if (showAllLauncherAppsInPicker) "إظهار تطبيقات الاتصال فقط" else "عرض كل التطبيقات المثبتة بالشاشة",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppPickerDialog = false }) {
                    Text("إغلاق", color = accent.primary)
                }
            }
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("phone_dialer_screen")
        ) {
            val isWidePane = maxWidth >= 620.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Fast Phone Link & Quick Pairing Hub
                Surface(
                    color = glassColor,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isPhoneActuallyLinked) StatusOptimal.copy(alpha = 0.55f) else accent.primary.copy(alpha = 0.50f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isPhoneActuallyLinked -> StatusOptimal.copy(alpha = 0.18f)
                                                callEnv.isBluetoothEnabled -> accent.primary.copy(alpha = 0.18f)
                                                else -> StatusCaution.copy(alpha = 0.18f)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPhoneActuallyLinked) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                                        contentDescription = "حالة ربط الجوال",
                                        tint = if (isPhoneActuallyLinked) StatusOptimal else accent.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = when {
                                            activeConnectedNames.isNotEmpty() -> "متصل بالجوال: ${activeConnectedNames.joinToString(" • ")}"
                                            connectivity.isBluetoothConnected -> "البلوتوث متصل بجهاز صوت/هاتف"
                                            callEnv.bondedPhones.isNotEmpty() -> "جوال مقترن (${callEnv.bondedPhones.first().name}) — اضغط للاتصال به"
                                            !callEnv.isBluetoothEnabled -> "البلوتوث متوقف — شغّله لربط جوالك"
                                            else -> "جاهز للربط • اسم الشاشة: ${callEnv.adapterDisplayName.ifBlank { "Haval-Car" }}"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = textColors.heading,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            hfpConnectedNames.isNotEmpty() && !hfpClient.hfpBlockedByRom ->
                                                "مكالمات HFP مباشرة عبر البلوتوث جاهزة"
                                            preferredApp != null ->
                                                "تطبيق الاتصال المحدد: ${preferredApp.label}"
                                            callEnv.hasSimOrTelecomAccount ->
                                                "شريحة اتصال جاهزة"
                                            callEnv.whatsAppPackage != null ->
                                                "اختر (إظهار للجوال) للاقتران السريع أو اتصل عبر واتساب"
                                            else ->
                                                "شاشة بدون SIM — اضغط (إظهار للجوال) ثم ابحث عنها في بلوتوث جوالك"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isPhoneActuallyLinked || preferredApp != null) StatusOptimal else StatusCaution,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!hasBluetoothConnect && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { bluetoothPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) }
                                            .testTag("grant_bluetooth_phone_button"),
                                        color = accent.primary,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                            Text("تفعيل البلوتوث", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ObsidianBlack)
                                        }
                                    }
                                } else if (!callEnv.isBluetoothEnabled) {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { enableBluetoothQuickly() }
                                            .testTag("turn_on_bluetooth_button"),
                                        color = accent.primary,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.Bluetooth, contentDescription = "تشغيل البلوتوث", tint = ObsidianBlack, modifier = Modifier.size(16.dp))
                                            Text("تشغيل البلوتوث", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ObsidianBlack)
                                        }
                                    }
                                } else {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { makeCarDiscoverableForPhone() }
                                            .testTag("discoverable_pair_button"),
                                        color = accent.primarySoft,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.7f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.BluetoothSearching, contentDescription = "إظهار للجوال", tint = accent.primary, modifier = Modifier.size(16.dp))
                                            Text("إظهار للجوال", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { openBluetoothSettings() }
                                        .testTag("link_mobile_bluetooth_button"),
                                    color = CockpitCardElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CockpitOutline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.SettingsBluetooth, contentDescription = "إعدادات البلوتوث", tint = accent.primary, modifier = Modifier.size(16.dp))
                                        Text("الإعدادات", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showAppPickerDialog = true }
                                        .testTag("pick_phone_app_button"),
                                    color = CockpitCardElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (preferredApp != null) StatusOptimal.copy(alpha = 0.55f) else CockpitOutline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Apps, contentDescription = "تطبيق الاتصال", tint = if (preferredApp != null) StatusOptimal else accent.primary, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = preferredApp?.label ?: "تطبيق الاتصال",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Quick 1-Tap Bonded Phones Bar (instant reconnect without leaving app)
                        if (callEnv.bondedPhones.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الأجهزة المقترنة:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColors.secondary
                                )
                                callEnv.bondedPhones.take(5).forEach { bonded ->
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { connectBondedPhoneNow(bonded) },
                                        color = if (bonded.isConnected) StatusOptimal.copy(alpha = 0.16f) else CockpitCardElevated,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (bonded.isConnected) StatusOptimal.copy(alpha = 0.7f) else CockpitOutline
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (bonded.isConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.PhoneAndroid,
                                                contentDescription = bonded.name,
                                                tint = if (bonded.isConnected) StatusOptimal else accent.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (bonded.isConnected) "${bonded.name} • متصل" else "${bonded.name} • اضغط للربط",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (bonded.isConnected) StatusOptimal else TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Bluetooth HFP Call Banner
                activeHfpCall?.let { liveCall ->
                    Surface(
                        color = StatusOptimal.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, StatusOptimal.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_hfp_call_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, tint = StatusOptimal, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = "مكالمة نشطة عبر بلوتوث (${liveCall.deviceName})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = textColors.heading
                                    )
                                    Text(
                                        text = liveCall.number,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = ChakraPetchFontFamily),
                                        color = StatusOptimal
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        hfpClient.terminateActiveCall()
                                        activeHfpCall = null
                                        Toast.makeText(context, "تم إنهاء المكالمة", Toast.LENGTH_SHORT).show()
                                    }
                                    .testTag("end_hfp_call_button"),
                                color = StatusCritical.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StatusCritical)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.CallEnd, contentDescription = "إنهاء المكالمة", tint = StatusCritical, modifier = Modifier.size(18.dp))
                                    Text("إنهاء", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = StatusCritical)
                                }
                            }
                        }
                    }
                }

                // Helpful Guidance Banner when SIM is missing & no BT Phone app is active yet
                callFallbackNotice?.let { (copiedNum, reasonText) ->
                    Surface(
                        color = StatusCaution.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusCaution.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("head_unit_call_help_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = reasonText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColors.heading,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { callFallbackNotice = null },
                                    color = Color.Transparent,
                                    shape = CircleShape
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق التنبيه", tint = textColors.secondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { makeCarDiscoverableForPhone() },
                                    color = accent.primary,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text("إظهار الشاشة لجوالي", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ObsidianBlack)
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { showAppPickerDialog = true },
                                    color = CockpitCardElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f))
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text("اختيار تطبيق بلوتوث السيارة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                    }
                                }
                                val waPkg = callEnv.whatsAppPackage
                                if (waPkg != null && copiedNum.isNotBlank()) {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                HeadUnitCallBridge.launchWhatsAppForNumber(context, copiedNum, waPkg)
                                            },
                                        color = Color(0xFF16A34A).copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.7f))
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                            Text("اتصال عبر واتساب", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                        }
                                    }
                                }
                                if (copiedNum.isNotBlank()) {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                HeadUnitCallBridge.copyNumberToClipboard(context, copiedNum)
                                                Toast.makeText(context, "تم نسخ $copiedNum ✓", Toast.LENGTH_SHORT).show()
                                            }
                                            .testTag("copy_dial_number_button"),
                                        color = CockpitCardElevated,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, CockpitOutline)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الرقم", tint = accent.primary, modifier = Modifier.size(16.dp))
                                            Text("نسخ الرقم", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val secondaryButtonLabel = when {
                    preferredApp != null -> preferredApp.label
                    else -> "اختيار تطبيق"
                }
                val secondaryAction: () -> Unit = {
                    val chosen = preferredApp
                    if (chosen != null) {
                        HeadUnitCallBridge.launchInstalledBtPhoneApp(context, chosen, phoneNumber)
                    } else {
                        showAppPickerDialog = true
                    }
                }
                val whatsAppAction: (() -> Unit)? = callEnv.whatsAppPackage?.let { waPkg ->
                    {
                        HeadUnitCallBridge.launchWhatsAppForNumber(context, phoneNumber, waPkg)
                    }
                }

                if (isWidePane) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DialpadCard(
                            phoneNumber = phoneNumber,
                            glassColor = glassColor,
                            accentPrimary = accent.primary,
                            secondaryLabel = secondaryButtonLabel,
                            onDigit = { phoneNumber += it },
                            onBackspace = { if (phoneNumber.isNotEmpty()) phoneNumber = phoneNumber.dropLast(1) },
                            onClear = { phoneNumber = "" },
                            onCallNow = { triggerCallAction(phoneNumber) },
                            onOpenSystemDial = secondaryAction,
                            onWhatsAppCall = whatsAppAction,
                            modifier = Modifier
                                .weight(0.47f)
                                .fillMaxHeight()
                        )

                        ContactsAndHistoryCard(
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            hasContactsPermission = hasContactsPermission,
                            isLoadingContacts = isLoadingContacts,
                            contacts = filteredContacts,
                            recentCalls = recentCalls,
                            emergencyList = emergencyList,
                            glassColor = glassColor,
                            accentPrimary = accent.primary,
                            onGrantContactsPermission = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                            onFillNumber = { phoneNumber = it },
                            onCallNumber = { num ->
                                phoneNumber = num
                                triggerCallAction(num)
                            },
                            modifier = Modifier
                                .weight(0.53f)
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
                        DialpadCard(
                            phoneNumber = phoneNumber,
                            glassColor = glassColor,
                            accentPrimary = accent.primary,
                            secondaryLabel = secondaryButtonLabel,
                            onDigit = { phoneNumber += it },
                            onBackspace = { if (phoneNumber.isNotEmpty()) phoneNumber = phoneNumber.dropLast(1) },
                            onClear = { phoneNumber = "" },
                            onCallNow = { triggerCallAction(phoneNumber) },
                            onOpenSystemDial = secondaryAction,
                            onWhatsAppCall = whatsAppAction,
                            modifier = Modifier.fillMaxWidth()
                        )

                        ContactsAndHistoryCard(
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            hasContactsPermission = hasContactsPermission,
                            isLoadingContacts = isLoadingContacts,
                            contacts = filteredContacts,
                            recentCalls = recentCalls,
                            emergencyList = emergencyList,
                            glassColor = glassColor,
                            accentPrimary = accent.primary,
                            onGrantContactsPermission = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                            onFillNumber = { phoneNumber = it },
                            onCallNumber = { num ->
                                phoneNumber = num
                                triggerCallAction(num)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 320.dp, max = 420.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialpadCard(
    phoneNumber: String,
    glassColor: Color,
    accentPrimary: Color,
    secondaryLabel: String = "بلوتوث السيارة",
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onCallNow: () -> Unit,
    onOpenSystemDial: () -> Unit,
    onWhatsAppCall: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val rows = remember {
        listOf(
            listOf("1" to "", "2" to "ABC", "3" to "DEF"),
            listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
            listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
            listOf("*" to "", "0" to "+", "#" to "")
        )
    }

    Surface(
        color = glassColor,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, CockpitOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = CockpitCardElevated.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accentPrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (phoneNumber.isNotEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onClear),
                                color = Color.Transparent,
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Close, contentDescription = "مسح الرقم", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Text(
                            text = if (phoneNumber.isEmpty()) "أدخل رقم الهاتف..." else phoneNumber,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (phoneNumber.isEmpty()) TextSecondary else TextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("phone_dial_input")
                        )

                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = onBackspace,
                                    onLongClick = onClear
                                ),
                            color = CockpitCard,
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "حذف رقم",
                                    tint = accentPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { (digit, sub) ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp, max = 60.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .combinedClickable(
                                            onClick = { onDigit(digit) },
                                            onLongClick = { if (digit == "0") onDigit("+") else onDigit(digit) }
                                        )
                                        .testTag("dial_key_${if (digit == "*") "star" else if (digit == "#") "hash" else digit}"),
                                    color = CockpitCardElevated.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CockpitOutline)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = digit,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = ChakraPetchFontFamily,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = TextPrimary
                                        )
                                        if (sub.isNotEmpty()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = accentPrimary.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Call Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onCallNow)
                        .testTag("phone_call_button"),
                    color = Color.Transparent,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.7f))
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF059669), Color(0xFF10B981))
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "اتصال", tint = ObsidianBlack, modifier = Modifier.size(20.dp))
                            Text(
                                text = "اتصال الآن",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ObsidianBlack,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenSystemDial)
                        .testTag("open_system_phone_app_button"),
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accentPrimary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Dialpad, contentDescription = secondaryLabel, tint = accentPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            text = secondaryLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (onWhatsAppCall != null) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onWhatsAppCall)
                            .testTag("whatsapp_call_button"),
                        color = Color(0xFF16A34A).copy(alpha = 0.22f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "واتساب", tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                            Text("واتساب", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsAndHistoryCard(
    activeTab: Int,
    onSelectTab: (Int) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    hasContactsPermission: Boolean,
    isLoadingContacts: Boolean,
    contacts: List<PhoneContactEntry>,
    recentCalls: List<RecentDialEntry>,
    emergencyList: List<EmergencyShortcut>,
    glassColor: Color,
    accentPrimary: Color,
    onGrantContactsPermission: () -> Unit,
    onFillNumber: (String) -> Unit,
    onCallNumber: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = glassColor,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, CockpitOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    Triple(0, "جهات الاتصال (${contacts.size})", Icons.Rounded.Contacts),
                    Triple(1, "سريع وأخيرة", Icons.Rounded.History)
                )
                tabs.forEach { (idx, label, icon) ->
                    val selected = activeTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(idx) }
                            .testTag("phone_tab_$idx"),
                        color = if (selected) accentPrimary else CockpitCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) accentPrimary else CockpitOutline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) ObsidianBlack else accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) ObsidianBlack else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (activeTab == 0) {
                if (!hasContactsPermission) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contacts,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "إظهار جهات الاتصال المحفوظة",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "اسمح بالوصول لجهات الاتصال لعرض الأسماء والاتصال بضغطة زر أثناء القيادة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onGrantContactsPermission)
                                    .testTag("grant_contacts_permission_button"),
                                color = accentPrimary,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                                    Text(
                                        text = "السماح بعرض الأسماء",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ObsidianBlack
                                    )
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        placeholder = { Text("ابحث بالاسم أو الرقم...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = accentPrimary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentPrimary,
                            unfocusedBorderColor = CockpitOutline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isLoadingContacts) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("جاري تحميل جهات الاتصال...", style = MaterialTheme.typography.bodyMedium, color = accentPrimary)
                        }
                    } else if (contacts.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (searchQuery.isBlank()) "لا توجد جهات اتصال محفوظة في هذه الشاشة — يمكنك الاتصال عبر لوحة الأرقام" else "لا توجد نتائج مطابقة للبحث",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(contacts, key = { it.id }) { contact ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onFillNumber(contact.number) },
                                    color = CockpitCardElevated.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CockpitOutline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(accentPrimary.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Person, contentDescription = null, tint = accentPrimary, modifier = Modifier.size(18.dp))
                                            }
                                            Column {
                                                Text(
                                                    text = contact.name,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = contact.number,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = ChakraPetchFontFamily,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = TextSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { onCallNumber(contact.number) },
                                            color = StatusOptimal.copy(alpha = 0.18f),
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, StatusOptimal.copy(alpha = 0.6f))
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.Call, contentDescription = "اتصال بـ ${contact.name}", tint = StatusOptimal, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text("أرقام الطوارئ والخدمة السريعة:", style = MaterialTheme.typography.labelMedium, color = accentPrimary)
                    }
                    items(emergencyList.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { item ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onCallNumber(item.number) },
                                    color = item.color.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, item.color.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(item.icon, contentDescription = item.title, tint = item.color, modifier = Modifier.size(20.dp))
                                        Column {
                                            Text(item.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1)
                                            Text(
                                                text = item.number,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = ChakraPetchFontFamily),
                                                color = item.color
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("المكالمات الصادرة الأخيرة:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                    if (recentCalls.isEmpty()) {
                        item {
                            Text(
                                text = "لا توجد مكالمات مسجلة في هذه الجلسة بعد",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    } else {
                        items(recentCalls) { rec ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onCallNumber(rec.number) },
                                color = CockpitCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CockpitOutline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(rec.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text(
                                            text = rec.number,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = ChakraPetchFontFamily),
                                            color = TextSecondary
                                        )
                                    }
                                    Icon(Icons.Rounded.Call, contentDescription = "إعادة الاتصال", tint = StatusOptimal)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun loadDevicePhoneContacts(context: Context): List<PhoneContactEntry> {
    val result = mutableListOf<PhoneContactEntry>()
    val seenNumbers = HashSet<String>()
    try {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && result.size < 250) {
                val id = if (idIdx >= 0) cursor.getString(idIdx) ?: "${result.size}" else "${result.size}"
                val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                val rawNum = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
                val dedupeKey = rawNum.filter { it.isDigit() || it == '+' }
                if (name.isNotBlank() && dedupeKey.isNotBlank() && seenNumbers.add(dedupeKey)) {
                    result.add(PhoneContactEntry(id = id, name = name, number = rawNum))
                }
            }
        }
    } catch (_: SecurityException) {
        return emptyList()
    } catch (_: Exception) {
        return emptyList()
    }
    return result
}
