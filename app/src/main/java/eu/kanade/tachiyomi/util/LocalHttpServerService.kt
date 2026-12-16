package eu.kanade.tachiyomi.util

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import java.io.IOException

/**
 * Serves downloaded episodes to cast devices, which can't read the phone's storage. It runs only
 * while needed: every start request brings the server back if it stopped or failed, and with
 * [LocalHttpServerHolder.autoStop] it stops itself once nothing has streamed for a while and no
 * cast device is connected.
 */
class LocalHttpServerService : Service() {

    companion object {
        const val CHANNEL_ID = "LocalHttpServerChannel"
        const val NOTIFICATION_ID = 1
        const val ACTION_START = "eu.kanade.tachiyomi.ACTION_START_SERVER"
        const val ACTION_STOP = "eu.kanade.tachiyomi.ACTION_STOP_SERVER"

        private const val IDLE_STOP_MS = 5 * 60 * 1000L
        private const val IDLE_CHECK_MS = 60 * 1000L
        private const val SOCKET_READ_TIMEOUT = 3 * 60 * 1000

        private val _running = MutableStateFlow(false)

        /** Whether the server listens now. */
        val running: StateFlow<Boolean> = _running.asStateFlow()

        fun start(context: Context) {
            val applicationContext = context.applicationContext
            runCatching {
                ContextCompat.startForegroundService(
                    applicationContext,
                    Intent(applicationContext, LocalHttpServerService::class.java).setAction(ACTION_START),
                )
            }.onFailure { e ->
                logcat(LogPriority.WARN, e) { "Couldn't start the local HTTP server" }
            }
        }

        fun stop(context: Context) {
            try {
                val applicationContext = context.applicationContext
                applicationContext.stopService(Intent(applicationContext, LocalHttpServerService::class.java))
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e) { "Couldn't stop the local HTTP server" }
            }
        }
    }

    private val holder by lazy { applicationContext.appGraph.localHttpServerHolder }
    private var server: LocalHttpServer? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private val handler = Handler(Looper.getMainLooper())

    private val idleCheck = object : Runnable {
        override fun run() {
            if (holder.autoStop().get() && server?.isIdle(IDLE_STOP_MS) != false && !castDeviceConnected()) {
                logcat(LogPriority.DEBUG) { "Local HTTP server idle, stopping it" }
                stopSelf()
            } else {
                handler.postDelayed(this, IDLE_CHECK_MS)
            }
        }
    }

    // A TV closes the connection once its buffer is full or while paused, then asks again on resume:
    // the server stays up for as long as a cast device is connected.
    private fun castDeviceConnected(): Boolean {
        val direct = applicationContext.appGraph.directCastController.session.value != null
        val google = runCatching {
            CastContext.getSharedInstance(applicationContext).sessionManager.currentCastSession?.let {
                it.isConnected || it.isConnecting
            } == true
        }.getOrDefault(false)
        return direct || google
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
        if (intent?.action == ACTION_STOP || !ensureServerRunning()) {
            stopSelf()
            return START_NOT_STICKY
        }
        handler.removeCallbacks(idleCheck)
        handler.postDelayed(idleCheck, IDLE_CHECK_MS)
        return START_NOT_STICKY
    }

    private fun ensureServerRunning(): Boolean {
        if (server?.isAlive == true) return true
        server?.stop()
        val port = holder.port().get()
        return try {
            server = LocalHttpServer(port, contentResolver).apply { start(SOCKET_READ_TIMEOUT, true) }
            _running.value = true
            logcat(LogPriority.DEBUG) { "Local HTTP server started at $port" }
            true
        } catch (e: IOException) {
            logcat(LogPriority.ERROR, e) { "Couldn't start the local HTTP server at $port" }
            false
        } catch (e: NumberFormatException) {
            logcat(LogPriority.ERROR, e) { "Invalid local HTTP server port $port" }
            false
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(idleCheck)
        server?.stop()
        server = null
        _running.value = false
        releaseWifiLock()
        logcat(LogPriority.DEBUG) { "Stopping local HTTP server" }
        super.onDestroy()
    }

    private fun acquireWifiLock() {
        runCatching {
            val wifiManager = getSystemService(WIFI_SERVICE) as? WifiManager ?: return
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                @Suppress("DEPRECATION")
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wifiManager.createWifiLock(mode, "animetail_local_http_wifi_lock").apply {
                setReferenceCounted(false)
                acquire()
            }
        }.onFailure { e ->
            logcat(LogPriority.WARN, e) { "Couldn't acquire Wi-Fi lock for LocalHttpServerService" }
        }
    }

    private fun releaseWifiLock() {
        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
            wifiLock = null
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentText(stringResource(TLMR.strings.server_local_notification_serving))
        .setSmallIcon(R.drawable.cast_ic_notification_0)
        .addAction(R.drawable.quantum_ic_stop_white_24, stringResource(AYMR.strings.action_stop), stopPendingIntent())
        .setOngoing(true)
        .build()

    private fun stopPendingIntent(): PendingIntent = PendingIntent.getService(
        this,
        0,
        Intent(this, LocalHttpServerService::class.java).setAction(ACTION_STOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    @SuppressLint("ObsoleteSdkInt")
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                stringResource(MR.strings.app_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = stringResource(TLMR.strings.server_local_notification_channel_description)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
