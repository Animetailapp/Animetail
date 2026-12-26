@file:Suppress("PropertyName", "ktlint:standard:property-naming")

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

interface SChapter : java.io.Serializable {
    var url: String
    var name: String
    var chapter_number: Float
    var number: String?
        get() = null
        set(_) {}
    var volume: String?
        get() = null
        set(_) {}
    var scanlator: String?
    var scanlators: List<String>
        get() = emptyList()
        set(_) {}
    var date_upload: Long
    var memo: JsonObject
    var language: String?
        get() = null
        set(_) {}
    var thumbnail: Thumbnail?
        get() = null
        set(_) {}
    var contentAccess: ContentAccess
        get() = ContentAccess.Open
        set(_) {}
    var note: String?
        get() = null
        set(_) {}
    var stats: Stats
        get() = Stats()
        set(_) {}
    var hasMusic: Boolean
        get() = false
        set(_) {}

    fun copyFrom(other: SChapter) {
        name = other.name
        url = other.url
        date_upload = other.date_upload
        chapter_number = other.chapter_number
        number = other.number
        volume = other.volume
        scanlator = other.scanlator
        scanlators = other.scanlators
        memo = other.memo
        language = other.language
        thumbnail = other.thumbnail
        contentAccess = other.contentAccess
        note = other.note
        stats = other.stats
        hasMusic = other.hasMusic
    }

    data class Thumbnail(
        val url: String,
        val aspectRatio: Double = 0.0,
    ) : java.io.Serializable

    sealed interface ContentAccess : java.io.Serializable {
        data object Open : ContentAccess
        data object Unlocked : ContentAccess
        data object Locked : ContentAccess
        data class Scheduled(val unlockAt: Instant) : ContentAccess
    }

    data class Stats(
        val views: Long? = null,
        val likes: Long? = null,
    ) : java.io.Serializable

    companion object {
        @JvmStatic
        fun create(): SChapter = SChapterImpl()
    }
}
