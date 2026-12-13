package com.example.data.phone

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

enum class HeadUnitPhoneAppCategory(val titleAr: String) {
    OEM_BT_PHONE("بلوتوث السيارة"),
    CARPLAY_BRIDGE("ربط الجوال / CarPlay"),
    VOIP_CALL("اتصال إنترنت / واتساب"),
    SYSTEM_TELECOM("هاتف النظام")
}

data class HeadUnitBtPhoneApp(
    val packageName: String,
    val label: String,
    val category: HeadUnitPhoneAppCategory = HeadUnitPhoneAppCategory.OEM_BT_PHONE
)

data class BondedPhoneCandidate(
    val name: String,
    val address: String,
    val isConnected: Boolean
)

data class HeadUnitCallEnvironment(
    val isBluetoothEnabled: Boolean = false,
    val adapterDisplayName: String = "",
    val hasSimOrTelecomAccount: Boolean = false,
    val bondedPhones: List<BondedPhoneCandidate> = emptyList(),
    val connectedBtPhoneNames: List<String> = emptyList(),
    val installedBtPhoneApps: List<HeadUnitBtPhoneApp> = emptyList(),
    val whatsAppPackage: String? = null
)

data class ActiveHfpCallInfo(
    val number: String,
    val deviceName: String
)

enum class HfpDialOutcome {
    PLACED,
    NO_CONNECTED_HFP_DEVICE,
    BLOCKED_BY_ROM_PERMISSION,
    FAILED
}

data class HfpDialAttempt(
    val outcome: HfpDialOutcome,
    val activeCall: ActiveHfpCallInfo? = null
)

private const val PROFILE_HEADSET_CLIENT = 16
private const val PROFILE_A2DP_SINK = 11

private val SIM_ONLY_DIALER_PACKAGES = setOf(
    "com.android.dialer",
    "com.google.android.dialer",
    "com.samsung.android.dialer",
    "com.android.phone",
    "com.android.server.telecom",
    "com.google.android.contacts"
)

private val OEM_BT_PACKAGE_HINTS = listOf(
    "syu.bt",
    "tw.bt",
    "ts.bt",
    "qf.bt",
    "nwd.bt",
    "xyauto.bt",
    "forfan",
    "btphone",
    "btdialer",
    "btcall",
    "carbt",
    "bluetoothphone",
    "goodocom",
    "gocsdk",
    "microntek.bluetooth",
    "autochips.bluetooth",
    "hct.bluetooth",
    "szchoiceway",
    "winca",
    "jancar",
    "bosen"
)

private val CARPLAY_BRIDGE_HINTS = listOf(
    "zlink",
    "tlink",
    "carlink",
    "speedplay",
    "autokit",
    "phonemirror",
    "carletter",
    "carbit",
    "easyconn",
    "ecar",
    "headunit",
    "carlife",
    "androidauto",
    "projection.gearhead"
)

private val VOIP_PACKAGES = setOf(
    "com.whatsapp",
    "com.whatsapp.w4b",
    "org.telegram.messenger",
    "im.thebot.messenger"
)

private val MUSIC_ONLY_HINTS = listOf(
    "btmusic",
    "a2dp",
    "music",
    "موسيقى"
)

fun cleanDialablePhoneNumber(raw: String): String =
    raw.trim().filterIndexed { idx, ch ->
        ch.isDigit() || ch == '*' || ch == '#' || (ch == '+' && idx == 0)
    }

fun formatWhatsAppPhoneDigits(raw: String): String {
    val digitsOnly = raw.trim().filter { it.isDigit() }
    if (digitsOnly.isEmpty()) return ""
    return when {
        digitsOnly.startsWith("00") && digitsOnly.length > 4 -> digitsOnly.drop(2)
        digitsOnly.startsWith("05") && digitsOnly.length == 10 -> "966" + digitsOnly.drop(1)
        digitsOnly.startsWith("5") && digitsOnly.length == 9 -> "966$digitsOnly"
        else -> digitsOnly
    }
}

fun isObdOrAccessoryBluetoothName(name: String): Boolean {
    val trimmed = name.trim()
    if (trimmed.isBlank()) return true
    val lower = trimmed.lowercase()
    return lower.contains("obd") ||
        lower.contains("elm") ||
        lower.contains("vlink") ||
        lower.contains("vgate") ||
        lower.contains("veepeak") ||
        lower.contains("carista") ||
        lower.contains("konnwei")
}

