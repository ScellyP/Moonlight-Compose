package com.scell.moonlight.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.scell.moonlight.SongDownloader
import com.scell.moonlight.YtMusicBrowse
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Songs from YouTube Music that are played straight from the network instead of from a file. They travel through
 * the app as ordinary [Track]s whose id is "yt:<videoId>"; this object keeps what is needed to play and show them:
 * the song details, the cover link and the (short-lived) stream link.
 */
object YtStream {
    const val PREFIX = "yt:"
    private const val LINK_LIFETIME_MS = 4 * 60 * 60 * 1000L          // YouTube links last about 6 hours

    fun isOnline(id: String?) = id != null && id.startsWith(PREFIX)
    fun videoIdOf(id: String) = id.removePrefix(PREFIX)

    private val tracks = ConcurrentHashMap<String, Track>()
    private val covers = ConcurrentHashMap<String, String>()
    private class Link(val url: String, val at: Long)
    private val links = ConcurrentHashMap<String, Link>()

    fun track(id: String): Track? = tracks[id]
    fun coverUrl(id: String): String? = covers[id]

    /** Makes (and remembers) the [Track] for a YouTube Music result. */
    fun register(t: YtMusicBrowse.Track): Track {
        val id = PREFIX + t.videoId
        val track = Track(
            id = id, uri = id, ref = "", title = t.title, artist = t.artist, album = t.album ?: "",
            durationSec = parseDuration(t.duration), playlists = emptyList(),
        )
        tracks[id] = track
        t.coverUrl?.let { covers[id] = it }
        return track
    }

    /** "3:41" or "1:02:03" to seconds; 0 when unknown (the player then learns it from the stream). */
    private fun parseDuration(text: String?): Double {
        if (text.isNullOrBlank()) return 0.0
        val parts = text.trim().split(':').mapNotNull { it.toIntOrNull() }
        if (parts.isEmpty() || parts.size > 3) return 0.0
        return parts.fold(0) { acc, n -> acc * 60 + n }.toDouble()
    }

    /** The stream link for a song id ("yt:..."), from memory or freshly resolved. Blocking: call off the main thread. */
    fun resolve(context: Context, id: String): String? {
        val now = System.currentTimeMillis()
        links[id]?.let { if (now - it.at < LINK_LIFETIME_MS) return it.url }
        val url = SongDownloader.getInstance(context.applicationContext).resolveStreamUrl(videoIdOf(id)) ?: return null
        links[id] = Link(url, now)
        return url
    }

    /** The cover as JPEG bytes (at most 512 px), fetched from the network. Blocking. */
    fun loadCover(id: String): ByteArray? {
        val link = covers[id] ?: return null
        return try {
            val conn = (URL(link).openConnection() as HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 8000 }
            val raw = conn.inputStream.use { it.readBytes() }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 512 && bounds.outHeight / (sample * 2) >= 512) sample *= 2
            val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
            out.toByteArray()
        } catch (e: Exception) { null }
    }

    /** Plays [list] (YouTube Music results) from [index]; the rest of the list becomes the queue. */
    fun play(list: List<YtMusicBrowse.Track>, index: Int) {
        val ids = list.map { register(it).id }
        val start = ids.getOrNull(index) ?: return
        PlayerController.playOnline(ids.distinct(), start)
    }
}
