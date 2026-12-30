package com.example.data.telemetry

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale
import java.util.UUID

enum class ObdAdapterType(
    val id: String,
    val titleAr: String,
    val subtitleAr: String
) {
    AUTO_SMART("auto", "تلقائي ذكي (الكل)", "يتعرف على vLinker و OBDLink و ELM327 و BLE و Wi-Fi تلقائياً"),
    ELM327_V15("elm327_15", "ELM327 v1.5 بلوتوث", "يدعم القطع القياسية عبر SPP Bluetooth"),
    VLINKER_OBDLINK("vlinker", "vLinker / OBDLink", "مثالي لجميع السيارات الحديثة لقراءة المحرك والقير والإطارات"),
    BLE_GATT("ble", "OBD-II BLE (4.0/5.0)", "مثل Veepeak و Vgate iCar BLE بدون اقتران قديم"),
    WIFI_TCP("wifi", "قطعة OBD-II واي فاي", "اتصال مباشر عبر 192.168.0.10:35000");

    companion object {
        fun fromId(id: String): ObdAdapterType =
            entries.firstOrNull { it.id == id } ?: AUTO_SMART
    }
}

enum class ObdConnectionStatus(val labelAr: String) {
    DISCONNECTED("بدون قطعة (وضع قياسي)"),
    SCANNING("جاري البحث عن قطعة OBD..."),
    CONNECTING("جاري الاتصال بكمبيوتر السيارة..."),
    CONNECTED("متصل بكمبيوتر السيارة مباشر"),
    ERROR("تعذر الاتصال بالقطعة — يعمل بالوضع القياسي")
}

data class ObdDeviceCandidate(
    val name: String,
    val address: String,
    val adapterType: ObdAdapterType,
    val isBonded: Boolean
)

data class TpmsQuadReading(
    val flPsi: Int,
    val frPsi: Int,
    val rlPsi: Int,
    val rrPsi: Int,
    val flTempC: Int = 32,
    val frTempC: Int = 32,
    val rlTempC: Int = 32,
    val rrTempC: Int = 32
)

data class ObdLiveSnapshot(
    val status: ObdConnectionStatus = ObdConnectionStatus.DISCONNECTED,
    val activeAdapterType: ObdAdapterType = ObdAdapterType.AUTO_SMART,
    val connectedDeviceName: String? = null,
    val connectedAddress: String? = null,
    val chipIdentifier: String? = null,
    val speedKmh: Int? = null,
    val rpm: Int? = null,
    val engineTempC: Int? = null,
    val gearboxTempC: Int? = null,
    val batteryVolts: Float? = null,
    val fuelPercent: Int? = null,
    val tpmsReading: TpmsQuadReading? = null,
    val vehicleVin: String? = null,
    val lastDataMillis: Long = 0L,
    val lastErrorAr: String? = null
) {
    val isConnected: Boolean get() = status == ObdConnectionStatus.CONNECTED
    val hasFreshEngineTemp: Boolean get() = isConnected && engineTempC != null
    val hasFreshGearboxTemp: Boolean get() = isConnected && gearboxTempC != null
    val hasFreshTpms: Boolean get() = isConnected && tpmsReading != null
}

// =====================================================================
// Pure Kotlin Protocol Parsers (ELM327 / OBD-II + HAVAL H9 GWM/ZF CAN)
// =====================================================================

private val WIFI_OBD_MDNS_REGEX = Regex("^[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.local$", RegexOption.IGNORE_CASE)
private val WIFI_OBD_IPV4_OCTET_REGEX = Regex("^(?:0|[1-9][0-9]{0,2})$")

fun isValidObdWifiHost(rawHost: String): Boolean {
    val host = rawHost.trim()
    if (host.isEmpty() || host.length > 64 || host.startsWith(".") || host.endsWith(".") || host.contains("..")) {
        return false
    }
    if (WIFI_OBD_MDNS_REGEX.matches(host)) {
        return true
    }
    val parts = host.split('.')
    if (parts.size != 4) return false
    if (parts.any { !WIFI_OBD_IPV4_OCTET_REGEX.matches(it) }) return false
    val octets = parts.map { it.toIntOrNull() ?: return false }
    if (octets.any { it !in 0..255 }) return false
    val first = octets[0]
    val second = octets[1]
    return when {
        first == 10 -> true
        first == 192 && second == 168 -> true
        first == 172 && second in 16..31 -> true
        else -> false
    }
}

fun isLikelyObdDeviceName(name: String?): Boolean {
    val n = name?.trim()?.lowercase(Locale.US) ?: return false
    if (n.isEmpty()) return false
    val keywords = listOf(
        "obd", "elm", "vlinker", "vgate", "icar", "veepeak", "konnwei",
        "obdlink", "bafx", "carista", "foxwell", "launch", "thinkdiag",
        "scan", "canbus", "gwm", "haval", "ancel", "viecar", "kw90"
    )
    return keywords.any { n.contains(it) }
}

