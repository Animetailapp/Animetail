package eu.kanade.tachiyomi.util

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.getSystemService
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

/**
 * Keeps the phone and its Wi-Fi awake while a cast device reads a video from it.
 *
 * The low latency mode only works with the screen on and the app in front. The high performance one
 * also works with the screen off, but Android 14 turned it into the other, so there only the wake
 * lock is left for that case.
 */
class CastStreamLocks(context: Context, private val tag: String) {

    private val wifiLocks = context.applicationContext.getSystemService<WifiManager>()?.let { wifi ->
        wifiModes().map { mode -> wifi.createWifiLock(mode, tag).apply { setReferenceCounted(false) } }
    }.orEmpty()

    private val wakeLock = context.getSystemService<PowerManager>()
        ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "animetail:$tag")
        ?.apply { setReferenceCounted(false) }

    // Without a timeout because a video can last hours; the services release it when nothing streams.
    @SuppressLint("WakelockTimeout")
    fun acquire() {
        runCatching {
            wifiLocks.filterNot { it.isHeld }.forEach { it.acquire() }
            wakeLock?.takeUnless { it.isHeld }?.acquire()
        }.onFailure { e ->
            logcat(LogPriority.WARN, e) { "Couldn't acquire the locks of $tag" }
        }
    }

    fun release() {
        runCatching {
            wifiLocks.filter { it.isHeld }.forEach { it.release() }
            wakeLock?.takeIf { it.isHeld }?.release()
        }.onFailure { e ->
            logcat(LogPriority.WARN, e) { "Couldn't release the locks of $tag" }
        }
    }

    @Suppress("DEPRECATION")
    private fun wifiModes(): List<Int> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(WifiManager.WIFI_MODE_FULL_LOW_LATENCY)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) add(WifiManager.WIFI_MODE_FULL_HIGH_PERF)
    }
}
