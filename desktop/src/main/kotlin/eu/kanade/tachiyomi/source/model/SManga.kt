@file:Suppress("PropertyName", "ktlint:standard:property-naming")

package eu.kanade.tachiyomi.source.model

import eu.kanade.tachiyomi.animesource.model.Credit
import kotlinx.serialization.json.JsonObject

interface SManga : java.io.Serializable {
    var url: String
    var title: String
    var thumbnail_url: String?
    var artist: String?
    var author: String?
    var status: Int
    var description: String?
    var genre: String?
    var update_strategy: UpdateStrategy
    var initialized: Boolean
    var cast: List<Credit>?
    var memo: JsonObject
    var altTitles: List<String>
        get() = emptyList()
        set(_) {}
    var banner: String?
        get() = null
        set(_) {}
    var contentRating: ContentRating?
        get() = null
        set(_) {}
    var externalLinks: List<ExternalLink>
        get() = emptyList()
        set(_) {}
    var extraInfo: List<ExtraInfo>
        get() = emptyList()
        set(_) {}
    var language: String?
        get() = null
        set(_) {}
    var originalLanguage: String?
        get() = null
        set(_) {}
    var rating: Rating?
        get() = null
        set(_) {}
    var readingMode: ReadingMode?
        get() = null
        set(_) {}
    var stats: Stats
        get() = Stats()
        set(_) {}
    var trackers: Map<Tracker, String>
        get() = emptyMap()
        set(_) {}

    fun getGenres(): List<String>? {
        if (genre.isNullOrBlank()) return emptyList()
        return genre?.split(", ")?.map { it.trim() }?.filterNot { it.isBlank() }?.distinct().orEmpty()
    }

    fun setGenres(genres: List<String>?) {
        genre = genres?.joinToString(", ")?.takeIf { it.isNotBlank() }
    }

    fun copy(): SManga = create().also {
        it.url = url
        it.title = title
        it.artist = artist
        it.author = author
        it.description = description
        it.genre = genre
        it.status = status
        it.thumbnail_url = thumbnail_url
        it.update_strategy = update_strategy
        it.initialized = initialized
        it.cast = cast
        it.memo = memo
        it.altTitles = altTitles
        it.banner = banner
        it.contentRating = contentRating
        it.externalLinks = externalLinks
        it.extraInfo = extraInfo
        it.language = language
        it.originalLanguage = originalLanguage
        it.rating = rating
        it.readingMode = readingMode
        it.stats = stats
        it.trackers = trackers
    }

    companion object {
        const val UNKNOWN = 0
        const val ONGOING = 1
        const val COMPLETED = 2
        const val LICENSED = 3
        const val PUBLISHING_FINISHED = 4
        const val CANCELLED = 5
        const val ON_HIATUS = 6

        @JvmStatic
        fun create(): SManga = SMangaImpl()
    }

    enum class ContentRating {
        Safe,
        Suggestive,
        Erotica,
        Pornographic,
        SAFE,
        SUGGESTIVE,
        EROTICA,
        PORNOGRAPHIC,
        UNKNOWN,
    }

    enum class ReadingMode {
        LeftToRight,
        RightToLeft,
        Vertical,
        Webtoon,
        ContinuousVertical,
        LEFT_TO_RIGHT,
        RIGHT_TO_LEFT,
        VERTICAL,
        WEBTOON,
        CONTINUOUS_VERTICAL,
        UNKNOWN,
    }

    enum class Tracker {
        AniList,
        AnimePlanet,
        Bangumi,
        Comick,
        Hikka,
        Kitsu,
        MangaBaka,
        MangaUpdates,
        MyAnimeList,
        NovelUpdates,
        Shikimori,
    }

    data class ExternalLink(
        val label: String,
        val url: String,
        val language: String? = null,
    )

    data class ExtraInfo(
        val label: String,
        val value: String,
    )

    data class Rating(
        val score: Int,
        val votes: Int? = null,
    )

    data class Stats(
        val views: Long? = null,
        val likes: Long? = null,
        val followers: Long? = null,
    )
}