fun detectObdAdapterProfile(deviceName: String?, address: String? = null): ObdAdapterType {
    val n = deviceName?.trim()?.lowercase(Locale.US).orEmpty()
    val addr = address?.trim()?.lowercase(Locale.US).orEmpty()
    if (addr.contains(".") || n.contains("wifi") || n.contains("wi-fi")) {
        return ObdAdapterType.WIFI_TCP
    }
    return when {
        n.contains("vlinker") || n.contains("obdlink") || n.contains("stpx") || n.contains("mx+") ->
            ObdAdapterType.VLINKER_OBDLINK
        n.contains("ble") || n.contains("veepeak") || n.contains("ios") || n.contains("icar pro") ->
            ObdAdapterType.BLE_GATT
        else -> ObdAdapterType.ELM327_V15
    }
}

fun parseElmHexBytes(rawResponse: String): List<Int> {
    if (rawResponse.isBlank()) return emptyList()
    val cleaned = rawResponse
        .uppercase(Locale.US)
        .replace("SEARCHING...", " ")
        .replace("NO DATA", " ")
        .replace("UNABLE TO CONNECT", " ")
        .replace("CAN ERROR", " ")
        .replace("BUS INIT", " ")
        .replace("STOPPED", " ")
        .replace("OK", " ")
        .replace(">", " ")

    val hexTokens = mutableListOf<Int>()
    for (line in cleaned.lines()) {
        var compact = line.replace(" ", "").trim()
        // Ignore non-hex status lines or 3-char CAN header prefix when ATH1 is active (e.g., 7E804410564)
        if (compact.length >= 9 && (compact.startsWith("7E") || compact.startsWith("75") || compact.startsWith("72"))) {
            compact = compact.drop(3)
            // Drop ISO-TP single-frame length byte if matched (e.g. 04 41 ...)
            if (compact.length >= 6 && compact.startsWith("0")) {
                compact = compact.drop(2)
            }
        }
        val hexOnly = compact.filter { it in '0'..'9' || it in 'A'..'F' }
        if (hexOnly.length < 4 || hexOnly.length % 2 != 0) continue
        for (i in 0 until hexOnly.length step 2) {
            hexOnly.substring(i, i + 2).toIntOrNull(16)?.let { hexTokens.add(it) }
        }
        if (hexTokens.isNotEmpty()) break
    }
    return hexTokens
}

fun parseEngineCoolantTempC(bytes: List<Int>): Int? {
    val idx = findPidPairIndex(bytes, 0x41, 0x05) ?: return null
    val rawA = bytes.getOrNull(idx + 2) ?: return null
    val temp = rawA - 40
    return temp.takeIf { it in -40..150 }
}

fun parseEngineRpm(bytes: List<Int>): Int? {
    val idx = findPidPairIndex(bytes, 0x41, 0x0C) ?: return null
    val a = bytes.getOrNull(idx + 2) ?: return null
    val b = bytes.getOrNull(idx + 3) ?: return null
    val rpm = ((a * 256) + b) / 4
    return rpm.takeIf { it in 0..9000 }
}

fun parseVehicleSpeedKmh(bytes: List<Int>): Int? {
    val idx = findPidPairIndex(bytes, 0x41, 0x0D) ?: return null
    val a = bytes.getOrNull(idx + 2) ?: return null
    return a.takeIf { it in 0..255 }
}

fun parseFuelLevelPercent(bytes: List<Int>): Int? {
    val idx = findPidPairIndex(bytes, 0x41, 0x2F) ?: return null
    val a = bytes.getOrNull(idx + 2) ?: return null
    return ((a * 100) / 255).coerceIn(0, 100)
}

fun parseControlModuleVoltage(bytes: List<Int>): Float? {
    val idx = findPidPairIndex(bytes, 0x41, 0x42) ?: return null
    val a = bytes.getOrNull(idx + 2) ?: return null
    val b = bytes.getOrNull(idx + 3) ?: return null
    val volts = ((a * 256) + b) / 1000f
    return volts.takeIf { it in 7.0f..18.0f }
}

fun parseAtRvVoltage(rawResponse: String): Float? {
    val match = Regex("""(\d{1,2}\.\d{1,2})\s*V?""", RegexOption.IGNORE_CASE).find(rawResponse)
        ?: return null
    val v = match.groupValues[1].toFloatOrNull() ?: return null
    return v.takeIf { it in 7.0f..18.5f }
}

/**
 * Parses Gearbox / Transmission fluid temperature from SAE Mode 01 (PID FE) or UDS Mode 22 (62 xx yy val)
 * used on ZF 8HP (HAVAL H9 2022) and standard OBD-II TCU modules.
 */
fun parseGearboxTempC(bytes: List<Int>): Int? {
    val udsIdx = findUdsDidIndex(bytes)
    if (udsIdx != null) {
        val raw = bytes.getOrNull(udsIdx + 3) ?: return null
        val temp = raw - 40
        if (temp in -30..155) return temp
    }
    val mode01Idx = findPidPairIndex(bytes, 0x41, 0xFE)
    if (mode01Idx != null) {
        val raw = bytes.getOrNull(mode01Idx + 2) ?: return null
        val temp = raw - 40
        if (temp in -30..155) return temp
    }
    return null
}

/**
 * Parses SAE OBD-II Mode 09 PID 02 (49 02 01 ...) multi-frame or single-frame ASCII VIN responses.
 */
