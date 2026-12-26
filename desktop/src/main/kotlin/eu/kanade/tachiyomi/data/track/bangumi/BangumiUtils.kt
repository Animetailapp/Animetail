package eu.kanade.tachiyomi.data.track.bangumi

object BangumiUtils {
    fun collectionTypeToLocal(type: Int?): Long = when (type) {
        1 -> 3L
        2 -> 5L
        3 -> 1L
        4 -> 4L
        5 -> 6L
        else -> 7L
    }

    fun localToCollectionType(status: Long): Int = when (status) {
        3L, 16L -> 1
        5L -> 2
        1L, 11L -> 3
        4L -> 4
        6L -> 5
        else -> 1
    }
}
