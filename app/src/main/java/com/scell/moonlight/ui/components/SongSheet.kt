package com.scell.moonlight.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scell.moonlight.player.SongMemory
import com.scell.moonlight.player.Track
import com.scell.moonlight.ui.icons.MoonIcons
import com.scell.moonlight.ui.theme.LocalTint

/** The "..." menu of a song (#sp-sheet). Only actions that exist natively so far; the rest return with later stages. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongSheet(
    track: Track,
    onDismiss: () -> Unit,
    onAddToQueue: () -> Unit,
    onGoToQueue: () -> Unit,
) {
    val tint = LocalTint.current
    val likedIds by SongMemory.liked.collectAsState()
    val liked = track.id in likedIds
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        containerColor = lerp(tint.bg, tint.text, 0.10f),
        contentColor = tint.text,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackCover(track.id, Modifier.size(56.dp), 24.dp, RoundedCornerShape(4.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(track.title, color = tint.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (track.artist.isNotEmpty()) {
                        Text(track.artist, color = tint.muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            SheetRow(if (liked) MoonIcons.HeartFilled else MoonIcons.Heart, if (liked) "Remove from Liked" else "Like") {
                SongMemory.toggleLike(track)
            }
            SheetRow(MoonIcons.QueueAdd, "Add to Queue", onAddToQueue)
            SheetRow(MoonIcons.Queue, "Go to Queue", onGoToQueue)
        }
    }
}

@Composable
private fun SheetRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val tint = LocalTint.current
    Row(
        Modifier.fillMaxWidth().height(52.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint.text, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(18.dp))
        Text(label, color = tint.text, fontSize = 16.sp)
    }
}
