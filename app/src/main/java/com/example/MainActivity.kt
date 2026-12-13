package com.example

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ui.CockpitViewModel
import com.example.ui.HavalCockpitApp

class MainActivity : ComponentActivity() {
    private val cockpitViewModel: CockpitViewModel by viewModels()
    private var lastSystemBarHideMillis: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            HavalCockpitApp(viewModel = cockpitViewModel)
        }

        window.decorView.post {
            hideSystemBarsIfVisible(force = true)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !isFinishing && !isDestroyed) {
            val now = android.os.SystemClock.uptimeMillis()
            if (lastSystemBarHideMillis != 0L && now - lastSystemBarHideMillis < 2500L) return
            window.decorView.post {
                hideSystemBarsIfVisible(force = false)
            }
        }
    }

    private fun hideSystemBarsIfVisible(force: Boolean) {
        if (isFinishing || isDestroyed) return
        val rootInsets = ViewCompat.getRootWindowInsets(window.decorView)
        val barsVisible = if (rootInsets != null) {
            rootInsets.isVisible(WindowInsetsCompat.Type.statusBars()) ||
                rootInsets.isVisible(WindowInsetsCompat.Type.navigationBars())
        } else {
            force
        }
        if (!barsVisible && !force) return
        lastSystemBarHideMillis = android.os.SystemClock.uptimeMillis()
        WindowCompat.getInsetsController(window, window.decorView)
            .hide(WindowInsetsCompat.Type.systemBars())
    }
}
