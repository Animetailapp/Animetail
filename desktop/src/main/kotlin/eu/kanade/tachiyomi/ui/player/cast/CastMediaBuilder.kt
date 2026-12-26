package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.CastQueueItem
import eu.kanade.tachiyomi.animesource.model.Video

/**
 * Pure JVM cast queue item builder matching Android's `CastMediaBuilder`.
 */
object CastMediaBuilder {
    fun buildQueueItem(
        id: String,
        title: String,
        subtitle: String,
        streamUrl: String,
        episodeId: Long = 0L,
        entryId: Long = 0L,
        durationSeconds: Double = 0.0,
        coverUrl: String? = null,
        mimeType: String = "video/mp4",
        video: Video? = null,
    ): CastQueueItem = CastQueueItem(
        id = id,
        title = title,
        subtitle = subtitle,
        streamUrl = streamUrl,
        mimeType = mimeType,
        episodeId = episodeId,
        entryId = entryId,
        durationSeconds = durationSeconds,
        coverUrl = coverUrl,
        video = video,
    )
}
