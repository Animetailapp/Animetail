package eu.kanade.tachiyomi.data.track.simkl

fun toTrackStatus(status: String?): Long = when (status?.lowercase()) {
    "watching" -> 11L
    "plantowatch" -> 16L
    "hold" -> 4L
    "completed" -> 5L
    "dropped" -> 6L
    else -> 7L
}

fun toApiStatus(status: Long): String = when (status) {
    11L -> "watching"
    16L -> "plantowatch"
    4L -> "hold"
    5L -> "completed"
    6L -> "dropped"
    else -> "plantowatch"
}
