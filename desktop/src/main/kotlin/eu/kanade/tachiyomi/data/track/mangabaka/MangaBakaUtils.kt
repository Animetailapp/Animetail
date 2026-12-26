package eu.kanade.tachiyomi.data.track.mangabaka

object MangaBakaUtils {
    fun apiStateToLocal(state: String?): Long = when (state?.lowercase()) {
        "reading" -> 1L
        "rereading" -> 2L
        "plan_to_read" -> 3L
        "paused" -> 4L
        "completed" -> 5L
        "dropped" -> 6L
        else -> 7L
    }

    fun localStatusToApiState(status: Long): String = when (status) {
        1L -> "reading"
        2L -> "rereading"
        3L -> "plan_to_read"
        4L -> "paused"
        5L -> "completed"
        6L -> "dropped"
        else -> "plan_to_read"
    }
}
