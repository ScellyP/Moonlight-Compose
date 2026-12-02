package com.scell.moonlight.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Moonlight's own icons, converted from the SVG symbols the WebView page used (index.html), so the dock
 * and the mini-player look the same. Outline icons use the page's stroke (1.75 wide, round caps and joins);
 * the "solid" icons are filled. Colour comes from the Icon's tint, so the colours here are placeholders.
 */
object MoonIcons {

    private fun build(name: String, filled: Boolean, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for (p in paths) {
            if (filled) {
                b.addPath(pathData = addPathNodes(p), fill = SolidColor(Color.Black))
            } else {
                b.addPath(
                    pathData = addPathNodes(p),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.75f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }
        return b.build()
    }

    val Home: ImageVector by lazy { build("home", false, "M4.5 11.2 12 4.5l7.5 6.7v8.3h-5v-5.3h-5v5.3h-5z") }

    /** The crescent the page uses for "Songs" and as the empty-cover placeholder. */
    val MoonMusic: ImageVector by lazy { build("moon_music", false, "M20 14.6A8 8 0 0 1 9.4 4a8 8 0 1 0 10.6 10.6Z") }

    val Search: ImageVector by lazy {
        build("search", false, "M17.5 11a6.5 6.5 0 1 1-13 0 6.5 6.5 0 0 1 13 0Z", "m20 20-4.2-4.2")
    }

    val Headphones: ImageVector by lazy {
        build(
            "headphones", false,
            "M4 15v-3a8 8 0 0 1 16 0v3",
            // The two ear cups: rounded rectangles 4 x 6 with a 1.6 corner radius.
            "M5.1 14.5h0.8a1.6 1.6 0 0 1 1.6 1.6v2.8a1.6 1.6 0 0 1-1.6 1.6h-0.8a1.6 1.6 0 0 1-1.6-1.6v-2.8a1.6 1.6 0 0 1 1.6-1.6Z",
            "M18.1 14.5h0.8a1.6 1.6 0 0 1 1.6 1.6v2.8a1.6 1.6 0 0 1-1.6 1.6h-0.8a1.6 1.6 0 0 1-1.6-1.6v-2.8a1.6 1.6 0 0 1 1.6-1.6Z",
        )
    }

    val Download: ImageVector by lazy { build("download", false, "M12 4.5v10.2M7.6 10.4 12 14.8l4.4-4.4M5 19.5h14") }

    val PlaySolid: ImageVector by lazy {
        build("play_solid", true, "M8 5.3v13.4a.6.6 0 0 0 .9.5l10.9-6.7a.6.6 0 0 0 0-1L8.9 4.8a.6.6 0 0 0-.9.5Z")
    }

    val PauseSolid: ImageVector by lazy {
        build(
            "pause_solid", true,
            "M7.5 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1h-2a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1Z",
            "M14.5 5h2a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1h-2a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1Z",
        )
    }

    val ChevDown: ImageVector by lazy { build("chev_down", false, "m6 9 6 6 6-6") }

    val Shuffle: ImageVector by lazy {
        build(
            "shuffle", false,
            "M3 7h3c1.2 0 2.3.6 3 1.6l6 6.8c.7 1 1.8 1.6 3 1.6h2.5",
            "M3 17h3c1.2 0 2.3-.6 3-1.6l1-1.1",
            "M14 9.7l1-1.1c.7-1 1.8-1.6 3-1.6h2.5",
            "M17.5 4.5L20.5 7l-3 2.5",
            "M17.5 19.5L20.5 17l-3-2.5",
        )
    }

    val Repeat: ImageVector by lazy {
        build(
            "repeat", false,
            "M4.5 11V9.5A2.5 2.5 0 0 1 7 7h11.5", "m16 4.5 2.5 2.5-2.5 2.5",
            "M19.5 13v1.5A2.5 2.5 0 0 1 17 17H5.5", "m8 19.5-2.5-2.5L8 14.5",
        )
    }

    val RepeatOne: ImageVector by lazy {
        build(
            "repeat_one", false,
            "M4.5 11V9.5A2.5 2.5 0 0 1 7 7h11.5", "m16 4.5 2.5 2.5-2.5 2.5",
            "M19.5 13v1.5A2.5 2.5 0 0 1 17 17H5.5", "m8 19.5-2.5-2.5L8 14.5",
            "M11.2 10.6 12.6 10v5",
        )
    }

    val PrevSolid: ImageVector by lazy {
        build(
            "prev_solid", true,
            "M6 5h.4a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1Z",
            "M19.2 6v12a.6.6 0 0 1-.95.5L9.9 12.5a.6.6 0 0 1 0-1l8.35-6A.6.6 0 0 1 19.2 6Z",
        )
    }

    val NextSolid: ImageVector by lazy {
        build(
            "next_solid", true,
            "M17.6 5h.4a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1h-.4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1Z",
            "M4.8 6v12a.6.6 0 0 0 .95.5l8.35-6a.6.6 0 0 0 0-1l-8.35-6A.6.6 0 0 0 4.8 6Z",
        )
    }
}
