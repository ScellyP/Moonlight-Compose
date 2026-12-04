package com.scell.moonlight.player

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.scell.moonlight.PlaybackService
import java.util.concurrent.Executors

/**
 * The native UI's handle on playback: owns the [PlayQueue], talks to PlaybackService through a Media3
 * MediaController (exactly like the WebView UI does) and publishes everything in [state].
 *
 * Like the WebView player, the service only ever holds ONE item; the queue lives here. All calls must be
 * made on the main thread.
 *
 * Not ported yet (they live in the WebView player and come back in Stage 6): crossfade, ReplayGain,
 * A-B repeat, sleep timer, resume position, play history, shuffle-round persistence.
 */
object PlayerController {

    val state = PlayerState()

    private val queue = PlayQueue()
    private val handler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()

    private var controller: MediaController? = null
    private var connecting = false
    private var tracksById: Map<String, Track> = emptyMap()
    private var tracksByUri: Map<String, Track> = emptyMap()
    private var loadToken = 0
    private var lastShuffleStart = 0L
    private var lastToggleShuffle = 0L

    // ---- connection -------------------------------------------------------------------------------

    fun connect(context: Context) {
        if (controller != null || connecting) return
        connecting = true
        val app = context.applicationContext
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            connecting = false
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                state.connected = true
                syncFromService()
            } catch (e: Exception) {
                // Service could not be reached: the screens simply stay disconnected.
            }
        }, MoreExecutors.directExecutor())
    }

    /** Notification / lock-screen / headset Next and Previous reach the queue through this. */
    fun attachMediaButtons() {
        PlaybackService.queueNavigationListener = object : PlaybackService.QueueNavigationListener {
            override fun onSkipToNext() { handler.post { next() } }
            override fun onSkipToPrevious() { handler.post { previous() } }
        }
    }

    fun setLibrary(tracks: List<Track>) {
        tracksById = tracks.associateBy { it.id }
        tracksByUri = tracks.associateBy { it.uri }
        syncFromService()
    }

    /** A song that is already playing (started from the WebView UI, or before the app was closed). */
    private fun syncFromService() {
        val c = controller ?: return
        if (state.currentTrack != null) return
        val id = c.currentMediaItem?.mediaId ?: return
        val track = tracksByUri[id] ?: return
        state.currentTrack = track
        state.isPlaying = c.isPlaying
        state.durationMs = (track.durationSec * 1000).toLong()
        state.positionMs = c.currentPosition.coerceAtLeast(0L)
        if (c.isPlaying) startTicker()
    }

    // ---- commands ---------------------------------------------------------------------------------

    /** Plays [startId] and queues [ids] (the visible list) around it. */
    fun play(ids: List<String>, startId: String) {
        queue.buildFrom(ids, startId)
        if (!queue.shuffle) queue.jumpTo(startId)
        queue.current?.let { load(it) }
    }

    /** The shuffle button on a song list: a fresh shuffle of [ids] that does not open with the song just played. */
    fun startShuffle(ids: List<String>) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastShuffleStart < 600) return        // a double tap must not restart the shuffle twice
        lastShuffleStart = now
        val first = queue.startNewShuffle(ids, state.currentTrack?.id) ?: return
        publishQueue()
        load(first)
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else if (c.currentMediaItem != null && c.playbackState != Player.STATE_ENDED) {
            c.play()
        } else {
            queue.current?.let { load(it) }
        }
    }

    fun next() {
        val id = queue.advance(ignoreRepeatOne = true) ?: return
        load(id)
    }

    fun previous() {
        val c = controller
        if (c != null && c.currentPosition > 3000) {      // past ~3 s: restart this song, as every player does
            seekTo(0)
            return
        }
        queue.previous()?.let { load(it) }
    }

    /** The cover pager landed on position [index] of the play order. */
    fun playIndex(index: Int) {
        if (index == queue.index) return
        queue.seekIndex(index)?.let { load(it) }
    }

    fun trackById(id: String): Track? = tracksById[id]

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        state.positionMs = ms
    }

    fun toggleShuffle() {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastToggleShuffle < 250) return
        lastToggleShuffle = now
        queue.setShuffle(!queue.shuffle, state.currentTrack?.id)
        publishQueue()
    }

    fun cycleRepeat() {
        queue.cycleRepeat()
        publishQueue()
    }

    /** "Play on loop": plays the song (within [contextIds]) and turns repeat-one on; again turns it off. */
    fun loopSong(id: String, contextIds: List<String>): Boolean {
        val looping = state.currentTrack?.id == id && state.repeat == Repeat.ONE
        if (looping) {
            var n = 0
            while (state.repeat != Repeat.OFF && n++ < 3) cycleRepeat()
            return false
        }
        if (state.currentTrack?.id != id) play(if (id in contextIds) contextIds else listOf(id), id)
        var n = 0
        while (state.repeat != Repeat.ONE && n++ < 3) cycleRepeat()
        return true
    }

    /** "Add to Queue": plays right after the current song. */
    fun addNext(id: String): Boolean {
        if (!tracksById.containsKey(id)) return false
        val ok = queue.addNext(id)
        publishQueue()
        return ok
    }

    // ---- internals --------------------------------------------------------------------------------

    private fun load(id: String) {
        val track = tracksById[id] ?: return
        val c = controller ?: return
        state.currentTrack = track
        state.positionMs = 0
        state.durationMs = (track.durationSec * 1000).toLong()
        queue.noteStarted(id)
        publishQueue()
        SongMemory.recordPlayed(track)

        val myToken = ++loadToken
        worker.execute {
            val art = ArtworkLoader.load(track.id)
            handler.post {
                if (myToken != loadToken) return@post       // a newer song was picked meanwhile
                PlaybackService.crossfade?.cancel()
                c.setMediaItem(buildItem(track, art))
                c.prepare()
                c.play()
            }
        }
    }

    private fun buildItem(track: Track, art: ByteArray?): MediaItem {
        val meta = MediaMetadata.Builder()
            .setTitle(track.title.ifBlank { null })
            .setArtist(track.artist.ifBlank { null })
            .setAlbumTitle(track.album.ifBlank { null })
        if (art != null) meta.setArtworkData(art, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        return MediaItem.Builder()
            .setUri(track.uri)
            .setMediaId(track.uri)
            .setMediaMetadata(meta.build())
            .build()
    }

    private fun publishQueue() {
        state.shuffle = queue.shuffle
        state.repeat = queue.repeat
        state.queueIndex = queue.index
        state.queueSize = queue.order.size
        state.queueIds = queue.order
    }

    private fun onEnded() {
        val id = queue.advance() ?: return       // end of queue with repeat off: stay stopped
        load(id)
    }

    private val ticker = object : Runnable {
        override fun run() {
            val c = controller ?: return
            state.positionMs = c.currentPosition.coerceAtLeast(0L)
            val d = c.duration
            if (d > 0) state.durationMs = d
            if (state.isPlaying) handler.postDelayed(this, 300)
        }
    }

    private fun startTicker() {
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            state.isPlaying = isPlaying
            if (isPlaying) startTicker() else handler.removeCallbacks(ticker)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val c = controller ?: return
            if (playbackState == Player.STATE_READY && c.duration > 0) state.durationMs = c.duration
            if (playbackState == Player.STATE_ENDED) onEnded()
        }

        override fun onPlayerError(error: PlaybackException) {
            // A file that cannot be played is skipped, as in the WebView player.
            val id = queue.advance(ignoreRepeatOne = true) ?: return
            load(id)
        }
    }
}
