package com.scell.moonlight.player

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The on/off choices of the Settings screen (the classic "appSettings" feature). Stored in the app's own
 * preferences; every value is Compose state, so screens react the moment a switch flips.
 */
object AppSettings {
    private var prefs: SharedPreferences? = null

    var userName by mutableStateOf("")
        private set
    var starPattern by mutableStateOf(true)
        private set
    var animatedSky by mutableStateOf(true)
        private set
    var randomComets by mutableStateOf(true)
        private set
    var coverTint by mutableStateOf(true)
        private set
    /** Start the remembered song by itself when the app opens with Bluetooth audio connected. */
    /** How many unlistened episodes each podcast channel shows (1 to 10, 3 by default). */
    var podcastShown by mutableStateOf(3)
        private set
    /** What the share button sends: "file" (the song file), "link" (its YouTube link) or "name" (title and artist as text). */
    var shareMode by mutableStateOf("file")
        private set
    var btAutoStart by mutableStateOf(true)
        private set
    /** The light theme (the classic app's "Light mode"): fixed light colours, no cover tint. */
    var lightMode by mutableStateOf(false)
        private set
    /** The accent colour chosen in Settings > Colours, as ARGB; 0 = the default for the theme / cover. */
    var accentColor by mutableStateOf(0)
        private set
    var backgroundDownloads by mutableStateOf(true)
        private set
    /** Crossfade length in seconds, 0 = off (the classic slider: 0 to 12). */
    var crossfadeSeconds by mutableStateOf(0)
        private set
    /** Volume normalisation by ReplayGain tags: "off", "track" or "album". */
    var gainMode by mutableStateOf("off")
        private set
    var preventClipping by mutableStateOf(true)
        private set
    /** Report plays and likes to the signed-in YouTube Music account (off by default). */
    var syncYtm by mutableStateOf(false)
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("moonlight_settings", Context.MODE_PRIVATE)
        prefs = p
        userName = p.getString("userName", "") ?: ""
        starPattern = p.getBoolean("starPattern", true)
        animatedSky = p.getBoolean("animatedSky", true)
        randomComets = p.getBoolean("randomComets", true)
        coverTint = p.getBoolean("coverTint", true)
        btAutoStart = p.getBoolean("btAutoStart", true)
        shareMode = p.getString("shareMode", "file") ?: "file"
        podcastShown = p.getInt("podcastShown", 3).coerceIn(1, 10)
        lightMode = p.getBoolean("lightMode", false)
        accentColor = p.getInt("accentColor", 0)
        backgroundDownloads = p.getBoolean("backgroundDownloads", true)
        crossfadeSeconds = p.getInt("crossfadeSeconds", 0).coerceIn(0, 12)
        gainMode = p.getString("gainMode", "off").let { if (it == "track" || it == "album") it!! else "off" }
        preventClipping = p.getBoolean("preventClipping", true)
        syncYtm = p.getBoolean("syncYtm", false)
        YtSync.init(context)
    }

    fun changeName(value: String) { userName = value.take(16); prefs?.edit()?.putString("userName", userName.trim())?.apply() }
    fun changeStarPattern(on: Boolean) { starPattern = on; prefs?.edit()?.putBoolean("starPattern", on)?.apply() }
    fun changeAnimatedSky(on: Boolean) { animatedSky = on; prefs?.edit()?.putBoolean("animatedSky", on)?.apply() }
    fun changeRandomComets(on: Boolean) { randomComets = on; prefs?.edit()?.putBoolean("randomComets", on)?.apply() }
    fun changeLightMode(on: Boolean) { lightMode = on; prefs?.edit()?.putBoolean("lightMode", on)?.apply() }
    fun changeAccentColor(argb: Int) { accentColor = argb; prefs?.edit()?.putInt("accentColor", argb)?.apply() }
    fun changePodcastShown(n: Int) { podcastShown = n.coerceIn(1, 10); prefs?.edit()?.putInt("podcastShown", podcastShown)?.apply() }
    fun changeShareMode(m: String) { shareMode = m; prefs?.edit()?.putString("shareMode", m)?.apply() }
    fun changeBtAutoStart(on: Boolean) { btAutoStart = on; prefs?.edit()?.putBoolean("btAutoStart", on)?.apply() }
    fun changeCoverTint(on: Boolean) { coverTint = on; prefs?.edit()?.putBoolean("coverTint", on)?.apply() }
    fun changeCrossfade(seconds: Int) { crossfadeSeconds = seconds.coerceIn(0, 12); prefs?.edit()?.putInt("crossfadeSeconds", crossfadeSeconds)?.apply() }
    fun changeGainMode(mode: String) {
        gainMode = if (mode == "track" || mode == "album") mode else "off"
        prefs?.edit()?.putString("gainMode", gainMode)?.apply()
        PlayerController.refreshGain()
    }
    fun changePreventClipping(on: Boolean) { preventClipping = on; prefs?.edit()?.putBoolean("preventClipping", on)?.apply(); PlayerController.refreshGain() }
    fun changeSyncYtm(on: Boolean) { syncYtm = on; prefs?.edit()?.putBoolean("syncYtm", on)?.apply() }
    fun changeBackgroundDownloads(context: Context, on: Boolean) {
        backgroundDownloads = on
        prefs?.edit()?.putBoolean("backgroundDownloads", on)?.apply()
        com.scell.moonlight.SongDownloader.getInstance(context.applicationContext).setBackgroundDownloadsEnabled(on)
    }
}

/** The YouTube sign-in used by downloads and online search; the activity binds the real actions. */
object YtAccount {
    var status by mutableStateOf("signed-out")
        private set
    private var starter: (() -> Unit)? = null
    private var leaver: (() -> Boolean)? = null

    fun bind(signedIn: String, start: () -> Unit, signOut: () -> Boolean) {
        status = signedIn; starter = start; leaver = signOut
    }
    fun unbind() { starter = null; leaver = null }
    fun changed(newStatus: String) { status = newStatus }

    val isSignedIn: Boolean get() = status == "signed-in"
    fun start() { starter?.invoke() }
    fun signOut() { if (leaver?.invoke() == true) status = "signed-out" }
}
