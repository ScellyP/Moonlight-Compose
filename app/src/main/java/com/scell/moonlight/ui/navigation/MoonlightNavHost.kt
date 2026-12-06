package com.scell.moonlight.ui.navigation

import android.content.Context
import android.content.Intent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.scell.moonlight.MainActivity
import com.scell.moonlight.ui.activityViewModel
import com.scell.moonlight.ui.screens.DownloadScreen
import com.scell.moonlight.ui.screens.HomeScreen
import com.scell.moonlight.ui.screens.NowPlayingScreen
import com.scell.moonlight.ui.screens.PlaceholderScreen
import com.scell.moonlight.ui.screens.SearchScreen
import com.scell.moonlight.ui.screens.SettingsScreen
import com.scell.moonlight.ui.screens.SongsScreen

@Composable
fun MoonlightNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = Routes.Home.route,
        modifier = modifier,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        composable(Routes.Home.route) {
            val vm = activityViewModel()
            HomeScreen(
                onOpenList = { name ->
                    vm.selectList(name)
                    navController.navigateToTab(Routes.Songs)
                },
                onOpenSettings = { navController.navigate(Routes.Settings.route) { launchSingleTop = true } },
                onOpenPodcasts = { id -> navController.navigate("podcast/$id") { launchSingleTop = true } },
            )
        }
        composable("spotify-import") { com.scell.moonlight.ui.screens.SpotifyImportScreen(onBack = { navController.popBackStack() }) }
        composable("podcasts") {
            com.scell.moonlight.ui.screens.PodcastsScreen(
                onBack = { navController.popBackStack() },
                onOpen = { id -> navController.navigate("podcast/$id") { launchSingleTop = true } },
            )
        }
        composable("podcast/{id}") { entry ->
            com.scell.moonlight.ui.screens.PodcastChannelScreen(entry.arguments?.getString("id") ?: "", onBack = { navController.popBackStack() })
        }
        composable(Routes.Songs.route) { SongsScreen(onBack = { navController.navigateToTab(Routes.Home) }) }
        composable(Routes.Search.route) {
            val vm = activityViewModel()
            SearchScreen(onOpenList = { name ->
                vm.selectList(name)
                navController.navigateToTab(Routes.Songs)
            })
        }
        composable(
            Routes.NowPlaying.route,
            enterTransition = { androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(280)) { it } },
            popExitTransition = { androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(240)) { it } },
        ) { NowPlayingScreen(onBack = { navController.popBackStack() }) }
        composable(Routes.Download.route) { DownloadScreen() }
        composable(Routes.Settings.route) { SettingsScreen(
            onBack = { navController.popBackStack() },
            onOpenPodcasts = { navController.navigate("podcasts") { launchSingleTop = true } },
            onOpenSpotify = { navController.navigate("spotify-import") { launchSingleTop = true } },
        ) }
    }
}

private fun openClassicUi(context: Context) {
    context.startActivity(Intent(context, MainActivity::class.java))
}
