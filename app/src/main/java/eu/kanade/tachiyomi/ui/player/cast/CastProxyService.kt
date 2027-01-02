package eu.kanade.tachiyomi.ui.player.cast

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.cast.framework.CastContext
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastActivity
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaCastActivity
import eu.kanade.tachiyomi.util.CastStreamLocks
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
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

        internal const val IDLE_STOP_MS = 5 * 60 * 1000L
        internal const val IDLE_CHECK_MS = 60 * 1000L

        /** Whether a device is connected or still reads the video, so what is served to it must stay. */
        internal fun isCastOrProxyActive(context: Context): Boolean {
            val appContext = context.applicationContext
            val direct = appContext.appGraph.directCastController.session.value != null
            val google = runCatching {
                CastContext.getSharedInstance(appContext).sessionManager.currentCastSession?.let {
                    it.isConnected || it.isConnecting
                } == true
            }.getOrDefault(false)
            val dlna = appContext.appGraph.dlnaPlayback.state.value.renderer != null
            return direct || dlna || google || VideoCacheProxy.isCastProxyActive(IDLE_STOP_MS)
        }

        fun start(context: Context) {
            val appContext = context.applicationContext
            // A direct session has CastSessionService, which does the same under its own notification.
            if (appContext.appGraph.directCastController.session.value != null) return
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

    private val scope = MainScope()
    private val handler = Handler(Looper.getMainLooper())
    private val locks by lazy { CastStreamLocks(this, "cast_proxy") }

    private val idleCheck = object : Runnable {
        override fun run() {
            if (!isCastOrProxyActive(applicationContext)) {
                logcat(LogPriority.DEBUG) { "Cast proxy idle and no session active, stopping" }
                CastVideoUrl.stop()
                stopSelf()
            } else {
                handler.postDelayed(this, IDLE_CHECK_MS)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
        locks.acquire()
        // It stays for a while after the device is lost, and leads back to the controls.
        lostCastFlow(applicationContext)
            .map { it?.backend }
            .distinctUntilChanged()
            .onEach {
                lostCast = it
                getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
            }
            .launchIn(scope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        handler.removeCallbacks(idleCheck)
        handler.postDelayed(idleCheck, IDLE_CHECK_MS)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        handler.removeCallbacks(idleCheck)
        locks.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /** The backend of the cast that lost its device, if any. */
    private var lostCast: ConnectedCast? = null

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentText(
            stringResource(
                if (lostCast != null) TLMR.strings.cast_lost_device_notification else TLMR.strings.cast_now_casting,
            ),
        )
        .setSmallIcon(R.drawable.cast_ic_notification_0)
        .setContentIntent(controlsPendingIntent())
        .setOngoing(true)
        .build()

    private fun controlsPendingIntent(): PendingIntent {
        val target = when {
            applicationContext.appGraph.directCastController.session.value != null -> DirectCastActivity::class.java
            lostCast == ConnectedCast.DIRECT -> DirectCastActivity::class.java
            lostCast == ConnectedCast.DLNA -> DlnaCastActivity::class.java
            else -> ExpandedControlsActivity::class.java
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
