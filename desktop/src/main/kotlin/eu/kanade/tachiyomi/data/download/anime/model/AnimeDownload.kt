package eu.kanade.tachiyomi.data.download.anime.model

import eu.kanade.tachiyomi.data.download.model.Download
import kotlinx.serialization.Serializable

/**
 * Pure JVM anime download entry model matching Android's `AnimeDownload`.
 */
data class AnimeDownload(
    val sourceId: Long,
    val sourceName: String,
    val animeId: Long,
    val animeTitle: String,
    val episodeId: Long,
    val episodeName: String,
    val episodeNumber: Float = 0f,
    val automatic: Boolean = false,
) : Download() {
    @Serializable
    data class Failure(
        val error: String,
        val videos: List<String> = emptyList(),
    )

    @Volatile
    var bytesDownloaded: Long = 0L

    @Volatile
    var totalBytes: Long = 0L

    @Volatile
    var lastFailure: Failure? = null

    fun recordFailure(error: String, failedVideoLabel: String? = null) {
        val updatedVideos = if (failedVideoLabel.isNullOrBlank()) {
            lastFailure?.videos.orEmpty()
        } else {
            (lastFailure?.videos.orEmpty() + failedVideoLabel).distinct()
        }
        lastFailure = Failure(error = error, videos = updatedVideos)
        errorMessage = error
    }
}
