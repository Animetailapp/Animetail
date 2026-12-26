package eu.kanade.tachiyomi.data.track.hikka

fun stringToNumber(value: String): Long {
    var hash = 0L
    for (ch in value) {
        hash = (hash * 31L) + ch.code.toLong()
    }
    return hash and Long.MAX_VALUE
}

fun toTrackStatus(status: String?): Long = when (status?.lowercase()) {
    "watching", "reading" -> 1L
    "completed" -> 5L
    "on_hold", "paused" -> 4L
    "dropped" -> 6L
    "planned", "plan_to_watch", "plan_to_read" -> 3L
    else -> 7L
}
