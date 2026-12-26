@file:Suppress("PropertyName", "ktlint:standard:property-naming")

package eu.kanade.tachiyomi.animesource.model

import kotlinx.serialization.json.JsonObject

private val EMPTY_EPISODE_JSON_OBJECT = JsonObject(emptyMap())

class SEpisodeImpl : SEpisode {
    override lateinit var url: String
    override lateinit var name: String
    override var episode_number: Float = -1f
    override var fillermark: Boolean = false
    override var scanlator: String? = null
    override var date_upload: Long = 0L
    override var summary: String? = null
    override var preview_url: String? = null
    override var memo: JsonObject = EMPTY_EPISODE_JSON_OBJECT
}
