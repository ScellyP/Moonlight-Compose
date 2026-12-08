package com.scell.moonlight.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.scell.moonlight.BuildConfig
import com.scell.moonlight.R
import com.scell.moonlight.ui.ComposeActivity
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/**
 * Looks for a new build about every 6 hours even while the app is closed (only on a network, and only when
 * "Update automatically" is on). When there is one, a notification says so once; tapping it opens Moonlight, which
 * then downloads the update and asks to install it ([AppUpdate]). The install itself still needs your confirmation.
 */
class UpdateJobService : JobService() {
    @Volatile private var stopped = false

    override fun onStartJob(params: JobParameters): Boolean {
        stopped = false
        Thread {
            try {
                if (!stopped) check(applicationContext)
            } catch (_: Exception) { /* try again next time */ }
            jobFinished(params, false)
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean { stopped = true; return true }

    companion object {
        private const val JOB_ID = 4417
        private const val CHANNEL = "app_updates"

        /** Schedules (or cancels) the repeating check. Safe to call on every start. */
        fun schedule(context: Context, on: Boolean) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            if (!on || BuildConfig.UPDATE_REPO.isEmpty()) { scheduler.cancel(JOB_ID); return }
            if (scheduler.allPendingJobs.any { it.id == JOB_ID }) return
            scheduler.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, UpdateJobService::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(6L * 60 * 60 * 1000)
                    .setPersisted(true)
                    .build(),
            )
        }

        private fun check(context: Context) {
            val repo = BuildConfig.UPDATE_REPO
            if (repo.isEmpty()) return
            val conn = URL("https://api.github.com/repos/$repo/releases?per_page=10").openConnection() as HttpURLConnection
            conn.connectTimeout = 15000; conn.readTimeout = 20000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "MoonlightCompose-Updater")
            if (conn.responseCode != 200) { conn.disconnect(); return }
            val list = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
            conn.disconnect()
            var best = 0
            for (i in 0 until list.length()) {
                val r = list.optJSONObject(i) ?: continue
                val n = r.optString("tag_name").removePrefix("build-").toIntOrNull() ?: continue
                if (n > best && (r.optJSONArray("assets")?.length() ?: 0) > 0) best = n
            }
            if (best <= BuildConfig.VERSION_CODE) return
            val prefs = context.getSharedPreferences("app_update", Context.MODE_PRIVATE)
            if (prefs.getInt("notifiedBuild", 0) >= best) return          // said once already
            if (!AppUpdate.autoEnabled(context)) return
            if (!notify(context, best)) return                              // notifications are off: ask again next time
            prefs.edit().putInt("notifiedBuild", best).apply()
        }

        private fun notify(context: Context, build: Int): Boolean {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!nm.areNotificationsEnabled()) return false
            if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_LOW))
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, ComposeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_music)
                .setContentTitle("A new Moonlight is ready")
                .setContentText("Build $build. Tap to open the app and update.")
                .setContentIntent(open).setAutoCancel(true).build()
            return try { nm.notify(JOB_ID, n); true } catch (_: SecurityException) { false }
        }
    }
}
