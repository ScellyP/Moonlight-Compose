package com.scell.moonlight.player

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.scell.moonlight.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * The app updater of Moonlight Compose. Every build the workflow publishes a GitHub pre-release tagged
 * "build-<run number>" with the APK attached, and the run number is also the app's versionCode, so "newer" simply
 * means a higher number. The steps: check the release list, download the APK (size and sha256 checked), install it
 * over the running app with the system installer (Android shows its confirm screen).
 *
 * Needs the repository to be public (the release list is read without a login). When it is private the check says so.
 */
object AppUpdate {
    enum class Status { IDLE, CHECKING, UP_TO_DATE, AVAILABLE, DOWNLOADING, READY, NEED_PERMISSION, INSTALLING, FAILED }

    var status by mutableStateOf(Status.IDLE)
        private set
    /** What to show under the button: the new version, the download percentage or the reason for a failure. */
    var message by mutableStateOf("")
        private set
    var newBuild by mutableStateOf(0)
        private set
    var percent by mutableStateOf(0)
        private set
    var auto by mutableStateOf(true)
        private set

    private const val INSTALL_ACTION = "com.scell.moonlight.compose.UPDATE_INSTALL_RESULT"
    private const val PREFS = "app_update"
    private const val CHECK_EVERY_MS = 6L * 60 * 60 * 1000

    private val main = Handler(Looper.getMainLooper())
    private var activity: ComponentActivity? = null
    @Volatile private var working = false
    private var pendingInstall = false
    private var apkUrl: String? = null
    private var apkName: String? = null
    private var apkSize = 0L
    private var apkSha256: String? = null

