package com.scell.moonlight.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.scell.moonlight.player.PlayerController
import com.scell.moonlight.ui.components.MiniPlayer
import com.scell.moonlight.ui.theme.LocalTint

fun NavHostController.navigateToTab(tab: Routes) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Everything that floats at the bottom: the mini-player (hidden on Now playing, as in the page) above the
 * dock, over a transparent-to-black fade. Written from scratch rather than wrapping Material's NavigationBar.
 */
@Composable
fun BottomChrome(navController: NavHostController, modifier: Modifier = Modifier) {
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val state = PlayerController.state
    val tint = LocalTint.current
    if (current == Routes.Settings.route || current == "podcasts" || current == "podcast/{id}" || current == "spotify-import" || current == "moonlight-import") return      // a full page, like Spotui's settings: no dock

    Column(modifier = modifier.fillMaxWidth()) {
        // A short fade so lists dim out gradually instead of being cut off by the bar.
        Box(
            Modifier.fillMaxWidth().height(16.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, tint.bg.copy(alpha = 1f))))
        )
        // The bar itself is nearly solid, like the page's dock, so list text never shows through the labels.
        Column(Modifier.fillMaxWidth().background(tint.bg.copy(alpha = 1f)).navigationBarsPadding()) {
            val selection = com.scell.moonlight.ui.components.SelectionHost.active
            if (selection != null) {
                // Songs are selected: the action bar takes the mini player's place.
                com.scell.moonlight.ui.components.SelectionBar(selection)
            } else AnimatedVisibility(
                visible = state.currentTrack != null && current != Routes.NowPlaying.route,
                enter = fadeIn(tween(100)),
                exit = fadeOut(tween(100)),
            ) {
                val dragScope = androidx.compose.runtime.rememberCoroutineScope()
                Box(
                    Modifier.draggable(
                        rememberDraggableState { d -> dragScope.launch { NowPlayingSheet.dragBy(d) } },
                        Orientation.Vertical,
                        onDragStopped = { v -> dragScope.launch { NowPlayingSheet.settle(v) } },
                    ),
                ) { MiniPlayer(state = state, onOpen = { NowPlayingSheet.show() }) }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Routes.tabs.forEach { tab ->
                    DockItem(tab = tab, selected = current == tab.route, onClick = { navController.navigateToTab(tab) })
                }
            }
        }
    }
}

@Composable
private fun RowScope.DockItem(tab: Routes, selected: Boolean, onClick: () -> Unit) {
    val base = LocalTint.current.text
    val tint = if (selected) base else base.copy(alpha = 0.6f)
    Column(
        modifier = Modifier
            .weight(1f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(tab.label, color = tint, fontSize = 10.sp, maxLines = 1)
    }
}
