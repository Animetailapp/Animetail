package eu.kanade.tachiyomi.data.track.suwayomi

fun String.toSuwayomiMangaId(): Long? = trim().toLongOrNull()

fun buildSuwayomiMangaUrl(baseUrl: String, mangaId: Long): String {
    return "${baseUrl.trimEnd('/')}/manga/$mangaId"
}
