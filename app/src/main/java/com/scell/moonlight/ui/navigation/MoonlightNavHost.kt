package com.scell.moonlight.ui.navigation

import android.content.Context
import android.content.Intent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.scell.moonlight.MainActivity
import com.scell.moonlight.ui.screens.NowPlayingScreen
import com.scell.moonlight.ui.screens.PlaceholderScreen
import com.scell.moonlight.ui.screens.SongsScreen

/** Quick 150 ms fades between tabs. */
private const val FADE_MS = 150

@Composable
fun MoonlightNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = Routes.Home.route,
        modifier = modifier,
        enterTransition = { fadeIn(tween(FADE_MS)) },
        exitTransition = { fadeOut(tween(FADE_MS)) },
        popEnterTransition = { fadeIn(tween(FADE_MS)) },
        popExitTransition = { fadeOut(tween(FADE_MS)) },
    ) {
        composable(Routes.Home.route) {
            val context = LocalContext.current
            PlaceholderScreen("Home", "Native Home arrives in Stage 4") {
                Button(onClick = { openClassicUi(context) }) { Text("Open classic UI") }
            }
        }
        composable(Routes.Songs.route) { SongsScreen(onBack = { navController.navigateToTab(Routes.Home) }) }
        composable(Routes.Search.route) { PlaceholderScreen("Search", "Native Search arrives in Stage 5") }
        composable(Routes.NowPlaying.route) { NowPlayingScreen(onBack = { navController.navigateToTab(Routes.Songs) }) }
        composable(Routes.Download.route) { PlaceholderScreen("Download", "Native Download arrives in Stage 5") }
    }
}

private fun openClassicUi(context: Context) {
    context.startActivity(Intent(context, MainActivity::class.java))
}
