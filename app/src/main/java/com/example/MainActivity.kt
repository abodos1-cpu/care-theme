package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.advisor.configureAppCheck
import com.example.ui.CockpitViewModel
import com.example.ui.HavalCockpitApp

class MainActivity : ComponentActivity() {
    private val cockpitViewModel: CockpitViewModel by viewModels()
    private var immersiveAppliedOnce = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            HavalCockpitApp(viewModel = cockpitViewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !immersiveAppliedOnce) {
            immersiveAppliedOnce = true
            // Wait until startup frames & main-thread composition settle completely
            // before hiding system bars so WindowManager never stalls SurfaceSyncGroup.
            window.decorView.postDelayed({
                if (!isFinishing && !isDestroyed) {
                    Looper.myQueue().addIdleHandler {
                        if (!isFinishing && !isDestroyed) {
                            val controller = WindowCompat.getInsetsController(window, window.decorView)
                            controller.systemBarsBehavior =
                                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                            controller.hide(WindowInsetsCompat.Type.systemBars())
                        }
                        false
                    }
                }
            }, 1500L)
        }
    }
}
