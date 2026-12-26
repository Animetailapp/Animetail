@file:Suppress("PropertyName", "ktlint:standard:property-naming")

package eu.kanade.tachiyomi.source.model

import eu.kanade.tachiyomi.animesource.model.Credit
import kotlinx.serialization.json.JsonObject

private val EMPTY_MANGA_JSON = JsonObject(emptyMap())

class SMangaImpl : SManga {
    override lateinit var url: String
    override lateinit var title: String
    override var thumbnail_url: String? = null
    override var artist: String? = null
    override var author: String? = null
    override var status: Int = 0
    override var description: String? = null
    override var genre: String? = null
    override var update_strategy: UpdateStrategy = UpdateStrategy.ALWAYS_UPDATE
    override var initialized: Boolean = false
    override var cast: List<Credit>? = null
    override var memo: JsonObject = EMPTY_MANGA_JSON
    override var altTitles: List<String> = emptyList()
    override var banner: String? = null
    override var contentRating: SManga.ContentRating? = null
    override var externalLinks: List<SManga.ExternalLink> = emptyList()
    override var extraInfo: List<SManga.ExtraInfo> = emptyList()
    override var language: String? = null
    override var originalLanguage: String? = null
    override var rating: SManga.Rating? = null
    override var readingMode: SManga.ReadingMode? = null
    override var stats: SManga.Stats = SManga.Stats()
    override var trackers: Map<SManga.Tracker, String> = emptyMap()
}
