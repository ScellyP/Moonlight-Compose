package com.scell.moonlight.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.scell.moonlight.ui.icons.MoonIcons

/**
 * The five tabs of the old WebView dock (index.html #sp-nav: library, album, search, track, download),
 * same order, labels and icons.
 */
sealed class Routes(val route: String, val label: String, val icon: ImageVector) {
    data object Home : Routes("home", "Home", MoonIcons.Home)
    data object Songs : Routes("songs", "Songs", MoonIcons.MoonMusic)
    data object Search : Routes("search", "Search", MoonIcons.Search)
    /** Not a tab: the mini player opens it, sliding up over everything. */
    data object NowPlaying : Routes("now_playing", "Now playing", MoonIcons.Headphones)
    data object Download : Routes("download", "Download", MoonIcons.Download)

    /** Not a tab: opened from the gear on Home. */
    data object Settings : Routes("settings", "Settings", MoonIcons.Settings)

    companion object {
        // A getter, not a stored value: the objects above extend Routes, so initialising Routes.Home runs this
        // companion first, and a stored list would capture Home/Songs/... while they are still null.
        val tabs: List<Routes> get() = listOf(Home, Songs, Search, Download)
    }
}
