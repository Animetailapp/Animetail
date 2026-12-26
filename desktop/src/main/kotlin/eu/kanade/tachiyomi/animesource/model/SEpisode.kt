@file:Suppress("PropertyName", "ktlint:standard:property-naming")

package eu.kanade.tachiyomi.animesource.model

import kotlinx.serialization.json.JsonObject

interface SEpisode : java.io.Serializable {
    var url: String
    var name: String
    var episode_number: Float
    var fillermark: Boolean
    var scanlator: String?
    var date_upload: Long
    var summary: String?
    var preview_url: String?
    var memo: JsonObject

    fun copyFrom(other: SEpisode) {
        name = other.name
        url = other.url
        date_upload = other.date_upload
        episode_number = other.episode_number
        fillermark = other.fillermark
        scanlator = other.scanlator
        summary = other.summary
        preview_url = other.preview_url
        memo = other.memo
    }

    companion object {
        @JvmStatic
        fun create(): SEpisode = SEpisodeImpl()
    }
}
