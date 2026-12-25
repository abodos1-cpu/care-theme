package com.example.data.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object ApkInstallStatusBus {
    private val _events = MutableSharedFlow<Intent>(
        replay = 1,
        extraBufferCapacity = 16
    )
    val events: SharedFlow<Intent> = _events.asSharedFlow()

    fun emit(intent: Intent) {
        _events.tryEmit(Intent(intent))
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun clearReplayCache() {
        _events.resetReplayCache()
    }
}

class ApkInstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val expectedAction = "${context.packageName}.ACTION_APK_INSTALL_STATUS"
        if (intent.action != expectedAction) return
        ApkInstallStatusBus.emit(intent)
    }
}
