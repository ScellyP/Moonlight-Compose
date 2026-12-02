package com.scell.moonlight.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.scell.moonlight.player.ArtworkLoader
import com.scell.moonlight.ui.icons.MoonIcons
import com.scell.moonlight.ui.theme.LocalTint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A song's cover filling whatever size [modifier] gives it; the moon icon on a faint tile when it has none. */
@Composable
fun TrackCover(
    trackId: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    shape: Shape = RectangleShape,
) {
    val tint = LocalTint.current
    val art by produceState<ImageBitmap?>(null, trackId) {
        value = if (trackId == null) null else withContext(Dispatchers.IO) {
            ArtworkLoader.load(trackId)?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.clip(shape).background(tint.text.copy(alpha = 0.12f)),
    ) {
        val bitmap = art
        if (bitmap != null) {
            Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(MoonIcons.MoonMusic, contentDescription = null, tint = tint.muted, modifier = Modifier.size(iconSize))
        }
    }
}
