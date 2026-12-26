package eu.kanade.tachiyomi.util.system

import android.content.Context
import java.net.NetworkInterface

/**
 * Pure-JVM desktop network reachability helpers.
 */
fun Context?.isOnline(): Boolean {
    return try {
        NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().any { iface ->
            !iface.isLoopback && iface.isUp && iface.inetAddresses.hasMoreElements()
        }
    } catch (_: Exception) {
        true
    }
}

fun Context?.isConnectedToWifi(): Boolean = isOnline()

fun Context?.isCharging(): Boolean = true