fun parseObdMode09Vin(rawResponse: String): String? {
    if (rawResponse.isBlank()) return null
    val cleaned = rawResponse
        .uppercase(Locale.US)
        .replace("SEARCHING...", " ")
        .replace("NO DATA", " ")
        .replace("UNABLE TO CONNECT", " ")
        .replace("CAN ERROR", " ")
        .replace("STOPPED", " ")
        .replace("OK", " ")
        .replace(">", " ")

    val hexBytes = mutableListOf<Int>()
    for (rawLine in cleaned.lines()) {
        var line = rawLine.trim()
        if (line.isEmpty()) continue
        // Strip ISO-TP multi-frame line prefix like "0:" "1:" "2:"
        val colonIdx = line.indexOf(':')
        if (colonIdx in 1..3) {
            line = line.substring(colonIdx + 1).trim()
        }
        var compact = line.replace(" ", "")
        // Skip total length line such as "014"
        if (compact.length == 3 && compact.all { it in '0'..'9' || it in 'A'..'F' }) continue
        // Strip 3-char CAN header if ATH1 is active (e.g., 7E8...)
        if (compact.length >= 10 && compact.startsWith("7E")) {
            compact = compact.drop(3)
        }
        val hexOnly = compact.filter { it in '0'..'9' || it in 'A'..'F' }
        if (hexOnly.length < 2 || hexOnly.length % 2 != 0) continue
        for (i in 0 until hexOnly.length step 2) {
            hexOnly.substring(i, i + 2).toIntOrNull(16)?.let { hexBytes.add(it) }
        }
    }
    if (hexBytes.size < 17) return null

    // Find Mode 09 PID 02 header (0x49, 0x02) and skip frame counter byte (0x01)
    var startIndex = 0
    for (i in 0 until hexBytes.size - 2) {
        if (hexBytes[i] == 0x49 && hexBytes[i + 1] == 0x02) {
            startIndex = if (hexBytes.getOrNull(i + 2) in 0x00..0x05) i + 3 else i + 2
            break
        }
    }

    val ascii = StringBuilder()
    for (i in startIndex until hexBytes.size) {
        val b = hexBytes[i]
        if (b in 0x30..0x39 || b in 0x41..0x5A) {
            val ch = b.toChar()
            if (ch != 'I' && ch != 'O' && ch != 'Q') {
                ascii.append(ch)
            }
        }
    }
    val candidate = ascii.toString()
    if (candidate.length < 17) return null
    val vin = candidate.take(17)
    return vin.takeIf { com.example.data.advisor.VehicleVinDecoder.isValidVinFormat(it) }
}

/**
 * Parses GWM / HAVAL UDS TPMS response (62 xx yy P_FL P_FR P_RL P_RR [T_FL T_FR T_RL T_RR]).
 * Supports both raw PSI bytes (20..60) and GWM kPa/0.145 scaled bytes (e.g., byte * 2 -> kPa -> PSI).
 */
fun parseTpmsQuadFrame(bytes: List<Int>): TpmsQuadReading? {
    val udsIdx = findUdsDidIndex(bytes) ?: return null
    if (bytes.size < udsIdx + 7) return null
    val p1 = scaleTpmsByteToPsi(bytes[udsIdx + 3]) ?: return null
    val p2 = scaleTpmsByteToPsi(bytes[udsIdx + 4]) ?: return null
    val p3 = scaleTpmsByteToPsi(bytes[udsIdx + 5]) ?: return null
    val p4 = scaleTpmsByteToPsi(bytes[udsIdx + 6]) ?: return null

    fun parseWheelTemp(offset: Int): Int {
        val raw = bytes.getOrNull(udsIdx + offset) ?: return 32
        val t = raw - 40
        return if (t in 0..90) t else 32
    }

    return TpmsQuadReading(
        flPsi = p1,
        frPsi = p2,
        rlPsi = p3,
        rrPsi = p4,
        flTempC = parseWheelTemp(7),
        frTempC = parseWheelTemp(8),
        rlTempC = parseWheelTemp(9),
        rrTempC = parseWheelTemp(10)
    )
}

private fun scaleTpmsByteToPsi(rawByte: Int): Int? {
    if (rawByte == 0xFF || rawByte == 0) return null
    // Some BCM modules encode direct PSI (15..65); GWM CAN often encodes 1.38 kPa/bit or 2 kPa/bit
    return when {
        rawByte in 15..62 -> rawByte
        rawByte in 70..220 -> (rawByte * 2.0 * 0.145038).toInt().coerceIn(15, 65)
        else -> null
    }
}

private fun findPidPairIndex(bytes: List<Int>, serviceByte: Int, pidByte: Int): Int? {
    for (i in 0 until bytes.size - 2) {
        if (bytes[i] == serviceByte && bytes[i + 1] == pidByte) return i
    }
    return null
}

private fun findUdsDidIndex(bytes: List<Int>): Int? {
    for (i in 0 until bytes.size - 3) {
        if (bytes[i] == 0x62) return i
    }
    return null
}

// =====================================================================
// Multi-Transport OBD-II Connection Engine (SPP + BLE GATT + Wi-Fi TCP)
// =====================================================================

