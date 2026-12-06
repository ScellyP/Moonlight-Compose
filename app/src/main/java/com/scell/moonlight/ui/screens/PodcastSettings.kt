package com.scell.moonlight.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scell.moonlight.player.PodcastHub
import com.scell.moonlight.ui.components.TrackCover
import com.scell.moonlight.ui.theme.LocalTint

private val KEEP_CHOICES = listOf(0, 3, 5, 10, 20)

/** Settings > Podcasts: add and check channels, and the options of each channel. The Podcasts screen only lists episodes. */
@Composable
fun PodcastSettings() {
    val tint = LocalTint.current
    var input by remember { mutableStateOf("") }
    var keepFor by remember { mutableStateOf<String?>(null) }
    var wipe by remember { mutableStateOf<PodcastHub.Channel?>(null) }
    var drop by remember { mutableStateOf<PodcastHub.Channel?>(null) }
    LaunchedEffect(Unit) { PodcastHub.refresh() }

    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(tint.text.copy(alpha = 0.10f)).padding(horizontal = 12.dp, vertical = 12.dp)) {
            if (input.isEmpty()) Text("Channel link, @name or id", color = tint.muted, fontSize = 15.sp)
            BasicTextField(
                value = input, onValueChange = { input = it }, singleLine = true,
                textStyle = TextStyle(color = tint.text, fontSize = 15.sp), cursorBrush = SolidColor(tint.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { PodcastHub.add(input); input = "" }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            "Add", color = if (PodcastHub.busy) tint.muted else tint.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(enabled = !PodcastHub.busy, role = Role.Button) { PodcastHub.add(input); input = "" }.padding(horizontal = 14.dp, vertical = 12.dp),
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(PodcastHub.message.ifEmpty { "The Podcasts screen shows the 3 newest episodes you have not listened to." }, color = tint.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(
            "Check for new videos", color = if (PodcastHub.busy) tint.muted else tint.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(enabled = !PodcastHub.busy, role = Role.Button) { PodcastHub.checkNow() }.padding(8.dp),
        )
    }
    if (PodcastHub.channels.isEmpty()) Text("No channels yet.", color = tint.muted, fontSize = 14.sp, modifier = Modifier.padding(vertical = 16.dp))

    PodcastHub.channels.forEach { c ->
        Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TrackCover(PodcastHub.imageId("c:" + c.id), Modifier.size(44.dp), 20.dp, CircleShape)
            Spacer(Modifier.width(12.dp))
            Text(c.name, color = tint.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        PodSwitch("Notify me of new videos", c.notify) { PodcastHub.setNotify(c.id, it) }
        PodSwitch("Download new videos automatically", c.auto) { PodcastHub.setAuto(c.id, it) }
        PodSwitch("Only on Wi-Fi", c.wifi) { PodcastHub.setWifi(c.id, it) }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Keep latest episodes", color = tint.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            PodButton(if (c.keep <= 0) "All" else c.keep.toString()) { keepFor = c.id }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Delete all downloads", color = tint.text, fontSize = 16.sp)
                Text(
                    if (c.downloaded == 0) "No downloads" else "${c.downloaded} downloaded · ${c.bytes / (1024 * 1024)} MB",
                    color = tint.muted, fontSize = 12.sp,
                )
            }
            PodButton("Delete all", enabled = c.downloaded > 0) { wipe = c }
        }
        Text(
            "Remove channel", color = Color(0xFFE57373), fontSize = 16.sp,
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { drop = c }.padding(vertical = 12.dp),
        )
    }

    keepFor?.let { id ->
        val current = PodcastHub.channels.firstOrNull { it.id == id }?.keep ?: 0
        AlertDialog(
            onDismissRequest = { keepFor = null },
            title = { Text("Keep latest episodes") },
            text = {
                Column {
                    KEEP_CHOICES.forEach { n ->
                        Text(
                            (if (n == 0) "All" else "Latest $n") + if (n == current) "  ✓" else "",
                            modifier = Modifier.fillMaxWidth().clickable(role = Role.RadioButton) { PodcastHub.setKeep(id, n); keepFor = null }.padding(vertical = 12.dp),
                        )
                    }
                    Text("Older episodes you finished are deleted. One you have not finished is never deleted.", fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }
            },
            confirmButton = { TextButton(onClick = { keepFor = null }) { Text("Close") } },
        )
    }
    wipe?.let { c ->
        AlertDialog(
            onDismissRequest = { wipe = null },
            title = { Text("Delete all downloads?") },
            text = { Text("${c.downloaded} downloaded episodes of ${c.name} are deleted from your phone. They stay in the list and can be downloaded again.") },
            confirmButton = { TextButton(onClick = { PodcastHub.deleteDownloads(c.id); wipe = null }) { Text("Delete all") } },
            dismissButton = { TextButton(onClick = { wipe = null }) { Text("Cancel") } },
        )
    }
    drop?.let { c ->
        AlertDialog(
            onDismissRequest = { drop = null },
            title = { Text("Remove ${c.name}?") },
            text = { Text("The channel and its downloaded episodes are removed from your phone.") },
            confirmButton = { TextButton(onClick = { PodcastHub.remove(c.id); drop = null }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { drop = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PodSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val tint = LocalTint.current
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = tint.text, fontSize = 16.sp, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = tint.accent,
                uncheckedThumbColor = tint.muted, uncheckedTrackColor = tint.text.copy(alpha = 0.18f), uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun PodButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val tint = LocalTint.current
    Text(
        label, color = if (enabled) tint.text else tint.muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).border(1.dp, tint.text.copy(alpha = 0.35f), RoundedCornerShape(50))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp),
    )
}
