package eu.kanade.tachiyomi.data.connections.discord

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DiscordActivity(
    val name: String,
    val type: Int = 3,
    val details: String? = null,
    val state: String? = null,
    val timestamps: DiscordTimestamps? = null,
    val assets: DiscordAssets? = null,
    val buttons: List<String>? = null,
)

@Serializable
data class DiscordTimestamps(
    val start: Long? = null,
    val end: Long? = null,
)

@Serializable
data class DiscordAssets(
    @SerialName("large_image") val largeImage: String? = null,
    @SerialName("large_text") val largeText: String? = null,
    @SerialName("small_image") val smallImage: String? = null,
    @SerialName("small_text") val smallText: String? = null,
)

@Serializable
data class DiscordPresence(
    val activities: List<DiscordActivity> = emptyList(),
    val afk: Boolean = false,
    val since: Long? = null,
    val status: String = "online",
)