fun classifyHeadUnitPhonePackage(
    packageName: String,
    label: String,
    selfPackageName: String,
    hasSimAccount: Boolean
): HeadUnitPhoneAppCategory? {
    if (packageName == selfPackageName) return null
    val pkgLower = packageName.lowercase()
    val labelLower = label.lowercase()

    if (MUSIC_ONLY_HINTS.any { hint -> pkgLower.contains(hint) || labelLower.contains(hint) }) {
        return null
    }

    if (packageName in SIM_ONLY_DIALER_PACKAGES) {
        return if (hasSimAccount) HeadUnitPhoneAppCategory.SYSTEM_TELECOM else null
    }

    if (pkgLower in VOIP_PACKAGES) {
        return HeadUnitPhoneAppCategory.VOIP_CALL
    }

    if (CARPLAY_BRIDGE_HINTS.any { hint -> pkgLower.contains(hint) || labelLower.contains(hint) }) {
        return HeadUnitPhoneAppCategory.CARPLAY_BRIDGE
    }

    val isOemBtPkg = OEM_BT_PACKAGE_HINTS.any { pkgLower.contains(it) } ||
        (pkgLower.contains(".bt") && !pkgLower.contains("music") && !pkgLower.contains("audio")) ||
        (pkgLower.contains("bluetooth") && !pkgLower.contains("settings") && !pkgLower.contains("music"))
    val isOemBtLabel = (labelLower.contains("bt") && (labelLower.contains("phone") || labelLower.contains("call") || labelLower.contains("dial"))) ||
        labelLower == "bluetooth" ||
        labelLower == "bt phone" ||
        label == "بلوتوث" ||
        label == "الهاتف" ||
        label.contains("هاتف البلوتوث") ||
        label.contains("اتصال بلوتوث") ||
        (label.contains("بلوتوث") && (label.contains("هاتف") || label.contains("اتصال")))

    if (isOemBtPkg || isOemBtLabel) {
        return HeadUnitPhoneAppCategory.OEM_BT_PHONE
    }

    return null
}

object HeadUnitCallBridge {

