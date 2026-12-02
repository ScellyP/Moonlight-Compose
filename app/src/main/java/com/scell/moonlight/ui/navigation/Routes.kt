package com.scell.moonlight.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The five tabs of the old WebView dock (index.html #sp-nav: library, album, search, track, download),
 * same order and same labels. Icons are Material placeholders until Moonlight's own SVG icons are
 * converted to vector drawables (Stage 2).
 */
sealed class Routes(val route: String, val label: String, val icon: ImageVector) {
    data object Home : Routes("home", "Home", Icons.Filled.Home)
    data object Songs : Routes("songs", "Songs", Icons.Filled.List)
    data object Search : Routes("search", "Search", Icons.Filled.Search)
    data object NowPlaying : Routes("now_playing", "Now playing", Icons.Filled.PlayArrow)
    data object Download : Routes("download", "Download", Icons.Filled.KeyboardArrowDown)

    companion object {
        // A getter, not a stored value: the objects above extend Routes, so initialising Routes.Home runs this
        // companion first, and a stored list would capture Home/Songs/... while they are still null.
        val tabs: List<Routes> get() = listOf(Home, Songs, Search, NowPlaying, Download)
    }
}
