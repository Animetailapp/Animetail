package android.os

import java.lang.management.ManagementFactory

object SystemClock {
    private val startNanos: Long = System.nanoTime()

    @JvmStatic
    fun uptimeMillis(): Long = ManagementFactory.getRuntimeMXBean().uptime

    @JvmStatic
    fun elapsedRealtime(): Long = (System.nanoTime() - startNanos) / 1_000_000L

    @JvmStatic
    fun elapsedRealtimeNanos(): Long = System.nanoTime() - startNanos

    @JvmStatic
    fun currentThreadTimeMillis(): Long =
        runCatching { ManagementFactory.getThreadMXBean().currentThreadCpuTime / 1_000_000L }
            .getOrDefault(elapsedRealtime())

    @JvmStatic
    fun sleep(ms: Long) {
        if (ms <= 0L) return
        val deadline = elapsedRealtime() + ms
        var remaining = ms
        var interrupted = false
        while (remaining > 0L) {
            try {
                Thread.sleep(remaining)
                break
            } catch (_: InterruptedException) {
                interrupted = true
                remaining = deadline - elapsedRealtime()
            }
        }
        if (interrupted) Thread.currentThread().interrupt()
    }
}
