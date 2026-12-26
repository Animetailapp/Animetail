package eu.kanade.tachiyomi.data.track.kitsu

object KitsuUtils {
    fun apiStatusToLocal(status: String?): Long = when (status?.lowercase()) {
        "current" -> 1L
        "planned" -> 3L
        "completed" -> 5L
        "on_hold" -> 4L
        "dropped" -> 6L
        else -> 7L
    }

    fun localStatusToApi(status: Long): String = when (status) {
        1L, 11L -> "current"
        3L, 16L -> "planned"
        5L -> "completed"
        4L -> "on_hold"
        6L -> "dropped"
        else -> "planned"
    }
}
