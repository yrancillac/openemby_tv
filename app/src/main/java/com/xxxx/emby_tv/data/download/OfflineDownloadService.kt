package com.xxxx.emby_tv.data.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.xxxx.emby_tv.MainActivity
import com.xxxx.emby_tv.R

/** Fork: foreground service that downloads the offline queue, even when the app is in the background. */
class OfflineDownloadService : Service() {

    companion object {
        private const val CHANNEL = "offline_downloads"
        private const val NOTIF_ID = 4711
    }

    @Volatile private var worker: Thread? = null
    private var lastNotify = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val notif = buildNotification(getString(R.string.offline_downloading), null, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notif)
        }
        if (worker?.isAlive != true) {
            worker = Thread({
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "openemby:offline")
                // Fork: keep Wi-Fi awake too while the screen is locked
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
                @Suppress("DEPRECATION")
                val wifi = wm.createWifiLock(android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF, "openemby:offline")
                try {
                    wl.acquire(6 * 60 * 60 * 1000L)
                    runCatching { wifi.acquire() }
                    OfflineDownloads.runQueue(applicationContext) { item ->
                        val now = System.currentTimeMillis()
                        if (now - lastNotify > 1500) {
                            lastNotify = now
                            notifyProgress(item)
                        }
                    }
                } finally {
                    if (wl.isHeld) wl.release()
                    if (wifi.isHeld) runCatching { wifi.release() }
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }, "offline-downloads").apply { start() }
        }
        return START_STICKY
    }

    private fun notifyProgress(item: OfflineItem) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val remaining = OfflineDownloads.items.value.count {
            it.status == OfflineItem.STATUS_QUEUED || it.status == OfflineItem.STATUS_DOWNLOADING
        }
        val title = if (remaining > 1) "${item.displayTitle} (+${remaining - 1})" else item.displayTitle
        nm.notify(NOTIF_ID, buildNotification(title, item.error, item.progressPercent))
    }

    private fun buildNotification(title: String, text: String?, progress: Int): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(text ?: getString(R.string.offline_downloading))
            .setProgress(100, progress, progress == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL, getString(R.string.offline_downloads), NotificationManager.IMPORTANCE_LOW)
                )
            }
        }
    }
}
