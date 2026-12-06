package com.scell.moonlight.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.scell.moonlight.ui.components.TrackCover
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import com.scell.moonlight.ui.icons.MoonIcons
import com.scell.moonlight.ui.navigation.LocalBottomChromeHeight
import com.scell.moonlight.ui.theme.LocalTint
import java.text.DateFormat
import java.util.Date

/**
 * Podcasts: YouTube channels followed like shows. Each channel lists at most three episodes that you have not listened
 * to yet; one you listened to is hidden and the next older one takes its place.
 */
@Composable
fun PodcastsScreen(onBack: () -> Unit) {
    val tint = LocalTint.current
    var input by remember { mutableStateOf("") }
    var openMenu by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { PodcastHub.refresh() }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(56.dp)) {
            Box(
                Modifier.align(Alignment.CenterStart).padding(start = 4.dp).size(48.dp).clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(MoonIcons.ChevLeft, "Back", tint = tint.text, modifier = Modifier.size(26.dp)) }
            Text("Podcasts", color = tint.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = LocalBottomChromeHeight.current + 16.dp)) {
            item {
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
                    Text(PodcastHub.message.ifEmpty { "Shows the 3 newest episodes you have not listened to." }, color = tint.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(
                        "Check now", color = if (PodcastHub.busy) tint.muted else tint.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(enabled = !PodcastHub.busy, role = Role.Button) { PodcastHub.checkNow() }.padding(8.dp),
                    )
                }
            }
            if (PodcastHub.channels.isEmpty()) item {
                Text("No channels yet. Add a YouTube channel above.", color = tint.muted, fontSize = 14.sp, modifier = Modifier.padding(vertical = 24.dp))
            }
            items(PodcastHub.channels, key = { it.id }) { c ->
                Column(Modifier.fillMaxWidth().padding(top = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrackCover(PodcastHub.imageId("c:" + c.id), Modifier.size(44.dp), 20.dp, CircleShape)
                        Spacer(Modifier.width(12.dp))
                        Text(c.name, color = tint.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Box(Modifier.size(40.dp).clickable(role = Role.Button) { openMenu = if (openMenu == c.id) null else c.id }, contentAlignment = Alignment.Center) {
                            Icon(MoonIcons.More, "Options", tint = tint.muted, modifier = Modifier.size(22.dp))
                        }
                    }
                    if (openMenu == c.id) {
                        Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                            Text(
                                if (c.auto) "Automatic downloads: on" else "Automatic downloads: off", color = tint.accent, fontSize = 14.sp,
                                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { PodcastHub.setAuto(c.id, !c.auto) }.padding(vertical = 10.dp),
                            )
                            Text(
                                if (c.notify) "Notify me: on" else "Notify me: off", color = tint.accent, fontSize = 14.sp,
                                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { PodcastHub.setNotify(c.id, !c.notify) }.padding(vertical = 10.dp),
                            )
                            Text(
                                "Remove this channel", color = Color(0xFFE57373), fontSize = 14.sp,
                                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { openMenu = null; PodcastHub.remove(c.id) }.padding(vertical = 10.dp),
                            )
                        }
                    }
                    if (c.shown.isEmpty()) Text("Nothing new to listen to.", color = tint.muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
                    c.shown.forEach { ep ->
                        val playable = ep.state == "done" && ep.path.isNotEmpty()
                        val status = when (ep.state) {
                            "done" -> if (ep.positionSec > 0) "Continue at ${ep.positionSec / 60}:${"%02d".format(ep.positionSec % 60)}" else "Downloaded"
                            "queued" -> "Waiting to download"
                            "downloading" -> "Downloading..."
                            "failed" -> "Failed: " + ep.message.ifEmpty { "tap to try again" }
                            else -> "Tap to download"
                        }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) {
                                    if (playable) PodcastHub.play(c.name, ep)
                                    else if (ep.state != "queued" && ep.state != "downloading") PodcastHub.download(c.id, ep.videoId)
                                }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackCover(PodcastHub.imageId("v:" + ep.videoId), Modifier.size(width = 80.dp, height = 45.dp), 20.dp, RoundedCornerShape(6.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ep.title, color = tint.text, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val date = if (ep.published > 0) DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ep.published)) + " · " else ""
                                Text(date + status, color = if (playable) tint.accent else tint.muted, fontSize = 12.sp)
                            }
                            if (playable) Text(
                                "Listened", color = tint.muted, fontSize = 12.sp,
                                modifier = Modifier.clickable(role = Role.Button) { PodcastHub.markListened(c.id, ep.videoId) }.padding(8.dp),
                            )
                        }
                    }
                    if (c.hidden > 0) Text("${c.hidden} listened, hidden", color = tint.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
