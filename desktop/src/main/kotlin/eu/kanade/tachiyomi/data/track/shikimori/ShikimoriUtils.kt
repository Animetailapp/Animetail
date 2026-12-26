package eu.kanade.tachiyomi.data.track.shikimori

object ShikimoriUtils {
    fun apiStatusToLocal(status: String?): Long = when (status?.lowercase()) {
        "watching", "reading" -> 1L
        "rewatching", "rereading" -> 2L
        "planned" -> 3L
        "on_hold" -> 4L
        "completed" -> 5L
        "dropped" -> 6L
        else -> 7L
    }

    fun localStatusToApi(status: Long, isAnime: Boolean = false): String = when (status) {
        1L, 11L -> if (isAnime) "watching" else "reading"
        2L, 17L -> if (isAnime) "rewatching" else "rereading"
        3L, 16L -> "planned"
        4L -> "on_hold"
        5L -> "completed"
        6L -> "dropped"
        else -> "planned"
    }
}
