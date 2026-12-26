@file:Suppress("PropertyName", "ktlint:standard:property-naming")

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject

private val EMPTY_CHAPTER_JSON = JsonObject(emptyMap())

class SChapterImpl : SChapter {
    override lateinit var url: String
    override lateinit var name: String
    override var chapter_number: Float = -1f
    override var number: String? = null
    override var volume: String? = null
    override var scanlator: String? = null
    override var scanlators: List<String> = emptyList()
    override var date_upload: Long = 0L
    override var memo: JsonObject = EMPTY_CHAPTER_JSON
    override var language: String? = null
    override var thumbnail: SChapter.Thumbnail? = null
    override var contentAccess: SChapter.ContentAccess = SChapter.ContentAccess.Open
    override var note: String? = null
    override var stats: SChapter.Stats = SChapter.Stats()
    override var hasMusic: Boolean = false
}
