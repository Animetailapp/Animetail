package eu.kanade.tachiyomi.ui.player.cast.dlna

/**
 * Pure JVM URI normalization and endpoint helper matching Android's `DlnaClient`.
 */
object DlnaClient {
    fun sameUri(a: String?, b: String?): Boolean {
        if (a == null || b == null) return false
        return normalizeUri(a) == normalizeUri(b)
    }

    fun normalizeUri(raw: String): String = raw
        .trim()
        .substringBefore('#')
        .replace("&amp;", "&")
        .trimEnd('/')
}
