package eu.kanade.tachiyomi.animesource.model

import kotlinx.serialization.Serializable

@Serializable
enum class FetchType {
    Seasons,
    Episodes,
}
