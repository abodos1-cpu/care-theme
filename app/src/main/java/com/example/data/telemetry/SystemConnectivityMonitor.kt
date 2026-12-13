package com.example.data.telemetry

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SystemConnectivityState(
    val isInternetConnected: Boolean = false,
    val isNetworkConnected: Boolean = false,
    val isBluetoothConnected: Boolean = false,
    val isBluetoothEnabled: Boolean = false
)

class SystemConnectivityMonitor(private val context: Context) {
    private val _state = MutableStateFlow(SystemConnectivityState())
    val state: StateFlow<SystemConnectivityState> = _state.asStateFlow()

    private val connectivityManager: ConnectivityManager? by lazy {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private val bluetoothManager: BluetoothManager? by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetworkState()
        override fun onLost(network: Network) = refreshNetworkState()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            refreshNetworkState()
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshBluetoothState()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshBluetoothState()
        }
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshBluetoothState()
        }
    }

    @Volatile
    private var started = false

    fun startMonitoring() {
        if (started) return
        started = true
        refreshNetworkState()
        refreshBluetoothState()

        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }

        try {
            audioManager?.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
        } catch (_: Exception) {
        }

        try {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                addAction("android.bluetooth.headsetclient.profile.action.CONNECTION_STATE_CHANGED")
                addAction("android.bluetooth.a2dp-sink.profile.action.CONNECTION_STATE_CHANGED")
                addAction("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(bluetoothReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(bluetoothReceiver, filter)
            }
        } catch (_: Exception) {
        }
    }

    fun refreshAll() {
        refreshNetworkState()
        refreshBluetoothState()
    }

    private fun refreshNetworkState() {
        val cm = connectivityManager
        if (cm == null) {
            _state.update { it.copy(isInternetConnected = false, isNetworkConnected = false) }
            return
        }

        val activeNetwork = cm.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }

        val hasNetworkTransport = caps != null && (
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)
            )

        val hasInternet = caps != null &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

        @Suppress("DEPRECATION")
        val legacyConnected = try {
            cm.activeNetworkInfo?.isConnected == true
        } catch (_: Exception) {
            false
        }

        _state.update {
            it.copy(
                isNetworkConnected = hasNetworkTransport || legacyConnected,
                isInternetConnected = hasInternet ||
                    (hasNetworkTransport && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) ||
                    legacyConnected
            )
        }
    }

    private fun refreshBluetoothState() {
        val hasAudioBtDevice = try {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.any { dev ->
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
            } == true
        } catch (_: Exception) {
            false
        }

        val hasPanBtNetwork = try {
            val cm = connectivityManager
            val caps = cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) == true
        } catch (_: Exception) {
            false
        }

        val adapter = try {
            bluetoothManager?.adapter
        } catch (_: Exception) {
            null
        }

        val isBtAdapterEnabled = try {
            adapter?.isEnabled == true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }

        val hasConnectedBondedDevice = try {
            if (isBtAdapterEnabled && adapter != null) {
                val isConnectedMethod = BluetoothDevice::class.java.getMethod("isConnected")
                @Suppress("MissingPermission")
                adapter.bondedDevices.orEmpty().any { dev ->
                    runCatching { isConnectedMethod.invoke(dev) as? Boolean == true }.getOrDefault(false)
                }
            } else {
                false
            }
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }

        _state.update {
            it.copy(
                isBluetoothEnabled = isBtAdapterEnabled,
                isBluetoothConnected = hasAudioBtDevice || hasPanBtNetwork || hasConnectedBondedDevice
            )
        }
    }

    fun release() {
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
        try {
            audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
        } catch (_: Exception) {
        }
        try {
            context.unregisterReceiver(bluetoothReceiver)
        } catch (_: Exception) {
        }
    }
}