private interface ObdTransport {
    suspend fun open(): Boolean
    suspend fun sendCommand(command: String, timeoutMs: Long = 1600L): String?
    fun close()
}

private class ClassicBluetoothObdTransport(
    private val device: BluetoothDevice
) : ObdTransport {
    private val sppUuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var socket: BluetoothSocket? = null
    private var input: InputStream? = null
    private var output: OutputStream? = null

    @SuppressLint("MissingPermission")
    override suspend fun open(): Boolean = withContext(Dispatchers.IO) {
        try {
            val s = try {
                device.createRfcommSocketToServiceRecord(sppUuid).also { it.connect() }
            } catch (_: Exception) {
                device.createInsecureRfcommSocketToServiceRecord(sppUuid).also { it.connect() }
            }
            socket = s
            input = s.inputStream
            output = s.outputStream
            true
        } catch (_: Exception) {
            close()
            false
        }
    }

    override suspend fun sendCommand(command: String, timeoutMs: Long): String? = withContext(Dispatchers.IO) {
        val out = output ?: return@withContext null
        val inp = input ?: return@withContext null
        try {
            drainAvailableInput(inp)
            out.write("$command\r".toByteArray(Charsets.US_ASCII))
            out.flush()
            readUntilPrompt(inp, timeoutMs)
        } catch (_: Exception) {
            null
        }
    }

    override fun close() {
        try { input?.close() } catch (_: Exception) {}
        try { output?.close() } catch (_: Exception) {}
        try { socket?.close() } catch (_: Exception) {}
        input = null
        output = null
        socket = null
    }
}

private class WifiTcpObdTransport(
    private val host: String,
    private val port: Int
) : ObdTransport {
    private var socket: Socket? = null
    private var input: InputStream? = null
    private var output: OutputStream? = null

    override suspend fun open(): Boolean = withContext(Dispatchers.IO) {
        if (!isValidObdWifiHost(host)) return@withContext false
        val candidatePorts = listOf(port.coerceIn(1, 65535), 35000, 23).distinct()
        for (p in candidatePorts) {
            try {
                val s = Socket()
                s.connect(InetSocketAddress(host, p), 2500)
                s.soTimeout = 1800
                socket = s
                input = s.getInputStream()
                output = s.getOutputStream()
                return@withContext true
            } catch (_: Exception) {
                close()
            }
        }
        false
    }

    override suspend fun sendCommand(command: String, timeoutMs: Long): String? = withContext(Dispatchers.IO) {
        val out = output ?: return@withContext null
        val inp = input ?: return@withContext null
        try {
            drainAvailableInput(inp)
            out.write("$command\r".toByteArray(Charsets.US_ASCII))
            out.flush()
            readUntilPrompt(inp, timeoutMs)
        } catch (_: Exception) {
            null
        }
    }

    override fun close() {
        try { input?.close() } catch (_: Exception) {}
        try { output?.close() } catch (_: Exception) {}
        try { socket?.close() } catch (_: Exception) {}
        input = null
        output = null
        socket = null
    }
}

