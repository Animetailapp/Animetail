package eu.kanade.tachiyomi.ui.player.cast

private const val UNKNOWN_TIME = "--:--"

internal fun formatCastTime(seconds: Double): String {
    val total = seconds.toLong().coerceAtLeast(0)
    val hours = total / 3600
    val minutes = total / 60 % 60
    val secs = total % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, secs) else "%d:%02d".format(minutes, secs)
}

internal fun totalCastTime(durationSeconds: Double): String =
    if (durationSeconds > 0) formatCastTime(durationSeconds) else UNKNOWN_TIME

/** Counted in the whole seconds the other label shows, so both always add up to the length. */
internal fun remainingCastTime(positionSeconds: Double, durationSeconds: Double): String {
    if (durationSeconds <= 0) return UNKNOWN_TIME
    val remaining = durationSeconds.toLong() - positionSeconds.toLong()
    return "-" + formatCastTime(remaining.toDouble())
}
