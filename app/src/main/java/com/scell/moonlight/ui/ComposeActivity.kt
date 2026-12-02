package com.scell.moonlight.ui

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.scell.moonlight.player.PlayerController
import com.scell.moonlight.player.PlayerViewModel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.scell.moonlight.ui.navigation.MainBottomNavigation
import com.scell.moonlight.ui.navigation.MoonlightNavHost
import com.scell.moonlight.ui.theme.AppBackground
import com.scell.moonlight.ui.theme.MoonlightTheme

/**
 * Entry point of the native UI. Edge-to-edge with the navigation bar
 * contrast scrim off, then one Compose tree (theme -> nav host + bottom navigation).
 * Splash: the window background is already the app's dark "ink" colour (Theme.Moonlight); the
 * core-splashscreen swap is Stage 6.
 */
class ComposeActivity : ComponentActivity() {
    private val playerVm: PlayerViewModel by viewModels()

    override fun onStart() {
        super.onStart()
        PlayerController.attachMediaButtons()   // notification / lock-screen Next and Previous drive our queue
    }

    override fun onResume() {
        super.onResume()
        playerVm.refresh()                       // also picks up access granted in Settings
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        CrashReporter.install(this)
        val crash = CrashReporter.pending(this)
        if (crash != null) {                      // last run crashed: show why instead of starting the UI
            super.onCreate(savedInstanceState)
            CrashReporter.show(this, crash)
            return
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false

        setContent {
            MoonlightTheme {
                val navController = rememberNavController()
                Scaffold(containerColor = AppBackground) { _ ->
                    // The nav bar floats over the content, so content ignores Scaffold padding
                    // and lists add their own bottom inset in later stages.
                    Box(Modifier.fillMaxSize().background(AppBackground)) {
                        MoonlightNavHost(navController)
                        Box(Modifier.align(Alignment.BottomCenter)) { MainBottomNavigation(navController) }
                    }
                }
            }
        }
    }
}