    private val repo: String get() = BuildConfig.UPDATE_REPO
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun dir(c: Context) = File(c.cacheDir, "updates")

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    val confirm = confirmIntent(intent)
                    try {
                        if (confirm == null) throw IllegalStateException()
                        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(confirm)
                    } catch (e: Exception) { working = false; fail("Android's install screen could not be opened.") }
                }
                PackageInstaller.STATUS_SUCCESS -> { working = false; set(Status.UP_TO_DATE, "") }
                PackageInstaller.STATUS_FAILURE_ABORTED -> { working = false; set(Status.READY, "Install cancelled. Tap Install to try again.") }
                else -> {
                    working = false
                    val text = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: ""
                    fail(if (text.isNotEmpty()) "Install failed: $text" else "Install failed.")
                }
            }
        }
    }

    /** Call once from the activity's onCreate. Checks at start (at most every 6 hours) and carries on after the permission page. */
    fun start(a: ComponentActivity) {
        activity = a
        auto = prefs(a).getBoolean("auto", true)
        ContextCompat.registerReceiver(a, receiver, IntentFilter(INSTALL_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
        a.lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && pendingInstall && canInstall(a)) { pendingInstall = false; install() }
            if (event == Lifecycle.Event.ON_DESTROY) {
                try { a.unregisterReceiver(receiver) } catch (e: Exception) { /* not registered */ }
                if (activity === a) activity = null
            }
        })
        Thread { cleanOldFiles(a) }.start()
        UpdateJobService.schedule(a, auto)
        if (auto && repo.isNotEmpty() && System.currentTimeMillis() - prefs(a).getLong("lastCheck", 0L) >= CHECK_EVERY_MS) check(false)
    }

    /** The "Update automatically" switch as stored, for code that runs without the activity. */
    fun autoEnabled(c: Context): Boolean = prefs(c).getBoolean("auto", true)

    fun changeAuto(on: Boolean) {
        auto = on
        activity?.let { prefs(it).edit().putBoolean("auto", on).apply(); UpdateJobService.schedule(it, on) }
    }

    /** [manual]: say so when nothing is found or something goes wrong; the automatic check stays quiet. */
    fun check(manual: Boolean = true) {
        val a = activity ?: return
        if (working) return
        if (repo.isEmpty()) { if (manual) fail("This build was not made with an update source."); return }
        working = true
        if (manual) set(Status.CHECKING, "")
        Thread {
            var downloadNext = false
            try {
                val conn = open("https://api.github.com/repos/$repo/releases?per_page=10")
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                val code = conn.responseCode
                if (code == 404) { quiet(manual, "No releases found at $repo. The repository has to be public."); return@Thread }
                if (code == 403 || code == 429) { quiet(manual, "GitHub is limiting requests right now. Try again later."); return@Thread }
                if (code != 200) { quiet(manual, "GitHub answered $code."); return@Thread }
                val list = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
                conn.disconnect()
                prefs(a).edit().putLong("lastCheck", System.currentTimeMillis()).apply()
                var best: JSONObject? = null
                var bestBuild = 0
                for (i in 0 until list.length()) {
                    val r = list.optJSONObject(i) ?: continue
                    val n = r.optString("tag_name").removePrefix("build-").toIntOrNull() ?: continue
                    if (n > bestBuild && (r.optJSONArray("assets")?.length() ?: 0) > 0) { best = r; bestBuild = n }
                }
                if (best == null || bestBuild <= BuildConfig.VERSION_CODE) {
                    forget(); set(Status.UP_TO_DATE, if (manual) "You have the newest build." else ""); return@Thread
                }
                val assets = best.getJSONArray("assets")
                var apk: JSONObject? = null
                for (i in 0 until assets.length()) {
                    val x = assets.optJSONObject(i) ?: continue
                    if (x.optString("name").endsWith(".apk", true)) { apk = x; break }
                }
                if (apk == null) { quiet(manual, "The newest build has no APK attached yet. Try again in a few minutes."); return@Thread }
                newBuild = bestBuild
                apkUrl = apk.optString("browser_download_url")
                apkName = "moonlight-compose-build-$bestBuild.apk"
                apkSize = apk.optLong("size", 0L)
                val digest = apk.optString("digest", "")
                apkSha256 = if (digest.startsWith("sha256:")) digest.substring(7).lowercase() else null
                if (readyFile(a) != null) set(Status.READY, "Build $bestBuild is downloaded.")
                else {
                    set(Status.AVAILABLE, "Build $bestBuild is available.")
                    if (!manual) main.post { Toast.makeText(a, "A new Moonlight Compose build is available (Settings > App updates)", Toast.LENGTH_LONG).show() }
                    downloadNext = auto && !metered(a)
                }
            } catch (e: Exception) {
                quiet(manual, "Could not reach GitHub.")
            } finally { working = false }
            if (downloadNext) download()
        }.start()
    }

    fun download() {
        val a = activity ?: return
        val url = apkUrl; val name = apkName
        if (working || url.isNullOrEmpty() || name == null) return
        working = true
        percent = 0
        set(Status.DOWNLOADING, "Downloading... 0%")
        val part = File(dir(a), "$name.part")
        Thread {
            try {
                dir(a).mkdirs()
                dir(a).listFiles()?.forEach { if (it.name.endsWith(".part")) it.delete() }
                val conn = open(url)
                conn.readTimeout = 30000
                if (conn.responseCode != 200) { fail("The download failed (${conn.responseCode})."); return@Thread }
                val total = if (apkSize > 0) apkSize else conn.contentLengthLong
                val sha = MessageDigest.getInstance("SHA-256")
                var written = 0L; var shown = -1
                conn.inputStream.use { input ->
                    part.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n); sha.update(buf, 0, n); written += n
                            if (total > 0) {
                                val p = (written * 100 / total).toInt().coerceIn(0, 100)
                                if (p != shown) { shown = p; percent = p; set(Status.DOWNLOADING, "Downloading... $p%") }
                            }
                        }
                    }
                }
                conn.disconnect()
                if (apkSize > 0 && written != apkSize) { part.delete(); fail("The download was cut short. Try again."); return@Thread }
                val expected = apkSha256
                if (expected != null && sha.digest().joinToString("") { "%02x".format(it) } != expected) {
                    part.delete(); fail("The downloaded file did not match GitHub's checksum."); return@Thread
                }
                val done = File(dir(a), name)
                done.delete()
                if (!part.renameTo(done)) { fail("The downloaded file could not be saved."); return@Thread }
                set(Status.READY, "Build $newBuild is ready to install.")
            } catch (e: Exception) {
                part.delete(); fail("The download failed. Check the connection and try again.")
            } finally { working = false }
        }.start()
    }

    fun install() {
        val a = activity ?: return
        if (working) return
        val file = readyFile(a) ?: run { fail("The update file is missing. Download it again."); return }
        if (!canInstall(a)) {
            pendingInstall = true
            set(Status.NEED_PERMISSION, "Allow installing apps from Moonlight Compose, then come back.")
            try { a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.packageName))) }
            catch (e: Exception) { pendingInstall = false; fail("Open Settings > Apps > Moonlight Compose and allow installing unknown apps.") }
            return
        }
        working = true
        set(Status.INSTALLING, "Installing...")
        Thread {
            try {
                val installer = a.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                params.setAppPackageName(a.packageName)
                params.setSize(file.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                val id = installer.createSession(params)
                val session = installer.openSession(id)
                try {
                    file.inputStream().use { input ->
                        session.openWrite("moonlight-compose.apk", 0, file.length()).use { out -> input.copyTo(out); session.fsync(out) }
                    }
                    val intent = Intent(INSTALL_ACTION).setPackage(a.packageName)
                    var flags = PendingIntent.FLAG_UPDATE_CURRENT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) flags = flags or PendingIntent.FLAG_MUTABLE
                    session.commit(PendingIntent.getBroadcast(a, id, intent, flags).intentSender)
                } finally { session.close() }
            } catch (e: Exception) { working = false; fail("The install could not be started.") }
        }.start()
    }

    // ---- helpers ----------------------------------------------------------------------------------

    private fun canInstall(a: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || a.packageManager.canRequestPackageInstalls()

    private fun metered(a: Context) = try { (a.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).isActiveNetworkMetered } catch (e: Exception) { true }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000; readTimeout = 20000; instanceFollowRedirects = true
        setRequestProperty("User-Agent", "MoonlightCompose-Updater")
    }

    @Suppress("DEPRECATION")
    private fun confirmIntent(i: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) i.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else i.getParcelableExtra(Intent.EXTRA_INTENT)

    private fun forget() { newBuild = 0; apkUrl = null; apkName = null; apkSize = 0L; apkSha256 = null }

    private fun readyFile(a: Context): File? {
        val f = File(dir(a), apkName ?: return null)
        return if (f.isFile && (apkSize <= 0 || f.length() == apkSize)) f else null
    }

    private fun cleanOldFiles(a: Context) {
        try {
            dir(a).listFiles()?.forEach { f ->
                val n = f.name.removePrefix("moonlight-compose-build-").removeSuffix(".apk").toIntOrNull()
                if (n == null || n <= BuildConfig.VERSION_CODE) f.delete()
            }
        } catch (e: Exception) { /* a leftover file is harmless */ }
    }

    private fun quiet(manual: Boolean, text: String) { if (manual) fail(text) else set(Status.IDLE, "") }
    private fun fail(text: String) = set(Status.FAILED, text)
    private fun set(s: Status, text: String) = main.post { status = s; message = text }.let { }
}
