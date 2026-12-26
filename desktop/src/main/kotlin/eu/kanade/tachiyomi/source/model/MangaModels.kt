@file:Suppress("PropertyName", "ktlint:standard:property-naming")

package eu.kanade.tachiyomi.source.model

import android.net.Uri
import eu.kanade.tachiyomi.animesource.model.Credit
import eu.kanade.tachiyomi.network.ProgressListener
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
enum class UpdateStrategy {
    ALWAYS_UPDATE,
    ONLY_FETCH_ONCE,
}

data class MangasPage(val mangas: List<SManga>, val hasNextPage: Boolean)

private val EMPTY_MANGA_JSON = JsonObject(emptyMap())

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
    var altTitles: List<String>?
        get() = null
        set(_) {}
    var banner: String?
        get() = null
        set(_) {}
    var contentRating: ContentRating?
        get() = null
        set(_) {}
    var externalLinks: List<ExternalLink>?
        get() = null
        set(_) {}
    var extraInfo: List<ExtraInfo>?
        get() = null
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
    var stats: Stats?
        get() = null
        set(_) {}
    var trackers: Map<Tracker, String>?
        get() = null
        set(_) {}

    fun getGenres(): List<String>? {
        if (genre.isNullOrBlank()) return null
        return genre?.split(", ")?.map { it.trim() }?.filterNot { it.isBlank() }?.distinct()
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
    override var altTitles: List<String>? = null
    override var banner: String? = null
    override var contentRating: SManga.ContentRating? = null
    override var externalLinks: List<SManga.ExternalLink>? = null
    override var extraInfo: List<SManga.ExtraInfo>? = null
    override var language: String? = null
    override var originalLanguage: String? = null
    override var rating: SManga.Rating? = null
    override var readingMode: SManga.ReadingMode? = null
    override var stats: SManga.Stats? = null
    override var trackers: Map<SManga.Tracker, String>? = null
}

interface SChapter : java.io.Serializable {
    var url: String
    var name: String
    var chapter_number: Float
    var scanlator: String?
    var date_upload: Long
    var memo: JsonObject

    fun copyFrom(other: SChapter) {
        name = other.name
        url = other.url
        date_upload = other.date_upload
        chapter_number = other.chapter_number
        scanlator = other.scanlator
        memo = other.memo
    }

    companion object {
        @JvmStatic
        fun create(): SChapter = SChapterImpl()
    }
}

class SChapterImpl : SChapter {
    override lateinit var url: String
    override lateinit var name: String
    override var chapter_number: Float = -1f
    override var scanlator: String? = null
    override var date_upload: Long = 0L
    override var memo: JsonObject = EMPTY_MANGA_JSON
}

open class Page(
    val index: Int,
    var url: String = "",
    var imageUrl: String? = null,
    var uri: Uri? = null,
) : ProgressListener {
    val number: Int get() = index + 1

    @Volatile
    var status: State = State.QUEUE

    @Volatile
    var progress: Int = 0

    override fun update(bytesRead: Long, contentLength: Long, done: Boolean) {
        progress = if (contentLength > 0) (100 * bytesRead / contentLength).toInt() else -1
    }

    enum class State {
        QUEUE,
        LOAD_PAGE,
        DOWNLOAD_IMAGE,
        READY,
        ERROR,
    }
}

sealed class Filter<T>(val name: String, var state: T) {
    open class Header(name: String) : Filter<Any>(name, 0)
    open class Separator(name: String = "") : Filter<Any>(name, 0)
    abstract class Select<V>(name: String, val values: Array<V>, state: Int = 0) : Filter<Int>(name, state)
    abstract class Text(name: String, state: String = "") : Filter<String>(name, state)
    abstract class CheckBox(name: String, state: Boolean = false) : Filter<Boolean>(name, state)
    abstract class TriState(name: String, state: Int = STATE_IGNORE) : Filter<Int>(name, state) {
        companion object {
            const val STATE_IGNORE = 0
            const val STATE_INCLUDE = 1
            const val STATE_EXCLUDE = 2
        }
    }
    abstract class Group<V>(name: String, state: List<V>) : Filter<List<V>>(name, state)
    abstract class Sort(name: String, val values: Array<String>, state: Selection? = null) :
        Filter<Sort.Selection?>(name, state) {
        data class Selection(val index: Int, val ascending: Boolean)
    }
}

data class FilterList(val list: List<Filter<*>>) : List<Filter<*>> by list {
    constructor(vararg fs: Filter<*>) : this(if (fs.isNotEmpty()) fs.asList() else emptyList())
}
