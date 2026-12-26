package eu.kanade.tachiyomi.util.system

import android.content.Context
import java.lang.management.ManagementFactory

/**
 * Pure-JVM desktop replacement for Android `DeviceUtil`.
 */
object DeviceUtil {

    val isMiui: Boolean = false
    val miuiMajorVersion: Int? = null
    val isSamsung: Boolean = false
    val oneUiVersion: Double? = null
    val invalidDefaultBrowsers: List<String> = emptyList()

    fun isMiuiOptimizationDisabled(): Boolean = false

    fun isLowRamDevice(context: Context): Boolean {
        val totalMemBytes = try {
            val osBean = ManagementFactory.getOperatingSystemMXBean()
            if (osBean is com.sun.management.OperatingSystemMXBean) {
                osBean.totalMemorySize
            } else {
                Runtime.getRuntime().maxMemory()
            }
        } catch (_: Throwable) {
            Runtime.getRuntime().maxMemory()
        }
        return totalMemBytes < 3L * 1024 * 1024 * 1024
    }
}
