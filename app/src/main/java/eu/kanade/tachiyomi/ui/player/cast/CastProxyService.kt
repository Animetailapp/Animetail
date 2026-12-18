package eu.kanade.tachiyomi.ui.player.cast

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.cast.framework.CastContext
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastActivity
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR

/**
 * Keeps the app process and Wi-Fi radio awake while casting so the local LAN proxy and Cast
 * control channel aren't frozen or throttled when the user locks the screen or switches apps.
 */
class CastProxyService : Service() {

    companion object {
        const val CHANNEL_ID = "CastProxyChannel"
        const val NOTIFICATION_ID = 2

        private const val IDLE_STOP_MS = 5 * 60 * 1000L
        private const val IDLE_CHECK_MS = 60 * 1000L

        fun start(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                ContextCompat.startForegroundService(appContext, Intent(appContext, CastProxyService::class.java))
            }.onFailure { e ->
                logcat(LogPriority.WARN, e) { "Couldn't start CastProxyService" }
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                appContext.stopService(Intent(appContext, CastProxyService::class.java))
            }.onFailure { e ->
                logcat(LogPriority.WARN, e) { "Couldn't stop CastProxyService" }
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var wifiLock: WifiManager.WifiLock? = null

    private val idleCheck = object : Runnable {
        override fun run() {
            if (!isCastOrProxyActive()) {
                logcat(LogPriority.DEBUG) { "Cast proxy idle and no session active, stopping" }
                CastVideoUrl.stop()
                stopSelf()
            } else {
                handler.postDelayed(this, IDLE_CHECK_MS)
            }
        }
    }

    private fun isCastOrProxyActive(): Boolean {
        val direct = applicationContext.appGraph.directCastController.session.value != null
        val google = runCatching {
            CastContext.getSharedInstance(applicationContext).sessionManager.currentCastSession?.let {
                it.isConnected || it.isConnecting
            } == true
        }.getOrDefault(false)
        val dlna = applicationContext.appGraph.dlnaPlayback.state.value.renderer != null
        val proxyActive = VideoCacheProxy.isCastProxyActive(IDLE_STOP_MS)
        return direct || dlna || google || proxyActive
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
        acquireWifiLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        handler.removeCallbacks(idleCheck)
        handler.postDelayed(idleCheck, IDLE_CHECK_MS)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(idleCheck)
        releaseWifiLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun acquireWifiLock() {
        runCatching {
            val wifiManager = getSystemService(WIFI_SERVICE) as? WifiManager ?: return
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                @Suppress("DEPRECATION")
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wifiManager.createWifiLock(mode, "animetail_cast_proxy_wifi_lock").apply {
                setReferenceCounted(false)
                acquire()
            }
        }.onFailure { e ->
            logcat(LogPriority.WARN, e) { "Couldn't acquire Wi-Fi lock for CastProxyService" }
        }
    }

    private fun releaseWifiLock() {
        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
            wifiLock = null
        }
    }

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentText(stringResource(TLMR.strings.cast_now_casting))
        .setSmallIcon(R.drawable.cast_ic_notification_0)
        .setContentIntent(controlsPendingIntent())
        .setOngoing(true)
        .build()

    private fun controlsPendingIntent(): PendingIntent {
        val target = if (applicationContext.appGraph.directCastController.session.value != null) {
            DirectCastActivity::class.java
        } else {
            ExpandedControlsActivity::class.java
        }
        val intent = Intent(this, target).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    @SuppressLint("ObsoleteSdkInt")
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                stringResource(MR.strings.app_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = stringResource(TLMR.strings.cast_now_casting)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
