package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.CastQueueItem
import eu.kanade.tachiyomi.animesource.model.Video

/**
 * Pure JVM episode cast sender matching Android's `EpisodeCastSender`.
 */
class EpisodeCastSender {
    fun buildCastItem(
        id: String,
        title: String,
        subtitle: String,
        video: Video,
        episodeId: Long = 0L,
        entryId: Long = 0L,
        coverUrl: String? = null,
    ): CastQueueItem = CastMediaBuilder.buildQueueItem(
        id = id,
        title = title,
        subtitle = subtitle,
        streamUrl = video.videoUrl,
        episodeId = episodeId,
        entryId = entryId,
        coverUrl = coverUrl,
        video = video,
    )
}
