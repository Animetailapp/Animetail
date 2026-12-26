package eu.kanade.tachiyomi.data.track.comick

fun String.asHidToLong(): Long {
    var hash = 0L
    for (ch in this) {
        hash = (hash * 31L) + ch.code.toLong()
    }
    return hash and Long.MAX_VALUE
}

fun Long.fromApiListStatus(): Long = when (this) {
    1L -> 1L
    2L -> 5L
    3L -> 4L
    4L -> 6L
    5L -> 3L
    else -> 7L
}