private class BleGattObdTransport(
    private val context: Context,
    private val device: BluetoothDevice
) : ObdTransport {
    private val knownServices = listOf(
        UUID.fromString("0000FFF0-0000-1000-8000-00805F9B34FB"),
        UUID.fromString("0000FFE0-0000-1000-8000-00805F9B34FB"),
        UUID.fromString("E7810A71-73AE-499D-8C15-FAA9AEF0C3F2")
    )
    private val cccdUuid = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")

    private val bleLock = Any()
    private var gatt: BluetoothGatt? = null
    private var writeChar: BluetoothGattCharacteristic? = null
    private var readyDeferred: CompletableDeferred<Boolean>? = null
    private var commandDeferred: CompletableDeferred<String>? = null
    private val responseBuffer = StringBuilder()

    @SuppressLint("MissingPermission")
    override suspend fun open(): Boolean = withContext(Dispatchers.IO) {
        val ready = CompletableDeferred<Boolean>()
        synchronized(bleLock) {
            readyDeferred = ready
        }
        val cb = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    g.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    synchronized(bleLock) {
                        readyDeferred?.complete(false)
                        commandDeferred?.complete("")
                    }
                }
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    synchronized(bleLock) { readyDeferred?.complete(false) }
                    return
                }
                val service = knownServices.firstNotNullOfOrNull { g.getService(it) }
                    ?: g.services.firstOrNull { svc ->
                        svc.characteristics.any { ch ->
                            (ch.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0 ||
                                (ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0
                        }
                    }

                if (service == null) {
                    synchronized(bleLock) { readyDeferred?.complete(false) }
                    return
                }

                val notifyCh = service.characteristics.firstOrNull {
                    (it.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0 ||
                        (it.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0
                }
                val wrCh = service.characteristics.firstOrNull {
                    (it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0 ||
                        (it.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0
                } ?: notifyCh

                writeChar = wrCh
                if (notifyCh != null) {
                    g.setCharacteristicNotification(notifyCh, true)
                    val desc = notifyCh.getDescriptor(cccdUuid)
                    if (desc != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            g.writeDescriptor(desc, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                        } else {
                            @Suppress("DEPRECATION")
                            desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            @Suppress("DEPRECATION")
                            g.writeDescriptor(desc)
                        }
                    }
                }
                synchronized(bleLock) { readyDeferred?.complete(wrCh != null) }
            }

            @Deprecated("Deprecated in Android 13")
            override fun onCharacteristicChanged(g: BluetoothGatt, ch: BluetoothGattCharacteristic) {
                @Suppress("DEPRECATION")
                val chunk = ch.value?.toString(Charsets.US_ASCII).orEmpty()
                handleIncomingChunk(chunk)
            }

            override fun onCharacteristicChanged(
                g: BluetoothGatt,
                ch: BluetoothGattCharacteristic,
                value: ByteArray
            ) {
                handleIncomingChunk(value.toString(Charsets.US_ASCII))
            }
        }

        gatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, cb, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, cb)
        }

        val ok = withTimeoutOrNull(7000L) { ready.await() } == true
        if (!ok) close()
        ok
    }

    private fun handleIncomingChunk(chunk: String) {
        synchronized(bleLock) {
            if (responseBuffer.length + chunk.length > 4096) {
                responseBuffer.clear()
            }
            responseBuffer.append(chunk)
            if (responseBuffer.contains(">")) {
                val full = responseBuffer.toString()
                responseBuffer.clear()
                commandDeferred?.complete(full)
            }
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun sendCommand(command: String, timeoutMs: Long): String? = withContext(Dispatchers.IO) {
        val g = gatt ?: return@withContext null
        val ch = writeChar ?: return@withContext null
        val deferred = CompletableDeferred<String>()
        synchronized(bleLock) {
            responseBuffer.clear()
            commandDeferred?.complete("")
            commandDeferred = deferred
        }
        val payload = "$command\r".toByteArray(Charsets.US_ASCII)
        val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val writeType = if ((ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            } else {
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            }
            g.writeCharacteristic(ch, payload, writeType) == android.bluetooth.BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            ch.value = payload
            @Suppress("DEPRECATION")
            g.writeCharacteristic(ch)
        }
        if (!ok) {
            synchronized(bleLock) {
                if (commandDeferred === deferred) commandDeferred = null
            }
            return@withContext null
        }
        try {
            withTimeoutOrNull(timeoutMs) { deferred.await() }
        } finally {
            synchronized(bleLock) {
                if (commandDeferred === deferred) commandDeferred = null
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun close() {
        synchronized(bleLock) {
            readyDeferred?.complete(false)
            readyDeferred = null
            commandDeferred?.complete("")
            commandDeferred = null
            responseBuffer.clear()
        }
        try { gatt?.disconnect() } catch (_: Exception) {}
        try { gatt?.close() } catch (_: Exception) {}
        gatt = null
        writeChar = null
    }
}

private fun drainAvailableInput(input: InputStream, maxBytes: Int = 4096) {
    var drained = 0
    val discard = ByteArray(256)
    while (drained < maxBytes && input.available() > 0) {
        val read = input.read(discard, 0, minOf(discard.size, maxBytes - drained))
        if (read <= 0) break
        drained += read
    }
}

private fun readUntilPrompt(input: InputStream, timeoutMs: Long): String {
    val sb = StringBuilder()
    val start = System.currentTimeMillis()
    val buf = ByteArray(128)
    while (System.currentTimeMillis() - start < timeoutMs) {
        val avail = input.available()
        if (avail > 0) {
            val count = input.read(buf, 0, avail.coerceAtMost(buf.size))
            if (count < 0) break
            if (count > 0) {
                if (sb.length + count > 4096) break
                sb.append(String(buf, 0, count, Charsets.US_ASCII))
                if (sb.contains(">")) break
            }
        } else {
            Thread.sleep(25)
        }
    }
    return sb.toString()
}

class Obd2Manager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _snapshot = MutableStateFlow(ObdLiveSnapshot())
    val snapshot: StateFlow<ObdLiveSnapshot> = _snapshot.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<ObdDeviceCandidate>>(emptyList())
    val discoveredDevices: StateFlow<List<ObdDeviceCandidate>> = _discoveredDevices.asStateFlow()

    private val bluetoothManager: BluetoothManager? by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private var connectionJob: Job? = null
    private var autoMonitorJob: Job? = null
    private var bleScanJob: Job? = null
    private var activeTransport: ObdTransport? = null

    private var preferredAddress: String = ""
    private var preferredType: ObdAdapterType = ObdAdapterType.AUTO_SMART
    private var autoConnectEnabled: Boolean = true
    private var wifiHost: String = "192.168.0.10"
    private var wifiPort: Int = 35000

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (autoConnectEnabled && !_snapshot.value.isConnected && device != null) {
                        @SuppressLint("MissingPermission")
                        val devName = safeDeviceName(device)
                        if (device.address == preferredAddress || isLikelyObdDeviceName(devName)) {
                            connectBluetoothDevice(device, preferredType)
                        }
                    }
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val btState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (btState == BluetoothAdapter.STATE_ON && autoConnectEnabled) {
                        tryAutoConnectIfIdle()
                    } else if (btState == BluetoothAdapter.STATE_OFF) {
                        disconnect(userInitiated = false)
                    }
                }
            }
        }
    }

    @Volatile
    private var receiverRegistered = false

    fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun startMonitoring(
        autoConnect: Boolean,
        adapterType: ObdAdapterType,
        savedAddress: String,
        host: String,
        port: Int
    ) {
        autoConnectEnabled = autoConnect
        preferredType = adapterType
        preferredAddress = savedAddress
        wifiHost = host.trim().takeIf(::isValidObdWifiHost) ?: "192.168.0.10"
        wifiPort = port.coerceIn(1, 65535)

        if (!receiverRegistered) {
            try {
                val filter = IntentFilter().apply {
                    addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                    addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(bluetoothReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    @Suppress("UnspecifiedRegisterReceiverFlag")
                    context.registerReceiver(bluetoothReceiver, filter)
                }
                receiverRegistered = true
            } catch (_: Exception) {
            }
        }

        refreshBondedDevices()

        if (autoMonitorJob == null) {
            autoMonitorJob = scope.launch(Dispatchers.IO) {
                while (isActive) {
                    if (autoConnectEnabled &&
                        _snapshot.value.status != ObdConnectionStatus.CONNECTED &&
                        _snapshot.value.status != ObdConnectionStatus.CONNECTING
                    ) {
                        tryAutoConnectIfIdle(silentIfNone = true)
                    }
                    delay(12_000L)
                }
            }
        }
    }

    fun updateConfig(
        autoConnect: Boolean,
        adapterType: ObdAdapterType,
        savedAddress: String,
        host: String,
        port: Int
    ) {
        autoConnectEnabled = autoConnect
        preferredType = adapterType
        preferredAddress = savedAddress
        wifiHost = host.trim().takeIf(::isValidObdWifiHost) ?: "192.168.0.10"
        wifiPort = port.coerceIn(1, 65535)
        if (autoConnectEnabled && !_snapshot.value.isConnected) {
            tryAutoConnectIfIdle(silentIfNone = true)
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshBondedDevices(): List<ObdDeviceCandidate> {
        if (!hasBluetoothPermissions()) return emptyList()
        val adapter = bluetoothAdapter ?: return emptyList()
        val bonded = try {
            adapter.bondedDevices.orEmpty().map { dev ->
                val name = safeDeviceName(dev) ?: "جهاز بلوتوث"
                ObdDeviceCandidate(
                    name = name,
                    address = dev.address,
                    adapterType = detectObdAdapterProfile(name, dev.address),
                    isBonded = true
                )
            }.sortedByDescending { isLikelyObdDeviceName(it.name) }
        } catch (_: Exception) {
            emptyList()
        }

        val currentNonBonded = _discoveredDevices.value.filterNot { d -> bonded.any { it.address == d.address } }
        val merged = bonded + currentNonBonded
        _discoveredDevices.value = merged
        return merged
    }

    @SuppressLint("MissingPermission")
    fun startBleDiscovery() {
        if (!hasBluetoothPermissions()) return
        val scanner = bluetoothAdapter?.bluetoothLeScanner ?: return
        bleScanJob?.cancel()
        _snapshot.update {
            if (!it.isConnected) it.copy(status = ObdConnectionStatus.SCANNING) else it
        }

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val dev = result.device ?: return
                val name = safeDeviceName(dev) ?: return
                if (!isLikelyObdDeviceName(name)) return
                val candidate = ObdDeviceCandidate(
                    name = name,
                    address = dev.address,
                    adapterType = ObdAdapterType.BLE_GATT,
                    isBonded = false
                )
                _discoveredDevices.update { list ->
                    if (list.any { it.address == candidate.address }) list else list + candidate
                }
            }
        }

        bleScanJob = scope.launch(Dispatchers.IO) {
            try {
                scanner.startScan(callback)
                delay(6500L)
                scanner.stopScan(callback)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            } finally {
                runCatching { scanner.stopScan(callback) }
                _snapshot.update {
                    if (it.status == ObdConnectionStatus.SCANNING) {
                        it.copy(status = ObdConnectionStatus.DISCONNECTED)
                    } else it
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun tryAutoConnectIfIdle(silentIfNone: Boolean = false) {
        if (_snapshot.value.isConnected || _snapshot.value.status == ObdConnectionStatus.CONNECTING) return

        if (preferredType == ObdAdapterType.WIFI_TCP) {
            connectWifi(wifiHost, wifiPort)
            return
        }

        if (!hasBluetoothPermissions() || bluetoothAdapter?.isEnabled != true) {
            if (!silentIfNone) {
                _snapshot.update {
                    it.copy(
                        status = ObdConnectionStatus.DISCONNECTED,
                        lastErrorAr = "يرجى تفعيل البلوتوث أو منح صلاحية الاتصال بالقطع القريبة"
                    )
                }
            }
            return
        }

        val bonded = try {
            bluetoothAdapter?.bondedDevices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }

        val target = bonded.firstOrNull { preferredAddress.isNotBlank() && it.address == preferredAddress }
            ?: bonded.firstOrNull { isLikelyObdDeviceName(safeDeviceName(it)) }

        if (target != null) {
            connectBluetoothDevice(target, preferredType)
        } else if (!silentIfNone) {
            _snapshot.update {
                it.copy(
                    status = ObdConnectionStatus.DISCONNECTED,
                    lastErrorAr = "لم يتم العثور على قطعة OBD مقترنة — يعمل التطبيق بالوضع القياسي"
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectByAddress(address: String, requestedType: ObdAdapterType = preferredType) {
        if (address.contains(".")) {
            connectWifi(address, wifiPort)
            return
        }
        val dev = try {
            bluetoothAdapter?.getRemoteDevice(address)
        } catch (_: Exception) {
            null
        }
        if (dev != null) {
            connectBluetoothDevice(dev, requestedType)
        }
    }

    fun connectWifi(host: String = wifiHost, port: Int = wifiPort) {
        val cleanHost = host.trim()
        if (!isValidObdWifiHost(cleanHost)) {
            _snapshot.update {
                it.copy(
                    status = ObdConnectionStatus.ERROR,
                    lastErrorAr = "عنوان Wi-Fi OBD غير صالح"
                )
            }
            return
        }
        val cleanPort = port.coerceIn(1, 65535)
        val transport = WifiTcpObdTransport(cleanHost, cleanPort)
        startSession(
            transport = transport,
            fallbackBleTransport = null,
            deviceName = "Wi-Fi OBD ($cleanHost)",
            address = "$cleanHost:$cleanPort",
            adapterType = ObdAdapterType.WIFI_TCP
        )
    }

    @SuppressLint("MissingPermission")
    private fun connectBluetoothDevice(device: BluetoothDevice, requestedType: ObdAdapterType) {
        if (!hasBluetoothPermissions()) return
        val devName = safeDeviceName(device) ?: "قطعة OBD"
        val resolvedType = if (requestedType == ObdAdapterType.AUTO_SMART) {
            detectObdAdapterProfile(devName, device.address)
        } else {
            requestedType
        }
        val primary: ObdTransport = if (resolvedType == ObdAdapterType.BLE_GATT) {
            BleGattObdTransport(context, device)
        } else {
            ClassicBluetoothObdTransport(device)
        }
        val fallbackBle: ObdTransport? = if (resolvedType != ObdAdapterType.BLE_GATT) {
            BleGattObdTransport(context, device)
        } else null

        startSession(
            transport = primary,
            fallbackBleTransport = fallbackBle,
            deviceName = devName,
            address = device.address,
            adapterType = resolvedType
        )
    }

    private fun startSession(
        transport: ObdTransport,
        fallbackBleTransport: ObdTransport?,
        deviceName: String,
        address: String,
        adapterType: ObdAdapterType
    ) {
        disconnect(userInitiated = false)
        connectionJob = scope.launch(Dispatchers.IO) {
            _snapshot.update {
                it.copy(
                    status = ObdConnectionStatus.CONNECTING,
                    activeAdapterType = adapterType,
                    connectedDeviceName = deviceName,
                    connectedAddress = address,
                    lastErrorAr = null
                )
            }

            var openedTransport: ObdTransport? = if (transport.open()) transport else null
            var effectiveType = adapterType
            if (openedTransport == null && fallbackBleTransport != null && fallbackBleTransport.open()) {
                openedTransport = fallbackBleTransport
                effectiveType = ObdAdapterType.BLE_GATT
            }

            if (openedTransport == null) {
                _snapshot.update {
                    it.copy(
                        status = ObdConnectionStatus.ERROR,
                        lastErrorAr = "تعذر الاتصال بـ $deviceName — تأكد من تركيب القطعة وتشغيل السويتش"
                    )
                }
                delay(3500L)
                _snapshot.update {
                    if (it.status == ObdConnectionStatus.ERROR) {
                        it.copy(status = ObdConnectionStatus.DISCONNECTED)
                    } else it
                }
                return@launch
            }

            activeTransport = openedTransport
            val chipInfo = initializeElmAdapter(openedTransport)

            _snapshot.update {
                it.copy(
                    status = ObdConnectionStatus.CONNECTED,
                    activeAdapterType = effectiveType,
                    chipIdentifier = chipInfo,
                    lastErrorAr = null
                )
            }

            // Read real vehicle VIN once via OBD-II Mode 09 PID 02
            openedTransport.sendCommand("0902", 1400L)?.let { rawVinResp ->
                parseObdMode09Vin(rawVinResp)?.let { ecuVin ->
                    _snapshot.update { it.copy(vehicleVin = ecuVin, lastDataMillis = System.currentTimeMillis()) }
                }
            }

            var cycle = 0
            var consecutiveFailures = 0
            while (isActive && _snapshot.value.isConnected) {
                var gotAnyFrame = false

                // 1. Engine Coolant Temperature (PID 0105)
                openedTransport.sendCommand("0105")?.let { raw ->
                    parseEngineCoolantTempC(parseElmHexBytes(raw))?.let { temp ->
                        gotAnyFrame = true
                        _snapshot.update { it.copy(engineTempC = temp, lastDataMillis = System.currentTimeMillis()) }
                    }
                }

                // 2. Engine RPM (PID 010C)
                openedTransport.sendCommand("010C")?.let { raw ->
                    parseEngineRpm(parseElmHexBytes(raw))?.let { rpm ->
                        gotAnyFrame = true
                        _snapshot.update { it.copy(rpm = rpm, lastDataMillis = System.currentTimeMillis()) }
                    }
                }

                // 3. Vehicle Speed (PID 010D)
                openedTransport.sendCommand("010D")?.let { raw ->
                    parseVehicleSpeedKmh(parseElmHexBytes(raw))?.let { spd ->
                        gotAnyFrame = true
                        _snapshot.update { it.copy(speedKmh = spd, lastDataMillis = System.currentTimeMillis()) }
                    }
                }

                // 4. Battery Voltage (ATRV) & Fuel Level (012F)
                if (cycle % 4 == 0) {
                    openedTransport.sendCommand("ATRV")?.let { raw ->
                        parseAtRvVoltage(raw)?.let { volts ->
                            _snapshot.update { it.copy(batteryVolts = volts) }
                        }
                    }
                    openedTransport.sendCommand("012F")?.let { raw ->
                        parseFuelLevelPercent(parseElmHexBytes(raw))?.let { fuel ->
                            _snapshot.update { it.copy(fuelPercent = fuel) }
                        }
                    }
                }

                // 5. HAVAL H9 (GWM / ZF 8HP TCU + BCM TPMS) extended CAN queries every ~4s
                if (cycle % 6 == 1) {
                    pollHavalExtendedModules(openedTransport)
                }

                if (gotAnyFrame) {
                    consecutiveFailures = 0
                } else {
                    consecutiveFailures++
                    if (consecutiveFailures >= 8) {
                        break
                    }
                }

                cycle++
                delay(420L)
            }

            openedTransport.close()
            activeTransport = null
            _snapshot.update {
                it.copy(
                    status = ObdConnectionStatus.DISCONNECTED,
                    speedKmh = null,
                    rpm = null,
                    engineTempC = null,
                    gearboxTempC = null,
                    tpmsReading = null
                )
            }
        }
    }

    private suspend fun initializeElmAdapter(transport: ObdTransport): String? {
        transport.sendCommand("ATZ", 2200L)
        val ati = transport.sendCommand("ATI", 1000L)?.trim()?.lines()?.firstOrNull()
        transport.sendCommand("ATE0")
        transport.sendCommand("ATL0")
        transport.sendCommand("ATS0")
        transport.sendCommand("ATH0")
        transport.sendCommand("ATSP0")
        return ati
    }

    private suspend fun pollHavalExtendedModules(transport: ObdTransport) {
        // Query ZF 8HP Gearbox TCU on CAN 7E1 / 7E9
        var foundGearTemp: Int? = null
        val tcuHeaders = listOf("7E1", "7E9")
        val tcuPids = listOf("221940", "221E1C", "01FE")
        for (hdr in tcuHeaders) {
            transport.sendCommand("ATSH $hdr", 600L)
            for (pid in tcuPids) {
                val raw = transport.sendCommand(pid, 900L) ?: continue
                val parsed = parseGearboxTempC(parseElmHexBytes(raw))
                if (parsed != null) {
                    foundGearTemp = parsed
                    break
                }
            }
            if (foundGearTemp != null) break
        }
        if (foundGearTemp != null) {
            _snapshot.update { it.copy(gearboxTempC = foundGearTemp) }
        }

        // Query BCM / TPMS module on GWM CAN 750 / 726
        var foundTpms: TpmsQuadReading? = null
        val tpmsHeaders = listOf("750", "726")
        val tpmsPids = listOf("22C001", "224001")
        for (hdr in tpmsHeaders) {
            transport.sendCommand("ATSH $hdr", 600L)
            for (pid in tpmsPids) {
                val raw = transport.sendCommand(pid, 900L) ?: continue
                val parsed = parseTpmsQuadFrame(parseElmHexBytes(raw))
                if (parsed != null) {
                    foundTpms = parsed
                    break
                }
            }
            if (foundTpms != null) break
        }
        if (foundTpms != null) {
            _snapshot.update { it.copy(tpmsReading = foundTpms) }
        }

        // Always restore standard broadcast ECU header
        transport.sendCommand("ATSH 7DF", 600L)
    }

    fun disconnect(userInitiated: Boolean = true) {
        connectionJob?.cancel()
        connectionJob = null
        bleScanJob?.cancel()
        bleScanJob = null
        activeTransport?.close()
        activeTransport = null
        _snapshot.update {
            it.copy(
                status = ObdConnectionStatus.DISCONNECTED,
                speedKmh = null,
                rpm = null,
                engineTempC = null,
                gearboxTempC = null,
                tpmsReading = null,
                lastErrorAr = if (userInitiated) null else it.lastErrorAr
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice): String? {
        return try {
            if (hasBluetoothPermissions()) device.name else null
        } catch (_: Exception) {
            null
        }
    }

    fun release() {
        autoMonitorJob?.cancel()
        autoMonitorJob = null
        disconnect(userInitiated = false)
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(bluetoothReceiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
    }
}
