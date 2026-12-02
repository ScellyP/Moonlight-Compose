package com.scell.moonlight.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scell.moonlight.player.PlayerController
import com.scell.moonlight.player.PlayerState
import com.scell.moonlight.player.PlayerViewModel
import com.scell.moonlight.player.Repeat
import com.scell.moonlight.ui.activityViewModel
import com.scell.moonlight.ui.navigation.LocalBottomChromeHeight

/**
 * Stage 1 test screen: the library as a plain list plus a throw-away transport row, so the playback
 * layer can be checked on a phone. Stage 2 replaces the row with the mini-player, Stage 4 the list.
 */
@Composable
fun SongsScreen(vm: PlayerViewModel = activityViewModel()) {
    val tracks by vm.tracks.collectAsState()
    val scanning by vm.scanning.collectAsState()
    val hasAccess by vm.hasAccess.collectAsState()
    val context = LocalContext.current
    val legacyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.refresh()
    }
    val state = vm.playerState

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Songs", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(16.dp))

        if (!hasAccess) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Moonlight Compose needs access to your music folders (Novel/Audio and Moonlight/Songs).")
                Button(onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + context.packageName))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } else {
                        legacyPermission.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
                    }
                }) { Text("Allow access") }
            }
        } else {
            TransportRow(state)
            if (scanning && tracks.isEmpty()) Text("Reading your library...", modifier = Modifier.padding(16.dp))
            if (!scanning && tracks.isEmpty()) Text("No songs found.", modifier = Modifier.padding(16.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = LocalBottomChromeHeight.current),   // clear of the floating bottom bar
            ) {
                items(tracks, key = { it.id }) { track ->
                    val isCurrent = state.currentTrack?.id == track.id
                    Column(
                        Modifier.fillMaxWidth().clickable { vm.play(track) }.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            track.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        )
                        if (track.artist.isNotEmpty()) {
                            Text(
                                track.artist,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransportRow(state: PlayerState) {
    val track = state.currentTrack
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            track?.title ?: "Nothing playing",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            "${formatTime(state.positionMs)} / ${formatTime(state.durationMs)}   queue ${state.queueIndex + 1}/${state.queueSize}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(top = 6.dp)) {
            Text("Prev", modifier = Modifier.clickable { PlayerController.previous() })
            Text(if (state.isPlaying) "Pause" else "Play", modifier = Modifier.clickable { PlayerController.togglePlay() })
            Text("Next", modifier = Modifier.clickable { PlayerController.next() })
            Text(if (state.shuffle) "Shuffle: on" else "Shuffle: off", modifier = Modifier.clickable { PlayerController.toggleShuffle() })
            Text(
                "Repeat: " + when (state.repeat) { Repeat.OFF -> "off"; Repeat.ALL -> "all"; Repeat.ONE -> "one" },
                modifier = Modifier.clickable { PlayerController.cycleRepeat() },
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
