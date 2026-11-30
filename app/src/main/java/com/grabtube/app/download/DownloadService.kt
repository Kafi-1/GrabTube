package com.grabtube.app.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.grabtube.app.R
import com.grabtube.app.core.YtDlpManager
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class DownloadService : Service() {

    private var processId: String? = null
    private val cancelled = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            processId?.let { YtDlpManager.cancel(it) }
            cancelled.set(true)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val url = intent?.getStringExtra(EXTRA_URL) ?: return START_NOT_STICKY
        val height = intent.getIntExtra(EXTRA_HEIGHT, 0)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "video"

        createChannel()
        startForeground(NOTIF_ID, buildNotification(title, 0, "Starting…", true))

        val pid = "grabtube-${System.currentTimeMillis()}"
        processId = pid
        cancelled.set(false)

        Thread {
            try {
                YtDlpManager.download(url, height, outputDir(), pid) { progress, eta, _ ->
                    if (cancelled.get()) return@download
                    val pct = progress.toInt().coerceIn(0, 100)
                    val etaTxt = if (eta > 0) " • ${eta}s" else ""
                    notify(buildNotification(title, pct, "Downloading$etaTxt", true))
                }
                if (!cancelled.get()) {
                    notify(buildNotification(title, 100, "Saved • Movies/GrabTube", false))
                }
            } catch (e: Exception) {
                if (!cancelled.get()) {
                    notify(buildNotification(title, 0, "Failed: ${e.message?.take(50)}", false))
                }
            } finally {
                stopForeground(STOP_FOREGROUND_DETACH)
                stopSelf()
            }
        }.start()

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        processId?.let { YtDlpManager.cancel(it) }
        super.onDestroy()
    }

    private fun outputDir(): File {
        val dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: filesDir
        return File(dir, "GrabTube").also { it.mkdirs() }
    }

    private fun notify(n: Notification) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIF_ID, n)
    }

    private fun buildNotification(title: String, pct: Int, text: String, ongoing: Boolean): Notification {
        val cancelIntent = Intent(this, DownloadService::class.java).apply { action = ACTION_CANCEL }
        val cancelPi = PendingIntent.getService(
            this, 0, cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title.take(36))
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .apply {
                if (pct > 0) setProgress(100, pct, false)
                if (ongoing) addAction(0, "Cancel", cancelPi)
            }
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                mgr.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Downloads", NotificationManager.IMPORTANCE_LOW)
                        .apply { setShowBadge(false) }
                )
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "grabtube_downloads"
        private const val NOTIF_ID = 42
        private const val ACTION_CANCEL = "com.grabtube.app.CANCEL_DOWNLOAD"

        const val EXTRA_URL = "extra_url"
        const val EXTRA_HEIGHT = "extra_height"
        const val EXTRA_TITLE = "extra_title"

        fun start(context: Context, url: String, height: Int, title: String) {
            val i = Intent(context, DownloadService::class.java).apply {
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_HEIGHT, height)
                putExtra(EXTRA_TITLE, title)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(i)
            } else {
                context.startService(i)
            }
        }
    }
}
