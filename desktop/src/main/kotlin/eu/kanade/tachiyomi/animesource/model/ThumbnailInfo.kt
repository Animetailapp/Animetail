package eu.kanade.tachiyomi.animesource.model

import kotlinx.serialization.Serializable

@Serializable
data class ThumbnailInfo(
    val url: String = "",
    val headers: Map<String, String>? = null,
)
