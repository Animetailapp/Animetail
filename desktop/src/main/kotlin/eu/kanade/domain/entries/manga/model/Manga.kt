package eu.kanade.domain.entries.manga.model

import eu.kanade.tachiyomi.source.model.SManga
import tachiyomi.domain.entries.manga.model.Manga

fun Manga.toSManga(): SManga = SManga.create().apply {
    url = this@toSManga.url
    title = this@toSManga.title
    artist = this@toSManga.artist
    author = this@toSManga.author
    description = this@toSManga.description
    genre = this@toSManga.genre?.joinToString(", ")
    status = this@toSManga.status.toInt()
    thumbnail_url = this@toSManga.thumbnailUrl
    update_strategy = this@toSManga.updateStrategy
    initialized = this@toSManga.initialized
}