    fun copyNumberToClipboard(context: Context, number: String): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText("phone_number", number))
            true
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun loadBondedPhones(context: Context): List<BondedPhoneCandidate> {
        return try {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return emptyList()
            val adapter = manager.adapter ?: return emptyList()
            if (!adapter.isEnabled) return emptyList()

            val gattAndHeadsetConnectedAddresses = listOf(
                BluetoothProfile.HEADSET,
                BluetoothProfile.A2DP,
                BluetoothProfile.GATT
            ).flatMap { profile ->
                runCatching { manager.getConnectedDevices(profile).mapNotNull { it.address } }.getOrDefault(emptyList())
            }.toSet()

            val isConnectedMethod = runCatching { BluetoothDevice::class.java.getMethod("isConnected") }.getOrNull()

            adapter.bondedDevices.orEmpty()
                .mapNotNull { device ->
                    val name = runCatching { device.name }.getOrNull()?.trim().orEmpty()
                    val addr = runCatching { device.address }.getOrNull()?.trim().orEmpty()
                    if (name.isBlank() || addr.isBlank() || isObdOrAccessoryBluetoothName(name)) {
                        return@mapNotNull null
                    }
                    val connectedByMethod = isConnectedMethod?.let { m ->
                        runCatching { m.invoke(device) as? Boolean == true }.getOrDefault(false)
                    } ?: false
                    val isConnected = connectedByMethod || addr in gattAndHeadsetConnectedAddresses
                    BondedPhoneCandidate(
                        name = name,
                        address = addr,
                        isConnected = isConnected
                    )
                }
                .distinctBy { it.address }
                .sortedWith(compareByDescending<BondedPhoneCandidate> { it.isConnected }.thenBy { it.name })
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun detectCallingEnvironment(context: Context): HeadUnitCallEnvironment {
        val hasSim = try {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val simReady = tm?.simState == TelephonyManager.SIM_STATE_READY
            val telecomHasAccount = run {
                val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                if (telecom != null) {
                    runCatching {
                        val hasReadPhoneState = ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.READ_PHONE_STATE
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasReadPhoneState) {
                            telecom.callCapablePhoneAccounts.isNotEmpty()
                        } else {
                            simReady
                        }
                    }.getOrDefault(simReady)
                } else {
                    simReady
                }
            }
            simReady || telecomHasAccount
        } catch (_: Exception) {
            false
        }

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = runCatching { btManager?.adapter }.getOrNull()
        val isBtEnabled = runCatching { adapter?.isEnabled == true }.getOrDefault(false)
        val adapterName = runCatching { adapter?.name?.trim().orEmpty() }.getOrDefault("")

        val bondedPhones = loadBondedPhones(context)
        val connectedNames = bondedPhones.filter { it.isConnected }.map { it.name }
        val btPhoneApps = discoverHeadUnitBtPhoneApps(context, hasSim)
        val waPkg = findInstalledWhatsAppPackage(context)

        return HeadUnitCallEnvironment(
            isBluetoothEnabled = isBtEnabled,
            adapterDisplayName = adapterName,
            hasSimOrTelecomAccount = hasSim,
            bondedPhones = bondedPhones,
            connectedBtPhoneNames = connectedNames,
            installedBtPhoneApps = btPhoneApps,
            whatsAppPackage = waPkg
        )
    }

    fun findInstalledWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        val candidates = listOf("com.whatsapp", "com.whatsapp.w4b")
        return candidates.firstOrNull { pkg ->
            runCatching { pm.getLaunchIntentForPackage(pkg) != null }.getOrDefault(false)
        }
    }

    fun discoverHeadUnitBtPhoneApps(context: Context, hasSimAccount: Boolean = false): List<HeadUnitBtPhoneApp> {
        return try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(mainIntent, 0)
            resolved.mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                val category = classifyHeadUnitPhonePackage(
                    packageName = pkg,
                    label = label,
                    selfPackageName = context.packageName,
                    hasSimAccount = hasSimAccount
                ) ?: return@mapNotNull null
                HeadUnitBtPhoneApp(
                    packageName = pkg,
                    label = label.ifBlank { pkg },
                    category = category
                )
            }
                .distinctBy { it.packageName }
                .sortedBy { it.category.ordinal }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadAllAppCandidatesForPhonePicker(
        context: Context,
        hasSimAccount: Boolean
    ): List<HeadUnitBtPhoneApp> {
        return try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(mainIntent, 0)
            resolved.mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm).toString().trim().ifBlank { pkg }
                val category = classifyHeadUnitPhonePackage(
                    packageName = pkg,
                    label = label,
                    selfPackageName = context.packageName,
                    hasSimAccount = hasSimAccount
                ) ?: HeadUnitPhoneAppCategory.OEM_BT_PHONE
                val priority = when {
                    classifyHeadUnitPhonePackage(pkg, label, context.packageName, hasSimAccount) != null ->
                        category.ordinal
                    pkg in SIM_ONLY_DIALER_PACKAGES -> 8
                    else -> 5
                }
                priority to HeadUnitBtPhoneApp(packageName = pkg, label = label, category = category)
            }
                .distinctBy { it.second.packageName }
                .sortedWith(compareBy<Pair<Int, HeadUnitBtPhoneApp>> { it.first }.thenBy { it.second.label })
                .map { it.second }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun findAppByPackage(context: Context, packageName: String, hasSimAccount: Boolean): HeadUnitBtPhoneApp? {
        if (packageName.isBlank()) return null
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            val label = pm.getApplicationLabel(appInfo).toString().trim().ifBlank { packageName }
            val cat = classifyHeadUnitPhonePackage(packageName, label, context.packageName, hasSimAccount)
                ?: HeadUnitPhoneAppCategory.OEM_BT_PHONE
            HeadUnitBtPhoneApp(packageName = packageName, label = label, category = cat)
        } catch (_: Exception) {
            null
        }
    }

    fun launchWhatsAppForNumber(context: Context, number: String, whatsAppPkg: String): Boolean {
        val cleaned = cleanDialablePhoneNumber(number)
        if (cleaned.isNotBlank()) {
            copyNumberToClipboard(context, cleaned)
        }
        val waDigits = formatWhatsAppPhoneDigits(cleaned)
        if (waDigits.isNotBlank()) {
            try {
                val waUriIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waDigits")).apply {
                    setPackage(whatsAppPkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(waUriIntent)
                return true
            } catch (_: Exception) {
            }
            try {
                val waSchemeIntent = Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://send?phone=$waDigits")).apply {
                    setPackage(whatsAppPkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(waSchemeIntent)
                return true
            } catch (_: Exception) {
            }
        }
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage(whatsAppPkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launch != null) {
                context.startActivity(launch)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun launchInstalledBtPhoneApp(context: Context, app: HeadUnitBtPhoneApp, number: String): Boolean {
        val cleaned = cleanDialablePhoneNumber(number)
        if (app.packageName == "com.whatsapp" || app.packageName == "com.whatsapp.w4b") {
            return launchWhatsAppForNumber(context, cleaned, app.packageName)
        }

        if (cleaned.isNotBlank()) {
            copyNumberToClipboard(context, cleaned)
            try {
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(cleaned)}")).apply {
                    setPackage(app.packageName)
                    putExtra("number", cleaned)
                    putExtra("phone_number", cleaned)
                    putExtra("dial_number", cleaned)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (dialIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(dialIntent)
                    return true
                }
            } catch (_: Exception) {
            }
        }
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                if (cleaned.isNotBlank()) {
                    putExtra("number", cleaned)
                    putExtra("phone_number", cleaned)
                    putExtra("dial_number", cleaned)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launch != null) {
                context.startActivity(launch)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun openSystemPhoneAppUnsafe(context: Context, number: String, useDirectCall: Boolean): Boolean {
        val cleaned = cleanDialablePhoneNumber(number)
        return try {
            val intent = if (cleaned.isNotBlank()) {
                val action = if (useDirectCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
                Intent(action, Uri.parse("tel:${Uri.encode(cleaned)}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                Intent(Intent.ACTION_DIAL).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}

class HeadUnitBluetoothHfpClient(private val context: Context) {
    private var adapter: BluetoothAdapter? = null
    private var hfpProxy: BluetoothProfile? = null
    private var a2dpSinkProxy: BluetoothProfile? = null
    private var listener: BluetoothProfile.ServiceListener? = null

    @Volatile
    var hfpBlockedByRom: Boolean = false
        private set

    @SuppressLint("MissingPermission")
    fun bind() {
        if (hfpProxy != null && a2dpSinkProxy != null) return
        try {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return
            val btAdapter = manager.adapter ?: return
            adapter = btAdapter
            val serviceListener = listener ?: object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, p: BluetoothProfile?) {
                    when (profile) {
                        PROFILE_HEADSET_CLIENT -> hfpProxy = p
                        PROFILE_A2DP_SINK -> a2dpSinkProxy = p
                    }
                }

                override fun onServiceDisconnected(profile: Int) {
                    when (profile) {
                        PROFILE_HEADSET_CLIENT -> hfpProxy = null
                        PROFILE_A2DP_SINK -> a2dpSinkProxy = null
                    }
                }
            }.also { listener = it }

            if (hfpProxy == null) {
                runCatching { btAdapter.getProfileProxy(context, serviceListener, PROFILE_HEADSET_CLIENT) }
            }
            if (a2dpSinkProxy == null) {
                runCatching { btAdapter.getProfileProxy(context, serviceListener, PROFILE_A2DP_SINK) }
            }
        } catch (_: Throwable) {
        }
    }

    @SuppressLint("MissingPermission")
    fun hasConnectedHfpDevice(): Boolean {
        val activeProxy = hfpProxy ?: return false
        return try {
            activeProxy.connectedDevices.isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun getConnectedDeviceNames(): List<String> {
        val fromHfp = runCatching { hfpProxy?.connectedDevices.orEmpty().mapNotNull { it.name?.trim() } }.getOrDefault(emptyList())
        val fromSink = runCatching { a2dpSinkProxy?.connectedDevices.orEmpty().mapNotNull { it.name?.trim() } }.getOrDefault(emptyList())
        return (fromHfp + fromSink).filter { it.isNotBlank() && !isObdOrAccessoryBluetoothName(it) }.distinct()
    }

    @SuppressLint("MissingPermission")
    fun connectPhoneByAddress(address: String): Boolean {
        val btAdapter = adapter ?: (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter ?: return false
        val device = runCatching { btAdapter.bondedDevices.orEmpty().firstOrNull { it.address.equals(address, ignoreCase = true) } }.getOrNull()
            ?: return false

        var requestedAny = false
        listOfNotNull(hfpProxy, a2dpSinkProxy).forEach { proxy ->
            runCatching {
                val connectMethod = proxy.javaClass.getMethod("connect", BluetoothDevice::class.java)
                val ok = connectMethod.invoke(proxy, device) as? Boolean ?: false
                if (ok) requestedAny = true
            }
        }
        return requestedAny
    }

    @SuppressLint("MissingPermission")
    fun dialNumber(number: String): HfpDialAttempt {
        val cleaned = cleanDialablePhoneNumber(number)
        if (cleaned.isBlank()) return HfpDialAttempt(HfpDialOutcome.FAILED)
        val activeProxy = hfpProxy ?: return HfpDialAttempt(HfpDialOutcome.NO_CONNECTED_HFP_DEVICE)
        return try {
            val devices = activeProxy.connectedDevices
            val device: BluetoothDevice = devices.firstOrNull()
                ?: return HfpDialAttempt(HfpDialOutcome.NO_CONNECTED_HFP_DEVICE)
            val devName = runCatching { device.name }.getOrNull().orEmpty().ifBlank { "الجوال المرتبط" }
            val proxyClass = activeProxy.javaClass

            val dialStringMethod = runCatching {
                proxyClass.getMethod("dial", BluetoothDevice::class.java, String::class.java)
            }.getOrNull()
            if (dialStringMethod != null) {
                val result = dialStringMethod.invoke(activeProxy, device, cleaned)
                if (result != false) {
                    hfpBlockedByRom = false
                    return HfpDialAttempt(
                        outcome = HfpDialOutcome.PLACED,
                        activeCall = ActiveHfpCallInfo(number = cleaned, deviceName = devName)
                    )
                }
            }

            val dialUriMethod = runCatching {
                proxyClass.getMethod("dial", BluetoothDevice::class.java, Uri::class.java)
            }.getOrNull()
            if (dialUriMethod != null) {
                val result = dialUriMethod.invoke(activeProxy, device, Uri.fromParts("tel", cleaned, null))
                if (result != false) {
                    hfpBlockedByRom = false
                    return HfpDialAttempt(
                        outcome = HfpDialOutcome.PLACED,
                        activeCall = ActiveHfpCallInfo(number = cleaned, deviceName = devName)
                    )
                }
            }
            HfpDialAttempt(HfpDialOutcome.FAILED)
        } catch (ite: java.lang.reflect.InvocationTargetException) {
            if (ite.targetException is SecurityException) {
                hfpBlockedByRom = true
                HfpDialAttempt(HfpDialOutcome.BLOCKED_BY_ROM_PERMISSION)
            } else {
                HfpDialAttempt(HfpDialOutcome.FAILED)
            }
        } catch (_: SecurityException) {
            hfpBlockedByRom = true
            HfpDialAttempt(HfpDialOutcome.BLOCKED_BY_ROM_PERMISSION)
        } catch (_: Throwable) {
            HfpDialAttempt(HfpDialOutcome.FAILED)
        }
    }

    @SuppressLint("MissingPermission")
    fun terminateActiveCall(): Boolean {
        val activeProxy = hfpProxy ?: return false
        return try {
            val device = activeProxy.connectedDevices.firstOrNull() ?: return false
            val proxyClass = activeProxy.javaClass
            val getCalls = runCatching {
                proxyClass.getMethod("getCurrentCalls", BluetoothDevice::class.java)
            }.getOrNull()
            val calls = (getCalls?.invoke(activeProxy, device) as? List<*>)?.filterNotNull().orEmpty()
            val terminateMethod = proxyClass.methods.firstOrNull {
                it.name == "terminateCall" && it.parameterTypes.size == 2
            }
            if (calls.isNotEmpty() && terminateMethod != null) {
                terminateMethod.invoke(activeProxy, device, calls.first())
                return true
            }
            val rejectMethod = runCatching {
                proxyClass.getMethod("rejectCall", BluetoothDevice::class.java)
            }.getOrNull()
            if (rejectMethod != null) {
                rejectMethod.invoke(activeProxy, device)
                return true
            }
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun release() {
        try {
            hfpProxy?.let { adapter?.closeProfileProxy(PROFILE_HEADSET_CLIENT, it) }
            a2dpSinkProxy?.let { adapter?.closeProfileProxy(PROFILE_A2DP_SINK, it) }
        } catch (_: Throwable) {
        } finally {
            hfpProxy = null
            a2dpSinkProxy = null
            listener = null
        }
    }
}
