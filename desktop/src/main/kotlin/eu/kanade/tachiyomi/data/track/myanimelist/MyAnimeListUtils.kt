package eu.kanade.tachiyomi.data.track.myanimelist

object MyAnimeListUtils {
    fun apiStatusToLocal(status: String?, isAnime: Boolean = false): Long = when (status?.lowercase()) {
        "reading" -> 1L
        "watching" -> 11L
        "completed" -> 5L
        "on_hold" -> 4L
        "dropped" -> 6L
        "plan_to_read" -> 3L
        "plan_to_watch" -> 16L
        else -> if (isAnime) 16L else 3L
    }

    fun localStatusToApi(status: Long, isAnime: Boolean = false): String = when (status) {
        1L -> "reading"
        11L -> "watching"
        5L -> "completed"
        4L -> "on_hold"
        6L -> "dropped"
        3L -> "plan_to_read"
        16L -> "plan_to_watch"
        else -> if (isAnime) "plan_to_watch" else "plan_to_read"
    }
}
