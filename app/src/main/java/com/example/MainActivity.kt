package com.example

import android.content.Intent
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
import androidx.lifecycle.lifecycleScope
import com.example.data.advisor.configureAppCheck
import com.example.ui.CockpitViewModel
import com.example.ui.HavalCockpitApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val cockpitViewModel: CockpitViewModel by viewModels()

    private val hideSystemBarsRunnable = Runnable {
        if (isFinishing || isDestroyed || !hasWindowFocus()) return@Runnable
        val decor = window?.decorView ?: return@Runnable
        val rootInsets = ViewCompat.getRootWindowInsets(decor)
        val barsVisible = rootInsets == null ||
            rootInsets.isVisible(WindowInsetsCompat.Type.statusBars()) ||
            rootInsets.isVisible(WindowInsetsCompat.Type.navigationBars())
        if (barsVisible) {
            WindowCompat.getInsetsController(window, decor).apply {
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Only configure transient swipe behavior in onCreate; defer hiding system bars until
        // after the initial window frame commits so WMS does not stall on a competing SurfaceSyncGroup.
        WindowCompat.getInsetsController(window, window.decorView).systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        // Run Firebase AppCheck setup off the main thread after first frames settle.
        val launchIntent = intent
        lifecycleScope.launch(Dispatchers.IO) {
            delay(350L)
            configureAppCheck(applicationContext, launchIntent)
        }

        setContent {
            HavalCockpitApp(viewModel = cockpitViewModel)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        val decor = window?.decorView ?: return
        decor.removeCallbacks(hideSystemBarsRunnable)
        if (hasFocus) {
            decor.postDelayed(hideSystemBarsRunnable, 220L)
        }
    }

    override fun onDestroy() {
        window?.decorView?.removeCallbacks(hideSystemBarsRunnable)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        lifecycleScope.launch(Dispatchers.IO) {
            configureAppCheck(applicationContext, intent)
        }
    }
}
