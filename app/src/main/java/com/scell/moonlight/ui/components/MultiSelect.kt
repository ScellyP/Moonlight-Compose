package com.scell.moonlight.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scell.moonlight.ui.icons.MoonIcons
import com.scell.moonlight.ui.theme.LocalTint

/** The bar at the bottom of a song list while songs are selected: what can be done with them together. */
@Composable
fun SelectionBar(
    count: Int,
    inPlaylist: Boolean,
    onAddToPlaylist: () -> Unit,
    onMove: () -> Unit,
    onQueue: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = LocalTint.current
    Column(
        modifier.fillMaxWidth().padding(horizontal = 12.dp)
            .background(lerp(tint.bg, tint.text, 0.14f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$count selected", color = tint.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Icon(
                MoonIcons.Close, "Clear selection", tint = tint.text,
                modifier = Modifier.size(24.dp).clickable(role = Role.Button, onClick = onClose),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Playlist", tint.text.copy(alpha = 0.12f), tint.text, onAddToPlaylist)
            if (inPlaylist) Pill("Move", tint.text.copy(alpha = 0.12f), tint.text, onMove)
            Pill("Queue", tint.text.copy(alpha = 0.12f), tint.text, onQueue)
            Pill("Delete", Color(0xFFE57373).copy(alpha = 0.22f), Color(0xFFE57373), onDelete)
        }
    }
}

@Composable
private fun Pill(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Text(
        label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.background(bg, RoundedCornerShape(50)).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** Pick a playlist (or make a new one) for the selected songs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistPickSheet(
    title: String,
    names: List<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tint = LocalTint.current
    var newName by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = lerp(tint.bg, tint.text, 0.10f),
        contentColor = tint.text,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp).verticalScroll(rememberScrollState())) {
            Text(title, color = tint.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).height(44.dp)
                    .background(tint.text.copy(alpha = 0.08f), RoundedCornerShape(6.dp)).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                    if (newName.isEmpty()) Text("New playlist name", color = tint.muted, fontSize = 15.sp)
                    BasicTextField(
                        value = newName, onValueChange = { newName = it }, singleLine = true,
                        textStyle = TextStyle(color = tint.text, fontSize = 15.sp),
                        cursorBrush = SolidColor(tint.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (newName.isNotBlank()) Text(
                    "Create", color = tint.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(role = Role.Button) { onPick(newName.trim()) }.padding(start = 12.dp),
                )
            }
            names.forEach { n ->
                Row(
                    Modifier.fillMaxWidth().height(52.dp).clickable(role = Role.Button) { onPick(n) }.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) { Text(n, color = tint.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}
